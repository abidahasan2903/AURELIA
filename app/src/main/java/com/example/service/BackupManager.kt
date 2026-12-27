package com.example.service

import android.content.Context
import android.net.Uri
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

enum class BackupCategory(val label: String) {
    PROFILE("Profile"),
    REMINDERS("Reminders"),
    TASKS("Tasks"),
    CALENDAR("Calendar"),
    HEALTH("Health Care"),
    EXERCISE("Exercise"),
    NUTRITION("Nutrition"),
    WALLET("Wallet"),
    MEMORIES("Memories"),
    PERSONAL_SPACE("Personal Space"),
    STYLE_STUDIO("Style Studio"),
    TRAVEL_PLANS("Travel Plans"),
    SAFETY("AURELIA SAFE")
}

@Serializable
data class AureliaBackupEnvelope(
    val schemaVersion: Int = 1,
    val appName: String = "AURELIA",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val includedCategories: List<String> = emptyList(),
    val profile: UserProfileEntity? = null,
    val reminders: List<ReminderEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val calendarEvents: List<CalendarEventEntity> = emptyList(),
    val calendarDayStickers: List<CalendarDayStickerEntity> = emptyList(),
    val cycles: List<MenstrualCycleEntity> = emptyList(),
    val healthLogs: List<HealthLogEntity> = emptyList(),
    val healthCareItems: List<HealthCareItemEntity> = emptyList(),
    val exercises: List<ExerciseItemEntity> = emptyList(),
    val meals: List<MealEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val transactions: List<WalletTransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val albums: List<MemoryAlbumEntity> = emptyList(),
    val memories: List<MemoryEntity> = emptyList(),
    val folders: List<PersonalFolderEntity> = emptyList(),
    val notes: List<PersonalNoteEntity> = emptyList(),
    val wardrobeCollections: List<WardrobeCollectionEntity> = emptyList(),
    val fashionItems: List<FashionItemEntity> = emptyList(),
    val outfitProjects: List<OutfitProjectEntity> = emptyList(),
    val travelPlans: List<TravelPlanEntity> = emptyList(),
    val trustedContacts: List<TrustedContactEntity> = emptyList(),
    val safeJourneys: List<SafeJourneyEntity> = emptyList()
)

data class BackupPreview(
    val exportedAtMillis: Long,
    val categories: List<String>,
    val totalRecords: Int,
    val envelope: AureliaBackupEnvelope
)

