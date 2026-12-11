package com.example.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.BiometricHelper
import com.example.security.SecurityPrefsManager
import com.example.ui.theme.AppColors
import kotlinx.coroutines.delay

@Composable
fun AppLockScreen(
    securityPrefs: SecurityPrefsManager,
    isBiometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val summary by securityPrefs.summary.collectAsStateWithLifecycle()
    val biometricReady = remember(isBiometricEnabled) {
        isBiometricEnabled && activity != null && BiometricHelper.isBiometricAvailable(context)
    }

    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutRemaining by remember { mutableStateOf(securityPrefs.remainingLockoutSeconds()) }

    // Recovery mode state
    var inRecoveryMode by remember { mutableStateOf(false) }
    var recoveryMethod by remember { mutableIntStateOf(0) } // 0 = question, 1 = code
    var recoveryInput by remember { mutableStateOf("") }
    var recoveryVerified by remember { mutableStateOf(false) }
    var newPasswordAfterRecovery by remember { mutableStateOf("") }
    var confirmPasswordAfterRecovery by remember { mutableStateOf("") }

    LaunchedEffect(lockoutRemaining) {
        if (lockoutRemaining > 0) {
            delay(1000)
            lockoutRemaining = securityPrefs.remainingLockoutSeconds()
        }
    }

    LaunchedEffect(Unit) {
        if (biometricReady && activity != null && lockoutRemaining <= 0) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "Calculator Vault Pro",
                subtitle = "Usa tu huella digital para entrar",
                negativeButtonText = "Usar contraseña",
                onSuccess = onUnlocked,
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
            modifier = Modifier
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8B5CF6).copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color(0xFFA855F7),
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Acceso Protegido",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (inRecoveryMode) "Recuperación segura de contraseña" else "Ingresa tu contraseña personal para continuar",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC4B5FD),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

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
                    if (lockoutRemaining > 0 && !inRecoveryMode) {
                        Text(
                            text = "Demasiados intentos. Espera $lockoutRemaining s o usa recuperación segura.",
                            color = AppColors.DangerRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (!inRecoveryMode) {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorText = null },
                            label = { Text("Contraseña personal") },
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
                                .testTag("app_lock_password_input")
                        )

                        errorText?.let {
                            Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                if (lockoutRemaining > 0) return@Button
                                if (securityPrefs.verifyPassword(passwordInput)) {
                                    passwordInput = ""
                                    onUnlocked()
                                } else {
                                    lockoutRemaining = securityPrefs.remainingLockoutSeconds()
                                    errorText = if (lockoutRemaining > 0) "Bloqueado temporalmente" else "Contraseña incorrecta"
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
                                .testTag("app_lock_unlock_button")
                        ) {
                            Text("Desbloquear", fontWeight = FontWeight.Bold)
                        }

                        if (biometricReady && activity != null) {
                            OutlinedButton(
                                onClick = {
                                    BiometricHelper.showBiometricPrompt(
                                        activity = activity,
                                        title = "Calculator Vault Pro",
                                        subtitle = "Usa tu huella digital",
                                        negativeButtonText = "Cancelar",
                                        onSuccess = onUnlocked,
                                        onError = { errorText = it }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_lock_biometric_button")
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color(0xFFA855F7))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Desbloquear con huella", color = Color.White)
                            }
                        }

                        TextButton(
                            onClick = {
                                inRecoveryMode = true
                                errorText = null
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("¿Olvidaste tu contraseña? Recuperación segura", color = Color(0xFFC4B5FD))
                        }
                    } else if (!recoveryVerified) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { recoveryMethod = 0; recoveryInput = ""; errorText = null },
                                modifier = Modifier.weight(1f)
                            ) { Text("Pregunta", maxLines = 1) }
                            OutlinedButton(
                                onClick = { recoveryMethod = 1; recoveryInput = ""; errorText = null },
                                modifier = Modifier.weight(1f)
                            ) { Text("Código único", maxLines = 1) }
                        }

                        if (recoveryMethod == 0) {
                            Text(
                                text = summary.recoveryQuestion.ifBlank { "Pregunta secreta configurada" },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            OutlinedTextField(
                                value = recoveryInput,
                                onValueChange = { recoveryInput = it; errorText = null },
                                label = { Text("Respuesta secreta") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = recoveryInput,
                                onValueChange = { recoveryInput = it; errorText = null },
                                label = { Text("Código único (XXXX-XXXX-XXXX)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        errorText?.let {
                            Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val ok = if (recoveryMethod == 0) {
                                    securityPrefs.verifyRecoveryAnswer(recoveryInput)
                                } else {
                                    securityPrefs.verifyRecoveryCode(recoveryInput)
                                }
                                if (ok) {
                                    recoveryVerified = true
                                    errorText = null
                                } else {
                                    errorText = "Verificación incorrecta"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Verificar identidad")
                        }

                        TextButton(
                            onClick = { inRecoveryMode = false; errorText = null },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) { Text("Volver") }
                    } else {
                        Text(
                            text = "Identidad verificada. Crea una nueva contraseña personal:",
                            color = AppColors.SuccessGreen,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = newPasswordAfterRecovery,
                            onValueChange = { newPasswordAfterRecovery = it; errorText = null },
                            label = { Text("Nueva contraseña (mín. 4 caracteres)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPasswordAfterRecovery,
                            onValueChange = { confirmPasswordAfterRecovery = it; errorText = null },
                            label = { Text("Confirmar nueva contraseña") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        errorText?.let {
                            Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                when {
                                    newPasswordAfterRecovery.length < 4 -> errorText = "Usa al menos 4 caracteres"
                                    newPasswordAfterRecovery != confirmPasswordAfterRecovery -> errorText = "Las contraseñas no coinciden"
                                    else -> {
                                        securityPrefs.updatePassword(newPasswordAfterRecovery)
                                        onUnlocked()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar y entrar")
                        }
                    }
                }
            }
        }
    }
}
