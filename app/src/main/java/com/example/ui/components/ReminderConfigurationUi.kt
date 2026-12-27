package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.DateUtils
import com.example.data.local.ReminderEntity
import com.example.data.repository.LinkedReminderRequest
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import java.util.Calendar

data class ReminderConfigState(
    val isEnabled: Boolean = false,
    val triggerAtMillis: Long = LinkedReminderRequest.defaultNextHourMillis(),
    val priority: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val repeatRule: String = "NONE" // NONE, DAILY, WEEKLY, MONTHLY, YEARLY
) {
    fun hour24(): Int = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }.get(Calendar.HOUR_OF_DAY)
    fun minute(): Int = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }.get(Calendar.MINUTE)

    fun withDate(dateMillis: Long): ReminderConfigState {
        val currentCal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val updatedMillis = DateUtils.combineDayAndTime(
            dateMillis,
            currentCal.get(Calendar.HOUR_OF_DAY),
            currentCal.get(Calendar.MINUTE)
        )
        return copy(triggerAtMillis = updatedMillis)
    }

    fun withTime(hour: Int, minute: Int): ReminderConfigState {
        val updatedMillis = DateUtils.combineDayAndTime(triggerAtMillis, hour, minute)
        return copy(triggerAtMillis = updatedMillis)
    }

    fun isPastTrigger(nowMillis: Long = System.currentTimeMillis()): Boolean =
        isEnabled && triggerAtMillis <= nowMillis - 60_000L

    fun toRequest(): LinkedReminderRequest = LinkedReminderRequest(
        isEnabled = isEnabled,
        triggerAtMillis = triggerAtMillis,
        priority = normalizePriority(priority),
        repeatRule = repeatRule
    )

    companion object {
        fun normalizePriority(value: String): String = when (value.uppercase()) {
            "HIGH" -> "HIGH"
            "LOW" -> "LOW"
            else -> "MEDIUM"
        }

        fun fromEntity(
            entity: ReminderEntity?,
            fallbackTriggerMillis: Long = LinkedReminderRequest.defaultNextHourMillis(),
            defaultPriority: String = "MEDIUM",
            defaultRepeat: String = "NONE"
        ): ReminderConfigState {
            return if (entity != null) {
                ReminderConfigState(
                    isEnabled = entity.isEnabled && entity.status != "COMPLETED" && entity.status != "DISMISSED",
                    triggerAtMillis = entity.triggerAtMillis,
                    priority = normalizePriority(entity.priority),
                    repeatRule = entity.repeatRule
                )
            } else {
                ReminderConfigState(
                    isEnabled = false,
                    triggerAtMillis = fallbackTriggerMillis,
                    priority = normalizePriority(defaultPriority),
                    repeatRule = defaultRepeat
                )
            }
        }
    }
}

