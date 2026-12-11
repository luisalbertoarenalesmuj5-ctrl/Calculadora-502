package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricHelper
import com.example.security.SecurityPrefsManager
import com.example.ui.theme.AppColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@Composable
fun VaultAuthScreen(
    securityPrefs: SecurityPrefsManager,
    isBiometricEnabled: Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onBackToCalculator: () -> Unit,
    onAuthenticated: () -> Unit
) {
    BackHandler { onBackToCalculator() }

    val isConfigured = remember { securityPrefs.isConfigured() }

    if (!isConfigured) {
        VaultSetupWizard(
            securityPrefs = securityPrefs,
            onToggleBiometric = onToggleBiometric,
            onCancel = onBackToCalculator,
            onSetupComplete = onAuthenticated
        )
    } else {
        VaultUnlockView(
            securityPrefs = securityPrefs,
            isBiometricEnabled = isBiometricEnabled,
            onCancel = onBackToCalculator,
            onAuthenticated = onAuthenticated
        )
    }
}

@Composable
private fun VaultSetupWizard(
    securityPrefs: SecurityPrefsManager,
    onToggleBiometric: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onSetupComplete: () -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val clipboard = LocalClipboardManager.current
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    var step by remember { mutableIntStateOf(0) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var masterPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var recoveryQuestion by remember { mutableStateOf("¿Cuál es el nombre de tu primera mascota?") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(biometricSupported) }
    var generatedRecoveryCode by remember { mutableStateOf("") }
    var codeCopied by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a la calculadora")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Configurar Espacio Privado",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Paso ${step + 1} de 3 • Cifrado local AES-256",
                        style = MaterialTheme.typography.bodyMedium,
                        color = brand.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(targetState = step, label = "setup_step") { currentStep ->
                when (currentStep) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "1. Elige tu PIN de acceso",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Cuando escribas este PIN en la calculadora y presiones \"=\", entrarás automáticamente a tu espacio privado.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = pin,
                                        onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { pin = it; errorMsg = null } },
                                        label = { Text("PIN numérico (4 a 8 dígitos)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("setup_pin_input")
                                    )
                                    OutlinedTextField(
                                        value = confirmPin,
                                        onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { confirmPin = it; errorMsg = null } },
                                        label = { Text("Confirmar PIN") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("setup_confirm_pin_input")
                                    )
                                    OutlinedTextField(
                                        value = masterPassword,
                                        onValueChange = { masterPassword = it; errorMsg = null },
                                        label = { Text("Contraseña maestra adicional (opcional)") },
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
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            errorMsg?.let {
                                Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                            }

                            Button(
                                onClick = {
                                    when {
                                        pin.length < 4 -> errorMsg = "El PIN debe tener entre 4 y 8 dígitos."
                                        pin != confirmPin -> errorMsg = "Los PIN no coinciden."
                                        else -> {
                                            errorMsg = null
                                            step = 1
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("setup_next_step1"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Continuar")
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "2. Recuperación y Biometría",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Configura una pregunta secreta para restablecer tu PIN sin conexión si llegas a olvidarlo.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = recoveryQuestion,
                                        onValueChange = { recoveryQuestion = it; errorMsg = null },
                                        label = { Text("Pregunta de recuperación") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = recoveryAnswer,
                                        onValueChange = { recoveryAnswer = it; errorMsg = null },
                                        label = { Text("Respuesta secreta") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("setup_recovery_answer")
                                    )

                                    if (biometricSupported) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Desbloqueo biométrico", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Usar huella o rostro al abrir el escudo",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = enableBiometric,
                                                onCheckedChange = { enableBiometric = it }
                                            )
                                        }
                                    }
                                }
                            }

                            errorMsg?.let {
                                Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { step = 0 },
                                    modifier = Modifier.weight(1f).height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Atrás")
                                }
                                Button(
                                    onClick = {
                                        if (recoveryQuestion.isBlank() || recoveryAnswer.trim().length < 2) {
                                            errorMsg = "Ingresa una pregunta y respuesta válida."
                                        } else {
                                            errorMsg = null
                                            generatedRecoveryCode = securityPrefs.setupVaultCredentials(
                                                pin = pin,
                                                password = masterPassword,
                                                recoveryQuestion = recoveryQuestion,
                                                recoveryAnswer = recoveryAnswer
                                            )
                                            onToggleBiometric(enableBiometric && biometricSupported)
                                            step = 2
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(52.dp).testTag("setup_create_vault"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Crear bóveda")
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, brand.primary.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = AppColors.SuccessGreen,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Código de Recuperación Único",
                                        style = MaterialTheme.typography.titleLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Guarda este código en un lugar seguro. Te permitirá recuperar el acceso incluso si olvidas tu PIN y tu pregunta secreta.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = generatedRecoveryCode,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = brand.primary
                                            )
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(generatedRecoveryCode))
                                                codeCopied = true
                                            }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copiar código")
                                            }
                                        }
                                    }
                                    if (codeCopied) {
                                        Text(
                                            text = "Código copiado al portapapeles",
                                            color = AppColors.SuccessGreen,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onSetupComplete,
                                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("setup_enter_vault"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Entrar al Espacio Privado")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultUnlockView(
    securityPrefs: SecurityPrefsManager,
    isBiometricEnabled: Boolean,
    onCancel: () -> Unit,
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val activity = context as? FragmentActivity
    val biometricReady = remember(isBiometricEnabled) {
        isBiometricEnabled && activity != null && BiometricHelper.isBiometricAvailable(context)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = PIN, 1 = Password, 2 = Recovery
    var pinInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var recoveryInput by remember { mutableStateOf("") }
    var recoveryModeCode by remember { mutableStateOf(false) }
    var recoveryVerified by remember { mutableStateOf(false) }
    var newPinAfterRecovery by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutRemaining by remember { mutableStateOf(securityPrefs.remainingLockoutSeconds()) }

    val summary = remember { securityPrefs.summary.value }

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
                title = "Espacio Privado",
                subtitle = "Verifica tu identidad para desbloquear",
                negativeButtonText = "Usar PIN",
                onSuccess = onAuthenticated,
                onError = { errorText = it }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        brand.operatorBg.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
                Text(
                    text = "Acceso Privado",
                    style = MaterialTheme.typography.titleLarge
                )
                if (biometricReady && activity != null) {
                    IconButton(
                        onClick = {
                            BiometricHelper.showBiometricPrompt(
                                activity = activity,
                                title = "Espacio Privado",
                                subtitle = "Usa tu huella o rostro",
                                negativeButtonText = "Usar PIN",
                                onSuccess = onAuthenticated,
                                onError = { errorText = it }
                            )
                        },
                        modifier = Modifier.testTag("biometric_unlock_button")
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = "Desbloquear con biometría", tint = brand.primary)
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val tabs = buildList {
                add("PIN" to 0)
                if (summary.hasPassword) add("Contraseña" to 1)
                add("Recuperar" to 2)
            }
            val currentTabIdx = tabs.indexOfFirst { it.second == selectedTab }.coerceAtLeast(0)

            TabRow(
                selectedTabIndex = currentTabIdx,
                containerColor = Color.Transparent,
                contentColor = brand.primary
            ) {
                tabs.forEach { (title, mode) ->
                    Tab(
                        selected = selectedTab == mode,
                        onClick = {
                            selectedTab = mode
                            errorText = null
                        },
                        text = { Text(title) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (lockoutRemaining > 0 && selectedTab != 2) {
                Surface(
                    color = AppColors.DangerRed.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AppColors.DangerRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Demasiados intentos fallidos. Espera $lockoutRemaining s o usa Recuperación.",
                        color = AppColors.DangerRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            when (selectedTab) {
                0 -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VaultShieldEmblem()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Ingresa tu PIN de seguridad", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dotsCount = maxOf(4, pinInput.length)
                            repeat(dotsCount) { idx ->
                                val filled = idx < pinInput.length
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (filled) brand.primary else Color.Transparent)
                                        .border(
                                            1.5.dp,
                                            if (filled) brand.primary else MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        )
                                )
                            }
                        }

                        errorText?.let {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        val padRows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("DEL", "0", "OK")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            padRows.forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { key ->
                                        Surface(
                                            onClick = {
                                                if (lockoutRemaining > 0) return@Surface
                                                when (key) {
                                                    "DEL" -> {
                                                        if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                        errorText = null
                                                    }
                                                    "OK" -> {
                                                        if (securityPrefs.verifyPin(pinInput)) {
                                                            onAuthenticated()
                                                        } else {
                                                            pinInput = ""
                                                            lockoutRemaining = securityPrefs.remainingLockoutSeconds()
                                                            errorText = if (lockoutRemaining > 0) "Bloqueado temporalmente" else "PIN incorrecto"
                                                        }
                                                    }
                                                    else -> {
                                                        if (pinInput.length < 8) {
                                                            pinInput += key
                                                            errorText = null
                                                        }
                                                    }
                                                }
                                            },
                                            shape = CircleShape,
                                            color = when (key) {
                                                "OK" -> brand.primary
                                                "DEL" -> MaterialTheme.colorScheme.surfaceVariant
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_key_$key")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (key == "DEL") {
                                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Borrar")
                                                } else {
                                                    Text(
                                                        text = key,
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = if (key == "OK") 18.sp else 24.sp,
                                                        color = if (key == "OK") Color.White else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorText = null },
                            label = { Text("Contraseña maestra") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("master_password_input")
                        )
                        errorText?.let {
                            Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(
                            onClick = {
                                if (lockoutRemaining > 0) return@Button
                                if (securityPrefs.verifyPassword(passwordInput)) {
                                    onAuthenticated()
                                } else {
                                    lockoutRemaining = securityPrefs.remainingLockoutSeconds()
                                    errorText = "Contraseña incorrecta"
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Desbloquear")
                        }
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (!recoveryVerified) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { recoveryModeCode = false; recoveryInput = ""; errorText = null },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (!recoveryModeCode) brand.operatorBg else Color.Transparent
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Pregunta secreta", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { recoveryModeCode = true; recoveryInput = ""; errorText = null },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (recoveryModeCode) brand.operatorBg else Color.Transparent
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Código único", maxLines = 1)
                                }
                            }

                            if (!recoveryModeCode) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = summary.recoveryQuestion.ifBlank { "Pregunta de recuperación" },
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                                OutlinedTextField(
                                    value = recoveryInput,
                                    onValueChange = { recoveryInput = it; errorText = null },
                                    label = { Text("Tu respuesta") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                OutlinedTextField(
                                    value = recoveryInput,
                                    onValueChange = { recoveryInput = it; errorText = null },
                                    label = { Text("Código de recuperación (XXXX-XXXX-XXXX)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            errorText?.let {
                                Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                            }

                            Button(
                                onClick = {
                                    val valid = if (recoveryModeCode) {
                                        securityPrefs.verifyRecoveryCode(recoveryInput)
                                    } else {
                                        securityPrefs.verifyRecoveryAnswer(recoveryInput)
                                    }
                                    if (valid) {
                                        recoveryVerified = true
                                        errorText = null
                                    } else {
                                        errorText = "Verificación incorrecta"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Verificar identidad")
                            }
                        } else {
                            Text(
                                text = "Identidad verificada. Establece tu nuevo PIN:",
                                style = MaterialTheme.typography.titleMedium,
                                color = AppColors.SuccessGreen
                            )
                            OutlinedTextField(
                                value = newPinAfterRecovery,
                                onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) newPinAfterRecovery = it },
                                label = { Text("Nuevo PIN (4 a 8 dígitos)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            errorText?.let {
                                Text(text = it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(
                                onClick = {
                                    if (newPinAfterRecovery.length < 4) {
                                        errorText = "El PIN debe tener al menos 4 dígitos"
                                    } else {
                                        securityPrefs.updatePin(newPinAfterRecovery)
                                        onAuthenticated()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Guardar PIN y entrar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultShieldEmblem() {
    val brand = LocalBrandPalette.current
    val transition = rememberInfiniteTransition(label = "vault_shield_pulse")
    val glowScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_scale"
    )

    Box(
        modifier = Modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f) * glowScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        brand.primary.copy(alpha = 0.28f),
                        brand.secondary.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )

            val w = size.width
            val h = size.height
            val pad = 0.18f
            val shieldPath = Path().apply {
                moveTo(w * 0.5f, h * pad)
                lineTo(w * (1f - pad), h * 0.30f)
                cubicTo(w * (1f - pad), h * 0.62f, w * 0.70f, h * 0.80f, w * 0.5f, h * 0.88f)
                cubicTo(w * 0.30f, h * 0.80f, w * pad, h * 0.62f, w * pad, h * 0.30f)
                close()
            }
            drawPath(
                path = shieldPath,
                brush = Brush.linearGradient(
                    listOf(
                        brand.primary.copy(alpha = 0.26f),
                        brand.secondary.copy(alpha = 0.22f)
                    )
                )
            )
            drawPath(
                path = shieldPath,
                brush = Brush.linearGradient(listOf(brand.primary, brand.secondary)),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(
                color = Color.White,
                radius = 3.2.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.49f)
            )
            drawLine(
                color = Color.White,
                start = Offset(w * 0.5f, h * 0.51f),
                end = Offset(w * 0.5f, h * 0.64f),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
