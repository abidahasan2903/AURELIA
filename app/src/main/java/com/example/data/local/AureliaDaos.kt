package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE sourceModule = :sourceModule AND sourceId = :sourceId LIMIT 1")
    suspend fun findBySource(sourceModule: String, sourceId: Long): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReminderEntity): Long

    @Update
    suspend fun update(item: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY dueMillis ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dueMillis ASC")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE sourceModule = :sourceModule AND sourceId = :sourceId LIMIT 1")
    suspend fun findBySource(sourceModule: String, sourceId: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TaskEntity): Long

    @Update
    suspend fun update(item: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateMillis ASC, startHour ASC, startMinute ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY dateMillis ASC")
    suspend fun getAllOnce(): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CalendarEventEntity): Long

    @Update
    suspend fun update(item: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAll()

    @Query("SELECT * FROM calendar_day_stickers")
    fun observeDayStickers(): Flow<List<CalendarDayStickerEntity>>

    @Query("SELECT * FROM calendar_day_stickers")
    suspend fun getDayStickersOnce(): List<CalendarDayStickerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaySticker(sticker: CalendarDayStickerEntity)

    @Query("DELETE FROM calendar_day_stickers WHERE dayKey = :dayKey")
    suspend fun deleteDaySticker(dayKey: String)

    @Query("DELETE FROM calendar_day_stickers")
    suspend fun deleteAllDayStickers()
}

@Dao
interface HealthDao {
    @Query("SELECT * FROM menstrual_cycles ORDER BY startDateMillis DESC")
    fun observeCycles(): Flow<List<MenstrualCycleEntity>>

    @Query("SELECT * FROM menstrual_cycles ORDER BY startDateMillis DESC")
    suspend fun getCyclesOnce(): List<MenstrualCycleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: MenstrualCycleEntity): Long

    @Update
    suspend fun updateCycle(cycle: MenstrualCycleEntity)

    @Query("DELETE FROM menstrual_cycles WHERE id = :id")
    suspend fun deleteCycleById(id: Long)

    @Query("DELETE FROM menstrual_cycles")
    suspend fun deleteAllCycles()

    @Query("SELECT * FROM health_logs ORDER BY dayKey DESC, createdAt DESC")
    fun observeHealthLogs(): Flow<List<HealthLogEntity>>

    @Query("SELECT * FROM health_logs ORDER BY dayKey DESC")
    suspend fun getHealthLogsOnce(): List<HealthLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthLog(log: HealthLogEntity): Long

    @Query("DELETE FROM health_logs WHERE id = :id")
    suspend fun deleteHealthLogById(id: Long)

    @Query("DELETE FROM health_logs")
    suspend fun deleteAllHealthLogs()

    @Query("SELECT * FROM health_care_items ORDER BY dateMillis ASC")
    fun observeCareItems(): Flow<List<HealthCareItemEntity>>

    @Query("SELECT * FROM health_care_items ORDER BY dateMillis ASC")
    suspend fun getCareItemsOnce(): List<HealthCareItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCareItem(item: HealthCareItemEntity): Long

    @Update
    suspend fun updateCareItem(item: HealthCareItemEntity)

    @Query("DELETE FROM health_care_items WHERE id = :id")
    suspend fun deleteCareItemById(id: Long)

    @Query("DELETE FROM health_care_items")
    suspend fun deleteAllCareItems()
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ExerciseItemEntity>>

    @Query("SELECT * FROM exercise_items ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ExerciseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ExerciseItemEntity): Long

    @Update
    suspend fun update(item: ExerciseItemEntity)

    @Query("DELETE FROM exercise_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM exercise_items")
    suspend fun deleteAll()
}

