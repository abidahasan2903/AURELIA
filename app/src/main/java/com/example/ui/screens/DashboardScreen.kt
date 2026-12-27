package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.core.MoneyUtils
import com.example.data.local.*
import com.example.data.repository.LinkedReminderRequest
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaDatePickerModal
import com.example.ui.components.AureliaEmptyState
import com.example.ui.components.AureliaTimePickerModal
import com.example.ui.components.ReminderConfigState
import com.example.ui.components.SectionHeader
import com.example.ui.components.UnifiedReminderEditorDialog
import com.example.ui.components.UnifiedReminderSection
import com.example.ui.navigation.*
import com.example.ui.theme.AureliaFeatureIcon
import com.example.ui.theme.AureliaLogoAvatar
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.AureliaStickerArt
import com.example.ui.theme.FeatureIconType
import com.example.ui.theme.LocalAppStickersEnabled
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File
import java.math.BigDecimal

private data class MainFeatureModule(
    val id: String,
    val title: String,
    val iconType: FeatureIconType,
    val route: Any,
    val badgeCount: Int = 0
)

private sealed interface UpcomingDashboardItem {
    val sortMillis: Long
    val title: String
    val subtitleDate: String
    val subtitleTime: String
    val priority: String
    val isCompleted: Boolean
    val isOverdue: Boolean

    data class TaskItem(
        val task: TaskEntity,
        override val sortMillis: Long,
        override val title: String,
        override val subtitleDate: String,
        override val subtitleTime: String,
        override val priority: String,
        override val isCompleted: Boolean,
        override val isOverdue: Boolean
    ) : UpcomingDashboardItem

    data class ReminderItem(
        val reminder: ReminderEntity,
        override val sortMillis: Long,
        override val title: String,
        override val subtitleDate: String,
        override val subtitleTime: String,
        override val priority: String,
        override val isCompleted: Boolean,
        override val isOverdue: Boolean
    ) : UpcomingDashboardItem
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    vm: AureliaViewModel,
    onNavigate: (Any) -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val stickersEnabled = LocalAppStickersEnabled.current
    val prefs by vm.preferences.collectAsState()
    val profile by vm.profile.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val events by vm.calendarEvents.collectAsState()

    val isBangla = prefs.language.code == "bn"
    val now = System.currentTimeMillis()

    val greetingPrefix = when (DateUtils.greetingKey()) {
        "morning" -> s.goodMorning
        "afternoon" -> s.goodAfternoon
        "evening" -> s.goodEvening
        else -> s.goodNight
    }

