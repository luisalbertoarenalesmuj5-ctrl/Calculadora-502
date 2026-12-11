package com.example.hideappsguide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PrivateAppEntity
import com.example.security.AppProtectionStatus
import com.example.security.AppVerificationResult
import com.example.ui.theme.AppColors
import com.example.ui.vault.AppIconVisual
import com.example.ui.vault.ProtectionStatusBadge
import com.example.ui.vault.statusColorFor

@Composable
fun HideAppsAnimatedEmblem(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hide_apps_emblem_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier.size(52.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f) * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GuidePurple.copy(alpha = 0.34f),
                        GuideBlue.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius
            )
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.84f, h * 0.28f)
                cubicTo(w * 0.84f, h * 0.60f, w * 0.68f, h * 0.78f, w * 0.50f, h * 0.88f)
                cubicTo(w * 0.32f, h * 0.78f, w * 0.16f, h * 0.60f, w * 0.16f, h * 0.28f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.linearGradient(listOf(GuidePurple.copy(alpha = 0.35f), GuideBlue.copy(alpha = 0.30f)))
            )
            drawPath(
                path = shield,
                brush = Brush.linearGradient(listOf(GuidePurpleBright, GuideCyanBlue)),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun HideAppsHeaderCard(
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onOpenHowToHideDialog: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GuideCardBg,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(GuidePurple.copy(alpha = 0.7f), GuideBlue.copy(alpha = 0.6f)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(HideAppsGuideIds.HEADER)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HideAppsAnimatedEmblem()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aplicaciones privadas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Administra tus aplicaciones privadas desde un espacio protegido.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC4B5FD)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentTabPill(
                    label = "Aplicaciones",
                    icon = Icons.Default.Shield,
                    selected = selectedTabIndex == 0,
                    tag = "tab_private_apps_main",
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f)
                )
                SegmentTabPill(
                    label = "Guía de uso",
                    icon = Icons.Default.MenuBook,
                    selected = selectedTabIndex == 1,
                    tag = "tab_hide_apps_guide",
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenHowToHideDialog,
                    border = BorderStroke(1.dp, GuideBlue.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_open_how_to_hide_dialog")
                ) {
                    Icon(Icons.Default.Info, contentDescription = "Compatibilidad", tint = GuideCyanBlue, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SegmentTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) GuidePurple.copy(alpha = 0.28f) else GuideSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) GuidePurpleBright else Color(0xFF2D2F4D)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else Color(0xFF94A3B8),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySummaryBannerCard(
    pinConfigured: Boolean,
    biometricSupported: Boolean,
    biometricEnabled: Boolean,
    autoLockEnabled: Boolean,
    onConfigureOrVerifyPin: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GuideCardBg,
        border = BorderStroke(0.9.dp, GuideBlue.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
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
                    Icon(Icons.Default.Security, contentDescription = null, tint = GuideCyanBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Seguridad activa (cifrado local)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                OutlinedButton(
                    onClick = onConfigureOrVerifyPin,
                    border = BorderStroke(1.dp, GuidePurpleBright),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (pinConfigured) "PIN activo ✓" else "Crear PIN",
                        color = if (pinConfigured) AppColors.SuccessGreen else Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SecurityChip(
                    icon = Icons.Default.Lock,
                    label = if (pinConfigured) "PIN numérico cifrado" else "Sin PIN",
                    active = pinConfigured
                )
                SecurityChip(
                    icon = Icons.Default.Fingerprint,
                    label = when {
                        !biometricSupported -> "Biometría no admitida"
                        biometricEnabled -> "Huella activa"
                        else -> "Huella disponible"
                    },
                    active = biometricSupported && biometricEnabled
                )
                SecurityChip(
                    icon = Icons.Default.Timer,
                    label = if (autoLockEnabled) "Bloqueo automático" else "Bloqueo manual",
                    active = autoLockEnabled
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Bloqueo automático al salir",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1)
                )
                Switch(checked = autoLockEnabled, onCheckedChange = onToggleAutoLock)
            }

            if (biometricSupported) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Desbloqueo biométrico en este módulo",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Switch(checked = biometricEnabled, onCheckedChange = onToggleBiometric)
                }
            }
        }
    }
}

