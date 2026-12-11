package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "calculator_prefs")

enum class AppThemeMode { DARK, LIGHT, SYSTEM }

enum class AccentPalette(val label: String) {
    PURPLE_BLUE("Obsidiana Púrpura"),
    COBALT_ELECTRIC("Azul Eléctrico"),
    ROYAL_VIOLET("Violeta Real"),
    CYBER_CYAN("Cian Nocturno"),
    INDIGO_AURORA("Índigo Aurora")
}

enum class CalculatorStyle(val label: String) {
    CLASSIC_MODERN("Clásica Moderna"),
    MINIMAL_OLED("Minimalista OLED"),
    NEON_CYBER("Neón Cyber")
}

enum class BackgroundStyle(val label: String) {
    AURORA_ART("Aurora Púrpura"),
    DEEP_OBSIDIAN("Negro Puro"),
    GRADIENT_MESH("Malla Azul-Violeta"),
    CUSTOM_IMAGE("Fondo Personalizado")
}

enum class VaultIconStyle(val label: String) {
    SHIELD("Escudo"),
    VAULT_LOCK("Bóveda"),
    KEYHOLE("Llave")
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentPalette: AccentPalette = AccentPalette.PURPLE_BLUE,
    val calculatorStyle: CalculatorStyle = CalculatorStyle.CLASSIC_MODERN,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.AURORA_ART,
    val customBackgroundFileName: String? = null,
    val vaultIconStyle: VaultIconStyle = VaultIconStyle.SHIELD,
    val isDegreeMode: Boolean = true,
    val biometricEnabled: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val autoLockOnBackground: Boolean = true,
    val hideVaultIcon: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val CALCULATOR_STYLE = stringPreferencesKey("calculator_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val CUSTOM_BG_FILE = stringPreferencesKey("custom_bg_file")
        val VAULT_ICON_STYLE = stringPreferencesKey("vault_icon_style")
        val DEGREE_MODE = booleanPreferencesKey("degree_mode")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val FLAG_SECURE_ENABLED = booleanPreferencesKey("flag_secure_enabled")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock_on_background")
        val HIDE_VAULT_ICON = booleanPreferencesKey("hide_vault_icon")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() }
                ?: AccentPalette.PURPLE_BLUE,
            calculatorStyle = prefs[Keys.CALCULATOR_STYLE]?.let { runCatching { CalculatorStyle.valueOf(it) }.getOrNull() }
                ?: CalculatorStyle.CLASSIC_MODERN,
            backgroundStyle = prefs[Keys.BACKGROUND_STYLE]?.let { runCatching { BackgroundStyle.valueOf(it) }.getOrNull() }
                ?: BackgroundStyle.AURORA_ART,
            customBackgroundFileName = prefs[Keys.CUSTOM_BG_FILE],
            vaultIconStyle = prefs[Keys.VAULT_ICON_STYLE]?.let { runCatching { VaultIconStyle.valueOf(it) }.getOrNull() }
                ?: VaultIconStyle.SHIELD,
            isDegreeMode = prefs[Keys.DEGREE_MODE] ?: true,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE_ENABLED] ?: false,
            autoLockOnBackground = prefs[Keys.AUTO_LOCK] ?: true,
            hideVaultIcon = prefs[Keys.HIDE_VAULT_ICON] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setCalculatorStyle(style: CalculatorStyle) {
        context.dataStore.edit { it[Keys.CALCULATOR_STYLE] = style.name }
    }

    suspend fun setBackgroundStyle(style: BackgroundStyle) {
        context.dataStore.edit { it[Keys.BACKGROUND_STYLE] = style.name }
    }

    suspend fun setCustomBackgroundFileName(fileName: String?) {
        context.dataStore.edit {
            if (fileName == null) it.remove(Keys.CUSTOM_BG_FILE)
            else it[Keys.CUSTOM_BG_FILE] = fileName
        }
    }

    suspend fun setVaultIconStyle(style: VaultIconStyle) {
        context.dataStore.edit { it[Keys.VAULT_ICON_STYLE] = style.name }
    }

    suspend fun setDegreeMode(isDegree: Boolean) {
        context.dataStore.edit { it[Keys.DEGREE_MODE] = isDegree }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLAG_SECURE_ENABLED] = enabled }
    }

    suspend fun setAutoLockOnBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LOCK] = enabled }
    }

    suspend fun setHideVaultIcon(hidden: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_VAULT_ICON] = hidden }
    }
}
