package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.preferences.AccentPalette

data class VaultBrandPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val glowPurple: Color,
    val glowBlue: Color,
    val operatorBg: Color,
    val equalsStart: Color,
    val equalsEnd: Color
)

object AppColors {
    // Core Obsidian Dark Surfaces
    val ObsidianBlack = Color(0xFF06060B)
    val ObsidianSurface = Color(0xFF0E0E18)
    val ObsidianElevated = Color(0xFF161626)
    val ObsidianCard = Color(0xFF1C1C30)
    val ObsidianBorder = Color(0xFF2B2B46)

    // Light Mode Surfaces
    val FrostBackground = Color(0xFFF4F5FC)
    val FrostSurface = Color(0xFFFFFFFF)
    val FrostElevated = Color(0xFFEAECFA)
    val FrostCard = Color(0xFFE2E5F6)
    val FrostBorder = Color(0xFFC9CEEA)

    // Accents
    val ElectricPurple = Color(0xFF8B5CF6)
    val VividPurple = Color(0xFFA855F7)
    val DeepViolet = Color(0xFF6D28D9)
    val CobaltBlue = Color(0xFF2979FF)
    val NeonCyanBlue = Color(0xFF00B0FF)
    val RoyalIndigo = Color(0xFF4F46E5)

    // Semantic
    val DangerRed = Color(0xFFEF4444)
    val SuccessGreen = Color(0xFF10B981)
    val WarningAmber = Color(0xFFF59E0B)

    // Note Tag Colors
    val NoteTags = listOf(
        Color(0xFF2D2B55),
        Color(0xFF1E3A8A),
        Color(0xFF4C1D95),
        Color(0xFF0F766E),
        Color(0xFF831843),
        Color(0xFF92400E)
    )

    // Folder Colors
    val FolderColors = listOf(
        Color(0xFF8B5CF6),
        Color(0xFF2979FF),
        Color(0xFF00B0FF),
        Color(0xFFEC4899),
        Color(0xFF10B981),
        Color(0xFFF59E0B)
    )

    fun brandPaletteFor(accent: AccentPalette, isDark: Boolean): VaultBrandPalette {
        return when (accent) {
            AccentPalette.PURPLE_BLUE -> VaultBrandPalette(
                primary = if (isDark) Color(0xFF9D6BFF) else Color(0xFF6D28D9),
                secondary = if (isDark) Color(0xFF3B82F6) else Color(0xFF1D4ED8),
                tertiary = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                glowPurple = Color(0xFF7C4DFF),
                glowBlue = Color(0xFF2979FF),
                operatorBg = if (isDark) Color(0xFF221B3D) else Color(0xFFEDE9FE),
                equalsStart = Color(0xFF7C4DFF),
                equalsEnd = Color(0xFF2979FF)
            )
            AccentPalette.COBALT_ELECTRIC -> VaultBrandPalette(
                primary = if (isDark) Color(0xFF3B82F6) else Color(0xFF1D4ED8),
                secondary = if (isDark) Color(0xFF8B5CF6) else Color(0xFF6D28D9),
                tertiary = if (isDark) Color(0xFF00E5FF) else Color(0xFF0284C7),
                glowPurple = Color(0xFF4F46E5),
                glowBlue = Color(0xFF00B0FF),
                operatorBg = if (isDark) Color(0xFF132544) else Color(0xFFDBEAFE),
                equalsStart = Color(0xFF2979FF),
                equalsEnd = Color(0xFF00B0FF)
            )
            AccentPalette.ROYAL_VIOLET -> VaultBrandPalette(
                primary = if (isDark) Color(0xFFC084FC) else Color(0xFF7E22CE),
                secondary = if (isDark) Color(0xFF6366F1) else Color(0xFF4338CA),
                tertiary = if (isDark) Color(0xFFF472B6) else Color(0xFFDB2777),
                glowPurple = Color(0xFFA855F7),
                glowBlue = Color(0xFF6366F1),
                operatorBg = if (isDark) Color(0xFF2A1845) else Color(0xFFF3E8FF),
                equalsStart = Color(0xFF9333EA),
                equalsEnd = Color(0xFF4F46E5)
            )
            AccentPalette.CYBER_CYAN -> VaultBrandPalette(
                primary = if (isDark) Color(0xFF00E5FF) else Color(0xFF0369A1),
                secondary = if (isDark) Color(0xFF7C4DFF) else Color(0xFF5B21B6),
                tertiary = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                glowPurple = Color(0xFF6366F1),
                glowBlue = Color(0xFF00E5FF),
                operatorBg = if (isDark) Color(0xFF102A3D) else Color(0xFFE0F2FE),
                equalsStart = Color(0xFF00B0FF),
                equalsEnd = Color(0xFF7C4DFF)
            )
            AccentPalette.INDIGO_AURORA -> VaultBrandPalette(
                primary = if (isDark) Color(0xFF818CF8) else Color(0xFF4338CA),
                secondary = if (isDark) Color(0xFFA78BFA) else Color(0xFF6D28D9),
                tertiary = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                glowPurple = Color(0xFF6366F1),
                glowBlue = Color(0xFF38BDF8),
                operatorBg = if (isDark) Color(0xFF1E2246) else Color(0xFFE0E7FF),
                equalsStart = Color(0xFF4F46E5),
                equalsEnd = Color(0xFF7C3AED)
            )
        }
    }
}
