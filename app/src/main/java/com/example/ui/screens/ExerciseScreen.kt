package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseItemEntity
import com.example.data.local.MediaAttachmentRef
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import kotlinx.coroutines.delay

private val exerciseCategories = listOf(
    "Daily Workout", "Yoga", "Walking", "Running",
    "Strength Training", "Home Exercise", "Stretching", "Personal Training", "Custom"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val prefs by vm.preferences.collectAsState()
    val exercises by vm.exercises.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var selectedCategory by remember { mutableStateOf("ALL") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ExerciseItemEntity?>(null) }

    // Interactive Workout Timer State
    var activeWorkout by remember { mutableStateOf<ExerciseItemEntity?>(null) }
    var remainingSeconds by remember { mutableStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    var previewImage by remember { mutableStateOf<MediaAttachmentRef?>(null) }
    var previewVideo by remember { mutableStateOf<MediaAttachmentRef?>(null) }

    LaunchedEffect(timerRunning, activeWorkout?.id) {
        while (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                timerRunning = false
                activeWorkout?.let { vm.completeExercise(it) }
            }
        }
    }

    val filtered = remember(exercises, selectedCategory) {
        if (selectedCategory == "ALL") exercises else exercises.filter { it.category == selectedCategory }
    }
    val maxStreak = remember(exercises) { exercises.maxOfOrNull { it.streakDays } ?: 0 }
    val totalCompleted = remember(exercises) { exercises.sumOf { it.completedCount } }

    BackHandler(enabled = showDialog || previewImage != null || previewVideo != null) {
        when {
            previewVideo != null -> previewVideo = null
            previewImage != null -> previewImage = null
            showDialog -> showDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                modifier = Modifier.testTag("add_exercise_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.add)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(title = s.exercise, subtitle = "${s.workoutStreak}: $maxStreak d • $totalCompleted done", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active Workout Timer Banner
                activeWorkout?.let { w ->
                    item {
                        AureliaCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                            Text("Active Workout: ${w.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            val mins = remainingSeconds / 60
                            val secs = remainingSeconds % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("${w.sets} sets × ${w.reps} reps • Rest ${w.restSeconds}s", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(onClick = { timerRunning = !timerRunning }) {
                                    Text(if (timerRunning) s.pause else s.resume, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = {
                                    timerRunning = false
                                    remainingSeconds = w.durationMinutes * 60
                                }) { Text(s.reset, maxLines = 1, softWrap = false) }
                                TextButton(onClick = {
                                    timerRunning = false
                                    activeWorkout = null
                                }) { Text(s.close, maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                }

                // Category Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(selected = selectedCategory == "ALL", onClick = { selectedCategory = "ALL" }, label = { Text(s.all) })
                        }
                        items(exerciseCategories) { cat ->
                            FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        AureliaEmptyState(
                            title = s.noDataTitle,
                            description = "Create your personal workouts with timers, sets, videos, and reminders.",
                            icon = Icons.Default.FitnessCenter,
                            actionLabel = s.add,
                            onAction = { editing = null; showDialog = true },
                            sticker = AureliaSticker.BUTTERFLY
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { ex ->
                        val attachments = remember(ex.mediaUrisJson) { vm.parseMediaRefs(ex.mediaUrisJson) }
                        val linkedRem = ex.reminderId?.let { rId -> reminders.find { it.id == rId } }
                        AureliaCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${ex.category} • ${ex.durationMinutes} min • ${ex.sets}×${ex.reps} • ${ex.difficulty}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Schedule: ${ex.scheduledDaysCsv} • Done: ${ex.completedCount} • Streak: ${ex.streakDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                                        Spacer(Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Reminder Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            ReminderPriorityBadge(linkedRem.priority)
                                        }
                                    }
                                }
                            }
                            if (ex.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(ex.description, style = MaterialTheme.typography.bodySmall)
                            }
                            if (attachments.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                MediaAttachmentChipRow(
                                    attachments = attachments,
                                    onOpen = { att ->
                                        when {
                                            att.mimeType.startsWith("image/") -> previewImage = att
                                            att.mimeType.startsWith("video/") -> previewVideo = att
                                            else -> {
                                                if (!vm.mediaManager.openFile(att.uri, att.mimeType)) {
                                                    vm.emitMessage("No app found on this device to open this file type")
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = {
                                        activeWorkout = ex
                                        remainingSeconds = ex.durationMinutes * 60
                                        timerRunning = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.startWorkout, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { vm.completeExercise(ex) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text(s.markCompleted, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                TextButton(onClick = { editing = ex; showDialog = true }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                TextButton(onClick = { vm.deleteExercise(ex) }) {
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

    if (showDialog) {
        val linkedReminder = editing?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var category by remember(editing) { mutableStateOf(editing?.category ?: "Daily Workout") }
        var desc by remember(editing) { mutableStateOf(editing?.description ?: "") }
        var duration by remember(editing) { mutableStateOf((editing?.durationMinutes ?: 20).toString()) }
        var sets by remember(editing) { mutableStateOf((editing?.sets ?: 3).toString()) }
        var reps by remember(editing) { mutableStateOf((editing?.reps ?: 12).toString()) }
        var rest by remember(editing) { mutableStateOf((editing?.restSeconds ?: 45).toString()) }
        var difficulty by remember(editing) { mutableStateOf(editing?.difficulty ?: "Moderate") }
        var days by remember(editing) { mutableStateOf(editing?.scheduledDaysCsv ?: "Mon,Wed,Fri") }
        var mediaJson by remember(editing) { mutableStateOf(editing?.mediaUrisJson ?: "[]") }
        var reminderState by remember(editing, linkedReminder) {
            mutableStateOf(
                ReminderConfigState.fromEntity(
                    entity = linkedReminder,
                    defaultRepeat = "DAILY"
                )
            )
        }
        var err by remember { mutableStateOf<String?>(null) }

        val mediaPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(5)
        ) { uris ->
            if (uris.isNotEmpty()) {
                vm.importMediaAttachments(uris, mediaJson) { updated -> mediaJson = updated }
            }
        }
        val docPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            if (uris.isNotEmpty()) {
                vm.importMediaAttachments(uris, mediaJson) { updated -> mediaJson = updated }
            }
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "New Exercise" else s.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text("Exercise Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("exercise_name_input"))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(exerciseCategories) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description & Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit).take(3) }, label = { Text("Min") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sets, onValueChange = { sets = it.filter(Char::isDigit).take(2) }, label = { Text("Sets") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = reps, onValueChange = { reps = it.filter(Char::isDigit).take(3) }, label = { Text("Reps") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = rest, onValueChange = { rest = it.filter(Char::isDigit).take(3) }, label = { Text("Rest(s)") }, modifier = Modifier.weight(1f))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Gentle", "Moderate", "Intense").forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d, maxLines = 1, softWrap = false) })
                        }
                    }
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Scheduled Days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = {
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }) { Text("Photo/Video", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { docPicker.launch(arrayOf("application/pdf", "*/*")) }) {
                            Text("PDF/Doc", maxLines = 1, softWrap = false)
                        }
                    }
                    val count = vm.parseMediaRefs(mediaJson).size
                    if (count > 0) Text("$count attachment(s) ready", style = MaterialTheme.typography.labelSmall)
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        testTagPrefix = "exercise_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) { err = s.validationRequired; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Please select a future reminder date and time or disable the reminder."
                        return@Button
                    }
                    val item = (editing ?: ExerciseItemEntity(name = name.trim())).copy(
                        name = name.trim(),
                        category = category,
                        description = desc.trim(),
                        durationMinutes = duration.toIntOrNull()?.coerceIn(1, 240) ?: 20,
                        sets = sets.toIntOrNull()?.coerceIn(1, 30) ?: 3,
                        reps = reps.toIntOrNull()?.coerceIn(1, 200) ?: 12,
                        restSeconds = rest.toIntOrNull()?.coerceIn(5, 300) ?: 45,
                        difficulty = difficulty,
                        scheduledDaysCsv = days.trim(),
                        mediaUrisJson = mediaJson
                    )
                    vm.saveExercise(item, reminderState.toRequest())
                    showDialog = false
                }, modifier = Modifier.testTag("save_exercise_btn")) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(s.cancel) } }
        )
    }

    previewImage?.let { ImagePreviewDialog(it.uri, it.displayName) { previewImage = null } }
    previewVideo?.let { VideoPlayerDialog(it.uri, it.displayName) { previewVideo = null } }
}
