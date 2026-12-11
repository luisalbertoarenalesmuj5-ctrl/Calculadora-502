package com.example.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.example.data.local.PrivateAppEntity
import com.example.data.repository.InstalledAppInfo
import com.example.security.AppProtectionStatus
import com.example.security.AppVerificationResult
import com.example.security.DevicePrivacyReport
import com.example.ui.theme.AppColors
import com.example.ui.theme.LocalBrandPalette
import java.text.DateFormat
import java.util.Date

@Composable
fun statusColorFor(status: AppProtectionStatus): Color {
    val brand = LocalBrandPalette.current
    return when (status) {
        AppProtectionStatus.PROTEGIDA -> AppColors.SuccessGreen
        AppProtectionStatus.AGREGADA -> brand.primary
        AppProtectionStatus.NO_OCULTA -> AppColors.WarningAmber
        AppProtectionStatus.NO_COMPATIBLE -> AppColors.DangerRed
    }
}

@Composable
fun statusIconFor(status: AppProtectionStatus): ImageVector {
    return when (status) {
        AppProtectionStatus.PROTEGIDA -> Icons.Default.Shield
        AppProtectionStatus.AGREGADA -> Icons.Default.BookmarkAdded
        AppProtectionStatus.NO_OCULTA -> Icons.Default.Visibility
        AppProtectionStatus.NO_COMPATIBLE -> Icons.Default.Warning
    }
}

@Composable
fun ProtectionStatusBadge(
    status: AppProtectionStatus,
    modifier: Modifier = Modifier
) {
    val accent = statusColorFor(status)
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Icon(
                imageVector = statusIconFor(status),
                contentDescription = status.label,
                tint = accent,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
    }
}

