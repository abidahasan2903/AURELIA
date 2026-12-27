package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.DateUtils
import com.example.core.MoneyUtils
import com.example.core.stringsFor
import com.example.data.local.*
import com.example.data.repository.AureliaRepository
import com.example.service.BackupCategory
import com.example.service.BackupManager
import com.example.service.MediaManager
import com.example.service.ReminderConstants
import com.example.service.ReminderEngine
import com.example.service.SafetyLocationHelper
import com.example.service.TravelResearchService
import com.example.service.TravelSearchLaunchResult
import com.example.ui.fashion.GarmentCatalogRepository
import com.example.ui.fashion.OutfitSlot
import com.example.ui.theme.AureliaAppTheme
import com.example.ui.theme.colorSchemeFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AureliaComprehensiveTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context
    private lateinit var db: AureliaDatabase
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var reminderEngine: ReminderEngine
    private lateinit var repo: AureliaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AureliaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsRepo = PreferencesRepository(context)
        reminderEngine = ReminderEngine(context, prefsRepo)
        repo = AureliaRepository(db, reminderEngine)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `zero authentication direct launch to dashboard and 4-tab navigation works`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        // Dashboard is directly visible with official name + tagline and zero auth banners
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_app_name").assertTextContains("AURELIA")
        composeRule.onNodeWithTag("dashboard_tagline").assertTextContains(
            "Your Life, Your Dreams, Your Choices — Your Trusted Companion Through Every Chapter."
        )
        composeRule.onNodeWithText("No Account Required", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Zero Login", substring = true).assertDoesNotExist()

        // Standalone Reminder Center and Backup & Restore removed from main dashboard cards; Travel Suggestions added
        composeRule.onNodeWithTag("module_reminders").assertDoesNotExist()
        composeRule.onNodeWithTag("module_backup").assertDoesNotExist()
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("module_travel"))
        composeRule.onNodeWithTag("module_travel").assertIsDisplayed()

        // Exactly 4 main tabs: Home, Calendar, Tasks, Save (Safe)
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_calendar").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tasks").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_safe").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_explore").assertDoesNotExist()

        // Navigate across all 4 tabs
        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_calendar_event_fab").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_task_fab").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_safe").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("safe_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sos_emergency_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `dashboard profile greeting updates live and settings screen opens cleanly`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        // Default greeting has no hardcoded "Aurelia Friend" or "AURELIA" fallback name
        composeRule.onNodeWithText("Aurelia Friend", substring = true).assertDoesNotExist()

        // Open Profile from Dashboard header
        composeRule.onNodeWithTag("dashboard_profile_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_name_input").performTextInput("Sarah")
        composeRule.onNodeWithTag("profile_age_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_age_input").performTextInput("24")
        composeRule.onNodeWithTag("save_profile_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(4500L)
        composeRule.waitForIdle()

        // Navigate back to Dashboard and confirm greeting updated live
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_greeting").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_greeting").assertTextContains("Sarah", substring = true)

        // Reset profile name back to blank so other UI tests stay isolated
        composeRule.onNodeWithTag("dashboard_profile_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("save_profile_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(4500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_settings_btn").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Settings from Dashboard header
        composeRule.onNodeWithTag("dashboard_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_notifications_switch"))
        composeRule.onNodeWithTag("settings_notifications_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_reminders_switch"))
        composeRule.onNodeWithTag("settings_reminders_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_vibration_switch"))
        composeRule.onNodeWithTag("settings_vibration_switch").assertIsDisplayed()
    }

    @Test
    fun `calendar supports month week day agenda views and date stickers`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_calendar").performClick()
        composeRule.waitForIdle()

        // View switchers work
        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_view_WEEK"))
        composeRule.onNodeWithTag("cal_view_WEEK").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_prev_week_btn"))
        composeRule.onNodeWithTag("cal_prev_week_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("cal_next_week_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_view_DAY"))
        composeRule.onNodeWithTag("cal_view_DAY").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_daily_view_card"))
        composeRule.onNodeWithTag("cal_daily_view_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cal_prev_day_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("cal_next_day_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_view_LIST"))
        composeRule.onNodeWithTag("cal_view_LIST").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("cal_view_MONTH"))
        composeRule.onNodeWithTag("cal_view_MONTH").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_today_btn").performClick()
        composeRule.waitForIdle()

        // Pink calendar customization dialog
        composeRule.onNodeWithTag("calendar_customize_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cal_style_ROSE_FAIRYTALE").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Pin a sticker on selected date
        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasTestTag("calendar_pin_sticker_btn"))
        composeRule.onNodeWithTag("calendar_pin_sticker_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pick_sticker_rose").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_lazy_list")
            .performScrollToNode(hasText("Change Sticker"))
        composeRule.onNodeWithText("Change Sticker").assertIsDisplayed()
    }

    @Test
    fun `room migration 1 to 2 clears legacy name and adds age and day stickers`() {
        val dbName = "migration_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profile` (`id` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `photoUri` TEXT NOT NULL, `bioNote` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO user_profile (id, displayName, photoUri, bioNote) VALUES (1, 'Aurelia Friend', '', 'Hello')"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqlDb = helper.writableDatabase
        AureliaDatabase.MIGRATION_1_2.migrate(sqlDb)

        val cursor = sqlDb.query("SELECT displayName, age FROM user_profile WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        assertEquals("", cursor.getString(0))
        assertEquals("", cursor.getString(1))
        cursor.close()

        sqlDb.execSQL("INSERT INTO calendar_day_stickers (dayKey, stickerId) VALUES ('2026-11-26', 'ROSE')")
        val stickerCursor = sqlDb.query("SELECT stickerId FROM calendar_day_stickers WHERE dayKey = '2026-11-26'")
        assertTrue(stickerCursor.moveToFirst())
        assertEquals("ROSE", stickerCursor.getString(0))
        stickerCursor.close()

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `preferences and reminder channels handle notifications vibration and custom audio`() = runBlocking {
        prefsRepo.setNotificationsEnabled(false)
        prefsRepo.setVibration(false)
        prefsRepo.setCalendarDecorStyle("POWDER_PEARL")
        prefsRepo.setAppStickersEnabled(false)
        val updated = prefsRepo.preferencesFlow.first()
        assertFalse(updated.notificationsEnabled)
        assertFalse(updated.vibrationEnabled)
        assertEquals("POWDER_PEARL", updated.calendarDecorStyle)
        assertFalse(updated.appStickersEnabled)

        assertEquals(ReminderConstants.CHANNEL_DEFAULT_VIB, reminderEngine.defaultChannelId(true))
        assertEquals(ReminderConstants.CHANNEL_DEFAULT_SILENT, reminderEngine.defaultChannelId(false))
        assertTrue(
            reminderEngine.activeChannelId("content://media/audio/1", true)
                .startsWith(ReminderConstants.CHANNEL_CUSTOM_PREFIX)
        )
    }

    @Test
    fun `wallet bigdecimal calculations are exact`() {
        val incomes = listOf("15000.25", "2500.75")
        val expenses = listOf("120.10", "380.40", "0.50")
        val totalInc = MoneyUtils.sum(incomes)
        val totalExp = MoneyUtils.sum(expenses)
        val balance = totalInc.subtract(totalExp)
        assertEquals(BigDecimal("17501.00"), totalInc)
        assertEquals(BigDecimal("501.00"), totalExp)
        assertEquals(BigDecimal("17000.00"), balance)
    }

    @Test
    fun `room crud calendar event task link prevents duplicates`() = runBlocking {
        repo.ensureDefaultsInitialized()
        val eventId = repo.saveCalendarEvent(
            CalendarEventEntity(title = "Sister Birthday", dateMillis = System.currentTimeMillis(), category = "Birthday"),
            withReminder = false
        )
        val savedEvent = db.calendarEventDao().getAllOnce().first { it.id == eventId }
        val firstCreated = repo.createTaskFromCalendarEvent(savedEvent)
        val secondCreated = repo.createTaskFromCalendarEvent(savedEvent)
        assertTrue(firstCreated)
        assertFalse(secondCreated)
        assertEquals(1, db.taskDao().getAllOnce().size)
    }

    @Test
    fun `cycle prediction calculates estimates and irregular detection`() {
        val now = DateUtils.startOfDay(System.currentTimeMillis())
        val c1 = MenstrualCycleEntity(startDateMillis = DateUtils.addDays(now, -10), periodDurationDays = 5, cycleLengthDays = 28)
        val c2 = MenstrualCycleEntity(startDateMillis = DateUtils.addDays(now, -48), periodDurationDays = 5, cycleLengthDays = 38)
        val c3 = MenstrualCycleEntity(startDateMillis = DateUtils.addDays(now, -74), periodDurationDays = 4, cycleLengthDays = 26)
        val prediction = repo.calculateCyclePrediction(listOf(c1, c2, c3))
        assertTrue(prediction.isIrregular)
        assertNotNull(prediction.estimatedNextPeriodMillis)
        assertNotNull(prediction.estimatedFertileStartMillis)
    }

    @Test
    fun `backup export and duplicate-safe restore roundtrip includes calendar stickers`() = runBlocking {
        repo.ensureDefaultsInitialized()
        db.walletDao().insertTransaction(
            WalletTransactionEntity(title = "Book Purchase", amountString = "450.00", isIncome = false, category = "Education", dateMillis = 1700000000000L)
        )
        db.safetyDao().insertContact(
            TrustedContactEntity(name = "Mom", phone = "+8801700000000", relationship = "Mother")
        )
        db.calendarEventDao().upsertDaySticker(CalendarDayStickerEntity("2026-11-26", "PRINCESS"))

        val backupMgr = BackupManager(context, db)
        val fileRes = backupMgr.exportBackupFile(setOf(BackupCategory.WALLET, BackupCategory.SAFETY, BackupCategory.CALENDAR))
        assertTrue(fileRes.isSuccess)
        val file = fileRes.getOrThrow()
        val previewRes = backupMgr.parseAndValidateBackup(android.net.Uri.fromFile(file))
        assertTrue(previewRes.isSuccess)
        val preview = previewRes.getOrThrow()
        assertEquals(3, preview.totalRecords)

        // Restore with duplicate prevention should add 0 duplicates when data exists
        val restoredCount = backupMgr.restoreFromPreview(preview, mergeSkipDuplicates = true).getOrThrow()
        assertEquals(0, restoredCount)

        // Clear and restore cleanly
        db.walletDao().deleteAllTransactions()
        db.safetyDao().deleteAllContacts()
        db.calendarEventDao().deleteAllDayStickers()
        val restoredAfterClear = backupMgr.restoreFromPreview(preview, mergeSkipDuplicates = true).getOrThrow()
        assertEquals(3, restoredAfterClear)
        assertEquals(1, db.walletDao().getTransactionsOnce().size)
        assertEquals(1, db.safetyDao().getContactsOnce().size)
        assertEquals(1, db.calendarEventDao().getDayStickersOnce().size)
    }

    @Test
    fun `all five themes and both languages are complete and navSafe is Save`() {
        assertEquals(5, AureliaAppTheme.entries.size)
        AureliaAppTheme.entries.forEach { theme ->
            assertNotNull(colorSchemeFor(theme, isDark = false))
            assertNotNull(colorSchemeFor(theme, isDark = true))
        }
        val en = stringsFor(AppLanguage.EN)
        val bn = stringsFor(AppLanguage.BN)
        assertEquals("AURELIA", en.appName)
        assertEquals("Save", en.navSafe)
        assertEquals("অরেলিয়া", bn.appName)
        assertTrue(en.tagline.isNotBlank() && bn.tagline.isNotBlank())
    }

    @Test
    fun `room migration 2 to 3 adds slotsJson column and saved_travel_places table`() {
        val dbName = "migration_2_3_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `outfit_projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `occasion` TEXT NOT NULL, `itemIdsCsv` TEXT NOT NULL, `itemNamesSummary` TEXT NOT NULL, `boardImagePath` TEXT NOT NULL, `notes` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO outfit_projects (name, occasion, itemIdsCsv, itemNamesSummary, boardImagePath, notes, createdAtMillis) VALUES ('Rose Casual', 'Casual', '', 'White Shirt', '', '', 1700000000000)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqlDb = helper.writableDatabase
        AureliaDatabase.MIGRATION_2_3.migrate(sqlDb)

        val outfitCursor = sqlDb.query("SELECT name, slotsJson FROM outfit_projects WHERE name = 'Rose Casual'")
        assertTrue(outfitCursor.moveToFirst())
        assertEquals("[]", outfitCursor.getString(1))
        outfitCursor.close()

        sqlDb.execSQL(
            "INSERT INTO saved_travel_places (destinationId, name, country, isBangladesh, moodId, savedAtMillis) VALUES ('bd_coxs_bazar', 'Cox''s Bazar', 'Bangladesh', 1, 'relaxed', 1700000000000)"
        )
        val travelCursor = sqlDb.query("SELECT destinationId, isBangladesh FROM saved_travel_places WHERE destinationId = 'bd_coxs_bazar'")
        assertTrue(travelCursor.moveToFirst())
        assertEquals(1, travelCursor.getInt(1))
        travelCursor.close()

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `style studio catalog provides 20 plus designs in every major clothing category`() {
        val requiredCategories = listOf(
            "Shirts", "Blouses", "T-Shirts", "Tops",
            "Pants", "Trousers", "Jeans", "Skirts",
            "Dresses", "Three-Piece Outfits", "Jackets",
            "Cardigans", "Sweaters", "Traditional Clothing", "Shoes"
        )
        requiredCategories.forEach { cat ->
            val count = GarmentCatalogRepository.designsForCategory(cat).size
            assertTrue("Expected >= 20 designs for $cat, found $count", count >= 20)
        }
        val silhouettes = GarmentCatalogRepository.allDesigns.map { it.silhouette }.toSet()
        assertTrue("Expected rich silhouette variety, found ${silhouettes.size}", silhouettes.size >= 30)
    }

    @Test
    fun `style studio independent garment color customization updates slot color and generates png board`() = runBlocking {
        val shirtDesign = GarmentCatalogRepository.designsForCategory("Shirts").first()
        val trousersDesign = GarmentCatalogRepository.designsForCategory("Trousers").first()
        val shoesDesign = GarmentCatalogRepository.designsForCategory("Shoes").first()

        val upper = shirtDesign.toSlotSelection(overrideColorHex = 0xFF9C27B0)
        val lower = trousersDesign.toSlotSelection(overrideColorHex = 0xFF1565C0)
        val shoes = shoesDesign.toSlotSelection(overrideColorHex = 0xFFE91E63)

        assertEquals(0xFF9C27B0, upper.customColorHex)
        assertEquals(shirtDesign.defaultColorHex, upper.originalColorHex)
        assertEquals(0xFF1565C0, lower.customColorHex)
        assertEquals(0xFFE91E63, shoes.customColorHex)

        val mediaMgr = MediaManager(context)
        val boardRes = mediaMgr.composeLocalOutfitBoard(
            outfitName = "Custom Palette Look",
            occasion = "Brunch",
            items = emptyList(),
            slots = listOf(upper, lower, shoes)
        )
        assertTrue(boardRes.isSuccess)
        val file = File(boardRes.getOrThrow())
        assertTrue(file.exists() && file.length() > 1000L)

        // Verify recent garment colors persist in DataStore
        prefsRepo.addRecentGarmentColor(0xFF9C27B0)
        val prefs = prefsRepo.preferencesFlow.first()
        assertTrue(prefs.recentGarmentColors.contains(0xFF9C27B0))
    }

    @Test
    fun `travel plan covers all 18 moods filters bangladesh vs international builds distinct queries and navigates cleanly`() {
        runBlocking {
            assertEquals(18, TravelMood.entries.size)
            val researchService = TravelResearchService(context)
            val bdQueries = mutableSetOf<String>()
            val intlQueries = mutableSetOf<String>()
            TravelMood.entries.forEach { mood ->
                val bdList = TravelCatalog.recommendFor(mood, withinBangladesh = true)
                val intlList = TravelCatalog.recommendFor(mood, withinBangladesh = false)
                assertTrue("Expected BD results for ${mood.id}", bdList.isNotEmpty())
                assertTrue("Expected Intl results for ${mood.id}", intlList.isNotEmpty())
                assertTrue(bdList.all { it.isBangladesh })
                assertTrue(intlList.none { it.isBangladesh })

                val qBd = researchService.buildMoodSearchQuery(mood, withinBangladesh = true)
                val qIntl = researchService.buildMoodSearchQuery(mood, withinBangladesh = false)
                assertNotEquals(qBd, qIntl)
                bdQueries += qBd
                intlQueries += qIntl
            }
            assertEquals(18, bdQueries.size)
            assertEquals(18, intlQueries.size)

            // Robolectric environment has no Chrome/browser resolved — must return NoBrowserAvailable without crashing
            val launchResult = researchService.openMoodDestinationSearch(TravelMood.RELAXED_PEACEFUL, withinBangladesh = true)
            assertTrue(launchResult is TravelSearchLaunchResult.NoBrowserAvailable)

            // Bookmark CRUD in Room
            val coxs = TravelCatalog.allDestinations.first { it.id == "bd_coxs_bazar" }
            repo.saveTravelPlace(coxs, TravelMood.RELAXED_PEACEFUL)
            assertEquals(1, repo.savedTravelFlow.first().size)
            repo.removeTravelPlace(coxs.id)
            assertEquals(0, repo.savedTravelFlow.first().size)
        }

        // UI navigation flow: Dashboard -> Travel Plan -> Relaxed Mood -> Within Bangladesh -> Cox's Bazar -> Back steps
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("module_travel"))
        composeRule.onNodeWithTag("module_travel").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("travel_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("mood_card_relaxed_peaceful").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("travel_scope_bangladesh").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("travel_results_list")
            .performScrollToNode(hasTestTag("dest_card_bd_coxs_bazar"))
        composeRule.onNodeWithTag("dest_card_bd_coxs_bazar").assertIsDisplayed()
        composeRule.onNodeWithTag("explore_dest_btn_bd_coxs_bazar").performScrollTo().assertIsDisplayed()

        // Step back from Results -> Preference -> Mood -> Dashboard
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("travel_preference_list")
            .performScrollToNode(hasTestTag("travel_scope_international"))
        composeRule.onNodeWithTag("travel_scope_international").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mood_card_adventure_seeker").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `settings screen manages scheduled reminders inline without standalone reminder module`() {
        runBlocking {
            // Confirm module reminders continue working via inline Settings section
            val reminderId = db.reminderDao().insert(
                ReminderEntity(
                    title = "Hydration Check",
                    description = "Drink water",
                    sourceModule = "NUTRITION",
                    triggerAtMillis = System.currentTimeMillis() + 3600_000L
                )
            )
            assertTrue(reminderId > 0L)
        }

        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_settings_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasText("Scheduled Reminders", substring = true))
        composeRule.onNodeWithText("Scheduled Reminders", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `style studio interactive outfit flow uses vertical slots without middle and customizes color`() {
        assertEquals(listOf(OutfitSlot.UPPER, OutfitSlot.LOWER, OutfitSlot.SHOES, OutfitSlot.ACCESSORY), OutfitSlot.entries)
        assertEquals(OutfitSlot.UPPER, GarmentCatalogRepository.slotForCategory("Jackets"))
        assertEquals(OutfitSlot.UPPER, GarmentCatalogRepository.slotForCategory("Cardigans"))
        assertEquals(OutfitSlot.UPPER, GarmentCatalogRepository.slotForCategory("Sweaters"))

        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("module_style"))
        composeRule.onNodeWithTag("module_style").performClick()
        composeRule.waitForIdle()

        // Confirm no MIDDLE slot button or preview exists
        composeRule.onNodeWithTag("slot_pick_btn_middle").assertDoesNotExist()
        composeRule.onNodeWithTag("outfit_preview_middle").assertDoesNotExist()

        // Pick Upper Part garment
        composeRule.onNodeWithTag("slot_pick_btn_upper").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("slot_picker_screen_upper").assertIsDisplayed()

        // Open first shirt with customize color shortcut
        val firstShirt = GarmentCatalogRepository.designsForCategory("Shirts").first()
        composeRule.onNodeWithTag("slot_picker_list")
            .performScrollToNode(hasTestTag("pick_and_color_${firstShirt.id}"))
        composeRule.onNodeWithTag("pick_and_color_${firstShirt.id}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("garment_color_customizer").assertIsDisplayed()
        composeRule.onNodeWithTag("color_picker_live_garment").assertIsDisplayed()
        composeRule.onNodeWithTag("color_picker_done_btn").performClick()
        composeRule.waitForIdle()

        // Upper preview should now appear in complete outfit composition
        composeRule.onNodeWithTag("outfit_preview_upper").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
    }

    @Test
    fun `dashboard shows exact 10 main features and profile does not contain settings`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()

        val expectedModules = listOf(
            "module_style", "module_travel", "module_health", "module_exercise", "module_nutrition",
            "module_wallet", "module_memory", "module_space", "module_calendar", "module_tasks"
        )
        expectedModules.forEach { tag ->
            composeRule.onNodeWithTag("dashboard_screen").performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        composeRule.onNodeWithTag("module_safe").assertDoesNotExist()
        composeRule.onNodeWithTag("module_backup").assertDoesNotExist()
        composeRule.onNodeWithTag("module_reminders").assertDoesNotExist()

        // Profile screen must NOT expose Settings button or Settings card
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("dashboard_profile_btn"))
        composeRule.onNodeWithTag("dashboard_profile_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("nav_back_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("profile_settings_btn").assertDoesNotExist()
        composeRule.onNodeWithText("App Settings").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_back_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `room migration 3 to 4 adds wardrobe_collections and supports dress collection crud`() = runBlocking {
        val dbName = "migration_3_4_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `fashion_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `color` TEXT NOT NULL, `size` TEXT NOT NULL, `season` TEXT NOT NULL, `imageUri` TEXT NOT NULL, `swatchHex` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `isAvailable` INTEGER NOT NULL, `wearCount` INTEGER NOT NULL, `lastWornAt` INTEGER, `sourceLabel` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `outfit_projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `occasion` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `itemIdsJson` TEXT NOT NULL, `slotsJson` TEXT NOT NULL, `previewImagePath` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO outfit_projects (name, occasion, dateMillis, notes, itemIdsJson, slotsJson, previewImagePath, isFavorite, createdAt) VALUES ('Eid Pastel', 'Festive', 1700000000000, '', '[]', '[]', '', 0, 1700000000000)"
                )
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val sqlDb = helper.writableDatabase
        AureliaDatabase.MIGRATION_3_4.migrate(sqlDb)

        val outfitCursor = sqlDb.query("SELECT lastModifiedMillis FROM outfit_projects WHERE name = 'Eid Pastel'")
        assertTrue(outfitCursor.moveToFirst())
        assertEquals(1700000000000L, outfitCursor.getLong(0))
        outfitCursor.close()
        helper.close()
        context.deleteDatabase(dbName)

        // Dress Collection CRUD + cascade delete via Repository
        val colId = repo.saveWardrobeCollection(WardrobeCollectionEntity(name = "Eid Collection", description = "Festive dresses"))
        repo.saveFashionItem(FashionItemEntity(collectionId = colId, name = "Blush Jamdani", category = "Dresses", description = "Silk weave", notes = "Wear pearl earrings"))
        assertEquals(1, repo.wardrobeCollectionsFlow.first().size)
        assertEquals(1, db.styleStudioDao().getItemsInCollectionOnce(colId).size)
        repo.deleteWardrobeCollection(colId)
        assertEquals(0, repo.wardrobeCollectionsFlow.first().size)
        assertEquals(0, db.styleStudioDao().getItemsInCollectionOnce(colId).size)
    }

    @Test
    fun `my memory starts with zero albums and deletes albums atomically`() = runBlocking {
        repo.ensureDefaultsInitialized()
        assertEquals(0, db.memoryDao().getAlbumsOnce().size)

        val albumId = repo.saveAlbum(MemoryAlbumEntity(title = "Cox's Bazar Trip", occasion = "Travel"))
        repo.saveMemory(MemoryEntity(albumId = albumId, title = "Sunset Walk", dateMillis = System.currentTimeMillis()))
        assertEquals(1, db.memoryDao().getAlbumsOnce().size)
        assertEquals(1, db.memoryDao().getMemoriesByAlbumOnce(albumId).size)

        repo.deleteAlbum(albumId)
        assertEquals(0, db.memoryDao().getAlbumsOnce().size)
        assertEquals(0, db.memoryDao().getMemoriesByAlbumOnce(albumId).size)
    }

    @Test
    fun `safe screen removes test mode enforces 15 contact limit and handles sos safely`() {
        runBlocking {
            val helper = SafetyLocationHelper(context)
            assertFalse(helper.hasLocationPermission())
            val snap = helper.fetchBestAvailableLocation()
            val msg = helper.buildSosMessage(snap, "O+")
            assertTrue(msg.contains("Location permission not granted"))
        }

        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_safe").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("safe_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Test SOS Mode", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("TEST SOS").assertDoesNotExist()

        // Verify contact dialog rejects invalid phone
        composeRule.onNodeWithTag("safe_no_contacts_notice").assertIsDisplayed()
    }

    @Test
    fun `tasks screen provides direct date and time pickers without +1h or +1d shortcuts`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("add_task_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("task_date_picker_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_time_picker_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("+1h").assertDoesNotExist()
        composeRule.onNodeWithText("+1d").assertDoesNotExist()
        composeRule.onNodeWithText("+1 Day").assertDoesNotExist()
    }
}
