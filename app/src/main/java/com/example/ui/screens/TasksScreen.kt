package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.local.ReminderEntity
import com.example.data.local.SubtaskItem
import com.example.data.local.TaskEntity
import com.example.data.repository.LinkedReminderRequest
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaDatePickerModal
import com.example.ui.components.AureliaEmptyState
import com.example.ui.components.AureliaTimePickerModal
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DecorativeStickerBanner
import com.example.ui.components.ReminderConfigState
import com.example.ui.components.ReminderPriorityBadge
import com.example.ui.components.UnifiedReminderSection
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.util.Calendar
import java.util.UUID

private val taskCategories = listOf(
    "Personal", "Health", "Exercise", "Nutrition", "Study", "Work", "Shopping", "Travel", "Other"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    vm: AureliaViewModel,
    onBack: (() -> Unit)? = null
) {
    val s = LocalAureliaStrings.current
    val prefs by vm.preferences.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var statusFilter by remember { mutableStateOf("PENDING") } // PENDING, COMPLETED, OVERDUE, ALL
    var categoryFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var deleteConfirmTask by remember { mutableStateOf<TaskEntity?>(null) }

    val now = System.currentTimeMillis()
    val todayKey = DateUtils.todayKey()
    val todayTasks = remember(tasks) { tasks.filter { DateUtils.dayKeyFromMillis(it.dueMillis) == todayKey } }
    val todayCompletionPct = if (todayTasks.isEmpty()) 0f else {
        todayTasks.count { it.status == "COMPLETED" }.toFloat() / todayTasks.size
    }

    val filtered = remember(tasks, statusFilter, categoryFilter, searchQuery, now) {
        tasks.filter { t ->
            val isOverdue = t.status == "PENDING" && t.dueMillis < now - 60_000L
            val statusOk = when (statusFilter) {
                "PENDING" -> t.status == "PENDING"
                "COMPLETED" -> t.status == "COMPLETED"
                "OVERDUE" -> isOverdue
                else -> true
            }
            val catOk = categoryFilter == "ALL" || t.category == categoryFilter
            val searchOk = searchQuery.isBlank() || t.title.contains(searchQuery, true) || t.description.contains(searchQuery, true)
            statusOk && catOk && searchOk
        }
    }

    BackHandler(enabled = showTaskDialog || deleteConfirmTask != null) {
        when {
            deleteConfirmTask != null -> deleteConfirmTask = null
            showTaskDialog -> showTaskDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showTaskDialog = true
                },
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.addTask)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(title = s.tasks, subtitle = "${tasks.count { it.status == "PENDING" }} pending", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    DecorativeStickerBanner(
                        title = s.tasks,
                        subtitle = "Stay organized with checklists, priorities & gentle reminders",
                        sticker = AureliaSticker.CUTE_GIRL
                    )
                }
                item {
                    AureliaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Today's Completion", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(todayCompletionPct * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { todayCompletionPct },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Completed: ${tasks.count { it.status == "COMPLETED" }} • Pending: ${tasks.count { it.status == "PENDING" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(s.search) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                "PENDING" to s.pending,
                                "COMPLETED" to s.completed,
                                "OVERDUE" to s.overdue,
                                "ALL" to s.all
                            )
                        ) { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = categoryFilter == "ALL",
                                onClick = { categoryFilter = "ALL" },
                                label = { Text(s.all) }
                            )
                        }
                        items(taskCategories) { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        AureliaEmptyState(
                            title = s.noDataTitle,
                            description = s.noDataDesc,
                            icon = Icons.Default.TaskAlt,
                            actionLabel = s.addTask,
                            onAction = {
                                editingTask = null
                                showTaskDialog = true
                            },
                            sticker = AureliaSticker.BOW
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { task ->
                        val isOverdue = task.status == "PENDING" && task.dueMillis < now - 60_000L
                        val subtasks = remember(task.subtasksJson) { vm.parseSubtasks(task.subtasksJson) }
                        AureliaCard {
                            Row(verticalAlignment = Alignment.Top) {
                                Checkbox(
                                    checked = task.status == "COMPLETED",
                                    onCheckedChange = { vm.toggleTaskComplete(task) },
                                    modifier = Modifier.testTag("task_check_${task.id}")
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (task.status == "COMPLETED") TextDecoration.LineThrough else null
                                    )
                                    val repeatBadge = if (task.repeatRule != "NONE") " • Repeats ${task.repeatRule.replace("CUSTOM:", "Every ")}${if (task.repeatRule.startsWith("CUSTOM:")) "d" else ""}" else ""
                                    Text(
                                        text = "${task.category} • ${task.priority} • ${DateUtils.formatDateTime(task.dueMillis, prefs.use24HourTime, isBangla)}$repeatBadge",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val linkedRem = task.reminderId?.let { rId -> reminders.find { it.id == rId } }
                                    if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                                        Spacer(Modifier.height(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "Reminder Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            ReminderPriorityBadge(linkedRem.priority)
                                        }
                                    }
                                    if (task.sourceModule.isNotBlank()) {
                                        Text(
                                            "Linked from ${task.sourceModule}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (task.description.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(task.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (subtasks.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        subtasks.forEach { st ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(
                                                    checked = st.isDone,
                                                    onCheckedChange = { checked ->
                                                        val updated = subtasks.map {
                                                            if (it.id == st.id) it.copy(isDone = checked) else it
                                                        }
                                                        vm.updateSubtasks(task, updated)
                                                    }
                                                )
                                                Text(
                                                    st.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    textDecoration = if (st.isDone) TextDecoration.LineThrough else null
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                TextButton(onClick = {
                                    vm.saveTask(task.copy(id = 0L, title = "${task.title} (Copy)", reminderId = null), false)
                                }) { Text(s.duplicate, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                TextButton(onClick = {
                                    editingTask = task
                                    showTaskDialog = true
                                }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                TextButton(onClick = { deleteConfirmTask = task }) {
                                    Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showTaskDialog) {
        val linkedReminder = editingTask?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        TaskEditorDialog(
            initial = editingTask,
            linkedReminder = linkedReminder,
            initialSubtasks = editingTask?.let { vm.parseSubtasks(it.subtasksJson) } ?: emptyList(),
            use24Hour = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onDismiss = { showTaskDialog = false },
            onSave = { task, reminderRequest ->
                vm.saveTask(task, reminderRequest)
                showTaskDialog = false
            }
        )
    }

    deleteConfirmTask?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Task?",
            message = "Delete \"${target.title}\"? Any linked scheduled reminder will also be cancelled.",
            onConfirm = {
                vm.deleteTask(target)
                deleteConfirmTask = null
            },
            onDismiss = { deleteConfirmTask = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    initial: TaskEntity?,
    linkedReminder: ReminderEntity?,
    initialSubtasks: List<SubtaskItem>,
    use24Hour: Boolean,
    dateFormatPattern: String,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (TaskEntity, LinkedReminderRequest) -> Unit
) {
    val s = LocalAureliaStrings.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var priority by remember { mutableStateOf(initial?.priority ?: "MEDIUM") }

    val initialRule = initial?.repeatRule ?: "NONE"
    var repeatMode by remember {
        mutableStateOf(if (initialRule.startsWith("CUSTOM:")) "CUSTOM" else initialRule)
    }
    var customDays by remember {
        mutableStateOf(initialRule.removePrefix("CUSTOM:").takeIf { initialRule.startsWith("CUSTOM:") } ?: "3")
    }

    var dueMillis by remember { mutableStateOf(initial?.dueMillis ?: (System.currentTimeMillis() + 3600_000L)) }
    var reminderState by remember(initial, linkedReminder) {
        mutableStateOf(
            ReminderConfigState.fromEntity(
                entity = linkedReminder,
                fallbackTriggerMillis = initial?.dueMillis ?: dueMillis,
                defaultPriority = initial?.priority ?: "MEDIUM",
                defaultRepeat = if (initialRule.startsWith("CUSTOM:")) "NONE" else initialRule
            )
        )
    }
    var subtaskInput by remember { mutableStateOf("") }
    var subtasks by remember { mutableStateOf(initialSubtasks) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val dueCal = remember(dueMillis) { Calendar.getInstance().apply { timeInMillis = dueMillis } }
    val dueHour = dueCal.get(Calendar.HOUR_OF_DAY)
    val dueMinute = dueCal.get(Calendar.MINUTE)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.addTask else s.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Task Title*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Details") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(taskCategories) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Direct Date & Time Picker controls (no +1h / +1d shortcut buttons)
                Text("Due Date & Time", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).testTag("task_date_picker_btn")
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateUtils.formatDate(dueMillis, dateFormatPattern, isBangla), maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f).testTag("task_time_picker_btn")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateUtils.formatTime(dueHour, dueMinute, use24Hour), maxLines = 1, softWrap = false)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = subtaskInput,
                        onValueChange = { subtaskInput = it },
                        label = { Text("Add checklist item") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (subtaskInput.isNotBlank()) {
                            subtasks = subtasks + SubtaskItem(UUID.randomUUID().toString(), subtaskInput.trim())
                            subtaskInput = ""
                        }
                    }) { Icon(Icons.Default.Add, contentDescription = "Add subtask") }
                }
                if (subtasks.isNotEmpty()) {
                    Text("${subtasks.size} checklist item(s)", style = MaterialTheme.typography.labelSmall)
                }

                Text("Repeat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NONE", "DAILY", "WEEKLY", "MONTHLY", "YEARLY", "CUSTOM")) { rep ->
                        FilterChip(
                            selected = repeatMode == rep,
                            onClick = { repeatMode = rep; errorMsg = null },
                            label = { Text(rep) }
                        )
                    }
                }
                if (repeatMode == "CUSTOM") {
                    OutlinedTextField(
                        value = customDays,
                        onValueChange = { customDays = it.filter(Char::isDigit).take(3); errorMsg = null },
                        label = { Text("Repeat every (days)*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                UnifiedReminderSection(
                    state = reminderState,
                    onStateChange = { reminderState = it; errorMsg = null },
                    use24Hour = use24Hour,
                    dateFormatPattern = dateFormatPattern,
                    isBangla = isBangla,
                    allowYearlyRepeat = true,
                    testTagPrefix = "task_reminder"
                )
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = s.validationRequired
                        return@Button
                    }
                    if (reminderState.isPastTrigger()) {
                        errorMsg = "Please choose a future reminder date & time, or disable the reminder."
                        return@Button
                    }
                    val finalRepeat = if (repeatMode == "CUSTOM") {
                        val daysInt = customDays.toIntOrNull()
                        if (daysInt == null || daysInt <= 0) {
                            errorMsg = "Enter a valid number of repeat days (1 or more)."
                            return@Button
                        }
                        "CUSTOM:$daysInt"
                    } else repeatMode

                    val jsonStr = kotlinx.serialization.json.Json.encodeToString(
                        kotlinx.serialization.builtins.ListSerializer(SubtaskItem.serializer()),
                        subtasks
                    )
                    val task = (initial ?: TaskEntity(title = title.trim(), dueMillis = dueMillis)).copy(
                        title = title.trim(),
                        description = description.trim(),
                        category = category,
                        priority = priority,
                        dueMillis = dueMillis,
                        repeatRule = finalRepeat,
                        subtasksJson = jsonStr
                    )
                    onSave(task, reminderState.toRequest())
                },
                modifier = Modifier.testTag("save_task_btn")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )

    if (showDatePicker) {
        AureliaDatePickerModal(
            initialMillis = dueMillis,
            onDateSelected = {
                dueMillis = it
                if (!reminderState.isEnabled && linkedReminder == null) {
                    reminderState = reminderState.copy(triggerAtMillis = it)
                }
                errorMsg = null
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AureliaTimePickerModal(
            initialHour = dueHour,
            initialMinute = dueMinute,
            is24Hour = use24Hour,
            onTimeSelected = { h, m ->
                val updatedDue = DateUtils.combineDayAndTime(dueMillis, h, m)
                dueMillis = updatedDue
                if (!reminderState.isEnabled && linkedReminder == null) {
                    reminderState = reminderState.copy(triggerAtMillis = updatedDue)
                }
                errorMsg = null
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
