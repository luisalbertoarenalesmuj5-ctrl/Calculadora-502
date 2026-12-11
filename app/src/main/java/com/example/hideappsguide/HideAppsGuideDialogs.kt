package com.example.hideappsguide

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppColors

internal val GuideCardBg = Color(0xFF0F101E)
internal val GuideSurfaceElevated = Color(0xFF17192E)
internal val GuidePurple = Color(0xFF8B5CF6)
internal val GuidePurpleBright = Color(0xFFA855F7)
internal val GuideBlue = Color(0xFF3B82F6)
internal val GuideCyanBlue = Color(0xFF38BDF8)

@Composable
fun HideAppsHowToHideDialog(
    snapshot: DeviceCompatibilitySnapshot,
    onOpenPermissionsWizard: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onOpenSamsungSecureFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val report = snapshot.report
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuideCardBg,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        modifier = Modifier.testTag(HideAppsGuideIds.DIALOG_HOW_TO_HIDE),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = GuideBlue)
                Text(
                    text = "Ocultamiento y compatibilidad real",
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
                Surface(
                    color = GuideSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.9.dp, GuideBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "${report.manufacturer} • Android ${report.androidRelease} (API ${report.sdkInt})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = GuideCyanBlue
                        )
                        Text(
                            text = snapshot.manufacturerAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }

                // Real Android rules explanation
                Surface(
                    color = if (report.canHideInstalledAppsFromCalculator) {
                        AppColors.SuccessGreen.copy(alpha = 0.12f)
                    } else {
                        AppColors.WarningAmber.copy(alpha = 0.10f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        0.8.dp,
                        if (report.canHideInstalledAppsFromCalculator) AppColors.SuccessGreen.copy(alpha = 0.5f)
                        else AppColors.WarningAmber.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = if (report.canHideInstalledAppsFromCalculator) {
                                "Modo Propietario de Perfil / Dispositivo activo"
                            } else {
                                "Alternativas oficiales compatibles en tu equipo"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (report.canHideInstalledAppsFromCalculator) AppColors.SuccessGreen else AppColors.WarningAmber
                        )
                        Text(
                            text = if (report.canHideInstalledAppsFromCalculator) {
                                "Tu dispositivo otorga el rol oficial DevicePolicyManager para ocultar y restaurar aplicaciones con tu autorización."
                            } else {
                                "Android ${report.androidRelease} no permite a una app normal ocultar iconos de otras apps ya instaladas sin perfil administrado. Alternativas reales disponibles:\n" +
                                    "1. Bloqueo con contraseña numérica y huella al abrir la app.\n" +
                                    "2. Web Apps privadas aisladas (sin ícono en el inicio).\n" +
                                    "3. Espacio privado nativo (Android 15+) / Carpeta Segura (Samsung) o Perfil de trabajo."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenPermissionsWizard()
                    },
                    border = BorderStroke(1.dp, GuidePurpleBright),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = GuidePurpleBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Configurar permisos de bloqueo", color = Color.White)
                }

                if (report.isSamsungDevice) {
                    OutlinedButton(
                        onClick = onOpenSamsungSecureFolder,
                        border = BorderStroke(1.dp, GuideBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = GuideCyanBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Abrir Carpeta Segura / Samsung", color = Color.White)
                    }
                }

                OutlinedButton(
                    onClick = onOpenSecuritySettings,
                    border = BorderStroke(1.dp, GuideBlue.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = GuideCyanBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ajustes de seguridad / Perfil de trabajo", color = Color.White)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GuidePurple, contentColor = Color.White)
            ) {
                Text("Entendido")
            }
        }
    )
}

@Composable
fun AppAuthorizationConfirmDialog(
    action: PendingAuthorizationAction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val app = action.app
    val (title, body, confirmLabel, accent) = when (action) {
        is PendingAuthorizationAction.EnablePasswordLock -> Quadruple(
            "Autorizar bloqueo de ${app.displayName}",
            "Confirmas activar protección con contraseña numérica/personal y bloqueo automático para ${app.displayName}. No se desinstalará ni alterará el paquete original.",
            "Autorizar bloqueo",
            GuidePurpleBright
        )
        is PendingAuthorizationAction.AttemptSystemHide -> Quadruple(
            "Autorizar verificación de ocultamiento",
            "Confirmas solicitar al sistema Android comprobar o aplicar ocultamiento administrado sobre ${app.displayName} (paquete ${app.packageName}). Si el dispositivo no lo admite, se informará con estado real.",
            "Autorizar y verificar",
            GuideBlue
        )
        is PendingAuthorizationAction.RegisterOnly -> Quadruple(
            "Autorizar registro en espacio protegido",
            "Confirmas mantener ${app.displayName} registrada dentro de Aplicaciones privadas sin modificar ni desactivar su acceso en Android.",
            "Autorizar cambio",
            GuideCyanBlue
        )
        is PendingAuthorizationAction.RestoreAndRemove -> Quadruple(
            "Autorizar restauración de ${app.displayName}",
            "Confirmas restaurar la visibilidad en el sistema (si estaba oculta administrativamente) y quitar ${app.displayName} de tu lista privada. No desinstala la aplicación.",
            "Autorizar y restaurar",
            AppColors.WarningAmber
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuideCardBg,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (action is PendingAuthorizationAction.RestoreAndRemove) {
                        Icons.Default.Warning
                    } else {
                        Icons.Default.AdminPanelSettings
                    },
                    contentDescription = null,
                    tint = accent
                )
                Text(title, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier.testTag("auth_confirm_action_btn")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color(0xFF94A3B8))
            }
        }
    )
}

@Composable
fun NumericPinVerifyOrSetupDialog(
    isAlreadyConfigured: Boolean,
    biometricAvailable: Boolean,
    onTriggerBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSetupNumericPin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GuideCardBg,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = GuidePurpleBright)
                Text(
                    text = if (isAlreadyConfigured) "Verificar PIN numérico" else "Crear PIN numérico",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAlreadyConfigured) {
                        "Tu contraseña numérica está cifrada con PBKDF2 y nunca se muestra en pantalla."
                    } else {
                        "Configura un PIN numérico de 4 a 8 dígitos para proteger tu espacio privado (almacenado cifrado en Android Keystore)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4B5FD)
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        if (next.length <= 8 && next.all { it.isDigit() }) {
                            pinInput = next
                            errorMsg = null
                        }
                    },
                    label = { Text("PIN numérico (4 a 8 dígitos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guide_numeric_pin_input")
                )

                if (!isAlreadyConfigured) {
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { next ->
                            if (next.length <= 8 && next.all { it.isDigit() }) {
                                confirmPinInput = next
                                errorMsg = null
                            }
                        },
                        label = { Text("Confirmar PIN numérico") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_numeric_pin_confirm")
                    )
                }

                errorMsg?.let {
                    Text(it, color = AppColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                }

                if (isAlreadyConfigured && biometricAvailable) {
                    OutlinedButton(
                        onClick = onTriggerBiometric,
                        border = BorderStroke(1.dp, GuideBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = GuideCyanBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verificar con biometría", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isAlreadyConfigured) {
                        if (onVerifyPin(pinInput)) {
                            onDismiss()
                        } else {
                            pinInput = ""
                            errorMsg = "PIN numérico incorrecto"
                        }
                    } else {
                        when {
                            pinInput.length < 4 -> errorMsg = "Ingresa entre 4 y 8 dígitos"
                            pinInput != confirmPinInput -> errorMsg = "Los códigos PIN no coinciden"
                            else -> {
                                onSetupNumericPin(pinInput)
                                onDismiss()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GuidePurple, contentColor = Color.White)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isAlreadyConfigured) "Verificar" else "Guardar PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color(0xFF94A3B8))
            }
        }
    )
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
