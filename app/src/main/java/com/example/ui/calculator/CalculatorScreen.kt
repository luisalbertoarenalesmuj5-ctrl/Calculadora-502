package com.example.ui.calculator

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CalcHistoryEntity
import com.example.data.preferences.BackgroundStyle
import com.example.data.preferences.CalculatorStyle
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.VaultIconStyle
import com.example.ui.theme.AppColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    userPrefs: UserPreferences,
    isVaultConfigured: Boolean,
    customWallpaperBitmap: Bitmap?,
    onOpenVaultAuthOrSetup: () -> Unit,
    onVaultUnlocked: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val brand = LocalBrandPalette.current
    val clipboard = LocalClipboardManager.current
    val isDegree = userPrefs.isDegreeMode
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1400)
            copiedFeedback = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CalculatorBackgroundLayer(
            style = userPrefs.calculatorStyle,
            backgroundStyle = userPrefs.backgroundStyle,
            customBitmap = customWallpaperBitmap
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Sleek Discreet Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .testTag("toggle_scientific_button")
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.toggleScientific() }
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isScientificVisible) Icons.Default.Calculate else Icons.Default.Science,
                                contentDescription = "Alternar calculadora científica",
                                tint = brand.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (state.isScientificVisible) "Básica" else "Científica",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    AnimatedVisibility(visible = state.isScientificVisible) {
                        Surface(
                            color = brand.operatorBg.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, brand.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .testTag("toggle_degree_button")
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.toggleDegreeMode(isDegree) }
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = if (isDegree) "DEG" else "RAD",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { viewModel.setHistoryVisible(true) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Historial de operaciones"
                        )
                    }

                    // Discreet stealth shield emblem (can be completely hidden in Total Camouflage mode)
                    if (!userPrefs.hideVaultIcon) {
                        DiscreetShieldButton(
                            iconStyle = userPrefs.vaultIconStyle,
                            isVaultConfigured = isVaultConfigured,
                            onClick = onOpenVaultAuthOrSetup
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Elevated Glassmorphic Display Card
            val displayScroll = rememberScrollState()
            LaunchedEffect(state.expression) {
                displayScroll.scrollTo(displayScroll.maxValue)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (state.isScientificVisible) 0.23f else 0.31f),
                shape = RoundedCornerShape(28.dp),
                color = when (userPrefs.calculatorStyle) {
                    CalculatorStyle.MINIMAL_OLED -> Color(0xFF050508).copy(alpha = 0.92f)
                    CalculatorStyle.NEON_CYBER -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    CalculatorStyle.CLASSIC_MODERN -> MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    width = if (userPrefs.calculatorStyle == CalculatorStyle.NEON_CYBER) 1.5.dp else 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            brand.primary.copy(alpha = if (userPrefs.calculatorStyle == CalculatorStyle.NEON_CYBER) 0.78f else 0.30f),
                            brand.secondary.copy(alpha = if (userPrefs.calculatorStyle == CalculatorStyle.NEON_CYBER) 0.78f else 0.22f)
                        )
                    )
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle luminous top hairline accent
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        brand.primary.copy(alpha = 0.75f),
                                        brand.secondary.copy(alpha = 0.75f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .align(Alignment.TopCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.End
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(visible = copiedFeedback, enter = fadeIn(), exit = fadeOut()) {
                                Surface(
                                    color = brand.operatorBg,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Copiado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (state.expression.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(state.expression))
                                        copiedFeedback = true
                                    },
                                    modifier = Modifier.size(32.dp).alpha(0.65f)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copiar resultado",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(displayScroll),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = state.expression.ifEmpty { "0" },
                                style = TextStyle(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = when {
                                        state.expression.length > 18 -> 28.sp
                                        state.expression.length > 12 -> 36.sp
                                        else -> 48.sp
                                    },
                                    lineHeight = 54.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier.testTag("calculator_display")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val subText = state.errorMessage ?: state.previewResult
                        Text(
                            text = subText.ifEmpty { " " },
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (state.errorMessage != null) AppColors.DangerRed
                            else brand.tertiary.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calculator_preview")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable Scientific Panel with 2nd function layer
            AnimatedVisibility(
                visible = state.isScientificVisible,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                ScientificKeypadGrid(
                    style = userPrefs.calculatorStyle,
                    isSecond = state.isSecondFunction,
                    onToggleSecond = { viewModel.toggleSecondFunction() },
                    onToken = { viewModel.onScientificToken(it, isDegree) },
                    onReciprocal = { viewModel.onReciprocal(isDegree) }
                )
            }

            // Main Keypad (adaptive height)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (state.isScientificVisible) 0.54f else 0.69f)
            ) {
                val spacing = 10.dp
                val rows = 5
                val btnHeight = ((maxHeight - spacing * (rows - 1)) / rows).coerceAtLeast(48.dp)

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    val keypadRows = listOf(
                        listOf(
                            CalcButtonSpec("AC", CalcBtnType.ACTION, "btn_ac") { viewModel.onClear() },
                            CalcButtonSpec(
                                label = "⌫",
                                type = CalcBtnType.ACTION,
                                tag = "btn_backspace",
                                isBackspace = true,
                                onLongClick = { viewModel.onClear() }
                            ) { viewModel.onBackspace(isDegree) },
                            CalcButtonSpec("%", CalcBtnType.OPERATOR, "btn_percent") { viewModel.onPercent(isDegree) },
                            CalcButtonSpec("÷", CalcBtnType.OPERATOR, "btn_divide") { viewModel.onOperator("÷", isDegree) }
                        ),
                        listOf(
                            CalcButtonSpec("7", CalcBtnType.DIGIT, "btn_7") { viewModel.onDigit("7", isDegree) },
                            CalcButtonSpec("8", CalcBtnType.DIGIT, "btn_8") { viewModel.onDigit("8", isDegree) },
                            CalcButtonSpec("9", CalcBtnType.DIGIT, "btn_9") { viewModel.onDigit("9", isDegree) },
                            CalcButtonSpec("×", CalcBtnType.OPERATOR, "btn_multiply") { viewModel.onOperator("×", isDegree) }
                        ),
                        listOf(
                            CalcButtonSpec("4", CalcBtnType.DIGIT, "btn_4") { viewModel.onDigit("4", isDegree) },
                            CalcButtonSpec("5", CalcBtnType.DIGIT, "btn_5") { viewModel.onDigit("5", isDegree) },
                            CalcButtonSpec("6", CalcBtnType.DIGIT, "btn_6") { viewModel.onDigit("6", isDegree) },
                            CalcButtonSpec("−", CalcBtnType.OPERATOR, "btn_minus") { viewModel.onOperator("-", isDegree) }
                        ),
                        listOf(
                            CalcButtonSpec("1", CalcBtnType.DIGIT, "btn_1") { viewModel.onDigit("1", isDegree) },
                            CalcButtonSpec("2", CalcBtnType.DIGIT, "btn_2") { viewModel.onDigit("2", isDegree) },
                            CalcButtonSpec("3", CalcBtnType.DIGIT, "btn_3") { viewModel.onDigit("3", isDegree) },
                            CalcButtonSpec("+", CalcBtnType.OPERATOR, "btn_plus") { viewModel.onOperator("+", isDegree) }
                        ),
                        listOf(
                            CalcButtonSpec("+/-", CalcBtnType.DIGIT, "btn_sign") { viewModel.onToggleSign(isDegree) },
                            CalcButtonSpec("0", CalcBtnType.DIGIT, "btn_0") { viewModel.onDigit("0", isDegree) },
                            CalcButtonSpec(".", CalcBtnType.DIGIT, "btn_dot") { viewModel.onDecimal(isDegree) },
                            CalcButtonSpec(
                                label = "=",
                                type = CalcBtnType.EQUALS,
                                tag = "btn_equals",
                                onLongClick = onOpenVaultAuthOrSetup
                            ) { viewModel.onEquals(isDegree, onVaultUnlocked) }
                        )
                    )

                    keypadRows.forEach { rowSpecs ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(btnHeight),
                            horizontalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            rowSpecs.forEach { spec ->
                                CalcKeypadButton(
                                    spec = spec,
                                    style = userPrefs.calculatorStyle,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isHistoryVisible) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setHistoryVisible(false) },
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            HistorySheetContent(
                history = history,
                onUseEntry = { viewModel.useHistoryEntry(it, isDegree) },
                onDeleteEntry = { viewModel.deleteHistoryEntry(it) },
                onClearAll = { viewModel.clearHistory() },
                onClose = { viewModel.setHistoryVisible(false) }
            )
        }
    }
}

@Composable
private fun DiscreetShieldButton(
    iconStyle: VaultIconStyle,
    isVaultConfigured: Boolean,
    onClick: () -> Unit
) {
    val brand = LocalBrandPalette.current
    val pulseTransition = rememberInfiniteTransition(label = "shield_glow")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield_alpha"
    )

    val borderColor = if (!isVaultConfigured) {
        brand.primary.copy(alpha = glowAlpha)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isVaultConfigured) 0.42f else 0.65f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .size(48.dp)
            .testTag("vault_access_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (iconStyle) {
                VaultIconStyle.SHIELD -> {
                    val primary = if (isVaultConfigured) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f) else brand.primary
                    val secondary = if (isVaultConfigured) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f) else brand.secondary
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val w = size.width
                        val h = size.height
                        val shieldPath = Path().apply {
                            moveTo(w * 0.5f, h * 0.06f)
                            lineTo(w * 0.90f, h * 0.22f)
                            cubicTo(w * 0.90f, h * 0.58f, w * 0.72f, h * 0.84f, w * 0.5f, h * 0.95f)
                            cubicTo(w * 0.28f, h * 0.84f, w * 0.10f, h * 0.58f, w * 0.10f, h * 0.22f)
                            close()
                        }
                        drawPath(
                            path = shieldPath,
                            brush = Brush.linearGradient(listOf(primary, secondary)),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        // Subtle inner keyhole dot
                        drawCircle(
                            color = primary,
                            radius = 2.1.dp.toPx(),
                            center = Offset(w * 0.5f, h * 0.46f)
                        )
                        drawLine(
                            color = primary,
                            start = Offset(w * 0.5f, h * 0.48f),
                            end = Offset(w * 0.5f, h * 0.64f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                VaultIconStyle.VAULT_LOCK -> Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Acceso privado",
                    tint = if (isVaultConfigured) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f) else brand.primary,
                    modifier = Modifier.size(20.dp)
                )
                VaultIconStyle.KEYHOLE -> Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = "Acceso privado",
                    tint = if (isVaultConfigured) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f) else brand.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CalculatorBackgroundLayer(
    style: CalculatorStyle,
    backgroundStyle: BackgroundStyle,
    customBitmap: Bitmap?
) {
    val brand = LocalBrandPalette.current
    if (style == CalculatorStyle.MINIMAL_OLED && backgroundStyle != BackgroundStyle.CUSTOM_IMAGE) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        return
    }

    when (backgroundStyle) {
        BackgroundStyle.AURORA_ART -> {
            Image(
                painter = painterResource(id = R.drawable.img_vault_obsidian_bg),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.36f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.50f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.84f)
                            )
                        )
                    )
            )
        }
        BackgroundStyle.DEEP_OBSIDIAN -> {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        }
        BackgroundStyle.GRADIENT_MESH -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                brand.glowPurple.copy(alpha = 0.28f),
                                brand.glowBlue.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }
        BackgroundStyle.CUSTOM_IMAGE -> {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.58f))
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            }
        }
    }
}