@Dao
interface NutritionDao {
    @Query("SELECT * FROM meals ORDER BY dayKey DESC, scheduledHour ASC, scheduledMinute ASC")
    fun observeMeals(): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals ORDER BY dayKey DESC")
    suspend fun getMealsOnce(): List<MealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntity): Long

    @Update
    suspend fun updateMeal(meal: MealEntity)

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun deleteMealById(id: Long)

    @Query("DELETE FROM meals")
    suspend fun deleteAllMeals()

    @Query("SELECT * FROM water_logs ORDER BY dayKey DESC")
    fun observeWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY dayKey DESC")
    suspend fun getWaterLogsOnce(): List<WaterLogEntity>

    @Query("SELECT * FROM water_logs WHERE dayKey = :dayKey")
    suspend fun getWaterForDay(dayKey: String): WaterLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(log: WaterLogEntity)

    @Query("DELETE FROM water_logs")
    suspend fun deleteAllWaterLogs()
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_transactions ORDER BY dateMillis DESC, createdAt DESC")
    fun observeTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY dateMillis DESC")
    suspend fun getTransactionsOnce(): List<WalletTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    @Update
    suspend fun updateTransaction(tx: WalletTransactionEntity)

    @Query("DELETE FROM wallet_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM wallet_transactions")
    suspend fun deleteAllTransactions()

    @Query("SELECT * FROM budgets ORDER BY monthKey DESC")
    fun observeBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getBudgetsOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("SELECT * FROM savings_goals ORDER BY id DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    suspend fun getGoalsOnce(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAllGoals()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_albums ORDER BY createdAt DESC")
    fun observeAlbums(): Flow<List<MemoryAlbumEntity>>

    @Query("SELECT * FROM memory_albums")
    suspend fun getAlbumsOnce(): List<MemoryAlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: MemoryAlbumEntity): Long

    @Update
    suspend fun updateAlbum(album: MemoryAlbumEntity)

    @Query("DELETE FROM memory_albums WHERE id = :id")
    suspend fun deleteAlbumById(id: Long)

    @Query("DELETE FROM memory_albums")
    suspend fun deleteAllAlbums()

    @Query("SELECT * FROM memories ORDER BY dateMillis DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY dateMillis DESC")
    suspend fun getMemoriesOnce(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE albumId = :albumId")
    suspend fun getMemoriesByAlbumOnce(albumId: Long): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM memories WHERE albumId = :albumId")
    suspend fun deleteMemoriesByAlbumId(albumId: Long)

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()

    @Transaction
    suspend fun deleteAlbumAndMemories(albumId: Long) {
        deleteMemoriesByAlbumId(albumId)
        deleteAlbumById(albumId)
    }
}

@Dao
interface PersonalSpaceDao {
    @Query("SELECT * FROM personal_folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<PersonalFolderEntity>>

    @Query("SELECT * FROM personal_folders")
    suspend fun getFoldersOnce(): List<PersonalFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: PersonalFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: PersonalFolderEntity)

    @Query("DELETE FROM personal_folders WHERE id = :id")
    suspend fun deleteFolderById(id: Long)

    @Query("DELETE FROM personal_folders")
    suspend fun deleteAllFolders()

    @Query("SELECT * FROM personal_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<PersonalNoteEntity>>

    @Query("SELECT * FROM personal_notes")
    suspend fun getNotesOnce(): List<PersonalNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: PersonalNoteEntity): Long

    @Update
    suspend fun updateNote(note: PersonalNoteEntity)

    @Query("DELETE FROM personal_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("DELETE FROM personal_notes")
    suspend fun deleteAllNotes()

    @Query("SELECT * FROM personal_files ORDER BY createdAt DESC")
    fun observeFiles(): Flow<List<PersonalFileEntity>>

    @Query("SELECT * FROM personal_files")
    suspend fun getFilesOnce(): List<PersonalFileEntity>

    @Query("SELECT * FROM personal_files WHERE folderId = :folderId")
    suspend fun getFilesByFolderOnce(folderId: Long): List<PersonalFileEntity>

    @Query("DELETE FROM personal_files WHERE folderId = :folderId")
    suspend fun deleteFilesByFolderId(folderId: Long)

    @Query("DELETE FROM personal_notes WHERE folderId = :folderId")
    suspend fun deleteNotesByFolderId(folderId: Long)

    @Transaction
    suspend fun deleteFolderAndContents(folderId: Long) {
        deleteFilesByFolderId(folderId)
        deleteNotesByFolderId(folderId)
        deleteFolderById(folderId)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: PersonalFileEntity): Long

    @Update
    suspend fun updateFile(file: PersonalFileEntity)

    @Query("DELETE FROM personal_files WHERE id = :id")
    suspend fun deleteFileById(id: Long)

    @Query("DELETE FROM personal_files")
    suspend fun deleteAllFiles()

    @Query("SELECT * FROM voice_recordings ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<VoiceRecordingEntity>>

    @Query("SELECT * FROM voice_recordings")
    suspend fun getRecordingsOnce(): List<VoiceRecordingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: VoiceRecordingEntity): Long

    @Update
    suspend fun updateRecording(recording: VoiceRecordingEntity)

    @Query("DELETE FROM voice_recordings WHERE id = :id")
    suspend fun deleteRecordingById(id: Long)

    @Query("DELETE FROM voice_recordings")
    suspend fun deleteAllRecordings()
}

@Dao
interface StyleStudioDao {
    @Query("SELECT * FROM wardrobe_collections ORDER BY lastModifiedMillis DESC, createdAt DESC")
    fun observeCollections(): Flow<List<WardrobeCollectionEntity>>

    @Query("SELECT * FROM wardrobe_collections ORDER BY lastModifiedMillis DESC")
    suspend fun getCollectionsOnce(): List<WardrobeCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: WardrobeCollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: WardrobeCollectionEntity)

    @Query("DELETE FROM wardrobe_collections WHERE id = :id")
    suspend fun deleteCollectionById(id: Long)