@Composable
private fun SecurityChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean
) {
    val accent = if (active) AppColors.SuccessGreen else GuideCyanBlue
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
fun PrivateAppManagerRow(
    app: PrivateAppEntity,
    status: AppProtectionStatus,
    verification: AppVerificationResult?,
    onManageClick: () -> Unit
) {
    val accent = statusColorFor(status)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GuideCardBg,
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("guide_app_row_${app.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            AppIconVisual(
                customIconKey = app.customIconKey,
                fallbackPackageName = if (app.isWebApp) null else app.packageName,
                isWebApp = app.isWebApp,
                sizeDp = 48
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isPasswordLocked) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Protegida con contraseña",
                            tint = GuidePurpleBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtectionStatusBadge(status = status)
                    Text(
                        text = when {
                            app.isWebApp -> "Aislada"
                            verification?.isVisibleInLauncher == true -> "Visible en inicio"
                            else -> status.label
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onManageClick,
                border = BorderStroke(1.dp, GuidePurple.copy(alpha = 0.75f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("guide_manage_app_${app.id}")
            ) {
                Icon(Icons.Default.ManageAccounts, contentDescription = null, tint = GuidePurpleBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Administrar", color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
fun HideAppsGuideStepsView(
    snapshot: DeviceCompatibilitySnapshot,
    steps: List<HideAppsGuideStep>,
    onStepAction: (GuideStepAction) -> Unit
) {
    var expandedStep by remember { mutableIntStateOf(1) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(HideAppsGuideIds.HOW_IT_WORKS)
    ) {
        // Device Compatibility Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = GuideCardBg,
            border = BorderStroke(1.dp, GuideBlue.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = "Compatibilidad detectada en tu teléfono",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = GuideCyanBlue
                )
                Text(
                    text = snapshot.manufacturerAdvice,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE2E8F0)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompatibilityBadge(
                        text = if (snapshot.isAndroid10OrHigher) "Android 10+ ✓" else "Android <10",
                        ok = snapshot.isAndroid10OrHigher
                    )
                    CompatibilityBadge(
                        text = if (snapshot.isAndroid14OrHigher) "Android 14+ adaptado ✓" else "Android ${snapshot.report.androidRelease}",
                        ok = true
                    )
                    CompatibilityBadge(
                        text = if (snapshot.hasAllAppLockPermissions) "Permisos ✓" else "Permisos pendientes",
                        ok = snapshot.hasAllAppLockPermissions
                    )
                }
            }
        }

        // 5-Step Animated Accordion Guide
        steps.forEach { step ->
            val isExpanded = expandedStep == step.stepNumber
            Surface(
                onClick = { expandedStep = if (isExpanded) -1 else step.stepNumber },
                shape = RoundedCornerShape(18.dp),
                color = if (isExpanded) GuideSurfaceElevated else GuideCardBg,
                border = BorderStroke(
                    1.dp,
                    if (isExpanded) GuidePurpleBright.copy(alpha = 0.7f) else Color(0xFF282A42)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    .testTag("guide_step_card_${step.stepNumber}")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(GuidePurple, GuideBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step.stepNumber.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = step.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA5B4FC)
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Contraer paso" else "Expandir paso",
                            tint = Color(0xFFCBD5E1)
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = step.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0)
                            )
                            Button(
                                onClick = { onStepAction(step.actionType) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GuidePurple,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("guide_step_action_${step.stepNumber}")
                            ) {
                                Text(step.actionLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompatibilityBadge(text: String, ok: Boolean) {
    val accent = if (ok) AppColors.SuccessGreen else AppColors.WarningAmber
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HideAppsSuccessBanner(
    message: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            color = AppColors.SuccessGreen.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, AppColors.SuccessGreen.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(HideAppsGuideIds.HIDE_SUCCESS)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AppColors.SuccessGreen, modifier = Modifier.size(20.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(0.8.dp, AppColors.SuccessGreen.copy(alpha = 0.5f))
                ) {
                    Text("OK", color = AppColors.SuccessGreen)
                }
            }
        }
    }
}

@Composable
fun EmptyPrivateAppsCard(
    onAddAppClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GuideCardBg,
        border = BorderStroke(0.9.dp, GuidePurple.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(GuidePurple.copy(alpha = 0.28f), GuideBlue.copy(alpha = 0.25f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = GuideCyanBlue, modifier = Modifier.size(28.dp))
            }
            Text(
                text = "Aún no hay aplicaciones agregadas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Agrega una app instalada o una Web App privada para verificar su estado real y proteger su acceso.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8)
            )
            Button(
                onClick = onAddAppClick,
                colors = ButtonDefaults.buttonColors(containerColor = GuidePurple, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar aplicación")
            }
        }
    }
}
