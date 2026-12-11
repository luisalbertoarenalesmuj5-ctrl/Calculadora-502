package com.example.ui.vault

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppDatabase
import com.example.data.local.PrivateAppEntity
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.UserPreferences
import com.example.data.repository.VaultRepository
import com.example.security.AppLockerState
import com.example.security.BiometricHelper
import com.example.security.SecurityPrefsManager
import com.example.security.VaultCryptoManager
import com.example.ui.theme.AppColors
import com.example.ui.theme.CalculatorVaultTheme

class ExternalAppLockActivity : FragmentActivity() {

    companion object {
        const val EXTRA_TARGET_APP_ID = "extra_target_app_id"
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
    }

    private val lockTargetState = mutableStateOf(-1L to "")

    private fun updateLockTargetFromIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_TARGET_APP_ID, -1L) ?: -1L
        val pkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        lockTargetState.value = id to pkg
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateLockTargetFromIntent(intent)
    }

    private fun navigateHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { startActivity(homeIntent) }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        updateLockTargetFromIntent(intent)

        val appContext = applicationContext
        val db = AppDatabase.getInstance(appContext)
        val crypto = VaultCryptoManager()
        val repo = VaultRepository(appContext, db, crypto)
        val securityPrefs = SecurityPrefsManager(appContext, crypto)
        val prefsRepo = PreferencesRepository(appContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val (targetId, targetPackage) = lockTargetState.value
            var targetApp by remember { mutableStateOf<PrivateAppEntity?>(null) }

            LaunchedEffect(targetId, targetPackage) {
                val loaded = if (targetId > 0L) {
                    repo.getPrivateAppById(targetId)
                } else {
                    null
                } ?: if (targetPackage.isNotBlank()) {
                    repo.getPrivateAppByPackageName(targetPackage)
                } else {
                    null
                }
                if (loaded == null || !loaded.isPasswordLocked) {
                    finish()
                } else {
                    targetApp = loaded
                }
            }

            BackHandler {
                navigateHomeAndFinish()
            }

            CalculatorVaultTheme(
                themeMode = prefs.themeMode,
                accentPalette = prefs.accentPalette
            ) {
                val app = targetApp ?: return@CalculatorVaultTheme
                val biometricReady = remember(prefs.biometricEnabled) {
                    prefs.biometricEnabled && BiometricHelper.isBiometricAvailable(this@ExternalAppLockActivity)
                }
                var passwordInput by remember(app.id) { mutableStateOf("") }
                var showPassword by remember { mutableStateOf(false) }
                var errorText by remember(app.id) { mutableStateOf<String?>(null) }

                fun unlockSuccess() {
                    AppLockerState.markPackageUnlocked(app.packageName)
                    finish()
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                }

                LaunchedEffect(app.id, biometricReady) {
                    if (biometricReady) {
                        BiometricHelper.showBiometricPrompt(
                            activity = this@ExternalAppLockActivity,
                            title = "Abrir ${app.displayName}",
                            subtitle = "Confirma tu identidad para continuar",
                            negativeButtonText = "Usar contraseña",
                            onSuccess = { unlockSuccess() },
                            onError = { errorText = it }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF06050B), Color(0xFF160D2B), Color(0xFF06050B))
                            )
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 460.dp)
                    ) {
                        AppIconVisual(
                            customIconKey = app.customIconKey,
                            fallbackPackageName = if (app.isWebApp) null else app.packageName,
                            isWebApp = app.isWebApp,
                            sizeDp = 72
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = app.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Aplicación protegida con tu contraseña",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC4B5FD),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))

                        Surface(
                            color = Color(0xFF12101D),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, Color(0xFF6D28D9).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it; errorText = null },
                                    label = { Text("Contraseña de ${app.displayName}") },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Mostrar contraseña"
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("external_app_lock_input")
                                )

                                errorText?.let {
                                    Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                                }

                                Button(
                                    onClick = {
                                        val ok = if (app.passwordHash.isNotBlank()) {
                                            repo.verifyPrivateAppPassword(app, passwordInput)
                                        } else {
                                            securityPrefs.verifyPassword(passwordInput) || securityPrefs.verifyPin(passwordInput)
                                        }
                                        if (ok) {
                                            unlockSuccess()
                                        } else {
                                            errorText = "Contraseña incorrecta"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF8B5CF6),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("external_app_lock_unlock_btn")
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Desbloquear", fontWeight = FontWeight.Bold)
                                }

                                if (biometricReady) {
                                    OutlinedButton(
                                        onClick = {
                                            BiometricHelper.showBiometricPrompt(
                                                activity = this@ExternalAppLockActivity,
                                                title = "Abrir ${app.displayName}",
                                                subtitle = "Usa tu huella digital",
                                                negativeButtonText = "Cancelar",
                                                onSuccess = { unlockSuccess() },
                                                onError = { errorText = it }
                                            )
                                        },
                                        border = BorderStroke(1.dp, Color(0xFF6D28D9)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color(0xFFA855F7))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Desbloquear con huella", color = Color.White)
                                    }
                                }

                                TextButton(
                                    onClick = { navigateHomeAndFinish() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Salir al inicio", color = Color(0xFFCBD5E1))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
