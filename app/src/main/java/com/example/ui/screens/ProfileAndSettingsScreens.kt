package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.CurrencyOption
import com.example.core.DateUtils
import com.example.data.local.ReminderEntity
import com.example.service.BackupCategory
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DecorativeStickerBanner
import com.example.ui.components.ImagePreviewDialog
import com.example.ui.components.ReminderPriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.UnifiedReminderEditorDialog
import com.example.ui.components.formatBytesReadable
import com.example.ui.theme.AureliaAppTheme
import com.example.ui.theme.AureliaLogoAvatar
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.DarkAppearanceMode
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.theme.colorSchemeFor
import com.example.ui.viewmodel.AureliaViewModel
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val profile by vm.profile.collectAsState()

    val savedName = remember(profile) {
        val raw = profile?.displayName?.trim().orEmpty()
        if (raw == "Aurelia Friend" || raw.equals("AURELIA", ignoreCase = true)) "" else raw
    }
    val savedPhoto = remember(profile) { profile?.photoUri.orEmpty() }
    val savedBio = remember(profile) { profile?.bioNote.orEmpty() }
    val savedAge = remember(profile) { profile?.age.orEmpty() }

    var committedName by remember { mutableStateOf(savedName) }
    var committedPhoto by remember { mutableStateOf(savedPhoto) }
    var committedBio by remember { mutableStateOf(savedBio) }
    var committedAge by remember { mutableStateOf(savedAge) }

    var name by remember { mutableStateOf(savedName) }
    var photoUri by remember { mutableStateOf(savedPhoto) }
    var bio by remember { mutableStateOf(savedBio) }
    var age by remember { mutableStateOf(savedAge) }

    LaunchedEffect(savedName, savedPhoto, savedBio, savedAge) {
        committedName = savedName
        committedPhoto = savedPhoto
        committedBio = savedBio
        committedAge = savedAge
        name = savedName
        photoUri = savedPhoto
        bio = savedBio
        age = savedAge
    }
    var showPicturePreview by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = name.trim() != committedName ||
        photoUri != committedPhoto ||
        bio.trim() != committedBio ||
        age.trim() != committedAge

    val handleBack: () -> Unit = {
        if (hasUnsavedChanges) showUnsavedDialog = true else onBack()
    }

    BackHandler(enabled = hasUnsavedChanges) {
        showUnsavedDialog = true
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.importClothingPhoto(uri) { localPath -> photoUri = localPath }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AureliaTopBar(
            title = s.profile,
            subtitle = if (savedName.isNotBlank()) savedName else s.appName,
            onBack = handleBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DecorativeStickerBanner(
                    title = if (name.isNotBlank()) name else s.profile,
                    subtitle = "Optional personal details saved directly on your device.",
                    sticker = AureliaSticker.TIARA
                )
            }

            item {
                AureliaCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.BottomEnd,
                            modifier = Modifier.clickable(enabled = photoUri.isNotBlank() && File(photoUri).exists()) {
                                showPicturePreview = true
                            }
                        ) {
                            if (photoUri.isNotBlank() && File(photoUri).exists()) {
                                AsyncImage(
                                    model = File(photoUri),
                                    contentDescription = s.profile,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, palette.signaturePinkBorder, CircleShape)
                                        .testTag("profile_picture_image")
                                )
                            } else {
                                AureliaLogoAvatar(size = 104.dp)
                            }
                            if (photoUri.isNotBlank() && File(photoUri).exists()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.ZoomIn,
                                            contentDescription = "Preview photo",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.testTag("profile_pick_photo_btn")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoUri.isBlank()) s.importPhoto else "Change Photo", softWrap = false)
                            }
                            if (photoUri.isNotBlank() && File(photoUri).exists()) {
                                OutlinedButton(
                                    onClick = { showPicturePreview = true },
                                    modifier = Modifier.testTag("profile_preview_photo_btn")
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Preview", softWrap = false)
                                }
                                TextButton(
                                    onClick = { photoUri = "" },
                                    modifier = Modifier.testTag("profile_remove_photo_btn")
                                ) {
                                    Text(s.delete, color = MaterialTheme.colorScheme.error, softWrap = false)
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Your Name (Optional)") },
                            placeholder = { Text("e.g. Sarah, Emma, Ayesha") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter(Char::isDigit).take(3) },
                            label = { Text("Age (Optional)") },
                            placeholder = { Text("Optional") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_age_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Personal Affirmation / Note (Optional)") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_bio_input")
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val trimmedName = name.trim()
                                val trimmedBio = bio.trim()
                                val trimmedAge = age.trim()
                                committedName = trimmedName
                                committedPhoto = photoUri
                                committedBio = trimmedBio
                                committedAge = trimmedAge
                                vm.updateProfile(trimmedName, photoUri, trimmedBio, trimmedAge)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.save)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    BackHandler(enabled = showPicturePreview || showUnsavedDialog) {
        when {
            showUnsavedDialog -> showUnsavedDialog = false
            showPicturePreview -> showPicturePreview = false
        }
    }

    if (showPicturePreview && photoUri.isNotBlank()) {
        ImagePreviewDialog(
            pathOrUri = photoUri,
            title = if (name.isNotBlank()) name else s.profile,
            onDismiss = { showPicturePreview = false }
        )
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            modifier = Modifier.testTag("profile_unsaved_dialog"),
            title = { Text("Save Profile Changes?") },
            text = { Text("You have edited your profile information. Would you like to save before leaving?") },
            confirmButton = {
                Button(onClick = {
                    vm.updateProfile(name, photoUri, bio, age)
                    showUnsavedDialog = false
                    onBack()
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUnsavedDialog = false
                    onBack()
                }) { Text("Discard") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit,
    onNavigateBackup: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val prefs by vm.preferences.collectAsState()
    val storage by vm.storageStats.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val playingPath by vm.playingAudioPath.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { vm.refreshStorageStats() }

    var clearConfirmCategory by remember { mutableStateOf<String?>(null) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    var hasNotifPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        vm.setNotificationsEnabled(granted)
        if (!granted) {
            vm.emitMessage("Notification permission denied by Android — open System Settings to enable")
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.selectCustomReminderAudio(uri)
    }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val locGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val exactAlarmReady = remember(prefs) { vm.reminderEngine.canScheduleExactAlarms() }

    Column(modifier = Modifier.fillMaxSize()) {
        AureliaTopBar(title = s.settings, onBack = onBack)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Notification & Reminder Settings
            item {
                SectionHeader(title = "${s.notificationsLabel} & ${s.masterReminders}")
                AureliaCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.notificationsLabel, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (hasNotifPerm) "System permission granted" else "Android notification permission needed",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasNotifPerm) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                            )
                        }
                        Switch(
                            checked = prefs.notificationsEnabled && hasNotifPerm,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.setNotificationsEnabled(enabled)
                                }
                            },
                            modifier = Modifier.testTag("settings_notifications_switch")
                        )
                    }

                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        }) {
                            Text("Open Android Notification Settings")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.cardBorder)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.masterReminders, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Schedule & deliver timed task, event, and wellness alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.masterRemindersEnabled,
                            onCheckedChange = { vm.setMasterReminders(it) },
                            modifier = Modifier.testTag("settings_reminders_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.cardBorder)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.vibration, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Respects device silent mode & notification channels",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.vibrationEnabled,
                            onCheckedChange = { vm.setVibration(it) },
                            modifier = Modifier.testTag("settings_vibration_switch")
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Details in Notifications", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.notificationPreview,
                            onCheckedChange = { vm.setNotificationPreview(it) }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.cardBorder)

                    Text("Reminder Sound", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (prefs.customSoundName.isNotBlank()) prefs.customSoundName else s.defaultSound,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.testTag("settings_pick_audio_btn")
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (prefs.customSoundUri.isBlank()) s.customSound else "Replace Audio", softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { vm.previewReminderSound() },
                            modifier = Modifier.testTag("settings_preview_audio_btn")
                        ) {
                            val isPlaying = prefs.customSoundUri.isNotBlank() && playingPath == prefs.customSoundUri
                            Icon(
                                if (isPlaying) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlaying) "Stop" else s.previewSound, softWrap = false)
                        }
                        if (prefs.customSoundUri.isNotBlank()) {
                            TextButton(
                                onClick = { vm.resetReminderSoundToDefault() },
                                modifier = Modifier.testTag("settings_remove_audio_btn")
                            ) {
                                Text("Remove Audio", color = MaterialTheme.colorScheme.error, softWrap = false)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Default Snooze Duration", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15, 30).forEach { min ->
                            FilterChip(
                                selected = prefs.defaultSnoozeMinutes == min,
                                onClick = { vm.setDefaultSnooze(min) },
                                label = { Text("${min}m") }
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (exactAlarmReady) "Exact Alarm Scheduling: Allowed"
                            else "Exact Alarm Scheduling: Restricted by Android (approximate delivery used unless allowed in system settings)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (exactAlarmReady) palette.successColor else MaterialTheme.colorScheme.error
                        )
                        if (!exactAlarmReady) {
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            }) {
                                Text("Allow Exact Alarms in Android Settings")
                            }
                        }
                    }
                }
            }

            // 2. Five Main Themes + Dark Mode + Decorative Stickers Toggle
            item {
                SectionHeader(title = s.appearance)
                AureliaCard {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AureliaAppTheme.entries) { theme ->
                            val selected = prefs.theme == theme
                            val previewScheme = colorSchemeFor(theme, isDark = false)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) previewScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else palette.cardBorder
                                ),
                                modifier = Modifier
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { vm.setTheme(theme) }
                                    .testTag("theme_${theme.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Mini visual UI preview card
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = previewScheme.background,
                                        border = BorderStroke(1.dp, previewScheme.outline),
                                        modifier = Modifier.fillMaxWidth().height(52.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    Modifier
                                                        .height(8.dp)
                                                        .width(44.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(previewScheme.primary)
                                                )
                                                Box(
                                                    Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(previewScheme.secondary)
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(
                                                    Modifier
                                                        .weight(1f)
                                                        .height(14.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(previewScheme.primaryContainer)
                                                )
                                                Box(
                                                    Modifier
                                                        .weight(1f)
                                                        .height(14.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(previewScheme.secondaryContainer)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = if (prefs.language == AppLanguage.BN) theme.banglaName else theme.englishName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(s.darkAppearance, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkAppearanceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.darkMode == mode,
                                onClick = { vm.setDarkMode(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.testTag("darkmode_${mode.id}")
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.cardBorder)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Decorative Stickers & Flowers", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Princess, fashion & floral ornaments across AURELIA",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.appStickersEnabled,
                            onCheckedChange = { vm.setAppStickersEnabled(it) },
                            modifier = Modifier.testTag("settings_app_stickers_switch")
                        )
                    }
                }
            }

            // 3. Language Settings
            item {
                SectionHeader(title = s.language)
                AureliaCard {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.language == lang,
                                onClick = { vm.setLanguage(lang) },
                                label = { Text(lang.nativeName) },
                                leadingIcon = if (prefs.language == lang) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.testTag("lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // 4. Currency & Planner Preferences
            item {
                SectionHeader(title = "${s.currency} & Planner")
                AureliaCard {
                    Text(s.currency, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyOption.entries.forEach { c ->
                            FilterChip(
                                selected = prefs.currencyCode == c.code,
                                onClick = { vm.setCurrency(c.code) },
                                label = { Text(c.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("24-Hour Time Format")
                        Switch(checked = prefs.use24HourTime, onCheckedChange = { vm.setUse24Hour(it) })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Week Starts on Sunday")
                        Switch(checked = prefs.firstDaySunday, onCheckedChange = { vm.setFirstDaySunday(it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Default Calendar View", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "MONTH" to s.monthlyView,
                            "WEEK" to s.weeklyView,
                            "DAY" to s.dailyView,
                            "LIST" to s.listView
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = prefs.defaultCalendarView == key,
                                onClick = { vm.setDefaultCalendarView(key) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // 5. Scheduled Reminders Manager (Inline inside Settings) & Backup Shortcut
            item {
                val activeList = remember(reminders) {
                    reminders.filter { it.status != "COMPLETED" && it.status != "DISMISSED" }
                }
                SectionHeader(title = "Scheduled Reminders (${activeList.size})")
                AureliaCard {
                    if (activeList.isEmpty()) {
                        Text(
                            "No pending reminders. Reminders created in Calendar, Tasks, Health Care, Exercise, Nutrition, Wallet, or Safe Journey appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeList.take(20).forEach { rem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(rem.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                                            ReminderPriorityBadge(rem.priority)
                                        }
                                        Text(
                                            "${rem.sourceModule} • ${DateUtils.formatDateTime(rem.triggerAtMillis, prefs.use24HourTime, prefs.language.code == "bn")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = rem.isEnabled,
                                        onCheckedChange = { vm.toggleReminderEnabled(rem, it) }
                                    )
                                    IconButton(onClick = { editingReminder = rem }) {
                                        Icon(Icons.Default.Edit, contentDescription = s.edit)
                                    }
                                    IconButton(onClick = { vm.completeReminder(rem) }) {
                                        Icon(Icons.Default.Check, contentDescription = s.markCompleted, tint = palette.successColor)
                                    }
                                    IconButton(onClick = { vm.deleteReminder(rem.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.6f))
                            }
                            Text(
                                "Priority shapes reminder presentation where Android allows; device Do Not Disturb and battery restrictions remain controlled by Android.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                AureliaCard(onClick = onNavigateBackup) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.backupRestore, style = MaterialTheme.typography.titleMedium)
                            Text("Export local JSON backup & duplicate-safe restore", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }

            // 6. Storage Management
            item {
                SectionHeader(title = s.storageManagement)
                AureliaCard {
                    Text("Total Local Storage: ${formatBytesReadable(storage.totalBytes)}", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text("• Images & Videos: ${formatBytesReadable(storage.imagesVideosBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("• Audio & Voice Notes: ${formatBytesReadable(storage.audioBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("• Documents & Exports: ${formatBytesReadable(storage.documentsBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("• Local Room Database: ${formatBytesReadable(storage.databaseBytes)}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    Text("Selected Data Cleanup", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("TASKS", "CALENDAR", "WALLET", "HEALTH", "EXERCISE", "NUTRITION", "TRAVEL_PLANS", "MEMORIES", "PERSONAL_SPACE", "STYLE", "REMINDERS").forEach { cat ->
                            OutlinedButton(onClick = { clearConfirmCategory = cat }) {
                                Text("Clear $cat", softWrap = false)
                            }
                        }
                    }
                }
            }

            // 7. Privacy & Permissions Overview
            item {
                SectionHeader(title = s.privacyInfo)
                AureliaCard {
                    Text(
                        "All personal data, photos, audio, notes, wallet entries, and safety contacts remain stored strictly on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("• Notifications: ${if (hasNotifPerm) "Granted" else "Not granted"}", style = MaterialTheme.typography.bodySmall)
                    Text("• Microphone (Voice Recorder): ${if (micGranted) "Granted" else "Requested on use"}", style = MaterialTheme.typography.bodySmall)
                    Text("• Location (AURELIA SAFE): ${if (locGranted) "Granted" else "Requested on use"}", style = MaterialTheme.typography.bodySmall)
                    Text("• Media Pickers: Zero-permission Android Photo & Document Pickers", style = MaterialTheme.typography.bodySmall)
                }
            }

            // 8. Help & Support + App Information
            item {
                SectionHeader(title = s.helpAndSupport)
                val faqs = listOf(
                    "How do reminders & custom sounds work?" to "Set exact reminder times directly inside Calendar, Tasks, Health Care, Exercise, Nutrition, Wallet, or Safe Journey, and manage sound or scheduled reminders here in Settings. Custom audio files are copied locally into AURELIA so they keep working offline.",
                    "How does AURELIA SAFE work offline?" to "Trusted contacts, emergency notes, and SOS message preparation work 100% offline. Tapping SOS opens your device's SMS or Dialer app with your message and last known coordinates prefilled.",
                    "How do I move my data to another phone?" to "Open Backup & Restore, select the categories to export, and save the generated JSON file via Android's share/storage sheet. On your next device, import that JSON file to restore without duplicates."
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    faqs.forEachIndexed { idx, (q, a) ->
                        val open = expandedFaqIndex == idx
                        AureliaCard(onClick = { expandedFaqIndex = if (open) null else idx }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Icon(
                                    if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                            }
                            AnimatedVisibility(visible = open) {
                                Column {
                                    Spacer(Modifier.height(6.dp))
                                    Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = s.aboutAurelia)
                DecorativeStickerBanner(
                    title = "AURELIA v1.0.0",
                    subtitle = s.tagline,
                    sticker = AureliaSticker.FASHION
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    BackHandler(enabled = clearConfirmCategory != null || editingReminder != null) {
        when {
            editingReminder != null -> editingReminder = null
            clearConfirmCategory != null -> clearConfirmCategory = null
        }
    }

    editingReminder?.let { target ->
        UnifiedReminderEditorDialog(
            dialogTitle = "Edit Reminder",
            existingReminder = target,
            sourceModule = target.sourceModule,
            use24Hour = prefs.use24HourTime,
            dateFormatPattern = prefs.dateFormatPattern,
            isBangla = prefs.language.code == "bn",
            onSave = { title, desc, cfg ->
                vm.saveReminder(
                    target.copy(
                        title = title,
                        description = desc,
                        triggerAtMillis = cfg.triggerAtMillis,
                        priority = cfg.priority,
                        repeatRule = cfg.repeatRule,
                        isEnabled = cfg.isEnabled,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                editingReminder = null
            },
            onDelete = {
                vm.deleteReminder(target.id)
                editingReminder = null
            },
            onDismiss = { editingReminder = null }
        )
    }

    if (clearConfirmCategory != null) {
        val cat = clearConfirmCategory!!
        ConfirmDeleteDialog(
            title = "Clear $cat?",
            message = "This removes all local $cat entries from this device. Export a backup first if you want to keep them.",
            onConfirm = {
                vm.clearCategoryData(cat)
                clearConfirmCategory = null
            },
            onDismiss = { clearConfirmCategory = null }
        )
    }
}

@Composable
fun BackupRestoreScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val preview by vm.backupPreview.collectAsState()
    var selectedCategories by remember { mutableStateOf(BackupCategory.entries.toSet()) }
    var mergeSkipDuplicates by remember { mutableStateOf(true) }

    BackHandler(enabled = preview != null) {
        vm.clearBackupPreview()
    }

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.inspectBackup(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AureliaTopBar(title = s.backupRestore, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AureliaCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Text(s.backupWarning, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                SectionHeader(title = s.createBackup)
                AureliaCard {
                    Text("Select categories to include:", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    BackupCategory.entries.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { cat ->
                                val checked = cat in selectedCategories
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedCategories = if (checked) selectedCategories - cat else selectedCategories + cat
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            selectedCategories = if (it) selectedCategories + cat else selectedCategories - cat
                                        }
                                    )
                                    Text(cat.label, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { vm.exportBackup(selectedCategories) },
                        modifier = Modifier.fillMaxWidth().testTag("export_backup_btn")
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.createBackup)
                    }
                }
            }

            item {
                SectionHeader(title = s.restoreBackup)
                AureliaCard {
                    Button(
                        onClick = { importPicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("import_backup_btn")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Select Backup JSON File")
                    }

                    preview?.let { p ->
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))
                        Text("Backup Preview Ready", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Exported: ${DateUtils.formatDateTime(p.exportedAtMillis)}", style = MaterialTheme.typography.bodySmall)
                        Text("Records found: ${p.totalRecords}", style = MaterialTheme.typography.bodySmall)
                        Text("Categories: ${p.categories.joinToString()}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = mergeSkipDuplicates, onCheckedChange = { mergeSkipDuplicates = it })
                            Text("Prevent duplicate records during restore", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.confirmRestore(mergeSkipDuplicates) },
                                modifier = Modifier.weight(1f)
                            ) { Text(s.confirm) }
                            OutlinedButton(
                                onClick = { vm.clearBackupPreview() },
                                modifier = Modifier.weight(1f)
                            ) { Text(s.cancel) }
                        }
                    }
                }
            }
        }
    }
}