@Composable
fun AndroidPrivacyGuideDialog(
    report: DevicePrivacyReport,
    onOpenSecuritySettings: () -> Unit,
    onOpenSamsungSecureFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val brand = LocalBrandPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = brand.primary)
                Text("Privacidad y aislamiento en Android")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("privacy_guide_dialog_content")
            ) {
                // 1. Automatic Device & Permission Detection Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Android, contentDescription = null, tint = brand.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Detección automática del dispositivo",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        DiagnosticRow(
                            label = "Sistema detectado",
                            value = "Android ${report.androidRelease} (API ${report.sdkInt})",
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        DiagnosticRow(
                            label = "Equipo",
                            value = "${report.manufacturer} ${report.model}".trim(),
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        DiagnosticRow(
                            label = "Web Apps aisladas en Calculator",
                            value = if (report.supportsWebAppIsolation) "Compatible" else "No disponible",
                            valueColor = AppColors.SuccessGreen
                        )
                        DiagnosticRow(
                            label = "Verificación de apps en inicio",
                            value = if (report.hasLauncherQueryAccess) "Permitida" else "Limitada",
                            valueColor = if (report.hasLauncherQueryAccess) AppColors.SuccessGreen else AppColors.WarningAmber
                        )
                        DiagnosticRow(
                            label = "Ocultar apps instaladas de terceros",
                            value = if (report.canHideInstalledAppsFromCalculator) {
                                "Permitido (rol administrativo)"
                            } else {
                                "NO COMPATIBLE"
                            },
                            valueColor = if (report.canHideInstalledAppsFromCalculator) AppColors.SuccessGreen else AppColors.DangerRed
                        )
                        Text(
                            text = if (report.canHideInstalledAppsFromCalculator) {
                                "Este dispositivo tiene un rol administrativo autorizado para ocultar paquetes mediante DevicePolicyManager."
                            } else {
                                "Android no permite a aplicaciones normales ocultar otras aplicaciones instaladas de la pantalla de inicio ni activar permisos de administrador automáticamente."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2. Samsung Secure Folder Card (prioritized for Samsung phones)
                if (report.isSamsungDevice) {
                    SamsungSecureFolderCard(
                        report = report,
                        onOpenSamsungSecureFolder = onOpenSamsungSecureFolder
                    )
                }

                // 3. Native Android Private Space Card (Android 15+)
                Surface(
                    color = if (report.supportsNativeAndroidPrivateSpace) {
                        AppColors.SuccessGreen.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (report.supportsNativeAndroidPrivateSpace) AppColors.SuccessGreen.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Espacio privado nativo de Android",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (report.supportsNativeAndroidPrivateSpace) "Admitido" else "Android 15+",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (report.supportsNativeAndroidPrivateSpace) AppColors.SuccessGreen else AppColors.WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (report.supportsNativeAndroidPrivateSpace) {
                                "Tu Android ${report.androidRelease} admite el Espacio privado integrado del sistema:\n" +
                                    "1. Abre Ajustes → Seguridad y privacidad → Espacio privado.\n" +
                                    "2. Configura un PIN, contraseña o huella independiente.\n" +
                                    "3. Instala ahí tus aplicaciones privadas para que desaparezcan del cajón principal al bloquearlo."
                            } else {
                                "Tu equipo ejecuta Android ${report.androidRelease}. El Espacio privado nativo de Android requiere Android 15 o superior."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Mecanismo independiente de Android: Calculator Vault Pro no lo controla ni administra sus apps.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (report.supportsNativeAndroidPrivateSpace) {
                            OutlinedButton(
                                onClick = onOpenSecuritySettings,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Abrir Ajustes de seguridad")
                            }
                        }
                    }
                }

                if (!report.isSamsungDevice) {
                    SamsungSecureFolderCard(
                        report = report,
                        onOpenSamsungSecureFolder = onOpenSamsungSecureFolder
                    )
                }

                // 4. Real 4-State Legend
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Significado de los estados reales",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        AppProtectionStatus.entries.forEach { st ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProtectionStatusBadge(status = st)
                                Text(
                                    text = st.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSecuritySettings,
                modifier = Modifier.testTag("privacy_guide_security_btn")
            ) {
                Text("Ajustes de seguridad")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun SamsungSecureFolderCard(
    report: DevicePrivacyReport,
    onOpenSamsungSecureFolder: () -> Unit
) {
    Surface(
        color = if (report.isSamsungDevice) {
            AppColors.SuccessGreen.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            0.8.dp,
            if (report.isSamsungDevice) AppColors.SuccessGreen.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Samsung Carpeta Segura",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when {
                        report.isSamsungSecureFolderInstalled -> "Detectada en Samsung"
                        report.isSamsungDevice -> "Samsung detectado"
                        else -> "Solo Samsung Galaxy"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (report.isSamsungDevice) AppColors.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "En teléfonos Samsung Galaxy puedes aislar apps completas:\n" +
                    "1. Ve a Ajustes → Seguridad y privacidad → Más ajustes de seguridad → Carpeta Segura.\n" +
                    "2. Inicia sesión en tu cuenta Samsung y elige PIN, patrón o huella.\n" +
                    "3. Dentro de Carpeta Segura toca \"+\" para agregar o instalar copias aisladas y oculta la app de la pantalla principal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Función independiente de Samsung Knox; Calculator Vault Pro no controla Carpeta Segura.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (report.isSamsungDevice) {
                OutlinedButton(
                    onClick = onOpenSamsungSecureFolder,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (report.isSamsungSecureFolderInstalled) "Abrir Carpeta Segura"
                        else "Ir a Ajustes de seguridad"
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun AppDetailsAndVerificationDialog(
    app: PrivateAppEntity,
    verification: AppVerificationResult?,
    report: DevicePrivacyReport,
    onVerifyNow: () -> Unit,
    onLaunchApp: () -> Unit,
    onCustomizeIconAndPassword: () -> Unit,
    onToggleHideMode: (Boolean) -> Unit,
    onOpenAndroidAppSettings: () -> Unit,
    onOpenPrivacyGuide: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentStatus = verification?.status ?: AppProtectionStatus.fromStored(app.lastVerifiedStatus)
    val checkedTimestamp = verification?.checkedAt ?: app.lastVerifiedAt
    val formattedTime = remember(checkedTimestamp) {
        if (checkedTimestamp > 0L) {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(checkedTimestamp))
        } else {
            "Pendiente"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(app.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ProtectionStatusBadge(status = currentStatus)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = verification?.reason ?: currentStatus.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Comprobación real ($formattedTime)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (app.isWebApp) {
                            DiagnosticRow(
                                label = "Mecanismo",
                                value = "WebView aislado en bóveda",
                                valueColor = AppColors.SuccessGreen
                            )
                            DiagnosticRow(
                                label = "Inicio de Android",
                                value = "Sin ícono en el sistema",
                                valueColor = AppColors.SuccessGreen
                            )
                        } else {
                            val isVisible = verification?.isVisibleInLauncher ?: true
                            val isInstalled = verification?.isInstalled ?: true
                            DiagnosticRow(
                                label = "Paquete",
                                value = app.packageName,
                                valueColor = MaterialTheme.colorScheme.onSurface
                            )
                            DiagnosticRow(
                                label = "En inicio de Android",
                                value = when {
                                    !isInstalled -> "No instalada"
                                    isVisible -> "Visible (NO OCULTA)"
                                    else -> "Oculta del lanzador"
                                },
                                valueColor = when {
                                    !isInstalled -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isVisible -> AppColors.WarningAmber
                                    else -> AppColors.SuccessGreen
                                }
                            )
                            DiagnosticRow(
                                label = "Aislamiento de sistema",
                                value = if (report.canHideInstalledAppsFromCalculator) {
                                    if (verification?.isHiddenByDpm == true) "Activo (Device Owner)" else "Disponible"
                                } else {
                                    "NO COMPATIBLE"
                                },
                                valueColor = if (report.canHideInstalledAppsFromCalculator) {
                                    AppColors.SuccessGreen
                                } else {
                                    AppColors.DangerRed
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onVerifyNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_verify_now_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Comprobar estado ahora")
                }

                Button(
                    onClick = onLaunchApp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (app.isWebApp) "Abrir Web App aislada" else "Abrir aplicación")
                }

                OutlinedButton(
                    onClick = onCustomizeIconAndPassword,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_customize_icon_password_button")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Personalizar icono y contraseña 🔐")
                }

                if (!app.isWebApp) {
                    OutlinedButton(
                        onClick = { onToggleHideMode(!app.shouldHideInSystem) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (app.shouldHideInSystem) Icons.Default.BookmarkAdded else Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (app.shouldHideInSystem) "Registrar solo como AGREGADA"
                            else "Intentar ocultamiento en sistema"
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenAndroidAppSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ajustes de la app en Android")
                    }

                    if (currentStatus != AppProtectionStatus.PROTEGIDA) {
                        TextButton(
                            onClick = onOpenPrivacyGuide,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver opciones reales de ocultación en este equipo")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRemove) {
                Text(
                    if (verification?.isHiddenByDpm == true) "Restaurar y quitar" else "Quitar de la bóveda",
                    color = AppColors.DangerRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPrivateAppDialog(
    installedApps: List<InstalledAppInfo>,
    report: DevicePrivacyReport,
    onAddInstalled: (InstalledAppInfo, String, Boolean, String?) -> Unit,
    onAddWebApp: (String, String, String?) -> Unit,
    onOpenPrivacyGuide: () -> Unit,
    onDismiss: () -> Unit
) {
    val canHideInSystem = report.canHideInstalledAppsFromCalculator
    var tab by remember { mutableIntStateOf(if (canHideInSystem) 1 else 0) }
    var search by remember { mutableStateOf("") }
    var selectedInstalled by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var aliasInput by remember { mutableStateOf("") }

    var webName by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("") }
    var appPasswordInput by remember { mutableStateOf("") }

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
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Web App aislada") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Apps del teléfono") })
                }

                if (tab == 0) {
                    Surface(
                        color = AppColors.SuccessGreen.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AppColors.SuccessGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Estado: PROTEGIDA. Se abre dentro del navegador aislado de Calculator y nunca aparece en el inicio de Android.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Instagram" to "https://www.instagram.com",
                            "WhatsApp Web" to "https://web.whatsapp.com",
                            "Telegram" to "https://web.telegram.org",
                            "X" to "https://x.com",
                            "Correo" to "https://mail.proton.me",
                            "YouTube" to "https://m.youtube.com"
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
                    OutlinedTextField(
                        value = appPasswordInput,
                        onValueChange = { appPasswordInput = it },
                        label = { Text("Contraseña para esta app (opcional, mín. 4)") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val passwordValid = appPasswordInput.isBlank() || appPasswordInput.length >= 4
                    Button(
                        enabled = webName.isNotBlank() && webUrl.isNotBlank() && passwordValid,
                        onClick = {
                            onAddWebApp(webName, webUrl, appPasswordInput.takeIf { it.length >= 4 })
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Web App protegida")
                    }
                } else {
                    if (!canHideInSystem) {
                        Surface(
                            color = AppColors.WarningAmber.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, AppColors.WarningAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Text(
                                    text = "Limitación real de Android ${report.androidRelease}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AppColors.WarningAmber
                                )
                                Text(
                                    text = "Este dispositivo no otorga permisos de sistema para ocultar aplicaciones ya instaladas. Seguirán apareciendo en el inicio de Android.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = onOpenPrivacyGuide,
                                    modifier = Modifier.padding(0.dp)
                                ) {
                                    Text("Ver opciones nativas de Android / Samsung →")
                                }
                            }
                        }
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
                            label = { Text("Nombre en la bóveda") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = appPasswordInput,
                            onValueChange = { appPasswordInput = it },
                            label = { Text("Contraseña para esta app (opcional, mín. 4)") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider()
                        val pwdReady = appPasswordInput.isBlank() || appPasswordInput.length >= 4
                        val optPwd = appPasswordInput.takeIf { it.length >= 4 }
                        if (canHideInSystem) {
                            Button(
                                enabled = pwdReady,
                                onClick = { onAddInstalled(picked, aliasInput, true, optPwd) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Ocultar en sistema y verificar")
                            }
                            OutlinedButton(
                                enabled = pwdReady,
                                onClick = { onAddInstalled(picked, aliasInput, false, optPwd) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Solo registrar en bóveda (AGREGADA)")
                            }
                        } else {
                            Button(
                                enabled = pwdReady,
                                onClick = { onAddInstalled(picked, aliasInput, false, optPwd) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Registrar en bóveda (AGREGADA)")
                            }
                            OutlinedButton(
                                enabled = pwdReady,
                                onClick = { onAddInstalled(picked, aliasInput, true, optPwd) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Comprobar compatibilidad de ocultación")
                            }
                        }
                        TextButton(onClick = { selectedInstalled = null }) {
                            Text("Elegir otra aplicación")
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
                                    .height(220.dp),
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
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
