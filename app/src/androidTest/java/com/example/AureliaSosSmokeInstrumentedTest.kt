package com.example

import android.Manifest
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AureliaSosSmokeInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun grantApproximateLocationPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val packageName = instrumentation.targetContext.packageName
        instrumentation.uiAutomation.grantRuntimePermission(
            packageName,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    @Test
    fun openSafeActivateAndCancelSosCountdownWithoutLaunchingCommunicationApps() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_safe").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safe_screen").assertExists()

        composeRule.onNodeWithTag("safe_lazy_list")
            .performScrollToNode(hasTestTag("sos_emergency_button"))
        composeRule.onNodeWithTag("sos_emergency_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("cancel_sos_countdown_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cancel_sos_countdown_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sos_prepared_dialog").assertDoesNotExist()
        composeRule.onNodeWithTag("sos_emergency_button").assertExists()
    }
}
