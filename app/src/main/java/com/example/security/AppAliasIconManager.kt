package com.example.security

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import java.io.File
import java.util.UUID

enum class LauncherIconPreset(
    val aliasClassName: String?,
    val displayName: String,
    val defaultLauncherLabel: String,
    @DrawableRes val iconRes: Int
) {
    CALCULATOR(
        aliasClassName = "com.example.alias.CalculatorAlias",
        displayName = "Calculadora",
        defaultLauncherLabel = "Calculator",
        iconRes = R.mipmap.ic_launcher
    ),
    CALENDAR(
        aliasClassName = "com.example.alias.CalendarAlias",
        displayName = "Calendario",
        defaultLauncherLabel = "Calendario",
        iconRes = R.drawable.ic_alias_calendar
    ),
    NOTES(
        aliasClassName = "com.example.alias.NotesAlias",
        displayName = "Notas",
        defaultLauncherLabel = "Notas",
        iconRes = R.drawable.ic_alias_notes
    ),
    MUSIC(
        aliasClassName = "com.example.alias.MusicAlias",
        displayName = "Música",
        defaultLauncherLabel = "Música",
        iconRes = R.drawable.ic_alias_music
    ),
    CAMERA(
        aliasClassName = "com.example.alias.CameraAlias",
        displayName = "Cámara",
        defaultLauncherLabel = "Cámara",
        iconRes = R.drawable.ic_alias_camera
    ),
    TOOLS(
        aliasClassName = "com.example.alias.ToolsAlias",
        displayName = "Herramientas",
        defaultLauncherLabel = "Herramientas",
        iconRes = R.drawable.ic_alias_tools
    ),
    CUSTOM_GALLERY(
        aliasClassName = null,
        displayName = "Galería",
        defaultLauncherLabel = "Calculator",
        iconRes = R.mipmap.ic_launcher
    );

    companion object {
        val officialAliasPresets: List<LauncherIconPreset>
            get() = entries.filter { it.aliasClassName != null }

        fun fromName(name: String?): LauncherIconPreset {
            return entries.firstOrNull { it.name == name } ?: CALCULATOR
        }
    }
}

sealed class IconApplyResult {
    data class AliasApplied(val preset: LauncherIconPreset, val activeLabel: String) : IconApplyResult()
    data class ShortcutPinned(val label: String) : IconApplyResult()
    data class UnsupportedOrFailed(val message: String) : IconApplyResult()
}

class AppAliasIconManager(private val context: Context) {

    private val customIconFile = File(context.filesDir, "custom_launcher_icon.png")
    private val appCustomIconsDir = File(context.filesDir, "app_custom_icons").apply {
        if (!exists()) mkdirs()
        runCatching {
            val noMedia = File(this, ".nomedia")
            if (!noMedia.exists()) noMedia.createNewFile()
        }
    }

    companion object {
        const val ICON_PREFIX_PRESET = "PRESET:"
        const val ICON_PREFIX_FILE = "FILE:"
        const val EXTRA_DISGUISED_APP_ID = "extra_disguised_app_id"

        fun presetToIconKey(preset: LauncherIconPreset): String = "$ICON_PREFIX_PRESET${preset.name}"

        fun iconKeyToPreset(key: String): LauncherIconPreset? {
            if (!key.startsWith(ICON_PREFIX_PRESET)) return null
            val raw = key.removePrefix(ICON_PREFIX_PRESET)
            return LauncherIconPreset.entries.firstOrNull { it.name == raw }
        }
    }

    fun getAliasComponentName(preset: LauncherIconPreset): ComponentName? {
        val cls = preset.aliasClassName ?: return null
        return ComponentName(context.packageName, cls)
    }

    fun getCurrentlyActiveAlias(): LauncherIconPreset {
        val pm = context.packageManager
        val aliases = LauncherIconPreset.officialAliasPresets
        for (preset in aliases) {
            val comp = getAliasComponentName(preset) ?: continue
            val state = runCatching { pm.getComponentEnabledSetting(comp) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return preset
            }
        }
        return LauncherIconPreset.CALCULATOR
    }

