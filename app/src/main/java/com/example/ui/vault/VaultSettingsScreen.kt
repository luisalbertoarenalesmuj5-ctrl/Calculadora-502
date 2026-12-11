package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.AccentPalette
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.BackgroundStyle
import com.example.data.preferences.CalculatorStyle
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.VaultIconStyle
import com.example.security.BiometricHelper
import com.example.security.SecurityPrefsManager
import com.example.ui.theme.AppColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrandPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultSettingsScreen(
    viewModel: VaultViewModel,
    securityPrefs: SecurityPrefsManager,
    userPrefs: UserPreferences,
    onOpenPersonalizationSecurity: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val clipboard = LocalClipboardManager.current
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    LaunchedEffect(Unit) {
        viewModel.refreshStorageStats()
    }

    var showChangePinDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var regeneratedCode by remember { mutableStateOf<String?>(null) }

    var pendingBackupPassword by remember { mutableStateOf("") }
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val customWallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importCustomWallpaper(uri)
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && pendingBackupPassword.isNotBlank()) {
            viewModel.exportEncryptedBackup(uri, pendingBackupPassword)
        }
        pendingBackupPassword = ""
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreDialog = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a la bóveda")
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Personalización y Configuración",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Featured Navigation Card: Personalización y Seguridad (Icono + Contraseña)
                Surface(
                    onClick = onOpenPersonalizationSecurity,
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF141024),
                    border = BorderStroke(1.2.dp, brand.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_personalization_security_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(brand.equalsStart, brand.equalsEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personalización y Seguridad de Apps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Cambiar icono y nombre personalizado de tus apps y ponerles contraseña individual",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC4B5FD)
                            )
                        }
                    }
                }

                // 1. PERSONALIZACIÓN
                SettingsSectionCard(
                    title = "Personalización visual",
                    icon = Icons.Default.Palette
                ) {
                    Text("Tema de interfaz", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AppThemeMode.DARK to "Oscuro",
                            AppThemeMode.LIGHT to "Claro",
                            AppThemeMode.SYSTEM to "Sistema"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = userPrefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Colores personalizados", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccentPalette.entries.forEach { palette ->
                            val preview = AppColors.brandPaletteFor(palette, isDark = true)
                            val selected = userPrefs.accentPalette == palette
                            Surface(
                                onClick = { viewModel.setAccentPalette(palette) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) brand.operatorBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 0.8.dp,
                                    if (selected) preview.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(preview.equalsStart, preview.equalsEnd))
                                            )
                                    )
                                    Text(palette.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Estilo de calculadora", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalculatorStyle.entries.forEach { style ->
                            FilterChip(
                                selected = userPrefs.calculatorStyle == style,
                                onClick = { viewModel.setCalculatorStyle(style) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Fondo de la calculadora", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BackgroundStyle.entries.forEach { bg ->
                            FilterChip(
                                selected = userPrefs.backgroundStyle == bg,
                                onClick = {
                                    if (bg == BackgroundStyle.CUSTOM_IMAGE) {
                                        customWallpaperPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } else {
                                        viewModel.setBackgroundStyle(bg)
                                    }
                                },
                                leadingIcon = if (bg == BackgroundStyle.CUSTOM_IMAGE) {
                                    { Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(bg.label) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Estilo de icono de acceso", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultIconStyle.entries.forEach { iconStyle ->
                            val iconVec = when (iconStyle) {
                                VaultIconStyle.SHIELD -> Icons.Default.Shield
                                VaultIconStyle.VAULT_LOCK -> Icons.Default.Lock
                                VaultIconStyle.KEYHOLE -> Icons.Default.Key
                            }
                            FilterChip(
                                selected = userPrefs.vaultIconStyle == iconStyle,
                                onClick = { viewModel.setVaultIconStyle(iconStyle) },
                                leadingIcon = { Icon(iconVec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(iconStyle.label) }
                            )
                        }
                    }
                }

                // 2. SEGURIDAD Y PRIVACIDAD
                SettingsSectionCard(
                    title = "Seguridad y Privacidad",
                    icon = Icons.Default.Security
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier.weight(1f).testTag("btn_change_pin")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cambiar PIN")
                        }
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.weight(1f).testTag("btn_change_password")
                        ) {
                            Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Contraseña")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showRecoveryDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Pregunta secreta")
                        }
                        OutlinedButton(
                            onClick = {
                                regeneratedCode = securityPrefs.regenerateRecoveryCode()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Nuevo código")
                        }
                    }

                    if (biometricSupported) {
                        SettingsSwitchRow(
                            title = "Desbloqueo biométrico",
                            subtitle = "Permite huella o reconocimiento facial",
                            checked = userPrefs.biometricEnabled,
                            onCheckedChange = { viewModel.setBiometricEnabled(it) }
                        )
                    }

                    SettingsSwitchRow(
                        title = "Bloquear capturas de pantalla",
                        subtitle = "Activa FLAG_SECURE (puede mostrar pantalla negra en transmisiones o emuladores)",
                        checked = userPrefs.flagSecureEnabled,
                        onCheckedChange = { viewModel.setFlagSecureEnabled(it) }
                    )

                    SettingsSwitchRow(
                        title = "Bloqueo automático al salir",
                        subtitle = "Cierra la bóveda al minimizar la aplicación",
                        checked = userPrefs.autoLockOnBackground,
                        onCheckedChange = { viewModel.setAutoLockOnBackground(it) }
                    )

                    SettingsSwitchRow(
                        title = "Camuflaje total (ocultar escudo)",
                        subtitle = "Oculta el icono del escudo. Entra escribiendo tu PIN + '=' o manteniendo presionado '='",
                        checked = userPrefs.hideVaultIcon,
                        onCheckedChange = { viewModel.setHideVaultIcon(it) }
                    )
                }

                // 3. ADMINISTRAR ALMACENAMIENTO
                SettingsSectionCard(
                    title = "Administrar almacenamiento",
                    icon = Icons.Default.Storage
                ) {
                    val total = storageStats.totalVaultBytes.coerceAtLeast(1L)
                    StorageBreakdownRow("Fotos (${storageStats.photosCount})", storageStats.photosBytes, total, brand.primary)
                    StorageBreakdownRow("Videos (${storageStats.videosCount})", storageStats.videosBytes, total, brand.secondary)
                    StorageBreakdownRow("Documentos (${storageStats.documentsCount})", storageStats.documentsBytes, total, brand.tertiary)
                    StorageBreakdownRow("Música (${storageStats.audioCount})", storageStats.audioBytes, total, AppColors.SuccessGreen)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Notas cifradas: ${storageStats.notesCount}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Caché temporal: ${formatFileSize(storageStats.cacheBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { viewModel.clearTempCache() }) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Limpiar caché")
                        }
                    }
                }

                // 4. COPIAS DE SEGURIDAD Y RESTAURACIÓN
                SettingsSectionCard(
                    title = "Copias de seguridad cifradas",
                    icon = Icons.Default.Backup
                ) {
                    Text(
                        "Exporta o restaura tus carpetas, notas, fotos, videos y documentos en un archivo .calcvault cifrado localmente con contraseña.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showBackupDialog = true },
                            modifier = Modifier.weight(1f).testTag("btn_create_backup")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Respaldar")
                        }
                        OutlinedButton(
                            onClick = { openRestoreLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).testTag("btn_restore_backup")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar")
                        }
                    }
                }

                // 5. INFORMACIÓN DE LA APLICACIÓN
                SettingsSectionCard(
                    title = "Información de la aplicación",
                    icon = Icons.Default.Info
                ) {
                    Text("Calculator v1.0", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "• Cifrado de archivos y notas: AES-256-GCM vía Android Keystore\n" +
                            "• Protección de PIN y contraseñas: PBKDF2-HMAC-SHA256 con sal aleatoria\n" +
                            "• Privacidad local: Cero telemetría, cero servidores externos y bloqueo .nomedia para ocultar archivos de la galería pública.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Dialogs
    if (showChangePinDialog) {
        ChangePinDialog(
            onConfirm = { newPin ->
                securityPrefs.updatePin(newPin)
                showChangePinDialog = false
            },
            onDismiss = { showChangePinDialog = false }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            onConfirm = { newPwd ->
                securityPrefs.updatePassword(newPwd)
                showChangePasswordDialog = false
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (showRecoveryDialog) {
        UpdateRecoveryDialog(
            initialQuestion = securityPrefs.summary.value.recoveryQuestion,
            onConfirm = { q, a ->
                securityPrefs.updateRecoveryQuestion(q, a)
                showRecoveryDialog = false
            },
            onDismiss = { showRecoveryDialog = false }
        )
    }

    regeneratedCode?.let { code ->
        AlertDialog(
            onDismissRequest = { regeneratedCode = null },
            title = { Text("Nuevo código de recuperación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Guarda este nuevo código en un lugar seguro. Reemplaza al anterior.")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(code, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { clipboard.setText(AnnotatedString(code)) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copiar")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { regeneratedCode = null }) { Text("Entendido") }
            }
        )
    }

    if (showBackupDialog) {
        BackupPasswordDialog(
            title = "Proteger copia de seguridad",
            description = "Elige una contraseña para cifrar tu archivo de respaldo .calcvault.",
            confirmText = "Elegir destino",
            onConfirm = { pwd ->
                pendingBackupPassword = pwd
                showBackupDialog = false
                createBackupLauncher.launch("respaldo_boveda_${System.currentTimeMillis()}.calcvault")
            },
            onDismiss = { showBackupDialog = false }
        )
    }

    if (showRestoreDialog && pendingRestoreUri != null) {
        BackupPasswordDialog(
            title = "Restaurar copia cifrada",
            description = "Ingresa la contraseña con la que se creó esta copia de seguridad.",
            confirmText = "Restaurar ahora",
            onConfirm = { pwd ->
                val uri = pendingRestoreUri
                showRestoreDialog = false
                pendingRestoreUri = null
                if (uri != null) {
                    viewModel.restoreEncryptedBackup(uri, pwd)
                }
            },
            onDismiss = {
                showRestoreDialog = false
                pendingRestoreUri = null
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val brand = LocalBrandPalette.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = brand.primary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StorageBreakdownRow(
    label: String,
    bytes: Long,
    totalBytes: Long,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(formatFileSize(bytes), style = MaterialTheme.typography.labelSmall)
        }
        LinearProgressIndicator(
            progress = { (bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun ChangePinDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cambiar PIN de acceso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { pin = it; error = null } },
                    label = { Text("Nuevo PIN (4 a 8 dígitos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { confirm = it; error = null } },
                    label = { Text("Confirmar nuevo PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                error?.let { Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pin.length < 4 -> error = "Mínimo 4 dígitos"
                    pin != confirm -> error = "Los PIN no coinciden"
                    else -> onConfirm(pin)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ChangePasswordDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contraseña de seguridad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ingresa y confirma una contraseña personal o deja ambos campos vacíos para deshabilitarla.")
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it; error = null },
                    label = { Text("Nueva contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it; error = null },
                    label = { Text("Confirmar contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                error?.let {
                    Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pwd.isNotEmpty() && pwd.length < 4 -> error = "Usa al menos 4 caracteres"
                    pwd != confirmPwd -> error = "Las contraseñas no coinciden"
                    else -> onConfirm(pwd)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun UpdateRecoveryDialog(
    initialQuestion: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf(initialQuestion) }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Actualizar recuperación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it; error = null },
                    label = { Text("Pregunta secreta") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it; error = null },
                    label = { Text("Nueva respuesta") },
                    singleLine = true
                )
                error?.let { Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (question.isBlank() || answer.trim().length < 2) {
                    error = "Completa pregunta y respuesta"
                } else {
                    onConfirm(question, answer)
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun BackupPasswordDialog(
    title: String,
    description: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it; error = null },
                    label = { Text("Contraseña de respaldo (mín. 4 caracteres)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                error?.let { Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (pwd.length < 4) error = "Usa al menos 4 caracteres"
                else onConfirm(pwd)
            }) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
