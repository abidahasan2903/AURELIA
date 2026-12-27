package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ReminderEntity::class,
        TaskEntity::class,
        CalendarEventEntity::class,
        CalendarDayStickerEntity::class,
        MenstrualCycleEntity::class,
        HealthLogEntity::class,
        HealthCareItemEntity::class,
        ExerciseItemEntity::class,
        MealEntity::class,
        WaterLogEntity::class,
        WalletTransactionEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        MemoryAlbumEntity::class,
        MemoryEntity::class,
        PersonalFolderEntity::class,
        PersonalNoteEntity::class,
        PersonalFileEntity::class,
        VoiceRecordingEntity::class,
        WardrobeCollectionEntity::class,
        FashionItemEntity::class,
        OutfitProjectEntity::class,
        TrustedContactEntity::class,
        SafeJourneyEntity::class,
        SosLogEntity::class,
        SavedTravelPlaceEntity::class,
        TravelPlanEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AureliaDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun reminderDao(): ReminderDao
    abstract fun taskDao(): TaskDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun healthDao(): HealthDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun walletDao(): WalletDao
    abstract fun memoryDao(): MemoryDao
    abstract fun personalSpaceDao(): PersonalSpaceDao
    abstract fun styleStudioDao(): StyleStudioDao
    abstract fun safetyDao(): SafetyDao
    abstract fun travelDao(): TravelDao
    abstract fun travelPlanDao(): TravelPlanDao

    companion object {
        @Volatile
        private var INSTANCE: AureliaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN age TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE user_profile SET displayName = '' WHERE displayName = 'Aurelia Friend'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendar_day_stickers` (`dayKey` TEXT NOT NULL, `stickerId` TEXT NOT NULL, PRIMARY KEY(`dayKey`))"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE outfit_projects ADD COLUMN slotsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saved_travel_places` (`destinationId` TEXT NOT NULL, `name` TEXT NOT NULL, `country` TEXT NOT NULL, `moodId` TEXT NOT NULL, `isBangladesh` INTEGER NOT NULL, `savedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`destinationId`))"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `wardrobe_collections` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL DEFAULT '', `coverUri` TEXT NOT NULL DEFAULT '', `createdAt` INTEGER NOT NULL, `lastModifiedMillis` INTEGER NOT NULL)"
                )
                db.execSQL("ALTER TABLE fashion_items ADD COLUMN collectionId INTEGER")
                db.execSQL("ALTER TABLE fashion_items ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE fashion_items ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE outfit_projects ADD COLUMN lastModifiedMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE outfit_projects SET lastModifiedMillis = createdAt WHERE lastModifiedMillis = 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `travel_plans` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `planName` TEXT NOT NULL, `destinationName` TEXT NOT NULL, `country` TEXT NOT NULL DEFAULT '', `destinationType` TEXT NOT NULL DEFAULT 'Beach', `description` TEXT NOT NULL DEFAULT '', `startDateMillis` INTEGER NOT NULL, `endDateMillis` INTEGER NOT NULL, `priority` TEXT NOT NULL DEFAULT 'MEDIUM', `estimatedBudget` TEXT NOT NULL DEFAULT '', `travelersCount` INTEGER NOT NULL DEFAULT 1, `accommodationDetails` TEXT NOT NULL DEFAULT '', `transportationDetails` TEXT NOT NULL DEFAULT '', `placesToVisitJson` TEXT NOT NULL DEFAULT '[]', `personalNotes` TEXT NOT NULL DEFAULT '', `coverImagePath` TEXT NOT NULL DEFAULT '', `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_plans_startDateMillis` ON `travel_plans` (`startDateMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_travel_plans_priority` ON `travel_plans` (`priority`)")
                db.execSQL("ALTER TABLE reminders ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE reminders SET updatedAt = createdAt WHERE updatedAt = 0")
                db.execSQL("UPDATE reminders SET priority = 'MEDIUM' WHERE priority = 'NORMAL'")
                db.execSQL("ALTER TABLE personal_folders ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE personal_folders ADD COLUMN coverUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE personal_folders ADD COLUMN iconName TEXT NOT NULL DEFAULT 'FOLDER'")
            }
        }

        fun getInstance(context: Context): AureliaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AureliaDatabase::class.java,
                    "aurelia_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
