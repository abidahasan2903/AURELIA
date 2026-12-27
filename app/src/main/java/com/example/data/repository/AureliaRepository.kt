package com.example.data.repository

import com.example.core.DateUtils
import com.example.data.local.*
import com.example.service.ReminderEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import kotlin.math.roundToInt

data class CyclePrediction(
    val averageCycleLength: Int,
    val averagePeriodDays: Int,
    val isIrregular: Boolean,
    val estimatedNextPeriodMillis: Long?,
    val estimatedFertileStartMillis: Long?,
    val estimatedFertileEndMillis: Long?,
    val currentPhaseLabel: String,
    val currentCycleDay: Int?
)

data class LinkedReminderRequest(
    val isEnabled: Boolean = false,
    val triggerAtMillis: Long = defaultNextHourMillis(),
    val priority: String = "MEDIUM",
    val repeatRule: String = "NONE"
) {
    companion object {
        fun defaultNextHourMillis(): Long {
            val cal = Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }
    }
}

class AureliaRepository(
    val db: AureliaDatabase,
    private val reminderEngine: ReminderEngine
) {
    private val seedMutex = Mutex()
    private var seeded = false

    suspend fun ensureDefaultsInitialized() = seedMutex.withLock {
        if (!seeded) {
            val existingProfile = db.userProfileDao().getProfileOnce()
            if (existingProfile == null) {
                db.userProfileDao().upsert(UserProfileEntity())
            } else if (existingProfile.displayName == "Aurelia Friend" || existingProfile.displayName.equals("AURELIA", ignoreCase = true)) {
                db.userProfileDao().upsert(existingProfile.copy(displayName = ""))
            }
            // Personal Space intentionally starts with zero auto-created folders so users create only what they want.
            seeded = true
        }
    }

    // Profile
    val profileFlow: Flow<UserProfileEntity?> = db.userProfileDao().observeProfile()
    suspend fun updateProfile(profile: UserProfileEntity) = db.userProfileDao().upsert(profile)

    // Unified Reminders
    val remindersFlow: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()

    fun normalizePriority(priority: String): String = when (priority.uppercase()) {
        "HIGH" -> "HIGH"
        "LOW" -> "LOW"
        else -> "MEDIUM"
    }

    suspend fun upsertReminder(reminder: ReminderEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = reminder.copy(
            priority = normalizePriority(reminder.priority),
            updatedAt = now
        )
        val insertedId = db.reminderDao().insert(normalized)
        val saved = normalized.copy(id = if (normalized.id == 0L) insertedId else normalized.id)
        if (saved.isEnabled && (saved.status == "UPCOMING" || saved.status == "SNOOZED")) {
            reminderEngine.scheduleReminder(saved)
        } else {
            reminderEngine.cancelReminder(saved.id)
        }
        return saved.id
    }

    suspend fun toggleReminderEnabled(reminder: ReminderEntity, enabled: Boolean) {
        val updated = reminder.copy(
            isEnabled = enabled,
            status = if (enabled && reminder.status == "MISSED" && reminder.triggerAtMillis > System.currentTimeMillis()) "UPCOMING" else reminder.status,
            updatedAt = System.currentTimeMillis()
        )
        db.reminderDao().update(updated)
        if (enabled) reminderEngine.scheduleReminder(updated) else reminderEngine.cancelReminder(updated.id)
    }

    suspend fun completeReminder(reminder: ReminderEntity) {
        reminderEngine.cancelReminder(reminder.id)
        val now = System.currentTimeMillis()
        val next = reminderEngine.nextRepeatTrigger(reminder.triggerAtMillis, reminder.repeatRule)
        if (next != null) {
            val updated = reminder.copy(triggerAtMillis = next, status = "UPCOMING", updatedAt = now)
            db.reminderDao().update(updated)
            reminderEngine.scheduleReminder(updated)
        } else {
            db.reminderDao().update(reminder.copy(status = "COMPLETED", updatedAt = now))
        }
    }

    suspend fun snoozeReminder(reminder: ReminderEntity, minutes: Int) {
        reminderEngine.cancelReminder(reminder.id)
        val now = System.currentTimeMillis()
        val snoozeAt = now + minutes * 60_000L
        val updated = reminder.copy(
            triggerAtMillis = snoozeAt,
            status = "SNOOZED",
            snoozeCount = reminder.snoozeCount + 1,
            updatedAt = now
        )
        db.reminderDao().update(updated)
        reminderEngine.scheduleReminder(updated)
    }

    suspend fun dismissReminder(reminder: ReminderEntity) {
        reminderEngine.cancelReminder(reminder.id)
        db.reminderDao().update(reminder.copy(status = "DISMISSED", updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteReminder(id: Long) {
        reminderEngine.cancelReminder(id)
        db.reminderDao().deleteById(id)
    }

    suspend fun rescheduleAllReminders() = reminderEngine.rescheduleAllActive()

    /**
     * Central synchronization helper used by every reminder-enabled module.
     * Guarantees no duplicate or orphaned reminders when items are created, edited, disabled, or deleted.
     */
    suspend fun syncLinkedReminder(
        existingReminderId: Long?,
        request: LinkedReminderRequest,
        title: String,
        description: String,
        sourceModule: String,
        sourceId: Long?,
        activeItem: Boolean = true
    ): Long? {
        val existing = existingReminderId?.let { db.reminderDao().getById(it) }
            ?: sourceId?.takeIf { it > 0L }?.let { db.reminderDao().findBySource(sourceModule, it) }

        if (!request.isEnabled) {
            existing?.let { deleteReminder(it.id) }
            return null
        }

        val now = System.currentTimeMillis()
        val resolvedStatus = when {
            !activeItem -> "COMPLETED"
            existing != null && existing.triggerAtMillis == request.triggerAtMillis && existing.status in listOf("UPCOMING", "SNOOZED") -> existing.status
            else -> "UPCOMING"
        }
        val rem = ReminderEntity(
            id = existing?.id ?: 0L,
            title = title,
            description = description,
            triggerAtMillis = request.triggerAtMillis,
            repeatRule = request.repeatRule.ifBlank { "NONE" },
            sourceModule = sourceModule,
            sourceId = sourceId ?: existing?.sourceId,
            status = resolvedStatus,
            priority = normalizePriority(request.priority),
            isEnabled = activeItem,
            snoozeCount = existing?.snoozeCount ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return upsertReminder(rem)
    }

    // Tasks
    val tasksFlow: Flow<List<TaskEntity>> = db.taskDao().observeAll()

    suspend fun saveTask(task: TaskEntity, reminderRequest: LinkedReminderRequest): Long {
        val isActive = task.status != "COMPLETED" && task.status != "CANCELLED"
        val rId = syncLinkedReminder(
            existingReminderId = task.reminderId,
            request = reminderRequest,
            title = task.title,
            description = task.description.ifBlank { "Task (${task.category})" },
            sourceModule = "TASKS",
            sourceId = task.id.takeIf { it > 0L },
            activeItem = isActive
        )
        val savedId = db.taskDao().insert(task.copy(reminderId = rId))
        val finalTaskId = if (task.id == 0L) savedId else task.id
        if (rId != null && task.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalTaskId) {
                    db.reminderDao().update(rem.copy(sourceId = finalTaskId))
                }
            }
        }
        return finalTaskId
    }

    suspend fun saveTask(task: TaskEntity, createReminder: Boolean = false): Long {
        return saveTask(
            task,
            LinkedReminderRequest(
                isEnabled = createReminder,
                triggerAtMillis = task.dueMillis,
                priority = task.priority,
                repeatRule = task.repeatRule
            )
        )
    }

    suspend fun updateTaskSubtasks(task: TaskEntity, subtasksJson: String) {
        db.taskDao().update(task.copy(subtasksJson = subtasksJson))
    }

    suspend fun toggleTaskComplete(task: TaskEntity) {
        val nowDone = task.status != "COMPLETED"
        val updated = task.copy(
            status = if (nowDone) "COMPLETED" else "PENDING",
            completedAt = if (nowDone) System.currentTimeMillis() else null
        )
        db.taskDao().update(updated)
        if (task.reminderId != null) {
            db.reminderDao().getById(task.reminderId)?.let { rem ->
                if (nowDone) {
                    completeReminder(rem)
                } else if (rem.triggerAtMillis > System.currentTimeMillis()) {
                    val reenabled = rem.copy(status = "UPCOMING", isEnabled = true, updatedAt = System.currentTimeMillis())
                    db.reminderDao().update(reenabled)
                    reminderEngine.scheduleReminder(reenabled)
                }
            }
        }
    }

    suspend fun deleteTask(task: TaskEntity) {
        task.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("TASKS", task.id)?.let { deleteReminder(it.id) }
        db.taskDao().deleteById(task.id)
    }

    // Calendar Events & Stickers
    val calendarEventsFlow: Flow<List<CalendarEventEntity>> = db.calendarEventDao().observeAll()
    val calendarStickersFlow: Flow<List<CalendarDayStickerEntity>> = db.calendarEventDao().observeDayStickers()

    suspend fun setCalendarDaySticker(dayKey: String, stickerId: String?) {
        if (stickerId.isNullOrBlank()) db.calendarEventDao().deleteDaySticker(dayKey)
        else db.calendarEventDao().upsertDaySticker(CalendarDayStickerEntity(dayKey, stickerId))
    }

    suspend fun saveCalendarEvent(event: CalendarEventEntity, reminderRequest: LinkedReminderRequest): Long {
        val rId = syncLinkedReminder(
            existingReminderId = event.reminderId,
            request = reminderRequest,
            title = event.title,
            description = "${event.category} Event",
            sourceModule = "CALENDAR",
            sourceId = event.id.takeIf { it > 0L },
            activeItem = true
        )
        val savedId = db.calendarEventDao().insert(event.copy(reminderId = rId))
        val finalEventId = if (event.id == 0L) savedId else event.id
        if (rId != null && event.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalEventId) {
                    db.reminderDao().update(rem.copy(sourceId = finalEventId))
                }
            }
        }
        return finalEventId
    }

    suspend fun saveCalendarEvent(event: CalendarEventEntity, withReminder: Boolean = false): Long {
        val triggerMillis = DateUtils.combineDayAndTime(event.dateMillis, event.startHour, event.startMinute)
        return saveCalendarEvent(
            event,
            LinkedReminderRequest(
                isEnabled = withReminder,
                triggerAtMillis = triggerMillis,
                priority = "MEDIUM",
                repeatRule = if (event.isYearlyRecurring) "YEARLY" else "NONE"
            )
        )
    }

    suspend fun createTaskFromCalendarEvent(event: CalendarEventEntity): Boolean {
        val existing = db.taskDao().findBySource("CALENDAR", event.id)
        if (existing != null) return false
        val due = DateUtils.combineDayAndTime(event.dateMillis, event.startHour, event.startMinute)
        val taskId = db.taskDao().insert(
            TaskEntity(
                title = event.title,
                description = event.description.ifBlank { "From Calendar (${event.category})" },
                category = "Personal",
                priority = "MEDIUM",
                dueMillis = due,
                sourceModule = "CALENDAR",
                sourceId = event.id
            )
        )
        db.calendarEventDao().update(event.copy(linkedTaskId = taskId))
        return true
    }

    suspend fun deleteCalendarEvent(event: CalendarEventEntity) {
        event.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("CALENDAR", event.id)?.let { deleteReminder(it.id) }
        db.calendarEventDao().deleteById(event.id)
    }

    // Health Care
    val cyclesFlow: Flow<List<MenstrualCycleEntity>> = db.healthDao().observeCycles()
    val healthLogsFlow: Flow<List<HealthLogEntity>> = db.healthDao().observeHealthLogs()
    val careItemsFlow: Flow<List<HealthCareItemEntity>> = db.healthDao().observeCareItems()

    suspend fun saveCycle(cycle: MenstrualCycleEntity): Long = db.healthDao().insertCycle(cycle)
    suspend fun deleteCycle(id: Long) = db.healthDao().deleteCycleById(id)
    suspend fun saveHealthLog(log: HealthLogEntity): Long = db.healthDao().insertHealthLog(log)
    suspend fun deleteHealthLog(id: Long) = db.healthDao().deleteHealthLogById(id)

    suspend fun saveCareItem(item: HealthCareItemEntity, reminderRequest: LinkedReminderRequest): Long {
        val rId = syncLinkedReminder(
            existingReminderId = item.reminderId,
            request = reminderRequest,
            title = item.title,
            description = "${item.type}: ${item.scheduleText}".trim().trimEnd(':'),
            sourceModule = "HEALTH",
            sourceId = item.id.takeIf { it > 0L },
            activeItem = !item.isCompleted
        )
        val savedId = db.healthDao().insertCareItem(item.copy(reminderId = rId))
        val finalId = if (item.id == 0L) savedId else item.id
        if (rId != null && item.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalId) {
                    db.reminderDao().update(rem.copy(sourceId = finalId))
                }
            }
        }
        return finalId
    }

    suspend fun saveCareItem(item: HealthCareItemEntity, withReminder: Boolean): Long {
        return saveCareItem(
            item,
            LinkedReminderRequest(
                isEnabled = withReminder,
                triggerAtMillis = item.dateMillis,
                priority = "MEDIUM",
                repeatRule = "NONE"
            )
        )
    }

    suspend fun toggleCareItemCompleted(item: HealthCareItemEntity) {
        val nowCompleted = !item.isCompleted
        db.healthDao().updateCareItem(item.copy(isCompleted = nowCompleted))
        item.reminderId?.let { rId ->
            db.reminderDao().getById(rId)?.let { rem ->
                if (nowCompleted) completeReminder(rem)
                else if (rem.triggerAtMillis > System.currentTimeMillis()) {
                    val active = rem.copy(status = "UPCOMING", isEnabled = true, updatedAt = System.currentTimeMillis())
                    db.reminderDao().update(active)
                    reminderEngine.scheduleReminder(active)
                }
            }
        }
    }

    suspend fun deleteCareItem(item: HealthCareItemEntity) {
        item.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("HEALTH", item.id)?.let { deleteReminder(it.id) }
        db.healthDao().deleteCareItemById(item.id)
    }

    fun calculateCyclePrediction(cycles: List<MenstrualCycleEntity>): CyclePrediction {
        if (cycles.isEmpty()) {
            return CyclePrediction(
                averageCycleLength = 28,
                averagePeriodDays = 5,
                isIrregular = false,
                estimatedNextPeriodMillis = null,
                estimatedFertileStartMillis = null,
                estimatedFertileEndMillis = null,
                currentPhaseLabel = "No cycle logged yet",
                currentCycleDay = null
            )
        }
        val sorted = cycles.sortedByDescending { it.startDateMillis }
        val gaps = mutableListOf<Int>()
        for (i in 0 until sorted.size - 1) {
            val diff = DateUtils.daysBetween(sorted[i + 1].startDateMillis, sorted[i].startDateMillis)
            if (diff in 15..65) gaps.add(diff)
        }
        val avgCycle = if (gaps.isNotEmpty()) gaps.average().roundToInt() else sorted.first().cycleLengthDays.coerceIn(21, 45)
        val isIrregular = gaps.size >= 2 && ((gaps.max() - gaps.min()) > 7)
        val avgPeriod = sorted.map { c ->
            if (c.endDateMillis != null && c.endDateMillis > c.startDateMillis) {
                DateUtils.daysBetween(c.startDateMillis, c.endDateMillis) + 1
            } else c.periodDurationDays
        }.average().roundToInt().coerceIn(2, 10)

        val latestStart = sorted.first().startDateMillis
        val nextStart = DateUtils.addDays(latestStart, avgCycle)
        val ovulationEst = DateUtils.addDays(nextStart, -14)
        val fertileStart = DateUtils.addDays(ovulationEst, -4)
        val fertileEnd = DateUtils.addDays(ovulationEst, 1)

        val today = DateUtils.startOfDay(System.currentTimeMillis())
        val cycleDay = (DateUtils.daysBetween(latestStart, today) + 1).coerceAtLeast(1)
        val phase = when {
            cycleDay <= avgPeriod -> "Menstrual Phase (Est.)"
            cycleDay < (avgCycle - 16) -> "Follicular Phase (Est.)"
            cycleDay in (avgCycle - 16)..(avgCycle - 11) -> "Fertile / Ovulation Window (Est.)"
            cycleDay <= avgCycle -> "Luteal Phase (Est.)"
            else -> "Cycle Extended / Late (Est.)"
        }

        return CyclePrediction(
            averageCycleLength = avgCycle,
            averagePeriodDays = avgPeriod,
            isIrregular = isIrregular,
            estimatedNextPeriodMillis = nextStart,
            estimatedFertileStartMillis = fertileStart,
            estimatedFertileEndMillis = fertileEnd,
            currentPhaseLabel = phase,
            currentCycleDay = cycleDay
        )
    }

    // Exercise
    val exercisesFlow: Flow<List<ExerciseItemEntity>> = db.exerciseDao().observeAll()

    suspend fun saveExercise(item: ExerciseItemEntity, reminderRequest: LinkedReminderRequest): Long {
        val rId = syncLinkedReminder(
            existingReminderId = item.reminderId,
            request = reminderRequest,
            title = "Workout: ${item.name}",
            description = "${item.category} • ${item.durationMinutes} min",
            sourceModule = "EXERCISE",
            sourceId = item.id.takeIf { it > 0L },
            activeItem = true
        )
        val savedId = db.exerciseDao().insert(item.copy(reminderId = rId))
        val finalId = if (item.id == 0L) savedId else item.id
        if (rId != null && item.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalId) {
                    db.reminderDao().update(rem.copy(sourceId = finalId))
                }
            }
        }
        return finalId
    }

    suspend fun saveExercise(item: ExerciseItemEntity, reminderTimeMillis: Long? = null): Long {
        return saveExercise(
            item,
            LinkedReminderRequest(
                isEnabled = reminderTimeMillis != null,
                triggerAtMillis = reminderTimeMillis ?: LinkedReminderRequest.defaultNextHourMillis(),
                priority = "MEDIUM",
                repeatRule = "DAILY"
            )
        )
    }

    suspend fun completeExercise(item: ExerciseItemEntity) {
        val now = System.currentTimeMillis()
        val last = item.lastCompletedMillis
        val newStreak = if (last != null && DateUtils.daysBetween(last, now) <= 1) {
            if (DateUtils.daysBetween(last, now) == 0) item.streakDays.coerceAtLeast(1) else item.streakDays + 1
        } else 1
        db.exerciseDao().update(
            item.copy(
                completedCount = item.completedCount + 1,
                streakDays = newStreak,
                lastCompletedMillis = now
            )
        )
    }

    suspend fun deleteExercise(item: ExerciseItemEntity) {
        item.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("EXERCISE", item.id)?.let { deleteReminder(it.id) }
        db.exerciseDao().deleteById(item.id)
    }

    // Nutrition
    val mealsFlow: Flow<List<MealEntity>> = db.nutritionDao().observeMeals()
    val waterLogsFlow: Flow<List<WaterLogEntity>> = db.nutritionDao().observeWaterLogs()

    suspend fun saveMeal(meal: MealEntity, reminderRequest: LinkedReminderRequest): Long {
        val rId = syncLinkedReminder(
            existingReminderId = meal.reminderId,
            request = reminderRequest,
            title = "Meal: ${meal.name}",
            description = "${meal.category} • ${meal.foodItems}",
            sourceModule = "NUTRITION",
            sourceId = meal.id.takeIf { it > 0L },
            activeItem = !meal.isCompleted
        )
        val savedId = db.nutritionDao().insertMeal(meal.copy(reminderId = rId))
        val finalId = if (meal.id == 0L) savedId else meal.id
        if (rId != null && meal.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalId) {
                    db.reminderDao().update(rem.copy(sourceId = finalId))
                }
            }
        }
        return finalId
    }

    suspend fun saveMeal(meal: MealEntity, withReminder: Boolean): Long {
        val dayMillis = DateUtils.millisFromDayKey(meal.dayKey)
        val trigger = DateUtils.combineDayAndTime(dayMillis, meal.scheduledHour, meal.scheduledMinute)
        return saveMeal(
            meal,
            LinkedReminderRequest(
                isEnabled = withReminder,
                triggerAtMillis = trigger,
                priority = "MEDIUM",
                repeatRule = "DAILY"
            )
        )
    }

    suspend fun toggleMealCompleted(meal: MealEntity) {
        val nowCompleted = !meal.isCompleted
        db.nutritionDao().updateMeal(meal.copy(isCompleted = nowCompleted))
        meal.reminderId?.let { rId ->
            db.reminderDao().getById(rId)?.let { rem ->
                if (nowCompleted) completeReminder(rem)
                else if (rem.triggerAtMillis > System.currentTimeMillis()) {
                    val active = rem.copy(status = "UPCOMING", isEnabled = true, updatedAt = System.currentTimeMillis())
                    db.reminderDao().update(active)
                    reminderEngine.scheduleReminder(active)
                }
            }
        }
    }

    suspend fun deleteMeal(meal: MealEntity) {
        meal.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("NUTRITION", meal.id)?.let { deleteReminder(it.id) }
        db.nutritionDao().deleteMealById(meal.id)
    }

    suspend fun addWaterToday(deltaMl: Int, goalMl: Int? = null, unit: String? = null) {
        val key = DateUtils.todayKey()
        val current = db.nutritionDao().getWaterForDay(key) ?: WaterLogEntity(dayKey = key)
        val updated = current.copy(
            consumedMl = (current.consumedMl + deltaMl).coerceAtLeast(0),
            goalMl = goalMl ?: current.goalMl,
            unit = unit ?: current.unit
        )
        db.nutritionDao().upsertWaterLog(updated)
    }

    suspend fun updateWaterSettingsToday(goalMl: Int, unit: String) {
        val key = DateUtils.todayKey()
        val current = db.nutritionDao().getWaterForDay(key) ?: WaterLogEntity(dayKey = key)
        db.nutritionDao().upsertWaterLog(current.copy(goalMl = goalMl.coerceIn(500, 6000), unit = unit))
    }

    // Wallet
    val transactionsFlow: Flow<List<WalletTransactionEntity>> = db.walletDao().observeTransactions()
    val budgetsFlow: Flow<List<BudgetEntity>> = db.walletDao().observeBudgets()
    val goalsFlow: Flow<List<SavingsGoalEntity>> = db.walletDao().observeGoals()

    suspend fun saveTransaction(tx: WalletTransactionEntity, reminderRequest: LinkedReminderRequest): Long {
        val rId = syncLinkedReminder(
            existingReminderId = tx.reminderId,
            request = reminderRequest,
            title = "Wallet Due: ${tx.title}",
            description = "${tx.category} • ${tx.amountString}",
            sourceModule = "WALLET",
            sourceId = tx.id.takeIf { it > 0L },
            activeItem = true
        )
        val savedId = db.walletDao().insertTransaction(tx.copy(reminderId = rId))
        val finalId = if (tx.id == 0L) savedId else tx.id
        if (rId != null && tx.id == 0L) {
            db.reminderDao().getById(rId)?.let { rem ->
                if (rem.sourceId != finalId) {
                    db.reminderDao().update(rem.copy(sourceId = finalId))
                }
            }
        }
        return finalId
    }

    suspend fun saveTransaction(tx: WalletTransactionEntity, reminderMillis: Long? = null): Long {
        val repeat = if (tx.isRecurring && tx.recurringInterval != "NONE") tx.recurringInterval else "NONE"
        return saveTransaction(
            tx,
            LinkedReminderRequest(
                isEnabled = reminderMillis != null,
                triggerAtMillis = reminderMillis ?: LinkedReminderRequest.defaultNextHourMillis(),
                priority = "MEDIUM",
                repeatRule = repeat
            )
        )
    }

    suspend fun deleteTransaction(tx: WalletTransactionEntity) {
        tx.reminderId?.let { deleteReminder(it) }
        db.reminderDao().findBySource("WALLET", tx.id)?.let { deleteReminder(it.id) }
        db.walletDao().deleteTransactionById(tx.id)
    }

    suspend fun saveBudget(budget: BudgetEntity): Long = db.walletDao().insertBudget(budget)
    suspend fun deleteBudget(id: Long) = db.walletDao().deleteBudgetById(id)
    suspend fun saveGoal(goal: SavingsGoalEntity): Long = db.walletDao().insertGoal(goal)
    suspend fun deleteGoal(id: Long) = db.walletDao().deleteGoalById(id)

    // Memories
    val albumsFlow: Flow<List<MemoryAlbumEntity>> = db.memoryDao().observeAlbums()
    val memoriesFlow: Flow<List<MemoryEntity>> = db.memoryDao().observeMemories()

    suspend fun saveAlbum(album: MemoryAlbumEntity): Long = db.memoryDao().insertAlbum(album)
    suspend fun deleteAlbum(id: Long) = db.memoryDao().deleteAlbumAndMemories(id)
    suspend fun saveMemory(memory: MemoryEntity): Long = db.memoryDao().insertMemory(memory)
    suspend fun deleteMemory(id: Long) = db.memoryDao().deleteMemoryById(id)

    // Personal Space
    val foldersFlow: Flow<List<PersonalFolderEntity>> = db.personalSpaceDao().observeFolders()
    val notesFlow: Flow<List<PersonalNoteEntity>> = db.personalSpaceDao().observeNotes()
    val filesFlow: Flow<List<PersonalFileEntity>> = db.personalSpaceDao().observeFiles()
    val recordingsFlow: Flow<List<VoiceRecordingEntity>> = db.personalSpaceDao().observeRecordings()

    suspend fun saveFolder(folder: PersonalFolderEntity): Long = db.personalSpaceDao().insertFolder(folder)
    suspend fun deleteFolder(id: Long) = db.personalSpaceDao().deleteFolderAndContents(id)
    suspend fun getFilesByFolderOnce(folderId: Long): List<PersonalFileEntity> = db.personalSpaceDao().getFilesByFolderOnce(folderId)
    suspend fun saveNote(note: PersonalNoteEntity): Long = db.personalSpaceDao().insertNote(note)
    suspend fun deleteNote(id: Long) = db.personalSpaceDao().deleteNoteById(id)
    suspend fun saveFile(file: PersonalFileEntity): Long = db.personalSpaceDao().insertFile(file)
    suspend fun updateFile(file: PersonalFileEntity) = db.personalSpaceDao().updateFile(file)
    suspend fun deleteFileRecord(id: Long) = db.personalSpaceDao().deleteFileById(id)
    suspend fun saveRecording(rec: VoiceRecordingEntity): Long = db.personalSpaceDao().insertRecording(rec)
    suspend fun deleteRecording(id: Long) = db.personalSpaceDao().deleteRecordingById(id)

    // Style Studio
    val wardrobeCollectionsFlow: Flow<List<WardrobeCollectionEntity>> = db.styleStudioDao().observeCollections()
    val fashionItemsFlow: Flow<List<FashionItemEntity>> = db.styleStudioDao().observeFashionItems()
    val outfitsFlow: Flow<List<OutfitProjectEntity>> = db.styleStudioDao().observeOutfits()

    suspend fun saveWardrobeCollection(collection: WardrobeCollectionEntity): Long =
        db.styleStudioDao().insertCollection(collection.copy(lastModifiedMillis = System.currentTimeMillis()))

    suspend fun deleteWardrobeCollection(id: Long) = db.styleStudioDao().deleteCollectionAndItems(id)
    suspend fun saveFashionItem(item: FashionItemEntity): Long = db.styleStudioDao().insertFashionItem(item)
    suspend fun deleteFashionItem(id: Long) = db.styleStudioDao().deleteFashionItemById(id)
    suspend fun saveOutfit(outfit: OutfitProjectEntity): Long =
        db.styleStudioDao().insertOutfit(outfit.copy(lastModifiedMillis = System.currentTimeMillis()))
    suspend fun deleteOutfit(id: Long) = db.styleStudioDao().deleteOutfitById(id)

    // Travel Plan
    val savedTravelFlow: Flow<List<SavedTravelPlaceEntity>> = db.travelDao().observeSavedPlaces()
    val travelPlansFlow: Flow<List<TravelPlanEntity>> = db.travelPlanDao().observeTravelPlans()

    suspend fun saveTravelPlace(place: SavedTravelPlaceEntity) = db.travelDao().insertSavedPlace(place)
    suspend fun saveTravelPlace(dest: TravelDestination, mood: TravelMood? = null) =
        db.travelDao().insertSavedPlace(
            SavedTravelPlaceEntity(
                destinationId = dest.id,
                name = dest.name,
                country = dest.country,
                moodId = (mood ?: dest.moods.firstOrNull() ?: TravelMood.RELAXED_PEACEFUL).id,
                isBangladesh = dest.isBangladesh
            )
        )
    suspend fun removeTravelPlace(id: String) = db.travelDao().deleteSavedPlace(id)

    suspend fun saveTravelPlan(plan: TravelPlanEntity): Long {
        val now = System.currentTimeMillis()
        val updated = plan.copy(
            priority = normalizePriority(plan.priority),
            createdAt = if (plan.id == 0L) now else plan.createdAt,
            updatedAt = now
        )
        val id = db.travelPlanDao().insertTravelPlan(updated)
        return if (plan.id == 0L) id else plan.id
    }

    suspend fun saveTravelPlanReminder(
        plan: TravelPlanEntity,
        title: String,
        description: String,
        request: LinkedReminderRequest
    ): Long? = syncLinkedReminder(
        existingReminderId = null,
        request = request,
        title = title,
        description = description,
        sourceModule = "TRAVEL",
        sourceId = plan.id,
        activeItem = true
    )

    suspend fun deleteTravelPlan(id: Long) {
        db.reminderDao().findBySource("TRAVEL", id)?.let { deleteReminder(it.id) }
        db.travelPlanDao().deleteTravelPlanById(id)
    }

    // AURELIA SAFE
    val contactsFlow: Flow<List<TrustedContactEntity>> = db.safetyDao().observeContacts()
    val journeysFlow: Flow<List<SafeJourneyEntity>> = db.safetyDao().observeJourneys()
    val sosLogsFlow: Flow<List<SosLogEntity>> = db.safetyDao().observeSosLogs()

    suspend fun saveContact(contact: TrustedContactEntity): Long = db.safetyDao().insertContact(contact)
    suspend fun deleteContact(id: Long) = db.safetyDao().deleteContactById(id)

    suspend fun startSafeJourney(destination: String, durationMinutes: Int, notes: String): Long {
        val now = System.currentTimeMillis()
        val arrival = now + durationMinutes * 60_000L
        val id = db.safetyDao().insertJourney(
            SafeJourneyEntity(
                destination = destination,
                expectedArrivalMillis = arrival,
                startedAtMillis = now,
                status = "ACTIVE",
                notes = notes
            )
        )
        reminderEngine.scheduleJourneyCheckIn(id, arrival)
        return id
    }

    suspend fun updateJourney(journey: SafeJourneyEntity) {
        db.safetyDao().updateJourney(journey)
        if (journey.status == "ACTIVE") {
            reminderEngine.scheduleJourneyCheckIn(journey.id, journey.expectedArrivalMillis)
        } else {
            reminderEngine.cancelJourneyCheckIn(journey.id)
        }
    }

    suspend fun logSos(log: SosLogEntity): Long = db.safetyDao().insertSosLog(log)

    suspend fun clearCategoryData(category: String) {
        when (category) {
            "TASKS" -> db.taskDao().deleteAll()
            "CALENDAR" -> {
                db.calendarEventDao().deleteAll()
                db.calendarEventDao().deleteAllDayStickers()
            }
            "HEALTH" -> {
                db.healthDao().deleteAllCycles()
                db.healthDao().deleteAllHealthLogs()
                db.healthDao().deleteAllCareItems()
            }
            "EXERCISE" -> db.exerciseDao().deleteAll()
            "NUTRITION" -> {
                db.nutritionDao().deleteAllMeals()
                db.nutritionDao().deleteAllWaterLogs()
            }
            "WALLET" -> {
                db.walletDao().deleteAllTransactions()
                db.walletDao().deleteAllBudgets()
                db.walletDao().deleteAllGoals()
            }
            "MEMORIES" -> db.memoryDao().deleteAllMemories()
            "STYLE" -> {
                db.styleStudioDao().deleteAllFashionItems()
                db.styleStudioDao().deleteAllCollections()
                db.styleStudioDao().deleteAllOutfits()
            }
            "TRAVEL_PLANS" -> {
                db.reminderDao().getAllOnce()
                    .filter { it.sourceModule == "TRAVEL" }
                    .forEach { deleteReminder(it.id) }
                db.travelPlanDao().deleteAllTravelPlans()
            }
            "PERSONAL_SPACE" -> {
                db.personalSpaceDao().deleteAllFiles()
                db.personalSpaceDao().deleteAllNotes()
                db.personalSpaceDao().deleteAllFolders()
                db.personalSpaceDao().deleteAllRecordings()
            }
            "REMINDERS" -> {
                db.reminderDao().getAllOnce().forEach { reminderEngine.cancelReminder(it.id) }
                db.reminderDao().deleteAll()
            }
        }
    }
}
