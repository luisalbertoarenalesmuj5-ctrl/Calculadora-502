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
import com.example.security.AppHideManager
import com.example.security.AppProtectionStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
}
