package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AccentPalette
import com.example.data.preferences.AppThemeMode

val LocalBrandPalette = staticCompositionLocalOf {
    AppColors.brandPaletteFor(AccentPalette.PURPLE_BLUE, isDark = true)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CalculatorVaultTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPalette: AccentPalette = AccentPalette.PURPLE_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val brand = AppColors.brandPaletteFor(accentPalette, isDark)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = brand.primary,
            onPrimary = Color.White,
            primaryContainer = brand.operatorBg,
            onPrimaryContainer = Color.White,
            secondary = brand.secondary,
            onSecondary = Color.White,
            secondaryContainer = AppColors.ObsidianElevated,
            onSecondaryContainer = Color(0xFFE2E8F0),
            tertiary = brand.tertiary,
            onTertiary = Color.Black,
            background = AppColors.ObsidianBlack,
            onBackground = Color(0xFFF8FAFC),
            surface = AppColors.ObsidianSurface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = AppColors.ObsidianCard,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = AppColors.ObsidianBorder,
            error = AppColors.DangerRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = brand.primary,
            onPrimary = Color.White,
            primaryContainer = brand.operatorBg,
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = brand.secondary,
            onSecondary = Color.White,
            secondaryContainer = AppColors.FrostElevated,
            onSecondaryContainer = Color(0xFF1E293B),
            tertiary = brand.tertiary,
            onTertiary = Color.White,
            background = AppColors.FrostBackground,
            onBackground = Color(0xFF0F172A),
            surface = AppColors.FrostSurface,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = AppColors.FrostCard,
            onSurfaceVariant = Color(0xFF475569),
            outline = AppColors.FrostBorder,
            error = AppColors.DangerRed,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalBrandPalette provides brand) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
