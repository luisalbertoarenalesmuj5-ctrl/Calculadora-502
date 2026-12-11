package com.example.ui.vault

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.security.AppLockerHelper
import com.example.ui.theme.AppColors

@Composable
fun SystemLockPermissionDialog(
    appName: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsageAccess by remember { mutableStateOf(AppLockerHelper.hasUsageStatsPermission(context)) }
    var hasOverlayPerm by remember { mutableStateOf(AppLockerHelper.hasOverlayPermission(context)) }
    var hasNotificationPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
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

    val allRequiredGranted = hasUsageAccess && hasOverlayPerm
    val targetLabel = appName?.takeIf { it.isNotBlank() } ?: "tus aplicaciones"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF12101D),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (allRequiredGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                    contentDescription = null,
                    tint = if (allRequiredGranted) AppColors.SuccessGreen else Color(0xFFA855F7)
                )
                Text(
                    text = if (allRequiredGranted) {
                        "¡Bloqueo activo en inicio!"
                    } else {
                        "Activar contraseña en pantalla principal"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (allRequiredGranted) {
                        "Listo. A partir de ahora Android pedirá tu contraseña cuando abras $targetLabel desde la pantalla principal o el cajón de apps."
                    } else {
                        "Por seguridad de Android, debes activar estos 2 permisos del sistema una sola vez para que $targetLabel pida contraseña al abrirse desde tu pantalla principal:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allRequiredGranted) AppColors.SuccessGreen else Color(0xFFC4B5FD)
                )

                PermissionStepCard(
                    stepNumber = "1",
                    title = "Acceso de uso",
                    description = "Detecta cuando abres la app desde el inicio de Android.",
                    granted = hasUsageAccess,
                    buttonText = "Autorizar Acceso de uso",
                    tag = "wizard_btn_usage_access",
                    onGrant = { AppLockerHelper.openUsageAccessSettings(context) },
                    restrictedHelpText = if (!hasUsageAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "¿El interruptor aparece gris ('configuración restringida')? Toca el botón de abajo, abre los 3 puntos (⋮) arriba a la derecha → \"Permitir ajustes restringidos\", y vuelve aquí."
                    } else {
                        null
                    },
                    restrictedButtonText = "Desbloquear en Info de la app (⋮)",
                    restrictedTag = "wizard_btn_app_info_restricted",
                    onRestrictedAction = { AppLockerHelper.openAppDetailsSettings(context) }
                )

                PermissionStepCard(
                    stepNumber = "2",
                    title = "Mostrar sobre otras apps",
                    description = "Muestra la pantalla de contraseña encima de la app bloqueada.",
                    granted = hasOverlayPerm,
                    buttonText = "Autorizar Mostrar sobre otras apps",
                    tag = "wizard_btn_overlay",
                    onGrant = { AppLockerHelper.openOverlaySettings(context) }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPerm) {
                    PermissionStepCard(
                        stepNumber = "3",
                        title = "Notificación de protección (opcional)",
                        description = "Mantiene estable el servicio de bloqueo en segundo plano.",
                        granted = false,
                        buttonText = "Permitir notificación",
                        tag = "wizard_btn_notifications",
                        onGrant = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }
            }
        },
        confirmButton = {
            if (allRequiredGranted) {
                Button(
                    onClick = {
                        AppLockerHelper.syncLockerServiceState(context)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.SuccessGreen,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("wizard_btn_done")
                ) {
                    Text("¡Listo!", fontWeight = FontWeight.Bold)
                }
            } else {
                val nextActionText = if (!hasUsageAccess) "Paso 1: Ir a Ajustes" else "Paso 2: Ir a Ajustes"
                Button(
                    onClick = {
                        if (!hasUsageAccess) {
                            AppLockerHelper.openUsageAccessSettings(context)
                        } else {
                            AppLockerHelper.openOverlaySettings(context)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF8B5CF6),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("wizard_btn_next_step")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(nextActionText)
                }
            }
        },
        dismissButton = {
            if (!allRequiredGranted) {
                TextButton(onClick = onDismiss) {
                    Text("Después", color = Color(0xFFCBD5E1))
                }
            }
        }
    )
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    description: String,
    granted: Boolean,
    buttonText: String,
    tag: String,
    onGrant: () -> Unit,
    restrictedHelpText: String? = null,
    restrictedButtonText: String? = null,
    restrictedTag: String? = null,
    onRestrictedAction: (() -> Unit)? = null
) {
    Surface(
        color = if (granted) AppColors.SuccessGreen.copy(alpha = 0.12f) else Color(0xFF1A162B),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            0.9.dp,
            if (granted) AppColors.SuccessGreen.copy(alpha = 0.55f) else Color(0xFF6D28D9).copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = if (granted) "✓ Activado" else "Pendiente",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (granted) AppColors.SuccessGreen else Color(0xFFF59E0B)
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
            if (!granted) {
                OutlinedButton(
                    onClick = onGrant,
                    border = BorderStroke(1.dp, Color(0xFFA855F7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tag)
                ) {
                    Text(buttonText, color = Color.White)
                }

                if (!restrictedHelpText.isNullOrBlank() && onRestrictedAction != null && !restrictedButtonText.isNullOrBlank()) {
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
                                text = restrictedHelpText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE68A)
                            )
                            OutlinedButton(
                                onClick = onRestrictedAction,
                                border = BorderStroke(1.dp, AppColors.WarningAmber),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .let { mod -> if (restrictedTag != null) mod.testTag(restrictedTag) else mod }
                            ) {
                                Text(restrictedButtonText, color = Color(0xFFFDE68A))
                            }
                        }
                    }
                }
            }
        }
    }
}
