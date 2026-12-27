package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.local.PersonalFileEntity
import com.example.data.local.PersonalFolderEntity
import com.example.data.local.PersonalNoteEntity
import com.example.ui.components.AureliaCard
import com.example.ui.components.formatBytesReadable
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File

fun folderIconForName(iconName: String): ImageVector = when (iconName.uppercase()) {
    "WORK" -> Icons.Default.Work
    "STUDY" -> Icons.Default.School
    "HEART" -> Icons.Default.Favorite
    "PHOTO" -> Icons.Default.PhotoLibrary
    "DOC" -> Icons.Default.Description
    "MUSIC" -> Icons.Default.MusicNote
    "TRAVEL" -> Icons.Default.FlightTakeoff
    else -> Icons.Default.Folder
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalFolderCard(
    folder: PersonalFolderEntity,
    fileCount: Int,
    noteCount: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val hasCover = remember(folder.coverUri) {
        folder.coverUri.isNotBlank() && File(folder.coverUri).exists()
    }
    AureliaCard(
        onClick = onOpen,
        modifier = Modifier.testTag("folder_card_${folder.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasCover) {
                AsyncImage(
                    model = File(folder.coverUri),
                    contentDescription = folder.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(folder.colorHex).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(folder.colorHex).copy(alpha = 0.5f)),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = folderIconForName(folder.iconName),
                            contentDescription = folder.name,
                            tint = Color(folder.colorHex),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (folder.description.isNotBlank()) {
                    Text(
                        text = folder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$fileCount file${if (fileCount == 1) "" else "s"} • $noteCount note${if (noteCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_folder_btn_${folder.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = s.edit)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_folder_btn_${folder.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalFileItemCard(
    file: PersonalFileEntity,
    isPlayingAudio: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTrash: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val fileExists = remember(file.localPath) { File(file.localPath).exists() }
    AureliaCard(
        onClick = onOpen,
        modifier = Modifier.testTag("personal_file_card_${file.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                file.mimeType.startsWith("image/") && fileExists -> {
                    AsyncImage(
                        model = File(file.localPath),
                        contentDescription = file.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                file.mimeType.startsWith("video/") -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayCircleFilled, contentDescription = "Video", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                file.mimeType.startsWith("audio/") -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlayingAudio) Icons.Default.Stop else Icons.Default.AudioFile,
                                contentDescription = "Audio",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
                file.mimeType == "application/pdf" -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(26.dp))
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = "Document", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = file.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (fileExists) "${file.mimeType} • ${formatBytesReadable(file.sizeBytes)}"
                    else "Stored file unavailable on disk",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (fileExists) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (file.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = s.favorites,
                    tint = if (file.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TextButton(onClick = onOpen) {
                Text(
                    when {
                        file.mimeType.startsWith("image/") -> "Preview"
                        file.mimeType.startsWith("video/") -> "Play"
                        file.mimeType.startsWith("audio/") -> if (isPlayingAudio) "Stop" else "Play"
                        else -> "Open"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }
            TextButton(onClick = onRename) { Text("Rename", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
            TextButton(onClick = onInfo) { Text("Info", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
            TextButton(onClick = onMove) { Text("Move", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
            TextButton(onClick = onShare) { Text(s.exportLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
            TextButton(onClick = onTrash) {
                Text("Remove", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderEditorDialog(
    vm: AureliaViewModel,
    editingFolder: PersonalFolderEntity?,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit = {}
) {
    val s = LocalAureliaStrings.current
    var name by remember(editingFolder) { mutableStateOf(editingFolder?.name ?: "") }
    var description by remember(editingFolder) { mutableStateOf(editingFolder?.description ?: "") }
    var coverUri by remember(editingFolder) { mutableStateOf(editingFolder?.coverUri ?: "") }
    var iconName by remember(editingFolder) { mutableStateOf(editingFolder?.iconName ?: "FOLDER") }
    var colorHex by remember(editingFolder) { mutableStateOf(editingFolder?.colorHex ?: 0xFF9C6ADE) }
    var err by remember { mutableStateOf<String?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.importClothingPhoto(uri) { localPath -> coverUri = localPath }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("folder_editor_dialog"),
        title = { Text(if (editingFolder == null) s.createFolder else "Edit Folder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text("Folder Name *") },
                    placeholder = { Text("e.g., Study PDFs, Receipts, Travel Docs") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_desc_input")
                )

                Text("Folder Icon", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("FOLDER", "WORK", "STUDY", "HEART", "PHOTO", "DOC", "MUSIC", "TRAVEL").forEach { key ->
                        val selected = iconName == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(colorHex).copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) Color(colorHex) else Color.Transparent),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { iconName = key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    folderIconForName(key),
                                    contentDescription = key,
                                    tint = if (selected) Color(colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Text("Folder Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0xFF9C6ADE, 0xFFD84E8A, 0xFF3A9D76, 0xFFB68335, 0xFF3F84BA, 0xFFEC7063).forEach { c ->
                        FilterChip(
                            selected = colorHex == c,
                            onClick = { colorHex = c },
                            label = { Box(Modifier.size(16.dp).clip(CircleShape).background(Color(c))) }
                        )
                    }
                }

                Text("Cover Image (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                if (coverUri.isNotBlank() && File(coverUri).exists()) {
                    AsyncImage(
                        model = File(coverUri),
                        contentDescription = "Folder cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("pick_folder_cover_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (coverUri.isBlank()) "Choose Cover" else "Change Cover", maxLines = 1, softWrap = false)
                    }
                    if (coverUri.isNotBlank()) {
                        TextButton(onClick = { coverUri = "" }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        err = s.validationRequired
                        return@Button
                    }
                    val entity = (editingFolder ?: PersonalFolderEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim(),
                        coverUri = coverUri,
                        iconName = iconName,
                        colorHex = colorHex
                    )
                    vm.saveFolder(entity) { savedId ->
                        onSaved(savedId)
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("save_folder_btn")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun FileInfoDialog(
    file: PersonalFileEntity,
    folderName: String,
    use24Hour: Boolean,
    datePattern: String,
    isBangla: Boolean,
    onDismiss: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val exists = remember(file.localPath) { File(file.localPath).exists() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Information") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Name: ${file.displayName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Folder: $folderName", style = MaterialTheme.typography.bodySmall)
                Text("Type: ${file.mimeType}", style = MaterialTheme.typography.bodySmall)
                Text("Size: ${formatBytesReadable(file.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Added: ${DateUtils.formatDateTime(file.createdAt, use24Hour, isBangla)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Storage Status: ${if (exists) "Stored locally in AURELIA private storage" else "Local copy missing"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (exists) LocalAureliaPalette.current.successColor else MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.close) }
        }
    )
}

@Composable
fun PersonalNoteEditorDialog(
    vm: AureliaViewModel,
    editingNote: PersonalNoteEntity?,
    folders: List<PersonalFolderEntity>,
    initialFolderId: Long?,
    onDismiss: () -> Unit
) {
    val s = LocalAureliaStrings.current
    var title by remember(editingNote) { mutableStateOf(editingNote?.title ?: "") }
    var content by remember(editingNote) { mutableStateOf(editingNote?.content ?: "") }
    var tags by remember(editingNote) { mutableStateOf(editingNote?.tagsCsv ?: "") }
    var folderId by remember(editingNote, folders, initialFolderId) {
        mutableStateOf(editingNote?.folderId ?: initialFolderId ?: folders.firstOrNull()?.id ?: 0L)
    }
    var quickFolderName by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingNote == null) "New Note" else s.edit) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; err = null },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (folders.isEmpty()) {
                    OutlinedTextField(
                        value = quickFolderName,
                        onValueChange = { quickFolderName = it; err = null },
                        label = { Text("New Folder Name *") },
                        placeholder = { Text("Create your first folder for this note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Folder", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(folders, key = { it.id }) { f ->
                            FilterChip(
                                selected = folderId == f.id,
                                onClick = { folderId = f.id },
                                label = { Text(f.name) }
                            )
                        }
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
                    if (folders.isEmpty()) {
                        val fName = quickFolderName.trim()
                        if (fName.isBlank()) {
                            err = "Please enter a folder name to organize this note."
                            return@Button
                        }
                        vm.saveFolder(PersonalFolderEntity(name = fName)) { newFolderId ->
                            vm.saveNote(
                                PersonalNoteEntity(
                                    folderId = newFolderId,
                                    title = title.trim(),
                                    content = content.trim(),
                                    tagsCsv = tags.trim()
                                )
                            )
                        }
                        onDismiss()
                    } else {
                        val targetFolderId = folders.firstOrNull { it.id == folderId }?.id ?: folders.first().id
                        val note = (editingNote ?: PersonalNoteEntity(
                            folderId = targetFolderId,
                            title = title.trim(),
                            content = content.trim()
                        )).copy(
                            folderId = targetFolderId,
                            title = title.trim(),
                            content = content.trim(),
                            tagsCsv = tags.trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                        vm.saveNote(note)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_note_btn")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
