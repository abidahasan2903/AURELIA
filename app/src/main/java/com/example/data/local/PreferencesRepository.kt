package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppLanguage
import com.example.ui.theme.AureliaAppTheme
import com.example.ui.theme.DarkAppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aureliaDataStore: DataStore<Preferences> by preferencesDataStore(name = "aurelia_prefs")

data class AureliaPreferences(
    val theme: AureliaAppTheme = AureliaAppTheme.BLURRY_MAGENTA,
    val darkMode: DarkAppearanceMode = DarkAppearanceMode.LIGHT,
    val language: AppLanguage = AppLanguage.EN,
    val currencyCode: String = "BDT",
    val use24HourTime: Boolean = false,
    val dateFormatPattern: String = "dd MMM yyyy",
    val firstDaySunday: Boolean = true,
    val defaultCalendarView: String = "MONTH", // MONTH, WEEK, DAY, LIST
    val calendarDecorStyle: String = "BLUSH_FLORAL", // BLUSH_FLORAL, ROSE_FAIRYTALE, POWDER_PEARL, MINIMAL_PINK
    val calendarStickersEnabled: Boolean = true,
    val appStickersEnabled: Boolean = true,
    val defaultSnoozeMinutes: Int = 10,
    val notificationsEnabled: Boolean = true,
    val masterRemindersEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val customSoundUri: String = "",
    val customSoundName: String = "",
    val notificationPreview: Boolean = true,
    val showWelcomeBanner: Boolean = false,
    val showDashboardTasks: Boolean = true,
    val showDashboardReminders: Boolean = true,
    val showDashboardWellness: Boolean = true,
    val showDashboardMemories: Boolean = true,
    val sosCountdownSeconds: Int = 5,
    val sosConfirmEnabled: Boolean = true,
    val shakeToSosEnabled: Boolean = false,
    val emergencyInfoCard: String = "",
    val recentGarmentColors: List<Long> = listOf(0xFFF4B6C2, 0xFF9C6ADE, 0xFF3E6B9C, 0xFF2E7D6B, 0xFF1F242D, 0xFFF7E7CE)
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val USE_24H = booleanPreferencesKey("use_24h")
        val DATE_PATTERN = stringPreferencesKey("date_pattern")
        val FIRST_DAY_SUNDAY = booleanPreferencesKey("first_day_sunday")
        val DEFAULT_CALENDAR_VIEW = stringPreferencesKey("default_calendar_view")
        val CALENDAR_DECOR_STYLE = stringPreferencesKey("calendar_decor_style")
        val CALENDAR_STICKERS = booleanPreferencesKey("calendar_stickers")
        val APP_STICKERS = booleanPreferencesKey("app_stickers")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_min")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MASTER_REMINDERS = booleanPreferencesKey("master_reminders")
        val VIBRATION = booleanPreferencesKey("vibration")
        val CUSTOM_SOUND_URI = stringPreferencesKey("custom_sound_uri")
        val CUSTOM_SOUND_NAME = stringPreferencesKey("custom_sound_name")
        val NOTIFICATION_PREVIEW = booleanPreferencesKey("notification_preview")
        val SHOW_WELCOME_BANNER = booleanPreferencesKey("show_welcome_banner")
        val SHOW_DASH_TASKS = booleanPreferencesKey("show_dash_tasks")
        val SHOW_DASH_REMINDERS = booleanPreferencesKey("show_dash_reminders")
        val SHOW_DASH_WELLNESS = booleanPreferencesKey("show_dash_wellness")
        val SHOW_DASH_MEMORIES = booleanPreferencesKey("show_dash_memories")
        val SOS_COUNTDOWN_SEC = intPreferencesKey("sos_countdown_sec")
        val SOS_CONFIRM = booleanPreferencesKey("sos_confirm")
        val SHAKE_SOS = booleanPreferencesKey("shake_sos")
        val EMERGENCY_INFO = stringPreferencesKey("emergency_info")
        val RECENT_GARMENT_COLORS = stringPreferencesKey("recent_garment_colors")
    }

    val preferencesFlow: Flow<AureliaPreferences> = context.aureliaDataStore.data.map { p ->
        val parsedColors = p[Keys.RECENT_GARMENT_COLORS]
            ?.split(",")
            ?.mapNotNull { it.trim().toLongOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(0xFFF4B6C2, 0xFF9C6ADE, 0xFF3E6B9C, 0xFF2E7D6B, 0xFF1F242D, 0xFFF7E7CE)
        AureliaPreferences(
            theme = AureliaAppTheme.entries.find { it.id == p[Keys.THEME] } ?: AureliaAppTheme.BLURRY_MAGENTA,
            darkMode = DarkAppearanceMode.entries.find { it.id == p[Keys.DARK_MODE] } ?: DarkAppearanceMode.LIGHT,
            language = AppLanguage.entries.find { it.code == p[Keys.LANGUAGE] } ?: AppLanguage.EN,
            currencyCode = p[Keys.CURRENCY] ?: "BDT",
            use24HourTime = p[Keys.USE_24H] ?: false,
            dateFormatPattern = p[Keys.DATE_PATTERN] ?: "dd MMM yyyy",
            firstDaySunday = p[Keys.FIRST_DAY_SUNDAY] ?: true,
            defaultCalendarView = p[Keys.DEFAULT_CALENDAR_VIEW] ?: "MONTH",
            calendarDecorStyle = p[Keys.CALENDAR_DECOR_STYLE] ?: "BLUSH_FLORAL",
            calendarStickersEnabled = p[Keys.CALENDAR_STICKERS] ?: true,
            appStickersEnabled = p[Keys.APP_STICKERS] ?: true,
            defaultSnoozeMinutes = p[Keys.DEFAULT_SNOOZE_MIN] ?: 10,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            masterRemindersEnabled = p[Keys.MASTER_REMINDERS] ?: true,
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            customSoundUri = p[Keys.CUSTOM_SOUND_URI] ?: "",
            customSoundName = p[Keys.CUSTOM_SOUND_NAME] ?: "",
            notificationPreview = p[Keys.NOTIFICATION_PREVIEW] ?: true,
            showWelcomeBanner = p[Keys.SHOW_WELCOME_BANNER] ?: false,
            showDashboardTasks = p[Keys.SHOW_DASH_TASKS] ?: true,
            showDashboardReminders = p[Keys.SHOW_DASH_REMINDERS] ?: true,
            showDashboardWellness = p[Keys.SHOW_DASH_WELLNESS] ?: true,
            showDashboardMemories = p[Keys.SHOW_DASH_MEMORIES] ?: true,
            sosCountdownSeconds = p[Keys.SOS_COUNTDOWN_SEC] ?: 5,
            sosConfirmEnabled = p[Keys.SOS_CONFIRM] ?: true,
            shakeToSosEnabled = p[Keys.SHAKE_SOS] ?: false,
            emergencyInfoCard = p[Keys.EMERGENCY_INFO] ?: "",
            recentGarmentColors = parsedColors
        )
    }

    suspend fun setTheme(theme: AureliaAppTheme) {
        context.aureliaDataStore.edit { it[Keys.THEME] = theme.id }
    }

    suspend fun setDarkMode(mode: DarkAppearanceMode) {
        context.aureliaDataStore.edit { it[Keys.DARK_MODE] = mode.id }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.aureliaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setCurrency(code: String) {
        context.aureliaDataStore.edit { it[Keys.CURRENCY] = code }
    }

    suspend fun setUse24Hour(use24h: Boolean) {
        context.aureliaDataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun setDatePattern(pattern: String) {
        context.aureliaDataStore.edit { it[Keys.DATE_PATTERN] = pattern }
    }

    suspend fun setFirstDaySunday(sunday: Boolean) {
        context.aureliaDataStore.edit { it[Keys.FIRST_DAY_SUNDAY] = sunday }
    }

    suspend fun setDefaultCalendarView(view: String) {
        context.aureliaDataStore.edit { it[Keys.DEFAULT_CALENDAR_VIEW] = view }
    }

    suspend fun setCalendarDecorStyle(style: String) {
        context.aureliaDataStore.edit { it[Keys.CALENDAR_DECOR_STYLE] = style }
    }

    suspend fun setCalendarStickersEnabled(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.CALENDAR_STICKERS] = enabled }
    }

    suspend fun setAppStickersEnabled(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.APP_STICKERS] = enabled }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.aureliaDataStore.edit { it[Keys.DEFAULT_SNOOZE_MIN] = minutes }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setMasterReminders(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.MASTER_REMINDERS] = enabled }
    }

    suspend fun setVibration(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setCustomSound(uri: String, name: String) {
        context.aureliaDataStore.edit {
            it[Keys.CUSTOM_SOUND_URI] = uri
            it[Keys.CUSTOM_SOUND_NAME] = name
        }
    }

    suspend fun setNotificationPreview(enabled: Boolean) {
        context.aureliaDataStore.edit { it[Keys.NOTIFICATION_PREVIEW] = enabled }
    }

    suspend fun setShowWelcomeBanner(show: Boolean) {
        context.aureliaDataStore.edit { it[Keys.SHOW_WELCOME_BANNER] = show }
    }

    suspend fun setDashboardWidgets(
        tasks: Boolean,
        reminders: Boolean,
        wellness: Boolean,
        memories: Boolean
    ) {
        context.aureliaDataStore.edit {
            it[Keys.SHOW_DASH_TASKS] = tasks
            it[Keys.SHOW_DASH_REMINDERS] = reminders
            it[Keys.SHOW_DASH_WELLNESS] = wellness
            it[Keys.SHOW_DASH_MEMORIES] = memories
        }
    }

    suspend fun setSafetySettings(
        confirmEnabled: Boolean,
        countdownSec: Int,
        shakeToSos: Boolean,
        emergencyInfo: String
    ) {
        context.aureliaDataStore.edit {
            it[Keys.SOS_CONFIRM] = confirmEnabled
            it[Keys.SOS_COUNTDOWN_SEC] = countdownSec
            it[Keys.SHAKE_SOS] = shakeToSos
            it[Keys.EMERGENCY_INFO] = emergencyInfo
        }
    }

    suspend fun addRecentGarmentColor(colorHex: Long) {
        context.aureliaDataStore.edit { p ->
            val current = p[Keys.RECENT_GARMENT_COLORS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.toMutableList()
                ?: mutableListOf(0xFFF4B6C2, 0xFF9C6ADE, 0xFF3E6B9C, 0xFF2E7D6B, 0xFF1F242D, 0xFFF7E7CE)
            current.removeAll { it == colorHex }
            current.add(0, colorHex)
            p[Keys.RECENT_GARMENT_COLORS] = current.take(12).joinToString(",")
        }
    }
}
