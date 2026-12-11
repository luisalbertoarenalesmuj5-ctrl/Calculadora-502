package com.example.security

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object AppLockerState {
    private val unlockedPackages = ConcurrentHashMap<String, Boolean>()

    @Volatile
    var lastPromptTimestampMs: Long = 0L

    @Volatile
    var lastForegroundPackage: String? = null

    fun markPackageUnlocked(packageName: String) {
        if (packageName.isNotBlank()) {
            unlockedPackages[packageName] = true
        }
    }

    fun clearUnlockedPackage(packageName: String) {
        unlockedPackages.remove(packageName)
    }

    fun clearAllUnlockedExcept(activePackage: String?) {
        unlockedPackages.keys.toList().forEach { pkg ->
            if (pkg != activePackage) {
                unlockedPackages.remove(pkg)
            }
        }
    }

    fun clearAllUnlocked() {
        unlockedPackages.clear()
        lastForegroundPackage = null
    }

    fun isPackageUnlocked(packageName: String): Boolean {
        return unlockedPackages[packageName] == true
    }

    /**
     * Pure helper used by AppLockerForegroundService and unit tests.
     */
    fun shouldPromptLockForForegroundPackage(
        foregroundPkg: String,
        ownPackageName: String,
        lockedPackages: Set<String>,
        unlockedSet: Set<String>
    ): Boolean {
        if (foregroundPkg.isBlank() || foregroundPkg == ownPackageName) return false
        if (foregroundPkg !in lockedPackages) return false
        return foregroundPkg !in unlockedSet
    }
}

object AppLockerHelper {

    fun hasUsageStatsPermission(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
    }

    fun hasAllSystemLockPermissions(context: Context): Boolean {
        return hasUsageStatsPermission(context) && hasOverlayPermission(context)
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val pkgIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                data = Uri.fromParts("package", context.packageName, null)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedSpecific = runCatching {
            context.startActivity(pkgIntent)
            true
        }.getOrDefault(false)
        if (openedSpecific) return true

        val generalIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(generalIntent)
            true
        }.getOrDefault(false)
    }

    fun openOverlaySettings(context: Context): Boolean {
        val pkgIntent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedSpecific = runCatching {
            context.startActivity(pkgIntent)
            true
        }.getOrDefault(false)
        if (openedSpecific) return true

        val generalIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(generalIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun syncLockerServiceState(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val hasLockedApps = runCatching {
                AppDatabase.getInstance(appCtx)
                    .privateAppDao()
                    .getAllPrivateAppsOnce()
                    .any { !it.isWebApp && it.isPasswordLocked }
            }.getOrDefault(false)

            val serviceIntent = Intent(appCtx, AppLockerForegroundService::class.java)
            if (hasLockedApps && hasAllSystemLockPermissions(appCtx)) {
                runCatching { ContextCompat.startForegroundService(appCtx, serviceIntent) }
            } else {
                runCatching { appCtx.stopService(serviceIntent) }
            }
        }
    }
}
