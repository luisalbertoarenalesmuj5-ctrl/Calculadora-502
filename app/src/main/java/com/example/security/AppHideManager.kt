package com.example.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

enum class HideOperationStatus {
    HIDDEN_IN_SYSTEM,
    UNHIDDEN_IN_SYSTEM,
    NOT_DEVICE_OWNER,
    FAILED
}

enum class AppProtectionStatus(
    val label: String,
    val description: String
) {
    PROTEGIDA(
        label = "PROTEGIDA",
        description = "Está dentro de un mecanismo real de aislamiento."
    ),
    AGREGADA(
        label = "AGREGADA",
        description = "Solamente está registrada dentro de Calculator Vault Pro."
    ),
    NO_OCULTA(
        label = "NO OCULTA",
        description = "Sigue apareciendo en el inicio de Android."
    ),
    NO_COMPATIBLE(
        label = "NO COMPATIBLE",
        description = "El dispositivo no permite realizar la función solicitada."
    );

    companion object {
        fun fromStored(value: String?): AppProtectionStatus {
            return entries.firstOrNull { it.name == value } ?: AGREGADA
        }
    }
}

data class SystemHideCapabilities(
    val isDeviceOwner: Boolean,
    val isProfileOwner: Boolean,
    val isAdminActive: Boolean,
    val adminComponentShortName: String
) {
    val canHideSystemApps: Boolean get() = isDeviceOwner || isProfileOwner
}

data class DevicePrivacyReport(
    val androidRelease: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val isSamsungDevice: Boolean,
    val isSamsungSecureFolderInstalled: Boolean,
    val supportsNativeAndroidPrivateSpace: Boolean,
    val supportsWebAppIsolation: Boolean,
    val hasLauncherQueryAccess: Boolean,
    val canOpenSecuritySettings: Boolean,
    val systemHideCapabilities: SystemHideCapabilities
) {
    val canHideInstalledAppsFromCalculator: Boolean
        get() = systemHideCapabilities.canHideSystemApps
}

data class AppVerificationResult(
    val status: AppProtectionStatus,
    val isWebApp: Boolean,
    val isInstalled: Boolean,
    val isVisibleInLauncher: Boolean,
    val isHiddenByDpm: Boolean,
    val isDeviceOwnerCapable: Boolean,
    val reason: String,
    val checkedAt: Long = System.currentTimeMillis()
)

class AppHideManager(private val context: Context) {

