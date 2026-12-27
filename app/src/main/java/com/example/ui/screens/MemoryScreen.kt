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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.local.MediaAttachmentRef
import com.example.data.local.MemoryAlbumEntity
import com.example.data.local.MemoryEntity
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private enum class MemorySortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    TITLE("Title A–Z")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val prefs by vm.preferences.collectAsState()
    val albums by vm.albums.collectAsState()
    val memories by vm.memories.collectAsState()
    val isBangla = prefs.language.code == "bn"
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(0) } // 0=Albums, 1=Timeline
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(MemorySortOrder.NEWEST) }
    var searchQuery by remember { mutableStateOf("") }

    var showAlbumDialog by remember { mutableStateOf(false) }
    var editingAlbum by remember { mutableStateOf<MemoryAlbumEntity?>(null) }
    var deleteAlbumConfirm by remember { mutableStateOf<MemoryAlbumEntity?>(null) }

    var showMemoryDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var preAttachedMedia by remember { mutableStateOf<List<MediaAttachmentRef>>(emptyList()) }
    var moveMemoryTarget by remember { mutableStateOf<MemoryEntity?>(null) }
    var deleteMemoryConfirm by remember { mutableStateOf<MemoryEntity?>(null) }

    var showSlideshow by remember { mutableStateOf(false) }
    var previewImage by remember { mutableStateOf<MediaAttachmentRef?>(null) }
    var previewVideo by remember { mutableStateOf<MediaAttachmentRef?>(null) }

    val selectedAlbum = remember(albums, selectedAlbumId) {
        albums.find { it.id == selectedAlbumId }
    }

    LaunchedEffect(albums, selectedAlbumId) {
        if (selectedAlbumId != null && albums.none { it.id == selectedAlbumId }) {
            selectedAlbumId = null
        }
    }

    val filteredAlbums = remember(albums, searchQuery) {
        if (searchQuery.isBlank()) albums
        else albums.filter {
            it.title.contains(searchQuery, true) || it.occasion.contains(searchQuery, true)
        }
    }

    val filteredMemories = remember(memories, selectedAlbumId, onlyFavorites, searchQuery, sortOrder) {
        val base = memories.filter { m ->
            val albOk = selectedAlbumId == null || m.albumId == selectedAlbumId
            val favOk = !onlyFavorites || m.isFavorite
            val qOk = searchQuery.isBlank() ||
                m.title.contains(searchQuery, true) ||
                m.description.contains(searchQuery, true) ||
                m.tagsCsv.contains(searchQuery, true) ||
                m.occasion.contains(searchQuery, true)
            albOk && favOk && qOk
        }
        when (sortOrder) {
            MemorySortOrder.NEWEST -> base.sortedByDescending { it.dateMillis }
            MemorySortOrder.OLDEST -> base.sortedBy { it.dateMillis }
            MemorySortOrder.TITLE -> base.sortedBy { it.title.lowercase() }
        }
    }

    val quickPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                vm.mediaManager.importUri(uri, "images")
                    .onSuccess { res ->
                        vm.refreshStorageStats()
                        editingMemory = null
                        preAttachedMedia = listOf(MediaAttachmentRef(res.localPath, res.displayName, res.mimeType))
                        showMemoryDialog = true
                    }
                    .onFailure { vm.emitMessage("Could not import photo: ${it.message}") }
            }
        }
    }

    val quickVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                vm.mediaManager.importUri(uri, "videos")
                    .onSuccess { res ->
                        vm.refreshStorageStats()
                        editingMemory = null
                        preAttachedMedia = listOf(MediaAttachmentRef(res.localPath, res.displayName, res.mimeType))
                        showMemoryDialog = true
                    }
                    .onFailure { vm.emitMessage("Could not import video: ${it.message}") }
            }
        }
    }

    val quickFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                vm.mediaManager.importUri(uri)
                    .onSuccess { res ->
                        vm.refreshStorageStats()
                        editingMemory = null
                        preAttachedMedia = listOf(MediaAttachmentRef(res.localPath, res.displayName, res.mimeType))
                        showMemoryDialog = true
                    }
                    .onFailure { vm.emitMessage("Could not attach file: ${it.message}") }
            }
        }
    }

    val stepBack: () -> Unit = {
        when {
            previewImage != null -> previewImage = null
            previewVideo != null -> previewVideo = null
            moveMemoryTarget != null -> moveMemoryTarget = null
            deleteMemoryConfirm != null -> deleteMemoryConfirm = null
            deleteAlbumConfirm != null -> deleteAlbumConfirm = null
            showMemoryDialog -> showMemoryDialog = false
            showAlbumDialog -> showAlbumDialog = false
            showSlideshow -> showSlideshow = false
            selectedAlbumId != null -> selectedAlbumId = null
            else -> onBack()
        }
    }

    BackHandler(
        enabled = previewImage != null || previewVideo != null || moveMemoryTarget != null ||
            deleteMemoryConfirm != null || deleteAlbumConfirm != null ||
            showMemoryDialog || showAlbumDialog || showSlideshow || selectedAlbumId != null
    ) {
        stepBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (!(selectedTab == 0 && selectedAlbumId == null && albums.isEmpty())) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0 && selectedAlbumId == null) {
                            editingAlbum = null
                            showAlbumDialog = true
                        } else {
                            if (albums.isEmpty()) {
                                editingAlbum = null
                                showAlbumDialog = true
                            } else {
                                editingMemory = null
                                preAttachedMedia = emptyList()
                                showMemoryDialog = true
                            }
                        }
                    },
                    modifier = Modifier.testTag("memory_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.add)
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(
                title = selectedAlbum?.title ?: s.memory,
                subtitle = if (selectedAlbum != null) {
                    val count = memories.count { it.albumId == selectedAlbum.id }
                    "$count item(s) • ${selectedAlbum.occasion}"
                } else {
                    "${memories.size} memories • ${albums.size} albums"
                },
                onBack = stepBack,
                actions = {
                    if (selectedAlbum != null) {
                        IconButton(onClick = {
                            editingAlbum = selectedAlbum
                            showAlbumDialog = true
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Album")
                        }
                        IconButton(onClick = { deleteAlbumConfirm = selectedAlbum }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Album", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (filteredMemories.isNotEmpty() && (selectedAlbumId != null || selectedTab == 1)) {
                        IconButton(onClick = { showSlideshow = true }) {
                            Icon(Icons.Default.Slideshow, contentDescription = s.slideshow)
                        }
                    }
                }
            )

            if (selectedAlbumId == null) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(s.albumsTab, maxLines = 1, softWrap = false) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(s.timelineTab, maxLines = 1, softWrap = false) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!(selectedTab == 0 && selectedAlbumId == null && albums.isEmpty())) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(s.search) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (selectedTab == 0 && selectedAlbumId == null) {
                    if (albums.isEmpty()) {
                        item {
                            AureliaEmptyState(
                                title = "No albums yet",
                                description = "Create your first album to organize your memories.",
                                icon = Icons.Default.PhotoAlbum,
                                actionLabel = s.createAlbum,
                                onAction = {
                                    editingAlbum = null
                                    showAlbumDialog = true
                                },
                                sticker = AureliaSticker.PRINCESS,
                                modifier = Modifier.testTag("memory_empty_albums")
                            )
                        }
                    } else {
                        item {
                            SectionHeader(
                                title = "${s.albumsTab} (${filteredAlbums.size})",
                                actionLabel = s.createAlbum,
                                onAction = {
                                    editingAlbum = null
                                    showAlbumDialog = true
                                }
                            )
                        }
                        if (filteredAlbums.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = "No matching albums",
                                    description = "Try a different search keyword.",
                                    icon = Icons.Default.SearchOff
                                )
                            }
                        } else {
                            items(filteredAlbums, key = { it.id }) { album ->
                                val count = memories.count { it.albumId == album.id }
                                AureliaCard(onClick = { selectedAlbumId = album.id }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (album.coverUri.isNotBlank() && File(album.coverUri).exists()) {
                                            AsyncImage(
                                                model = File(album.coverUri),
                                                contentDescription = album.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.size(60.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Default.PhotoAlbum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(album.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "$count memory item(s) • ${DateUtils.formatDate(album.createdAt, prefs.dateFormatPattern, isBangla)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (album.occasion.isNotBlank()) {
                                                Text(album.occasion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        IconButton(onClick = {
                                            editingAlbum = album
                                            showAlbumDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Album")
                                        }
                                        IconButton(
                                            onClick = { deleteAlbumConfirm = album },
                                            modifier = Modifier.testTag("delete_album_${album.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Inside an album OR Timeline view
                    if (selectedAlbumId != null) {
                        item {
                            AureliaCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)) {
                                Text("Add to Album", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(onClick = {
                                        quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }) {
                                        Icon(Icons.Default.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Photo", softWrap = false)
                                    }
                                    FilledTonalButton(onClick = {
                                        quickVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }) {
                                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Video", softWrap = false)
                                    }
                                    FilledTonalButton(onClick = {
                                        quickFilePicker.launch(arrayOf("*/*"))
                                    }) {
                                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add File", softWrap = false)
                                    }
                                    Button(onClick = {
                                        editingMemory = null
                                        preAttachedMedia = emptyList()
                                        showMemoryDialog = true
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.addMemory, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = !onlyFavorites,
                                onClick = { onlyFavorites = false },
                                label = { Text(s.all, maxLines = 1, softWrap = false) }
                            )
                            FilterChip(
                                selected = onlyFavorites,
                                onClick = { onlyFavorites = true },
                                label = { Text(s.favorites, maxLines = 1, softWrap = false) }
                            )
                            MemorySortOrder.entries.forEach { order ->
                                FilterChip(
                                    selected = sortOrder == order,
                                    onClick = { sortOrder = order },
                                    label = { Text(order.label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    if (filteredMemories.isEmpty()) {
                        item {
                            AureliaEmptyState(
                                title = if (albums.isEmpty()) "No albums yet" else "No memories here yet",
                                description = if (albums.isEmpty()) {
                                    "Create an album first to organize your photos, videos, files, and stories."
                                } else {
                                    "Add photos, videos, files, or notes to keep them organized in this album."
                                },
                                icon = Icons.Default.PhotoLibrary,
                                actionLabel = if (albums.isEmpty()) s.createAlbum else s.addMemory,
                                onAction = {
                                    if (albums.isEmpty()) {
                                        editingAlbum = null
                                        showAlbumDialog = true
                                    } else {
                                        editingMemory = null
                                        preAttachedMedia = emptyList()
                                        showMemoryDialog = true
                                    }
                                },
                                sticker = AureliaSticker.PRINCESS
                            )
                        }
                    } else {
                        items(filteredMemories, key = { it.id }) { mem ->
                            val media = remember(mem.mediaUrisJson) { vm.parseMediaRefs(mem.mediaUrisJson) }
                            val albumName = albums.find { it.id == mem.albumId }?.title ?: mem.occasion
                            AureliaCard {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(mem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "$albumName • ${DateUtils.formatDate(mem.dateMillis, prefs.dateFormatPattern, isBangla)}" +
                                                if (mem.locationText.isNotBlank()) " • ${mem.locationText}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { vm.saveMemory(mem.copy(isFavorite = !mem.isFavorite)) }) {
                                        Icon(
                                            if (mem.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = s.favorites,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                if (mem.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(mem.description, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (media.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    MediaAttachmentChipRow(
                                        attachments = media,
                                        onOpen = { att ->
                                            when {
                                                att.mimeType.startsWith("video/") -> previewVideo = att
                                                att.mimeType.startsWith("image/") -> previewImage = att
                                                else -> vm.mediaManager.openFile(att.uri, att.mimeType)
                                            }
                                        }
                                    )
                                }
                                if (mem.tagsCsv.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Tags: ${mem.tagsCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    TextButton(onClick = {
                                        editingMemory = mem
                                        preAttachedMedia = emptyList()
                                        showMemoryDialog = true
                                    }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                    if (albums.size > 1) {
                                        TextButton(onClick = { moveMemoryTarget = mem }) {
                                            Text("Move", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }
                                    TextButton(onClick = { deleteMemoryConfirm = mem }) {
                                        Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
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

    if (showAlbumDialog) {
        var title by remember(editingAlbum) { mutableStateOf(editingAlbum?.title ?: "") }
        var occasion by remember(editingAlbum) { mutableStateOf(editingAlbum?.occasion ?: "") }
        var cover by remember(editingAlbum) { mutableStateOf(editingAlbum?.coverUri ?: "") }
        var err by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) vm.importClothingPhoto(uri) { cover = it }
        }
        AlertDialog(
            onDismissRequest = { showAlbumDialog = false },
            title = { Text(if (editingAlbum == null) s.createAlbum else "Edit Album") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Album Title*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("album_title_input")
                    )
                    OutlinedTextField(
                        value = occasion,
                        onValueChange = { occasion = it },
                        label = { Text("Description / Occasion") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text(if (cover.isBlank()) "Pick Cover Photo" else "Change Cover")
                        }
                        if (cover.isNotBlank()) {
                            TextButton(onClick = { cover = "" }) { Text("Clear Cover") }
                        }
                    }
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            err = s.validationRequired
                            return@Button
                        }
                        val target = (editingAlbum ?: MemoryAlbumEntity(title = title.trim())).copy(
                            title = title.trim(),
                            occasion = occasion.trim().ifBlank { title.trim() },
                            coverUri = cover,
                            isDefault = false
                        )
                        vm.saveAlbum(target)
                        showAlbumDialog = false
                    },
                    modifier = Modifier.testTag("save_album_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAlbumDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showMemoryDialog && albums.isNotEmpty()) {
        val defaultAlbum = selectedAlbumId ?: albums.first().id
        val initialMediaJson = remember(editingMemory, preAttachedMedia) {
            editingMemory?.mediaUrisJson ?: if (preAttachedMedia.isNotEmpty()) Json.encodeToString(preAttachedMedia) else "[]"
        }
        val suggestedTitle = remember(editingMemory, preAttachedMedia) {
            editingMemory?.title ?: preAttachedMedia.firstOrNull()?.displayName?.substringBeforeLast('.') ?: ""
        }
        var albumId by remember(editingMemory, defaultAlbum) { mutableStateOf(editingMemory?.albumId ?: defaultAlbum) }
        var title by remember(suggestedTitle) { mutableStateOf(suggestedTitle) }
        var desc by remember(editingMemory) { mutableStateOf(editingMemory?.description ?: "") }
        var dateMillis by remember(editingMemory) { mutableStateOf(editingMemory?.dateMillis ?: System.currentTimeMillis()) }
        var showDatePicker by remember { mutableStateOf(false) }
        var location by remember(editingMemory) { mutableStateOf(editingMemory?.locationText ?: "") }
        var tags by remember(editingMemory) { mutableStateOf(editingMemory?.tagsCsv ?: "") }
        var mediaJson by remember(initialMediaJson) { mutableStateOf(initialMediaJson) }
        var err by remember { mutableStateOf<String?>(null) }

        val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
            if (uris.isNotEmpty()) vm.importMediaAttachments(uris, mediaJson) { mediaJson = it }
        }
        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) vm.importMediaAttachments(uris, mediaJson) { mediaJson = it }
        }

        val currentMedia = remember(mediaJson) { vm.parseMediaRefs(mediaJson) }

        AlertDialog(
            onDismissRequest = { showMemoryDialog = false },
            title = { Text(if (editingMemory == null) s.addMemory else "Edit Memory") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; err = null },
                        label = { Text("Memory Title*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Story / Notes") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Album", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(albums) { a ->
                            FilterChip(
                                selected = albumId == a.id,
                                onClick = { albumId = a.id },
                                label = { Text(a.title) }
                            )
                        }
                    }
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Date: ${DateUtils.formatDate(dateMillis, prefs.dateFormatPattern, isBangla)}")
                    }
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Photos/Videos (${currentMedia.size})", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { docPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Files", maxLines = 1, softWrap = false)
                        }
                    }
                    if (currentMedia.isNotEmpty()) {
                        MediaAttachmentChipRow(
                            attachments = currentMedia,
                            onOpen = {},
                            onRemove = { rem ->
                                mediaJson = Json.encodeToString(currentMedia.filterNot { it == rem })
                            }
                        )
                    }
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            err = s.validationRequired
                            return@Button
                        }
                        val albTitle = albums.find { it.id == albumId }?.title ?: "Album"
                        val mem = (editingMemory ?: MemoryEntity(albumId = albumId, title = title.trim(), dateMillis = dateMillis)).copy(
                            albumId = albumId,
                            title = title.trim(),
                            description = desc.trim(),
                            dateMillis = dateMillis,
                            occasion = albTitle,
                            locationText = location.trim(),
                            tagsCsv = tags.trim(),
                            mediaUrisJson = mediaJson
                        )
                        vm.saveMemory(mem)
                        showMemoryDialog = false
                    },
                    modifier = Modifier.testTag("save_memory_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showMemoryDialog = false }) { Text(s.cancel) } }
        )

        if (showDatePicker) {
            AureliaDatePickerModal(
                initialMillis = dateMillis,
                onDateSelected = { dateMillis = it },
                onDismiss = { showDatePicker = false }
            )
        }
    }

    moveMemoryTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { moveMemoryTarget = null },
            title = { Text("Move to Album") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose destination album for \"${target.title}\":", style = MaterialTheme.typography.bodySmall)
                    albums.filter { it.id != target.albumId }.forEach { alb ->
                        AureliaCard(onClick = {
                            vm.moveMemoryToAlbum(target, alb)
                            moveMemoryTarget = null
                        }) {
                            Text(alb.title, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moveMemoryTarget = null }) { Text(s.cancel) } }
        )
    }

    deleteAlbumConfirm?.let { album ->
        val count = memories.count { it.albumId == album.id }
        ConfirmDeleteDialog(
            title = "Delete Album \"${album.title}\"?",
            message = if (count > 0) {
                "Deleting this album will also permanently delete all $count memory item(s) and their attached media inside it."
            } else {
                "Delete empty album \"${album.title}\"?"
            },
            onConfirm = {
                vm.deleteAlbum(album.id)
                if (selectedAlbumId == album.id) selectedAlbumId = null
                deleteAlbumConfirm = null
            },
            onDismiss = { deleteAlbumConfirm = null }
        )
    }

    deleteMemoryConfirm?.let { mem ->
        ConfirmDeleteDialog(
            title = "Delete Memory?",
            message = "Delete \"${mem.title}\" and its attached media from this album?",
            onConfirm = {
                vm.deleteMemory(mem.id)
                deleteMemoryConfirm = null
            },
            onDismiss = { deleteMemoryConfirm = null }
        )
    }

    if (showSlideshow && filteredMemories.isNotEmpty()) {
        var idx by remember { mutableStateOf(0) }
        LaunchedEffect(filteredMemories.size) {
            while (true) {
                delay(3000L)
                idx = (idx + 1) % filteredMemories.size
            }
        }
        val current = filteredMemories[idx % filteredMemories.size]
        val img = vm.parseMediaRefs(current.mediaUrisJson).firstOrNull { it.mimeType.startsWith("image/") }
        Dialog(onDismissRequest = { showSlideshow = false }) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(current.title, style = MaterialTheme.typography.titleLarge)
                    Text(DateUtils.formatDate(current.dateMillis, prefs.dateFormatPattern, isBangla), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    if (img != null) {
                        AsyncImage(
                            model = File(img.uri),
                            contentDescription = current.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(current.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { showSlideshow = false }) { Text(s.close) }
                }
            }
        }
    }

    previewImage?.let { ImagePreviewDialog(it.uri, it.displayName) { previewImage = null } }
    previewVideo?.let { VideoPlayerDialog(it.uri, it.displayName) { previewVideo = null } }
}
