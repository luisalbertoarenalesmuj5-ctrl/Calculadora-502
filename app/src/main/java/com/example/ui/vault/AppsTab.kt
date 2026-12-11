package com.example.ui.vault

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrivateAppEntity
import com.example.security.AppProtectionStatus
import com.example.security.AppVerificationResult
import com.example.security.DevicePrivacyReport
import com.example.security.SecurityPrefsManager
import com.example.ui.theme.AppColors
import com.example.ui.theme.LocalBrandPalette

@Composable
fun AppsTab(
    viewModel: VaultViewModel,
    securityPrefs: SecurityPrefsManager,
    biometricEnabled: Boolean,
    onCustomizeApp: (PrivateAppEntity) -> Unit,
    onRequestCreateFolder: () -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val savedApps by viewModel.privateApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val privacyReport by viewModel.devicePrivacyReport.collectAsStateWithLifecycle()
    val verificationMap by viewModel.verificationMap.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.syncAppsState()
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showPrivacyGuideDialog by remember { mutableStateOf(false) }
    var activeWebApp by remember { mutableStateOf<PrivateAppEntity?>(null) }
    var selectedAppForOptions by remember { mutableStateOf<PrivateAppEntity?>(null) }
    var pendingUnlockApp by remember { mutableStateOf<PrivateAppEntity?>(null) }

    fun launchOrOpenApp(app: PrivateAppEntity) {
        if (app.isWebApp) {
            activeWebApp = app
        } else {
            val ok = viewModel.launchInstalledPrivateApp(app)
            if (!ok) selectedAppForOptions = app
        }
    }

    fun requestOpenApp(app: PrivateAppEntity) {
        if (app.isPasswordLocked) {
            pendingUnlockApp = app
        } else {
            launchOrOpenApp(app)
        }
    }

    val filteredApps = remember(savedApps, selectedFolderId) {
        if (selectedFolderId == null) savedApps else savedApps.filter { it.folderId == selectedFolderId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FolderFilterBar(
                folders = folders,
                selectedFolderId = selectedFolderId,
                onSelectFolder = { viewModel.selectFolder(it) },
                onCreateFolder = onRequestCreateFolder
            )

            // Real Device Capability & Verification Status Banner (never simulates hiding!)
            PrivacyCapabilityBanner(
                report = privacyReport,
                onSync = { viewModel.syncAppsState() },
                onShowGuide = { showPrivacyGuideDialog = true }
            )

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = brand.operatorBg,
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Apps,
                                    contentDescription = null,
                                    tint = brand.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Sin aplicaciones en el Espacio Privado",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (privacyReport.canHideInstalledAppsFromCalculator) {
                                "Las apps instaladas o Web Apps que agregues aquí quedarán aisladas y verificadas automáticamente."
                            } else {
                                "Agrega Web Apps privadas (estado PROTEGIDA, 100% aisladas sin ícono en el inicio) o registra apps del teléfono con comprobación real de estado."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                viewModel.loadInstalledApps()
                                showAddDialog = true
                            },
                            modifier = Modifier.testTag("apps_empty_add_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Agregar app o Web App")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(148.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredApps, key = { it.id }) { app ->
                        val verification = verificationMap[app.id]
                        val status = verification?.status ?: AppProtectionStatus.fromStored(app.lastVerifiedStatus)
                        // Safety invariant in UI too: never display PROTEGIDA if launcher verification sees it outside!
                        val safeStatus = if (!app.isWebApp && verification?.isVisibleInLauncher == true && status == AppProtectionStatus.PROTEGIDA) {
                            AppProtectionStatus.NO_OCULTA
                        } else {
                            status
                        }
                        PrivateAppTile(
                            app = app,
                            status = safeStatus,
                            verification = verification,
                            onLaunch = { requestOpenApp(app) },
                            onOptions = { selectedAppForOptions = app }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                viewModel.loadInstalledApps()
                showAddDialog = true
            },
            containerColor = brand.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("apps_fab_add")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Agregar app al espacio privado")
        }
    }

    if (showAddDialog) {
        AddPrivateAppDialog(
            installedApps = installedApps,
            report = privacyReport,
            onAddInstalled = { info, alias, requestHide, initialPassword ->
                viewModel.saveInstalledApp(info.packageName, alias, requestHide) { newId ->
                    if (!initialPassword.isNullOrBlank()) {
                        viewModel.customizePrivateApp(
                            appId = newId,
                            displayName = alias.ifBlank { info.label },
                            customIconKey = "",
                            isPasswordLocked = true,
                            newPassword = initialPassword,
                            clearCustomPassword = false
                        )
                    }
                }
                showAddDialog = false
            },
            onAddWebApp = { name, url, initialPassword ->
                viewModel.saveWebApp(name, url) { newId ->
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
                showAddDialog = false
            },
            onOpenPrivacyGuide = {
                showAddDialog = false
                showPrivacyGuideDialog = true
            },
            onDismiss = { showAddDialog = false }
        )
    }

    if (showPrivacyGuideDialog) {
        AndroidPrivacyGuideDialog(
            report = privacyReport,
            onOpenSecuritySettings = { viewModel.openAndroidSecuritySettings() },
            onOpenSamsungSecureFolder = { viewModel.openSamsungSecureFolderOrSettings() },
            onDismiss = { showPrivacyGuideDialog = false }
        )
    }

    selectedAppForOptions?.let { app ->
        val latestApp = savedApps.find { it.id == app.id } ?: app
        val verification = verificationMap[latestApp.id]
        AppDetailsAndVerificationDialog(
            app = latestApp,
            verification = verification,
            report = privacyReport,
            onVerifyNow = { viewModel.verifySingleApp(latestApp) },
            onLaunchApp = {
                selectedAppForOptions = null
                requestOpenApp(latestApp)
            },
            onCustomizeIconAndPassword = {
                selectedAppForOptions = null
                onCustomizeApp(latestApp)
            },
            onToggleHideMode = { requestHide ->
                viewModel.updateAppHideMode(latestApp, requestHide)
            },
            onOpenAndroidAppSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", latestApp.packageName, null)
                }
                runCatching { context.startActivity(intent) }
                selectedAppForOptions = null
            },
            onOpenPrivacyGuide = {
                selectedAppForOptions = null
                showPrivacyGuideDialog = true
            },
            onRemove = {
                viewModel.deletePrivateApp(latestApp)
                selectedAppForOptions = null
            },
            onDismiss = { selectedAppForOptions = null }
        )
    }

    pendingUnlockApp?.let { lockedApp ->
        AppUnlockPromptDialog(
            app = lockedApp,
            securityPrefs = securityPrefs,
            biometricEnabled = biometricEnabled,
            onVerifyAppPassword = { target, pwd -> viewModel.verifyPrivateAppPassword(target, pwd) },
            onUnlocked = {
                pendingUnlockApp = null
                launchOrOpenApp(lockedApp)
            },
            onDismiss = { pendingUnlockApp = null }
        )
    }

    activeWebApp?.let { webApp ->
        Dialog(
            onDismissRequest = { activeWebApp = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { activeWebApp = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar Web App")
                        }
                        Text(
                            text = "${webApp.displayName} (PROTEGIDA)",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PrivateBrowserTab(initialUrl = webApp.webUrl)
                }
            }
        }
    }
}

