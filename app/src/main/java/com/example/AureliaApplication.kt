package com.example

import android.app.Application
import com.example.data.local.AureliaDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.AureliaRepository
import com.example.service.BackupManager
import com.example.service.MediaManager
import com.example.service.ReminderEngine
import com.example.service.SafetyLocationHelper
import com.example.service.TravelResearchService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AureliaAppContainer(application: Application) {
    val database: AureliaDatabase by lazy { AureliaDatabase.getInstance(application) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(application) }
    val reminderEngine: ReminderEngine by lazy { ReminderEngine(application, preferencesRepository) }
    val repository: AureliaRepository by lazy { AureliaRepository(database, reminderEngine) }
    val mediaManager: MediaManager by lazy { MediaManager(application) }
    val backupManager: BackupManager by lazy { BackupManager(application, database) }
    val safetyHelper: SafetyLocationHelper by lazy { SafetyLocationHelper(application) }
    val travelResearchService: TravelResearchService by lazy { TravelResearchService(application) }
}

class AureliaApplication : Application() {
    lateinit var container: AureliaAppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AureliaAppContainer(this)
        container.reminderEngine.ensureNotificationChannels()
        appScope.launch {
            container.repository.ensureDefaultsInitialized()
            container.repository.rescheduleAllReminders()
        }
    }
}