@Composable
fun ReminderPriorityBadge(priority: String, modifier: Modifier = Modifier) {
    val norm = ReminderConfigState.normalizePriority(priority)
    val palette = LocalAureliaPalette.current
    val (bg, fg, label) = when (norm) {
        "HIGH" -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "High"
        )
        "LOW" -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            "Low"
        )
        else -> Triple(
            palette.softChipBg,
            MaterialTheme.colorScheme.primary,
            "Medium"
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Single centralized Reminder Configuration UI reused across every module in AURELIA.
 * Matches the soft-pastel rounded card & priority button aesthetic while adapting to the active AURELIA theme.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedReminderSection(
    state: ReminderConfigState,
    onStateChange: (ReminderConfigState) -> Unit,
    use24Hour: Boolean,
    dateFormatPattern: String,
    isBangla: Boolean,
    modifier: Modifier = Modifier,
    showRepeatOptions: Boolean = true,
    allowYearlyRepeat: Boolean = false,
    testTagPrefix: String = "unified_reminder"
) {
    val palette = LocalAureliaPalette.current
    val s = LocalAureliaStrings.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val isPast = state.isPastTrigger()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.signaturePinkSurface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (state.isEnabled) palette.signaturePinkBorder else palette.cardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Enable / Disable Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = s.reminderLabel,
                                tint = if (state.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = s.reminderLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.isEnabled) "Scheduled notification active" else "Enable to set date, time & priority",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = state.isEnabled,
                    onCheckedChange = { enabled -> onStateChange(state.copy(isEnabled = enabled)) },
                    modifier = Modifier.testTag("${testTagPrefix}_switch")
                )
            }

            AnimatedVisibility(visible = state.isEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Date & Time Cards Row (independently editable — zero +1h/+1d shortcuts)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReminderFieldCard(
                            label = s.reminderDate,
                            value = DateUtils.formatDate(state.triggerAtMillis, dateFormatPattern, isBangla),
                            icon = Icons.Default.CalendarToday,
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("${testTagPrefix}_date_btn")
                        )
                        ReminderFieldCard(
                            label = s.reminderTime,
                            value = DateUtils.formatTime(state.hour24(), state.minute(), use24Hour),
                            icon = Icons.Default.AccessTime,
                            onClick = { showTimePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("${testTagPrefix}_time_btn")
                        )
                    }

                    if (isPast) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "Selected reminder date and time is in the past. Choose a future time to receive the notification.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Priority Selection Buttons (High / Medium / Low)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.priorityLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val priorities = listOf(
                                Triple("HIGH", s.priorityHigh, MaterialTheme.colorScheme.error),
                                Triple("MEDIUM", s.priorityMedium, MaterialTheme.colorScheme.primary),
                                Triple("LOW", s.priorityLow, MaterialTheme.colorScheme.tertiary)
                            )
                            priorities.forEach { (key, label, accent) ->
                                val selected = ReminderConfigState.normalizePriority(state.priority) == key
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else palette.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onStateChange(state.copy(priority = key)) }
                                        .testTag("${testTagPrefix}_priority_$key")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Repeat Rule Selector
                    if (showRepeatOptions) {
                        val rules = buildList {
                            add("NONE" to "Once")
                            add("DAILY" to "Daily")
                            add("WEEKLY" to "Weekly")
                            add("MONTHLY" to "Monthly")
                            if (allowYearlyRepeat) add("YEARLY" to "Yearly")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Repeat",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rules.forEach { (ruleKey, ruleLabel) ->
                                    val selected = state.repeatRule == ruleKey
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onStateChange(state.copy(repeatRule = ruleKey)) },
                                        label = { Text(ruleLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                        modifier = Modifier.testTag("${testTagPrefix}_repeat_$ruleKey")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        AureliaDatePickerModal(
            initialMillis = state.triggerAtMillis,
            onDateSelected = { picked -> onStateChange(state.withDate(picked)) },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AureliaTimePickerModal(
            initialHour = state.hour24(),
            initialMinute = state.minute(),
            is24Hour = use24Hour,
            onTimeSelected = { h, m -> onStateChange(state.withTime(h, m)) },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun ReminderFieldCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAureliaPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, palette.signaturePinkBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Standalone modal editor using the exact same UnifiedReminderSection layout,
 * used for Quick Reminder creation, Health Care cycle/checkup reminders,
 * Nutrition hydration reminders, and editing existing reminders in Settings.
 */
@Composable
fun UnifiedReminderEditorDialog(
    dialogTitle: String,
    initialTitle: String = "",
    initialDescription: String = "",
    initialConfig: ReminderConfigState = ReminderConfigState(isEnabled = true),
    sourceModule: String = "CUSTOM",
    existingReminder: ReminderEntity? = null,
    use24Hour: Boolean,
    dateFormatPattern: String,
    isBangla: Boolean,
    onSave: (title: String, description: String, config: ReminderConfigState) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAureliaStrings.current
    var title by remember(existingReminder, initialTitle) {
        mutableStateOf(existingReminder?.title ?: initialTitle)
    }
    var description by remember(existingReminder, initialDescription) {
        mutableStateOf(existingReminder?.description ?: initialDescription)
    }
    var config by remember(existingReminder, initialConfig) {
        mutableStateOf(
            if (existingReminder != null) ReminderConfigState.fromEntity(existingReminder)
            else initialConfig
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Reminder Title *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unified_reminder_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details / Note") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                UnifiedReminderSection(
                    state = config,
                    onStateChange = { config = it; validationError = null },
                    use24Hour = use24Hour,
                    dateFormatPattern = dateFormatPattern,
                    isBangla = isBangla,
                    allowYearlyRepeat = sourceModule == "CALENDAR" || sourceModule == "CUSTOM",
                    testTagPrefix = "unified_modal_reminder"
                )

                Text(
                    text = "Notifications are scheduled via Android system alarms; Do Not Disturb or battery-saver modes on your device may delay delivery.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null && existingReminder != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(s.delete)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("unified_reminder_cancel_btn")
                    ) {
                        Text(s.cancel)
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                validationError = s.validationRequired
                                return@Button
                            }
                            if (config.isPastTrigger()) {
                                validationError = "Please select a future date and time or disable the reminder."
                                return@Button
                            }
                            onSave(title.trim(), description.trim(), config)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("unified_reminder_save_btn")
                    ) {
                        Text(s.save)
                    }
                }
            }
        }
    }
}