@Composable
private fun PrivacyCapabilityBanner(
    report: DevicePrivacyReport,
    onSync: () -> Unit,
    onShowGuide: () -> Unit
) {
    val brand = LocalBrandPalette.current
    val isSystemHideActive = report.canHideInstalledAppsFromCalculator
    val accent = if (isSystemHideActive) AppColors.SuccessGreen else brand.primary

    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.40f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("privacy_capability_banner")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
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
                    Icon(
                        imageVector = if (isSystemHideActive) Icons.Default.Shield else Icons.Default.Info,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Android ${report.androidRelease} • ${report.manufacturer}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onSync,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("apps_sync_button")
                ) {
                    Icon(
                        Icons.Default.Sync,
                        contentDescription = "Comprobar estado de aplicaciones",
                        tint = brand.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (isSystemHideActive) {
                    "Aislamiento de sistema activo mediante permiso administrativo. Las apps agregadas con ocultación desaparecen del inicio."
                } else {
                    "Android estándar no permite a una app ocultar otras apps instaladas del inicio. Usa Web Apps aisladas (PROTEGIDA) o las opciones nativas de privacidad de tu teléfono."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onShowGuide,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("privacy_guide_button")
                ) {
                    Text(
                        text = when {
                            report.isSamsungDevice -> "Guía Samsung Carpeta Segura y privacidad →"
                            report.supportsNativeAndroidPrivateSpace -> "Guía Espacio privado Android ${report.androidRelease} →"
                            else -> "Diagnóstico y opciones nativas →"
                        },
                        color = brand.primary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivateAppTile(
    app: PrivateAppEntity,
    status: AppProtectionStatus,
    verification: AppVerificationResult?,
    onLaunch: () -> Unit,
    onOptions: () -> Unit
) {
    val brand = LocalBrandPalette.current
    val accent = statusColorFor(status)

    Surface(
        onClick = onLaunch,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("private_app_tile_${app.id}")
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            if (app.isPasswordLocked) {
                Surface(
                    color = brand.primary.copy(alpha = 0.22f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Protegida con contraseña",
                            tint = brand.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOptions,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .testTag("private_app_options_${app.id}")
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Estado y opciones de ${app.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                AppIconVisual(
                    customIconKey = app.customIconKey,
                    fallbackPackageName = if (app.isWebApp) null else app.packageName,
                    isWebApp = app.isWebApp,
                    sizeDp = 46
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                ProtectionStatusBadge(status = status)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        app.isWebApp -> "Aislada en bóveda"
                        verification?.isVisibleInLauncher == true && status != AppProtectionStatus.NO_OCULTA ->
                            "Visible en inicio"
                        else -> when (status) {
                            AppProtectionStatus.PROTEGIDA -> "Oculta del inicio"
                            AppProtectionStatus.AGREGADA -> "Solo en Calculator"
                            AppProtectionStatus.NO_OCULTA -> "Visible en inicio"
                            AppProtectionStatus.NO_COMPATIBLE -> "Sin permiso sistema"
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

internal fun drawableToBitmap(drawable: Drawable): Bitmap {
    val w = drawable.intrinsicWidth.coerceIn(48, 128)
    val h = drawable.intrinsicHeight.coerceIn(48, 128)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
