package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.AureliaDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

object ReminderConstants {
    const val CHANNEL_DEFAULT_VIB = "aurelia_reminders_def_vib"
    const val CHANNEL_DEFAULT_SILENT = "aurelia_reminders_def_novib"
    const val CHANNEL_CUSTOM_PREFIX = "aurelia_reminders_custom_"
    const val CHANNEL_SAFETY = "aurelia_safety_alerts"

    const val ACTION_TRIGGER = "com.example.AURELIA_REMINDER_TRIGGER"
    const val ACTION_COMPLETE = "com.example.AURELIA_REMINDER_COMPLETE"
    const val ACTION_SNOOZE = "com.example.AURELIA_REMINDER_SNOOZE"
    const val ACTION_DISMISS = "com.example.AURELIA_REMINDER_DISMISS"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
}

class ReminderEngine(
    private val context: Context,
    private val prefsRepo: PreferencesRepository
) {
    fun ensureNotificationChannels(customSoundUri: String = "", vibrationEnabled: Boolean = true) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val defaultAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val defaultChannelId = defaultChannelId(vibrationEnabled)
        if (nm.getNotificationChannel(defaultChannelId) == null) {
            val defaultChannel = NotificationChannel(
                defaultChannelId,
                if (vibrationEnabled) "AURELIA Reminders" else "AURELIA Reminders (Quiet Vibration Off)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Personal wellness, calendar, task, nutrition, and finance reminders"
                enableVibration(vibrationEnabled)
                if (!vibrationEnabled) vibrationPattern = longArrayOf(0L)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), defaultAttr)
            }
            nm.createNotificationChannel(defaultChannel)
        }

        val safetyChannel = NotificationChannel(
            ReminderConstants.CHANNEL_SAFETY,
            "AURELIA SAFE Check-Ins",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Safe Journey check-in alerts"
            enableVibration(true)
        }
        nm.createNotificationChannel(safetyChannel)

        if (customSoundUri.isNotBlank()) {
            val channelId = customChannelId(customSoundUri, vibrationEnabled)
            if (nm.getNotificationChannel(channelId) == null) {
                val uri = runCatching { Uri.parse(customSoundUri) }.getOrNull()
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val customChannel = NotificationChannel(
                    channelId,
                    "AURELIA Custom Sound Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Reminders using your custom chosen audio"
                    enableVibration(vibrationEnabled)
                    if (!vibrationEnabled) vibrationPattern = longArrayOf(0L)
                    setSound(uri, defaultAttr)
                }
                nm.createNotificationChannel(customChannel)
            }
        }
    }

    fun defaultChannelId(vibrationEnabled: Boolean): String =
        if (vibrationEnabled) ReminderConstants.CHANNEL_DEFAULT_VIB else ReminderConstants.CHANNEL_DEFAULT_SILENT

    fun customChannelId(customSoundUri: String, vibrationEnabled: Boolean): String {
        val hash = "${customSoundUri}_$vibrationEnabled".hashCode()
        return "${ReminderConstants.CHANNEL_CUSTOM_PREFIX}$hash"
    }

    fun activeChannelId(customSoundUri: String, vibrationEnabled: Boolean): String =
        if (customSoundUri.isNotBlank()) customChannelId(customSoundUri, vibrationEnabled)
        else defaultChannelId(vibrationEnabled)

    suspend fun scheduleReminder(reminder: ReminderEntity) {
        val prefs = prefsRepo.preferencesFlow.first()
        ensureNotificationChannels(prefs.customSoundUri, prefs.vibrationEnabled)
        if (!prefs.notificationsEnabled || !prefs.masterRemindersEnabled || !reminder.isEnabled || reminder.status == "COMPLETED" || reminder.status == "DISMISSED") {
            cancelReminder(reminder.id)
            return
        }
        val now = System.currentTimeMillis()
        if (reminder.triggerAtMillis <= now - 60_000L) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderConstants.ACTION_TRIGGER
            putExtra(ReminderConstants.EXTRA_REMINDER_ID, reminder.id)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = reminder.triggerAtMillis.coerceAtLeast(now + 1000L)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelReminder(reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderConstants.ACTION_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
    }

    suspend fun rescheduleAllActive() {
        val prefs = prefsRepo.preferencesFlow.first()
        val db = AureliaDatabase.getInstance(context)
        val all = db.reminderDao().getAllOnce()
        val now = System.currentTimeMillis()
        all.forEach { r ->
            if (!prefs.notificationsEnabled || !prefs.masterRemindersEnabled) {
                cancelReminder(r.id)
            } else if (r.isEnabled && (r.status == "UPCOMING" || r.status == "SNOOZED")) {
                if (r.triggerAtMillis < now - 5 * 60_000L) {
                    db.reminderDao().update(r.copy(status = "MISSED", updatedAt = now))
                } else {
                    scheduleReminder(r)
                }
            }
        }
    }

    fun notificationPriorityFor(priority: String): Int = when (priority.uppercase()) {
        "HIGH" -> NotificationCompat.PRIORITY_HIGH
        "LOW" -> NotificationCompat.PRIORITY_LOW
        else -> NotificationCompat.PRIORITY_DEFAULT
    }

    fun normalizedPriorityLabel(priority: String): String = when (priority.uppercase()) {
        "HIGH" -> "HIGH"
        "LOW" -> "LOW"
        else -> "MEDIUM"
    }

    fun scheduleJourneyCheckIn(journeyId: Long, expectedArrivalMillis: Long) {
        runCatching {
            val delayMs = (expectedArrivalMillis - System.currentTimeMillis()).coerceAtLeast(10_000L)
            val work = OneTimeWorkRequestBuilder<JourneyCheckWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .addTag("journey_$journeyId")
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "aurelia_journey_$journeyId",
                ExistingWorkPolicy.REPLACE,
                work
            )
        }
    }

    fun cancelJourneyCheckIn(journeyId: Long) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork("aurelia_journey_$journeyId")
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() ?: false
        } else true
    }

    fun nextRepeatTrigger(currentMillis: Long, repeatRule: String): Long? {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        when {
            repeatRule == "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            repeatRule == "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            repeatRule == "MONTHLY" -> cal.add(Calendar.MONTH, 1)
            repeatRule == "YEARLY" -> cal.add(Calendar.YEAR, 1)
            repeatRule.startsWith("CUSTOM:") -> {
                val days = repeatRule.removePrefix("CUSTOM:").toIntOrNull()?.coerceIn(1, 365) ?: return null
                cal.add(Calendar.DAY_OF_YEAR, days)
            }
            else -> return null
        }
        return cal.timeInMillis
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val reminderId = intent.getLongExtra(ReminderConstants.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AureliaDatabase.getInstance(context)
                val prefsRepo = PreferencesRepository(context)
                val prefs = prefsRepo.preferencesFlow.first()
                val engine = ReminderEngine(context, prefsRepo)
                val reminder = db.reminderDao().getById(reminderId) ?: return@launch

                when (intent.action) {
                    ReminderConstants.ACTION_COMPLETE -> {
                        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
                        val nextTime = engine.nextRepeatTrigger(reminder.triggerAtMillis, reminder.repeatRule)
                        val now = System.currentTimeMillis()
                        if (nextTime != null) {
                            val updated = reminder.copy(triggerAtMillis = nextTime, status = "UPCOMING", updatedAt = now)
                            db.reminderDao().update(updated)
                            engine.scheduleReminder(updated)
                        } else {
                            db.reminderDao().update(reminder.copy(status = "COMPLETED", updatedAt = now))
                        }
                    }
                    ReminderConstants.ACTION_SNOOZE -> {
                        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
                        val now = System.currentTimeMillis()
                        val snoozeAt = now + prefs.defaultSnoozeMinutes * 60_000L
                        val updated = reminder.copy(
                            triggerAtMillis = snoozeAt,
                            status = "SNOOZED",
                            snoozeCount = reminder.snoozeCount + 1,
                            updatedAt = now
                        )
                        db.reminderDao().update(updated)
                        engine.scheduleReminder(updated)
                    }
                    ReminderConstants.ACTION_DISMISS -> {
                        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
                        db.reminderDao().update(reminder.copy(status = "DISMISSED", updatedAt = System.currentTimeMillis()))
                    }
                    else -> {
                        if (!prefs.notificationsEnabled || !prefs.masterRemindersEnabled || !reminder.isEnabled) return@launch
                        engine.ensureNotificationChannels(prefs.customSoundUri, prefs.vibrationEnabled)
                        val channelId = engine.activeChannelId(prefs.customSoundUri, prefs.vibrationEnabled)

                        val openAppIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val openPi = PendingIntent.getActivity(
                            context,
                            reminderId.toInt(),
                            openAppIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        val completePi = actionPendingIntent(context, reminderId, ReminderConstants.ACTION_COMPLETE, 1000)
                        val snoozePi = actionPendingIntent(context, reminderId, ReminderConstants.ACTION_SNOOZE, 2000)
                        val dismissPi = actionPendingIntent(context, reminderId, ReminderConstants.ACTION_DISMISS, 3000)

                        val normPriority = engine.normalizedPriorityLabel(reminder.priority)
                        val priorityTag = when (normPriority) {
                            "HIGH" -> "High Priority"
                            "LOW" -> "Low Priority"
                            else -> "Medium Priority"
                        }
                        val contentText = if (prefs.notificationPreview) {
                            val base = reminder.description.ifBlank { "${reminder.sourceModule} • AURELIA" }
                            "$priorityTag • $base"
                        } else {
                            "AURELIA reminder ($priorityTag)"
                        }

                        val notification = NotificationCompat.Builder(context, channelId)
                            .setSmallIcon(R.mipmap.ic_launcher)
                            .setContentTitle(reminder.title)
                            .setContentText(contentText)
                            .setPriority(engine.notificationPriorityFor(reminder.priority))
                            .setAutoCancel(true)
                            .setContentIntent(openPi)
                            .addAction(0, "Complete", completePi)
                            .addAction(0, "Snooze ${prefs.defaultSnoozeMinutes}m", snoozePi)
                            .addAction(0, "Dismiss", dismissPi)
                            .apply {
                                if (!prefs.vibrationEnabled) setVibrate(longArrayOf(0L))
                            }
                            .build()

                        val notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                        if (notificationsAllowed) {
                            runCatching {
                                NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun actionPendingIntent(
        context: Context,
        reminderId: Long,
        action: String,
        salt: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderConstants.EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt() + salt,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val engine = ReminderEngine(context, PreferencesRepository(context))
                engine.rescheduleAllActive()
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class JourneyCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val db = AureliaDatabase.getInstance(applicationContext)
        val active = db.safetyDao().getActiveJourney() ?: return Result.success()
        if (System.currentTimeMillis() >= active.expectedArrivalMillis && active.status == "ACTIVE") {
            db.safetyDao().updateJourney(active.copy(status = "MISSED_CHECKIN"))
            val engine = ReminderEngine(applicationContext, PreferencesRepository(applicationContext))
            engine.ensureNotificationChannels()
            val openAppIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                applicationContext,
                9901,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(applicationContext, ReminderConstants.CHANNEL_SAFETY)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("AURELIA SAFE Check-In Needed")
                .setContentText("Your expected arrival at ${active.destination} has passed. Tap to confirm you are safe.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build()
            val notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            if (notificationsAllowed) {
                runCatching { NotificationManagerCompat.from(applicationContext).notify(9901, notification) }
            }
        }
        return Result.success()
    }
}
