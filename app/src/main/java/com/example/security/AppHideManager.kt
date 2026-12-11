package com.example.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

enum class HideOperationStatus {
    HIDDEN_IN_SYSTEM,
    UNHIDDEN_IN_SYSTEM,
    NOT_DEVICE_OWNER,
    FAILED
}

data class SystemHideCapabilities(
    val isDeviceOwner: Boolean,
    val isProfileOwner: Boolean,
    val isAdminActive: Boolean,
    val adminComponentShortName: String
) {
    val canHideSystemApps: Boolean get() = isDeviceOwner || isProfileOwner
}

class AppHideManager(private val context: Context) {

    private val dpm: DevicePolicyManager =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(context, VaultDeviceAdminReceiver::class.java)
    private val prefs = context.getSharedPreferences("vault_app_hide_state", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TEMP_UNHIDDEN_PKG = "temp_unhidden_pkg"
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

    fun canHideSystemApps(): Boolean = getCapabilities().canHideSystemApps

    fun isPackageHiddenInSystem(packageName: String): Boolean {
        if (!canHideSystemApps()) return false
        return runCatching {
            dpm.isApplicationHidden(adminComponent, packageName)
        }.getOrDefault(false)
    }

    fun isPackageInstalled(packageName: String): Boolean {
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

    /**
     * Launches an app from inside the unlocked Private Vault.
     * If Device Owner is active and the app is hidden, Android requires temporarily unhiding it
     * to launch its Activity, and recording it so we immediately re-hide it upon return/lock.
     */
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

    /**
     * Re-hides any temporarily unhidden app when returning to the app or locking the vault.
     */
    fun rehideTemporarilyUnhiddenApp() {
        val pkg = prefs.getString(KEY_TEMP_UNHIDDEN_PKG, null) ?: return
        if (canHideSystemApps()) {
            hideAppInSystem(pkg)
        }
        prefs.edit().remove(KEY_TEMP_UNHIDDEN_PKG).apply()
    }
}