    private val dpm: DevicePolicyManager =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(context, VaultDeviceAdminReceiver::class.java)
    private val prefs = context.getSharedPreferences("vault_app_hide_state", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TEMP_UNHIDDEN_PKG = "temp_unhidden_pkg"
        const val SAMSUNG_SECURE_FOLDER_PACKAGE = "com.samsung.knox.securefolder"

        /**
         * Pure state evaluator used by live verification and unit tests.
         * Never returns PROTEGIDA if a native Android app is still visible on the launcher.
         */
        fun evaluateProtectionStatus(
            isWebApp: Boolean,
            isOwnPackage: Boolean,
            isInstalled: Boolean,
            isVisibleInLauncher: Boolean,
            isHiddenByDpm: Boolean,
            canHideSystemApps: Boolean,
            shouldHideInSystem: Boolean,
            checkedAt: Long = System.currentTimeMillis()
        ): AppVerificationResult {
            if (isWebApp) {
                return AppVerificationResult(
                    status = AppProtectionStatus.PROTEGIDA,
                    isWebApp = true,
                    isInstalled = false,
                    isVisibleInLauncher = false,
                    isHiddenByDpm = false,
                    isDeviceOwnerCapable = canHideSystemApps,
                    reason = "Se ejecuta aislada dentro del navegador cifrado de Calculator; no aparece en el inicio de Android.",
                    checkedAt = checkedAt
                )
            }

            if (isOwnPackage) {
                return AppVerificationResult(
                    status = AppProtectionStatus.NO_COMPATIBLE,
                    isWebApp = false,
                    isInstalled = isInstalled,
                    isVisibleInLauncher = isVisibleInLauncher,
                    isHiddenByDpm = false,
                    isDeviceOwnerCapable = canHideSystemApps,
                    reason = "Calculator no puede ocultarse a sí misma como aplicación privada.",
                    checkedAt = checkedAt
                )
            }

            // Real isolation ONLY when system hiding is active AND verified absent from launcher.
            if (canHideSystemApps && isHiddenByDpm && !isVisibleInLauncher && isInstalled) {
                return AppVerificationResult(
                    status = AppProtectionStatus.PROTEGIDA,
                    isWebApp = false,
                    isInstalled = true,
                    isVisibleInLauncher = false,
                    isHiddenByDpm = true,
                    isDeviceOwnerCapable = true,
                    reason = "Oculta del inicio de Android y verificada sin acceso visible en el lanzador.",
                    checkedAt = checkedAt
                )
            }

            if (!isInstalled) {
                return AppVerificationResult(
                    status = AppProtectionStatus.AGREGADA,
                    isWebApp = false,
                    isInstalled = false,
                    isVisibleInLauncher = false,
                    isHiddenByDpm = false,
                    isDeviceOwnerCapable = canHideSystemApps,
                    reason = "La aplicación no está instalada actualmente en este dispositivo; solo figura en el registro de Calculator.",
                    checkedAt = checkedAt
                )
            }

            if (!shouldHideInSystem) {
                return AppVerificationResult(
                    status = AppProtectionStatus.AGREGADA,
                    isWebApp = false,
                    isInstalled = true,
                    isVisibleInLauncher = isVisibleInLauncher,
                    isHiddenByDpm = isHiddenByDpm,
                    isDeviceOwnerCapable = canHideSystemApps,
                    reason = if (isVisibleInLauncher) {
                        "Solamente está registrada dentro de Calculator Vault Pro. Permanece visible en el inicio de Android."
                    } else {
                        "Solamente está registrada dentro de Calculator Vault Pro."
                    },
                    checkedAt = checkedAt
                )
            }

            if (!canHideSystemApps) {
                return AppVerificationResult(
                    status = AppProtectionStatus.NO_COMPATIBLE,
                    isWebApp = false,
                    isInstalled = true,
                    isVisibleInLauncher = isVisibleInLauncher,
                    isHiddenByDpm = false,
                    isDeviceOwnerCapable = false,
                    reason = if (isVisibleInLauncher) {
                        "El dispositivo no permite a apps estándar ocultar aplicaciones instaladas. La app sigue apareciendo en el inicio de Android."
                    } else {
                        "El dispositivo no otorga permiso administrativo de sistema para controlar la visibilidad de esta aplicación."
                    },
                    checkedAt = checkedAt
                )
            }

            return AppVerificationResult(
                status = AppProtectionStatus.NO_OCULTA,
                isWebApp = false,
                isInstalled = true,
                isVisibleInLauncher = isVisibleInLauncher,
                isHiddenByDpm = isHiddenByDpm,
                isDeviceOwnerCapable = true,
                reason = "Comprobación real: la aplicación sigue apareciendo en el inicio de Android y no quedó aislada.",
                checkedAt = checkedAt
            )
        }
    }

    fun getCapabilities(): SystemHideCapabilities {
        val isDeviceOwner = runCatching { dpm.isDeviceOwnerApp(context.packageName) }.getOrDefault(false)
        val isProfileOwner = runCatching { dpm.isProfileOwnerApp(context.packageName) }.getOrDefault(false)
        val isAdminActive = runCatching { dpm.isAdminActive(adminComponent) }.getOrDefault(false)
        return SystemHideCapabilities(
            isDeviceOwner = isDeviceOwner,
            isProfileOwner = isProfileOwner,
            isAdminActive = isAdminActive,
            adminComponentShortName = adminComponent.flattenToShortString()
        )
    }

    fun getDevicePrivacyReport(): DevicePrivacyReport {
        val caps = getCapabilities()
        val manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Android" }
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        val isSamsung = manufacturer.equals("samsung", ignoreCase = true) ||
            brand.equals("samsung", ignoreCase = true)

        val secureFolderInstalled = isSamsung && isPackageInstalled(SAMSUNG_SECURE_FOLDER_PACKAGE)
        val hasLauncherQuery = runCatching {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            queryActivitiesCompat(mainIntent).isNotEmpty()
        }.getOrDefault(false)

        val canOpenSecurity = runCatching {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS)
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)

