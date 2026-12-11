package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AppColors
import com.example.ui.theme.LocalBrandPalette

enum class VaultTab(val label: String, val icon: ImageVector) {
    GALLERY("Galería", Icons.Default.PhotoLibrary),
    NOTES("Notas", Icons.Default.EditNote),
    DOCUMENTS("Archivos", Icons.Default.Description),
    MUSIC("Música", Icons.Default.MusicNote),
    APPS("Apps", Icons.Default.Apps),
    BROWSER("Web", Icons.Default.Public)
}

@Composable
fun VaultHomeScreen(
    viewModel: VaultViewModel,
    securityPrefs: com.example.security.SecurityPrefsManager,
    biometricEnabled: Boolean,
    onOpenPersonalizationSecurity: (Long?) -> Unit,
    onOpenHideAppsGuide: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onLockAndExit: () -> Unit
) {
    BackHandler { onLockAndExit() }

    val brand = LocalBrandPalette.current
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showManageFoldersDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeStatusMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        VaultTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = currentTab == idx,
                                onClick = { currentTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("vault_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding()
                    ) {
                        VaultTab.entries.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = currentTab == idx,
                                onClick = { currentTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // Vault Top Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = brand.operatorBg,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = brand.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Espacio Privado",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = VaultTab.entries[currentTab].label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = brand.primary
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onOpenHideAppsGuide(0) },
                                        modifier = Modifier.testTag("vault_hide_apps_guide_button")
                                    ) {
                                        Icon(
                                            Icons.Default.MenuBook,
                                            contentDescription = "Gestor y guía de aplicaciones privadas",
                                            tint = brand.secondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onOpenPersonalizationSecurity(null) },
                                        modifier = Modifier.testTag("vault_personalization_security_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Palette,
                                            contentDescription = "Personalización y Seguridad",
                                            tint = brand.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { showManageFoldersDialog = true },
                                        modifier = Modifier.testTag("vault_folders_button")
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = "Carpetas privadas")
                                    }
                                    IconButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier.testTag("vault_settings_button")
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = "Configuración y personalización")
                                    }
                                    IconButton(
                                        onClick = onLockAndExit,
                                        modifier = Modifier.testTag("vault_lock_exit_button")
                                    ) {
                                        Icon(
                                            Icons.Default.Calculate,
                                            contentDescription = "Bloquear y volver a la calculadora",
                                            tint = brand.secondary
                                        )
                                    }
                                }
                            }
                            if (isBusy) {
                                LinearProgressIndicator(
                                    color = brand.primary,
                                    modifier = Modifier.fillMaxWidth().height(3.dp)
                                )
                            }
                        }
                    }

                    // Active Tab Body
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        when (VaultTab.entries[currentTab]) {
                            VaultTab.GALLERY -> GalleryTab(
                                viewModel = viewModel,
                                onRequestCreateFolder = { showCreateFolderDialog = true }
                            )
                            VaultTab.NOTES -> NotesTab(
                                viewModel = viewModel,
                                onRequestCreateFolder = { showCreateFolderDialog = true }
                            )
                            VaultTab.DOCUMENTS -> DocumentsTab(
                                viewModel = viewModel,
                                onRequestCreateFolder = { showCreateFolderDialog = true }
                            )
                            VaultTab.MUSIC -> MusicPlayerTab(
                                viewModel = viewModel,
                                onRequestCreateFolder = { showCreateFolderDialog = true }
                            )
                            VaultTab.APPS -> AppsTab(
                                viewModel = viewModel,
                                securityPrefs = securityPrefs,
                                biometricEnabled = biometricEnabled,
                                onCustomizeApp = { app -> onOpenPersonalizationSecurity(app.id) },
                                onRequestCreateFolder = { showCreateFolderDialog = true }
                            )
                            VaultTab.BROWSER -> PrivateBrowserTab()
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onCreate = { name, colorIdx ->
                viewModel.createFolder(name, colorIdx, 0)
                showCreateFolderDialog = false
            },
            onDismiss = { showCreateFolderDialog = false }
        )
    }

    if (showManageFoldersDialog) {
        ManageFoldersDialog(
            folders = folders,
            onCreateNew = {
                showManageFoldersDialog = false
                showCreateFolderDialog = true
            },
            onDelete = { viewModel.deleteFolder(it) },
            onDismiss = { showManageFoldersDialog = false }
        )
    }
}

@Composable
private fun CreateFolderDialog(
    onCreate: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorIndex by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva carpeta privada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la carpeta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_name_input")
                )
                Text("Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppColors.FolderColors.forEachIndexed { idx, color ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { colorIndex = idx }
                        ) {
                            if (colorIndex == idx) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, colorIndex) },
                modifier = Modifier.testTag("folder_create_confirm")
            ) { Text("Crear") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ManageFoldersDialog(
    folders: List<com.example.data.local.VaultFolderEntity>,
    onCreateNew: () -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Carpetas privadas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (folders.isEmpty()) {
                    Text(
                        "Aún no has creado carpetas. Úsalas para organizar tus fotos, notas, música y documentos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Folder,
                                contentDescription = null,
                                tint = AppColors.FolderColors[folder.colorIndex % AppColors.FolderColors.size]
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDelete(folder.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar carpeta", tint = AppColors.DangerRed)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onCreateNew) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Nueva carpeta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
