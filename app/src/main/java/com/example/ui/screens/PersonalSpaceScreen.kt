package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalSpaceScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val context = LocalContext.current
    val prefs by vm.preferences.collectAsState()
    val folders by vm.folders.collectAsState()
    val notes by vm.notes.collectAsState()
    val files by vm.personalFiles.collectAsState()
    val recordings by vm.voiceRecordings.collectAsState()
    val isRecording by vm.isRecording.collectAsState()
    val isPaused by vm.isRecordingPaused.collectAsState()
    val elapsedMs by vm.recordingElapsedMs.collectAsState()
    val playingPath by vm.playingAudioPath.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var selectedTab by remember { mutableStateOf(0) } // 0=Folders, 1=Notes, 2=Recorder, 3=Trash
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var folderFileSearch by remember { mutableStateOf("") }

    var showFolderEditor by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<PersonalFolderEntity?>(null) }
    var deletingFolder by remember { mutableStateOf<PersonalFolderEntity?>(null) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<PersonalNoteEntity?>(null) }

    var recordingTitleInput by remember { mutableStateOf("") }
    var renameRecTarget by remember { mutableStateOf<VoiceRecordingEntity?>(null) }
    var renameFileTarget by remember { mutableStateOf<PersonalFileEntity?>(null) }
    var infoFileTarget by remember { mutableStateOf<PersonalFileEntity?>(null) }
    var moveFileTarget by remember { mutableStateOf<PersonalFileEntity?>(null) }
    var previewImgPath by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previewVideoPath by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAddFilesChooser by remember { mutableStateOf(false) }

    val selectedFolder = remember(folders, selectedFolderId) {
        folders.firstOrNull { it.id == selectedFolderId }
    }

    LaunchedEffect(folders, selectedFolderId) {
        if (selectedFolderId != null && folders.none { it.id == selectedFolderId }) {
            selectedFolderId = null
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        val fId = selectedFolder?.id ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) vm.importPersonalFiles(fId, uris)
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val fId = selectedFolder?.id ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) vm.importPersonalFiles(fId, uris)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startRecording()
        else vm.emitMessage("Microphone permission is needed to record voice notes")
    }

    val nonTrashedFiles = remember(files) { files.filter { !it.isTrashed } }
    val trashedFiles = remember(files) { files.filter { it.isTrashed } }

    val folderFiles = remember(nonTrashedFiles, selectedFolder, folderFileSearch) {
        val fId = selectedFolder?.id ?: return@remember emptyList()
        nonTrashedFiles.filter { f ->
            f.folderId == fId &&
                (folderFileSearch.isBlank() || f.displayName.contains(folderFileSearch, true) || f.mimeType.contains(folderFileSearch, true))
        }
    }

    val filteredFolders = remember(folders, searchQuery) {
        if (searchQuery.isBlank()) folders
        else folders.filter {
            it.name.contains(searchQuery, true) || it.description.contains(searchQuery, true)
        }
    }

    val globalMatchingFiles = remember(nonTrashedFiles, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else nonTrashedFiles.filter { it.displayName.contains(searchQuery, true) }
    }

    val filteredNotes = remember(notes, selectedFolderId, searchQuery) {
        notes.filter { n ->
            (selectedFolderId == null || n.folderId == selectedFolderId) &&
                (searchQuery.isBlank() || n.title.contains(searchQuery, true) || n.content.contains(searchQuery, true) || n.tagsCsv.contains(searchQuery, true))
        }
    }

    val openFileAction: (PersonalFileEntity) -> Unit = { file ->
        vm.updatePersonalFile(file.copy(lastOpenedAt = System.currentTimeMillis()))
        val exists = File(file.localPath).exists()
        if (!exists) {
            vm.emitMessage("Stored local file is missing or was removed")
        } else when {
            file.mimeType.startsWith("image/") -> previewImgPath = file.localPath to file.displayName
            file.mimeType.startsWith("video/") -> previewVideoPath = file.localPath to file.displayName
            file.mimeType.startsWith("audio/") -> vm.playOrStopAudio(file.localPath)
            else -> vm.openPersonalFileExternally(file)
        }
    }

    val stepBack: () -> Unit = {
        when {
            selectedFolder != null -> {
                selectedFolderId = null
                folderFileSearch = ""
            }
            else -> onBack()
        }
    }

    val anyOverlayOpen = showFolderEditor || deletingFolder != null || showNoteDialog ||
        renameRecTarget != null || renameFileTarget != null || infoFileTarget != null ||
        moveFileTarget != null || previewImgPath != null || previewVideoPath != null ||
        showAddFilesChooser

    BackHandler(enabled = anyOverlayOpen || selectedFolder != null) {
        when {
            previewVideoPath != null -> previewVideoPath = null
            previewImgPath != null -> previewImgPath = null
            showAddFilesChooser -> showAddFilesChooser = false
            infoFileTarget != null -> infoFileTarget = null
            renameFileTarget != null -> renameFileTarget = null
            moveFileTarget != null -> moveFileTarget = null
            renameRecTarget != null -> renameRecTarget = null
            deletingFolder != null -> deletingFolder = null
            showNoteDialog -> showNoteDialog = false
            showFolderEditor -> showFolderEditor = false
            selectedFolder != null -> {
                selectedFolderId = null
                folderFileSearch = ""
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            when {
                selectedFolder != null -> FloatingActionButton(
                    onClick = { showAddFilesChooser = true },
                    modifier = Modifier.testTag("folder_add_files_fab")
                ) { Icon(Icons.Default.UploadFile, contentDescription = s.uploadDocument) }
                selectedTab == 0 -> FloatingActionButton(
                    onClick = { editingFolder = null; showFolderEditor = true },
                    modifier = Modifier.testTag("create_folder_fab")
                ) { Icon(Icons.Default.CreateNewFolder, contentDescription = s.createFolder) }
                selectedTab == 1 -> FloatingActionButton(
                    onClick = { editingNote = null; showNoteDialog = true },
                    modifier = Modifier.testTag("add_note_fab")
                ) { Icon(Icons.Default.NoteAdd, contentDescription = s.add) }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).testTag("personal_space_screen")) {
            AureliaTopBar(
                title = selectedFolder?.name ?: s.personalSpace,
                subtitle = if (selectedFolder != null) {
                    "${folderFiles.size} file${if (folderFiles.size == 1) "" else "s"} in folder"
                } else {
                    "${folders.size} folder${if (folders.size == 1) "" else "s"} • ${nonTrashedFiles.size} files • ${notes.size} notes"
                },
                onBack = stepBack
            )

            if (selectedFolder != null) {
                // Inside Folder Details View
                val folder = selectedFolder
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("personal_folder_detail_view"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AureliaCard(containerColor = palette.signaturePinkSurface.copy(alpha = 0.65f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val hasCover = folder.coverUri.isNotBlank() && File(folder.coverUri).exists()
                                if (hasCover) {
                                    AsyncImage(
                                        model = File(folder.coverUri),
                                        contentDescription = folder.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(folder.colorHex).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, Color(folder.colorHex).copy(alpha = 0.5f)),
                                        modifier = Modifier.size(60.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                folderIconForName(folder.iconName),
                                                contentDescription = folder.name,
                                                tint = Color(folder.colorHex),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (folder.description.isNotBlank()) {
                                        Text(folder.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${folderFiles.size} stored item${if (folderFiles.size == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { showAddFilesChooser = true },
                                    modifier = Modifier.testTag("add_files_folder_btn")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Files", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = { editingFolder = folder; showFolderEditor = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Folder", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { deletingFolder = folder },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.delete, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    if (nonTrashedFiles.any { it.folderId == folder.id }) {
                        item {
                            OutlinedTextField(
                                value = folderFileSearch,
                                onValueChange = { folderFileSearch = it },
                                placeholder = { Text("Search files in ${folder.name}") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("folder_file_search_input")
                            )
                        }
                    }

                    if (folderFiles.isEmpty()) {
                        item {
                            AureliaEmptyState(
                                title = if (folderFileSearch.isBlank()) "This folder is empty" else "No matching files",
                                description = if (folderFileSearch.isBlank()) {
                                    "Import photos, videos, PDFs, documents, or audio files privately into \"${folder.name}\"."
                                } else {
                                    "Try another filename or clear the search filter."
                                },
                                icon = Icons.Default.FolderOpen,
                                sticker = AureliaSticker.TIARA,
                                actionLabel = if (folderFileSearch.isBlank()) "Add Files" else null,
                                onAction = if (folderFileSearch.isBlank()) ({ showAddFilesChooser = true }) else null,
                                modifier = Modifier.testTag("personal_folder_empty_state")
                            )
                        }
                    } else {
                        items(folderFiles, key = { it.id }) { file ->
                            PersonalFileItemCard(
                                file = file,
                                isPlayingAudio = playingPath == file.localPath,
                                onOpen = { openFileAction(file) },
                                onRename = { renameFileTarget = file },
                                onInfo = { infoFileTarget = file },
                                onMove = { moveFileTarget = file },
                                onShare = { vm.sharePath(file.localPath, file.mimeType, file.displayName) },
                                onToggleFavorite = { vm.updatePersonalFile(file.copy(isFavorite = !file.isFavorite)) },
                                onTrash = { vm.updatePersonalFile(file.copy(isTrashed = true)) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            } else {
                // Root Personal Space Tabs
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("${s.foldersTab} (${folders.size})", maxLines = 1, softWrap = false) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${s.notesTab} (${notes.size})", maxLines = 1, softWrap = false) })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(s.recorderTab, maxLines = 1, softWrap = false) })
                    Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("${s.trashTab} (${trashedFiles.size})", maxLines = 1, softWrap = false) })
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("personal_space_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab < 2 && (folders.isNotEmpty() || notes.isNotEmpty() || nonTrashedFiles.isNotEmpty())) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search folders, files or notes") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("personal_space_search_input")
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            item {
                                SectionHeader(
                                    title = "${s.foldersTab} (${filteredFolders.size})",
                                    actionLabel = "+ ${s.createFolder}",
                                    onAction = { editingFolder = null; showFolderEditor = true }
                                )
                            }
                            if (folders.isEmpty()) {
                                item {
                                    AureliaEmptyState(
                                        title = "No folders created yet",
                                        description = "Create your own personal folders to organize documents, PDFs, photos, videos, and audio privately on your device.",
                                        icon = Icons.Default.CreateNewFolder,
                                        sticker = AureliaSticker.TIARA,
                                        actionLabel = s.createFolder,
                                        onAction = { editingFolder = null; showFolderEditor = true },
                                        modifier = Modifier.testTag("personal_space_empty_folders")
                                    )
                                }
                            } else {
                                if (filteredFolders.isEmpty() && globalMatchingFiles.isEmpty()) {
                                    item {
                                        AureliaEmptyState(
                                            title = "No matching folders or files",
                                            description = "Try a different search keyword.",
                                            icon = Icons.Default.SearchOff
                                        )
                                    }
                                } else {
                                    items(filteredFolders, key = { it.id }) { folder ->
                                        val fCount = nonTrashedFiles.count { it.folderId == folder.id }
                                        val nCount = notes.count { it.folderId == folder.id }
                                        PersonalFolderCard(
                                            folder = folder,
                                            fileCount = fCount,
                                            noteCount = nCount,
                                            onOpen = {
                                                folderFileSearch = ""
                                                selectedFolderId = folder.id
                                            },
                                            onEdit = { editingFolder = folder; showFolderEditor = true },
                                            onDelete = { deletingFolder = folder }
                                        )
                                    }
                                }

                                if (globalMatchingFiles.isNotEmpty()) {
                                    item { SectionHeader(title = "Matching Files (${globalMatchingFiles.size})") }
                                    items(globalMatchingFiles, key = { "search_file_${it.id}" }) { file ->
                                        PersonalFileItemCard(
                                            file = file,
                                            isPlayingAudio = playingPath == file.localPath,
                                            onOpen = { openFileAction(file) },
                                            onRename = { renameFileTarget = file },
                                            onInfo = { infoFileTarget = file },
                                            onMove = { moveFileTarget = file },
                                            onShare = { vm.sharePath(file.localPath, file.mimeType, file.displayName) },
                                            onToggleFavorite = { vm.updatePersonalFile(file.copy(isFavorite = !file.isFavorite)) },
                                            onTrash = { vm.updatePersonalFile(file.copy(isTrashed = true)) }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                SectionHeader(
                                    title = "${s.notesTab} (${filteredNotes.size})",
                                    actionLabel = "+ ${s.add}",
                                    onAction = { editingNote = null; showNoteDialog = true }
                                )
                            }
                            if (filteredNotes.isEmpty()) {
                                item {
                                    AureliaEmptyState(
                                        title = s.noDataTitle,
                                        description = "Write personal notes, study summaries, or private thoughts organized inside your folders.",
                                        icon = Icons.Default.EditNote,
                                        actionLabel = s.add,
                                        onAction = { editingNote = null; showNoteDialog = true },
                                        sticker = AureliaSticker.TIARA
                                    )
                                }
                            } else {
                                items(filteredNotes, key = { it.id }) { note ->
                                    val folderName = folders.firstOrNull { it.id == note.folderId }?.name ?: "Folder"
                                    AureliaCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                                                Text(folderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { vm.saveNote(note.copy(isFavorite = !note.isFavorite)) }, modifier = Modifier.size(28.dp)) {
                                                Icon(if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = s.favorites, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                                        if (note.tagsCsv.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text("Tags: ${note.tagsCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            TextButton(onClick = { editingNote = note; showNoteDialog = true }) { Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                            TextButton(onClick = { vm.deleteNote(note.id) }) {
                                                Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            item {
                                AureliaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                    Text(s.recorderTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = DateUtils.formatDurationMs(elapsedMs),
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = when {
                                            isRecording && isPaused -> "Recording Paused"
                                            isRecording -> "Recording Audio..."
                                            else -> "Ready to Record"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    if (isRecording) {
                                        OutlinedTextField(
                                            value = recordingTitleInput,
                                            onValueChange = { recordingTitleInput = it },
                                            label = { Text("Recording Name") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!isRecording) {
                                            Button(
                                                onClick = {
                                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) vm.startRecording()
                                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                },
                                                modifier = Modifier.testTag("start_recording_btn")
                                            ) {
                                                Icon(Icons.Default.Mic, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(s.startRecording, maxLines = 1, softWrap = false)
                                            }
                                        } else {
                                            OutlinedButton(onClick = { vm.togglePauseRecording() }) {
                                                Text(if (isPaused) s.resume else s.pause, maxLines = 1, softWrap = false)
                                            }
                                            Button(
                                                onClick = {
                                                    vm.stopAndSaveRecording(recordingTitleInput, selectedFolderId)
                                                    recordingTitleInput = ""
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                            ) { Text(s.stopAndSave, maxLines = 1, softWrap = false) }
                                        }
                                    }
                                }
                            }

                            item { SectionHeader(title = "Saved Recordings (${recordings.size})") }
                            if (recordings.isEmpty()) {
                                item {
                                    AureliaEmptyState(
                                        title = s.noDataTitle,
                                        description = "Tap Start Recording to capture real voice memos stored locally.",
                                        icon = Icons.Default.GraphicEq,
                                        sticker = AureliaSticker.TIARA
                                    )
                                }
                            } else {
                                items(recordings, key = { it.id }) { rec ->
                                    val isPlaying = playingPath == rec.localPath
                                    AureliaCard {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { vm.playOrStopAudio(rec.localPath) }) {
                                                Icon(
                                                    if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = if (isPlaying) "Stop" else "Play",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${DateUtils.formatDurationMs(rec.durationMs)} • ${DateUtils.formatDateTime(rec.createdAt)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { renameRecTarget = rec }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Rename")
                                            }
                                            IconButton(onClick = { vm.deleteRecording(rec) }) {
                                                Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            item { SectionHeader(title = "${s.trashTab} (${trashedFiles.size})") }
                            if (trashedFiles.isEmpty()) {
                                item {
                                    AureliaEmptyState(
                                        title = "Recycle Bin is empty",
                                        description = "Files removed from folders appear here before permanent deletion.",
                                        icon = Icons.Default.DeleteOutline,
                                        sticker = AureliaSticker.TIARA
                                    )
                                }
                            } else {
                                items(trashedFiles, key = { it.id }) { file ->
                                    AureliaCard {
                                        Text(file.displayName, style = MaterialTheme.typography.titleSmall)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            TextButton(onClick = { vm.updatePersonalFile(file.copy(isTrashed = false)) }) { Text("Restore", maxLines = 1, softWrap = false) }
                                            TextButton(onClick = { vm.purgePersonalFile(file) }) {
                                                Text("Delete Permanently", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false)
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

    if (showAddFilesChooser && selectedFolder != null) {
        AlertDialog(
            onDismissRequest = { showAddFilesChooser = false },
            title = { Text("Add Files to \"${selectedFolder.name}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose how you want to import files privately into AURELIA's local storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showAddFilesChooser = false
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_photos_videos_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Photos & Videos")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddFilesChooser = false
                            docPicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_documents_audio_btn")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("PDFs, Documents & Audio")
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddFilesChooser = false }) { Text(s.cancel) } }
        )
    }

    if (showFolderEditor) {
        FolderEditorDialog(
            vm = vm,
            editingFolder = editingFolder,
            onDismiss = { showFolderEditor = false }
        )
    }

    deletingFolder?.let { folder ->
        val fCount = nonTrashedFiles.count { it.folderId == folder.id }
        val nCount = notes.count { it.folderId == folder.id }
        ConfirmDeleteDialog(
            title = "Delete \"${folder.name}\"?",
            message = "Deleting this folder will also permanently remove its $fCount file(s) and $nCount note(s) from AURELIA's local storage. Original files outside AURELIA on your device will not be affected.",
            onConfirm = {
                vm.deleteFolder(folder)
                if (selectedFolderId == folder.id) selectedFolderId = null
                deletingFolder = null
            },
            onDismiss = { deletingFolder = null }
        )
    }

    if (showNoteDialog) {
        PersonalNoteEditorDialog(
            vm = vm,
            editingNote = editingNote,
            folders = folders,
            initialFolderId = selectedFolderId,
            onDismiss = { showNoteDialog = false }
        )
    }

    renameFileTarget?.let { file ->
        var newName by remember(file.id) { mutableStateOf(file.displayName) }
        AlertDialog(
            onDismissRequest = { renameFileTarget = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.renamePersonalFile(file, newName)
                    renameFileTarget = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { renameFileTarget = null }) { Text(s.cancel) } }
        )
    }

    infoFileTarget?.let { file ->
        val fName = folders.firstOrNull { it.id == file.folderId }?.name ?: "Folder"
        FileInfoDialog(
            file = file,
            folderName = fName,
            use24Hour = prefs.use24HourTime,
            datePattern = prefs.dateFormatPattern,
            isBangla = isBangla,
            onDismiss = { infoFileTarget = null }
        )
    }

    renameRecTarget?.let { rec ->
        var newName by remember { mutableStateOf(rec.title) }
        AlertDialog(
            onDismissRequest = { renameRecTarget = null },
            title = { Text("Rename Recording") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = { vm.renameRecording(rec, newName); renameRecTarget = null }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { renameRecTarget = null }) { Text(s.cancel) } }
        )
    }

    moveFileTarget?.let { file ->
        AlertDialog(
            onDismissRequest = { moveFileTarget = null },
            title = { Text("Move '${file.displayName}' to Folder") },
            text = {
                Column {
                    folders.forEach { f ->
                        TextButton(onClick = {
                            vm.updatePersonalFile(file.copy(folderId = f.id))
                            moveFileTarget = null
                        }) { Text(f.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moveFileTarget = null }) { Text(s.cancel) } }
        )
    }

    previewImgPath?.let { (path, title) -> ImagePreviewDialog(path, title) { previewImgPath = null } }
    previewVideoPath?.let { (path, title) -> VideoPlayerDialog(path, title) { previewVideoPath = null } }
}
