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
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.data.local.MealEntity
import com.example.data.local.MediaAttachmentRef
import com.example.data.local.ReminderEntity
import com.example.data.local.WaterLogEntity
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel

private val mealCategories = listOf(
    "Breakfast", "Morning Snacks", "Lunch", "Evening Snacks", "Dinner", "Custom"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val prefs by vm.preferences.collectAsState()
    val meals by vm.meals.collectAsState()
    val waterLogs by vm.waterLogs.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var selectedTab by remember { mutableStateOf(0) } // 0=Meals, 1=Hydration, 2=Shopping List
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showMealDialog by remember { mutableStateOf(false) }
    var editingMeal by remember { mutableStateOf<MealEntity?>(null) }
    var showHydrationReminderDialog by remember { mutableStateOf(false) }
    var previewImage by remember { mutableStateOf<MediaAttachmentRef?>(null) }
    var previewVideo by remember { mutableStateOf<MediaAttachmentRef?>(null) }

    val todayKey = DateUtils.todayKey()
    val todayWater = waterLogs.find { it.dayKey == todayKey } ?: WaterLogEntity(dayKey = todayKey)
    var checkedShoppingItems by remember { mutableStateOf(setOf<String>()) }

    val shoppingList = remember(meals) {
        meals.flatMap { m ->
            m.foodItems.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
        }.distinct()
    }

    val filteredMeals = remember(meals, selectedCategory) {
        if (selectedCategory == "ALL") meals else meals.filter { it.category == selectedCategory }
    }

    BackHandler(enabled = showMealDialog || showHydrationReminderDialog || previewImage != null || previewVideo != null) {
        when {
            previewVideo != null -> previewVideo = null
            previewImage != null -> previewImage = null
            showHydrationReminderDialog -> showHydrationReminderDialog = false
            showMealDialog -> showMealDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { editingMeal = null; showMealDialog = true },
                    modifier = Modifier.testTag("add_meal_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.add)
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(title = s.nutrition, subtitle = "${todayWater.consumedMl}/${todayWater.goalMl} ml water today", onBack = onBack)

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(s.mealsTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(s.waterTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(s.shoppingListTab, maxLines = 1, softWrap = false) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(selected = selectedCategory == "ALL", onClick = { selectedCategory = "ALL" }, label = { Text(s.all) })
                                }
                                items(mealCategories) { c ->
                                    FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c) })
                                }
                            }
                        }

                        if (filteredMeals.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Plan balanced meals and food charts with portion notes, attachments, and meal reminders.",
                                    icon = Icons.Default.Restaurant,
                                    actionLabel = s.add,
                                    onAction = { editingMeal = null; showMealDialog = true },
                                    sticker = AureliaSticker.CUTE_GIRL
                                )
                            }
                        } else {
                            items(filteredMeals, key = { it.id }) { meal ->
                                val attachments = remember(meal.mediaUrisJson) { vm.parseMediaRefs(meal.mediaUrisJson) }
                                val linkedRem = meal.reminderId?.let { rId -> reminders.find { it.id == rId } }
                                AureliaCard {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Checkbox(checked = meal.isCompleted, onCheckedChange = { vm.toggleMealCompleted(meal) })
                                        Column(Modifier.weight(1f)) {
                                            Text(meal.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${meal.category} • ${meal.chartName} • ${DateUtils.formatTime(meal.scheduledHour, meal.scheduledMinute, prefs.use24HourTime)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text("Items: ${meal.foodItems}", style = MaterialTheme.typography.bodySmall)
                                            if (meal.quantity.isNotBlank()) {
                                                Text("Portion: ${meal.quantity} ${meal.portionNotes}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                                                Spacer(Modifier.height(3.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Reminder Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                    ReminderPriorityBadge(linkedRem.priority)
                                                }
                                            }
                                        }
                                    }
                                    if (attachments.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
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
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        TextButton(onClick = {
                                            vm.saveMeal(meal.copy(id = 0L, name = "${meal.name} (Copy)", reminderId = null), false)
                                        }) { Text(s.duplicate, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                        TextButton(onClick = { editingMeal = meal; showMealDialog = true }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                        TextButton(onClick = { vm.deleteMeal(meal) }) {
                                            Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            AureliaCard {
                                Text(s.dailyWaterGoal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                val displayUnit = todayWater.unit
                                val displayValue = when (displayUnit) {
                                    "glass" -> "${todayWater.consumedMl / 250} / ${todayWater.goalMl / 250} glasses"
                                    "oz" -> "${(todayWater.consumedMl / 29.57f).toInt()} / ${(todayWater.goalMl / 29.57f).toInt()} oz"
                                    else -> "${todayWater.consumedMl} / ${todayWater.goalMl} ml"
                                }
                                Text(displayValue, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (todayWater.consumedMl.toFloat() / todayWater.goalMl.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(onClick = { vm.addWater(250) }, modifier = Modifier.testTag("add_water_250_btn")) {
                                        Text("+250 ml", maxLines = 1, softWrap = false)
                                    }
                                    FilledTonalButton(onClick = { vm.addWater(500) }) { Text("+500 ml", maxLines = 1, softWrap = false) }
                                    OutlinedButton(onClick = { vm.addWater(-250) }) { Text("-250 ml", maxLines = 1, softWrap = false) }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Measurement Unit & Goal", style = MaterialTheme.typography.labelMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("ml", "glass", "oz").forEach { u ->
                                        FilterChip(
                                            selected = todayWater.unit == u,
                                            onClick = { vm.updateWaterGoal(todayWater.goalMl, u) },
                                            label = { Text(u, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(1500, 2000, 2500, 3000).forEach { g ->
                                        FilterChip(
                                            selected = todayWater.goalMl == g,
                                            onClick = { vm.updateWaterGoal(g, todayWater.unit) },
                                            label = { Text("${g}ml", maxLines = 1, softWrap = false) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showHydrationReminderDialog = true },
                                    modifier = Modifier.fillMaxWidth().testTag("hydration_reminder_btn")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Set Hydration Reminder", softWrap = false)
                                }
                            }
                        }
                        item { SectionHeader(title = "Water Intake History") }
                        items(waterLogs, key = { it.dayKey }) { log ->
                            AureliaCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.dayKey, style = MaterialTheme.typography.titleSmall)
                                    Text("${log.consumedMl} / ${log.goalMl} ml", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    2 -> {
                        item { SectionHeader(title = "${s.shoppingListTab} (${shoppingList.size})") }
                        if (shoppingList.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Add meals with food items to automatically build your grocery shopping list.",
                                    icon = Icons.Default.ShoppingCart,
                                    sticker = AureliaSticker.CUTE_GIRL
                                )
                            }
                        } else {
                            item {
                                AureliaCard {
                                    shoppingList.forEach { itemName ->
                                        val checked = itemName in checkedShoppingItems
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = {
                                                    checkedShoppingItems = if (it) checkedShoppingItems + itemName else checkedShoppingItems - itemName
                                                }
                                            )
                                            Text(itemName, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showMealDialog) {
        val editing = editingMeal
        val linkedReminder = editing?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
        var category by remember(editing) { mutableStateOf(editing?.category ?: "Breakfast") }
        var chartName by remember(editing) { mutableStateOf(editing?.chartName ?: "Daily Food Chart") }
        var foodItems by remember(editing) { mutableStateOf(editing?.foodItems ?: "") }
        var quantity by remember(editing) { mutableStateOf(editing?.quantity ?: "") }
        var portionNotes by remember(editing) { mutableStateOf(editing?.portionNotes ?: "") }
        var scheduledHour by remember(editing) { mutableStateOf(editing?.scheduledHour ?: 8) }
        var scheduledMinute by remember(editing) { mutableStateOf(editing?.scheduledMinute ?: 0) }
        var showMealTimePicker by remember { mutableStateOf(false) }
        var mediaJson by remember(editing) { mutableStateOf(editing?.mediaUrisJson ?: "[]") }

        val defaultMealTrigger = remember(editing) {
            val h = editing?.scheduledHour ?: 8
            val m = editing?.scheduledMinute ?: 0
            val candidate = DateUtils.combineDayAndTime(System.currentTimeMillis(), h, m)
            if (candidate > System.currentTimeMillis()) candidate else DateUtils.addDays(candidate, 1)
        }
        var reminderState by remember(editing, linkedReminder) {
            mutableStateOf(
                ReminderConfigState.fromEntity(
                    entity = linkedReminder,
                    fallbackTriggerMillis = defaultMealTrigger,
                    defaultRepeat = "DAILY"
                )
            )
        }
        var err by remember { mutableStateOf<String?>(null) }

        val mediaPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(4)
        ) { uris ->
            if (uris.isNotEmpty()) vm.importMediaAttachments(uris, mediaJson) { mediaJson = it }
        }
        val docPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            if (uris.isNotEmpty()) vm.importMediaAttachments(uris, mediaJson) { mediaJson = it }
        }

        AlertDialog(
            onDismissRequest = { showMealDialog = false },
            title = { Text(if (editing == null) "New Meal Plan" else s.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text("Meal Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("meal_name_input"))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(mealCategories) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = foodItems, onValueChange = { foodItems = it; err = null }, label = { Text("Food Items (comma separated)*") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("Quantity") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { showMealTimePicker = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(DateUtils.formatTime(scheduledHour, scheduledMinute, prefs.use24HourTime), maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedTextField(value = chartName, onValueChange = { chartName = it }, label = { Text("Food Chart Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = portionNotes, onValueChange = { portionNotes = it }, label = { Text("Portion / Nutrition Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }) {
                            Text("Photo/Video", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { docPicker.launch(arrayOf("application/pdf", "*/*")) }) {
                            Text("PDF", maxLines = 1, softWrap = false)
                        }
                    }
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        testTagPrefix = "meal_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank() || foodItems.isBlank()) { err = s.validationRequired; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Please select a future reminder date and time or disable the reminder."
                        return@Button
                    }
                    val meal = (editing ?: MealEntity(name = name.trim(), foodItems = foodItems.trim(), dayKey = todayKey)).copy(
                        name = name.trim(),
                        category = category,
                        foodItems = foodItems.trim(),
                        quantity = quantity.trim(),
                        portionNotes = portionNotes.trim(),
                        scheduledHour = scheduledHour,
                        scheduledMinute = scheduledMinute,
                        chartName = chartName.ifBlank { "Daily Food Chart" },
                        mediaUrisJson = mediaJson
                    )
                    vm.saveMeal(meal, reminderState.toRequest())
                    showMealDialog = false
                }, modifier = Modifier.testTag("save_meal_btn")) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showMealDialog = false }) { Text(s.cancel) } }
        )

        if (showMealTimePicker) {
            AureliaTimePickerModal(
                initialHour = scheduledHour,
                initialMinute = scheduledMinute,
                is24Hour = prefs.use24HourTime,
                onTimeSelected = { h, m ->
                    scheduledHour = h
                    scheduledMinute = m
                    if (!reminderState.isEnabled && linkedReminder == null) {
                        val candidate = DateUtils.combineDayAndTime(System.currentTimeMillis(), h, m)
                        val adjusted = if (candidate > System.currentTimeMillis()) candidate else DateUtils.addDays(candidate, 1)
                        reminderState = reminderState.copy(triggerAtMillis = adjusted)
                    }
                },
                onDismiss = { showMealTimePicker = false }
            )
        }
    }

    if (showHydrationReminderDialog) {
        UnifiedReminderEditorDialog(
            dialogTitle = "Hydration Reminder",
            initialTitle = "Drink Water",
            initialDescription = "Stay hydrated throughout the day",
            initialConfig = ReminderConfigState(isEnabled = true, repeatRule = "DAILY"),
            sourceModule = "NUTRITION",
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
                        sourceModule = "NUTRITION"
                    )
                )
                showHydrationReminderDialog = false
            },
            onDismiss = { showHydrationReminderDialog = false }
        )
    }

    previewImage?.let { ImagePreviewDialog(it.uri, it.displayName) { previewImage = null } }
    previewVideo?.let { VideoPlayerDialog(it.uri, it.displayName) { previewVideo = null } }
}
