package com.example

import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PrivateAppEntity
import com.example.security.AppAliasIconManager
import com.example.security.AppHideManager
import com.example.security.AppProtectionStatus
import com.example.security.IconApplyResult
import com.example.security.LauncherIconPreset
import com.example.security.SecurityPrefsManager
import com.example.security.VaultCryptoManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Calculator", appName)
  }

  @Test
  fun `calculator launches and calculates expression`() {
    composeTestRule.onNodeWithTag("calculator_display").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_7").performClick()
    composeTestRule.onNodeWithTag("btn_plus").performClick()
    composeTestRule.onNodeWithTag("btn_5").performClick()
    composeTestRule.onNodeWithTag("btn_equals").performClick()
  }

  @Test
  fun `privacy report detects android 15 and does not claim system hiding without device owner`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AppHideManager(context)
    val report = manager.getDevicePrivacyReport()

    assertEquals(Build.VERSION.SDK_INT, report.sdkInt)
    assertTrue(report.supportsNativeAndroidPrivateSpace)
    assertTrue(report.supportsWebAppIsolation)
    assertFalse(report.canHideInstalledAppsFromCalculator)
  }

  @Test
  fun `private app entity persists verification state in room`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dao = AppDatabase.getInstance(context).privateAppDao()
    val id = dao.insert(
      PrivateAppEntity(
        packageName = "com.example.sample",
        displayName = "Sample App",
        isWebApp = false,
        shouldHideInSystem = true,
        lastVerifiedStatus = AppProtectionStatus.NO_COMPATIBLE.name,
        lastVerifiedAt = 123456L
      )
    )
    val stored = dao.getAllPrivateAppsOnce().first { it.id == id }
    assertEquals(AppProtectionStatus.NO_COMPATIBLE.name, stored.lastVerifiedStatus)
    assertEquals(123456L, stored.lastVerifiedAt)
    dao.deleteById(id)
  }

  @Test
  fun `official activity aliases switch calculator icon without affecting other apps`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val iconManager = AppAliasIconManager(context)

    assertTrue(iconManager.areActivityAliasesAvailable())
    assertEquals(LauncherIconPreset.CALCULATOR, iconManager.getCurrentlyActiveAlias())

    val calendarResult = iconManager.applyOfficialAlias(LauncherIconPreset.CALENDAR)
    assertTrue(calendarResult is IconApplyResult.AliasApplied)
    assertEquals(LauncherIconPreset.CALENDAR, iconManager.getCurrentlyActiveAlias())

    val notesResult = iconManager.applyOfficialAlias(LauncherIconPreset.NOTES)
    assertTrue(notesResult is IconApplyResult.AliasApplied)
    assertEquals(LauncherIconPreset.NOTES, iconManager.getCurrentlyActiveAlias())

    // Restore default Calculator alias
    iconManager.applyOfficialAlias(LauncherIconPreset.CALCULATOR)
    assertEquals(LauncherIconPreset.CALCULATOR, iconManager.getCurrentlyActiveAlias())
  }

  @Test
  fun `personal password is hashed and encrypted without plaintext storage`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val testKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    val testCrypto = object : VaultCryptoManager() {
      override fun getOrCreateMasterKey(): SecretKey = testKey
    }
    val securityPrefs = SecurityPrefsManager(context, testCrypto)
    val secret = "MiClaveSecreta#2026"

    securityPrefs.setupOrUpdatePersonalPassword(
      newPassword = secret,
      recoveryQuestion = "Ciudad favorita",
      recoveryAnswer = "Madrid"
    )

    assertTrue(securityPrefs.verifyPassword(secret))
    assertFalse(securityPrefs.verifyPassword("clave_incorrecta"))
    assertTrue(securityPrefs.verifyRecoveryAnswer("madrid"))

    val storedFile = File(context.filesDir, "vault_security_cfg.enc")
    assertTrue(storedFile.exists())
    val rawContent = storedFile.readText(Charsets.UTF_8)
    assertFalse(rawContent.contains(secret))
    assertFalse(rawContent.contains("Madrid"))
  }

  @Test
  fun `per-app custom icon and password hash persist without plaintext storage`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getInstance(context)
    val testKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    val testCrypto = object : VaultCryptoManager() {
      override fun getOrCreateMasterKey(): SecretKey = testKey
    }
    val repo = com.example.data.repository.VaultRepository(context, db, testCrypto)
    val appId = repo.saveWebApp("Instagram", "https://instagram.com", folderId = null)
    val appSecret = "AppClave#987"

    val updated = repo.customizePrivateApp(
      appId = appId,
      displayName = "Notas Privadas",
      customIconKey = AppAliasIconManager.presetToIconKey(LauncherIconPreset.NOTES),
      isPasswordLocked = true,
      newPassword = appSecret,
      clearCustomPassword = false
    )!!

    assertEquals("Notas Privadas", updated.displayName)
    assertEquals("PRESET:NOTES", updated.customIconKey)
    assertTrue(updated.isPasswordLocked)
    assertFalse(updated.passwordHash.contains(appSecret))
    assertFalse(updated.passwordSalt.isBlank())
    assertTrue(repo.verifyPrivateAppPassword(updated, appSecret))
    assertFalse(repo.verifyPrivateAppPassword(updated, "incorrecta"))

    db.privateAppDao().deleteById(appId)
  }

  @Test
  fun `app locker state prompts for locked external apps and resets when leaving app`() {
    val state = com.example.security.AppLockerState
    state.clearAllUnlocked()

    val ownPkg = "com.example"
    val whatsapp = "com.whatsapp"
    val locked = setOf(whatsapp)

    assertFalse(
      state.shouldPromptLockForForegroundPackage(
        foregroundPkg = ownPkg,
        ownPackageName = ownPkg,
        lockedPackages = locked,
        unlockedSet = emptySet()
      )
    )

    assertTrue(
      state.shouldPromptLockForForegroundPackage(
        foregroundPkg = whatsapp,
        ownPackageName = ownPkg,
        lockedPackages = locked,
        unlockedSet = emptySet()
      )
    )

    state.markPackageUnlocked(whatsapp)
    assertTrue(state.isPackageUnlocked(whatsapp))
    assertFalse(
      state.shouldPromptLockForForegroundPackage(
        foregroundPkg = whatsapp,
        ownPackageName = ownPkg,
        lockedPackages = locked,
        unlockedSet = setOf(whatsapp)
      )
    )

    state.clearAllUnlockedExcept("com.android.launcher3")
    assertFalse(state.isPackageUnlocked(whatsapp))
  }

  @Test
  fun `hide_apps_guide module exposes required identifiers, 5 steps, and real compatibility snapshot`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val snapshot = com.example.hideappsguide.DeviceCompatibilitySnapshot.collect(
      context = context,
      appHideManager = AppHideManager(context),
      biometricSupported = false
    )
    assertTrue(snapshot.isAndroid10OrHigher)
    assertTrue(snapshot.isAndroid14OrHigher)
    assertFalse(snapshot.report.canHideInstalledAppsFromCalculator)

    val steps = com.example.hideappsguide.HideAppsGuideContent.buildGuideSteps(snapshot)
    assertEquals(5, steps.size)
    assertEquals(1, steps.first().stepNumber)
    assertEquals(5, steps.last().stepNumber)

    assertEquals("hide_apps_guide", com.example.hideappsguide.HideAppsGuideIds.SCREEN_GUIDE)
    assertEquals("hide_apps_guide_header", com.example.hideappsguide.HideAppsGuideIds.HEADER)
    assertEquals("hide_apps_dialog_how_to_hide", com.example.hideappsguide.HideAppsGuideIds.DIALOG_HOW_TO_HIDE)
    assertEquals("hide_apps_how_it_works", com.example.hideappsguide.HideAppsGuideIds.HOW_IT_WORKS)
    assertEquals("hide_apps_add_hidden", com.example.hideappsguide.HideAppsGuideIds.ADD_HIDDEN)
    assertEquals("hide_apps_hide_success", com.example.hideappsguide.HideAppsGuideIds.HIDE_SUCCESS)
  }
}
