package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.local.HealthCareItemEntity
import com.example.data.local.HealthLogEntity
import com.example.data.local.MenstrualCycleEntity
import com.example.data.local.ReminderEntity
import com.example.data.repository.LinkedReminderRequest
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaDatePickerModal
import com.example.ui.components.AureliaEmptyState
import com.example.ui.components.AureliaTimePickerModal
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.ReminderConfigState
import com.example.ui.components.ReminderPriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.UnifiedReminderEditorDialog
import com.example.ui.components.UnifiedReminderSection
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.util.Calendar

private val commonSymptoms = listOf("Cramps", "Headache", "Fatigue", "Bloating", "Acne", "Backache", "Nausea")
private val commonMoods = listOf("Calm", "Happy", "Sensitive", "Tired", "Anxious", "Energetic")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthCareScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val prefs by vm.preferences.collectAsState()
    val cycles by vm.cycles.collectAsState()
    val prediction by vm.cyclePrediction.collectAsState()
    val logs by vm.healthLogs.collectAsState()
    val careItems by vm.careItems.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var selectedTab by remember { mutableStateOf(0) } // 0=Cycle, 1=Symptoms, 2=Care, 3=Reports
    var showCycleDialog by remember { mutableStateOf(false) }
    var editingCycle by remember { mutableStateOf<MenstrualCycleEntity?>(null) }
    var showSymptomDialog by remember { mutableStateOf(false) }
    var showCareDialog by remember { mutableStateOf(false) }
    var editingCareItem by remember { mutableStateOf<HealthCareItemEntity?>(null) }
    var showCycleReminderDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showCycleDialog || showSymptomDialog || showCareDialog || showCycleReminderDialog) {
        when {
            showCycleReminderDialog -> showCycleReminderDialog = false
            showCycleDialog -> showCycleDialog = false
            showSymptomDialog -> showSymptomDialog = false
            showCareDialog -> showCareDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (selectedTab < 3) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> { editingCycle = null; showCycleDialog = true }
                            1 -> showSymptomDialog = true
                            2 -> { editingCareItem = null; showCareDialog = true }
                        }
                    },
                    modifier = Modifier.testTag("health_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.add)
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(title = s.healthCare, subtitle = prediction.currentPhaseLabel, onBack = onBack)

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(s.cycleTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(s.symptomsTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(s.careTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(s.reportsTab, maxLines = 1, softWrap = false) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AureliaCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text(s.medicalDisclaimer, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // Cycle Estimates Summary
                        item {
                            AureliaCard(containerColor = palette.signaturePinkSurface, borderColor = palette.signaturePinkBorder) {
                                Text(prediction.currentPhaseLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.signaturePinkAccent)
                                prediction.currentCycleDay?.let {
                                    Text("Current Cycle Day: Day $it • Avg Cycle: ${prediction.averageCycleLength}d • Avg Period: ${prediction.averagePeriodDays}d", style = MaterialTheme.typography.bodySmall)
                                }
                                if (prediction.isIrregular) {
                                    Text("Irregular cycle variation detected in your logs.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                                Spacer(Modifier.height(6.dp))
                                prediction.estimatedNextPeriodMillis?.let { next ->
                                    Text("${s.estimatedNextPeriod}: ${DateUtils.formatDate(next, prefs.dateFormatPattern, isBangla)}", style = MaterialTheme.typography.bodyMedium)
                                }
                                if (prediction.estimatedFertileStartMillis != null && prediction.estimatedFertileEndMillis != null) {
                                    Text(
                                        "${s.estimatedFertileWindow}: ${DateUtils.formatDate(prediction.estimatedFertileStartMillis!!, "dd MMM", isBangla)} – ${DateUtils.formatDate(prediction.estimatedFertileEndMillis!!, "dd MMM", isBangla)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(s.estimateDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showCycleReminderDialog = true },
                                    modifier = Modifier.testTag("cycle_reminder_btn")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Set Cycle / Checkup Reminder", softWrap = false)
                                }
                            }
                        }

                        // Period Calendar (Recorded vs Estimated)
                        item {
                            val cal = remember { Calendar.getInstance() }
                            val grid = remember(prefs.firstDaySunday) {
                                DateUtils.monthDaysGrid(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), prefs.firstDaySunday)
                            }
                            val recordedDays = remember(cycles) {
                                val set = mutableSetOf<String>()
                                cycles.forEach { c ->
                                    val len = if (c.endDateMillis != null && c.endDateMillis >= c.startDateMillis) {
                                        (DateUtils.daysBetween(c.startDateMillis, c.endDateMillis) + 1).coerceIn(1, 14)
                                    } else c.periodDurationDays
                                    for (d in 0 until len) set.add(DateUtils.dayKeyFromMillis(DateUtils.addDays(c.startDateMillis, d)))
                                }
                                set
                            }
                            val estimatedPeriodDays = remember(prediction) {
                                val next = prediction.estimatedNextPeriodMillis ?: return@remember emptySet()
                                (0 until prediction.averagePeriodDays).map {
                                    DateUtils.dayKeyFromMillis(DateUtils.addDays(next, it))
                                }.toSet()
                            }
                            val fertileDays = remember(prediction) {
                                val fStart = prediction.estimatedFertileStartMillis ?: return@remember emptySet()
                                val fEnd = prediction.estimatedFertileEndMillis ?: return@remember emptySet()
                                val count = DateUtils.daysBetween(fStart, fEnd).coerceIn(0, 10)
                                (0..count).map { DateUtils.dayKeyFromMillis(DateUtils.addDays(fStart, it)) }.toSet()
                            }

                            AureliaCard {
                                Text("Menstrual Calendar (${DateUtils.formatDate(cal.timeInMillis, "MMMM yyyy", isBangla)})", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(6.dp))
                                grid.chunked(7).forEach { week ->
                                    Row(Modifier.fillMaxWidth()) {
                                        week.forEach { ms ->
                                            if (ms == null) {
                                                Spacer(Modifier.weight(1f).height(34.dp))
                                            } else {
                                                val key = DateUtils.dayKeyFromMillis(ms)
                                                val isRec = key in recordedDays
                                                val isEst = !isRec && key in estimatedPeriodDays
                                                val isFert = !isRec && !isEst && key in fertileDays
                                                val dayNum = Calendar.getInstance().apply { timeInMillis = ms }.get(Calendar.DAY_OF_MONTH)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                        .padding(2.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            when {
                                                                isRec -> palette.signaturePinkAccent
                                                                isEst -> palette.signaturePinkBorder.copy(alpha = 0.65f)
                                                                isFert -> MaterialTheme.colorScheme.tertiaryContainer
                                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        "$dayNum",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isRec) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LegendDot(palette.signaturePinkAccent, "Recorded")
                                    LegendDot(palette.signaturePinkBorder, "Est. Period")
                                    LegendDot(MaterialTheme.colorScheme.tertiaryContainer, "Est. Fertile")
                                }
                            }
                        }

                        item { SectionHeader(title = "Cycle History (${cycles.size})") }
                        if (cycles.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Log your period dates to track your cycle privately.",
                                    icon = Icons.Default.FavoriteBorder,
                                    actionLabel = s.logPeriod,
                                    onAction = { editingCycle = null; showCycleDialog = true },
                                    sticker = AureliaSticker.ROSE
                                )
                            }
                        } else {
                            items(cycles, key = { it.id }) { c ->
                                AureliaCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(DateUtils.formatDate(c.startDateMillis, prefs.dateFormatPattern, isBangla), style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "Duration: ${c.periodDurationDays}d • Cycle: ${c.cycleLengthDays}d • Flow: ${c.flowLevel} • Pain: ${c.painLevel}/5",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (c.symptomsCsv.isNotBlank()) {
                                                Text("Symptoms: ${c.symptomsCsv}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (c.notes.isNotBlank()) {
                                                Text(c.notes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { editingCycle = c; showCycleDialog = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = s.edit)
                                            }
                                            IconButton(onClick = { vm.deleteCycle(c.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item { SectionHeader(title = "Symptoms & Mood Journal (${logs.size})") }
                        if (logs.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Record daily mood, sleep, cramps, or custom wellness notes.",
                                    icon = Icons.Default.Mood,
                                    actionLabel = s.add,
                                    onAction = { showSymptomDialog = true },
                                    sticker = AureliaSticker.ROSE
                                )
                            }
                        } else {
                            items(logs, key = { it.id }) { log ->
                                AureliaCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${log.dayKey} • Mood: ${log.mood}", style = MaterialTheme.typography.titleSmall)
                                            Text("Sleep: ${log.sleepHours}h (${log.sleepQuality}) • Pain: ${log.painLevel}/5", style = MaterialTheme.typography.bodySmall)
                                            if (log.symptomsCsv.isNotBlank()) {
                                                Text("Symptoms: ${log.symptomsCsv}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            if (log.weightKg.isNotBlank()) {
                                                Text("Measurement: ${log.weightKg} kg", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (log.notes.isNotBlank()) {
                                                Text(log.notes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        IconButton(onClick = { vm.deleteHealthLog(log.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item { SectionHeader(title = "Personal Care Schedules & Appointments") }
                        if (careItems.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Add hygiene, medicine, doctor appointments, or wellness goals.",
                                    icon = Icons.Default.Spa,
                                    actionLabel = s.add,
                                    onAction = { showCareDialog = true },
                                    sticker = AureliaSticker.ROSE
                                )
                            }
                        } else {
                            items(careItems, key = { it.id }) { item ->
                                val linkedRem = item.reminderId?.let { rId -> reminders.find { it.id == rId } }
                                AureliaCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = item.isCompleted, onCheckedChange = { vm.toggleCareItem(item) })
                                        Column(Modifier.weight(1f)) {
                                            Text("${item.type}: ${item.title}", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${DateUtils.formatDateTime(item.dateMillis, prefs.use24HourTime, isBangla)} ${item.scheduleText}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                                                Spacer(Modifier.height(3.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Reminder Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                    ReminderPriorityBadge(linkedRem.priority)
                                                }
                                            }
                                        }
                                        IconButton(onClick = { editingCareItem = item; showCareDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = s.edit)
                                        }
                                        IconButton(onClick = { vm.deleteCareItem(item) }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SectionHeader(title = "Educational Wellness Library")
                            AureliaCard {
                                Text("• Hydration & Electrolytes: Drinking warm water and staying hydrated helps ease bloating and fatigue.", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                Text("• Cycle Awareness: Cycle lengths naturally vary between 21–35 days; tracking helps spot personal patterns.", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(6.dp))
                                Text("• Gentle Movement: Light yoga or stretching can soothe mild menstrual discomfort.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    3 -> {
                        item {
                            SectionHeader(title = "Health Summaries & PDF Export")
                            AureliaCard {
                                Text("Recorded Cycles: ${cycles.size}", style = MaterialTheme.typography.titleSmall)
                                Text("Average Cycle Length: ${prediction.averageCycleLength} days", style = MaterialTheme.typography.bodySmall)
                                Text("Average Period Duration: ${prediction.averagePeriodDays} days", style = MaterialTheme.typography.bodySmall)
                                Text("Symptom & Wellness Logs: ${logs.size}", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { vm.exportHealthPdf() },
                                    modifier = Modifier.fillMaxWidth().testTag("export_health_pdf_btn")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.exportPdfReport)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCycleDialog) {
        var startMillis by remember { mutableStateOf(editingCycle?.startDateMillis ?: DateUtils.startOfDay(System.currentTimeMillis())) }
        var durationDays by remember { mutableStateOf((editingCycle?.periodDurationDays ?: 5).toString()) }
        var cycleDays by remember { mutableStateOf((editingCycle?.cycleLengthDays ?: 28).toString()) }
        var flow by remember { mutableStateOf(editingCycle?.flowLevel ?: "MEDIUM") }
        var pain by remember { mutableStateOf((editingCycle?.painLevel ?: 2).toFloat()) }
        var mood by remember { mutableStateOf(editingCycle?.mood ?: "Calm") }
        var notes by remember { mutableStateOf(editingCycle?.notes ?: "") }

        var showCycleDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCycleDialog = false },
            title = { Text(s.logPeriod) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showCycleDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Period Start: ${DateUtils.formatDate(startMillis, "dd MMM yyyy")}", maxLines = 1, softWrap = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationDays,
                            onValueChange = { durationDays = it.filter(Char::isDigit).take(2) },
                            label = { Text("Period Days") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cycleDays,
                            onValueChange = { cycleDays = it.filter(Char::isDigit).take(2) },
                            label = { Text("Cycle Days") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("LIGHT", "MEDIUM", "HEAVY").forEach { f ->
                            FilterChip(selected = flow == f, onClick = { flow = f }, label = { Text(f, maxLines = 1, softWrap = false) })
                        }
                    }
                    Text("Pain Level: ${pain.toInt()}/5", style = MaterialTheme.typography.labelMedium)
                    Slider(value = pain, onValueChange = { pain = it }, valueRange = 0f..5f, steps = 4)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(commonMoods) { m -> FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) }) }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dur = durationDays.toIntOrNull()?.coerceIn(1, 15) ?: 5
                    val cyc = cycleDays.toIntOrNull()?.coerceIn(15, 60) ?: 28
                    val entity = (editingCycle ?: MenstrualCycleEntity(startDateMillis = startMillis)).copy(
                        startDateMillis = startMillis,
                        endDateMillis = DateUtils.addDays(startMillis, dur - 1),
                        periodDurationDays = dur,
                        cycleLengthDays = cyc,
                        flowLevel = flow,
                        painLevel = pain.toInt(),
                        mood = mood,
                        notes = notes.trim()
                    )
                    vm.saveCycle(entity)
                    showCycleDialog = false
                }, modifier = Modifier.testTag("save_cycle_btn")) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showCycleDialog = false }) { Text(s.cancel) } }
        )

        if (showCycleDatePicker) {
            AureliaDatePickerModal(
                initialMillis = startMillis,
                onDateSelected = { startMillis = DateUtils.startOfDay(it) },
                onDismiss = { showCycleDatePicker = false }
            )
        }
    }

    if (showSymptomDialog) {
        var selectedSymptoms by remember { mutableStateOf(setOf<String>()) }
        var customSymptom by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Balanced") }
        var sleepHours by remember { mutableStateOf("7.5") }
        var sleepQuality by remember { mutableStateOf("Good") }
        var weight by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSymptomDialog = false },
            title = { Text("Log Symptoms & Mood") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(commonSymptoms) { sym ->
                            FilterChip(
                                selected = sym in selectedSymptoms,
                                onClick = {
                                    selectedSymptoms = if (sym in selectedSymptoms) selectedSymptoms - sym else selectedSymptoms + sym
                                },
                                label = { Text(sym) }
                            )
                        }
                    }
                    OutlinedTextField(value = customSymptom, onValueChange = { customSymptom = it }, label = { Text("Custom Symptom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(commonMoods) { m -> FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sleepHours, onValueChange = { sleepHours = it }, label = { Text("Sleep hrs") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Good", "Fair", "Restless").forEach { sq ->
                            FilterChip(selected = sleepQuality == sq, onClick = { sleepQuality = sq }, label = { Text(sq, maxLines = 1, softWrap = false) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Health Journal") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val allSyms = (selectedSymptoms + listOfNotNull(customSymptom.trim().takeIf { it.isNotBlank() })).joinToString(", ")
                    vm.saveHealthLog(
                        HealthLogEntity(
                            dayKey = DateUtils.todayKey(),
                            symptomsCsv = allSyms,
                            mood = mood,
                            sleepQuality = sleepQuality,
                            sleepHours = sleepHours.toFloatOrNull() ?: 7.5f,
                            weightKg = weight.trim(),
                            notes = notes.trim()
                        )
                    )
                    showSymptomDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showSymptomDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showCareDialog) {
        val editing = editingCareItem
        val linkedReminder = editing?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        var type by remember(editing) { mutableStateOf(editing?.type ?: "MEDICINE") }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var schedule by remember(editing) { mutableStateOf(editing?.scheduleText ?: "") }
        var dateMillis by remember(editing) { mutableStateOf(editing?.dateMillis ?: LinkedReminderRequest.defaultNextHourMillis()) }
        var reminderState by remember(editing, linkedReminder) {
            mutableStateOf(
                ReminderConfigState.fromEntity(
                    entity = linkedReminder,
                    fallbackTriggerMillis = editing?.dateMillis ?: LinkedReminderRequest.defaultNextHourMillis()
                )
            )
        }
        var showCareDatePicker by remember { mutableStateOf(false) }
        var showCareTimePicker by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCareDialog = false },
            title = { Text(if (editing == null) "Add Personal Care Item" else s.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("MEDICINE", "HYGIENE", "APPOINTMENT", "GOAL")) { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { Text("Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Dosage / Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { showCareDatePicker = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(DateUtils.formatDate(dateMillis, prefs.dateFormatPattern, isBangla), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { showCareTimePicker = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            Text(DateUtils.formatTime(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), prefs.use24HourTime), maxLines = 1, softWrap = false)
                        }
                    }
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        testTagPrefix = "care_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Please select a future reminder date and time or disable the reminder."
                        return@Button
                    }
                    val item = (editing ?: HealthCareItemEntity(type = type, title = title.trim(), scheduleText = schedule.trim(), dateMillis = dateMillis)).copy(
                        type = type,
                        title = title.trim(),
                        scheduleText = schedule.trim(),
                        dateMillis = dateMillis
                    )
                    vm.saveCareItem(item, reminderState.toRequest())
                    showCareDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showCareDialog = false }) { Text(s.cancel) } }
        )

        if (showCareDatePicker) {
            AureliaDatePickerModal(
                initialMillis = dateMillis,
                onDateSelected = {
                    dateMillis = it
                    if (!reminderState.isEnabled && linkedReminder == null) {
                        reminderState = reminderState.copy(triggerAtMillis = it)
                    }
                },
                onDismiss = { showCareDatePicker = false }
            )
        }
        if (showCareTimePicker) {
            val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
            AureliaTimePickerModal(
                initialHour = cal.get(Calendar.HOUR_OF_DAY),
                initialMinute = cal.get(Calendar.MINUTE),
                is24Hour = prefs.use24HourTime,
                onTimeSelected = { h, m ->
                    val updated = DateUtils.combineDayAndTime(dateMillis, h, m)
                    dateMillis = updated
                    if (!reminderState.isEnabled && linkedReminder == null) {
                        reminderState = reminderState.copy(triggerAtMillis = updated)
                    }
                },
                onDismiss = { showCareTimePicker = false }
            )
        }
    }

    if (showCycleReminderDialog) {
        val suggestedMillis = prediction.estimatedNextPeriodMillis?.let {
            val candidate = DateUtils.combineDayAndTime(it, 9, 0)
            if (candidate > System.currentTimeMillis()) candidate else LinkedReminderRequest.defaultNextHourMillis()
        } ?: LinkedReminderRequest.defaultNextHourMillis()
        UnifiedReminderEditorDialog(
            dialogTitle = "Cycle & Wellness Reminder",
            initialTitle = "Cycle Check-in",
            initialDescription = "Private health & cycle reminder",
            initialConfig = ReminderConfigState(isEnabled = true, triggerAtMillis = suggestedMillis, priority = "MEDIUM"),
            sourceModule = "HEALTH",
            use24Hour = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onSave = { title, desc, cfg ->
                vm.saveReminder(
                    ReminderEntity(
                        title = title,
                        description = desc,
                        triggerAtMillis = cfg.triggerAtMillis,
                        priority = cfg.priority,
                        repeatRule = cfg.repeatRule,
                        isEnabled = cfg.isEnabled,
                        sourceModule = "HEALTH"
                    )
                )
                showCycleReminderDialog = false
            },
            onDismiss = { showCycleReminderDialog = false }
        )
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
