package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DateUtils
import com.example.data.local.TravelCatalog
import com.example.data.local.TravelDestination
import com.example.data.local.TravelMood
import com.example.data.local.TravelPlanEntity
import com.example.service.TravelSearchLaunchResult
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel

private enum class TravelSection { DISCOVERY, MY_PLANS }
private enum class TravelStep { MOOD, PREFERENCE, RESULTS, DETAIL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val savedIds by vm.savedTravelIds.collectAsState()
    val travelPlans by vm.travelPlans.collectAsState()
    val liveInfoMap by vm.liveTravelInfo.collectAsState()

    var activeSection by remember { mutableStateOf(TravelSection.DISCOVERY) }
    var currentStep by remember { mutableStateOf(TravelStep.MOOD) }
    var selectedMood by remember { mutableStateOf<TravelMood?>(null) }
    var withinBangladesh by remember { mutableStateOf(true) }
    var selectedDestination by remember { mutableStateOf<TravelDestination?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSavedOnly by remember { mutableStateOf(false) }
    var lastSearchStatusNote by remember { mutableStateOf<String?>(null) }

    var planSubView by remember { mutableStateOf(TravelPlanSubView.LIST) }
    var selectedPlanId by remember { mutableStateOf<Long?>(null) }
    var planDraftSeed by remember { mutableStateOf<TravelPlanEntity?>(null) }

    val isOnline = remember(currentStep, activeSection) { vm.isOnline() }

    val startPlanFromDestination: (TravelDestination) -> Unit = { dest ->
        val now = System.currentTimeMillis()
        planDraftSeed = TravelPlanEntity(
            planName = "${dest.name} Trip",
            destinationName = dest.name,
            country = dest.country,
            destinationType = dest.categoryLabel,
            description = dest.reasonForMood(selectedMood),
            startDateMillis = DateUtils.addDays(now, 7),
            endDateMillis = DateUtils.addDays(now, 10),
            priority = "MEDIUM",
            estimatedBudget = dest.estimatedBudgetNote,
            placesToVisitJson = vm.encodePlacesToVisit(dest.mainAttractions),
            personalNotes = dest.travelTips
        )
        selectedPlanId = null
        planSubView = TravelPlanSubView.EDITOR
        activeSection = TravelSection.MY_PLANS
    }

    val stepBack: () -> Unit = {
        lastSearchStatusNote = null
        when (activeSection) {
            TravelSection.DISCOVERY -> when (currentStep) {
                TravelStep.DETAIL -> currentStep = TravelStep.RESULTS
                TravelStep.RESULTS -> currentStep = TravelStep.PREFERENCE
                TravelStep.PREFERENCE -> currentStep = TravelStep.MOOD
                TravelStep.MOOD -> onBack()
            }
            TravelSection.MY_PLANS -> when (planSubView) {
                TravelPlanSubView.EDITOR -> {
                    if (selectedPlanId != null) planSubView = TravelPlanSubView.DETAIL
                    else planSubView = TravelPlanSubView.LIST
                    planDraftSeed = null
                }
                TravelPlanSubView.DETAIL -> {
                    planSubView = TravelPlanSubView.LIST
                    selectedPlanId = null
                }
                TravelPlanSubView.LIST -> onBack()
            }
        }
    }

    val canStepBackInternally = (activeSection == TravelSection.DISCOVERY && currentStep != TravelStep.MOOD) ||
        (activeSection == TravelSection.MY_PLANS && planSubView != TravelPlanSubView.LIST)

    BackHandler(enabled = canStepBackInternally) {
        stepBack()
    }

    val recommendations = remember(selectedMood, withinBangladesh, searchQuery, showSavedOnly, savedIds) {
        val base = if (showSavedOnly) {
            TravelCatalog.allDestinations.filter { it.id in savedIds }
        } else {
            TravelCatalog.recommendFor(selectedMood, withinBangladesh)
        }
        if (searchQuery.isBlank()) base
        else base.filter {
            it.name.contains(searchQuery, true) ||
                it.country.contains(searchQuery, true) ||
                it.categoryLabel.contains(searchQuery, true)
        }
    }

    LaunchedEffect(currentStep, selectedDestination?.id) {
        if (currentStep == TravelStep.DETAIL) {
            selectedDestination?.let { vm.refreshDestinationLiveInfo(it) }
        } else if (currentStep == TravelStep.RESULTS && vm.isOnline()) {
            recommendations.take(4).forEach { vm.refreshDestinationLiveInfo(it) }
        }
    }

    val launchMoodWebSearch: (TravelMood, Boolean, String) -> Unit = { mood, inBd, extra ->
        when (vm.openMoodTravelSearch(mood, inBd, extra)) {
            is TravelSearchLaunchResult.OpenedInChrome ->
                lastSearchStatusNote = "Opened Google search in Chrome for ${mood.title} destinations."
            is TravelSearchLaunchResult.OpenedInBrowser ->
                lastSearchStatusNote = "Opened Google search in your browser for ${mood.title} destinations."
            is TravelSearchLaunchResult.NoBrowserAvailable ->
                lastSearchStatusNote = "No browser app found on this device. Showing curated offline suggestions below."
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("travel_screen")) {
        AureliaTopBar(
            title = s.travelSuggestions,
            subtitle = when (activeSection) {
                TravelSection.DISCOVERY -> when (currentStep) {
                    TravelStep.MOOD -> s.howFeelingToday
                    TravelStep.PREFERENCE -> s.whereToTravel
                    TravelStep.RESULTS -> "${if (withinBangladesh) s.withinBangladesh else s.outsideBangladesh} • ${selectedMood?.title ?: "All"}"
                    TravelStep.DETAIL -> selectedDestination?.name ?: s.travelSuggestions
                }
                TravelSection.MY_PLANS -> when (planSubView) {
                    TravelPlanSubView.LIST -> "${travelPlans.size} saved offline trip${if (travelPlans.size == 1) "" else "s"}"
                    TravelPlanSubView.DETAIL -> travelPlans.firstOrNull { it.id == selectedPlanId }?.planName ?: s.myTravelPlansTab
                    TravelPlanSubView.EDITOR -> if (selectedPlanId != null) "Edit Travel Plan" else s.createTravelPlan
                }
            },
            onBack = stepBack,
            actions = {
                if (activeSection == TravelSection.DISCOVERY && savedIds.isNotEmpty() && currentStep != TravelStep.DETAIL) {
                    TextButton(
                        onClick = {
                            showSavedOnly = !showSavedOnly
                            if (showSavedOnly) currentStep = TravelStep.RESULTS
                        },
                        modifier = Modifier.testTag("travel_saved_toggle")
                    ) {
                        Icon(
                            if (showSavedOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Saved (${savedIds.size})", maxLines = 1, softWrap = false)
                    }
                }
            }
        )

        val showTopSectionTabs = (activeSection == TravelSection.DISCOVERY && currentStep != TravelStep.DETAIL) ||
            (activeSection == TravelSection.MY_PLANS && planSubView == TravelPlanSubView.LIST)

        if (showTopSectionTabs) {
            TabRow(selectedTabIndex = if (activeSection == TravelSection.DISCOVERY) 0 else 1) {
                Tab(
                    selected = activeSection == TravelSection.DISCOVERY,
                    onClick = { activeSection = TravelSection.DISCOVERY },
                    text = { Text(s.travelDiscoveryTab, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("travel_tab_discovery")
                )
                Tab(
                    selected = activeSection == TravelSection.MY_PLANS,
                    onClick = { activeSection = TravelSection.MY_PLANS },
                    text = { Text("${s.myTravelPlansTab} (${travelPlans.size})", maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("travel_tab_plans")
                )
            }
        }

        if (activeSection == TravelSection.MY_PLANS) {
            MyTravelPlansSection(
                vm = vm,
                subView = planSubView,
                selectedPlanId = selectedPlanId,
                draftSeed = planDraftSeed,
                onChangeSubView = { nextSub, planId, seed ->
                    planSubView = nextSub
                    selectedPlanId = planId
                    planDraftSeed = seed
                }
            )
            return@Column
        }

        if (!isOnline) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth().testTag("travel_offline_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        "Offline mode — showing local curated travel ideas. Connect to internet for browser search & live weather.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        when (currentStep) {
            TravelStep.MOOD -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("travel_mood_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = palette.signaturePinkSurface),
                            border = BorderStroke(1.dp, palette.signaturePinkBorder)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    text = s.howFeelingToday,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Select one of ${TravelMood.entries.size} travel moods to explore curated places or search live ideas Inside or Outside Bangladesh.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val moodPairs = TravelMood.entries.chunked(2)
                    items(moodPairs) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { mood ->
                                MoodSelectionCard(
                                    mood = mood,
                                    selected = selectedMood == mood,
                                    onClick = {
                                        selectedMood = mood
                                        showSavedOnly = false
                                        currentStep = TravelStep.PREFERENCE
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }

            TravelStep.PREFERENCE -> {
                val activeMood = selectedMood ?: TravelMood.RELAXED_PEACEFUL
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("travel_preference_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        AureliaCard(containerColor = Color(activeMood.badgeColorHex).copy(alpha = 0.35f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = CircleShape, color = Color(activeMood.badgeColorHex), modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(activeMood.icon, contentDescription = null, tint = Color(0xFF2D1622))
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(activeMood.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${activeMood.focusType} • ${activeMood.subtitle}", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { currentStep = TravelStep.MOOD }) { Text("Change") }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = s.whereToTravel)
                    }

                    item {
                        DestinationScopeCard(
                            title = "1. ${s.withinBangladesh}",
                            subtitle = "Cox's Bazar, Sajek Valley, Sylhet, Sreemangal, Bandarban, Rangamati, Kuakata, Saint Martin's, Sundarbans & Old Dhaka",
                            imageRes = R.drawable.img_travel_bangladesh,
                            onClick = {
                                withinBangladesh = true
                                showSavedOnly = false
                                currentStep = TravelStep.RESULTS
                            },
                            testTag = "travel_scope_bangladesh"
                        )
                    }

                    item {
                        DestinationScopeCard(
                            title = "2. ${s.outsideBangladesh}",
                            subtitle = "Bali, Maldives, Switzerland, Japan, Thailand, Malaysia, Turkey, Nepal, Dubai, Italy, France & international icons",
                            imageRes = R.drawable.img_travel_world,
                            onClick = {
                                withinBangladesh = false
                                showSavedOnly = false
                                currentStep = TravelStep.RESULTS
                            },
                            testTag = "travel_scope_international"
                        )
                    }

                    item {
                        AureliaCard {
                            Text("Quick Online Travel Search", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        withinBangladesh = true
                                        launchMoodWebSearch(activeMood, true, "")
                                    },
                                    modifier = Modifier.testTag("search_bd_mood_btn")
                                ) {
                                    Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Search in Bangladesh", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        withinBangladesh = false
                                        launchMoodWebSearch(activeMood, false, "")
                                    },
                                    modifier = Modifier.testTag("search_intl_mood_btn")
                                ) {
                                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Search International", maxLines = 1, softWrap = false)
                                }
                            }
                            lastSearchStatusNote?.let { note ->
                                Spacer(Modifier.height(6.dp))
                                Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            TravelStep.RESULTS -> {
                val activeMood = selectedMood ?: TravelMood.RELAXED_PEACEFUL

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("travel_results_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Filter or add keyword (e.g., waterfall, luxury, budget)") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("travel_search_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = withinBangladesh && !showSavedOnly,
                                    onClick = { withinBangladesh = true; showSavedOnly = false },
                                    label = { Text(s.withinBangladesh) },
                                    modifier = Modifier.testTag("filter_bangladesh_chip")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = !withinBangladesh && !showSavedOnly,
                                    onClick = { withinBangladesh = false; showSavedOnly = false },
                                    label = { Text(s.outsideBangladesh) },
                                    modifier = Modifier.testTag("filter_international_chip")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = showSavedOnly,
                                    onClick = { showSavedOnly = !showSavedOnly },
                                    label = { Text("Saved (${savedIds.size})") }
                                )
                            }
                        }
                    }

                    // Mood-Based Online Travel Search CTA (user-friendly copy without exposing internal query strings)
                    item {
                        AureliaCard(containerColor = palette.signaturePinkSurface.copy(alpha = 0.7f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "${activeMood.title} • ${if (withinBangladesh) "Inside Bangladesh" else "International"}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Search live ${activeMood.title.lowercase()} destination ideas ${if (withinBangladesh) "within Bangladesh" else "around the world"} in your browser.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { launchMoodWebSearch(activeMood, withinBangladesh, searchQuery) },
                                    modifier = Modifier.fillMaxWidth().testTag("search_destinations_online_btn")
                                ) {
                                    Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Search Destinations", maxLines = 1, softWrap = false)
                                }
                                lastSearchStatusNote?.let { note ->
                                    Text(
                                        note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "${recommendations.size} Destinations Recommended",
                            actionLabel = "Change Mood",
                            onAction = { currentStep = TravelStep.MOOD }
                        )
                    }

                    items(recommendations, key = { it.id }) { dest ->
                        val live = liveInfoMap[dest.id]
                        val isSaved = dest.id in savedIds
                        DestinationCard(
                            dest = dest,
                            mood = selectedMood,
                            liveWeather = live?.liveWeatherText,
                            liveThumb = live?.thumbnailUrl,
                            isSaved = isSaved,
                            onToggleSave = { vm.toggleBookmarkDestination(dest) },
                            onOpenDetails = {
                                selectedDestination = dest
                                currentStep = TravelStep.DETAIL
                            },
                            onExploreMap = { vm.openDestinationMap(dest) },
                            onPlanTrip = { startPlanFromDestination(dest) }
                        )
                    }
                    item { Spacer(Modifier.height(32.dp)) }
                }
            }

            TravelStep.DETAIL -> {
                val dest = selectedDestination
                if (dest != null) {
                    val live = liveInfoMap[dest.id]
                    val isSaved = dest.id in savedIds
                    TravelDestinationDetailView(
                        dest = dest,
                        mood = selectedMood,
                        liveInfo = live,
                        isOnline = isOnline,
                        isSaved = isSaved,
                        onToggleSave = { vm.toggleBookmarkDestination(dest) },
                        onOpenMap = { vm.openDestinationMap(dest) },
                        onOpenSearch = { topic -> vm.openDestinationSearch(dest, topic) },
                        onPlanTrip = { startPlanFromDestination(dest) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodSelectionCard(
    mood: TravelMood,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAureliaPalette.current
    Card(
        onClick = onClick,
        modifier = modifier.testTag("mood_card_${mood.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) Color(mood.badgeColorHex).copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else palette.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(mood.badgeColorHex),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(mood.icon, contentDescription = mood.title, tint = Color(0xFF2D1622), modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = mood.focusType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(mood.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(mood.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DestinationScopeCard(
    title: String,
    subtitle: String,
    imageRes: Int,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalAureliaPalette.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, palette.signaturePinkBorder),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99281320))))
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DestinationCard(
    dest: TravelDestination,
    mood: TravelMood?,
    liveWeather: String?,
    liveThumb: String?,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenDetails: () -> Unit,
    onExploreMap: () -> Unit,
    onPlanTrip: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val fallbackDrawable = if (dest.isBangladesh) R.drawable.img_travel_bangladesh else R.drawable.img_travel_world

    AureliaCard(onClick = onOpenDetails, modifier = Modifier.testTag("dest_card_${dest.id}")) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            if (!liveThumb.isNullOrBlank()) {
                AsyncImage(
                    model = liveThumb,
                    contentDescription = dest.name,
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(fallbackDrawable),
                    error = painterResource(fallbackDrawable),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(fallbackDrawable),
                    contentDescription = dest.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA620101A))))
            )
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
            ) {
                Icon(
                    if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save destination",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    text = "${dest.name}, ${dest.country}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = listOfNotNull(dest.categoryLabel, liveWeather).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFE5F0)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = dest.reasonForMood(mood),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Best time: ${dest.bestTimeToVisit} • Stay: ${dest.suitableDuration}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = dest.estimatedBudgetNote,
            style = MaterialTheme.typography.labelSmall,
            color = palette.floralAccent
        )
        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onExploreMap,
                modifier = Modifier.testTag("explore_dest_btn_${dest.id}")
            ) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(s.exploreDestination, maxLines = 1, softWrap = false)
            }
            OutlinedButton(onClick = onPlanTrip) {
                Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Plan Trip", maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onOpenDetails) {
                Text("Full Details", maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TravelDestinationDetailView(
    dest: TravelDestination,
    mood: TravelMood?,
    liveInfo: com.example.service.LiveDestinationInfo?,
    isOnline: Boolean,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenSearch: (String) -> Unit,
    onPlanTrip: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val fallbackDrawable = if (dest.isBangladesh) R.drawable.img_travel_bangladesh else R.drawable.img_travel_world

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("travel_detail_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                val thumb = liveInfo?.thumbnailUrl
                if (!thumb.isNullOrBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = dest.name,
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(fallbackDrawable),
                        error = painterResource(fallbackDrawable),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(fallbackDrawable),
                        contentDescription = dest.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB31F0E18))))
                )
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Icon(
                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save destination",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(dest.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${dest.country} • ${dest.categoryLabel}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFDCEB))
                    liveInfo?.liveWeatherText?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }

        item {
            AureliaCard {
                Text("Why It Matches Your Mood", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(dest.reasonForMood(mood), style = MaterialTheme.typography.bodyMedium)
                val liveSummary = liveInfo?.liveSummary
                if (!liveSummary.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(liveInfo.sourceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(liveSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (!isOnline) {
                    Spacer(Modifier.height(6.dp))
                    Text("Live web summary unavailable offline — showing local curated guide.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        item {
            AureliaCard {
                Text("Main Attractions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                dest.mainAttractions.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(10.dp))
                Text("Recommended Activities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                dest.recommendedActivities.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            AureliaCard {
                Text("Planning Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Best Time to Visit: ${dest.bestTimeToVisit}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("Suitable Duration: ${dest.suitableDuration}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("Estimated Travel Budget: ${dest.estimatedBudgetNote}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text("Tips: ${dest.travelTips}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            AureliaCard {
                Text(s.exploreDestination, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenMap,
                        modifier = Modifier.testTag("detail_open_maps_btn")
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open in Google Maps", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onPlanTrip) {
                        Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Travel Plan", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { onOpenSearch("") }) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Search Photos & Guide", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = { onOpenSearch("hotels attractions weather") }) {
                        Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("More Info", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}
