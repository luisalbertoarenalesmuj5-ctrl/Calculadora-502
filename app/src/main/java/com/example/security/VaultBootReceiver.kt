package com.example.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VaultBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val hideManager = AppHideManager(context.applicationContext)
                if (hideManager.canHideSystemApps()) {
                    val apps = AppDatabase.getInstance(context.applicationContext)
                        .privateAppDao()
                        .getAllPrivateAppsOnce()
                    apps.filter { !it.isWebApp && it.shouldHideInSystem }
                        .forEach { app ->
                            hideManager.hideAppInSystem(app.packageName)
                        }
                }
                AppLockerHelper.syncLockerServiceState(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
