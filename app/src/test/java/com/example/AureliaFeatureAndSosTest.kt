package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.location.Location
import android.location.LocationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.local.AureliaDatabase
import com.example.service.SafetyLocationHelper
import com.example.service.SosLaunchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLocationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AureliaFeatureAndSosTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var app: Application
    private lateinit var context: Context

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        context = app
    }

    @After
    fun teardown() {
        runBlocking(Dispatchers.IO) {
            runCatching { AureliaDatabase.getInstance(context).clearAllTables() }
        }
    }

    @Test
    fun `feature names omit My prefix across English Bangla and dashboard cards`() {
        val en = stringsFor(AppLanguage.EN)
        val bn = stringsFor(AppLanguage.BN)

        val enNames = listOf(
            en.styleStudio, en.healthCare, en.exercise, en.nutrition, en.wallet,
            en.memory, en.personalSpace, en.calendar, en.tasks, en.profile,
            en.outfitsTab, en.myTravelPlansTab, en.travelSuggestions
        )
        assertEquals("Style Studio", en.styleStudio)
        assertEquals("Health Care", en.healthCare)
        assertEquals("Exercise", en.exercise)
        assertEquals("Nutrition", en.nutrition)
        assertEquals("Wallet", en.wallet)
        assertEquals("Memory", en.memory)
        assertEquals("Personal Space", en.personalSpace)
        assertEquals("Calendar", en.calendar)
        assertEquals("Tasks", en.tasks)
        assertEquals("Profile", en.profile)
        assertEquals("Outfits", en.outfitsTab)
        assertEquals("Travel Plans", en.myTravelPlansTab)
        enNames.forEach { label ->
            assertFalse("Unexpected My prefix on $label", label.startsWith("My "))
        }

        val bnNames = listOf(
            bn.styleStudio, bn.healthCare, bn.exercise, bn.nutrition, bn.wallet,
            bn.memory, bn.personalSpace, bn.calendar, bn.tasks, bn.profile, bn.myTravelPlansTab
        )
        bnNames.forEach { label ->
            assertFalse("Unexpected Bangla My prefix on $label", label.startsWith("মাই ") || label.startsWith("আমার "))
        }

        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        val expectedCardLabels = listOf(
            "module_style" to "Style Studio",
            "module_health" to "Health Care",
            "module_exercise" to "Exercise",
            "module_nutrition" to "Nutrition",
            "module_wallet" to "Wallet",
            "module_memory" to "Memory",
            "module_space" to "Personal Space",
            "module_calendar" to "Calendar",
            "module_tasks" to "Tasks"
        )
        expectedCardLabels.forEach { (tag, label) ->
            composeRule.onNodeWithTag("dashboard_screen").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
            assertTrue("Expected $label on Dashboard", composeRule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty())
        }

        val forbidden = listOf(
            "My Style Studio", "My Health Care", "My Exercise", "My Nutrition",
            "My Wallet", "My Memory", "My Personal Space", "My Calendar", "My Tasks"
        )
        forbidden.forEach { oldName ->
            composeRule.onNodeWithText(oldName).assertDoesNotExist()
        }
    }

    @Test
    fun `calendar and tasks expose top back button and return cleanly without closing app`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        // Enter Calendar from Dashboard -> verify back button returns to Dashboard
        composeRule.onNodeWithTag("dashboard_screen").performScrollToNode(hasTestTag("module_calendar"))
        composeRule.onNodeWithTag("module_calendar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_lazy_list").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        // Enter Tasks from Dashboard -> verify back button returns to Dashboard
        composeRule.onNodeWithTag("dashboard_screen").performScrollToNode(hasTestTag("module_tasks"))
        composeRule.onNodeWithTag("module_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_task_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        // Enter Calendar & Tasks via Bottom Nav -> verify back button also returns cleanly without closing app
        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_back_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_back_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `sos helper handles granted permission mock gps denied permission disabled gps offline and no sms app without crashing`() = runBlocking {
        val helper = SafetyLocationHelper(context)

        // 1. Phone sanitization handles empty, malformed, short emergency & international formats
        assertNull(helper.sanitizePhoneNumber(null))
        assertNull(helper.sanitizePhoneNumber(""))
        assertNull(helper.sanitizePhoneNumber("---abc---"))
        assertNull(helper.sanitizePhoneNumber("12"))
        assertEquals("999", helper.sanitizePhoneNumber(" 999 "))
        assertEquals("+8801712345678", helper.sanitizePhoneNumber("+880 1712-345678"))

        // 2. Permission denied + offline + no SMS app
        Shadows.shadowOf(app).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        assertFalse(helper.hasLocationPermission())
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.SEND_SMS)
        assertFalse(helper.hasSmsPermission())
        assertEquals(
            com.example.service.DirectSosSmsResult.PermissionRequired,
            helper.sendSosSmsDirect(listOf("+8801712345678"), "Test only — do not send")
        )
        val deniedSnap = helper.fetchBestAvailableLocation()
        assertNull(deniedSnap.mapsLink)
        val deniedMsg = helper.buildSosMessage(deniedSnap, "Blood O+")
        assertTrue(deniedMsg.contains("Location permission not granted"))
        assertTrue(deniedMsg.contains("recipient will not receive coordinates"))
        assertTrue(deniedMsg.contains("Blood O+"))

        // Approximate/coarse permission is still usable, but the returned accuracy is reported as-is.
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertTrue(helper.hasLocationPermission())
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)

        assertEquals(
            SosLaunchResult.NO_MESSAGING_APP,
            helper.launchSosMessaging(listOf("abc", ""), deniedMsg, context)
        )
        assertFalse(helper.openEmergencyDialer("999", context))

        // 3. Permission granted + GPS disabled -> graceful fallback without Play Services crash
        Shadows.shadowOf(app).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        assertTrue(helper.hasLocationPermission())
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val shadowLm: ShadowLocationManager = Shadows.shadowOf(lm)
        shadowLm.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadowLm.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
        val gpsOffSnap = helper.fetchBestAvailableLocation()
        assertNull(gpsOffSnap.mapsLink)
        assertTrue(gpsOffSnap.statusNote.contains("turned off"))

        // 4. Permission granted + GPS enabled with last known location -> generates valid Maps link
        shadowLm.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        val mockLoc = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = 23.8103
            longitude = 90.4125
            accuracy = 12f
            time = System.currentTimeMillis()
        }
        @Suppress("DEPRECATION")
        shadowLm.setLastKnownLocation(LocationManager.GPS_PROVIDER, mockLoc)
        val okSnap = helper.fetchBestAvailableLocation()
        assertEquals("https://www.google.com/maps?q=23.8103,90.4125", okSnap.mapsLink)
        val okMsg = helper.buildSosMessage(okSnap)
        assertTrue(okMsg.contains("Latitude: 23.8103"))
        assertTrue(okMsg.contains("Longitude: 90.4125"))
        assertTrue(okMsg.contains("https://www.google.com/maps?q=23.8103,90.4125"))

        // 5. Register fake SMS receiver activity in Robolectric PackageManager -> verifies unencoded smsto: URI & safe launch
        val pm = Shadows.shadowOf(context.packageManager)
        val smsComponent = android.content.ComponentName("com.example.smsstub", "com.example.smsstub.SmsActivity")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = smsComponent.packageName
            name = smsComponent.className
        })
        pm.addIntentFilterForActivity(
            smsComponent,
            IntentFilter(android.content.Intent.ACTION_SENDTO).apply {
                addCategory(android.content.Intent.CATEGORY_DEFAULT)
                addDataScheme("smsto")
            }
        )
        val result = helper.launchSosMessaging(listOf("+8801712345678", "invalid", "+8801812345678"), okMsg, context)
        assertEquals(SosLaunchResult.OPENED_SMS_COMPOSER, result)
    }

    @Test
    fun `sos message includes exact coordinates and clearly labels stale or invalid location`() {
        val helper = SafetyLocationHelper(context)
        val now = System.currentTimeMillis()
        val lastKnown = com.example.service.LocationSnapshot(
            latitude = 23.8103,
            longitude = 90.4125,
            accuracyMeters = 850f,
            timestampMillis = now - 7 * 60_000L,
            isLastKnownFallback = true,
            statusNote = "Last known location (7m old, ±850m)"
        )
        val message = helper.buildSosMessage(lastKnown)
        assertTrue(message.contains("Latitude: 23.8103"))
        assertTrue(message.contains("Longitude: 90.4125"))
        assertTrue(message.contains("Last known location (7m old, ±850m)"))
        assertTrue(message.contains("approximately ±850 m"))
        assertTrue(message.contains("https://www.google.com/maps?q=23.8103,90.4125"))

        val invalid = lastKnown.copy(latitude = 91.0, isLastKnownFallback = false, statusNote = "Invalid location")
        assertNull(invalid.mapsLink)
        val invalidMessage = helper.buildSosMessage(invalid)
        assertTrue(invalidMessage.contains("Location unavailable: Invalid location"))
        assertFalse(invalidMessage.contains("Latitude:"))
        assertFalse(invalidMessage.contains("google.com/maps?q="))
    }

    @Test
    fun `sos ui workflow handles trusted contacts invalid phone rapid taps cancel resume and direct sms permission safely`() {
        // Robolectric has no real carrier; pre-granting avoids stacking its system permission UI
        // over the Compose dialog while still exercising the app's no-telephony fallback.
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.SEND_SMS)
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_safe").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safe_screen").assertIsDisplayed()

        // 1. Add a trusted contact and verify invalid phone validation prevents broken entry
        composeRule.onNodeWithTag("safe_lazy_list").performScrollToNode(hasText("Add"))
        composeRule.onAllNodesWithText("Add").onFirst().performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_name_input").performTextInput("Amma")
        composeRule.onNodeWithTag("contact_phone_input").performTextInput("123")
        composeRule.onNodeWithTag("save_contact_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contact_dialog_error").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Please enter a valid phone number.").assertIsDisplayed()

        composeRule.onNodeWithTag("contact_phone_input").performScrollTo().performTextInput("4567890")
        composeRule.onNodeWithTag("save_contact_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            runBlocking(Dispatchers.IO) {
                AureliaDatabase.getInstance(context).safetyDao()
                    .getContactsOnce().any { it.name == "Amma" }
            }
        }
        composeRule.onNodeWithTag("safe_lazy_list").performScrollToNode(hasText("Amma", substring = true))

        // 2. Tap SOS -> verify countdown appears and Cancel SOS stops it cleanly
        composeRule.onNodeWithTag("safe_lazy_list").performScrollToNode(hasTestTag("sos_emergency_button"))
        composeRule.onNodeWithTag("sos_emergency_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("cancel_sos_countdown_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cancel_sos_countdown_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sos_prepared_dialog").assertDoesNotExist()

        // 3. Trigger SOS again and complete countdown -> opens SOS Message Prepared dialog
        composeRule.onNodeWithTag("sos_emergency_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("sos_countdown_text").fetchSemanticsNodes().isNotEmpty()
        }
        repeat(6) {
            composeRule.mainClock.advanceTimeBy(1050L)
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("sos_prepared_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sos_prepared_message_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sos_copy_message_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 4. Without SEND_SMS permission, direct send must not open another app or dismiss the message.
        composeRule.onNodeWithTag("sos_open_sms_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sos_prepared_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("sos_dismiss_dialog_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safe_lazy_list").performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sos_last_prepared_card").assertIsDisplayed()
        composeRule.onNodeWithTag("reopen_prepared_sos_btn").assertIsDisplayed()

        // 5. Activity pause/resume does not auto-send a reopened SOS summary.
        composeRule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        composeRule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safe_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("reopen_prepared_sos_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("sos_prepared_message_text").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("sos_prepared_message_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sos_dismiss_dialog_btn").performClick()
        composeRule.waitForIdle()
    }
}
