package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.fashion.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File

private sealed interface StudioSubScreen {
    data object Main : StudioSubScreen
    data class SelectSlot(val slot: OutfitSlot) : StudioSubScreen
    data class ColorPicker(val slot: OutfitSlot) : StudioSubScreen
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StyleStudioScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val context = LocalContext.current
    val prefs by vm.preferences.collectAsState()
    val wardrobeItems by vm.fashionItems.collectAsState()
    val wardrobeCollections by vm.wardrobeCollections.collectAsState()
    val outfits by vm.outfitProjects.collectAsState()
    val draftSlots by vm.outfitDraftSlots.collectAsState()
    val editingOutfitId by vm.editingOutfitId.collectAsState()
    val sharedImg by vm.pendingSharedImage.collectAsState()

    var selectedTab by remember { mutableStateOf(0) } // 0=Outfit Generator, 1=Catalog, 2=Wardrobe (Dress Collection), 3=My Outfits
    var subScreen by remember { mutableStateOf<StudioSubScreen>(StudioSubScreen.Main) }
    var previousSlotPicker by remember { mutableStateOf<OutfitSlot?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var occasionFilter by remember { mutableStateOf("ALL") }

    // Wardrobe Dress Collection state
    var selectedCollectionId by remember { mutableStateOf<Long?>(null) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var collectionToEdit by remember { mutableStateOf<WardrobeCollectionEntity?>(null) }
    var collectionToDelete by remember { mutableStateOf<WardrobeCollectionEntity?>(null) }

    // Item add/edit/delete state
    var showClothingDialog by remember { mutableStateOf(false) }
    var editingClothingItem by remember { mutableStateOf<FashionItemEntity?>(null) }
    var targetCollectionForNewItem by remember { mutableStateOf<Long?>(null) }
    var itemToDelete by remember { mutableStateOf<FashionItemEntity?>(null) }
    var importedInitialPath by remember { mutableStateOf("") }

    // Outfit dialogs
    var showOutfitSaveDialog by remember { mutableStateOf(false) }
    var outfitToEditMeta by remember { mutableStateOf<OutfitProjectEntity?>(null) }
    var outfitToRename by remember { mutableStateOf<OutfitProjectEntity?>(null) }
    var outfitToDelete by remember { mutableStateOf<OutfitProjectEntity?>(null) }
    var previewOutfitModal by remember { mutableStateOf<OutfitProjectEntity?>(null) }
    var previewBoardPath by remember { mutableStateOf<Pair<String, String>?>(null) }

    val selectedCollection = remember(wardrobeCollections, selectedCollectionId) {
        wardrobeCollections.find { it.id == selectedCollectionId }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        val col = selectedCollection ?: return@rememberLauncherForActivityResult
        uris.forEachIndexed { idx, uri ->
            vm.importClothingPhoto(uri) { localPath ->
                vm.saveFashionItem(
                    FashionItemEntity(
                        collectionId = col.id,
                        name = "${col.name} Look ${idx + 1}",
                        category = "Dresses",
                        color = "Custom",
                        size = "M",
                        season = "All Season",
                        imageUri = localPath,
                        sourceLabel = col.name
                    )
                )
            }
        }
    }

    LaunchedEffect(sharedImg) {
        if (!sharedImg.isNullOrBlank()) {
            importedInitialPath = sharedImg!!
            vm.clearPendingSharedImage()
            selectedTab = 2
            subScreen = StudioSubScreen.Main
            editingClothingItem = null
            targetCollectionForNewItem = selectedCollectionId
            showClothingDialog = true
        }
    }

    val anyDialogOpen = showCreateCollectionDialog ||
        collectionToEdit != null ||
        collectionToDelete != null ||
        showClothingDialog ||
        itemToDelete != null ||
        showOutfitSaveDialog ||
        outfitToRename != null ||
        outfitToDelete != null ||
        previewOutfitModal != null ||
        previewBoardPath != null

    val handleBackNavigation: () -> Unit = {
        when {
            previewBoardPath != null -> previewBoardPath = null
            previewOutfitModal != null -> previewOutfitModal = null
            outfitToDelete != null -> outfitToDelete = null
            outfitToRename != null -> outfitToRename = null
            showOutfitSaveDialog -> showOutfitSaveDialog = false
            itemToDelete != null -> itemToDelete = null
            showClothingDialog -> showClothingDialog = false
            collectionToDelete != null -> collectionToDelete = null
            collectionToEdit != null -> collectionToEdit = null
            showCreateCollectionDialog -> showCreateCollectionDialog = false
            subScreen is StudioSubScreen.ColorPicker -> {
                subScreen = previousSlotPicker?.let { StudioSubScreen.SelectSlot(it) } ?: StudioSubScreen.Main
                previousSlotPicker = null
            }
            subScreen is StudioSubScreen.SelectSlot -> {
                subScreen = StudioSubScreen.Main
            }
            selectedTab == 2 && selectedCollectionId != null -> {
                selectedCollectionId = null
            }
            else -> onBack()
        }
    }

    BackHandler(enabled = subScreen != StudioSubScreen.Main || anyDialogOpen || (selectedTab == 2 && selectedCollectionId != null)) {
        handleBackNavigation()
    }

    val filteredCatalog = remember(searchQuery, categoryFilter) {
        GarmentCatalogRepository.designsForCategory(categoryFilter).filter { item ->
            searchQuery.isBlank() ||
                item.name.contains(searchQuery, true) ||
                item.defaultColorName.contains(searchQuery, true) ||
                item.category.contains(searchQuery, true)
        }
    }

    val filteredCollections = remember(wardrobeCollections, searchQuery) {
        wardrobeCollections.filter { col ->
            searchQuery.isBlank() ||
                col.name.contains(searchQuery, true) ||
                col.description.contains(searchQuery, true)
        }
    }

    val collectionItems = remember(wardrobeItems, selectedCollectionId, searchQuery) {
        val cId = selectedCollectionId
        wardrobeItems.filter { item ->
            item.collectionId == cId &&
                (searchQuery.isBlank() ||
                    item.name.contains(searchQuery, true) ||
                    item.category.contains(searchQuery, true) ||
                    item.color.contains(searchQuery, true))
        }
    }

    val uncollectedWardrobe = remember(wardrobeItems, searchQuery) {
        wardrobeItems.filter { item ->
            item.collectionId == null &&
                (searchQuery.isBlank() ||
                    item.name.contains(searchQuery, true) ||
                    item.color.contains(searchQuery, true) ||
                    item.category.contains(searchQuery, true))
        }
    }

    val filteredOutfits = remember(outfits, occasionFilter, searchQuery) {
        outfits.filter { o ->
            (occasionFilter == "ALL" || o.occasion.equals(occasionFilter, ignoreCase = true)) &&
                (searchQuery.isBlank() || o.name.contains(searchQuery, true) || o.occasion.contains(searchQuery, true))
        }
    }

    val activeScreen = subScreen
    val activePickerSlot = (activeScreen as? StudioSubScreen.ColorPicker)?.slot
    val activeColorSelection = activePickerSlot?.let { draftSlots[it] }

    when {
        activeScreen is StudioSubScreen.SelectSlot -> {
            SelectClothingForSlotScreen(
                slot = activeScreen.slot,
                currentSelection = draftSlots[activeScreen.slot],
                wardrobeItems = wardrobeItems,
                onPickDesign = { selection, openColor ->
                    vm.selectGarmentForSlot(activeScreen.slot, selection)
                    if (openColor) {
                        previousSlotPicker = activeScreen.slot
                        subScreen = StudioSubScreen.ColorPicker(activeScreen.slot)
                    } else {
                        subScreen = StudioSubScreen.Main
                    }
                },
                onBack = { subScreen = StudioSubScreen.Main }
            )
        }

        activeScreen is StudioSubScreen.ColorPicker && activeColorSelection != null -> {
            GarmentColorCustomizerScreen(
                selection = activeColorSelection,
                recentColors = prefs.recentGarmentColors,
                onColorSelected = { newColor -> vm.updateSlotColor(activeScreen.slot, newColor) },
                onDone = {
                    previousSlotPicker = null
                    subScreen = StudioSubScreen.Main
                }
            )
        }

        else -> {
            if (activeScreen is StudioSubScreen.ColorPicker) {
                LaunchedEffect(Unit) { subScreen = StudioSubScreen.Main }
            }
            Scaffold(
                contentWindowInsets = WindowInsets(0.dp),
                floatingActionButton = {
                    if (selectedTab == 2) {
                        if (selectedCollection == null) {
                            ExtendedFloatingActionButton(
                                onClick = { showCreateCollectionDialog = true },
                                icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                                text = { Text("Create Collection", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("create_collection_fab")
                            )
                        } else {
                            FloatingActionButton(
                                onClick = {
                                    importedInitialPath = ""
                                    editingClothingItem = null
                                    targetCollectionForNewItem = selectedCollection.id
                                    showClothingDialog = true
                                },
                                modifier = Modifier.testTag("add_clothing_fab")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Item to Collection")
                            }
                        }
                    }
                }
            ) { padding ->
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    AureliaTopBar(
                        title = s.styleStudio,
                        subtitle = "${GarmentCatalogRepository.allDesigns.size} designs • ${wardrobeCollections.size} collections • ${outfits.size} outfits",
                        onBack = {
                            if (selectedTab == 2 && selectedCollectionId != null) {
                                selectedCollectionId = null
                            } else {
                                onBack()
                            }
                        }
                    )

                    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(s.outfitGenerator, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_outfit_generator")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(s.catalogTab, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_catalog")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text(s.wardrobeTab, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_wardrobe")
                        )
                        Tab(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            text = { Text(s.outfitsTab, maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("tab_my_outfits")
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            // ================= TAB 0: VERTICAL OUTFIT GENERATOR =================
                            0 -> {
                                item {
                                    DecorativeStickerBanner(
                                        title = s.completeOutfitPreview,
                                        subtitle = "Upper -> Lower -> Shoes stacked top-to-bottom with side bag & custom fabric colors.",
                                        sticker = AureliaSticker.FASHION
                                    )
                                }

                                item {
                                    CompleteOutfitComposition(
                                        slots = draftSlots,
                                        onSelectSlotClothing = { slot -> subScreen = StudioSubScreen.SelectSlot(slot) },
                                        onCustomizeSlotColor = { slot ->
                                            if (draftSlots[slot] != null) {
                                                previousSlotPicker = null
                                                subScreen = StudioSubScreen.ColorPicker(slot)
                                            } else {
                                                subScreen = StudioSubScreen.SelectSlot(slot)
                                            }
                                        },
                                        onRemoveSlot = { slot -> vm.removeSlotFromDraft(slot) }
                                    )
                                }

                                item {
                                    AureliaCard {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    if (draftSlots.isEmpty()) {
                                                        vm.emitMessage("Select at least one garment piece to save your outfit")
                                                    } else {
                                                        outfitToEditMeta = outfits.find { it.id == editingOutfitId }
                                                        showOutfitSaveDialog = true
                                                    }
                                                },
                                                modifier = Modifier.testTag("generate_my_outfit_btn")
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (editingOutfitId != 0L) "Update Outfit" else s.generateMyOutfit,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            if (draftSlots.isNotEmpty()) {
                                                OutlinedButton(
                                                    onClick = { vm.clearOutfitDraft() },
                                                    modifier = Modifier.testTag("clear_outfit_draft_btn")
                                                ) {
                                                    Text("Clear Look", maxLines = 1, softWrap = false)
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    if (vm.isOnline()) {
                                                        val query = Uri.encode("pastel fashion outfit lookbook")
                                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query")).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        runCatching { context.startActivity(intent) }
                                                            .onFailure { vm.emitMessage("No browser app available") }
                                                    } else {
                                                        vm.emitMessage("You are offline — connect to browse online inspiration")
                                                    }
                                                },
                                                modifier = Modifier.testTag("online_fashion_search_btn")
                                            ) {
                                                Icon(Icons.Default.TravelExplore, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("Online Inspiration", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }

                            // ================= TAB 1: FULL VISUAL GARMENT CATALOG =================
                            1 -> {
                                item {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text(s.styleSearchHint) },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("style_search_input")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item { FilterChip(selected = categoryFilter == "ALL", onClick = { categoryFilter = "ALL" }, label = { Text(s.all) }) }
                                        items(GarmentCatalogRepository.allCategories) { cat ->
                                            FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                                        }
                                    }
                                }
                                item { SectionHeader(title = "Garment Designs (${filteredCatalog.size})") }
                                items(filteredCatalog, key = { it.id }) { design ->
                                    AureliaCard {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = palette.softChipBg,
                                                modifier = Modifier.size(72.dp)
                                            ) {
                                                GarmentIllustration(design = design, modifier = Modifier.fillMaxSize().padding(6.dp))
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(design.name, style = MaterialTheme.typography.titleMedium)
                                                Text("${design.category} • ${design.defaultColorName} • ${design.season}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(design.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    vm.selectGarmentForSlot(design.slot, design.toSlotSelection())
                                                    selectedTab = 0
                                                    vm.emitMessage("Added ${design.name} to ${design.slot.label}")
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text(s.addToOutfit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                            OutlinedButton(
                                                onClick = {
                                                    vm.selectGarmentForSlot(design.slot, design.toSlotSelection())
                                                    selectedTab = 0
                                                    subScreen = StudioSubScreen.ColorPicker(design.slot)
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Pick & Color", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                            OutlinedButton(
                                                onClick = {
                                                    vm.saveFashionItem(
                                                        FashionItemEntity(
                                                            collectionId = selectedCollectionId,
                                                            name = design.name,
                                                            category = design.category,
                                                            color = design.defaultColorName,
                                                            size = "M",
                                                            season = design.season,
                                                            swatchHex = design.defaultColorHex,
                                                            description = design.description,
                                                            sourceLabel = "Catalog"
                                                        )
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Save to Wardrobe", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                        }
                                    }
                                }
                            }

                            // ================= TAB 2: WARDROBE — DRESS COLLECTION WORKFLOW =================
                            2 -> {
                                if (selectedCollection == null) {
                                    item {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("Search dress collections & items...") },
                                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("wardrobe_search_input")
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        SectionHeader(
                                            title = "Dress Collections (${filteredCollections.size})",
                                            actionLabel = "+ New Collection",
                                            onAction = { showCreateCollectionDialog = true }
                                        )
                                    }

                                    if (filteredCollections.isEmpty()) {
                                        item {
                                            AureliaEmptyState(
                                                title = "No Dress Collections Yet",
                                                description = "Create a Dress Collection (such as Eid Outfits, Summer Dresses, or Office Fits) and organize your wardrobe photos & clothing details inside.",
                                                icon = Icons.Default.Checkroom,
                                                actionLabel = "Create Collection",
                                                onAction = { showCreateCollectionDialog = true },
                                                sticker = AureliaSticker.FASHION
                                            )
                                        }
                                    } else {
                                        items(filteredCollections, key = { it.id }) { col ->
                                            val count = wardrobeItems.count { it.collectionId == col.id }
                                            val previewCover = col.coverUri.takeIf { it.isNotBlank() && File(it).exists() }
                                                ?: wardrobeItems.firstOrNull { it.collectionId == col.id && it.imageUri.isNotBlank() && File(it.imageUri).exists() }?.imageUri
                                            AureliaCard(
                                                onClick = { selectedCollectionId = col.id },
                                                modifier = Modifier.testTag("wardrobe_collection_card_${col.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (!previewCover.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = File(previewCover),
                                                            contentDescription = col.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(72.dp)
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                                        )
                                                    } else {
                                                        Surface(
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = palette.softChipBg,
                                                            modifier = Modifier.size(72.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    Icons.Default.Checkroom,
                                                                    contentDescription = col.name,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(30.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text(col.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            "$count item${if (count == 1) "" else "s"} • Created ${DateUtils.formatDate(col.createdAt)}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (col.description.isNotBlank()) {
                                                            Text(
                                                                col.description,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                    Icon(Icons.Default.ChevronRight, contentDescription = "Open Collection")
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    TextButton(onClick = { selectedCollectionId = col.id }) {
                                                        Text("Open Collection", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    TextButton(onClick = { collectionToEdit = col }) {
                                                        Text(s.edit, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    TextButton(onClick = { collectionToDelete = col }) {
                                                        Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (uncollectedWardrobe.isNotEmpty()) {
                                        item {
                                            Spacer(Modifier.height(4.dp))
                                            SectionHeader(
                                                title = "Individual Saved Pieces (${uncollectedWardrobe.size})",
                                                actionLabel = s.importPhoto,
                                                onAction = {
                                                    importedInitialPath = ""
                                                    editingClothingItem = null
                                                    targetCollectionForNewItem = null
                                                    showClothingDialog = true
                                                }
                                            )
                                        }
                                        items(uncollectedWardrobe, key = { it.id }) { item ->
                                            WardrobeClothingItemCard(
                                                item = item,
                                                onPreviewPhoto = { path, title -> previewBoardPath = path to title },
                                                onAddToOutfit = {
                                                    val slotSel = GarmentCatalogRepository.fromWardrobeItem(item)
                                                    val slot = GarmentCatalogRepository.slotForCategory(item.category)
                                                    vm.selectGarmentForSlot(slot, slotSel)
                                                    selectedTab = 0
                                                    vm.emitMessage("Added ${item.name} to Outfit Generator")
                                                },
                                                onEdit = {
                                                    editingClothingItem = item
                                                    targetCollectionForNewItem = item.collectionId
                                                    importedInitialPath = item.imageUri
                                                    showClothingDialog = true
                                                },
                                                onWearToday = {
                                                    vm.saveFashionItem(item.copy(wearCount = item.wearCount + 1, lastWornAt = System.currentTimeMillis()))
                                                },
                                                onDelete = { itemToDelete = item }
                                            )
                                        }
                                    }
                                } else {
                                    // Collection Detail View
                                    item {
                                        AureliaCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(
                                                    onClick = { selectedCollectionId = null },
                                                    modifier = Modifier.testTag("collection_back_btn")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Collections")
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text(selectedCollection.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        "${collectionItems.size} item${if (collectionItems.size == 1) "" else "s"} • ${DateUtils.formatDate(selectedCollection.createdAt)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (selectedCollection.description.isNotBlank()) {
                                                        Text(selectedCollection.description, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                                IconButton(onClick = { collectionToEdit = selectedCollection }) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Collection")
                                                }
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        importedInitialPath = ""
                                                        editingClothingItem = null
                                                        targetCollectionForNewItem = selectedCollection.id
                                                        showClothingDialog = true
                                                    },
                                                    modifier = Modifier.testTag("add_collection_item_btn")
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Add Clothing Item", maxLines = 1, softWrap = false)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        multiPhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                ) {
                                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pick Multiple Photos", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }

                                    if (collectionItems.isEmpty()) {
                                        item {
                                            AureliaEmptyState(
                                                title = "Collection is Empty",
                                                description = "Add dresses, outfits, photos, colors, and notes to \"${selectedCollection.name}\".",
                                                icon = Icons.Default.AddAPhoto,
                                                actionLabel = "Add Clothing Item",
                                                onAction = {
                                                    importedInitialPath = ""
                                                    editingClothingItem = null
                                                    targetCollectionForNewItem = selectedCollection.id
                                                    showClothingDialog = true
                                                },
                                                sticker = AureliaSticker.FASHION
                                            )
                                        }
                                    } else {
                                        items(collectionItems, key = { it.id }) { item ->
                                            WardrobeClothingItemCard(
                                                item = item,
                                                onPreviewPhoto = { path, title -> previewBoardPath = path to title },
                                                onAddToOutfit = {
                                                    val slotSel = GarmentCatalogRepository.fromWardrobeItem(item)
                                                    val slot = GarmentCatalogRepository.slotForCategory(item.category)
                                                    vm.selectGarmentForSlot(slot, slotSel)
                                                    selectedTab = 0
                                                    vm.emitMessage("Added ${item.name} to Outfit Generator")
                                                },
                                                onEdit = {
                                                    editingClothingItem = item
                                                    targetCollectionForNewItem = item.collectionId
                                                    importedInitialPath = item.imageUri
                                                    showClothingDialog = true
                                                },
                                                onWearToday = {
                                                    vm.saveFashionItem(item.copy(wearCount = item.wearCount + 1, lastWornAt = System.currentTimeMillis()))
                                                },
                                                onDelete = { itemToDelete = item }
                                            )
                                        }
                                    }
                                }
                            }

                            // ================= TAB 3: SAVED OUTFITS (IDENTICAL VERTICAL PREVIEW) =================
                            3 -> {
                                item {
                                    val availableOccasions = remember(outfits) {
                                        (FashionCatalog.occasions + outfits.map { it.occasion }).distinct()
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item { FilterChip(selected = occasionFilter == "ALL", onClick = { occasionFilter = "ALL" }, label = { Text(s.all) }) }
                                        items(availableOccasions) { occ ->
                                            FilterChip(selected = occasionFilter == occ, onClick = { occasionFilter = occ }, label = { Text(occ) })
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    SectionHeader(title = "Saved Outfits (${filteredOutfits.size})")
                                }
                                if (filteredOutfits.isEmpty()) {
                                    item {
                                        AureliaEmptyState(
                                            title = s.noDataTitle,
                                            description = "Build your vertical outfit in Outfit Generator, customize each garment color, and save it here.",
                                            icon = Icons.Default.AutoAwesome,
                                            actionLabel = "Open Outfit Generator",
                                            onAction = { selectedTab = 0 },
                                            sticker = AureliaSticker.ROSE
                                        )
                                    }
                                } else {
                                    items(filteredOutfits, key = { it.id }) { outfit ->
                                        val savedSlotsList = remember(outfit.slotsJson) { vm.parseOutfitSlots(outfit) }
                                        val savedSlotMap = remember(savedSlotsList) {
                                            val map = mutableMapOf<OutfitSlot, GarmentSlotSelection>()
                                            savedSlotsList.forEach { sel ->
                                                val slot = when (sel.slot) {
                                                    "UPPER", "MIDDLE" -> OutfitSlot.UPPER
                                                    "LOWER" -> OutfitSlot.LOWER
                                                    "SHOES" -> OutfitSlot.SHOES
                                                    "ACCESSORY" -> OutfitSlot.ACCESSORY
                                                    else -> GarmentCatalogRepository.slotForCategory(sel.category)
                                                }
                                                if (!map.containsKey(slot)) {
                                                    map[slot] = sel.copy(slot = slot.id)
                                                }
                                            }
                                            map
                                        }

                                        AureliaCard(modifier = Modifier.testTag("saved_outfit_card_${outfit.id}")) {
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(outfit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Spacer(Modifier.height(3.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = palette.softChipBg,
                                                            border = BorderStroke(1.dp, palette.cardBorder),
                                                            modifier = Modifier.clickable { outfitToRename = outfit }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text(
                                                                    outfit.occasion,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                                Icon(
                                                                    Icons.Default.Edit,
                                                                    contentDescription = "Edit Occasion",
                                                                    modifier = Modifier.size(12.dp),
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            DateUtils.formatDate(outfit.dateMillis),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { vm.toggleFavoriteOutfit(outfit) }) {
                                                    Icon(
                                                        if (outfit.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                        contentDescription = s.favorites,
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }

                                            if (savedSlotMap.isNotEmpty()) {
                                                Spacer(Modifier.height(10.dp))
                                                CompleteOutfitComposition(
                                                    slots = savedSlotMap,
                                                    onSelectSlotClothing = {},
                                                    onCustomizeSlotColor = {},
                                                    onRemoveSlot = {},
                                                    interactive = false,
                                                    showPieceSummary = true,
                                                    modifier = Modifier.testTag("saved_outfit_vertical_preview_${outfit.id}")
                                                )
                                            } else if (outfit.previewImagePath.isNotBlank() && File(outfit.previewImagePath).exists()) {
                                                Spacer(Modifier.height(8.dp))
                                                AsyncImage(
                                                    model = File(outfit.previewImagePath),
                                                    contentDescription = outfit.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(190.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable { previewBoardPath = outfit.previewImagePath to outfit.name }
                                                )
                                            }

                                            if (outfit.notes.isNotBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(outfit.notes, style = MaterialTheme.typography.bodySmall)
                                            }

                                            Spacer(Modifier.height(4.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                TextButton(
                                                    onClick = { previewOutfitModal = outfit },
                                                    modifier = Modifier.testTag("preview_outfit_btn_${outfit.id}")
                                                ) { Text("Preview", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                                TextButton(
                                                    onClick = {
                                                        vm.loadOutfitIntoDraft(outfit)
                                                        selectedTab = 0
                                                        vm.emitMessage("Loaded ${outfit.name} for editing")
                                                    },
                                                    modifier = Modifier.testTag("edit_outfit_btn_${outfit.id}")
                                                ) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                                TextButton(
                                                    onClick = { outfitToRename = outfit },
                                                    modifier = Modifier.testTag("rename_outfit_btn_${outfit.id}")
                                                ) { Text("Rename / Occasion", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                                TextButton(onClick = { vm.duplicateOutfit(outfit) }) {
                                                    Text(s.duplicate, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                                }
                                                if (outfit.previewImagePath.isNotBlank() && File(outfit.previewImagePath).exists()) {
                                                    TextButton(onClick = { vm.sharePath(outfit.previewImagePath, "image/png", outfit.name) }) {
                                                        Text(s.share, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                                    }
                                                }
                                                TextButton(
                                                    onClick = { outfitToDelete = outfit },
                                                    modifier = Modifier.testTag("delete_outfit_btn_${outfit.id}")
                                                ) {
                                                    Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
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
        }
    }

    // ================= CREATE DRESS COLLECTION DIALOG =================
    if (showCreateCollectionDialog) {
        var colName by remember { mutableStateOf("") }
        var colDesc by remember { mutableStateOf("") }
        var itemName by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Dresses") }
        var colorName by remember { mutableStateOf("Blush Pink") }
        var swatchHex by remember { mutableStateOf(0xFFF4B6C2L) }
        var itemDesc by remember { mutableStateOf("") }
        var itemNotes by remember { mutableStateOf("") }
        var photoPath by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) vm.importClothingPhoto(uri) { photoPath = it }
        }

        AlertDialog(
            onDismissRequest = { showCreateCollectionDialog = false },
            title = { Text("Create Dress Collection") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = colName,
                        onValueChange = { colName = it; err = null },
                        label = { Text("Collection Name*") },
                        placeholder = { Text("e.g., Eid Dresses, Office Fits") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_collection_name_input")
                    )
                    OutlinedTextField(
                        value = colDesc,
                        onValueChange = { colDesc = it },
                        label = { Text("Collection Description (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    Text("First Clothing Item", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it; err = null },
                        label = { Text("Clothing Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_collection_item_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GarmentCatalogRepository.allCategories) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoPath.isBlank()) "Pick Clothing Photo" else "Photo Added ✓")
                    }
                    OutlinedTextField(
                        value = colorName,
                        onValueChange = { colorName = it },
                        label = { Text("Color Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GarmentColorPalettes.families.flatMap { it.second }.take(12)) { sw ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(sw.hex))
                                    .border(
                                        width = if (swatchHex == sw.hex) 2.5.dp else 1.dp,
                                        color = if (swatchHex == sw.hex) MaterialTheme.colorScheme.primary else palette.cardBorder,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        swatchHex = sw.hex
                                        colorName = sw.name
                                    }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = itemDesc,
                        onValueChange = { itemDesc = it },
                        label = { Text("Description (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemNotes,
                        onValueChange = { itemNotes = it },
                        label = { Text("Styling Notes (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (colName.isBlank() || itemName.isBlank()) {
                            err = "Collection name and clothing name are required."
                            return@Button
                        }
                        vm.createWardrobeCollectionWithFirstItem(
                            collectionName = colName,
                            collectionDesc = colDesc,
                            itemName = itemName,
                            category = category,
                            photoPath = photoPath,
                            colorName = colorName.ifBlank { "Custom" },
                            swatchHex = swatchHex,
                            itemDesc = itemDesc,
                            itemNotes = itemNotes
                        )
                        showCreateCollectionDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_collection_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateCollectionDialog = false }) { Text(s.cancel) } }
        )
    }

    // ================= EDIT COLLECTION DIALOG =================
    collectionToEdit?.let { col ->
        var name by remember(col.id) { mutableStateOf(col.name) }
        var desc by remember(col.id) { mutableStateOf(col.description) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { collectionToEdit = null },
            title = { Text("Edit Dress Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text("Collection Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) { err = s.validationRequired; return@Button }
                    vm.saveWardrobeCollection(col.copy(name = name.trim(), description = desc.trim(), lastModifiedMillis = System.currentTimeMillis()))
                    collectionToEdit = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { collectionToEdit = null }) { Text(s.cancel) } }
        )
    }

    // ================= DELETE COLLECTION CONFIRM =================
    collectionToDelete?.let { col ->
        AlertDialog(
            onDismissRequest = { collectionToDelete = null },
            title = { Text("Delete Collection?") },
            text = { Text("Delete \"${col.name}\" and all clothing items & photos saved inside it?") },
            confirmButton = {
                Button(
                    onClick = {
                        if (selectedCollectionId == col.id) selectedCollectionId = null
                        vm.deleteWardrobeCollection(col)
                        collectionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { collectionToDelete = null }) { Text(s.cancel) } }
        )
    }

    // ================= ADD / EDIT CLOTHING ITEM DIALOG =================
    if (showClothingDialog) {
        val editing = editingClothingItem
        var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
        var category by remember(editing?.id) { mutableStateOf(editing?.category ?: "Dresses") }
        var color by remember(editing?.id) { mutableStateOf(editing?.color ?: "Blush Pink") }
        var swatchHex by remember(editing?.id) { mutableStateOf(editing?.swatchHex ?: 0xFFF4B6C2L) }
        var size by remember(editing?.id) { mutableStateOf(editing?.size ?: "M") }
        var season by remember(editing?.id) { mutableStateOf(editing?.season ?: "All Season") }
        var description by remember(editing?.id) { mutableStateOf(editing?.description ?: "") }
        var notes by remember(editing?.id) { mutableStateOf(editing?.notes ?: "") }
        var imagePath by remember(editing?.id, importedInitialPath) { mutableStateOf(editing?.imageUri ?: importedInitialPath) }
        var err by remember { mutableStateOf<String?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) vm.importClothingPhoto(uri) { imagePath = it }
        }

        AlertDialog(
            onDismissRequest = { showClothingDialog = false },
            title = { Text(if (editing == null) "Add Clothing Item" else "Edit Clothing Item") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Item Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("clothing_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GarmentCatalogRepository.allCategories) { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = color, onValueChange = { color = it }, label = { Text("Color") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = size, onValueChange = { size = it }, label = { Text("Size") }, modifier = Modifier.weight(0.6f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GarmentColorPalettes.families.flatMap { it.second }.take(10)) { sw ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(sw.hex))
                                    .border(
                                        width = if (swatchHex == sw.hex) 2.dp else 1.dp,
                                        color = if (swatchHex == sw.hex) MaterialTheme.colorScheme.primary else palette.cardBorder,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        swatchHex = sw.hex
                                        color = sw.name
                                    }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FashionCatalog.seasons) { se ->
                            FilterChip(selected = season == se, onClick = { season = se }, label = { Text(se) })
                        }
                    }
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (imagePath.isBlank()) "Pick Clothing Photo" else "Change / Photo Added ✓")
                    }
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) { err = s.validationRequired; return@Button }
                        vm.saveFashionItem(
                            (editing ?: FashionItemEntity(name = "", category = category)).copy(
                                collectionId = editing?.collectionId ?: targetCollectionForNewItem,
                                name = name.trim(),
                                category = category,
                                color = color.ifBlank { "Pastel" },
                                size = size.ifBlank { "M" },
                                season = season,
                                swatchHex = swatchHex,
                                description = description.trim(),
                                notes = notes.trim(),
                                imageUri = imagePath,
                                sourceLabel = selectedCollection?.name ?: "Wardrobe"
                            )
                        )
                        showClothingDialog = false
                    },
                    modifier = Modifier.testTag("save_clothing_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showClothingDialog = false }) { Text(s.cancel) } }
        )
    }

    // ================= DELETE CLOTHING ITEM CONFIRM =================
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Clothing Item?") },
            text = { Text("Remove \"${item.name}\" from your wardrobe?") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteFashionItem(item.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { itemToDelete = null }) { Text(s.cancel) } }
        )
    }

    // ================= SAVE / UPDATE OUTFIT DIALOG =================
    if (showOutfitSaveDialog) {
        var outfitName by remember(outfitToEditMeta?.id) { mutableStateOf(outfitToEditMeta?.name ?: "") }
        var occasion by remember(outfitToEditMeta?.id) { mutableStateOf(outfitToEditMeta?.occasion ?: "Casual") }
        var notes by remember(outfitToEditMeta?.id) { mutableStateOf(outfitToEditMeta?.notes ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showOutfitSaveDialog = false },
            title = { Text(if (editingOutfitId != 0L) "Update Outfit Project" else s.saveOutfitProject) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = outfitName,
                        onValueChange = { outfitName = it; err = null },
                        label = { Text("Outfit Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("outfit_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FashionCatalog.occasions) { occ ->
                            FilterChip(selected = occasion == occ, onClick = { occasion = occ }, label = { Text(occ) })
                        }
                    }
                    OutlinedTextField(
                        value = occasion,
                        onValueChange = { occasion = it; err = null },
                        label = { Text("Occasion (Preset or Custom)*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("outfit_occasion_input")
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Description / Styling Notes (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (outfitName.isBlank()) { err = s.validationRequired; return@Button }
                        vm.generateAndSaveOutfitFromDraft(
                            existingId = editingOutfitId,
                            name = outfitName.trim(),
                            occasion = occasion.trim().ifBlank { "Casual" },
                            notes = notes.trim()
                        ) { created ->
                            vm.clearOutfitDraft()
                            selectedTab = 3
                            previewOutfitModal = created
                        }
                        showOutfitSaveDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_outfit_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showOutfitSaveDialog = false }) { Text(s.cancel) } }
        )
    }

    // ================= RENAME / EDIT OCCASION DIALOG =================
    outfitToRename?.let { outfit ->
        var newName by remember(outfit.id) { mutableStateOf(outfit.name) }
        var newOccasion by remember(outfit.id) { mutableStateOf(outfit.occasion) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { outfitToRename = null },
            title = { Text("Edit Outfit Name & Occasion") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it; err = null },
                        label = { Text("Outfit Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rename_outfit_name_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FashionCatalog.occasions) { occ ->
                            FilterChip(selected = newOccasion == occ, onClick = { newOccasion = occ }, label = { Text(occ) })
                        }
                    }
                    OutlinedTextField(
                        value = newOccasion,
                        onValueChange = { newOccasion = it; err = null },
                        label = { Text("Occasion*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rename_outfit_occasion_input")
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isBlank() || newOccasion.isBlank()) {
                            err = s.validationRequired
                            return@Button
                        }
                        vm.renameOutfit(outfit, newName, newOccasion)
                        outfitToRename = null
                    },
                    modifier = Modifier.testTag("confirm_rename_outfit_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { outfitToRename = null }) { Text(s.cancel) } }
        )
    }

    // ================= DELETE OUTFIT CONFIRM =================
    outfitToDelete?.let { outfit ->
        AlertDialog(
            onDismissRequest = { outfitToDelete = null },
            title = { Text("Delete Saved Outfit?") },
            text = { Text("Delete \"${outfit.name}\" from Outfits?") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteOutfit(outfit.id)
                        outfitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = { TextButton(onClick = { outfitToDelete = null }) { Text(s.cancel) } }
        )
    }

    // ================= FULL VERTICAL OUTFIT PREVIEW DIALOG =================
    previewOutfitModal?.let { outfit ->
        val slotList = remember(outfit.slotsJson) { vm.parseOutfitSlots(outfit) }
        val slotMap = remember(slotList) {
            val map = mutableMapOf<OutfitSlot, GarmentSlotSelection>()
            slotList.forEach { sel ->
                val slot = when (sel.slot) {
                    "UPPER", "MIDDLE" -> OutfitSlot.UPPER
                    "LOWER" -> OutfitSlot.LOWER
                    "SHOES" -> OutfitSlot.SHOES
                    "ACCESSORY" -> OutfitSlot.ACCESSORY
                    else -> GarmentCatalogRepository.slotForCategory(sel.category)
                }
                if (!map.containsKey(slot)) map[slot] = sel.copy(slot = slot.id)
            }
            map
        }
        AlertDialog(
            onDismissRequest = { previewOutfitModal = null },
            title = {
                Column {
                    Text(outfit.name, fontWeight = FontWeight.Bold)
                    Text(outfit.occasion, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (slotMap.isNotEmpty()) {
                        CompleteOutfitComposition(
                            slots = slotMap,
                            onSelectSlotClothing = {},
                            onCustomizeSlotColor = {},
                            onRemoveSlot = {},
                            interactive = false,
                            showPieceSummary = true
                        )
                    } else if (outfit.previewImagePath.isNotBlank() && File(outfit.previewImagePath).exists()) {
                        AsyncImage(
                            model = File(outfit.previewImagePath),
                            contentDescription = outfit.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(16.dp))
                        )
                    }
                    if (outfit.notes.isNotBlank()) {
                        Text(outfit.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = outfit
                    previewOutfitModal = null
                    vm.loadOutfitIntoDraft(target)
                    selectedTab = 0
                }) { Text("Edit in Generator") }
            },
            dismissButton = {
                TextButton(onClick = { previewOutfitModal = null }) { Text(s.close) }
            }
        )
    }

    previewBoardPath?.let { (path, title) -> ImagePreviewDialog(path, title) { previewBoardPath = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WardrobeClothingItemCard(
    item: FashionItemEntity,
    onPreviewPhoto: (String, String) -> Unit,
    onAddToOutfit: () -> Unit,
    onEdit: () -> Unit,
    onWearToday: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val slotSel = remember(item) { GarmentCatalogRepository.fromWardrobeItem(item) }

    AureliaCard(modifier = Modifier.testTag("wardrobe_item_card_${item.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.imageUri.isNotBlank() && File(item.imageUri).exists()) {
                AsyncImage(
                    model = File(item.imageUri),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPreviewPhoto(item.imageUri, item.name) }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.softChipBg,
                    modifier = Modifier.size(68.dp)
                ) {
                    GarmentIllustration(selection = slotSel, modifier = Modifier.fillMaxSize().padding(4.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${item.category} • ${item.color} • Size ${item.size} • ${item.season}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.description.isNotBlank()) {
                    Text(item.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (item.notes.isNotBlank()) {
                    Text("Notes: ${item.notes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                Text("Worn ${item.wearCount}×", style = MaterialTheme.typography.labelSmall)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(onClick = onAddToOutfit) {
                Text(s.addToOutfit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onEdit) {
                Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onWearToday) {
                Text("Wear Today", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
            TextButton(onClick = onDelete) {
                Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}
