package com.example

import android.content.Context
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.DateUtils
import com.example.data.local.*
import com.example.data.repository.AureliaRepository
import com.example.data.repository.LinkedReminderRequest
import com.example.service.ReminderEngine
import com.example.ui.components.ReminderConfigState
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
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AureliaUpdateTest {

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
    fun `unified reminder sync updates without duplicates and deletes cleanly across modules`() = runBlocking {
        repo.ensureDefaultsInitialized()
        val future1 = System.currentTimeMillis() + 3_600_000L
        val future2 = future1 + 7_200_000L

        // 1. Task linked reminder: create -> update -> disable -> delete
        val taskId = repo.saveTask(
            TaskEntity(title = "Finish Thesis", category = "Study", priority = "HIGH", dueMillis = future1),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "HIGH", repeatRule = "NONE")
        )
        var savedTask = db.taskDao().getAllOnce().first { it.id == taskId }
        assertNotNull(savedTask.reminderId)
        assertEquals(1, db.reminderDao().getAllOnce().count { it.sourceModule == "TASKS" && it.sourceId == taskId })

        repo.saveTask(
            savedTask.copy(title = "Finish Final Thesis"),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future2, priority = "LOW", repeatRule = "DAILY")
        )
        savedTask = db.taskDao().getAllOnce().first { it.id == taskId }
        val taskReminders = db.reminderDao().getAllOnce().filter { it.sourceModule == "TASKS" && it.sourceId == taskId }
        assertEquals(1, taskReminders.size)
        assertEquals("Finish Final Thesis", taskReminders.first().title)
        assertEquals("LOW", taskReminders.first().priority)
        assertEquals("DAILY", taskReminders.first().repeatRule)

        repo.deleteTask(savedTask)
        assertEquals(0, db.reminderDao().getAllOnce().count { it.sourceModule == "TASKS" && it.sourceId == taskId })

        // 2. Calendar, HealthCare, Exercise, Nutrition, Wallet, Travel reminder links & cleanups
        val evId = repo.saveCalendarEvent(
            CalendarEventEntity(title = "Doctor Visit", dateMillis = future1, category = "Appointment"),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "HIGH", repeatRule = "NONE")
        )
        val careId = repo.saveCareItem(
            HealthCareItemEntity(title = "Iron Vitamin", type = "MEDICINE"),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "MEDIUM", repeatRule = "DAILY")
        )
        val exId = repo.saveExercise(
            ExerciseItemEntity(name = "Morning Yoga", category = "Yoga", durationMinutes = 25),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "LOW", repeatRule = "DAILY")
        )
        val mealId = repo.saveMeal(
            MealEntity(name = "Healthy Lunch", category = "Lunch", foodItems = "Salad", dayKey = DateUtils.todayKey()),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "MEDIUM", repeatRule = "NONE")
        )
        val txId = repo.saveTransaction(
            WalletTransactionEntity(title = "Internet Bill", amountString = "1200.00", isIncome = false, category = "Bills", dateMillis = future1),
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "HIGH", repeatRule = "MONTHLY")
        )
        val planId = repo.saveTravelPlan(
            TravelPlanEntity(
                planName = "Sylhet Retreat",
                destinationName = "Sreemangal",
                country = "Bangladesh",
                startDateMillis = future1,
                endDateMillis = future2,
                priority = "HIGH"
            )
        )
        val savedPlan = db.travelPlanDao().getTravelPlansOnce().first { it.id == planId }
        repo.saveTravelPlanReminder(
            savedPlan,
            "Trip: Sylhet Retreat",
            "Sreemangal, Bangladesh",
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future1, priority = "HIGH", repeatRule = "NONE")
        )
        // Updating trip reminder must NOT create a second reminder
        repo.saveTravelPlanReminder(
            savedPlan,
            "Trip: Sylhet Tea Gardens",
            "Sreemangal, Bangladesh",
            LinkedReminderRequest(isEnabled = true, triggerAtMillis = future2, priority = "MEDIUM", repeatRule = "NONE")
        )
        assertEquals(1, db.reminderDao().getAllOnce().count { it.sourceModule == "TRAVEL" && it.sourceId == planId })

        assertEquals(6, db.reminderDao().getAllOnce().size)

        // Delete each source item and confirm zero orphaned reminders remain
        repo.deleteCalendarEvent(db.calendarEventDao().getAllOnce().first { it.id == evId })
        repo.deleteCareItem(db.healthDao().getCareItemsOnce().first { it.id == careId })
        repo.deleteExercise(db.exerciseDao().getAllOnce().first { it.id == exId })
        repo.deleteMeal(db.nutritionDao().getMealsOnce().first { it.id == mealId })
        repo.deleteTransaction(db.walletDao().getTransactionsOnce().first { it.id == txId })
        repo.deleteTravelPlan(planId)
        assertEquals(0, db.reminderDao().getAllOnce().size)
    }

    @Test
    fun `reminder config state validates past triggers normalizes priority and updates date and time`() {
        val future = System.currentTimeMillis() + 7_200_000L
        val state = ReminderConfigState(isEnabled = true, triggerAtMillis = future, priority = "NORMAL")
        assertEquals("MEDIUM", ReminderConfigState.normalizePriority(state.priority))
        assertFalse(state.isPastTrigger())

        val pastState = state.copy(triggerAtMillis = System.currentTimeMillis() - 120_000L)
        assertTrue(pastState.isPastTrigger())
        assertFalse(pastState.copy(isEnabled = false).isPastTrigger())

        val newDay = DateUtils.addDays(future, 3)
        val updatedDate = state.withDate(newDay).withTime(14, 35)
        assertEquals(14, updatedDate.hour24())
        assertEquals(35, updatedDate.minute())
        val expectedCal = Calendar.getInstance().apply { timeInMillis = newDay }
        val actualCal = Calendar.getInstance().apply { timeInMillis = updatedDate.triggerAtMillis }
        assertEquals(expectedCal.get(Calendar.DAY_OF_YEAR), actualCal.get(Calendar.DAY_OF_YEAR))
    }

    @Test
    fun `unified reminder section renders across tasks editor with date time priority and toggle`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("add_task_fab").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("task_reminder_switch").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("task_reminder_date_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_reminder_time_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_reminder_priority_HIGH").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_reminder_priority_MEDIUM").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_reminder_priority_LOW").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("task_reminder_priority_HIGH").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `room migration 4 to 5 adds travel_plans normalizes reminder priorities and updates personal_folders`() {
        val dbName = "migration_4_5_test.db"
        context.deleteDatabase(dbName)
        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `triggerAtMillis` INTEGER NOT NULL, `repeatRule` TEXT NOT NULL, `sourceModule` TEXT NOT NULL, `sourceId` INTEGER, `status` TEXT NOT NULL, `priority` TEXT NOT NULL, `isEnabled` INTEGER NOT NULL, `snoozeCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `personal_folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `colorHex` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "INSERT INTO reminders (title, description, triggerAtMillis, repeatRule, sourceModule, sourceId, status, priority, isEnabled, snoozeCount, createdAt) VALUES ('Checkup', 'Clinic', 1800000000000, 'NONE', 'HEALTH', 1, 'UPCOMING', 'NORMAL', 1, 0, 1700000000000)"
                )
                db.execSQL(
                    "INSERT INTO personal_folders (name, colorHex, createdAt) VALUES ('My Docs', 4294149004, 1700000000000)"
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
        AureliaDatabase.MIGRATION_4_5.migrate(sqlDb)

        val remCursor = sqlDb.query("SELECT priority, updatedAt FROM reminders WHERE title = 'Checkup'")
        assertTrue(remCursor.moveToFirst())
        assertEquals("MEDIUM", remCursor.getString(0))
        assertEquals(1700000000000L, remCursor.getLong(1))
        remCursor.close()

        val folderCursor = sqlDb.query("SELECT description, coverUri, iconName FROM personal_folders WHERE name = 'My Docs'")
        assertTrue(folderCursor.moveToFirst())
        assertEquals("", folderCursor.getString(0))
        assertEquals("", folderCursor.getString(1))
        assertEquals("FOLDER", folderCursor.getString(2))
        folderCursor.close()

        sqlDb.execSQL(
            "INSERT INTO travel_plans (planName, destinationName, startDateMillis, endDateMillis, createdAt, updatedAt) VALUES ('Bandarban Trip', 'Bandarban', 1700000000000, 1700200000000, 1700000000000, 1700000000000)"
        )
        val planCursor = sqlDb.query("SELECT planName, priority, travelersCount FROM travel_plans WHERE destinationName = 'Bandarban'")
        assertTrue(planCursor.moveToFirst())
        assertEquals("Bandarban Trip", planCursor.getString(0))
        assertEquals("MEDIUM", planCursor.getString(1))
        assertEquals(1, planCursor.getInt(2))
        planCursor.close()

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `travel section 2 creates views filters and deletes offline travel plan in ui`() {
        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("module_travel"))
        composeRule.onNodeWithTag("module_travel").performClick()
        composeRule.waitForIdle()

        // Switch to Section 2: My Travel Plans
        composeRule.onNodeWithTag("travel_tab_plans").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("travel_plans_list").assertIsDisplayed()

        // Create a travel plan offline
        composeRule.onNodeWithTag("create_travel_plan_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("travel_plan_editor").assertIsDisplayed()

        composeRule.onNodeWithTag("travel_plan_name_input").performScrollTo().performTextInput("Saint Martin Escape")
        composeRule.onNodeWithTag("travel_plan_dest_input").performScrollTo().performTextInput("Saint Martin Island")
        composeRule.onNodeWithTag("travel_plan_country_input").performScrollTo().performTextInput("Bangladesh")
        composeRule.onNodeWithTag("travel_plan_priority_HIGH").performScrollTo().performClick()
        composeRule.onNodeWithTag("travel_plan_budget_input").performScrollTo().performTextInput("18,000 BDT")
        composeRule.onNodeWithTag("travel_plan_add_place_input").performScrollTo().performTextInput("Chera Dwip")
        composeRule.onNodeWithTag("travel_plan_add_place_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("save_travel_plan_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("travel_plan_detail_view").fetchSemanticsNodes().isNotEmpty()
        }

        // Opens Detail screen with saved info
        composeRule.onNodeWithTag("travel_plan_detail_view").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(4500L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Saint Martin Escape").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("travel_plan_detail_view")
            .performScrollToNode(hasText("Chera Dwip"))
        composeRule.onNodeWithText("Chera Dwip").assertIsDisplayed()

        // Delete with confirmation returns cleanly to list
        composeRule.onNodeWithTag("travel_plan_detail_view")
            .performScrollToNode(hasTestTag("travel_plan_delete_btn"))
        composeRule.onNodeWithTag("travel_plan_delete_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("confirm_delete_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("confirm_delete_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("travel_plans_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("travel_plans_list").assertIsDisplayed()
    }

    @Test
    fun `personal space starts empty creates manual folder opens folder details and deletes atomically`() {
        runBlocking {
            repo.ensureDefaultsInitialized()
            assertEquals(0, db.personalSpaceDao().getFoldersOnce().size)

            // Repository folder + file + note lifecycle without predefined folders
            val f1 = repo.saveFolder(PersonalFolderEntity(name = "Certificates", description = "Academic records"))
            val f2 = repo.saveFolder(PersonalFolderEntity(name = "Travel Docs", description = "Passports"))
            val fileId = repo.saveFile(
                PersonalFileEntity(
                    folderId = f1,
                    displayName = "Transcript.pdf",
                    localPath = "/tmp/transcript.pdf",
                    mimeType = "application/pdf",
                    sizeBytes = 2048L
                )
            )
            val savedFile = db.personalSpaceDao().getFilesByFolderOnce(f1).first { it.id == fileId }
            repo.updateFile(savedFile.copy(displayName = "Official_Transcript.pdf", folderId = f2))
            assertEquals(0, db.personalSpaceDao().getFilesByFolderOnce(f1).size)
            assertEquals(1, db.personalSpaceDao().getFilesByFolderOnce(f2).size)

            repo.saveNote(PersonalNoteEntity(folderId = f2, title = "Passport Number", content = "Stored locally"))
            repo.deleteFolder(f2)
            assertEquals(0, db.personalSpaceDao().getFilesByFolderOnce(f2).size)
            assertEquals(0, db.personalSpaceDao().getNotesOnce().count { it.folderId == f2 })
        }

        composeRule.mainClock.advanceTimeBy(1600L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_screen")
            .performScrollToNode(hasTestTag("module_space"))
        composeRule.onNodeWithTag("module_space").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("personal_space_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("personal_space_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("personal_space_empty_folders").assertIsDisplayed()

        // Create a user-defined folder
        composeRule.onNodeWithTag("create_folder_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("folder_editor_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("folder_name_input").performTextInput("Medical Vault")
        composeRule.onNodeWithTag("folder_desc_input").performTextInput("Prescriptions & lab scans")
        composeRule.onNodeWithTag("save_folder_btn").performClick()
        composeRule.waitForIdle()

        // Open folder details
        composeRule.onNodeWithText("Medical Vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("personal_folder_detail_view").assertIsDisplayed()
        composeRule.onNodeWithTag("add_files_folder_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("personal_folder_detail_view")
            .performScrollToNode(hasTestTag("personal_folder_empty_state"))
        composeRule.onNodeWithTag("personal_folder_empty_state").assertIsDisplayed()
    }
}
