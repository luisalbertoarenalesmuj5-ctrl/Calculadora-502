package com.example.security

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.PrivateAppEntity
import com.example.ui.vault.ExternalAppLockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppLockerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    @Volatile
    private var lockedAppsByPackage: Map<String, PrivateAppEntity> = emptyMap()

    @Volatile
    private var lastEventTimestampMs: Long = System.currentTimeMillis() - 3_000L

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                AppLockerState.clearAllUnlocked()
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "app_locker_protection_channel"
        private const val NOTIFICATION_ID = 4108
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        observeLockedApps()
        startForegroundMonitorLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!AppLockerHelper.hasAllSystemLockPermissions(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeLockedApps() {
        val dao = AppDatabase.getInstance(applicationContext).privateAppDao()
        serviceScope.launch {
            dao.observePrivateApps().collectLatest { list ->
                val map = list
                    .filter { !it.isWebApp && it.isPasswordLocked && it.packageName.isNotBlank() }
                    .associateBy { it.packageName }
                lockedAppsByPackage = map
                if (map.isEmpty()) {
                    stopSelf()
                }
            }
        }
    }

    private fun startForegroundMonitorLoop() {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                if (AppLockerHelper.hasAllSystemLockPermissions(applicationContext)) {
                    pollForegroundPackage(usageStatsManager)
                }
                delay(250L)
            }
        }
    }

    private fun pollForegroundPackage(usageStatsManager: UsageStatsManager) {
        val lockedMap = lockedAppsByPackage
        if (lockedMap.isEmpty()) return

        val now = System.currentTimeMillis()
        val begin = (lastEventTimestampMs - 500L).coerceAtLeast(now - 6_000L)
        val events = runCatching { usageStatsManager.queryEvents(begin, now) }.getOrNull() ?: return

        val event = UsageEvents.Event()
        var newestPkg: String? = null
        var newestTime = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumeEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumeEvent && !event.packageName.isNullOrBlank() && event.timeStamp >= newestTime) {
                newestTime = event.timeStamp
                newestPkg = event.packageName
            }
        }
        if (newestTime > 0L) {
            lastEventTimestampMs = maxOf(lastEventTimestampMs, newestTime)
        }

        val fgPkg = newestPkg ?: return
        if (fgPkg == packageName || isTransientSystemUi(fgPkg)) {
            return
        }

        if (fgPkg != AppLockerState.lastForegroundPackage) {
            AppLockerState.lastForegroundPackage = fgPkg
            AppLockerState.lastPromptTimestampMs = 0L
            AppLockerState.clearAllUnlockedExcept(fgPkg)
        }

        val targetApp = lockedMap[fgPkg] ?: return
        if (AppLockerState.isPackageUnlocked(fgPkg)) return

        val elapsedSincePrompt = now - AppLockerState.lastPromptTimestampMs
        if (elapsedSincePrompt < 1_000L) return
        AppLockerState.lastPromptTimestampMs = now

        val lockIntent = Intent(applicationContext, ExternalAppLockActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra(ExternalAppLockActivity.EXTRA_TARGET_APP_ID, targetApp.id)
            putExtra(ExternalAppLockActivity.EXTRA_TARGET_PACKAGE, targetApp.packageName)
        }
        runCatching { startActivity(lockIntent) }
    }

    private fun isTransientSystemUi(pkg: String): Boolean {
        return pkg == "com.android.systemui" ||
            pkg == "com.google.android.permissioncontroller" ||
            pkg == "com.android.permissioncontroller" ||
            pkg == "android"
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Protección de aplicaciones",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene activa la contraseña al abrir tus aplicaciones protegidas."
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Protección de apps activa")
            .setContentText("Tus aplicaciones bloqueadas pedirán contraseña al abrirlas.")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }
}
