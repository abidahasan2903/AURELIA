package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AureliaApplication
import com.example.core.AppLanguage
import com.example.core.DateUtils
import com.example.data.local.*
import com.example.data.repository.CyclePrediction
import com.example.data.repository.LinkedReminderRequest
import com.example.service.BackupCategory
import com.example.service.BackupPreview
import com.example.service.LiveDestinationInfo
import com.example.service.LocationSnapshot
import com.example.service.MediaManager
import com.example.service.StorageStats
import com.example.service.TravelSearchLaunchResult
import com.example.ui.fashion.GarmentCatalogRepository
import com.example.ui.fashion.OutfitSlot
import com.example.ui.theme.AureliaAppTheme
import com.example.ui.theme.DarkAppearanceMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class AureliaViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AureliaApplication).container
    val repo = container.repository
    val prefsRepo = container.preferencesRepository
    val mediaManager = container.mediaManager
    val backupManager = container.backupManager
    val reminderEngine = container.reminderEngine
    val safetyHelper = container.safetyHelper
    val travelService = container.travelResearchService

    private val json = Json { ignoreUnknownKeys = true }

    val preferences: StateFlow<AureliaPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AureliaPreferences())

    val profile: StateFlow<UserProfileEntity?> = repo.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val reminders: StateFlow<List<ReminderEntity>> = repo.remindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repo.tasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEvents: StateFlow<List<CalendarEventEntity>> = repo.calendarEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarStickers: StateFlow<List<CalendarDayStickerEntity>> = repo.calendarStickersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cycles: StateFlow<List<MenstrualCycleEntity>> = repo.cyclesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cyclePrediction: StateFlow<CyclePrediction> = cycles.map { repo.calculateCyclePrediction(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            repo.calculateCyclePrediction(emptyList())
        )

    val healthLogs: StateFlow<List<HealthLogEntity>> = repo.healthLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val careItems: StateFlow<List<HealthCareItemEntity>> = repo.careItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<ExerciseItemEntity>> = repo.exercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val meals: StateFlow<List<MealEntity>> = repo.mealsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<WaterLogEntity>> = repo.waterLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<WalletTransactionEntity>> = repo.transactionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repo.budgetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repo.goalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<MemoryAlbumEntity>> = repo.albumsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repo.memoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<PersonalFolderEntity>> = repo.foldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<PersonalNoteEntity>> = repo.notesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalFiles: StateFlow<List<PersonalFileEntity>> = repo.filesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceRecordings: StateFlow<List<VoiceRecordingEntity>> = repo.recordingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wardrobeCollections: StateFlow<List<WardrobeCollectionEntity>> = repo.wardrobeCollectionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fashionItems: StateFlow<List<FashionItemEntity>> = repo.fashionItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outfitProjects: StateFlow<List<OutfitProjectEntity>> = repo.outfitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trustedContacts: StateFlow<List<TrustedContactEntity>> = repo.contactsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safeJourneys: StateFlow<List<SafeJourneyEntity>> = repo.journeysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sosLogs: StateFlow<List<SosLogEntity>> = repo.sosLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    private val _storageStats = MutableStateFlow(StorageStats(0, 0, 0, 0))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _pendingSharedImage = MutableStateFlow<String?>(null)
    val pendingSharedImage: StateFlow<String?> = _pendingSharedImage.asStateFlow()

    // Voice Recording state
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    private val _isRecordingPaused = MutableStateFlow(false)
    val isRecordingPaused: StateFlow<Boolean> = _isRecordingPaused.asStateFlow()
    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()
    private var recordingTimerJob: Job? = null

    private val _playingAudioPath = MutableStateFlow<String?>(null)
    val playingAudioPath: StateFlow<String?> = _playingAudioPath.asStateFlow()

    // Backup Preview state
    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    // Safety Location & SOS state
    data class SosPreparedPayload(
        val message: String,
        val validPhones: List<String>,
        val invalidPhoneCount: Int,
        val locationStatus: String,
        val hasMapsLink: Boolean,
        val requestId: Long = System.nanoTime(),
        val autoSendOnCreate: Boolean = true
    )

    private val autoSendClaims = mutableSetOf<Long>()

    @Synchronized
    fun claimSosAutoSend(requestId: Long): Boolean = autoSendClaims.add(requestId)

    fun sendPreparedSosDirect(payload: SosPreparedPayload) = safetyHelper.sendSosSmsDirect(payload.validPhones, payload.message)

    private val _lastLocation = MutableStateFlow<LocationSnapshot?>(null)
    val lastLocation: StateFlow<LocationSnapshot?> = _lastLocation.asStateFlow()

    private val _isPreparingSos = MutableStateFlow(false)
    val isPreparingSos: StateFlow<Boolean> = _isPreparingSos.asStateFlow()

    private val _preparedSos = MutableStateFlow<SosPreparedPayload?>(null)
    val preparedSos: StateFlow<SosPreparedPayload?> = _preparedSos.asStateFlow()

    private val _lastPreparedSosSummary = MutableStateFlow<SosPreparedPayload?>(null)
    val lastPreparedSosSummary: StateFlow<SosPreparedPayload?> = _lastPreparedSosSummary.asStateFlow()

    // Style Studio Outfit Draft (preserved across navigation & back steps)
    private val _outfitDraftSlots = MutableStateFlow<Map<OutfitSlot, GarmentSlotSelection>>(emptyMap())
    val outfitDraftSlots: StateFlow<Map<OutfitSlot, GarmentSlotSelection>> = _outfitDraftSlots.asStateFlow()

    private val _editingOutfitId = MutableStateFlow<Long>(0L)
    val editingOutfitId: StateFlow<Long> = _editingOutfitId.asStateFlow()

    // Travel Suggestions & Offline Travel Plans
    val savedTravelPlaces: StateFlow<List<SavedTravelPlaceEntity>> = repo.savedTravelFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedTravelIds: StateFlow<Set<String>> = savedTravelPlaces.map { list -> list.map { it.destinationId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    val travelPlans: StateFlow<List<TravelPlanEntity>> = repo.travelPlansFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _liveTravelInfo = MutableStateFlow<Map<String, LiveDestinationInfo>>(emptyMap())
    val liveTravelInfo: StateFlow<Map<String, LiveDestinationInfo>> = _liveTravelInfo.asStateFlow()

    fun emitMessage(msg: String) {
        _uiMessage.tryEmit(msg)
    }

    fun handleIncomingSharedImage(uri: Uri) {
        viewModelScope.launch {
            mediaManager.importUri(uri, "images")
                .onSuccess { res ->
                    _pendingSharedImage.value = res.localPath
                    emitMessage("Imported shared image into Style Studio")
                }
                .onFailure { emitMessage("Could not import shared image: ${it.message}") }
        }
    }

    fun clearPendingSharedImage() {
        _pendingSharedImage.value = null
    }

    // Settings & Profile
    fun setTheme(theme: AureliaAppTheme) = viewModelScope.launch { prefsRepo.setTheme(theme) }
    fun setDarkMode(mode: DarkAppearanceMode) = viewModelScope.launch { prefsRepo.setDarkMode(mode) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(lang) }
    fun setCurrency(code: String) = viewModelScope.launch { prefsRepo.setCurrency(code) }
    fun setUse24Hour(use24h: Boolean) = viewModelScope.launch { prefsRepo.setUse24Hour(use24h) }
    fun setFirstDaySunday(sun: Boolean) = viewModelScope.launch { prefsRepo.setFirstDaySunday(sun) }
    fun setDefaultCalendarView(view: String) = viewModelScope.launch { prefsRepo.setDefaultCalendarView(view) }
    fun setCalendarDecorStyle(style: String) = viewModelScope.launch { prefsRepo.setCalendarDecorStyle(style) }
    fun setCalendarStickersEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setCalendarStickersEnabled(enabled) }
    fun setAppStickersEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAppStickersEnabled(enabled) }
    fun setDefaultSnooze(min: Int) = viewModelScope.launch { prefsRepo.setDefaultSnoozeMinutes(min) }
    fun setShowWelcomeBanner(show: Boolean) = viewModelScope.launch { prefsRepo.setShowWelcomeBanner(show) }
    fun setDashboardWidgets(t: Boolean, r: Boolean, w: Boolean, m: Boolean) = viewModelScope.launch {
        prefsRepo.setDashboardWidgets(t, r, w, m)
    }

    fun updateProfile(name: String, photoUri: String, bio: String, age: String = "") = viewModelScope.launch {
        val cleanName = name.trim().let {
            if (it.equals("AURELIA", ignoreCase = true) || it == "Aurelia Friend") "" else it
        }
        repo.updateProfile(
            UserProfileEntity(
                id = 1,
                displayName = cleanName,
                photoUri = photoUri,
                bioNote = bio.trim(),
                age = age.trim()
            )
        )
        emitMessage("Profile saved locally")
    }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setNotificationsEnabled(enabled)
        if (enabled && preferences.value.masterRemindersEnabled) {
            repo.rescheduleAllReminders()
        } else if (!enabled) {
            reminders.value.forEach { reminderEngine.cancelReminder(it.id) }
        }
    }

    fun setMasterReminders(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setMasterReminders(enabled)
        if (enabled && preferences.value.notificationsEnabled) repo.rescheduleAllReminders()
        else reminders.value.forEach { reminderEngine.cancelReminder(it.id) }
    }

    fun setVibration(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setVibration(enabled)
        reminderEngine.ensureNotificationChannels(preferences.value.customSoundUri, enabled)
    }

    fun setNotificationPreview(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setNotificationPreview(enabled)
    }

    fun selectCustomReminderAudio(uri: Uri) = viewModelScope.launch {
        mediaManager.importUri(uri, "audio")
            .onSuccess { res ->
                val shareUri = mediaManager.uriToShareableUri(res.localPath)?.toString() ?: ""
                prefsRepo.setCustomSound(shareUri, res.displayName)
                reminderEngine.ensureNotificationChannels(shareUri, preferences.value.vibrationEnabled)
                emitMessage("Custom reminder sound set: ${res.displayName}")
            }
            .onFailure {
                emitMessage("Could not load audio file — using default sound")
            }
    }

    fun resetReminderSoundToDefault() = viewModelScope.launch {
        stopAudioPreview()
        prefsRepo.setCustomSound("", "")
        reminderEngine.ensureNotificationChannels("", preferences.value.vibrationEnabled)
        emitMessage("Reminder sound reset to device default")
    }

    fun stopAudioPreview() {
        mediaManager.stopAudio()
        _playingAudioPath.value = null
    }

    fun previewReminderSound() {
        val uri = preferences.value.customSoundUri
        if (uri.isNotBlank()) {
            if (_playingAudioPath.value == uri) {
                stopAudioPreview()
            } else {
                mediaManager.playAudio(uri) { _playingAudioPath.value = null }
                    .onSuccess { _playingAudioPath.value = uri }
                    .onFailure { emitMessage("Audio preview unavailable") }
            }
        } else {
            runCatching {
                val ringtone = android.media.RingtoneManager.getRingtone(
                    getApplication(),
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                )
                ringtone?.play()
            }.onFailure {
                emitMessage("Default notification sound preview unavailable on this device")
            }
        }
    }

    fun isOnline(): Boolean = safetyHelper.isNetworkOnline()

    // Reminders
    fun saveReminder(r: ReminderEntity) = viewModelScope.launch {
        repo.upsertReminder(r)
        emitMessage("Reminder saved")
    }

    fun toggleReminderEnabled(r: ReminderEntity, enabled: Boolean) = viewModelScope.launch {
        repo.toggleReminderEnabled(r, enabled)
    }

    fun completeReminder(r: ReminderEntity) = viewModelScope.launch { repo.completeReminder(r) }
    fun snoozeReminder(r: ReminderEntity, minutes: Int) = viewModelScope.launch {
        repo.snoozeReminder(r, minutes)
        emitMessage("Snoozed for $minutes min")
    }

    fun dismissReminder(r: ReminderEntity) = viewModelScope.launch { repo.dismissReminder(r) }
    fun deleteReminder(id: Long) = viewModelScope.launch { repo.deleteReminder(id) }

    // Tasks
    fun saveTask(task: TaskEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveTask(task, reminderRequest)
        emitMessage("Task saved")
    }

    fun saveTask(task: TaskEntity, withReminder: Boolean) = viewModelScope.launch {
        repo.saveTask(task, withReminder)
        emitMessage("Task saved")
    }

    fun toggleTaskComplete(task: TaskEntity) = viewModelScope.launch { repo.toggleTaskComplete(task) }
    fun deleteTask(task: TaskEntity) = viewModelScope.launch { repo.deleteTask(task) }

    fun updateSubtasks(task: TaskEntity, subtasks: List<SubtaskItem>) = viewModelScope.launch {
        val raw = json.encodeToString(subtasks)
        repo.updateTaskSubtasks(task, raw)
    }

    fun parseSubtasks(raw: String): List<SubtaskItem> =
        runCatching { json.decodeFromString<List<SubtaskItem>>(raw) }.getOrDefault(emptyList())

    // Calendar
    fun saveCalendarEvent(ev: CalendarEventEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveCalendarEvent(ev, reminderRequest)
        emitMessage("Event saved")
    }

    fun saveCalendarEvent(ev: CalendarEventEntity, withReminder: Boolean) = viewModelScope.launch {
        repo.saveCalendarEvent(ev, withReminder)
        emitMessage("Event saved")
    }

    fun createTaskFromEvent(ev: CalendarEventEntity) = viewModelScope.launch {
        val created = repo.createTaskFromCalendarEvent(ev)
        emitMessage(if (created) "Linked task created" else "Task already exists for this event")
    }

    fun deleteCalendarEvent(ev: CalendarEventEntity) = viewModelScope.launch { repo.deleteCalendarEvent(ev) }

    fun setCalendarDaySticker(dayKey: String, stickerId: String?) = viewModelScope.launch {
        repo.setCalendarDaySticker(dayKey, stickerId)
        emitMessage(if (stickerId.isNullOrBlank()) "Calendar sticker removed" else "Calendar sticker pinned")
    }

    // Health Care
    fun saveCycle(c: MenstrualCycleEntity) = viewModelScope.launch {
        repo.saveCycle(c)
        emitMessage("Cycle record saved")
    }

    fun deleteCycle(id: Long) = viewModelScope.launch { repo.deleteCycle(id) }
    fun saveHealthLog(l: HealthLogEntity) = viewModelScope.launch {
        repo.saveHealthLog(l)
        emitMessage("Health note saved")
    }

    fun deleteHealthLog(id: Long) = viewModelScope.launch { repo.deleteHealthLog(id) }

    fun saveCareItem(item: HealthCareItemEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveCareItem(item, reminderRequest)
        emitMessage("Personal care item saved")
    }

    fun saveCareItem(item: HealthCareItemEntity, withReminder: Boolean) = viewModelScope.launch {
        repo.saveCareItem(item, withReminder)
        emitMessage("Personal care item saved")
    }

    fun toggleCareItem(item: HealthCareItemEntity) = viewModelScope.launch {
        repo.toggleCareItemCompleted(item)
    }

    fun deleteCareItem(item: HealthCareItemEntity) = viewModelScope.launch { repo.deleteCareItem(item) }

    fun exportHealthPdf() = viewModelScope.launch {
        mediaManager.exportHealthReportPdf(cycles.value, healthLogs.value)
            .onSuccess { file ->
                mediaManager.shareFile(file, "application/pdf", "Share AURELIA Health Report")
                emitMessage("Health report PDF ready")
            }
            .onFailure { emitMessage("Failed to generate PDF: ${it.message}") }
    }

    // Exercise
    fun saveExercise(item: ExerciseItemEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveExercise(item, reminderRequest)
        emitMessage("Workout saved")
    }

    fun saveExercise(item: ExerciseItemEntity, reminderMillis: Long?) = viewModelScope.launch {
        repo.saveExercise(item, reminderMillis)
        emitMessage("Workout saved")
    }

    fun completeExercise(item: ExerciseItemEntity) = viewModelScope.launch {
        repo.completeExercise(item)
        emitMessage("Workout completed! Keep glowing")
    }

    fun deleteExercise(item: ExerciseItemEntity) = viewModelScope.launch { repo.deleteExercise(item) }

    // Nutrition
    fun saveMeal(meal: MealEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveMeal(meal, reminderRequest)
        emitMessage("Meal saved")
    }

    fun saveMeal(meal: MealEntity, withReminder: Boolean) = viewModelScope.launch {
        repo.saveMeal(meal, withReminder)
        emitMessage("Meal saved")
    }

    fun toggleMealCompleted(meal: MealEntity) = viewModelScope.launch {
        repo.toggleMealCompleted(meal)
    }

    fun deleteMeal(meal: MealEntity) = viewModelScope.launch { repo.deleteMeal(meal) }
    fun addWater(deltaMl: Int) = viewModelScope.launch { repo.addWaterToday(deltaMl) }
    fun updateWaterGoal(goalMl: Int, unit: String) = viewModelScope.launch {
        repo.updateWaterSettingsToday(goalMl, unit)
        emitMessage("Water goal updated")
    }

    // Wallet
    fun saveTransaction(tx: WalletTransactionEntity, reminderRequest: LinkedReminderRequest) = viewModelScope.launch {
        repo.saveTransaction(tx, reminderRequest)
        emitMessage("Transaction saved")
    }

    fun saveTransaction(tx: WalletTransactionEntity, reminderMillis: Long?) = viewModelScope.launch {
        repo.saveTransaction(tx, reminderMillis)
        emitMessage("Transaction saved")
    }

    fun deleteTransaction(tx: WalletTransactionEntity) = viewModelScope.launch { repo.deleteTransaction(tx) }
    fun saveBudget(b: BudgetEntity) = viewModelScope.launch {
        repo.saveBudget(b)
        emitMessage("Budget saved")
    }

    fun deleteBudget(id: Long) = viewModelScope.launch { repo.deleteBudget(id) }
    fun saveSavingsGoal(g: SavingsGoalEntity) = viewModelScope.launch {
        repo.saveGoal(g)
        emitMessage("Savings goal saved")
    }

    fun deleteSavingsGoal(id: Long) = viewModelScope.launch { repo.deleteGoal(id) }

    fun exportWalletCsv() = viewModelScope.launch {
        mediaManager.exportWalletCsv(transactions.value)
            .onSuccess { file ->
                mediaManager.shareFile(file, "text/csv", "Export AURELIA Wallet CSV")
                emitMessage("CSV exported")
            }
            .onFailure { emitMessage("CSV export failed: ${it.message}") }
    }

    fun exportWalletPdf(summary: String) = viewModelScope.launch {
        mediaManager.exportWalletPdf(transactions.value, summary)
            .onSuccess { file ->
                mediaManager.shareFile(file, "application/pdf", "Export AURELIA Wallet PDF")
                emitMessage("Wallet PDF exported")
            }
            .onFailure { emitMessage("PDF export failed: ${it.message}") }
    }

    // Memories
    fun saveAlbum(album: MemoryAlbumEntity) = viewModelScope.launch {
        repo.saveAlbum(album)
        emitMessage("Album saved")
    }

    fun deleteAlbum(id: Long) = viewModelScope.launch {
        val mems = memories.value.filter { it.albumId == id }
        mems.forEach { m ->
            parseMediaRefs(m.mediaUrisJson).forEach { mediaManager.deleteLocalFile(it.uri) }
        }
        val alb = albums.value.find { it.id == id }
        if (alb != null && alb.coverUri.isNotBlank()) {
            mediaManager.deleteLocalFile(alb.coverUri)
        }
        repo.deleteAlbum(id)
        refreshStorageStats()
        emitMessage("Album and its memories deleted")
    }

    fun saveMemory(memory: MemoryEntity) = viewModelScope.launch {
        repo.saveMemory(memory)
        emitMessage("Memory saved")
    }

    fun moveMemoryToAlbum(memory: MemoryEntity, targetAlbum: MemoryAlbumEntity) = viewModelScope.launch {
        repo.saveMemory(memory.copy(albumId = targetAlbum.id, occasion = targetAlbum.title))
        emitMessage("Moved to \"${targetAlbum.title}\"")
    }

    fun deleteMemory(id: Long) = viewModelScope.launch {
        memories.value.find { it.id == id }?.let { m ->
            parseMediaRefs(m.mediaUrisJson).forEach { mediaManager.deleteLocalFile(it.uri) }
        }
        repo.deleteMemory(id)
        refreshStorageStats()
    }

    // Personal Space & Voice Recorder
    fun saveFolder(folder: PersonalFolderEntity, onSaved: (Long) -> Unit = {}) = viewModelScope.launch {
        val id = repo.saveFolder(folder)
        refreshStorageStats()
        onSaved(if (folder.id == 0L) id else folder.id)
        emitMessage("Folder saved")
    }

    fun deleteFolder(folder: PersonalFolderEntity) = viewModelScope.launch {
        val folderFiles = repo.getFilesByFolderOnce(folder.id)
        folderFiles.forEach { file ->
            mediaManager.deleteLocalFile(file.localPath)
        }
        if (folder.coverUri.isNotBlank()) {
            mediaManager.deleteLocalFile(folder.coverUri)
        }
        repo.deleteFolder(folder.id)
        refreshStorageStats()
        emitMessage("Folder \"${folder.name}\" and its stored copies deleted")
    }

    fun deleteFolder(id: Long) = viewModelScope.launch {
        val folderFiles = repo.getFilesByFolderOnce(id)
        folderFiles.forEach { file ->
            mediaManager.deleteLocalFile(file.localPath)
        }
        folders.value.find { it.id == id }?.coverUri?.takeIf { it.isNotBlank() }?.let {
            mediaManager.deleteLocalFile(it)
        }
        repo.deleteFolder(id)
        refreshStorageStats()
    }

    fun saveNote(note: PersonalNoteEntity) = viewModelScope.launch {
        repo.saveNote(note)
        emitMessage("Note saved")
    }

    fun deleteNote(id: Long) = viewModelScope.launch { repo.deleteNote(id) }

    fun importPersonalFiles(folderId: Long, uris: List<Uri>) = viewModelScope.launch {
        if (uris.isEmpty()) return@launch
        var importedCount = 0
        var duplicateCount = 0
        uris.forEach { uri ->
            mediaManager.importUri(uri)
                .onSuccess { res ->
                    val dup = personalFiles.value.any { !it.isTrashed && it.displayName == res.displayName && it.folderId == folderId }
                    if (dup) duplicateCount++
                    repo.saveFile(
                        PersonalFileEntity(
                            folderId = folderId,
                            displayName = res.displayName,
                            localPath = res.localPath,
                            mimeType = res.mimeType,
                            sizeBytes = res.sizeBytes
                        )
                    )
                    importedCount++
                }
        }
        refreshStorageStats()
        if (importedCount == 0) {
            emitMessage("Could not import selected files")
        } else if (duplicateCount > 0) {
            emitMessage("Imported $importedCount file(s) (duplicate name detected)")
        } else {
            emitMessage("Imported $importedCount file(s) into folder")
        }
    }

    fun importPersonalFile(folderId: Long, uri: Uri) = importPersonalFiles(folderId, listOf(uri))

    fun renamePersonalFile(file: PersonalFileEntity, newName: String) = viewModelScope.launch {
        val trimmed = newName.trim()
        if (trimmed.isNotBlank()) {
            repo.updateFile(file.copy(displayName = trimmed))
            emitMessage("File renamed")
        }
    }

    fun openPersonalFileExternally(file: PersonalFileEntity) {
        viewModelScope.launch {
            repo.updateFile(file.copy(lastOpenedAt = System.currentTimeMillis()))
        }
        val opened = mediaManager.openFile(file.localPath, file.mimeType)
        if (!opened) {
            emitMessage("No app found on this device to open this file type")
        }
    }

    fun updatePersonalFile(file: PersonalFileEntity) = viewModelScope.launch { repo.updateFile(file) }
    fun purgePersonalFile(file: PersonalFileEntity) = viewModelScope.launch {
        mediaManager.deleteLocalFile(file.localPath)
        repo.deleteFileRecord(file.id)
        refreshStorageStats()
        emitMessage("File permanently deleted")
    }

    fun startRecording() {
        mediaManager.startVoiceRecording()
            .onSuccess {
                _isRecording.value = true
                _isRecordingPaused.value = false
                _recordingElapsedMs.value = 0L
                startRecordingClock()
            }
            .onFailure { emitMessage("Could not start microphone: ${it.message}") }
    }

    fun togglePauseRecording() {
        if (!_isRecording.value) return
        if (_isRecordingPaused.value) {
            if (mediaManager.resumeVoiceRecording()) {
                _isRecordingPaused.value = false
                startRecordingClock()
            }
        } else {
            if (mediaManager.pauseVoiceRecording()) {
                _isRecordingPaused.value = true
                recordingTimerJob?.cancel()
            }
        }
    }

    fun stopAndSaveRecording(title: String, folderId: Long?) {
        recordingTimerJob?.cancel()
        val duration = _recordingElapsedMs.value
        _isRecording.value = false
        _isRecordingPaused.value = false
        mediaManager.stopAndSaveVoiceRecording()
            .onSuccess { file ->
                viewModelScope.launch {
                    repo.saveRecording(
                        VoiceRecordingEntity(
                            folderId = folderId,
                            title = title.ifBlank { "Voice Note ${DateUtils.formatDate(System.currentTimeMillis(), "dd MMM HH:mm")}" },
                            localPath = file.absolutePath,
                            durationMs = duration
                        )
                    )
                    refreshStorageStats()
                    emitMessage("Voice recording saved")
                }
            }
            .onFailure { emitMessage("Recording error: ${it.message}") }
    }

    private fun startRecordingClock() {
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            while (_isRecording.value && !_isRecordingPaused.value) {
                delay(250L)
                _recordingElapsedMs.value += 250L
            }
        }
    }

    fun playOrStopAudio(path: String) {
        if (_playingAudioPath.value == path) {
            mediaManager.stopAudio()
            _playingAudioPath.value = null
        } else {
            mediaManager.playAudio(path) { _playingAudioPath.value = null }
                .onSuccess { _playingAudioPath.value = path }
                .onFailure { emitMessage("Unable to play audio: ${it.message}") }
        }
    }

    fun renameRecording(rec: VoiceRecordingEntity, newTitle: String) = viewModelScope.launch {
        if (newTitle.isNotBlank()) repo.saveRecording(rec.copy(title = newTitle.trim()))
    }

    fun deleteRecording(rec: VoiceRecordingEntity) = viewModelScope.launch {
        if (_playingAudioPath.value == rec.localPath) {
            mediaManager.stopAudio()
            _playingAudioPath.value = null
        }
        mediaManager.deleteLocalFile(rec.localPath)
        repo.deleteRecording(rec.id)
        refreshStorageStats()
    }

    // Style Studio — Dress Collections & Wardrobe
    fun saveWardrobeCollection(collection: WardrobeCollectionEntity, onSaved: (Long) -> Unit = {}) = viewModelScope.launch {
        val id = repo.saveWardrobeCollection(collection)
        onSaved(if (collection.id == 0L) id else collection.id)
        emitMessage("Collection saved")
    }

    fun createWardrobeCollectionWithFirstItem(
        collectionName: String,
        collectionDesc: String,
        itemName: String,
        category: String,
        photoPath: String,
        colorName: String,
        swatchHex: Long,
        itemDesc: String,
        itemNotes: String
    ) = viewModelScope.launch {
        val colId = repo.saveWardrobeCollection(
            WardrobeCollectionEntity(
                name = collectionName.trim(),
                description = collectionDesc.trim(),
                coverUri = photoPath
            )
        )
        repo.saveFashionItem(
            FashionItemEntity(
                collectionId = colId,
                name = itemName.trim(),
                category = category,
                color = colorName,
                swatchHex = swatchHex,
                imageUri = photoPath,
                description = itemDesc.trim(),
                notes = itemNotes.trim()
            )
        )
        refreshStorageStats()
        emitMessage("Collection \"${collectionName.trim()}\" created")
    }

    fun deleteWardrobeCollection(col: WardrobeCollectionEntity) = viewModelScope.launch {
        fashionItems.value.filter { it.collectionId == col.id }.forEach { item ->
            if (item.imageUri.isNotBlank()) mediaManager.deleteLocalFile(item.imageUri)
        }
        if (col.coverUri.isNotBlank()) mediaManager.deleteLocalFile(col.coverUri)
        repo.deleteWardrobeCollection(col.id)
        refreshStorageStats()
        emitMessage("Collection and its items deleted")
    }

    fun saveFashionItem(item: FashionItemEntity) = viewModelScope.launch {
        repo.saveFashionItem(item)
        item.collectionId?.let { cId ->
            val col = wardrobeCollections.value.find { it.id == cId }
            if (col != null) {
                val updatedCover = if (col.coverUri.isBlank() && item.imageUri.isNotBlank()) item.imageUri else col.coverUri
                repo.saveWardrobeCollection(col.copy(coverUri = updatedCover))
            }
        }
        emitMessage("Saved to Wardrobe")
    }

    fun importClothingPhoto(uri: Uri, onImported: (String) -> Unit) = viewModelScope.launch {
        mediaManager.importUri(uri, "images")
            .onSuccess { res ->
                refreshStorageStats()
                onImported(res.localPath)
            }
            .onFailure { emitMessage("Photo import failed: ${it.message}") }
    }

    fun deleteFashionItem(id: Long) = viewModelScope.launch {
        fashionItems.value.find { it.id == id }?.let { item ->
            if (item.imageUri.isNotBlank()) mediaManager.deleteLocalFile(item.imageUri)
        }
        repo.deleteFashionItem(id)
        refreshStorageStats()
    }

    fun selectGarmentForSlot(slot: OutfitSlot, selection: GarmentSlotSelection) {
        _outfitDraftSlots.value = _outfitDraftSlots.value + (slot to selection.copy(slot = slot.id))
    }

    fun updateSlotColor(slot: OutfitSlot, newColorHex: Long) {
        val current = _outfitDraftSlots.value[slot] ?: return
        _outfitDraftSlots.value = _outfitDraftSlots.value + (slot to current.copy(customColorHex = newColorHex))
        viewModelScope.launch { prefsRepo.addRecentGarmentColor(newColorHex) }
    }

    fun removeSlotFromDraft(slot: OutfitSlot) {
        _outfitDraftSlots.value = _outfitDraftSlots.value - slot
    }

    fun clearOutfitDraft() {
        _outfitDraftSlots.value = emptyMap()
        _editingOutfitId.value = 0L
    }

    fun parseOutfitSlots(outfit: OutfitProjectEntity): List<GarmentSlotSelection> =
        runCatching { json.decodeFromString<List<GarmentSlotSelection>>(outfit.slotsJson) }.getOrDefault(emptyList())

    fun loadOutfitIntoDraft(outfit: OutfitProjectEntity) {
        val parsed = parseOutfitSlots(outfit)
        val slotMap = mutableMapOf<OutfitSlot, GarmentSlotSelection>()
        parsed.forEach { sel ->
            val slot = when (sel.slot) {
                "UPPER", "MIDDLE" -> OutfitSlot.UPPER
                "LOWER" -> OutfitSlot.LOWER
                "SHOES" -> OutfitSlot.SHOES
                "ACCESSORY" -> OutfitSlot.ACCESSORY
                else -> GarmentCatalogRepository.slotForCategory(sel.category)
            }
            if (!slotMap.containsKey(slot)) {
                slotMap[slot] = sel.copy(slot = slot.id)
            }
        }
        _outfitDraftSlots.value = slotMap
        _editingOutfitId.value = outfit.id
    }

    fun renameOutfit(outfit: OutfitProjectEntity, newName: String, newOccasion: String) = viewModelScope.launch {
        val cleanName = newName.trim().ifBlank { outfit.name }
        val cleanOccasion = newOccasion.trim().ifBlank { outfit.occasion }
        repo.saveOutfit(outfit.copy(name = cleanName, occasion = cleanOccasion))
        emitMessage("Outfit updated")
    }

    fun generateAndSaveOutfitFromDraft(
        existingId: Long = _editingOutfitId.value,
        name: String,
        occasion: String,
        notes: String,
        onDone: (OutfitProjectEntity) -> Unit = {}
    ) = viewModelScope.launch {
        val slotsList = _outfitDraftSlots.value.values.toList()
        val finalName = name.ifBlank { "$occasion Look" }
        val boardRes = mediaManager.composeLocalOutfitBoard(
            outfitName = finalName,
            occasion = occasion,
            items = emptyList(),
            slots = slotsList
        )
        val previewPath = boardRes.getOrDefault("")
        val itemIdsJson = json.encodeToString(slotsList.mapNotNull { it.wardrobeItemId })
        val slotsJson = json.encodeToString(slotsList)
        val project = OutfitProjectEntity(
            id = existingId,
            name = finalName,
            occasion = occasion,
            notes = notes,
            itemIdsJson = itemIdsJson,
            slotsJson = slotsJson,
            previewImagePath = previewPath
        )
        val newId = repo.saveOutfit(project)
        refreshStorageStats()
        _editingOutfitId.value = 0L
        onDone(project.copy(id = if (existingId == 0L) newId else existingId))
        emitMessage("Outfit saved locally with your customized colors")
    }

    fun generateAndSaveOutfit(
        existingId: Long = 0L,
        name: String,
        occasion: String,
        notes: String,
        selectedItems: List<FashionItemEntity>,
        onDone: (OutfitProjectEntity) -> Unit = {}
    ) = viewModelScope.launch {
        val slots = selectedItems.map { GarmentCatalogRepository.fromWardrobeItem(it) }
        val boardRes = mediaManager.composeLocalOutfitBoard(
            outfitName = name.ifBlank { "$occasion Look" },
            occasion = occasion,
            items = selectedItems,
            slots = slots
        )
        val previewPath = boardRes.getOrDefault("")
        val itemIdsJson = json.encodeToString(selectedItems.map { it.id })
        val slotsJson = json.encodeToString(slots)
        val project = OutfitProjectEntity(
            id = existingId,
            name = name.ifBlank { "$occasion Look" },
            occasion = occasion,
            notes = notes,
            itemIdsJson = itemIdsJson,
            slotsJson = slotsJson,
            previewImagePath = previewPath
        )
        val newId = repo.saveOutfit(project)
        refreshStorageStats()
        onDone(project.copy(id = if (existingId == 0L) newId else existingId))
        emitMessage("Local Outfit Preview Board generated")
    }

    fun toggleFavoriteOutfit(o: OutfitProjectEntity) = viewModelScope.launch {
        repo.saveOutfit(o.copy(isFavorite = !o.isFavorite))
    }

    fun duplicateOutfit(o: OutfitProjectEntity) = viewModelScope.launch {
        repo.saveOutfit(o.copy(id = 0L, name = "${o.name} (Copy)", createdAt = System.currentTimeMillis()))
        emitMessage("Outfit duplicated")
    }

    fun deleteOutfit(id: Long) = viewModelScope.launch { repo.deleteOutfit(id) }

    // Travel Plan
    fun refreshDestinationLiveInfo(dest: TravelDestination) {
        if (_liveTravelInfo.value.containsKey(dest.id)) return
        viewModelScope.launch {
            val info = travelService.fetchLiveDestinationInfo(dest)
            if (info != null) {
                _liveTravelInfo.value = _liveTravelInfo.value + (dest.id to info)
            }
        }
    }

    fun buildMoodTravelQuery(mood: TravelMood, withinBangladesh: Boolean, extra: String = ""): String =
        travelService.buildMoodSearchQuery(mood, withinBangladesh, extra)

    fun openMoodTravelSearch(
        mood: TravelMood,
        withinBangladesh: Boolean,
        extra: String = ""
    ): TravelSearchLaunchResult {
        if (!travelService.isNetworkOnline()) {
            emitMessage("Internet connection required for live web search — showing offline suggestions below")
        }
        val result = travelService.openMoodDestinationSearch(mood, withinBangladesh, extra)
        if (result is TravelSearchLaunchResult.NoBrowserAvailable) {
            emitMessage("No web browser app found on this device to open search")
        }
        return result
    }

    fun toggleBookmarkDestination(dest: TravelDestination) = viewModelScope.launch {
        if (dest.id in savedTravelIds.value) {
            repo.removeTravelPlace(dest.id)
            emitMessage("Removed ${dest.name} from saved places")
        } else {
            repo.saveTravelPlace(
                SavedTravelPlaceEntity(
                    destinationId = dest.id,
                    name = dest.name,
                    country = dest.country,
                    moodId = dest.moods.firstOrNull()?.id ?: TravelMood.RELAXED_PEACEFUL.id,
                    isBangladesh = dest.isBangladesh
                )
            )
            emitMessage("Saved ${dest.name} for offline viewing")
        }
    }

    fun openDestinationMap(dest: TravelDestination) {
        if (!travelService.isNetworkOnline()) {
            emitMessage("Internet connection is recommended for live map search — opening map...")
        }
        val opened = travelService.openGoogleMaps(dest)
        if (!opened) emitMessage("No map or browser app available on this device")
    }

    fun openDestinationSearch(dest: TravelDestination, extraTopic: String = "") {
        if (!travelService.isNetworkOnline()) {
            emitMessage("Connect to the internet to browse live photos and travel guides")
            return
        }
        val opened = travelService.openGoogleSearch(dest, extraTopic)
        if (!opened) emitMessage("No browser app available on this device")
    }

    // Section 2: Offline Travel Plans
    fun parsePlacesToVisit(rawJson: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(rawJson) }.getOrDefault(emptyList())

    fun encodePlacesToVisit(places: List<String>): String =
        json.encodeToString(places.map { it.trim() }.filter { it.isNotBlank() })

    fun saveTravelPlan(plan: TravelPlanEntity, onSaved: (Long) -> Unit = {}) = viewModelScope.launch {
        val id = repo.saveTravelPlan(plan)
        refreshStorageStats()
        onSaved(id)
        emitMessage("Travel plan saved offline")
    }

    fun duplicateTravelPlan(plan: TravelPlanEntity) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        repo.saveTravelPlan(
            plan.copy(
                id = 0L,
                planName = "${plan.planName} (Copy)",
                coverImagePath = "",
                createdAt = now,
                updatedAt = now
            )
        )
        emitMessage("Travel plan duplicated")
    }

    fun saveTravelPlanReminder(
        plan: TravelPlanEntity,
        title: String,
        description: String,
        request: LinkedReminderRequest
    ) = viewModelScope.launch {
        repo.saveTravelPlanReminder(plan, title, description, request)
        emitMessage(if (request.isEnabled) "Trip reminder saved" else "Trip reminder disabled")
    }

    fun deleteTravelPlan(plan: TravelPlanEntity) = viewModelScope.launch {
        if (plan.coverImagePath.isNotBlank()) {
            mediaManager.deleteLocalFile(plan.coverImagePath)
        }
        repo.deleteTravelPlan(plan.id)
        refreshStorageStats()
        emitMessage("Travel plan deleted")
    }

    // AURELIA SAFE
    fun saveTrustedContact(c: TrustedContactEntity) = viewModelScope.launch {
        if (c.id == 0L && trustedContacts.value.size >= 15) {
            emitMessage("Maximum 15 trusted contacts can be saved")
            return@launch
        }
        repo.saveContact(c)
        emitMessage("Trusted contact saved")
    }

    fun deleteTrustedContact(id: Long) = viewModelScope.launch { repo.deleteContact(id) }

    fun refreshLocation() = viewModelScope.launch {
        try {
            _lastLocation.value = safetyHelper.fetchBestAvailableLocation()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emitMessage("Could not refresh location. Check location access and try again.")
        }
    }

    fun dismissPreparedSos() {
        _preparedSos.value = null
    }

    fun reopenLastPreparedSos() {
        _preparedSos.value = _lastPreparedSosSummary.value?.copy(
            requestId = System.nanoTime(),
            autoSendOnCreate = false
        )
    }

    fun clearLastPreparedSosSummary() {
        _lastPreparedSosSummary.value = null
    }

    fun prepareAndTriggerSos(onPrepared: (String, List<String>) -> Unit = { _, _ -> }) {
        if (_isPreparingSos.value) return
        _isPreparingSos.value = true
        viewModelScope.launch {
            try {
                val snap = try {
                    safetyHelper.fetchBestAvailableLocation()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    LocationSnapshot(
                        latitude = null,
                        longitude = null,
                        accuracyMeters = null,
                        timestampMillis = System.currentTimeMillis(),
                        isLastKnownFallback = true,
                        statusNote = "Location unavailable"
                    )
                }
                _lastLocation.value = snap
                val contactsList = try {
                    repo.db.safetyDao().getContactsOnce()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    trustedContacts.value
                }

                val sanitizedPairs = contactsList.map { it to safetyHelper.sanitizePhoneNumber(it.phone) }
                val validPhones = sanitizedPairs.mapNotNull { it.second }.distinct()
                val invalidCount = sanitizedPairs.count { it.second == null }

                val msg = safetyHelper.buildSosMessage(snap, preferences.value.emergencyInfoCard)
                val payload = SosPreparedPayload(
                    message = msg,
                    validPhones = validPhones,
                    invalidPhoneCount = invalidCount,
                    locationStatus = snap.statusNote,
                    hasMapsLink = snap.mapsLink != null
                )

                try {
                    repo.logSos(
                        SosLogEntity(
                            latitude = snap.latitude,
                            longitude = snap.longitude,
                            accuracyMeters = snap.accuracyMeters,
                            messageText = msg,
                            isTestMode = false,
                            statusNote = "Prepared for SMS handoff (${snap.statusNote})"
                        )
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emitMessage("SOS is prepared, but the safety log could not be saved.")
                }
                _preparedSos.value = payload
                _lastPreparedSosSummary.value = payload
                onPrepared(msg, validPhones)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val fallbackMsg = safetyHelper.buildSosMessage(null, preferences.value.emergencyInfoCard)
                val fallbackPayload = SosPreparedPayload(
                    message = fallbackMsg,
                    validPhones = emptyList(),
                    invalidPhoneCount = 0,
                    locationStatus = "Location unavailable",
                    hasMapsLink = false
                )
                _preparedSos.value = fallbackPayload
                _lastPreparedSosSummary.value = fallbackPayload
                emitMessage("Prepared fallback SOS message without GPS coordinates")
                onPrepared(fallbackMsg, emptyList())
            } finally {
                _isPreparingSos.value = false
            }
        }
    }

    fun startSafeJourney(destination: String, durationMinutes: Int, notes: String) = viewModelScope.launch {
        repo.startSafeJourney(destination, durationMinutes, notes)
        emitMessage("Safe Journey started — check-in reminder set")
    }

    fun checkInSafeJourney(journey: SafeJourneyEntity) = viewModelScope.launch {
        repo.updateJourney(journey.copy(status = "CHECKED_IN", lastCheckInMillis = System.currentTimeMillis()))
        emitMessage("Check-in confirmed! Glad you are safe")
    }

    fun extendSafeJourney(journey: SafeJourneyEntity, extraMinutes: Int) = viewModelScope.launch {
        repo.updateJourney(journey.copy(status = "ACTIVE", expectedArrivalMillis = journey.expectedArrivalMillis + extraMinutes * 60_000L))
        emitMessage("Journey extended by $extraMinutes minutes")
    }

    fun cancelSafeJourney(journey: SafeJourneyEntity) = viewModelScope.launch {
        repo.updateJourney(journey.copy(status = "CANCELLED"))
        emitMessage("Safe Journey ended")
    }

    fun saveSafetySettings(confirm: Boolean, countdownSec: Int, shake: Boolean, infoCard: String) = viewModelScope.launch {
        prefsRepo.setSafetySettings(confirm, countdownSec, shake, infoCard)
        emitMessage("Safety preferences saved")
    }

    // Storage & Backup
    fun refreshStorageStats() = viewModelScope.launch {
        _storageStats.value = mediaManager.calculateStorageStats()
    }

    fun exportBackup(categories: Set<BackupCategory>) = viewModelScope.launch {
        backupManager.exportBackupFile(categories)
            .onSuccess { file ->
                mediaManager.shareFile(file, "application/json", "Save or Share AURELIA Backup")
                emitMessage("Backup exported (${file.name})")
            }
            .onFailure { emitMessage("Backup failed: ${it.message}") }
    }

    fun inspectBackup(uri: Uri) = viewModelScope.launch {
        backupManager.parseAndValidateBackup(uri)
            .onSuccess { _backupPreview.value = it }
            .onFailure { emitMessage(it.message ?: "Invalid backup file") }
    }

    fun confirmRestore(mergeSkipDuplicates: Boolean) = viewModelScope.launch {
        val prev = _backupPreview.value ?: return@launch
        backupManager.restoreFromPreview(prev, mergeSkipDuplicates)
            .onSuccess { count ->
                _backupPreview.value = null
                repo.rescheduleAllReminders()
                emitMessage("Restored $count records safely")
            }
            .onFailure { emitMessage("Restore error: ${it.message}") }
    }

    fun clearBackupPreview() {
        _backupPreview.value = null
    }

    fun clearCategoryData(category: String) = viewModelScope.launch {
        repo.clearCategoryData(category)
        refreshStorageStats()
        emitMessage("Cleared $category local records")
    }

    // Media helpers
    fun importMediaAttachments(uris: List<Uri>, existingJson: String, onUpdated: (String) -> Unit) = viewModelScope.launch {
        val current = parseMediaRefs(existingJson).toMutableList()
        uris.forEach { uri ->
            mediaManager.importUri(uri).onSuccess { res ->
                current.add(MediaAttachmentRef(res.localPath, res.displayName, res.mimeType))
            }
        }
        refreshStorageStats()
        onUpdated(json.encodeToString(current))
    }

    fun parseMediaRefs(rawJson: String): List<MediaAttachmentRef> =
        runCatching { json.decodeFromString<List<MediaAttachmentRef>>(rawJson) }.getOrDefault(emptyList())

    fun sharePath(path: String, mimeType: String, title: String) {
        val f = File(path)
        if (f.exists()) mediaManager.shareFile(f, mimeType, title)
    }

    override fun onCleared() {
        super.onCleared()
        mediaManager.stopAudio()
        recordingTimerJob?.cancel()
    }
}
