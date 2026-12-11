package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.UserPreferences
import com.example.data.repository.CalculatorRepository
import com.example.data.repository.VaultRepository
import com.example.security.SecurityPrefsManager
import com.example.security.VaultCryptoManager
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.theme.CalculatorVaultTheme
import com.example.ui.vault.VaultAuthScreen
import com.example.ui.vault.VaultHomeScreen
import com.example.ui.vault.VaultSettingsScreen
import com.example.ui.vault.VaultViewModel
import kotlinx.serialization.Serializable

@Serializable
object RouteCalculator

@Serializable
object RouteVaultAuth

@Serializable
object RouteVaultHome

@Serializable
object RouteVaultSettings

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContext = applicationContext
        val db = AppDatabase.getInstance(appContext)
        val cryptoManager = VaultCryptoManager()
        val securityPrefs = SecurityPrefsManager(appContext, cryptoManager)
        val prefsRepo = PreferencesRepository(appContext)
        val calcRepo = CalculatorRepository(db.calcHistoryDao())
        val vaultRepo = VaultRepository(appContext, db, cryptoManager)

        setContent {
            val userPrefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())
            val securitySummary by securityPrefs.summary.collectAsStateWithLifecycle()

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

            // Auto-lock Private Vault when app moves to background, and re-hide temporarily launched apps
            DisposableEffect(lifecycleOwner, userPrefs.autoLockOnBackground) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            vaultViewModel.syncAppsState()
                        }
                        Lifecycle.Event.ON_STOP -> {
                            vaultViewModel.syncAppsState()
                            if (userPrefs.autoLockOnBackground) {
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

            CalculatorVaultTheme(
                themeMode = userPrefs.themeMode,
                accentPalette = userPrefs.accentPalette
            ) {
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
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
