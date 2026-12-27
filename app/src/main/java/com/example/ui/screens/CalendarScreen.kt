package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.data.local.CalendarEventEntity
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
import com.example.ui.components.UnifiedReminderSection
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.AureliaStickerArt
import com.example.ui.theme.FloralCornerOrnament
import com.example.ui.theme.LocalAppStickersEnabled
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.util.Calendar

private val calendarCategories = listOf(
    "Personal", "Birthday", "Anniversary", "Important Date",
    "Appointment", "Travel Plan", "Special Event", "Custom"
)

private enum class CalendarDecorStyleOption(
    val id: String,
    val label: String,
    val cardTop: Color,
    val cardBottom: Color,
    val accent: Color,
    val border: Color,
    val defaultSticker: AureliaSticker
) {
    BLUSH_FLORAL("BLUSH_FLORAL", "Blush Floral", Color(0xFFFFF0F6), Color(0xFFFFF8FB), Color(0xFFE05297), Color(0xFFF7C5DD), AureliaSticker.ROSE),
    ROSE_FAIRYTALE("ROSE_FAIRYTALE", "Rose Fairytale", Color(0xFFFFE6F1), Color(0xFFFFF4F9), Color(0xFFC23B75), Color(0xFFF2AFCF), AureliaSticker.PRINCESS),
    POWDER_PEARL("POWDER_PEARL", "Powder Pearl", Color(0xFFFFF4F8), Color(0xFFFFFCFD), Color(0xFFD66A9E), Color(0xFFF3D5E3), AureliaSticker.BOW),
    MINIMAL_PINK("MINIMAL_PINK", "Minimal Pink", Color(0xFFFFF7FA), Color(0xFFFFFFFF), Color(0xFFD94F8C), Color(0xFFF6D7E5), AureliaSticker.BUTTERFLY);

    companion object {
        fun fromId(id: String): CalendarDecorStyleOption = entries.find { it.id == id } ?: BLUSH_FLORAL
    }
}

private fun categoryIconFor(category: String): ImageVector = when (category) {
    "Birthday" -> Icons.Default.Cake
    "Anniversary" -> Icons.Default.Favorite
    "Important Date" -> Icons.Default.Star
    "Appointment" -> Icons.Default.EventAvailable
    "Travel Plan" -> Icons.Default.Flight
    "Special Event" -> Icons.Default.Celebration
    else -> Icons.Default.AutoAwesome
}

