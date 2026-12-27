package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.local.ReminderEntity
import com.example.data.local.TravelPlanEntity
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File
import java.util.Calendar

enum class TravelPlanSubView { LIST, DETAIL, EDITOR }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyTravelPlansSection(
    vm: AureliaViewModel,
    subView: TravelPlanSubView,
    selectedPlanId: Long?,
    draftSeed: TravelPlanEntity?,
    onChangeSubView: (TravelPlanSubView, Long?, TravelPlanEntity?) -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val prefs by vm.preferences.collectAsState()
    val plans by vm.travelPlans.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var searchQuery by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf("ALL") }
    var deletingPlan by remember { mutableStateOf<TravelPlanEntity?>(null) }
    var previewImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reminderTargetPlan by remember { mutableStateOf<TravelPlanEntity?>(null) }

    val filteredPlans = remember(plans, searchQuery, priorityFilter) {
        plans.filter { p ->
            (priorityFilter == "ALL" || p.priority.equals(priorityFilter, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    p.planName.contains(searchQuery, true) ||
                    p.destinationName.contains(searchQuery, true) ||
                    p.country.contains(searchQuery, true) ||
                    p.destinationType.contains(searchQuery, true))
        }
    }

    val selectedPlan = remember(plans, selectedPlanId) {
        plans.firstOrNull { it.id == selectedPlanId }
    }

    BackHandler(enabled = previewImage != null || deletingPlan != null || reminderTargetPlan != null) {
        when {
            previewImage != null -> previewImage = null
            deletingPlan != null -> deletingPlan = null
            reminderTargetPlan != null -> reminderTargetPlan = null
        }
    }

    when (subView) {
        TravelPlanSubView.LIST -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("travel_plans_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = palette.signaturePinkSurface),
                        border = BorderStroke(1.dp, palette.signaturePinkBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.FlightTakeoff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = s.myTravelPlansTab,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Organize itineraries, budgets, accommodations, places to visit & notes offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = { onChangeSubView(TravelPlanSubView.EDITOR, null, null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_travel_plan_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.createTravelPlan, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (plans.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search travel plans, destinations or country") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("travel_plans_search_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "ALL" to s.all,
                                "HIGH" to s.priorityHigh,
                                "MEDIUM" to s.priorityMedium,
                                "LOW" to s.priorityLow
                            ).forEach { (key, label) ->
                                item {
                                    FilterChip(
                                        selected = priorityFilter == key,
                                        onClick = { priorityFilter = key },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("travel_plan_filter_$key")
                                    )
                                }
                            }
                        }
                    }
                }

                if (plans.isEmpty()) {
                    item {
                        AureliaEmptyState(
                            title = "No travel plans yet",
                            description = "Create your own custom travel plan with dates, priority, budget, accommodation, transport, and places to visit — available anytime offline.",
                            icon = Icons.Default.Luggage,
                            sticker = AureliaSticker.BUTTERFLY,
                            actionLabel = s.createTravelPlan,
                            onAction = { onChangeSubView(TravelPlanSubView.EDITOR, null, null) },
                            modifier = Modifier.testTag("travel_plans_empty_state")
                        )
                    }
                } else if (filteredPlans.isEmpty()) {
                    item {
                        AureliaEmptyState(
                            title = "No matching travel plans",
                            description = "Try clearing your search or priority filter.",
                            icon = Icons.Default.SearchOff
                        )
                    }
                } else {
                    items(filteredPlans, key = { it.id }) { plan ->
                        TravelPlanSummaryCard(
                            plan = plan,
                            datePattern = prefs.dateFormatPattern,
                            isBangla = isBangla,
                            placesCount = vm.parsePlacesToVisit(plan.placesToVisitJson).size,
                            onOpen = { onChangeSubView(TravelPlanSubView.DETAIL, plan.id, null) },
                            onEdit = { onChangeSubView(TravelPlanSubView.EDITOR, plan.id, plan) },
                            onDelete = { deletingPlan = plan }
                        )
                    }
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }

        TravelPlanSubView.DETAIL -> {
            if (selectedPlan == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                LaunchedEffect(selectedPlanId) {
                    kotlinx.coroutines.delay(600L)
                    onChangeSubView(TravelPlanSubView.LIST, null, null)
                }
            } else {
                TravelPlanDetailView(
                    plan = selectedPlan,
                    places = vm.parsePlacesToVisit(selectedPlan.placesToVisitJson),
                    datePattern = prefs.dateFormatPattern,
                    isBangla = isBangla,
                    onEdit = { onChangeSubView(TravelPlanSubView.EDITOR, selectedPlan.id, selectedPlan) },
                    onDuplicate = { vm.duplicateTravelPlan(selectedPlan) },
                    onSetReminder = { reminderTargetPlan = selectedPlan },
                    onDelete = { deletingPlan = selectedPlan },
                    onPreviewImage = { path -> previewImage = path to selectedPlan.planName }
                )
            }
        }

        TravelPlanSubView.EDITOR -> {
            val basePlan = selectedPlan ?: draftSeed
            TravelPlanEditorView(
                vm = vm,
                initialPlan = basePlan,
                datePattern = prefs.dateFormatPattern,
                isBangla = isBangla,
                onSaved = { savedId ->
                    onChangeSubView(TravelPlanSubView.DETAIL, savedId, null)
                },
                onCancel = {
                    if (selectedPlan != null) {
                        onChangeSubView(TravelPlanSubView.DETAIL, selectedPlan.id, null)
                    } else {
                        onChangeSubView(TravelPlanSubView.LIST, null, null)
                    }
                }
            )
        }
    }

    deletingPlan?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Travel Plan?",
            message = "Permanently delete \"${target.planName}\" (${target.destinationName})? This removes all trip notes and its local cover copy from AURELIA.",
            onConfirm = {
                vm.deleteTravelPlan(target)
                deletingPlan = null
                if (subView == TravelPlanSubView.DETAIL && selectedPlanId == target.id) {
                    onChangeSubView(TravelPlanSubView.LIST, null, null)
                }
            },
            onDismiss = { deletingPlan = null }
        )
    }

    previewImage?.let { (path, title) ->
        ImagePreviewDialog(pathOrUri = path, title = title) { previewImage = null }
    }

    reminderTargetPlan?.let { plan ->
        val allReminders by vm.reminders.collectAsState()
        val existingTripReminder = remember(allReminders, plan.id) {
            allReminders.firstOrNull { it.sourceModule == "TRAVEL" && it.sourceId == plan.id }
        }
        val defaultTrigger = remember(plan.id) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = plan.startDateMillis
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val now = System.currentTimeMillis()
            if (cal.timeInMillis > now + 60_000L) cal.timeInMillis else now + 3_600_000L
        }
        UnifiedReminderEditorDialog(
            dialogTitle = "Trip Reminder",
            initialTitle = existingTripReminder?.title ?: "Trip: ${plan.planName}",
            initialDescription = existingTripReminder?.description ?: listOf(plan.destinationName, plan.country).filter { it.isNotBlank() }.joinToString(", "),
            initialConfig = if (existingTripReminder != null) {
                ReminderConfigState.fromEntity(existingTripReminder)
            } else {
                ReminderConfigState(
                    isEnabled = true,
                    triggerAtMillis = defaultTrigger,
                    priority = plan.priority,
                    repeatRule = "NONE"
                )
            },
            sourceModule = "TRAVEL",
            use24Hour = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onSave = { title, desc, cfg ->
                vm.saveTravelPlanReminder(plan, title, desc, cfg.toRequest())
                reminderTargetPlan = null
            },
            onDismiss = { reminderTargetPlan = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelPlanSummaryCard(
    plan: TravelPlanEntity,
    datePattern: String,
    isBangla: Boolean,
    placesCount: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val hasCover = remember(plan.coverImagePath) {
        plan.coverImagePath.isNotBlank() && File(plan.coverImagePath).exists()
    }
    AureliaCard(
        onClick = onOpen,
        modifier = Modifier.testTag("travel_plan_card_${plan.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasCover) {
                AsyncImage(
                    model = File(plan.coverImagePath),
                    contentDescription = plan.planName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = plan.planName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    ReminderPriorityBadge(plan.priority)
                }
                Text(
                    text = listOf(plan.destinationName, plan.country).filter { it.isNotBlank() }.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${DateUtils.formatDate(plan.startDateMillis, datePattern, isBangla)} – ${DateUtils.formatDate(plan.endDateMillis, datePattern, isBangla)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val meta = buildList {
                    if (plan.destinationType.isNotBlank()) add(plan.destinationType)
                    add("${plan.travelersCount} traveler${if (plan.travelersCount == 1) "" else "s"}")
                    if (plan.estimatedBudget.isNotBlank()) add(plan.estimatedBudget)
                    if (placesCount > 0) add("$placesCount places")
                }
                Text(
                    text = meta.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(onClick = onOpen) { Text("View Details", maxLines = 1, softWrap = false) }
            TextButton(onClick = onEdit) { Text("Edit", maxLines = 1, softWrap = false) }
            TextButton(onClick = onDelete) {
                Text("Delete", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelPlanDetailView(
    plan: TravelPlanEntity,
    places: List<String>,
    datePattern: String,
    isBangla: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onSetReminder: () -> Unit,
    onDelete: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val hasCover = remember(plan.coverImagePath) {
        plan.coverImagePath.isNotBlank() && File(plan.coverImagePath).exists()
    }
    val daySpan = remember(plan.startDateMillis, plan.endDateMillis) {
        (DateUtils.daysBetween(plan.startDateMillis, plan.endDateMillis) + 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("travel_plan_detail_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasCover) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onPreviewImage(plan.coverImagePath) }
                ) {
                    AsyncImage(
                        model = File(plan.coverImagePath),
                        contentDescription = plan.planName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Tap to preview", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Destination Overview
        item {
            AureliaCard(containerColor = palette.signaturePinkSurface.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(plan.planName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(
                            listOf(plan.destinationName, plan.country).filter { it.isNotBlank() }.joinToString(", "),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    ReminderPriorityBadge(plan.priority)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(onClick = {}, label = { Text(plan.destinationType.ifBlank { "Trip" }) })
                    AssistChip(
                        onClick = {},
                        label = { Text("${plan.travelersCount} Traveler${if (plan.travelersCount == 1) "" else "s"}") }
                    )
                    AssistChip(onClick = {}, label = { Text("$daySpan Day${if (daySpan == 1) "" else "s"}") })
                }
                if (plan.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(plan.description, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Travel Dates & Priority & Budget
        item {
            AureliaCard {
                Text("Travel Dates, Priority & Budget", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                DetailRow(icon = Icons.Default.DateRange, label = "Start Date", value = DateUtils.formatDate(plan.startDateMillis, datePattern, isBangla))
                DetailRow(icon = Icons.Default.Event, label = "End Date", value = DateUtils.formatDate(plan.endDateMillis, datePattern, isBangla))
                DetailRow(icon = Icons.Default.Flag, label = "Priority", value = plan.priority.lowercase().replaceFirstChar { it.uppercase() })
                if (plan.estimatedBudget.isNotBlank()) {
                    DetailRow(icon = Icons.Default.AccountBalanceWallet, label = "Estimated Budget", value = plan.estimatedBudget)
                }
            }
        }

        // Accommodation & Transportation
        if (plan.accommodationDetails.isNotBlank() || plan.transportationDetails.isNotBlank()) {
            item {
                AureliaCard {
                    Text("Accommodation & Transportation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (plan.accommodationDetails.isNotBlank()) {
                        DetailRow(icon = Icons.Default.Hotel, label = "Accommodation", value = plan.accommodationDetails)
                    }
                    if (plan.transportationDetails.isNotBlank()) {
                        DetailRow(icon = Icons.Default.DirectionsCar, label = "Transportation", value = plan.transportationDetails)
                    }
                }
            }
        }

        // Places to Visit
        if (places.isNotEmpty()) {
            item {
                AureliaCard {
                    Text("Places to Visit (${places.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        places.forEach { place ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(place, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Personal Notes
        if (plan.personalNotes.isNotBlank()) {
            item {
                AureliaCard {
                    Text("Personal Notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(plan.personalNotes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Actions
        item {
            AureliaCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.testTag("travel_plan_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.edit, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onSetReminder,
                        modifier = Modifier.testTag("travel_plan_reminder_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Trip Reminder", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onDuplicate) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.duplicate, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("travel_plan_delete_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.delete, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelPlanEditorView(
    vm: AureliaViewModel,
    initialPlan: TravelPlanEntity?,
    datePattern: String,
    isBangla: Boolean,
    onSaved: (Long) -> Unit,
    onCancel: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val existingId = initialPlan?.id ?: 0L

    var planName by remember(initialPlan) { mutableStateOf(initialPlan?.planName ?: "") }
    var destinationName by remember(initialPlan) { mutableStateOf(initialPlan?.destinationName ?: "") }
    var country by remember(initialPlan) { mutableStateOf(initialPlan?.country ?: "") }
    var destinationType by remember(initialPlan) { mutableStateOf(initialPlan?.destinationType ?: "Beach") }
    var description by remember(initialPlan) { mutableStateOf(initialPlan?.description ?: "") }
    var startDateMillis by remember(initialPlan) {
        mutableStateOf(initialPlan?.startDateMillis ?: DateUtils.addDays(System.currentTimeMillis(), 7))
    }
    var endDateMillis by remember(initialPlan) {
        mutableStateOf(initialPlan?.endDateMillis ?: DateUtils.addDays(System.currentTimeMillis(), 10))
    }
    var priority by remember(initialPlan) { mutableStateOf(initialPlan?.priority ?: "MEDIUM") }
    var estimatedBudget by remember(initialPlan) { mutableStateOf(initialPlan?.estimatedBudget ?: "") }
    var travelersText by remember(initialPlan) { mutableStateOf((initialPlan?.travelersCount ?: 1).toString()) }
    var accommodation by remember(initialPlan) { mutableStateOf(initialPlan?.accommodationDetails ?: "") }
    var transportation by remember(initialPlan) { mutableStateOf(initialPlan?.transportationDetails ?: "") }
    var placesToVisit by remember(initialPlan) {
        mutableStateOf(
            if (initialPlan != null) vm.parsePlacesToVisit(initialPlan.placesToVisitJson) else emptyList()
        )
    }
    var newPlaceInput by remember { mutableStateOf("") }
    var personalNotes by remember(initialPlan) { mutableStateOf(initialPlan?.personalNotes ?: "") }
    var coverImagePath by remember(initialPlan) { mutableStateOf(initialPlan?.coverImagePath ?: "") }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val initialPlaces = remember(initialPlan) {
        if (initialPlan != null) vm.parsePlacesToVisit(initialPlan.placesToVisitJson) else emptyList()
    }
    val hasChanges = planName != (initialPlan?.planName ?: "") ||
        destinationName != (initialPlan?.destinationName ?: "") ||
        country != (initialPlan?.country ?: "") ||
        description != (initialPlan?.description ?: "") ||
        estimatedBudget != (initialPlan?.estimatedBudget ?: "") ||
        accommodation != (initialPlan?.accommodationDetails ?: "") ||
        transportation != (initialPlan?.transportationDetails ?: "") ||
        personalNotes != (initialPlan?.personalNotes ?: "") ||
        coverImagePath != (initialPlan?.coverImagePath ?: "") ||
        placesToVisit != initialPlaces

    val requestCancel: () -> Unit = {
        if (hasChanges) showDiscardDialog = true else onCancel()
    }

    BackHandler {
        requestCancel()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.importClothingPhoto(uri) { localPath ->
                coverImagePath = localPath
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("travel_plan_editor"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (existingId == 0L) s.createTravelPlan else "Edit Travel Plan",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = planName,
            onValueChange = { planName = it; validationError = null },
            label = { Text("Travel Plan Name *") },
            placeholder = { Text("e.g., Winter Escape to Sajek") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("travel_plan_name_input")
        )

        OutlinedTextField(
            value = destinationName,
            onValueChange = { destinationName = it; validationError = null },
            label = { Text("Destination Name *") },
            placeholder = { Text("e.g., Sajek Valley") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("travel_plan_dest_input")
        )

        OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            label = { Text("Country (Optional)") },
            placeholder = { Text("e.g., Bangladesh") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("travel_plan_country_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Destination Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            val types = listOf("Beach", "Mountain", "Nature", "City", "Heritage", "Resort", "Adventure", "Spiritual")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                types.forEach { t ->
                    FilterChip(
                        selected = destinationType == t,
                        onClick = { destinationType = t },
                        label = { Text(t) }
                    )
                }
            }
        }

        // Start & End Date Pickers
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showStartDatePicker = true },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("travel_plan_start_date_btn")
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text("Start Date", style = MaterialTheme.typography.labelSmall)
                    Text(DateUtils.formatDate(startDateMillis, datePattern, isBangla), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = { showEndDatePicker = true },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("travel_plan_end_date_btn")
            ) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text("End Date", style = MaterialTheme.typography.labelSmall)
                    Text(DateUtils.formatDate(endDateMillis, datePattern, isBangla), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Priority selector (High / Medium / Low)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(s.priorityLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("HIGH", s.priorityHigh, MaterialTheme.colorScheme.error),
                    Triple("MEDIUM", s.priorityMedium, MaterialTheme.colorScheme.primary),
                    Triple("LOW", s.priorityLow, MaterialTheme.colorScheme.tertiary)
                ).forEach { (key, label, accent) ->
                    val selected = priority == key
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { priority = key }
                            .testTag("travel_plan_priority_$key")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = estimatedBudget,
                onValueChange = { estimatedBudget = it },
                label = { Text("Estimated Budget") },
                placeholder = { Text("e.g., 15,000 BDT") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("travel_plan_budget_input")
            )
            OutlinedTextField(
                value = travelersText,
                onValueChange = { travelersText = it.filter(Char::isDigit).take(2) },
                label = { Text("Travelers") },
                singleLine = true,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("travel_plan_travelers_input")
            )
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description / Travel Details") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = accommodation,
            onValueChange = { accommodation = it },
            label = { Text("Accommodation Details") },
            placeholder = { Text("Hotel, resort, check-in info") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = transportation,
            onValueChange = { transportation = it },
            label = { Text("Transportation Details") },
            placeholder = { Text("Flight, train, bus, car rental") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Places to Visit list
        AureliaCard {
            Text("Places to Visit (${placesToVisit.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newPlaceInput,
                    onValueChange = { newPlaceInput = it },
                    placeholder = { Text("Add a spot or attraction") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("travel_plan_add_place_input")
                )
                FilledTonalButton(
                    onClick = {
                        val trimmed = newPlaceInput.trim()
                        if (trimmed.isNotBlank() && trimmed !in placesToVisit) {
                            placesToVisit = placesToVisit + trimmed
                            newPlaceInput = ""
                        }
                    },
                    modifier = Modifier.testTag("travel_plan_add_place_btn")
                ) {
                    Text(s.add)
                }
            }
            if (placesToVisit.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    placesToVisit.forEach { place ->
                        InputChip(
                            selected = false,
                            onClick = { placesToVisit = placesToVisit - place },
                            label = { Text(place) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = personalNotes,
            onValueChange = { personalNotes = it },
            label = { Text("Personal Notes & Packing Ideas") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Optional Photo / Cover Image
        AureliaCard {
            Text("Optional Cover Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            if (coverImagePath.isNotBlank() && File(coverImagePath).exists()) {
                AsyncImage(
                    model = File(coverImagePath),
                    contentDescription = "Trip Cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(8.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.testTag("travel_plan_pick_cover_btn")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (coverImagePath.isBlank()) "Choose Cover Photo" else "Change Photo", maxLines = 1, softWrap = false)
                }
                if (coverImagePath.isNotBlank()) {
                    TextButton(onClick = { coverImagePath = "" }) {
                        Text("Remove Photo", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        validationError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = requestCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text(s.cancel)
            }
            Button(
                enabled = !isSaving,
                onClick = {
                    if (planName.isBlank() || destinationName.isBlank()) {
                        validationError = "Please enter both a Travel Plan Name and Destination Name."
                        return@Button
                    }
                    if (endDateMillis < startDateMillis) {
                        validationError = "End date cannot be earlier than start date."
                        return@Button
                    }
                    isSaving = true
                    val entity = (initialPlan ?: TravelPlanEntity(
                        planName = planName.trim(),
                        destinationName = destinationName.trim()
                    )).copy(
                        id = existingId,
                        planName = planName.trim(),
                        destinationName = destinationName.trim(),
                        country = country.trim(),
                        destinationType = destinationType.trim().ifBlank { "Trip" },
                        description = description.trim(),
                        startDateMillis = startDateMillis,
                        endDateMillis = endDateMillis,
                        priority = priority,
                        estimatedBudget = estimatedBudget.trim(),
                        travelersCount = travelersText.toIntOrNull()?.coerceIn(1, 50) ?: 1,
                        accommodationDetails = accommodation.trim(),
                        transportationDetails = transportation.trim(),
                        placesToVisitJson = vm.encodePlacesToVisit(placesToVisit),
                        personalNotes = personalNotes.trim(),
                        coverImagePath = coverImagePath
                    )
                    vm.saveTravelPlan(entity) { savedId ->
                        isSaving = false
                        onSaved(savedId)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_travel_plan_btn")
            ) {
                Text(s.save)
            }
        }

        Spacer(Modifier.height(32.dp))
    }

    if (showStartDatePicker) {
        AureliaDatePickerModal(
            initialMillis = startDateMillis,
            onDateSelected = { picked ->
                startDateMillis = picked
                if (endDateMillis < picked) endDateMillis = picked
                validationError = null
            },
            onDismiss = { showStartDatePicker = false }
        )
    }

    if (showEndDatePicker) {
        AureliaDatePickerModal(
            initialMillis = endDateMillis,
            onDateSelected = { picked ->
                endDateMillis = picked
                validationError = null
            },
            onDismiss = { showEndDatePicker = false }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Changes?") },
            text = { Text("You have unsaved edits to this travel plan. Discard them?") },
            confirmButton = {
                Button(
                    onClick = { showDiscardDialog = false; onCancel() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            }
        )
    }
}