    val userName = remember(profile?.displayName) {
        val raw = profile?.displayName?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("AURELIA", ignoreCase = true) || raw == "Aurelia Friend") "" else raw
    }

    val personalizedGreeting = if (userName.isNotBlank()) {
        "$greetingPrefix, $userName"
    } else {
        greetingPrefix
    }

    val pendingTaskCount = remember(tasks) { tasks.count { it.status == "PENDING" } }
    val activeReminderCount = remember(reminders) {
        reminders.count { it.isEnabled && (it.status == "UPCOMING" || it.status == "SNOOZED") }
    }

    val upcomingItems = remember(tasks, reminders, prefs.use24HourTime, isBangla, now) {
        val taskRows = tasks
            .filter { it.status == "PENDING" }
            .map { t ->
                UpcomingDashboardItem.TaskItem(
                    task = t,
                    sortMillis = t.dueMillis,
                    title = t.title,
                    subtitleDate = DateUtils.formatDate(t.dueMillis, prefs.dateFormatPattern, isBangla),
                    subtitleTime = DateUtils.formatDate(t.dueMillis, if (prefs.use24HourTime) "HH:mm" else "hh:mm a", isBangla),
                    priority = t.priority,
                    isCompleted = t.status == "COMPLETED",
                    isOverdue = t.dueMillis < now - 60_000L
                )
            }
        val reminderRows = reminders
            .filter { it.isEnabled && (it.status == "UPCOMING" || it.status == "SNOOZED" || it.status == "MISSED") }
            .map { r ->
                UpcomingDashboardItem.ReminderItem(
                    reminder = r,
                    sortMillis = r.triggerAtMillis,
                    title = r.title,
                    subtitleDate = DateUtils.formatDate(r.triggerAtMillis, prefs.dateFormatPattern, isBangla),
                    subtitleTime = DateUtils.formatDate(r.triggerAtMillis, if (prefs.use24HourTime) "HH:mm" else "hh:mm a", isBangla),
                    priority = r.priority,
                    isCompleted = r.status == "COMPLETED",
                    isOverdue = r.status == "MISSED" || r.triggerAtMillis < now - 60_000L
                )
            }
        (taskRows + reminderRows)
            .sortedWith(
                compareByDescending<UpcomingDashboardItem> { it.isOverdue }
                    .thenByDescending { it.priority == "HIGH" }
                    .thenBy { it.sortMillis }
            )
            .take(8)
    }

    var selectedUpcomingItem by remember { mutableStateOf<UpcomingDashboardItem?>(null) }
    var showQuickTaskDialog by remember { mutableStateOf(false) }
    var showQuickEventDialog by remember { mutableStateOf(false) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }
    var showQuickReminderDialog by remember { mutableStateOf(false) }

    val mainModules = listOf(
        MainFeatureModule("style", s.styleStudio, FeatureIconType.STYLE, StyleStudioRoute),
        MainFeatureModule("travel", s.travelSuggestions, FeatureIconType.TRAVEL, TravelRoute),
        MainFeatureModule("health", s.healthCare, FeatureIconType.HEALTH, HealthCareRoute),
        MainFeatureModule("exercise", s.exercise, FeatureIconType.EXERCISE, ExerciseRoute),
        MainFeatureModule("nutrition", s.nutrition, FeatureIconType.NUTRITION, NutritionRoute),
        MainFeatureModule("wallet", s.wallet, FeatureIconType.WALLET, WalletRoute),
        MainFeatureModule("memory", s.memory, FeatureIconType.MEMORY, MemoryRoute),
        MainFeatureModule("space", s.personalSpace, FeatureIconType.SPACE, PersonalSpaceRoute),
        MainFeatureModule("calendar", s.calendar, FeatureIconType.CALENDAR, CalendarRoute, events.size),
        MainFeatureModule("tasks", s.tasks, FeatureIconType.TASKS, TasksRoute, pendingTaskCount)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 720.dp -> 4
            maxWidth >= 520.dp -> 3
            else -> 2
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // 1. PERSONALIZED GREETING + HEADER ACTIONS (Profile & Settings)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AureliaLogoAvatar(size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = personalizedGreeting,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("dashboard_greeting")
                    )
                    Text(
                        text = DateUtils.formatDate(now, "EEEE, dd MMMM yyyy", isBangla),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onNavigate(ProfileRoute) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_profile_btn")
                ) {
                    val photo = profile?.photoUri.orEmpty()
                    if (photo.isNotBlank() && File(photo).exists()) {
                        AsyncImage(
                            model = File(photo),
                            contentDescription = s.profile,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = s.profile,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { onNavigate(SettingsRoute) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dashboard_settings_btn")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = s.settings,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // 2. AURELIA APP NAME & OFFICIAL TAGLINE (No account/auth messages, no dismissible welcome banner)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = palette.signaturePinkSurface),
                border = BorderStroke(1.dp, palette.signaturePinkBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.signaturePinkAccent,
                            modifier = Modifier.testTag("dashboard_app_name")
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("dashboard_tagline")
                        )
                    }
                    if (stickersEnabled) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, palette.signaturePinkBorder),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                AureliaStickerArt(
                                    sticker = AureliaSticker.PRINCESS,
                                    size = 58.dp,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. MAIN FEATURES (Medium-sized responsive grid with unique icons & zero text clipping)
        item {
            SectionHeader(title = s.allModules)
        }
        mainModules.chunked(columns).forEachIndexed { rowIndex, rowItems ->
            item(key = "module_row_$rowIndex") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { mod ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(126.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onNavigate(mod.route) }
                                .testTag("module_${mod.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(50.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AureliaFeatureIcon(type = mod.iconType)
                                    if (mod.badgeCount > 0) {
                                        Badge(
                                            containerColor = palette.signaturePinkAccent,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Text("${mod.badgeCount}")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mod.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. QUICK ACCESS (Compact, non-clipping shortcuts immediately below Main Features)
        item {
            SectionHeader(title = s.quickActions)
            AureliaCard(
                modifier = Modifier.testTag("dashboard_quick_access"),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showQuickTaskDialog = true },
                        modifier = Modifier.testTag("quick_add_task")
                    ) {
                        Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addTask, softWrap = false)
                    }
                    FilledTonalButton(
                        onClick = { showQuickEventDialog = true },
                        modifier = Modifier.testTag("quick_add_event")
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addEvent, softWrap = false)
                    }
                    FilledTonalButton(
                        onClick = { showQuickExpenseDialog = true },
                        modifier = Modifier.testTag("quick_add_expense")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addExpense, softWrap = false)
                    }
                    FilledTonalButton(
                        onClick = { showQuickReminderDialog = true },
                        modifier = Modifier.testTag("quick_add_reminder")
                    ) {
                        Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addReminder, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            vm.addWater(250)
                            vm.emitMessage("+250 ml hydration logged")
                        },
                        modifier = Modifier.testTag("quick_add_water")
                    ) {
                        Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addWaterCup, softWrap = false)
                    }
                }
            }
        }

        // 5. UPCOMING TASKS AND REMINDERS (Chronological, highlighted high/overdue, clickable details, sticker empty state)
        item {
            SectionHeader(
                title = s.upcomingTasksAndReminders,
                actionLabel = s.all,
                onAction = { onNavigate(TasksRoute) }
            )
            if (upcomingItems.isEmpty()) {
                AureliaEmptyState(
                    title = s.noDataTitle,
                    description = "Your upcoming tasks and scheduled reminders appear here chronologically.",
                    sticker = AureliaSticker.ROSE,
                    actionLabel = s.addTask,
                    onAction = { showQuickTaskDialog = true }
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("dashboard_upcoming_list")
                ) {
                    upcomingItems.forEach { item ->
                        val isHigh = item.priority == "HIGH"
                        val borderColor = when {
                            item.isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                            isHigh -> palette.signaturePinkAccent
                            else -> palette.cardBorder
                        }
                        val cardBg = when {
                            item.isOverdue -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                            isHigh -> palette.signaturePinkSurface.copy(alpha = 0.72f)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        AureliaCard(
                            onClick = { selectedUpcomingItem = item },
                            containerColor = cardBg,
                            borderColor = borderColor
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isCompleted,
                                    onCheckedChange = {
                                        when (item) {
                                            is UpcomingDashboardItem.TaskItem -> vm.toggleTaskComplete(item.task)
                                            is UpcomingDashboardItem.ReminderItem -> vm.completeReminder(item.reminder)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${item.subtitleDate} • ${item.subtitleTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            item.isOverdue -> MaterialTheme.colorScheme.error
                                            isHigh -> palette.signaturePinkAccent
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = if (item.isOverdue) s.overdue else item.priority,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isOverdue || isHigh) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = if (item is UpcomingDashboardItem.TaskItem) "Task" else "Reminder",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // Upcoming item detail dialog
    selectedUpcomingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedUpcomingItem = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Date: ${item.subtitleDate}", style = MaterialTheme.typography.bodyMedium)
                    Text("Time: ${item.subtitleTime}", style = MaterialTheme.typography.bodyMedium)
                    Text("Priority: ${item.priority}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (item.isOverdue) "Status: Overdue" else if (item.isCompleted) "Status: Completed" else "Status: Upcoming",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    when (item) {
                        is UpcomingDashboardItem.TaskItem -> {
                            if (item.task.description.isNotBlank()) {
                                Text(item.task.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UpcomingDashboardItem.ReminderItem -> {
                            if (item.reminder.description.isNotBlank()) {
                                Text(item.reminder.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (item) {
                        is UpcomingDashboardItem.TaskItem -> {
                            selectedUpcomingItem = null
                            onNavigate(TasksRoute)
                        }
                        is UpcomingDashboardItem.ReminderItem -> {
                            selectedUpcomingItem = null
                            onNavigate(SettingsRoute)
                        }
                    }
                }) {
                    Text(if (item is UpcomingDashboardItem.TaskItem) s.tasks else s.settings)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    when (item) {
                        is UpcomingDashboardItem.TaskItem -> vm.toggleTaskComplete(item.task)
                        is UpcomingDashboardItem.ReminderItem -> vm.completeReminder(item.reminder)
                    }
                    selectedUpcomingItem = null
                }) { Text(s.markCompleted) }
            }
        )
    }

    // Quick Add Task Dialog
    if (showQuickTaskDialog) {
        var title by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("MEDIUM") }
        var dueMillis by remember { mutableStateOf(LinkedReminderRequest.defaultNextHourMillis()) }
        var reminderState by remember {
            mutableStateOf(
                ReminderConfigState(
                    isEnabled = true,
                    triggerAtMillis = LinkedReminderRequest.defaultNextHourMillis(),
                    priority = "MEDIUM"
                )
            )
        }
        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }
        val cal = remember(dueMillis) { java.util.Calendar.getInstance().apply { timeInMillis = dueMillis } }
        AlertDialog(
            onDismissRequest = { showQuickTaskDialog = false },
            title = { Text(s.addTask) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Task Title*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_task_title_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                            Text(DateUtils.formatDate(dueMillis, prefs.dateFormatPattern, isBangla), maxLines = 1)
                        }
                        OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                            Text(DateUtils.formatTime(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE), prefs.use24HourTime), maxLines = 1)
                        }
                    }
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        allowYearlyRepeat = true,
                        testTagPrefix = "quick_task_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Select a future date & time or disable the reminder"
                        return@Button
                    }
                    vm.saveTask(
                        TaskEntity(
                            title = title.trim(),
                            priority = priority,
                            dueMillis = dueMillis
                        ),
                        reminderState.toRequest()
                    )
                    showQuickTaskDialog = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQuickTaskDialog = false
                    onNavigate(TasksRoute)
                }) { Text("Full Editor") }
            }
        )
        if (showDatePicker) {
            AureliaDatePickerModal(
                initialMillis = dueMillis,
                onDateSelected = { dueMillis = it; err = null },
                onDismiss = { showDatePicker = false }
            )
        }
        if (showTimePicker) {
            AureliaTimePickerModal(
                initialHour = cal.get(java.util.Calendar.HOUR_OF_DAY),
                initialMinute = cal.get(java.util.Calendar.MINUTE),
                is24Hour = prefs.use24HourTime,
                onTimeSelected = { h, m ->
                    dueMillis = DateUtils.combineDayAndTime(dueMillis, h, m)
                    err = null
                },
                onDismiss = { showTimePicker = false }
            )
        }
    }

    // Quick Add Calendar Event Dialog
    if (showQuickEventDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Personal") }
        var dateMillis by remember { mutableStateOf(DateUtils.startOfDay(System.currentTimeMillis())) }
        var showEventDatePicker by remember { mutableStateOf(false) }
        var reminderState by remember {
            mutableStateOf(
                ReminderConfigState(
                    isEnabled = true,
                    triggerAtMillis = LinkedReminderRequest.defaultNextHourMillis(),
                    priority = "MEDIUM"
                )
            )
        }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showQuickEventDialog = false },
            title = { Text(s.addEvent) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Event Title*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(onClick = { showEventDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Event Date: ${DateUtils.formatDate(dateMillis, prefs.dateFormatPattern, isBangla)}")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Personal", "Birthday", "Appointment", "Special Event").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        allowYearlyRepeat = true,
                        testTagPrefix = "quick_event_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Select a future reminder date & time or disable the reminder"
                        return@Button
                    }
                    vm.saveCalendarEvent(
                        CalendarEventEntity(
                            title = title.trim(),
                            dateMillis = dateMillis,
                            category = category,
                            isYearlyRecurring = category == "Birthday"
                        ),
                        reminderState.toRequest()
                    )
                    showQuickEventDialog = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQuickEventDialog = false
                    onNavigate(CalendarRoute)
                }) { Text("Open Calendar") }
            }
        )
        if (showEventDatePicker) {
            AureliaDatePickerModal(
                initialMillis = dateMillis,
                onDateSelected = { dateMillis = DateUtils.startOfDay(it); err = null },
                onDismiss = { showEventDatePicker = false }
            )
        }
    }

    // Quick Add Expense Dialog
    if (showQuickExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Shopping") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showQuickExpenseDialog = false },
            title = { Text(s.addExpense) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Expense Title*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it; err = null },
                        label = { Text("Amount (${prefs.currencyCode})*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Food", "Shopping", "Transport", "Health", "Other").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = MoneyUtils.parseOrNull(amount)
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (parsed == null || parsed <= BigDecimal.ZERO) { err = s.validationInvalidNumber; return@Button }
                    vm.saveTransaction(
                        WalletTransactionEntity(
                            title = title.trim(),
                            amountString = parsed.toPlainString(),
                            isIncome = false,
                            category = category,
                            dateMillis = System.currentTimeMillis()
                        ),
                        null
                    )
                    showQuickExpenseDialog = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQuickExpenseDialog = false
                    onNavigate(WalletRoute)
                }) { Text(s.wallet) }
            }
        )
    }

    // Quick Add Reminder Dialog (Unified Reminder Configuration)
    if (showQuickReminderDialog) {
        UnifiedReminderEditorDialog(
            dialogTitle = s.addReminder,
            sourceModule = "CUSTOM",
            use24Hour = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onSave = { title, desc, cfg ->
                vm.saveReminder(
                    ReminderEntity(
                        title = title,
                        description = desc.ifBlank { "Quick Reminder" },
                        triggerAtMillis = cfg.triggerAtMillis,
                        priority = cfg.priority,
                        repeatRule = cfg.repeatRule,
                        isEnabled = cfg.isEnabled,
                        sourceModule = "CUSTOM"
                    )
                )
                showQuickReminderDialog = false
            },
            onDismiss = { showQuickReminderDialog = false }
        )
    }
}