        return DevicePrivacyReport(
            androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { Build.VERSION.SDK_INT.toString() },
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = manufacturer.replaceFirstChar { it.uppercase() },
            model = model,
            isSamsungDevice = isSamsung,
            isSamsungSecureFolderInstalled = secureFolderInstalled,
            supportsNativeAndroidPrivateSpace = Build.VERSION.SDK_INT >= 35,
            supportsWebAppIsolation = true,
            hasLauncherQueryAccess = hasLauncherQuery,
            canOpenSecuritySettings = canOpenSecurity,
            systemHideCapabilities = caps
        )
    }

    fun canHideSystemApps(): Boolean = getCapabilities().canHideSystemApps

    fun isPackageHiddenInSystem(packageName: String): Boolean {
        if (!canHideSystemApps()) return false
        return runCatching {
            dpm.isApplicationHidden(adminComponent, packageName)
        }.getOrDefault(false)
    }

    fun isAppVisibleInLauncher(packageName: String): Boolean {
        if (packageName.isBlank() || packageName.startsWith("webapp:")) return false
        return runCatching {
            val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(packageName)
            }
            val activities = queryActivitiesCompat(launcherIntent)
            if (activities.isNotEmpty()) {
                true
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName) != null
            }
        }.getOrDefault(false)
    }

    fun isPackageInstalled(packageName: String): Boolean {
        if (packageName.isBlank() || packageName.startsWith("webapp:")) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.MATCH_UNINSTALLED_PACKAGES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_UNINSTALLED_PACKAGES)
            }
            true
        }.getOrDefault(false)
    }

    fun verifyApp(
        packageName: String,
        isWebApp: Boolean,
        shouldHideInSystem: Boolean
    ): AppVerificationResult {
        val caps = getCapabilities()
        if (isWebApp) {
            return evaluateProtectionStatus(
                isWebApp = true,
                isOwnPackage = false,
                isInstalled = false,
                isVisibleInLauncher = false,
                isHiddenByDpm = false,
                canHideSystemApps = caps.canHideSystemApps,
                shouldHideInSystem = false
            )
        }
        val isOwnPackage = packageName == context.packageName
        val isInstalled = isPackageInstalled(packageName)
        val isVisibleInLauncher = isAppVisibleInLauncher(packageName)
        val isHiddenByDpm = caps.canHideSystemApps && isPackageHiddenInSystem(packageName)

        return evaluateProtectionStatus(
            isWebApp = false,
            isOwnPackage = isOwnPackage,
            isInstalled = isInstalled,
            isVisibleInLauncher = isVisibleInLauncher,
            isHiddenByDpm = isHiddenByDpm,
            canHideSystemApps = caps.canHideSystemApps,
            shouldHideInSystem = shouldHideInSystem
        )
    }

    fun hideAppInSystem(packageName: String): HideOperationStatus {
        if (packageName == context.packageName) return HideOperationStatus.FAILED
        if (!canHideSystemApps()) return HideOperationStatus.NOT_DEVICE_OWNER
        return runCatching {
            val ok = dpm.setApplicationHidden(adminComponent, packageName, true)
            if (ok) HideOperationStatus.HIDDEN_IN_SYSTEM else HideOperationStatus.FAILED
        }.getOrDefault(HideOperationStatus.FAILED)
    }

    fun unhideAppInSystem(packageName: String): HideOperationStatus {
        if (!canHideSystemApps()) return HideOperationStatus.NOT_DEVICE_OWNER
        return runCatching {
            val ok = dpm.setApplicationHidden(adminComponent, packageName, false)
            if (ok) HideOperationStatus.UNHIDDEN_IN_SYSTEM else HideOperationStatus.FAILED
        }.getOrDefault(HideOperationStatus.FAILED)
    }

    fun launchPrivateApp(packageName: String): Boolean {
        if (canHideSystemApps() && isPackageHiddenInSystem(packageName)) {
            val res = unhideAppInSystem(packageName)
            if (res == HideOperationStatus.UNHIDDEN_IN_SYSTEM) {
                prefs.edit().putString(KEY_TEMP_UNHIDDEN_PKG, packageName).apply()
            }
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun rehideTemporarilyUnhiddenApp() {
        val pkg = prefs.getString(KEY_TEMP_UNHIDDEN_PKG, null) ?: return
        if (canHideSystemApps()) {
            hideAppInSystem(pkg)
        }
        prefs.edit().remove(KEY_TEMP_UNHIDDEN_PKG).apply()
    }

    fun openAndroidSecuritySettings(): Boolean {
        val securityIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val startedSecurity = runCatching {
            context.startActivity(securityIntent)
            true
        }.getOrDefault(false)
        if (startedSecurity) return true

        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    fun openSamsungSecureFolderOrSettings(): Boolean {
        val sfIntent = context.packageManager.getLaunchIntentForPackage(SAMSUNG_SECURE_FOLDER_PACKAGE)
        if (sfIntent != null) {
            sfIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(sfIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return openAndroidSecuritySettings()
    }

    private fun queryActivitiesCompat(intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, 0)
        }
}