private enum class CalcBtnType { DIGIT, OPERATOR, ACTION, EQUALS }

private data class CalcButtonSpec(
    val label: String,
    val type: CalcBtnType,
    val tag: String,
    val isBackspace: Boolean = false,
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalcKeypadButton(
    spec: CalcButtonSpec,
    style: CalculatorStyle,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandPalette.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "calc_btn_scale"
    )

    val shape = when (style) {
        CalculatorStyle.CLASSIC_MODERN -> RoundedCornerShape(24.dp)
        CalculatorStyle.MINIMAL_OLED -> RoundedCornerShape(18.dp)
        CalculatorStyle.NEON_CYBER -> RoundedCornerShape(20.dp)
    }

    val containerColor = when (spec.type) {
        CalcBtnType.DIGIT -> when (style) {
            CalculatorStyle.MINIMAL_OLED -> Color(0xFF0C0C12)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.86f)
        }
        CalcBtnType.OPERATOR -> brand.operatorBg.copy(alpha = 0.94f)
        CalcBtnType.ACTION -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f)
        CalcBtnType.EQUALS -> Color.Transparent
    }

    val contentColor = when (spec.type) {
        CalcBtnType.DIGIT -> MaterialTheme.colorScheme.onSurface
        CalcBtnType.OPERATOR -> brand.primary
        CalcBtnType.ACTION -> if (spec.label == "AC") AppColors.DangerRed else brand.secondary
        CalcBtnType.EQUALS -> Color.White
    }

    val borderStroke: BorderStroke? = when {
        spec.type == CalcBtnType.EQUALS -> BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
        style == CalculatorStyle.NEON_CYBER -> BorderStroke(
            1.1.dp,
            if (spec.type == CalcBtnType.OPERATOR) brand.primary.copy(alpha = 0.65f)
            else brand.secondary.copy(alpha = 0.32f)
        )
        style == CalculatorStyle.MINIMAL_OLED -> BorderStroke(
            0.8.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
        else -> BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .minimumInteractiveComponentSize()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    spec.onClick()
                },
                onLongClick = spec.onLongClick?.let { longAction ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longAction()
                    }
                }
            )
            .testTag(spec.tag),
        shape = shape,
        color = containerColor,
        border = borderStroke
    ) {
        val bgModifier = if (spec.type == CalcBtnType.EQUALS) {
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(listOf(brand.equalsStart, brand.equalsEnd))
                )
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = bgModifier,
            contentAlignment = Alignment.Center
        ) {
            if (spec.isBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Borrar dígito",
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = spec.label,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = if (spec.type == CalcBtnType.DIGIT) FontWeight.Medium else FontWeight.Bold,
                    fontSize = if (spec.label.length > 2) 18.sp else 25.sp,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun ScientificKeypadGrid(
    style: CalculatorStyle,
    isSecond: Boolean,
    onToggleSecond: () -> Unit,
    onToken: (String) -> Unit,
    onReciprocal: () -> Unit
) {
    val brand = LocalBrandPalette.current
    val rows = if (!isSecond) {
        listOf(
            listOf("2nd" to "SECOND", "sin" to "sin(", "cos" to "cos(", "tan" to "tan(", "ln" to "ln("),
            listOf("log" to "log(", "√" to "√(", "x²" to "²", "xʸ" to "^", "(" to "("),
            listOf(")" to ")", "π" to "π", "e" to "e", "x!" to "!", "1/x" to "RECIP")
        )
    } else {
        listOf(
            listOf("2nd" to "SECOND", "asin" to "asin(", "acos" to "acos(", "atan" to "atan(", "eˣ" to "exp("),
            listOf("10ˣ" to "10^", "∛" to "∛(", "x³" to "³", "|x|" to "abs(", "(" to "("),
            listOf(")" to ")", "π" to "π", "e" to "e", "x!" to "!", "1/x" to "RECIP")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { (label, token) ->
                    val isSecondKey = token == "SECOND"
                    Surface(
                        onClick = {
                            when (token) {
                                "SECOND" -> onToggleSecond()
                                "RECIP" -> onReciprocal()
                                else -> onToken(token)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSecondKey && isSecond -> brand.primary
                            isSecondKey -> brand.operatorBg
                            style == CalculatorStyle.MINIMAL_OLED -> Color(0xFF0C0C12)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (style == CalculatorStyle.NEON_CYBER) brand.secondary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("sci_$label")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isSecondKey) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSecondKey && isSecond) Color.White else brand.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySheetContent(
    history: List<CalcHistoryEntity>,
    onUseEntry: (CalcHistoryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    val brand = LocalBrandPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Historial de operaciones",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row {
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Limpiar", color = AppColors.DangerRed)
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar historial")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Aún no hay operaciones registradas",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history, key = { it.id }) { item ->
                    Surface(
                        onClick = { onUseEntry(item) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.expression,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "= ${item.result}",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = brand.primary
                                )
                            }
                            IconButton(onClick = { onDeleteEntry(item.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Eliminar operación",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
