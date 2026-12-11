package com.example

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.AppDatabase
import com.example.data.local.PrivateAppEntity
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.UserPreferences
import com.example.data.repository.CalculatorRepository
import com.example.data.repository.VaultRepository
import com.example.security.AppAliasIconManager
import com.example.security.AppLockerHelper
import com.example.security.AppLockerState
import com.example.security.SecurityPrefsManager
import com.example.security.VaultCryptoManager
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.theme.CalculatorVaultTheme
import com.example.ui.vault.AppLockScreen
import com.example.ui.vault.AppUnlockPromptDialog
import com.example.ui.vault.PersonalizationSecurityScreen
import com.example.ui.vault.PrivateBrowserTab
import com.example.ui.vault.VaultAuthScreen
import com.example.ui.vault.VaultHomeScreen
import com.example.ui.vault.VaultSettingsScreen
import com.example.ui.vault.VaultViewModel
import com.example.hideappsguide.HideAppsGuideHostScreen
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
object RouteCalculator

@Serializable
object RouteVaultAuth

@Serializable
object RouteVaultHome

@Serializable
object RouteVaultSettings

@Serializable
data class RoutePersonalizationSecurity(
    val initialAppId: Long = -1L
)

@Serializable
data class RouteHideAppsGuide(
    val initialTab: Int = 0
)

class MainActivity : FragmentActivity() {

    private var onUserTouchCallback: (() -> Unit)? = null
    private val pendingDisguisedAppIdState = mutableStateOf<Long?>(null)