    fun areActivityAliasesAvailable(): Boolean {
        val pm = context.packageManager
        return LauncherIconPreset.officialAliasPresets.all { preset ->
            val comp = getAliasComponentName(preset) ?: return@all false
            runCatching {
                pm.getActivityInfo(comp, PackageManager.MATCH_DISABLED_COMPONENTS)
                true
            }.getOrDefault(false)
        }
    }

    /**
     * Applies one of the 6 official Android Activity Aliases belonging strictly to Calculator Vault Pro.
     * Never modifies any other installed application.
     */
    fun applyOfficialAlias(preset: LauncherIconPreset): IconApplyResult {
        val targetComponent = getAliasComponentName(preset)
            ?: return IconApplyResult.UnsupportedOrFailed(
                "Las imágenes de galería se aplican como acceso directo personalizado."
            )

        val pm = context.packageManager
        return runCatching {
            // Enable target alias FIRST so launcher entry never vanishes mid-switch
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            LauncherIconPreset.officialAliasPresets.forEach { other ->
                if (other != preset) {
                    val otherComp = getAliasComponentName(other)
                    if (otherComp != null) {
                        pm.setComponentEnabledSetting(
                            otherComp,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }

            IconApplyResult.AliasApplied(
                preset = preset,
                activeLabel = preset.defaultLauncherLabel
            )
        }.getOrElse { error ->
            IconApplyResult.UnsupportedOrFailed(
                "Este dispositivo no permitió cambiar el Activity Alias: ${error.localizedMessage ?: "error del lanzador"}"
            )
        }
    }

    fun isPinnedShortcutSupported(): Boolean {
        return runCatching {
            ShortcutManagerCompat.isRequestPinShortcutSupported(context)
        }.getOrDefault(false)
    }

    fun requestCustomPinnedShortcut(
        preset: LauncherIconPreset,
        visibleName: String,
        customBitmap: Bitmap?
    ): IconApplyResult {
        if (!isPinnedShortcutSupported()) {
            return IconApplyResult.UnsupportedOrFailed(
                "El lanzador de este teléfono no admite fijar iconos o nombres personalizados desde la aplicación."
            )
        }

        val cleanLabel = visibleName.trim().ifBlank { preset.defaultLauncherLabel }.take(28)
        val bitmap = when {
            preset == LauncherIconPreset.CUSTOM_GALLERY && customBitmap != null -> customBitmap
            customBitmap != null && preset == LauncherIconPreset.CUSTOM_GALLERY -> customBitmap
            else -> renderPresetToBitmap(preset.iconRes)
        } ?: return IconApplyResult.UnsupportedOrFailed("No se pudo preparar la imagen del icono.")

        return runCatching {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "calc_custom_${UUID.randomUUID()}")
                .setShortLabel(cleanLabel)
                .setLongLabel(cleanLabel)
                .setIcon(IconCompat.createWithBitmap(bitmap))
                .setIntent(launchIntent)
                .build()

            val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (requested) {
                IconApplyResult.ShortcutPinned(cleanLabel)
            } else {
                IconApplyResult.UnsupportedOrFailed("No se pudo solicitar el acceso directo en el lanzador.")
            }
        }.getOrElse {
            IconApplyResult.UnsupportedOrFailed("El sistema rechazó crear el acceso personalizado.")
        }
    }

    /**
     * Saves a center-cropped 256x256 PNG icon inside private app storage for a specific PrivateAppEntity.
     */
    fun saveCustomAppIcon(appId: Long, uri: Uri): String? {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val x = ((decoded.width - side) / 2).coerceAtLeast(0)
            val y = ((decoded.height - side) / 2).coerceAtLeast(0)
            val square = Bitmap.createBitmap(decoded, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)
            val fileName = "app_${appId}_${UUID.randomUUID().toString().take(8)}.png"
            val outFile = File(appCustomIconsDir, fileName)
            outFile.outputStream().buffered().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            "$ICON_PREFIX_FILE$fileName"
        }.getOrNull()
    }

    fun loadCustomAppIconBitmap(customIconKey: String): Bitmap? {
        if (customIconKey.isBlank()) return null
        if (customIconKey.startsWith(ICON_PREFIX_FILE)) {
            val fileName = customIconKey.removePrefix(ICON_PREFIX_FILE)
            val file = File(appCustomIconsDir, fileName)
            if (!file.exists()) return null
            return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
        val preset = iconKeyToPreset(customIconKey) ?: return null
        return renderPresetToBitmap(preset.iconRes)
    }

    fun deleteCustomAppIconFile(customIconKey: String) {
        if (!customIconKey.startsWith(ICON_PREFIX_FILE)) return
        val fileName = customIconKey.removePrefix(ICON_PREFIX_FILE)
        val file = File(appCustomIconsDir, fileName)
        if (file.exists()) {
            runCatching { file.delete() }
        }
    }

    /**
     * Creates an official Android Pinned Shortcut on the Home Screen for a customized app/Web App.
     * Routes through MainActivity so per-app password/biometric protection is enforced before opening.
     * Never alters or removes the original third-party app's manifest or package.
     */
    fun requestDisguisedAppShortcut(
        appId: Long,
        visibleLabel: String,
        customIconKey: String,
        fallbackPackageName: String?
    ): IconApplyResult {
        if (!isPinnedShortcutSupported()) {
            return IconApplyResult.UnsupportedOrFailed(
                "El lanzador de este teléfono no admite fijar accesos directos personalizados desde la aplicación. El icono y nombre se aplicaron dentro de Calculator Vault Pro."
            )
        }

        val cleanLabel = visibleLabel.trim().ifBlank { "App privada" }.take(28)
        val bitmap = loadCustomAppIconBitmap(customIconKey)
            ?: fallbackPackageName?.let { pkg ->
                runCatching {
                    val drawable = context.packageManager.getApplicationIcon(pkg)
                    val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, 256, 256)
                    drawable.draw(canvas)
                    bmp
                }.getOrNull()
            }
            ?: renderPresetToBitmap(R.mipmap.ic_launcher)
            ?: return IconApplyResult.UnsupportedOrFailed("No se pudo preparar la imagen del icono.")

        return runCatching {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("calcvault://open_app/$appId")
                putExtra(EXTRA_DISGUISED_APP_ID, appId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val shortcut = ShortcutInfoCompat.Builder(
                context,
                "disguised_app_${appId}_${UUID.randomUUID().toString().take(8)}"
            )
                .setShortLabel(cleanLabel)
                .setLongLabel(cleanLabel)
                .setIcon(IconCompat.createWithBitmap(bitmap))
                .setIntent(launchIntent)
                .build()

            val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (requested) {
                IconApplyResult.ShortcutPinned(cleanLabel)
            } else {
                IconApplyResult.UnsupportedOrFailed("El lanzador no permitió crear el acceso directo.")
            }
        }.getOrElse {
            IconApplyResult.UnsupportedOrFailed("El sistema rechazó crear el acceso directo personalizado.")
        }
    }

    fun saveCustomGalleryIcon(uri: Uri): Bitmap? {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val side = minOf(decoded.width, decoded.height).coerceAtLeast(1)
            val x = ((decoded.width - side) / 2).coerceAtLeast(0)
            val y = ((decoded.height - side) / 2).coerceAtLeast(0)
            val square = Bitmap.createBitmap(decoded, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)
            customIconFile.outputStream().buffered().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            scaled
        }.getOrNull()
    }

    fun loadCustomGalleryIcon(): Bitmap? {
        if (!customIconFile.exists()) return null
        return runCatching { BitmapFactory.decodeFile(customIconFile.absolutePath) }.getOrNull()
    }

    fun clearCustomGalleryIcon() {
        if (customIconFile.exists()) customIconFile.delete()
    }

    private fun renderPresetToBitmap(@DrawableRes iconRes: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, iconRes) ?: return null
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }
}
