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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrivateAppEntity
import com.example.data.repository.InstalledAppInfo
import com.example.security.SystemHideCapabilities
import com.example.ui.theme.AppColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrandPalette

@Composable
fun AppsTab(
    viewModel: VaultViewModel,
    onRequestCreateFolder: () -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val savedApps by viewModel.privateApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val capabilities by viewModel.systemHideCapabilities.collectAsStateWithLifecycle()
    val hiddenStatusMap by viewModel.hiddenStatusMap.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.syncAppsState()
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showCapabilityDialog by remember { mutableStateOf(false) }
    var activeWebApp by remember { mutableStateOf<PrivateAppEntity?>(null) }
    var selectedAppForOptions by remember { mutableStateOf<PrivateAppEntity?>(null) }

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

            // Honest Android System Status Banner (never simulates hiding!)
            SystemHideStatusBanner(
                capabilities = capabilities,
                onSync = { viewModel.syncAppsState() },
                onShowGuide = { showCapabilityDialog = true }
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
                            text = "Sin apps privadas guardadas",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (capabilities.canHideSystemApps) {
                                "Las apps instaladas que agregues se ocultarán permanentemente del menú del teléfono hasta que las restaures aquí."
                            } else {
                                "Agrega Web Apps privadas (100% ocultas del sistema) o guarda accesos de apps del teléfono."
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
                    columns = GridCells.Adaptive(112.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredApps, key = { it.id }) { app ->
                        val isHiddenInSystem = if (app.isWebApp) true else (hiddenStatusMap[app.packageName] == true)
                        PrivateAppTile(
                            app = app,
                            isHiddenInSystem = isHiddenInSystem,
                            onLaunch = {
                                if (app.isWebApp) {
                                    activeWebApp = app
                                } else {
                                    val ok = viewModel.launchInstalledPrivateApp(app)
                                    if (!ok) selectedAppForOptions = app
                                }
                            },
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
            canHideInSystem = capabilities.canHideSystemApps,
            onAddInstalled = { info, alias ->
                viewModel.saveInstalledApp(info.packageName, alias)
                showAddDialog = false
            },
            onAddWebApp = { name, url ->
                viewModel.saveWebApp(name, url)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    if (showCapabilityDialog) {
        DeviceOwnerGuideDialog(
            capabilities = capabilities,
            onOpenAndroidSecurity = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                }
            },
            onDismiss = { showCapabilityDialog = false }
        )
    }

    selectedAppForOptions?.let { app ->
        val isHiddenInSystem = !app.isWebApp && (hiddenStatusMap[app.packageName] == true)
        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            title = { Text(app.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            app.isWebApp -> "Web App privada (${app.webUrl}). Se ejecuta aislada dentro de esta bóveda y no existe en la pantalla de inicio."
                            isHiddenInSystem -> "Paquete: ${app.packageName}\nEstado: OCULTA permanentemente en el sistema (Device Owner)."
                            else -> "Paquete: ${app.packageName}\nEstado: Visible en el lanzador del teléfono. Android no permite ocultarla sin privilegios de Propietario de Dispositivo (Device Owner)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!app.isWebApp) {
                        Button(
                            onClick = {
                                viewModel.launchInstalledPrivateApp(app)
                                selectedAppForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir aplicación")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", app.packageName, null)
                                }
                                context.startActivity(intent)
                                selectedAppForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ajustes en Android")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePrivateApp(app)
                        selectedAppForOptions = null
                    }
                ) {
                    Text(
                        if (isHiddenInSystem) "Restaurar al sistema y quitar" else "Quitar de la bóveda",
                        color = AppColors.DangerRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAppForOptions = null }) { Text("Cerrar") }
            }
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
                            text = "${webApp.displayName} (Oculta)",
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
private fun SystemHideStatusBanner(
    capabilities: SystemHideCapabilities,
    onSync: () -> Unit,
    onShowGuide: () -> Unit
) {
    val brand = LocalBrandPalette.current
    val isRealHideActive = capabilities.canHideSystemApps
    val accent = if (isRealHideActive) AppColors.SuccessGreen else AppColors.WarningAmber

    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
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
                        imageVector = if (isRealHideActive) Icons.Default.Shield else Icons.Default.Info,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isRealHideActive) {
                            "Ocultamiento real activo (Device Owner)"
                        } else {
                            "Limitación de Android estándar"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
                IconButton(onClick = onSync, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Sync,
                        contentDescription = "Sincronizar estado",
                        tint = brand.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (isRealHideActive) {
                    "Las apps agregadas desaparecen del menú del teléfono de forma permanente tras cerrar o reiniciar."
                } else {
                    "Sin permisos Device Owner (MDM), Android impide a una app ocultar otras apps ya instaladas en el inicio. Usa Web Apps privadas (100% ocultas) o activa Device Owner."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isRealHideActive) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onShowGuide,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Ver cómo activar ocultamiento real →", color = brand.primary)
                }
            }
        }
    }
}

@Composable
private fun DeviceOwnerGuideDialog(
    capabilities: SystemHideCapabilities,
    onOpenAndroidSecurity: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val adbCommand = "adb shell dpm set-device-owner ${capabilities.adminComponentShortName}"
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ocultamiento real en Android") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Por seguridad del sistema operativo, Android solo permite usar DevicePolicyManager.setApplicationHidden() para desaparecer apps del escritorio cuando Calculator es Propietario de Dispositivo (Device Owner).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "1. En un teléfono sin cuentas activas o de pruebas, activa Depuración USB y ejecuta:",
                    style = MaterialTheme.typography.labelLarge
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = adbCommand,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(adbCommand))
                            copied = true
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar comando")
                        }
                    }
                }
                if (copied) {
                    Text("Comando copiado", color = AppColors.SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = "2. En Android 15+ también puedes usar el \"Espacio privado\" nativo desde Ajustes → Seguridad.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onOpenAndroidSecurity) {
                Text("Ajustes de seguridad")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun PrivateAppTile(
    app: PrivateAppEntity,
    isHiddenInSystem: Boolean,
    onLaunch: () -> Unit,
    onOptions: () -> Unit
) {
    val context = LocalContext.current
    val brand = LocalBrandPalette.current
    val iconBitmap = remember(app.packageName, app.isWebApp) {
        if (app.isWebApp) null
        else runCatching {
            drawableToBitmap(context.packageManager.getApplicationIcon(app.packageName))
        }.getOrNull()
    }

    Surface(
        onClick = onLaunch,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            0.9.dp,
            if (isHiddenInSystem) AppColors.SuccessGreen.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            IconButton(
                onClick = onOptions,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Opciones de ${app.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap.asImageBitmap(),
                        contentDescription = app.displayName,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(brand.equalsStart, brand.equalsEnd))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (app.isWebApp) Icons.Default.Language else Icons.Default.OpenInNew,
                            contentDescription = app.displayName,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (isHiddenInSystem) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = if (isHiddenInSystem) AppColors.SuccessGreen else AppColors.WarningAmber,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = when {
                            app.isWebApp -> "Oculta (Web)"
                            isHiddenInSystem -> "Oculta real"
                            else -> "Solo acceso"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isHiddenInSystem) AppColors.SuccessGreen else AppColors.WarningAmber
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPrivateAppDialog(
    installedApps: List<InstalledAppInfo>,
    canHideInSystem: Boolean,
    onAddInstalled: (InstalledAppInfo, String) -> Unit,
    onAddWebApp: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(if (canHideInSystem) 0 else 1) }
    var search by remember { mutableStateOf("") }
    var selectedInstalled by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var aliasInput by remember { mutableStateOf("") }

    var webName by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("") }

    val filteredInstalled = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar al Espacio Privado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Del teléfono") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Web App oculta") })
                }

                if (tab == 0) {
                    if (!canHideInSystem) {
                        Text(
                            text = "Aviso: Sin Device Owner, Android no permite ocultar estas apps de tu pantalla de inicio; solo se guardará un acceso en tu bóveda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.WarningAmber
                        )
                    }
                    if (selectedInstalled != null) {
                        val picked = selectedInstalled!!
                        Text(
                            text = "App seleccionada: ${picked.label}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = aliasInput,
                            onValueChange = { aliasInput = it },
                            label = { Text("Nombre en la bóveda (alias discreto)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { selectedInstalled = null }) { Text("Cambiar app") }
                            Button(onClick = { onAddInstalled(picked, aliasInput) }) {
                                Text(if (canHideInSystem) "Ocultar y guardar" else "Guardar acceso")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Buscar aplicación instalada...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (filteredInstalled.isEmpty()) {
                            Text(
                                text = "No hay más aplicaciones disponibles para agregar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredInstalled, key = { it.packageName }) { app ->
                                    val bmp = remember(app.packageName) { drawableToBitmap(app.icon) }
                                    Surface(
                                        onClick = {
                                            selectedInstalled = app
                                            aliasInput = app.label
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    app.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Las Web Apps corren 100% ocultas dentro de la bóveda sin aparecer en Android:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Instagram" to "https://www.instagram.com",
                            "Telegram" to "https://web.telegram.org",
                            "X" to "https://x.com",
                            "Correo" to "https://mail.proton.me"
                        ).forEach { (label, presetUrl) ->
                            AssistChip(
                                onClick = {
                                    webName = label
                                    webUrl = presetUrl
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = webName,
                        onValueChange = { webName = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = webUrl,
                        onValueChange = { webUrl = it },
                        label = { Text("URL (ej. https://instagram.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = webName.isNotBlank() && webUrl.isNotBlank(),
                        onClick = { onAddWebApp(webName, webUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Web App oculta")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val w = drawable.intrinsicWidth.coerceIn(48, 128)
    val h = drawable.intrinsicHeight.coerceIn(48, 128)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
