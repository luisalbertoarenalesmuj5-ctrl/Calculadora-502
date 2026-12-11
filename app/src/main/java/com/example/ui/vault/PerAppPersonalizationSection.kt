package com.example.ui.vault

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrivateAppEntity
import com.example.data.preferences.UserPreferences
import com.example.security.AppAliasIconManager
import com.example.security.AppLockerHelper
import com.example.security.BiometricHelper
import com.example.security.IconApplyResult
import com.example.security.LauncherIconPreset
import com.example.security.SecurityPrefsManager
import com.example.ui.theme.AppColors
import kotlinx.coroutines.launch

private val AppSectionCardBg = Color(0xFF12101D)
private val AppPurpleAccent = Color(0xFF8B5CF6)
private val AppPurpleBright = Color(0xFFA855F7)
private val AppPurpleBorder = Color(0xFF6D28D9)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerAppPersonalizationSection(
    viewModel: VaultViewModel,
    securityPrefs: SecurityPrefsManager,
    userPrefs: UserPreferences,
    initialAppId: Long,
    snackbarHostState: SnackbarHostState,
    onOpenPrivacyGuide: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val iconManager = remember { AppAliasIconManager(context) }

    val savedApps by viewModel.privateApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val privacyReport by viewModel.devicePrivacyReport.collectAsStateWithLifecycle()
    val pinShortcutSupported = remember { iconManager.isPinnedShortcutSupported() }
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    var selectedAppId by remember(initialAppId) { mutableStateOf(initialAppId) }
    var showAddAppDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
    }

    LaunchedEffect(savedApps, selectedAppId) {
        if (savedApps.isNotEmpty() && savedApps.none { it.id == selectedAppId }) {
            selectedAppId = savedApps.first().id
        }
    }

    val selectedApp = remember(savedApps, selectedAppId) {
        savedApps.find { it.id == selectedAppId }
    }

    var draftDisplayName by remember(selectedApp?.id, selectedApp?.displayName) {
        mutableStateOf(selectedApp?.displayName.orEmpty())
    }
    var draftIconKey by remember(selectedApp?.id, selectedApp?.customIconKey) {
        mutableStateOf(selectedApp?.customIconKey.orEmpty())
    }
    var draftLocked by remember(selectedApp?.id, selectedApp?.isPasswordLocked) {
        mutableStateOf(selectedApp?.isPasswordLocked ?: false)
    }
    var newAppPassword by remember(selectedApp?.id) { mutableStateOf("") }
    var confirmAppPassword by remember(selectedApp?.id) { mutableStateOf("") }
    var showAppPassword by remember { mutableStateOf(false) }
    var biometricEnabled by remember(userPrefs.biometricEnabled) {
        mutableStateOf(userPrefs.biometricEnabled)
    }
    var permissionWizardAppName by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasUsageAccess by remember { mutableStateOf(AppLockerHelper.hasUsageStatsPermission(context)) }
    var hasOverlayPerm by remember { mutableStateOf(AppLockerHelper.hasOverlayPermission(context)) }
    var hasNotificationPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPerm = granted
        AppLockerHelper.syncLockerServiceState(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = AppLockerHelper.hasUsageStatsPermission(context)
                hasOverlayPerm = AppLockerHelper.hasOverlayPermission(context)
                hasNotificationPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                AppLockerHelper.syncLockerServiceState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val app = selectedApp
        if (uri != null && app != null) {
            val fileKey = iconManager.saveCustomAppIcon(app.id, uri)
            if (fileKey != null) {
                draftIconKey = fileKey
                scope.launch {
                    snackbarHostState.showSnackbar("Imagen cargada en vista previa. Toca CAMBIAR ICONO o GUARDAR CAMBIOS.")
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("No se pudo procesar la imagen seleccionada.")
                }
            }
        }
    }

    fun persistAppChanges(createShortcutOnHome: Boolean) {
        val app = selectedApp ?: return
        val wantsNewPwd = newAppPassword.isNotBlank() || confirmAppPassword.isNotBlank()
        val effectiveLocked = draftLocked || wantsNewPwd

        if (effectiveLocked) {
            if (app.passwordHash.isBlank() && !wantsNewPwd) {
                scope.launch {
                    snackbarHostState.showSnackbar("Escribe y confirma la contraseña que quieres ponerle a esta app (mín. 4 caracteres).")
                }
                return
            }
            if (wantsNewPwd) {
                if (newAppPassword.length < 4) {
                    scope.launch {
                        snackbarHostState.showSnackbar("La contraseña de la app debe tener al menos 4 caracteres.")
                    }
                    return
                }
                if (newAppPassword != confirmAppPassword) {
                    scope.launch {
                        snackbarHostState.showSnackbar("La contraseña y la confirmación no coinciden.")
                    }
                    return
                }
            }
        }

        if (biometricSupported) {
            viewModel.setBiometricEnabled(biometricEnabled)
        }

        val cleanName = draftDisplayName.trim().ifBlank { app.displayName }
        val pwdToSave = if (effectiveLocked && newAppPassword.isNotBlank()) newAppPassword else null

        viewModel.customizePrivateApp(
            appId = app.id,
            displayName = cleanName,
            customIconKey = draftIconKey,
            isPasswordLocked = effectiveLocked,
            newPassword = pwdToSave,
            clearCustomPassword = !effectiveLocked
        ) { updated ->
            newAppPassword = ""
            confirmAppPassword = ""
            draftLocked = updated?.isPasswordLocked ?: effectiveLocked
            if (updated == null) return@customizePrivateApp
            AppLockerHelper.syncLockerServiceState(context)

            if (createShortcutOnHome) {
                val shortcutRes = iconManager.requestDisguisedAppShortcut(
                    appId = updated.id,
                    visibleLabel = updated.displayName,
                    customIconKey = updated.customIconKey,
                    fallbackPackageName = if (updated.isWebApp) null else updated.packageName
                )
                scope.launch {
                    when (shortcutRes) {
                        is IconApplyResult.ShortcutPinned -> snackbarHostState.showSnackbar(
                            "Icono guardado y acceso disfrazado \"${shortcutRes.label}\" enviado al inicio."
                        )
                        is IconApplyResult.UnsupportedOrFailed -> snackbarHostState.showSnackbar(
                            shortcutRes.message
                        )
                        else -> Unit
                    }
                }
            } else {
                val missingSysPerms = !updated.isWebApp && updated.isPasswordLocked &&
                    !AppLockerHelper.hasAllSystemLockPermissions(context)
                if (missingSysPerms) {
                    permissionWizardAppName = updated.displayName
                } else {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (updated.isPasswordLocked) {
                                "\"${updated.displayName}\" protegida con tu contraseña e icono personalizado."
                            } else {
                                "Cambios de \"${updated.displayName}\" guardados correctamente."
                            }
                        )
                    }
                }
            }
        }
    }

    // 1. Selector de App a personalizar o proteger
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AppSectionCardBg,
        border = BorderStroke(1.dp, AppPurpleBorder.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppPurpleAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Apps, contentDescription = null, tint = AppPurpleBright, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Elige la app a personalizar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                OutlinedButton(
                    onClick = {
                        viewModel.loadInstalledApps()
                        showAddAppDialog = true
                    },
                    border = BorderStroke(1.dp, AppPurpleBorder),
                    modifier = Modifier.testTag("per_app_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppPurpleBright)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Agregar app", color = AppPurpleBright, maxLines = 1)
                }
            }

            if (savedApps.isEmpty()) {
                Text(
                    text = "Selecciona una aplicación de tu teléfono (o agrega una Web App) para cambiarle el icono y ponerle tu propia contraseña:",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4B5FD)
                )

                if (installedApps.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        installedApps.take(12).forEach { info ->
                            val bmp = remember(info.packageName) { drawableToBitmap(info.icon) }
                            Surface(
                                onClick = {
                                    viewModel.saveInstalledApp(
                                        packageName = info.packageName,
                                        displayName = info.label,
                                        requestSystemHide = false
                                    ) { newId ->
                                        selectedAppId = newId
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF191628),
                                border = BorderStroke(0.9.dp, Color(0xFF2D2744)),
                                modifier = Modifier.width(96.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = info.label,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Text(
                                        text = info.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    savedApps.forEach { app ->
                        val isSelected = app.id == selectedApp?.id
                        val tileBitmap = remember(app.id, app.customIconKey, app.packageName, app.isWebApp) {
                            iconManager.loadCustomAppIconBitmap(app.customIconKey)
                                ?: if (!app.isWebApp) {
                                    runCatching {
                                        drawableToBitmap(context.packageManager.getApplicationIcon(app.packageName))
                                    }.getOrNull()
                                } else null
                        }
                        Surface(
                            onClick = { selectedAppId = app.id },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) AppPurpleAccent.copy(alpha = 0.28f) else Color(0xFF191628),
                            border = BorderStroke(
                                if (isSelected) 1.6.dp else 0.9.dp,
                                if (isSelected) AppPurpleBright else Color(0xFF2D2744)
                            ),
                            modifier = Modifier
                                .width(104.dp)
                                .testTag("select_private_app_${app.id}")
                        ) {
                            Box(modifier = Modifier.padding(10.dp)) {
                                if (app.isPasswordLocked) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Protegida con contraseña",
                                        tint = AppPurpleBright,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(14.dp)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    AppIconVisual(
                                        customIconKey = app.customIconKey,
                                        fallbackPackageName = if (app.isWebApp) null else app.packageName,
                                        isWebApp = app.isWebApp,
                                        preloadedBitmap = tileBitmap,
                                        sizeDp = 44
                                    )
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedApp != null) {
        // 2. ICONO PERSONALIZADO SOLO PARA ESTA APP
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AppSectionCardBg,
            border = BorderStroke(1.dp, AppPurpleBorder.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppPurpleAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = AppPurpleBright, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Cambiar icono a ${selectedApp.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Live Preview Card
                val previewBitmap = remember(draftIconKey, selectedApp.packageName, selectedApp.isWebApp) {
                    iconManager.loadCustomAppIconBitmap(draftIconKey)
                        ?: if (!selectedApp.isWebApp) {
                            runCatching {
                                drawableToBitmap(context.packageManager.getApplicationIcon(selectedApp.packageName))
                            }.getOrNull()
                        } else null
                }

                Surface(
                    color = Color(0xFF0A0912),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AppPurpleBorder.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_app_preview_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(88.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                AppIconVisual(
                                    customIconKey = draftIconKey,
                                    fallbackPackageName = if (selectedApp.isWebApp) null else selectedApp.packageName,
                                    isWebApp = selectedApp.isWebApp,
                                    preloadedBitmap = previewBitmap,
                                    sizeDp = 64
                                )
                                if (draftLocked || newAppPassword.isNotBlank()) {
                                    Surface(
                                        color = AppPurpleBright,
                                        shape = CircleShape,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "App bloqueada",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = draftDisplayName.ifBlank { selectedApp.displayName },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Vista previa del icono",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (draftLocked || newAppPassword.isNotBlank()) {
                                    "Protección: Con tu contraseña 🔐"
                                } else {
                                    "Protección: Sin contraseña en esta app"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (draftLocked || newAppPassword.isNotBlank()) AppColors.SuccessGreen else Color(0xFFC4B5FD)
                            )
                            Text(
                                text = "Este icono y nombre son exclusivamente para esta aplicación${if (pinShortcutSupported) " y puedes fijar su acceso disfrazado al inicio." else "."}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconOptionTile(
                        label = "Original",
                        icon = Icons.Default.Apps,
                        selected = draftIconKey.isBlank(),
                        tag = "per_app_icon_original",
                        onClick = { draftIconKey = "" }
                    )

                    LauncherIconPreset.entries.forEach { preset ->
                        if (preset == LauncherIconPreset.CUSTOM_GALLERY) {
                            IconOptionTile(
                                label = "Galería",
                                icon = Icons.Default.PhotoLibrary,
                                selected = draftIconKey.startsWith(AppAliasIconManager.ICON_PREFIX_FILE),
                                tag = "per_app_icon_gallery",
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        } else {
                            val key = AppAliasIconManager.presetToIconKey(preset)
                            val vec = when (preset) {
                                LauncherIconPreset.CALCULATOR -> Icons.Default.Calculate
                                LauncherIconPreset.CALENDAR -> Icons.Default.CalendarMonth
                                LauncherIconPreset.NOTES -> Icons.Default.Description
                                LauncherIconPreset.MUSIC -> Icons.Default.MusicNote
                                LauncherIconPreset.CAMERA -> Icons.Default.CameraAlt
                                LauncherIconPreset.TOOLS -> Icons.Default.Build
                                LauncherIconPreset.CUSTOM_GALLERY -> Icons.Default.PhotoLibrary
                            }
                            IconOptionTile(
                                label = preset.displayName,
                                icon = vec,
                                selected = draftIconKey == key,
                                tag = "per_app_icon_${preset.name.lowercase()}",
                                onClick = {
                                    draftIconKey = key
                                    if (draftDisplayName == selectedApp.displayName || LauncherIconPreset.entries.any { it.defaultLauncherLabel == draftDisplayName }) {
                                        draftDisplayName = preset.defaultLauncherLabel
                                    }
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = draftDisplayName,
                    onValueChange = { if (it.length <= 28) draftDisplayName = it },
                    label = { Text("Nombre personalizado para esta app") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_app_name_input")
                )

                Text(
                    text = "Nota honesta de Android: el icono original del sistema de apps externas no puede ser reemplazado por otra aplicación. CAMBIAR ICONO personaliza esta app en tu bóveda y crea en el inicio un acceso disfrazado protegido con tu contraseña.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8)
                )

                Button(
                    onClick = { persistAppChanges(createShortcutOnHome = true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppPurpleAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_change_app_icon")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CAMBIAR ICONO", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. CONTRASEÑA ESCRITA POR EL USUARIO SOLO PARA ESTA APP
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AppSectionCardBg,
            border = BorderStroke(1.dp, AppPurpleBorder.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppPurpleAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = AppPurpleBright, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Contraseña para ${selectedApp.displayName} 🔐",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "Escribe tú mismo la contraseña para bloquear esta app. Nadie podrá abrirla desde tu bóveda ni desde su acceso disfrazado sin ingresarla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4B5FD)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Poner contraseña a esta app",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Se pide la contraseña antes de abrir la aplicación",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Switch(
                        checked = draftLocked,
                        onCheckedChange = { enabled ->
                            draftLocked = enabled
                            if (!enabled) {
                                newAppPassword = ""
                                confirmAppPassword = ""
                            }
                        },
                        modifier = Modifier.testTag("switch_per_app_lock")
                    )
                }

                if (selectedApp.passwordHash.isNotBlank() && draftLocked) {
                    Surface(
                        color = AppColors.SuccessGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, AppColors.SuccessGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AppColors.SuccessGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Esta app ya tiene tu contraseña cifrada (PBKDF2-SHA256, sin texto plano). Escribe una nueva solo si deseas cambiarla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = newAppPassword,
                    onValueChange = {
                        newAppPassword = it
                        if (it.isNotEmpty()) draftLocked = true
                    },
                    label = {
                        Text(
                            if (selectedApp.passwordHash.isNotBlank()) "Cambiar contraseña de esta app"
                            else "Escribe la contraseña para esta app (mín. 4)"
                        )
                    },
                    visualTransformation = if (showAppPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showAppPassword = !showAppPassword }) {
                            Icon(
                                if (showAppPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Mostrar contraseña"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_app_password_field")
                )

                OutlinedTextField(
                    value = confirmAppPassword,
                    onValueChange = {
                        confirmAppPassword = it
                        if (it.isNotEmpty()) draftLocked = true
                    },
                    label = { Text("Confirmar contraseña de esta app") },
                    visualTransformation = if (showAppPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("per_app_confirm_password_field")
                )

                if (biometricSupported && draftLocked) {
                    HorizontalDivider(color = Color(0xFF2D2744))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = AppPurpleBright, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Desbloquear también con huella", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text("Permite abrir tus apps protegidas con tu huella digital", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { biometricEnabled = it },
                            modifier = Modifier.testTag("switch_per_app_biometric")
                        )
                    }
                }

                if (!selectedApp.isWebApp && draftLocked) {
                    HorizontalDivider(color = Color(0xFF2D2744))
                    val allSysReady = hasUsageAccess && hasOverlayPerm
                    Surface(
                        color = if (allSysReady) AppColors.SuccessGreen.copy(alpha = 0.12f) else Color(0xFF191628),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            0.9.dp,
                            if (allSysReady) AppColors.SuccessGreen.copy(alpha = 0.5f) else AppPurpleBorder.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("external_app_lock_permissions_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Bloqueo al abrir desde la pantalla principal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (allSysReady) {
                                    "Activo: Android pedirá contraseña también cuando abras ${selectedApp.displayName} desde el inicio o cajón de apps."
                                } else {
                                    "Para pedir contraseña incluso cuando abras ${selectedApp.displayName} desde fuera de Espacio Privado, concede estos permisos:"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (allSysReady) AppColors.SuccessGreen else Color(0xFFC4B5FD)
                            )

                            if (!hasUsageAccess) {
                                OutlinedButton(
                                    onClick = { AppLockerHelper.openUsageAccessSettings(context) },
                                    border = BorderStroke(1.dp, AppPurpleBright),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_grant_usage_access")
                                ) {
                                    Text("1. Permitir Acceso de uso", color = Color.White)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Surface(
                                        color = AppColors.WarningAmber.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.8.dp, AppColors.WarningAmber.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Text(
                                                text = "¿El botón sale gris ('configuración restringida')? Abre Info de la app → toca los 3 puntos (⋮) arriba a la derecha → \"Permitir ajustes restringidos\" y vuelve aquí.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFFDE68A)
                                            )
                                            OutlinedButton(
                                                onClick = { AppLockerHelper.openAppDetailsSettings(context) },
                                                border = BorderStroke(1.dp, AppColors.WarningAmber),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("btn_open_app_info_restricted")
                                            ) {
                                                Text("Desbloquear en Info de la app (⋮)", color = Color(0xFFFDE68A))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "✓ 1. Acceso de uso concedido",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppColors.SuccessGreen
                                )
                            }

                            if (!hasOverlayPerm) {
                                OutlinedButton(
                                    onClick = { AppLockerHelper.openOverlaySettings(context) },
                                    border = BorderStroke(1.dp, AppPurpleBright),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_grant_overlay")
                                ) {
                                    Text("2. Permitir Mostrar sobre otras apps", color = Color.White)
                                }
                            } else {
                                Text(
                                    text = "✓ 2. Mostrar sobre otras apps concedido",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppColors.SuccessGreen
                                )
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPerm) {
                                OutlinedButton(
                                    onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    border = BorderStroke(1.dp, AppPurpleBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_grant_notifications")
                                ) {
                                    Text("3. Permitir Notificación de protección", color = Color.White)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { persistAppChanges(createShortcutOnHome = false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppPurpleBright,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_save_app_personalization")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("GUARDAR CAMBIOS", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showAddAppDialog) {
        AddPrivateAppDialog(
            installedApps = installedApps,
            report = privacyReport,
            onAddInstalled = { info, alias, requestHide, initialPassword ->
                viewModel.saveInstalledApp(info.packageName, alias, requestHide) { newId ->
                    selectedAppId = newId
                    if (!initialPassword.isNullOrBlank()) {
                        val label = alias.ifBlank { info.label }
                        viewModel.customizePrivateApp(
                            appId = newId,
                            displayName = label,
                            customIconKey = "",
                            isPasswordLocked = true,
                            newPassword = initialPassword,
                            clearCustomPassword = false
                        ) {
                            if (!AppLockerHelper.hasAllSystemLockPermissions(context)) {
                                permissionWizardAppName = label
                            }
                        }
                    }
                }
                showAddAppDialog = false
            },
            onAddWebApp = { name, url, initialPassword ->
                viewModel.saveWebApp(name, url) { newId ->
                    selectedAppId = newId
                    if (!initialPassword.isNullOrBlank()) {
                        viewModel.customizePrivateApp(
                            appId = newId,
                            displayName = name,
                            customIconKey = "",
                            isPasswordLocked = true,
                            newPassword = initialPassword,
                            clearCustomPassword = false
                        )
                    }
                }
                showAddAppDialog = false
            },
            onOpenPrivacyGuide = {
                showAddAppDialog = false
                onOpenPrivacyGuide()
            },
            onDismiss = { showAddAppDialog = false }
        )
    }

    permissionWizardAppName?.let { targetAppName ->
        SystemLockPermissionDialog(
            appName = targetAppName,
            onDismiss = {
                permissionWizardAppName = null
                hasUsageAccess = AppLockerHelper.hasUsageStatsPermission(context)
                hasOverlayPerm = AppLockerHelper.hasOverlayPermission(context)
                AppLockerHelper.syncLockerServiceState(context)
            }
        )
    }
}

@Composable
private fun IconOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) AppPurpleAccent.copy(alpha = 0.24f) else Color(0xFF191628),
        border = BorderStroke(
            if (selected) 1.6.dp else 0.9.dp,
            if (selected) AppPurpleBright else Color(0xFF2D2744)
        ),
        modifier = Modifier
            .width(92.dp)
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) Brush.linearGradient(listOf(AppPurpleAccent, AppPurpleBright))
                        else Brush.linearGradient(listOf(Color(0xFF231E3A), Color(0xFF1A162D)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White else Color(0xFFCBD5E1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AppIconVisual(
    customIconKey: String,
    fallbackPackageName: String?,
    isWebApp: Boolean,
    preloadedBitmap: Bitmap? = null,
    sizeDp: Int = 46
) {
    val context = LocalContext.current
    val iconManager = remember { AppAliasIconManager(context) }
    val preset = remember(customIconKey) { AppAliasIconManager.iconKeyToPreset(customIconKey) }
    val resolvedBitmap = remember(preloadedBitmap, customIconKey, fallbackPackageName, isWebApp) {
        preloadedBitmap ?: when {
            customIconKey.startsWith(AppAliasIconManager.ICON_PREFIX_FILE) ->
                iconManager.loadCustomAppIconBitmap(customIconKey)
            preset != null -> null
            !isWebApp && !fallbackPackageName.isNullOrBlank() ->
                runCatching {
                    drawableToBitmap(context.packageManager.getApplicationIcon(fallbackPackageName))
                }.getOrNull()
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(Color(0xFF1C192B))
            .border(1.dp, AppPurpleAccent.copy(alpha = 0.5f), RoundedCornerShape((sizeDp * 0.28f).dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            resolvedBitmap != null -> Image(
                bitmap = resolvedBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            preset != null -> Image(
                painter = painterResource(id = preset.iconRes),
                contentDescription = preset.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(AppPurpleAccent, AppPurpleBright))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isWebApp) Icons.Default.Language else Icons.Default.Apps,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((sizeDp * 0.5f).dp)
                )
            }
        }
    }
}

@Composable
fun AppUnlockPromptDialog(
    app: PrivateAppEntity,
    securityPrefs: SecurityPrefsManager,
    biometricEnabled: Boolean,
    onVerifyAppPassword: (PrivateAppEntity, String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricReady = remember(biometricEnabled) {
        biometricEnabled && activity != null && BiometricHelper.isBiometricAvailable(context)
    }

    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val hasOwnPassword = app.passwordHash.isNotBlank()

    LaunchedEffect(app.id) {
        if (biometricReady && activity != null) {
            BiometricHelper.showBiometricPrompt(
                activity = activity,
                title = "Abrir ${app.displayName}",
                subtitle = "Confirma tu identidad para continuar",
                negativeButtonText = "Usar contraseña",
                onSuccess = onUnlocked,
                onError = { errorText = it }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSectionCardBg,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconVisual(
                    customIconKey = app.customIconKey,
                    fallbackPackageName = if (app.isWebApp) null else app.packageName,
                    isWebApp = app.isWebApp,
                    sizeDp = 44
                )
                Column {
                    Text(app.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (hasOwnPassword) "App bloqueada con tu contraseña" else "App protegida",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppPurpleBright
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it; errorText = null },
                    label = {
                        Text("Contraseña de ${app.displayName}")
                    },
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
                        .testTag("per_app_unlock_input")
                )

                errorText?.let {
                    Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                }

                if (biometricReady && activity != null) {
                    OutlinedButton(
                        onClick = {
                            BiometricHelper.showBiometricPrompt(
                                activity = activity,
                                title = "Abrir ${app.displayName}",
                                subtitle = "Usa tu huella digital",
                                negativeButtonText = "Cancelar",
                                onSuccess = onUnlocked,
                                onError = { errorText = it }
                            )
                        },
                        border = BorderStroke(1.dp, AppPurpleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = AppPurpleBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Desbloquear con huella", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unlocked = if (hasOwnPassword) {
                        onVerifyAppPassword(app, passwordInput)
                    } else {
                        securityPrefs.verifyPassword(passwordInput) || securityPrefs.verifyPin(passwordInput)
                    }
                    if (unlocked) {
                        onUnlocked()
                    } else {
                        errorText = "Contraseña incorrecta"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppPurpleAccent, contentColor = Color.White),
                modifier = Modifier.testTag("per_app_unlock_confirm")
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Desbloquear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color(0xFFCBD5E1))
            }
        }
    )
}