private fun categoryTintFor(category: String, fallbackAccent: Color): Color = when (category) {
    "Birthday" -> Color(0xFFD84E8A)
    "Anniversary" -> Color(0xFFC93B54)
    "Important Date" -> Color(0xFFB5862A)
    "Appointment" -> Color(0xFF367AAD)
    "Travel Plan" -> Color(0xFF2B8762)
    "Special Event" -> Color(0xFF7B4BB7)
    else -> fallbackAccent
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    vm: AureliaViewModel,
    onBack: (() -> Unit)? = null
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val appStickersEnabled = LocalAppStickersEnabled.current
    val prefs by vm.preferences.collectAsState()
    val events by vm.calendarEvents.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val dayStickers by vm.calendarStickers.collectAsState()
    val isBangla = prefs.language.code == "bn"

    val decorStyle = CalendarDecorStyleOption.fromId(prefs.calendarDecorStyle)
    val showDecor = appStickersEnabled && prefs.calendarStickersEnabled

    val stickerByDay = remember(dayStickers) {
        dayStickers.associate { it.dayKey to AureliaSticker.fromId(it.stickerId) }
    }

    var viewMode by remember(prefs.defaultCalendarView) { mutableStateOf(prefs.defaultCalendarView) }
    var anchorMonthCal by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDayMillis by remember { mutableStateOf(DateUtils.startOfDay(System.currentTimeMillis())) }
    var searchQuery by remember { mutableStateOf("") }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var detailEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showStickerPickerDialog by remember { mutableStateOf(false) }

    val jumpToToday: () -> Unit = {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        selectedDayMillis = today
        anchorMonthCal = Calendar.getInstance().apply { timeInMillis = today }
    }

    val filteredEvents = remember(events, searchQuery) {
        if (searchQuery.isBlank()) events
        else events.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val selectedDayKey = DateUtils.dayKeyFromMillis(selectedDayMillis)
    val selectedDaySticker = stickerByDay[selectedDayKey]

    val eventsForSelectedDay = remember(filteredEvents, selectedDayKey) {
        filteredEvents.filter { ev ->
            val key = DateUtils.dayKeyFromMillis(ev.dateMillis)
            key == selectedDayKey || (ev.isYearlyRecurring && key.substring(5) == selectedDayKey.substring(5))
        }.sortedWith(compareBy<CalendarEventEntity> { !it.isAllDay }.thenBy { it.startHour }.thenBy { it.startMinute })
    }

    val countdownEvents = remember(events) {
        val today = DateUtils.startOfDay(System.currentTimeMillis())
        events.filter { it.category == "Birthday" || it.category == "Anniversary" }
            .mapNotNull { ev ->
                val days = DateUtils.daysBetween(today, DateUtils.startOfDay(ev.dateMillis))
                if (days in 0..90) ev to days else null
            }
            .sortedBy { it.second }
            .take(4)
    }

    val anyDialogOpen = showEventDialog || showCustomizeDialog || showStickerPickerDialog || detailEvent != null
    BackHandler(enabled = anyDialogOpen) {
        when {
            showEventDialog -> showEventDialog = false
            detailEvent != null -> detailEvent = null
            showStickerPickerDialog -> showStickerPickerDialog = false
            showCustomizeDialog -> showCustomizeDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        containerColor = decorStyle.cardTop.copy(alpha = 0.48f),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEvent = null
                    showEventDialog = true
                },
                containerColor = decorStyle.accent,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_calendar_event_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.addEvent)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AureliaTopBar(
                title = s.calendar,
                subtitle = DateUtils.formatDate(anchorMonthCal.timeInMillis, "MMMM yyyy", isBangla),
                onBack = onBack,
                actions = {
                    TextButton(
                        onClick = jumpToToday,
                        modifier = Modifier.testTag("calendar_today_btn")
                    ) {
                        Text(s.today, color = decorStyle.accent, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = { showCustomizeDialog = true },
                        modifier = Modifier.testTag("calendar_customize_btn")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = "Customize Pink Calendar", tint = decorStyle.accent)
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("calendar_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Signature Soft-Pink Planner Hero Card (Strict Non-Colliding Sticker Column)
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = decorStyle.cardTop),
                        border = BorderStroke(1.dp, decorStyle.border),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(decorStyle.cardTop, decorStyle.cardBottom)))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_calendar_banner),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.22f,
                                modifier = Modifier.matchParentSize()
                            )
                            if (showDecor && decorStyle != CalendarDecorStyleOption.MINIMAL_PINK) {
                                FloralCornerOrnament(
                                    modifier = Modifier.matchParentSize(),
                                    color = decorStyle.accent.copy(alpha = 0.14f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateUtils.formatDate(selectedDayMillis, "EEEE, dd MMMM yyyy", isBangla),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${eventsForSelectedDay.size} event(s) • ${decorStyle.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = decorStyle.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showStickerPickerDialog = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("calendar_pin_sticker_btn")
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = decorStyle.accent)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (selectedDaySticker == null) "Add Date Sticker" else "Change Sticker",
                                                style = MaterialTheme.typography.labelSmall,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                if (showDecor) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, decorStyle.border),
                                        modifier = Modifier.size(68.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                            AureliaStickerArt(
                                                sticker = selectedDaySticker ?: decorStyle.defaultSticker,
                                                size = 54.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // View Switcher (Month / Week / Day / Agenda) — FlowRow prevents any clipping
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "MONTH" to s.monthlyView,
                            "WEEK" to s.weeklyView,
                            "DAY" to s.dailyView,
                            "LIST" to s.listView
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = viewMode == key,
                                onClick = { viewMode = key },
                                label = { Text(label, softWrap = false) },
                                modifier = Modifier.testTag("cal_view_$key")
                            )
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(s.search) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Calendar Views
                when (viewMode) {
                    "MONTH" -> {
                        item {
                            val year = anchorMonthCal.get(Calendar.YEAR)
                            val month = anchorMonthCal.get(Calendar.MONTH)
                            val grid = remember(year, month, prefs.firstDaySunday) {
                                DateUtils.monthDaysGrid(year, month, prefs.firstDaySunday)
                            }
                            val eventsByDay = remember(filteredEvents) {
                                filteredEvents.groupBy { DateUtils.dayKeyFromMillis(it.dateMillis) }
                            }
                            val recurringMonthDays = remember(filteredEvents) {
                                filteredEvents.filter { it.isYearlyRecurring }
                                    .groupBy { DateUtils.dayKeyFromMillis(it.dateMillis).substring(5) }
                            }

                            AureliaCard(
                                containerColor = decorStyle.cardTop,
                                borderColor = decorStyle.border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            anchorMonthCal = (anchorMonthCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                                        },
                                        modifier = Modifier.testTag("cal_prev_month_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                                    }
                                    Text(
                                        text = DateUtils.formatDate(anchorMonthCal.timeInMillis, "MMMM yyyy", isBangla),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            anchorMonthCal = (anchorMonthCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                                        },
                                        modifier = Modifier.testTag("cal_next_month_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                                    }
                                }

                                val dayHeaders = if (prefs.firstDaySunday) {
                                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                                } else {
                                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    dayHeaders.forEach { h ->
                                        Text(
                                            text = h,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = decorStyle.accent,
                                            modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                                        )
                                    }
                                }

                                grid.chunked(7).forEach { week ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        week.forEach { dayMs ->
                                            if (dayMs == null) {
                                                Spacer(Modifier.weight(1f).height(52.dp))
                                            } else {
                                                val key = DateUtils.dayKeyFromMillis(dayMs)
                                                val isSelected = key == selectedDayKey
                                                val isToday = key == DateUtils.todayKey()
                                                val dayEvents = (eventsByDay[key].orEmpty() + recurringMonthDays[key.substring(5)].orEmpty()).distinctBy { it.id }
                                                val pinnedSticker = if (showDecor) stickerByDay[key] else null
                                                val dayNum = Calendar.getInstance().apply { timeInMillis = dayMs }.get(Calendar.DAY_OF_MONTH)

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(52.dp)
                                                        .padding(2.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            when {
                                                                isSelected -> decorStyle.accent
                                                                isToday -> decorStyle.border.copy(alpha = 0.55f)
                                                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                                            }
                                                        )
                                                        .clickable { selectedDayMillis = dayMs }
                                                ) {
                                                    // Non-colliding tiny corner sticker at TopEnd
                                                    if (pinnedSticker != null) {
                                                        AureliaStickerArt(
                                                            sticker = pinnedSticker,
                                                            size = 14.dp,
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(2.dp)
                                                        )
                                                    }
                                                    // Day number centered cleanly
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.align(Alignment.Center)
                                                    )
                                                    // Category color dots at BottomCenter
                                                    if (dayEvents.isNotEmpty()) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .padding(bottom = 4.dp)
                                                        ) {
                                                            dayEvents.take(3).forEach { ev ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) Color.White
                                                                            else categoryTintFor(ev.category, decorStyle.accent)
                                                                        )
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "WEEK" -> {
                        item {
                            val weekDays = remember(selectedDayMillis, prefs.firstDaySunday) {
                                DateUtils.weekDaysFor(selectedDayMillis, prefs.firstDaySunday)
                            }
                            AureliaCard(
                                containerColor = decorStyle.cardTop,
                                borderColor = decorStyle.border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            selectedDayMillis = DateUtils.addDays(selectedDayMillis, -7)
                                            anchorMonthCal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
                                        },
                                        modifier = Modifier.testTag("cal_prev_week_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                                    }
                                    Text(
                                        text = "${DateUtils.formatDate(weekDays.first(), "dd MMM", isBangla)} – ${DateUtils.formatDate(weekDays.last(), "dd MMM yyyy", isBangla)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = {
                                            selectedDayMillis = DateUtils.addDays(selectedDayMillis, 7)
                                            anchorMonthCal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
                                        },
                                        modifier = Modifier.testTag("cal_next_week_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    weekDays.forEach { d ->
                                        val key = DateUtils.dayKeyFromMillis(d)
                                        val isSel = key == selectedDayKey
                                        val count = filteredEvents.count {
                                            DateUtils.dayKeyFromMillis(it.dateMillis) == key ||
                                                (it.isYearlyRecurring && DateUtils.dayKeyFromMillis(it.dateMillis).substring(5) == key.substring(5))
                                        }
                                        val sticker = if (showDecor) stickerByDay[key] else null
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSel) decorStyle.accent else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (isSel) decorStyle.accent else decorStyle.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedDayMillis = d }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    DateUtils.formatDate(d, "EEE", isBangla),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    DateUtils.formatDate(d, "dd", isBangla),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (sticker != null) {
                                                    AureliaStickerArt(sticker = sticker, size = 14.dp)
                                                } else if (count > 0) {
                                                    Box(
                                                        Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSel) Color.White else decorStyle.accent)
                                                    )
                                                } else {
                                                    Spacer(Modifier.height(6.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "DAY" -> {
                        item {
                            AureliaCard(
                                containerColor = decorStyle.cardTop,
                                borderColor = decorStyle.border,
                                modifier = Modifier.testTag("cal_daily_view_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            selectedDayMillis = DateUtils.addDays(selectedDayMillis, -1)
                                            anchorMonthCal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
                                        },
                                        modifier = Modifier.testTag("cal_prev_day_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = DateUtils.formatDate(selectedDayMillis, "EEEE", isBangla),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = decorStyle.accent
                                        )
                                        Text(
                                            text = DateUtils.formatDate(selectedDayMillis, "dd MMMM yyyy", isBangla),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedDayMillis = DateUtils.addDays(selectedDayMillis, 1)
                                            anchorMonthCal = Calendar.getInstance().apply { timeInMillis = selectedDayMillis }
                                        },
                                        modifier = Modifier.testTag("cal_next_day_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = decorStyle.border)

                                val blocks = listOf(
                                    "All Day" to eventsForSelectedDay.filter { it.isAllDay },
                                    "Morning (06:00 – 11:59)" to eventsForSelectedDay.filter { !it.isAllDay && it.startHour < 12 },
                                    "Afternoon (12:00 – 16:59)" to eventsForSelectedDay.filter { !it.isAllDay && it.startHour in 12..16 },
                                    "Evening (17:00 – 23:59)" to eventsForSelectedDay.filter { !it.isAllDay && it.startHour >= 17 }
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    blocks.forEach { (slotLabel, slotEvents) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            border = BorderStroke(1.dp, decorStyle.border.copy(alpha = 0.7f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = slotLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = decorStyle.accent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (slotEvents.isEmpty()) {
                                                    Text(
                                                        text = "Open schedule",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    Spacer(Modifier.height(4.dp))
                                                    slotEvents.forEach { ev ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable { detailEvent = ev }
                                                                .padding(vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                categoryIconFor(ev.category),
                                                                contentDescription = null,
                                                                tint = categoryTintFor(ev.category, decorStyle.accent),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                text = ev.title,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Medium,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (!ev.isAllDay) {
                                                                Text(
                                                                    text = DateUtils.formatTime(ev.startHour, ev.startMinute, prefs.use24HourTime),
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
                                }
                            }
                        }
                    }
                }

                // Birthday & Anniversary Countdowns
                if (countdownEvents.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Birthday & Anniversary Countdowns")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(countdownEvents, key = { it.first.id }) { (ev, daysLeft) ->
                                AureliaCard(
                                    onClick = { detailEvent = ev },
                                    modifier = Modifier.width(190.dp),
                                    containerColor = decorStyle.cardTop,
                                    borderColor = decorStyle.border
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            categoryIconFor(ev.category),
                                            contentDescription = null,
                                            tint = categoryTintFor(ev.category, decorStyle.accent),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(ev.category, style = MaterialTheme.typography.labelSmall, color = decorStyle.accent)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (daysLeft == 0) "Today!" else "In $daysLeft day(s)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Event List (for selected day or all in Agenda mode)
                val listToShow = if (viewMode == "LIST") filteredEvents else eventsForSelectedDay
                item {
                    SectionHeader(
                        title = if (viewMode == "LIST") "Agenda (${listToShow.size})" else "Events on ${DateUtils.formatDate(selectedDayMillis, "dd MMM", isBangla)}"
                    )
                }

                if (listToShow.isEmpty()) {
                    item {
                        AureliaEmptyState(
                            title = s.noDataTitle,
                            description = s.noDataDesc,
                            sticker = decorStyle.defaultSticker,
                            actionLabel = s.addEvent,
                            onAction = {
                                editingEvent = null
                                showEventDialog = true
                            }
                        )
                    }
                } else {
                    items(listToShow, key = { it.id }) { ev ->
                        val catTint = categoryTintFor(ev.category, decorStyle.accent)
                        AureliaCard(
                            onClick = { detailEvent = ev },
                            containerColor = decorStyle.cardTop.copy(alpha = 0.72f),
                            borderColor = decorStyle.border
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = catTint.copy(alpha = 0.14f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            categoryIconFor(ev.category),
                                            contentDescription = ev.category,
                                            tint = catTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                    val timeLabel = if (ev.isAllDay) "All Day"
                                    else "${DateUtils.formatTime(ev.startHour, ev.startMinute, prefs.use24HourTime)} - ${DateUtils.formatTime(ev.endHour, ev.endMinute, prefs.use24HourTime)}"
                                    Text(
                                        "${ev.category} • ${DateUtils.formatDate(ev.dateMillis, prefs.dateFormatPattern, isBangla)} • $timeLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (ev.description.isNotBlank()) {
                                        Text(ev.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { vm.createTaskFromEvent(ev) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.createTaskFromEvent, style = MaterialTheme.typography.labelSmall, softWrap = false)
                                }
                                TextButton(onClick = {
                                    vm.saveCalendarEvent(ev.copy(id = 0L, title = "${ev.title} (Copy)", linkedTaskId = null, reminderId = null), false)
                                }) { Text(s.duplicate, style = MaterialTheme.typography.labelSmall, softWrap = false) }
                                TextButton(onClick = {
                                    editingEvent = ev
                                    showEventDialog = true
                                }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, softWrap = false) }
                                TextButton(onClick = { vm.deleteCalendarEvent(ev) }) {
                                    Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, softWrap = false)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    // Event Details Dialog
    detailEvent?.let { ev ->
        AlertDialog(
            onDismissRequest = { detailEvent = null },
            title = { Text(ev.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category: ${ev.category}", style = MaterialTheme.typography.bodyMedium)
                    Text("Date: ${DateUtils.formatDate(ev.dateMillis, prefs.dateFormatPattern, isBangla)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        if (ev.isAllDay) "Time: All Day"
                        else "Time: ${DateUtils.formatTime(ev.startHour, ev.startMinute, prefs.use24HourTime)} - ${DateUtils.formatTime(ev.endHour, ev.endMinute, prefs.use24HourTime)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (ev.isYearlyRecurring) Text("Repeats Yearly", style = MaterialTheme.typography.labelMedium, color = decorStyle.accent)
                    val linkedRem = ev.reminderId?.let { rId -> reminders.find { it.id == rId } }
                    if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Reminder Active", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            ReminderPriorityBadge(linkedRem.priority)
                        }
                    }
                    if (ev.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(ev.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    editingEvent = ev
                    detailEvent = null
                    showEventDialog = true
                }) { Text(s.edit) }
            },
            dismissButton = {
                TextButton(onClick = { detailEvent = null }) { Text(s.close) }
            }
        )
    }

    // Pink Calendar Appearance Customize Dialog
    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Pink Calendar Customization") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Soft-Pink Theme Style", style = MaterialTheme.typography.titleSmall)
                    CalendarDecorStyleOption.entries.forEach { opt ->
                        val selected = prefs.calendarDecorStyle == opt.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = opt.cardTop,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) opt.accent else opt.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.setCalendarDecorStyle(opt.id) }
                                .testTag("cal_style_${opt.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AureliaStickerArt(sticker = opt.defaultSticker, size = 28.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(opt.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = opt.accent)
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Stickers & Flowers", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.calendarStickersEnabled,
                            onCheckedChange = { vm.setCalendarStickersEnabled(it) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCustomizeDialog = false }) { Text(s.close) }
            }
        )
    }

    // Pin Decorative Sticker to Date Dialog
    if (showStickerPickerDialog) {
        AlertDialog(
            onDismissRequest = { showStickerPickerDialog = false },
            title = { Text("Pin Sticker for ${DateUtils.formatDate(selectedDayMillis, "dd MMM", isBangla)}") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AureliaSticker.entries.forEach { sticker ->
                        val selected = selectedDaySticker == sticker
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) decorStyle.cardTop else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) decorStyle.accent else decorStyle.border),
                            modifier = Modifier
                                .clickable {
                                    vm.setCalendarDaySticker(selectedDayKey, sticker.id)
                                    showStickerPickerDialog = false
                                }
                                .testTag("pick_sticker_${sticker.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AureliaStickerArt(sticker = sticker, size = 40.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(sticker.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (selectedDaySticker != null) {
                    TextButton(onClick = {
                        vm.setCalendarDaySticker(selectedDayKey, null)
                        showStickerPickerDialog = false
                    }) { Text("Remove Sticker", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showStickerPickerDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showEventDialog) {
        val linkedReminder = editingEvent?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        CalendarEventDialog(
            initial = editingEvent,
            linkedReminder = linkedReminder,
            defaultDateMillis = selectedDayMillis,
            existingEvents = events,
            use24HourTime = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onDismiss = { showEventDialog = false },
            onSave = { ev, reminderRequest ->
                vm.saveCalendarEvent(ev, reminderRequest)
                showEventDialog = false
            }
        )
    }
}

@Composable
private fun CalendarEventDialog(
    initial: CalendarEventEntity?,
    linkedReminder: ReminderEntity?,
    defaultDateMillis: Long,
    existingEvents: List<CalendarEventEntity>,
    use24HourTime: Boolean,
    dateFormatPattern: String,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity, LinkedReminderRequest) -> Unit
) {
    val s = LocalAureliaStrings.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var dateMillis by remember { mutableStateOf(initial?.dateMillis ?: defaultDateMillis) }
    var startHour by remember { mutableStateOf((initial?.startHour ?: 10).toString()) }
    var startMinute by remember { mutableStateOf((initial?.startMinute ?: 0).toString()) }
    var endHour by remember { mutableStateOf((initial?.endHour ?: 11).toString()) }
    var endMinute by remember { mutableStateOf((initial?.endMinute ?: 0).toString()) }
    var isAllDay by remember { mutableStateOf(initial?.isAllDay ?: false) }
    var isYearly by remember { mutableStateOf(initial?.isYearlyRecurring ?: false) }

    val initialSh = initial?.startHour ?: 10
    val initialSm = initial?.startMinute ?: 0
    val defaultEventTrigger = DateUtils.combineDayAndTime(initial?.dateMillis ?: defaultDateMillis, initialSh, initialSm)
    var reminderState by remember(initial, linkedReminder) {
        mutableStateOf(
            ReminderConfigState.fromEntity(
                entity = linkedReminder,
                fallbackTriggerMillis = defaultEventTrigger,
                defaultRepeat = if (initial?.isYearlyRecurring == true) "YEARLY" else "NONE"
            )
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val sh = startHour.toIntOrNull()?.coerceIn(0, 23) ?: 10
    val sm = startMinute.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val hasConflict = remember(dateMillis, sh, isAllDay, existingEvents) {
        if (isAllDay) false
        else existingEvents.any {
            it.id != (initial?.id ?: -1L) &&
                DateUtils.dayKeyFromMillis(it.dateMillis) == DateUtils.dayKeyFromMillis(dateMillis) &&
                !it.isAllDay && it.startHour == sh
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.addEvent else s.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Event Title*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(calendarCategories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (cat == "Birthday" || cat == "Anniversary") isYearly = true
                            },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).testTag("event_date_picker_btn")
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateUtils.formatDate(dateMillis, dateFormatPattern, isBangla), maxLines = 1, softWrap = false)
                    }
                    if (!isAllDay) {
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            modifier = Modifier.weight(1f).testTag("event_time_picker_btn")
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                DateUtils.formatTime(sh, sm, use24HourTime),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (!isAllDay) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = startHour,
                            onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                            label = { Text("Start Hr") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = startMinute,
                            onValueChange = { startMinute = it.filter(Char::isDigit).take(2) },
                            label = { Text("Min") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endHour,
                            onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                            label = { Text("End Hr") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (hasConflict) {
                    Text(
                        "Time conflict notice: another event exists at ${sh}:00 on this date.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isAllDay, onCheckedChange = { isAllDay = it })
                    Text("All-day", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Checkbox(checked = isYearly, onCheckedChange = { isYearly = it })
                    Text("Yearly", style = MaterialTheme.typography.bodySmall)
                }
                UnifiedReminderSection(
                    state = reminderState,
                    onStateChange = { reminderState = it; errorMsg = null },
                    use24Hour = use24HourTime,
                    dateFormatPattern = dateFormatPattern,
                    isBangla = isBangla,
                    allowYearlyRepeat = true,
                    testTagPrefix = "event_reminder"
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
                    val ev = (initial ?: CalendarEventEntity(title = title.trim(), dateMillis = dateMillis)).copy(
                        title = title.trim(),
                        description = description.trim(),
                        dateMillis = dateMillis,
                        startHour = sh,
                        startMinute = sm,
                        endHour = endHour.toIntOrNull()?.coerceIn(0, 23) ?: (sh + 1).coerceAtMost(23),
                        endMinute = endMinute.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                        isAllDay = isAllDay,
                        category = category,
                        isYearlyRecurring = isYearly
                    )
                    onSave(ev, reminderState.toRequest())
                },
                modifier = Modifier.testTag("save_event_btn")
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )

    if (showDatePicker) {
        AureliaDatePickerModal(
            initialMillis = dateMillis,
            onDateSelected = {
                val cleanDay = DateUtils.startOfDay(it)
                dateMillis = cleanDay
                if (!reminderState.isEnabled && linkedReminder == null) {
                    reminderState = reminderState.copy(triggerAtMillis = DateUtils.combineDayAndTime(cleanDay, sh, sm))
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AureliaTimePickerModal(
            initialHour = sh,
            initialMinute = sm,
            is24Hour = use24HourTime,
            onTimeSelected = { h, m ->
                startHour = h.toString()
                startMinute = m.toString()
                endHour = ((h + 1) % 24).toString()
                endMinute = m.toString()
                if (!reminderState.isEnabled && linkedReminder == null) {
                    reminderState = reminderState.copy(triggerAtMillis = DateUtils.combineDayAndTime(dateMillis, h, m))
                }
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
