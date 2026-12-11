package com.example.hideappsguide

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrivateAppEntity
import com.example.data.preferences.UserPreferences
import com.example.security.AppHideManager
import com.example.security.AppLockerHelper
import com.example.security.AppLockerState
import com.example.security.AppProtectionStatus
import com.example.security.BiometricHelper
import com.example.security.SecurityPrefsManager
import com.example.ui.vault.AddPrivateAppDialog
import com.example.ui.vault.AppDetailsAndVerificationDialog
import com.example.ui.vault.AppUnlockPromptDialog
import com.example.ui.vault.SystemLockPermissionDialog
import com.example.ui.vault.VaultViewModel
import kotlinx.coroutines.launch

@Composable
fun HideAppsGuideHostScreen(
    viewModel: VaultViewModel,
    securityPrefs: SecurityPrefsManager,
    userPrefs: UserPreferences,
    initialTab: Int = 0,
    onCustomizeApp: (PrivateAppEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val savedApps by viewModel.privateApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val privacyReport by viewModel.devicePrivacyReport.collectAsStateWithLifecycle()
    val verificationMap by viewModel.verificationMap.collectAsStateWithLifecycle()
    val securitySummary by securityPrefs.summary.collectAsStateWithLifecycle()

    val appHideManager = remember { AppHideManager(context) }
    val biometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var compatibilitySnapshot by remember {
        mutableStateOf(
            DeviceCompatibilitySnapshot.collect(context, appHideManager, biometricSupported)
        )
    }

    var showAddAppDialog by remember { mutableStateOf(false) }
    var showHowToHideDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var permissionWizardAppName by remember { mutableStateOf<String?>(null) }
    var selectedAppForAdmin by remember { mutableStateOf<PrivateAppEntity?>(null) }
    var pendingUnlockApp by remember { mutableStateOf<PrivateAppEntity?>(null) }
    var pendingAuthAction by remember { mutableStateOf<PendingAuthorizationAction?>(null) }
    var successBannerMessage by remember { mutableStateOf<String?>(null) }

    val guideSteps = remember(compatibilitySnapshot) {
        HideAppsGuideContent.buildGuideSteps(compatibilitySnapshot)
    }

    fun refreshSnapshot() {
        compatibilitySnapshot = DeviceCompatibilitySnapshot.collect(
            context = context,
            appHideManager = appHideManager,
            biometricSupported = biometricSupported
        )
        viewModel.syncAppsState()
        AppLockerHelper.syncLockerServiceState(context)
    }

    LaunchedEffect(Unit) {
        viewModel.loadInstalledApps()
        refreshSnapshot()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = Color(0xFF07070D),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.testTag(HideAppsGuideIds.SCREEN_GUIDE)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF07070D), Color(0xFF101327), Color(0xFF07070D))
                    )
                )
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hide_apps_guide_back")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Gestor y guía",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                IconButton(
                    onClick = { refreshSnapshot() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualizar compatibilidad",
                        tint = GuideCyanBlue
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.widthIn(max = 680.dp)
                ) {
                    HideAppsHeaderCard(
                        selectedTabIndex = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onOpenHowToHideDialog = { showHowToHideDialog = true }
                    )

                    HideAppsSuccessBanner(
                        message = successBannerMessage,
                        onDismiss = { successBannerMessage = null }
                    )

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "hide_apps_tab_transition"
                    ) { tab ->
                        if (tab == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.loadInstalledApps()
                                            showAddAppDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GuidePurple,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag(HideAppsGuideIds.ADD_HIDDEN)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Agregar aplicación", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { permissionWizardAppName = "tus aplicaciones" },
                                        border = BorderStroke(1.dp, GuideBlue),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Text(
                                            text = if (compatibilitySnapshot.hasAllAppLockPermissions) "Permisos ✓" else "Permisos",
                                            color = if (compatibilitySnapshot.hasAllAppLockPermissions) Color(0xFF4ADE80) else GuideCyanBlue
                                        )
                                    }
                                }

                                SecuritySummaryBannerCard(
                                    pinConfigured = securitySummary.isConfigured,
                                    biometricSupported = biometricSupported,
                                    biometricEnabled = userPrefs.biometricEnabled,
                                    autoLockEnabled = userPrefs.autoLockOnBackground,
                                    onConfigureOrVerifyPin = { showPinDialog = true },
                                    onToggleBiometric = { viewModel.setBiometricEnabled(it) },
                                    onToggleAutoLock = { viewModel.setAutoLockOnBackground(it) }
                                )

                                if (savedApps.isEmpty()) {
                                    EmptyPrivateAppsCard(
                                        onAddAppClick = {
                                            viewModel.loadInstalledApps()
                                            showAddAppDialog = true
                                        }
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        savedApps.forEach { app ->
                                            val verification = verificationMap[app.id]
                                            val storedStatus = verification?.status ?: AppProtectionStatus.fromStored(app.lastVerifiedStatus)
                                            val safeStatus = if (!app.isWebApp && verification?.isVisibleInLauncher == true && storedStatus == AppProtectionStatus.PROTEGIDA) {
                                                AppProtectionStatus.NO_OCULTA
                                            } else {
                                                storedStatus
                                            }
                                            PrivateAppManagerRow(
                                                app = app,
                                                status = safeStatus,
                                                verification = verification,
                                                onManageClick = { selectedAppForAdmin = app }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            HideAppsGuideStepsView(
                                snapshot = compatibilitySnapshot,
                                steps = guideSteps,
                                onStepAction = { action ->
                                    when (action) {
                                        GuideStepAction.OPEN_ADD_APP -> {
                                            viewModel.loadInstalledApps()
                                            showAddAppDialog = true
                                        }
                                        GuideStepAction.OPEN_PERMISSIONS_WIZARD -> {
                                            permissionWizardAppName = "tus aplicaciones"
                                        }
                                        GuideStepAction.OPEN_HOW_TO_HIDE_DIALOG -> {
                                            showHowToHideDialog = true
                                        }
                                        GuideStepAction.OPEN_PRIVATE_SPACE_OR_SECURITY -> {
                                            if (compatibilitySnapshot.report.isSamsungDevice) {
                                                viewModel.openSamsungSecureFolderOrSettings()
                                            } else {
                                                viewModel.openAndroidSecuritySettings()
                                            }
                                        }
                                        GuideStepAction.SCROLL_TO_APPS_LIST -> {
                                            selectedTab = 0
                                        }
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showAddAppDialog) {
        AddPrivateAppDialog(
            installedApps = installedApps,
            report = privacyReport,
            onAddInstalled = { info, alias, requestHide, initialPassword ->
                val label = alias.ifBlank { info.label }
                viewModel.saveInstalledApp(info.packageName, alias, requestHide) { newId ->
                    if (!initialPassword.isNullOrBlank()) {
                        viewModel.customizePrivateApp(
                            appId = newId,
                            displayName = label,
                            customIconKey = "",
                            isPasswordLocked = true,
                            newPassword = initialPassword,
                            clearCustomPassword = false
                        ) {
                            if (!AppLockerHelper.hasAllSystemLockPermissions(context)) {
                                permissionWizardAppName = label
                            }
                        }
                    }
                    successBannerMessage = if (requestHide && !compatibilitySnapshot.report.canHideInstalledAppsFromCalculator) {
                        "\"$label\" registrada en tu espacio privado. Android requiere permisos o perfil administrado para ocultarla del inicio."
                    } else {
                        "\"$label\" agregada correctamente a Aplicaciones privadas."
                    }
                    refreshSnapshot()
                }
                showAddAppDialog = false
            },
            onAddWebApp = { name, url, initialPassword ->
                viewModel.saveWebApp(name, url) { newId ->
                    if (!initialPassword.isNullOrBlank()) {
                        viewModel.customizePrivateApp(
                            appId = newId,
                            displayName = name,
                            customIconKey = "",
                            isPasswordLocked = true,
                            newPassword = initialPassword,
                            clearCustomPassword = false
                        )
                    }
                    successBannerMessage = "Web App \"$name\" protegida y aislada dentro del espacio privado."
                    refreshSnapshot()
                }
                showAddAppDialog = false
            },
            onOpenPrivacyGuide = {
                showAddAppDialog = false
                showHowToHideDialog = true
            },
            onDismiss = { showAddAppDialog = false }
        )
    }

    selectedAppForAdmin?.let { app ->
        val latest = savedApps.find { it.id == app.id } ?: app
        val verification = verificationMap[latest.id]
        AppDetailsAndVerificationDialog(
            app = latest,
            verification = verification,
            report = privacyReport,
            onVerifyNow = { viewModel.verifySingleApp(latest) },
            onLaunchApp = {
                selectedAppForAdmin = null
                if (latest.isPasswordLocked) {
                    pendingUnlockApp = latest
                } else if (!latest.isWebApp) {
                    AppLockerState.markPackageUnlocked(latest.packageName)
                    viewModel.launchInstalledPrivateApp(latest)
                }
            },
            onCustomizeIconAndPassword = {
                selectedAppForAdmin = null
                onCustomizeApp(latest)
            },
            onToggleHideMode = { requestHide ->
                selectedAppForAdmin = null
                pendingAuthAction = if (requestHide) {
                    PendingAuthorizationAction.AttemptSystemHide(latest)
                } else {
                    PendingAuthorizationAction.RegisterOnly(latest)
                }
            },
            onOpenAndroidAppSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", latest.packageName, null)
                }
                runCatching { context.startActivity(intent) }
                selectedAppForAdmin = null
            },
            onOpenPrivacyGuide = {
                selectedAppForAdmin = null
                showHowToHideDialog = true
            },
            onRemove = {
                selectedAppForAdmin = null
                pendingAuthAction = PendingAuthorizationAction.RestoreAndRemove(latest)
            },
            onDismiss = { selectedAppForAdmin = null }
        )
    }

    pendingAuthAction?.let { action ->
        AppAuthorizationConfirmDialog(
            action = action,
            onConfirm = {
                when (action) {
                    is PendingAuthorizationAction.AttemptSystemHide -> {
                        viewModel.updateAppHideMode(action.app, requestSystemHide = true)
                        successBannerMessage = if (compatibilitySnapshot.report.canHideInstalledAppsFromCalculator) {
                            "Ocultamiento de sistema aplicado y verificado para \"${action.app.displayName}\"."
                        } else {
                            "Comprobación real completada para \"${action.app.displayName}\": el dispositivo requiere perfil administrado o alternativa compatible."
                        }
                    }
                    is PendingAuthorizationAction.RegisterOnly -> {
                        viewModel.updateAppHideMode(action.app, requestSystemHide = false)
                        successBannerMessage = "\"${action.app.displayName}\" actualizada en tu espacio protegido."
                    }
                    is PendingAuthorizationAction.EnablePasswordLock -> {
                        onCustomizeApp(action.app)
                    }
                    is PendingAuthorizationAction.RestoreAndRemove -> {
                        viewModel.deletePrivateApp(action.app)
                        successBannerMessage = "\"${action.app.displayName}\" restaurada y quitada de tu lista privada."
                    }
                }
                pendingAuthAction = null
                refreshSnapshot()
            },
            onDismiss = { pendingAuthAction = null }
        )
    }

    pendingUnlockApp?.let { lockedApp ->
        AppUnlockPromptDialog(
            app = lockedApp,
            securityPrefs = securityPrefs,
            biometricEnabled = userPrefs.biometricEnabled,
            onVerifyAppPassword = { target, pwd -> viewModel.verifyPrivateAppPassword(target, pwd) },
            onUnlocked = {
                pendingUnlockApp = null
                if (!lockedApp.isWebApp) {
                    AppLockerState.markPackageUnlocked(lockedApp.packageName)
                    viewModel.launchInstalledPrivateApp(lockedApp)
                }
            },
            onDismiss = { pendingUnlockApp = null }
        )
    }

    if (showHowToHideDialog) {
        HideAppsHowToHideDialog(
            snapshot = compatibilitySnapshot,
            onOpenPermissionsWizard = { permissionWizardAppName = "tus aplicaciones" },
            onOpenSecuritySettings = { viewModel.openAndroidSecuritySettings() },
            onOpenSamsungSecureFolder = { viewModel.openSamsungSecureFolderOrSettings() },
            onDismiss = { showHowToHideDialog = false }
        )
    }

    if (showPinDialog) {
        NumericPinVerifyOrSetupDialog(
            isAlreadyConfigured = securitySummary.isConfigured,
            biometricAvailable = biometricSupported && activity != null,
            onTriggerBiometric = {
                if (activity != null) {
                    BiometricHelper.showBiometricPrompt(
                        activity = activity,
                        title = "Verificar identidad",
                        subtitle = "Confirma tu huella digital",
                        negativeButtonText = "Usar PIN",
                        onSuccess = {
                            showPinDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Identidad biométrica confirmada.")
                            }
                        },
                        onError = { err ->
                            scope.launch { snackbarHostState.showSnackbar(err) }
                        }
                    )
                }
            },
            onVerifyPin = { candidate -> securityPrefs.verifyPin(candidate) },
            onSetupNumericPin = { newPin ->
                securityPrefs.setupVaultCredentials(
                    pin = newPin,
                    password = "",
                    recoveryQuestion = "¿Cuál es tu ciudad favorita?",
                    recoveryAnswer = "privado"
                )
                scope.launch {
                    snackbarHostState.showSnackbar("PIN numérico cifrado guardado correctamente.")
                }
            },
            onDismiss = { showPinDialog = false }
        )
    }

    permissionWizardAppName?.let { appName ->
        SystemLockPermissionDialog(
            appName = appName,
            onDismiss = {
                permissionWizardAppName = null
                refreshSnapshot()
            }
        )
    }
}