class BackupManager(
    private val context: Context,
    private val db: AureliaDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBackupFile(selectedCategories: Set<BackupCategory>): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cats = if (selectedCategories.isEmpty()) BackupCategory.entries.toSet() else selectedCategories
            val envelope = AureliaBackupEnvelope(
                includedCategories = cats.map { it.name },
                profile = if (BackupCategory.PROFILE in cats) db.userProfileDao().getProfileOnce() else null,
                reminders = if (BackupCategory.REMINDERS in cats) db.reminderDao().getAllOnce() else emptyList(),
                tasks = if (BackupCategory.TASKS in cats) db.taskDao().getAllOnce() else emptyList(),
                calendarEvents = if (BackupCategory.CALENDAR in cats) db.calendarEventDao().getAllOnce() else emptyList(),
                calendarDayStickers = if (BackupCategory.CALENDAR in cats) db.calendarEventDao().getDayStickersOnce() else emptyList(),
                cycles = if (BackupCategory.HEALTH in cats) db.healthDao().getCyclesOnce() else emptyList(),
                healthLogs = if (BackupCategory.HEALTH in cats) db.healthDao().getHealthLogsOnce() else emptyList(),
                healthCareItems = if (BackupCategory.HEALTH in cats) db.healthDao().getCareItemsOnce() else emptyList(),
                exercises = if (BackupCategory.EXERCISE in cats) db.exerciseDao().getAllOnce() else emptyList(),
                meals = if (BackupCategory.NUTRITION in cats) db.nutritionDao().getMealsOnce() else emptyList(),
                waterLogs = if (BackupCategory.NUTRITION in cats) db.nutritionDao().getWaterLogsOnce() else emptyList(),
                transactions = if (BackupCategory.WALLET in cats) db.walletDao().getTransactionsOnce() else emptyList(),
                budgets = if (BackupCategory.WALLET in cats) db.walletDao().getBudgetsOnce() else emptyList(),
                savingsGoals = if (BackupCategory.WALLET in cats) db.walletDao().getGoalsOnce() else emptyList(),
                albums = if (BackupCategory.MEMORIES in cats) db.memoryDao().getAlbumsOnce() else emptyList(),
                memories = if (BackupCategory.MEMORIES in cats) db.memoryDao().getMemoriesOnce() else emptyList(),
                folders = if (BackupCategory.PERSONAL_SPACE in cats) db.personalSpaceDao().getFoldersOnce() else emptyList(),
                notes = if (BackupCategory.PERSONAL_SPACE in cats) db.personalSpaceDao().getNotesOnce() else emptyList(),
                wardrobeCollections = if (BackupCategory.STYLE_STUDIO in cats) db.styleStudioDao().getCollectionsOnce() else emptyList(),
                fashionItems = if (BackupCategory.STYLE_STUDIO in cats) db.styleStudioDao().getFashionItemsOnce() else emptyList(),
                outfitProjects = if (BackupCategory.STYLE_STUDIO in cats) db.styleStudioDao().getOutfitsOnce() else emptyList(),
                travelPlans = if (BackupCategory.TRAVEL_PLANS in cats) db.travelPlanDao().getTravelPlansOnce() else emptyList(),
                trustedContacts = if (BackupCategory.SAFETY in cats) db.safetyDao().getContactsOnce() else emptyList(),
                safeJourneys = if (BackupCategory.SAFETY in cats) emptyList() else emptyList()
            )
            val dir = File(context.filesDir, "aurelia_media/exports").apply { mkdirs() }
            val file = File(dir, "aurelia_backup_${System.currentTimeMillis()}.json")
            file.writeText(json.encodeToString(envelope))
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun parseAndValidateBackup(uri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext Result.failure(IllegalStateException("Cannot read backup file"))
            val env = json.decodeFromString<AureliaBackupEnvelope>(raw)
            if (env.appName != "AURELIA" || env.schemaVersion < 1) {
                return@withContext Result.failure(IllegalArgumentException("Not a valid AURELIA backup file"))
            }
            val count = env.reminders.size + env.tasks.size + env.calendarEvents.size +
                env.calendarDayStickers.size +
                env.cycles.size + env.healthLogs.size + env.healthCareItems.size +
                env.exercises.size + env.meals.size + env.waterLogs.size +
                env.transactions.size + env.budgets.size + env.savingsGoals.size +
                env.albums.size + env.memories.size + env.folders.size + env.notes.size +
                env.wardrobeCollections.size + env.fashionItems.size + env.outfitProjects.size +
                env.travelPlans.size + env.trustedContacts.size
            Result.success(
                BackupPreview(
                    exportedAtMillis = env.exportedAtMillis,
                    categories = env.includedCategories,
                    totalRecords = count,
                    envelope = env
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Backup validation failed: ${e.message}"))
        }
    }

    suspend fun restoreFromPreview(preview: BackupPreview, mergeSkipDuplicates: Boolean = true): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val env = preview.envelope
                var restored = 0

                env.profile?.let {
                    db.userProfileDao().upsert(it)
                    restored++
                }

                if (env.reminders.isNotEmpty()) {
                    val existing = db.reminderDao().getAllOnce().map { "${it.title}|${it.triggerAtMillis}" }.toSet()
                    env.reminders.forEach { r ->
                        if (!mergeSkipDuplicates || "${r.title}|${r.triggerAtMillis}" !in existing) {
                            db.reminderDao().insert(r.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.tasks.isNotEmpty()) {
                    val existing = db.taskDao().getAllOnce().map { "${it.title}|${it.dueMillis}" }.toSet()
                    env.tasks.forEach { t ->
                        if (!mergeSkipDuplicates || "${t.title}|${t.dueMillis}" !in existing) {
                            db.taskDao().insert(t.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.calendarEvents.isNotEmpty()) {
                    val existing = db.calendarEventDao().getAllOnce().map { "${it.title}|${it.dateMillis}" }.toSet()
                    env.calendarEvents.forEach { ev ->
                        if (!mergeSkipDuplicates || "${ev.title}|${ev.dateMillis}" !in existing) {
                            db.calendarEventDao().insert(ev.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.calendarDayStickers.isNotEmpty()) {
                    val existing = db.calendarEventDao().getDayStickersOnce().map { it.dayKey }.toSet()
                    env.calendarDayStickers.forEach { st ->
                        if (!mergeSkipDuplicates || st.dayKey !in existing) {
                            db.calendarEventDao().upsertDaySticker(st)
                            restored++
                        }
                    }
                }
                if (env.cycles.isNotEmpty()) {
                    val existing = db.healthDao().getCyclesOnce().map { it.startDateMillis }.toSet()
                    env.cycles.forEach { c ->
                        if (!mergeSkipDuplicates || c.startDateMillis !in existing) {
                            db.healthDao().insertCycle(c.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.healthLogs.isNotEmpty()) {
                    val existing = db.healthDao().getHealthLogsOnce().map { "${it.dayKey}|${it.mood}|${it.symptomsCsv}" }.toSet()
                    env.healthLogs.forEach { l ->
                        if (!mergeSkipDuplicates || "${l.dayKey}|${l.mood}|${l.symptomsCsv}" !in existing) {
                            db.healthDao().insertHealthLog(l.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.healthCareItems.isNotEmpty()) {
                    val existing = db.healthDao().getCareItemsOnce().map { "${it.type}|${it.title}" }.toSet()
                    env.healthCareItems.forEach { c ->
                        if (!mergeSkipDuplicates || "${c.type}|${c.title}" !in existing) {
                            db.healthDao().insertCareItem(c.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.exercises.isNotEmpty()) {
                    val existing = db.exerciseDao().getAllOnce().map { "${it.name}|${it.category}" }.toSet()
                    env.exercises.forEach { ex ->
                        if (!mergeSkipDuplicates || "${ex.name}|${ex.category}" !in existing) {
                            db.exerciseDao().insert(ex.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.meals.isNotEmpty()) {
                    val existing = db.nutritionDao().getMealsOnce().map { "${it.dayKey}|${it.name}|${it.category}" }.toSet()
                    env.meals.forEach { m ->
                        if (!mergeSkipDuplicates || "${m.dayKey}|${m.name}|${m.category}" !in existing) {
                            db.nutritionDao().insertMeal(m.copy(id = 0))
                            restored++
                        }
                    }
                }
                env.waterLogs.forEach { w ->
                    db.nutritionDao().upsertWaterLog(w)
                    restored++
                }
                if (env.transactions.isNotEmpty()) {
                    val existing = db.walletDao().getTransactionsOnce().map { "${it.title}|${it.amountString}|${it.dateMillis}" }.toSet()
                    env.transactions.forEach { tx ->
                        if (!mergeSkipDuplicates || "${tx.title}|${tx.amountString}|${tx.dateMillis}" !in existing) {
                            db.walletDao().insertTransaction(tx.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.budgets.isNotEmpty()) {
                    val existing = db.walletDao().getBudgetsOnce().map { "${it.monthKey}|${it.category}" }.toSet()
                    env.budgets.forEach { b ->
                        if (!mergeSkipDuplicates || "${b.monthKey}|${b.category}" !in existing) {
                            db.walletDao().insertBudget(b.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.savingsGoals.isNotEmpty()) {
                    val existing = db.walletDao().getGoalsOnce().map { it.title }.toSet()
                    env.savingsGoals.forEach { g ->
                        if (!mergeSkipDuplicates || g.title !in existing) {
                            db.walletDao().insertGoal(g.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.albums.isNotEmpty()) {
                    val albumMap = mutableMapOf<Long, Long>()
                    val existingAlbums = db.memoryDao().getAlbumsOnce()
                    env.albums.forEach { a ->
                        val found = existingAlbums.find { it.title.equals(a.title, ignoreCase = true) }
                        if (found != null) {
                            albumMap[a.id] = found.id
                        } else {
                            val newId = db.memoryDao().insertAlbum(a.copy(id = 0))
                            albumMap[a.id] = newId
                            restored++
                        }
                    }
                    val existingMemories = db.memoryDao().getMemoriesOnce().map { "${it.title}|${it.dateMillis}" }.toSet()
                    env.memories.forEach { m ->
                        val mappedAlbum = albumMap[m.albumId] ?: existingAlbums.firstOrNull()?.id ?: 1L
                        if (!mergeSkipDuplicates || "${m.title}|${m.dateMillis}" !in existingMemories) {
                            db.memoryDao().insertMemory(m.copy(id = 0, albumId = mappedAlbum))
                            restored++
                        }
                    }
                }
                if (env.folders.isNotEmpty()) {
                    val folderMap = mutableMapOf<Long, Long>()
                    val existingFolders = db.personalSpaceDao().getFoldersOnce()
                    env.folders.forEach { f ->
                        val found = existingFolders.find { it.name.equals(f.name, ignoreCase = true) }
                        if (found != null) {
                            folderMap[f.id] = found.id
                        } else {
                            val newId = db.personalSpaceDao().insertFolder(f.copy(id = 0))
                            folderMap[f.id] = newId
                            restored++
                        }
                    }
                    val existingNotes = db.personalSpaceDao().getNotesOnce().map { "${it.title}|${it.createdAt}" }.toSet()
                    env.notes.forEach { n ->
                        val mappedFolder = folderMap[n.folderId] ?: existingFolders.firstOrNull()?.id ?: 1L
                        if (!mergeSkipDuplicates || "${n.title}|${n.createdAt}" !in existingNotes) {
                            db.personalSpaceDao().insertNote(n.copy(id = 0, folderId = mappedFolder))
                            restored++
                        }
                    }
                }
                val collectionMap = mutableMapOf<Long, Long>()
                if (env.wardrobeCollections.isNotEmpty()) {
                    val existingCols = db.styleStudioDao().getCollectionsOnce()
                    env.wardrobeCollections.forEach { col ->
                        val found = existingCols.find { it.name.equals(col.name, ignoreCase = true) }
                        if (found != null) {
                            collectionMap[col.id] = found.id
                        } else {
                            val newId = db.styleStudioDao().insertCollection(col.copy(id = 0))
                            collectionMap[col.id] = newId
                            restored++
                        }
                    }
                }
                if (env.fashionItems.isNotEmpty()) {
                    val existing = db.styleStudioDao().getFashionItemsOnce().map { "${it.name}|${it.category}|${it.collectionId}" }.toSet()
                    env.fashionItems.forEach { item ->
                        val mappedCol = item.collectionId?.let { collectionMap[it] ?: it }
                        if (!mergeSkipDuplicates || "${item.name}|${item.category}|$mappedCol" !in existing) {
                            db.styleStudioDao().insertFashionItem(item.copy(id = 0, collectionId = mappedCol))
                            restored++
                        }
                    }
                }
                if (env.outfitProjects.isNotEmpty()) {
                    val existing = db.styleStudioDao().getOutfitsOnce().map { "${it.name}|${it.createdAt}" }.toSet()
                    env.outfitProjects.forEach { o ->
                        if (!mergeSkipDuplicates || "${o.name}|${o.createdAt}" !in existing) {
                            db.styleStudioDao().insertOutfit(o.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.travelPlans.isNotEmpty()) {
                    val existing = db.travelPlanDao().getTravelPlansOnce().map { "${it.planName}|${it.destinationName}|${it.startDateMillis}" }.toSet()
                    env.travelPlans.forEach { tp ->
                        if (!mergeSkipDuplicates || "${tp.planName}|${tp.destinationName}|${tp.startDateMillis}" !in existing) {
                            db.travelPlanDao().insertTravelPlan(tp.copy(id = 0))
                            restored++
                        }
                    }
                }
                if (env.trustedContacts.isNotEmpty()) {
                    val existing = db.safetyDao().getContactsOnce().map { it.phone }.toSet()
                    env.trustedContacts.forEach { c ->
                        if (!mergeSkipDuplicates || c.phone !in existing) {
                            db.safetyDao().insertContact(c.copy(id = 0))
                            restored++
                        }
                    }
                }
                Result.success(restored)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