    @Query("DELETE FROM wardrobe_collections")
    suspend fun deleteAllCollections()

    @Query("SELECT * FROM fashion_items ORDER BY id DESC")
    fun observeFashionItems(): Flow<List<FashionItemEntity>>

    @Query("SELECT * FROM fashion_items")
    suspend fun getFashionItemsOnce(): List<FashionItemEntity>

    @Query("SELECT * FROM fashion_items WHERE collectionId = :collectionId")
    suspend fun getItemsInCollectionOnce(collectionId: Long): List<FashionItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFashionItem(item: FashionItemEntity): Long

    @Update
    suspend fun updateFashionItem(item: FashionItemEntity)

    @Query("DELETE FROM fashion_items WHERE id = :id")
    suspend fun deleteFashionItemById(id: Long)

    @Query("DELETE FROM fashion_items WHERE collectionId = :collectionId")
    suspend fun deleteItemsInCollection(collectionId: Long)

    @Query("DELETE FROM fashion_items")
    suspend fun deleteAllFashionItems()

    @Transaction
    suspend fun deleteCollectionAndItems(collectionId: Long) {
        deleteItemsInCollection(collectionId)
        deleteCollectionById(collectionId)
    }

    @Query("SELECT * FROM outfit_projects ORDER BY lastModifiedMillis DESC, createdAt DESC")
    fun observeOutfits(): Flow<List<OutfitProjectEntity>>

    @Query("SELECT * FROM outfit_projects")
    suspend fun getOutfitsOnce(): List<OutfitProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutfit(outfit: OutfitProjectEntity): Long

    @Update
    suspend fun updateOutfit(outfit: OutfitProjectEntity)

    @Query("DELETE FROM outfit_projects WHERE id = :id")
    suspend fun deleteOutfitById(id: Long)

    @Query("DELETE FROM outfit_projects")
    suspend fun deleteAllOutfits()
}

@Dao
interface SafetyDao {
    @Query("SELECT * FROM trusted_contacts ORDER BY priority ASC, id ASC")
    fun observeContacts(): Flow<List<TrustedContactEntity>>

    @Query("SELECT * FROM trusted_contacts ORDER BY priority ASC")
    suspend fun getContactsOnce(): List<TrustedContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: TrustedContactEntity): Long

    @Update
    suspend fun updateContact(contact: TrustedContactEntity)

    @Query("DELETE FROM trusted_contacts WHERE id = :id")
    suspend fun deleteContactById(id: Long)

    @Query("DELETE FROM trusted_contacts")
    suspend fun deleteAllContacts()

    @Query("SELECT * FROM safe_journeys ORDER BY startedAtMillis DESC")
    fun observeJourneys(): Flow<List<SafeJourneyEntity>>

    @Query("SELECT * FROM safe_journeys WHERE status = 'ACTIVE' ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun getActiveJourney(): SafeJourneyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJourney(journey: SafeJourneyEntity): Long

    @Update
    suspend fun updateJourney(journey: SafeJourneyEntity)

    @Query("DELETE FROM safe_journeys")
    suspend fun deleteAllJourneys()

    @Query("SELECT * FROM sos_logs ORDER BY timestampMillis DESC")
    fun observeSosLogs(): Flow<List<SosLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSosLog(log: SosLogEntity): Long

    @Query("DELETE FROM sos_logs")
    suspend fun deleteAllSosLogs()
}

@Dao
interface TravelDao {
    @Query("SELECT * FROM saved_travel_places ORDER BY savedAtMillis DESC")
    fun observeSavedPlaces(): Flow<List<SavedTravelPlaceEntity>>

    @Query("SELECT * FROM saved_travel_places")
    suspend fun getSavedPlacesOnce(): List<SavedTravelPlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(place: SavedTravelPlaceEntity)

    @Query("DELETE FROM saved_travel_places WHERE destinationId = :destinationId")
    suspend fun deleteSavedPlace(destinationId: String)
}

@Dao
interface TravelPlanDao {
    @Query("SELECT * FROM travel_plans ORDER BY startDateMillis ASC, updatedAt DESC")
    fun observeTravelPlans(): Flow<List<TravelPlanEntity>>

    @Query("SELECT * FROM travel_plans ORDER BY startDateMillis ASC, updatedAt DESC")
    suspend fun getTravelPlansOnce(): List<TravelPlanEntity>

    @Query("SELECT * FROM travel_plans WHERE id = :id")
    suspend fun getTravelPlanById(id: Long): TravelPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTravelPlan(plan: TravelPlanEntity): Long

    @Update
    suspend fun updateTravelPlan(plan: TravelPlanEntity)

    @Query("DELETE FROM travel_plans WHERE id = :id")
    suspend fun deleteTravelPlanById(id: Long)

    @Query("DELETE FROM travel_plans")
    suspend fun deleteAllTravelPlans()
}