    override fun onUserInteraction() {
        super.onUserInteraction()
        onUserTouchCallback?.invoke()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetId = intent.getLongExtra(AppAliasIconManager.EXTRA_DISGUISED_APP_ID, -1L)
        if (targetId > 0L) {
            pendingDisguisedAppIdState.value = targetId
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialShortcutAppId = intent?.getLongExtra(AppAliasIconManager.EXTRA_DISGUISED_APP_ID, -1L)
        if (initialShortcutAppId != null && initialShortcutAppId > 0L) {
            pendingDisguisedAppIdState.value = initialShortcutAppId
        }

        val appContext = applicationContext
        val db = AppDatabase.getInstance(appContext)
        val cryptoManager = VaultCryptoManager()
        val securityPrefs = SecurityPrefsManager(appContext, cryptoManager)
        val prefsRepo = PreferencesRepository(appContext)
        val calcRepo = CalculatorRepository(db.calcHistoryDao())
        val vaultRepo = VaultRepository(appContext, db, cryptoManager)

        setContent {
            val prefsOrNull by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
            val userPrefs = prefsOrNull ?: UserPreferences()
            val securitySummary by securityPrefs.summary.collectAsStateWithLifecycle()

            var hasUnlockedLaunchSession by remember { mutableStateOf(false) }
            var lastInteractionElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

            DisposableEffect(Unit) {
                onUserTouchCallback = {
                    lastInteractionElapsedMs = SystemClock.elapsedRealtime()
                }
                onDispose {
                    onUserTouchCallback = null
                }
            }

            val calcViewModel = remember {
                CalculatorViewModel(calcRepo, prefsRepo, securityPrefs)
            }
            val vaultViewModel = remember {
                VaultViewModel(vaultRepo, prefsRepo)
            }

            val customWallpaperBitmap by vaultViewModel.customWallpaperBitmap.collectAsStateWithLifecycle()

            LaunchedEffect(userPrefs.customBackgroundFileName) {
                vaultViewModel.loadCustomWallpaper(userPrefs.customBackgroundFileName)
            }

            // Apply FLAG_SECURE dynamically when user enables screenshot protection
            LaunchedEffect(userPrefs.flagSecureEnabled) {
                if (userPrefs.flagSecureEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val navController = rememberNavController()
            val lifecycleOwner = LocalLifecycleOwner.current

            val requiresAppLaunchLock = false

            // Auto-lock Private Vault when moving to background and sync hidden app states
            DisposableEffect(lifecycleOwner, userPrefs.autoLockOnBackground) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            lastInteractionElapsedMs = SystemClock.elapsedRealtime()
                            vaultViewModel.syncAppsState()
                            AppLockerHelper.syncLockerServiceState(appContext)
                        }
                        Lifecycle.Event.ON_STOP -> {
                            vaultViewModel.syncAppsState()
                            if (userPrefs.autoLockOnBackground) {
                                vaultViewModel.stopAudioPlayback()
                                val currentRoute = navController.currentDestination?.route
                                if (currentRoute != null && !currentRoute.contains("RouteCalculator")) {
                                    navController.popBackStack(RouteCalculator, inclusive = false)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            var pendingShortcutTargetApp by remember { mutableStateOf<PrivateAppEntity?>(null) }
            var activeShortcutWebApp by remember { mutableStateOf<PrivateAppEntity?>(null) }
            val disguisedShortcutAppId by pendingDisguisedAppIdState

            LaunchedEffect(disguisedShortcutAppId) {
                val id = disguisedShortcutAppId ?: return@LaunchedEffect
                pendingDisguisedAppIdState.value = null
                val app = vaultViewModel.getPrivateAppById(id) ?: return@LaunchedEffect
                if (app.isPasswordLocked) {
                    pendingShortcutTargetApp = app
                } else {
                    if (app.isWebApp) {
                        activeShortcutWebApp = app
                    } else {
                        AppLockerState.markPackageUnlocked(app.packageName)
                        vaultViewModel.launchInstalledPrivateApp(app)
                    }
                }
            }

            CalculatorVaultTheme(
                themeMode = userPrefs.themeMode,
                accentPalette = userPrefs.accentPalette
            ) {
                if (requiresAppLaunchLock && pendingShortcutTargetApp == null) {
                    AppLockScreen(
                        securityPrefs = securityPrefs,
                        isBiometricEnabled = userPrefs.biometricEnabled,
                        onUnlocked = {
                            lastInteractionElapsedMs = SystemClock.elapsedRealtime()
                            hasUnlockedLaunchSession = true
                        }
                    )
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = RouteCalculator
                    ) {
                        composable<RouteCalculator> {
                            CalculatorScreen(
                                viewModel = calcViewModel,
                                userPrefs = userPrefs,
                                isVaultConfigured = securitySummary.isConfigured,
                                customWallpaperBitmap = customWallpaperBitmap,
                                onOpenVaultAuthOrSetup = {
                                    navController.navigate(RouteVaultAuth)
                                },
                                onVaultUnlocked = {
                                    navController.navigate(RouteVaultHome) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable<RouteVaultAuth> {
                            VaultAuthScreen(
                                securityPrefs = securityPrefs,
                                isBiometricEnabled = userPrefs.biometricEnabled,
                                onToggleBiometric = { vaultViewModel.setBiometricEnabled(it) },
                                onBackToCalculator = {
                                    navController.popBackStack(RouteCalculator, inclusive = false)
                                },
                                onAuthenticated = {
                                    lastInteractionElapsedMs = SystemClock.elapsedRealtime()
                                    navController.navigate(RouteVaultHome) {
                                        popUpTo(RouteCalculator) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable<RouteVaultHome> {
                            VaultHomeScreen(
                                viewModel = vaultViewModel,
                                securityPrefs = securityPrefs,
                                biometricEnabled = userPrefs.biometricEnabled,
                                onOpenPersonalizationSecurity = { targetAppId ->
                                    navController.navigate(
                                        RoutePersonalizationSecurity(
                                            initialAppId = targetAppId ?: -1L
                                        )
                                    )
                                },
                                onOpenHideAppsGuide = { initialTab ->
                                    navController.navigate(RouteHideAppsGuide(initialTab = initialTab))
                                },
                                onOpenSettings = {
                                    navController.navigate(RouteVaultSettings)
                                },
                                onLockAndExit = {
                                    vaultViewModel.stopAudioPlayback()
                                    navController.popBackStack(RouteCalculator, inclusive = false)
                                }
                            )
                        }

                        composable<RouteVaultSettings> {
                            VaultSettingsScreen(
                                viewModel = vaultViewModel,
                                securityPrefs = securityPrefs,
                                userPrefs = userPrefs,
                                onOpenPersonalizationSecurity = {
                                    navController.navigate(RoutePersonalizationSecurity())
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<RoutePersonalizationSecurity> { backStackEntry ->
                            val args = backStackEntry.toRoute<RoutePersonalizationSecurity>()
                            PersonalizationSecurityScreen(
                                viewModel = vaultViewModel,
                                securityPrefs = securityPrefs,
                                userPrefs = userPrefs,
                                initialAppId = args.initialAppId,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<RouteHideAppsGuide> { backStackEntry ->
                            val args = backStackEntry.toRoute<RouteHideAppsGuide>()
                            HideAppsGuideHostScreen(
                                viewModel = vaultViewModel,
                                securityPrefs = securityPrefs,
                                userPrefs = userPrefs,
                                initialTab = args.initialTab,
                                onCustomizeApp = { app ->
                                    navController.navigate(
                                        RoutePersonalizationSecurity(initialAppId = app.id)
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }

                pendingShortcutTargetApp?.let { targetApp ->
                    AppUnlockPromptDialog(
                        app = targetApp,
                        securityPrefs = securityPrefs,
                        biometricEnabled = userPrefs.biometricEnabled,
                        onVerifyAppPassword = { target, pwd ->
                            vaultViewModel.verifyPrivateAppPassword(target, pwd)
                        },
                        onUnlocked = {
                            lastInteractionElapsedMs = SystemClock.elapsedRealtime()
                            hasUnlockedLaunchSession = true
                            pendingShortcutTargetApp = null
                            if (targetApp.isWebApp) {
                                activeShortcutWebApp = targetApp
                            } else {
                                AppLockerState.markPackageUnlocked(targetApp.packageName)
                                vaultViewModel.launchInstalledPrivateApp(targetApp)
                            }
                        },
                        onDismiss = { pendingShortcutTargetApp = null }
                    )
                }

                activeShortcutWebApp?.let { webApp ->
                    Dialog(
                        onDismissRequest = { activeShortcutWebApp = null },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { activeShortcutWebApp = null }) {
                                        Icon(Icons.Default.Close, contentDescription = "Cerrar Web App")
                                    }
                                    Text(
                                        text = "${webApp.displayName} (PROTEGIDA)",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                PrivateBrowserTab(initialUrl = webApp.webUrl)
                            }
                        }
                    }
                }
            }
        }
    }
}
