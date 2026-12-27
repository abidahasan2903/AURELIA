package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.DateUtils
import com.example.data.local.TrustedContactEntity
import com.example.service.DirectSosSmsResult
import com.example.ui.components.AureliaCard
import com.example.ui.components.AureliaEmptyState
import com.example.ui.components.AureliaTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import kotlinx.coroutines.delay
import kotlin.math.sqrt

private data class PickedContactDraft(
    val name: String,
    val phone: String,
    val error: String?
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafeScreen(
    vm: AureliaViewModel,
    onBack: (() -> Unit)? = null
) {
    val s = LocalAureliaStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current

    val prefs by vm.preferences.collectAsState()
    val contacts by vm.trustedContacts.collectAsState()
    val journeys by vm.safeJourneys.collectAsState()
    val logs by vm.sosLogs.collectAsState()
    val lastLoc by vm.lastLocation.collectAsState()
    val isPreparingSos by vm.isPreparingSos.collectAsState()
    val preparedSos by vm.preparedSos.collectAsState()
    val lastPreparedSummary by vm.lastPreparedSosSummary.collectAsState()

    var countdownRemaining by remember { mutableStateOf<Int?>(null) }
    var waitingForLocationPermForSos by remember { mutableStateOf(false) }
    var isLifecycleResumed by remember { mutableStateOf(true) }
    var sawPauseDuringPermRequest by remember { mutableStateOf(false) }

    var showContactDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<TrustedContactEntity?>(null) }
    var deletingContact by remember { mutableStateOf<TrustedContactEntity?>(null) }
    var pickedContactDraft by remember { mutableStateOf<PickedContactDraft?>(null) }
    var showJourneyDialog by remember { mutableStateOf(false) }
    var showSafetySettingsDialog by remember { mutableStateOf(false) }

    var hasLocationPerm by remember { mutableStateOf(vm.safetyHelper.hasLocationPermission()) }
    var isGpsEnabled by remember { mutableStateOf(vm.safetyHelper.isLocationProviderEnabled()) }
    var isOnline by remember { mutableStateOf(vm.safetyHelper.isNetworkOnline()) }
    var smsSendStatus by remember { mutableStateOf<String?>(null) }

    fun submitPreparedSos(payload: AureliaViewModel.SosPreparedPayload) {
        smsSendStatus = when (val result = vm.sendPreparedSosDirect(payload)) {
            DirectSosSmsResult.PermissionRequired -> "SMS permission is needed. Allow it, then tap Send SOS SMS."
            DirectSosSmsResult.NoRecipients -> "Add at least one valid trusted contact before sending an SOS."
            DirectSosSmsResult.UnsupportedDevice -> "This device does not support SMS messaging. Use Share or Emergency Dialer."
            is DirectSosSmsResult.Submitted -> "Android accepted the SOS SMS for ${result.count} contact(s). Carrier delivery is not confirmed."
            is DirectSosSmsResult.Partial -> "Android accepted ${result.submitted} SMS and failed ${result.failed}. Carrier delivery is not confirmed."
            is DirectSosSmsResult.Failed -> "Could not submit the SOS SMS: ${result.reason}"
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val payload = preparedSos
        if (granted && payload != null) {
            submitPreparedSos(payload)
        } else if (!granted) {
            smsSendStatus = "SMS permission was not granted. No text was sent. You can allow it and retry."
        }
    }

    fun requestSmsPermissionSafely() {
        try {
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        } catch (_: IllegalStateException) {
            smsSendStatus = "Android could not open the SMS permission prompt. Return to this screen and try again."
        } catch (_: RuntimeException) {
            smsSendStatus = "SMS permission is unavailable right now. Return to this screen and try again."
        }
    }

    val beginSosCountdownOrPrepare: () -> Unit = {
        if (!isPreparingSos && countdownRemaining == null && preparedSos == null) {
            if (prefs.sosConfirmEnabled) {
                countdownRemaining = prefs.sosCountdownSeconds.coerceIn(3, 15)
            } else {
                vm.prepareAndTriggerSos()
            }
        }
    }

    // Refresh permission, GPS, and network state cleanly whenever returning from background/settings/SMS
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isLifecycleResumed = false
                    if (waitingForLocationPermForSos) {
                        sawPauseDuringPermRequest = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleResumed = true
                    hasLocationPerm = vm.safetyHelper.hasLocationPermission()
                    isGpsEnabled = vm.safetyHelper.isLocationProviderEnabled()
                    isOnline = vm.safetyHelper.isNetworkOnline()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val anyOverlayOpen = countdownRemaining != null ||
        preparedSos != null ||
        showContactDialog ||
        deletingContact != null ||
        showJourneyDialog ||
        showSafetySettingsDialog

    BackHandler(enabled = anyOverlayOpen) {
        when {
            preparedSos != null -> vm.dismissPreparedSos()
            deletingContact != null -> deletingContact = null
            showContactDialog -> showContactDialog = false
            showJourneyDialog -> showJourneyDialog = false
            showSafetySettingsDialog -> showSafetySettingsDialog = false
            countdownRemaining != null -> countdownRemaining = null
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPerm = granted || vm.safetyHelper.hasLocationPermission()
        isGpsEnabled = vm.safetyHelper.isLocationProviderEnabled()
        val wasWaitingForSos = waitingForLocationPermForSos
        waitingForLocationPermForSos = false
        sawPauseDuringPermRequest = false
        if (granted) {
            vm.refreshLocation()
        } else {
            vm.emitMessage("Location permission denied — SOS will prepare SMS/Dialer without GPS coordinates")
        }
        if (wasWaitingForSos) {
            beginSosCountdownOrPrepare()
        }
    }

    // Top-level contact picker launcher so dialog recompositions cannot drop registration
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            val pickedName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                            val pickedNum = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                            val filteredNum = pickedNum.filter { it.isDigit() || it == '+' }
                            pickedContactDraft = PickedContactDraft(
                                name = pickedName,
                                phone = filteredNum,
                                error = if (filteredNum.isBlank()) "Selected contact has no phone number — please enter manually." else null
                            )
                        }
                    }
                }.onFailure {
                    pickedContactDraft = PickedContactDraft(
                        name = "",
                        phone = "",
                        error = "Could not read selected contact — please enter manually."
                    )
                }
            }
        }
    }

    // If launching the permission request did not pause the Activity (e.g. non-interactive/test host), proceed safely
    LaunchedEffect(waitingForLocationPermForSos, isLifecycleResumed, sawPauseDuringPermRequest) {
        if (waitingForLocationPermForSos && isLifecycleResumed) {
            delay(if (sawPauseDuringPermRequest) 1200L else 200L)
            if (waitingForLocationPermForSos && isLifecycleResumed) {
                waitingForLocationPermForSos = false
                sawPauseDuringPermRequest = false
                hasLocationPerm = vm.safetyHelper.hasLocationPermission()
                isGpsEnabled = vm.safetyHelper.isLocationProviderEnabled()
                beginSosCountdownOrPrepare()
            }
        }
    }

    // Optional Shake-to-SOS sensor listener when enabled
    DisposableEffect(prefs.shakeToSosEnabled) {
        if (!prefs.shakeToSosEnabled) {
            onDispose { }
        } else {
            val sm = runCatching { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }.getOrNull()
            val accel = runCatching { sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }.getOrNull()
            val listener = object : SensorEventListener {
                private var lastTrigger = 0L
                override fun onSensorChanged(event: SensorEvent?) {
                    val values = event?.values ?: return
                    if (values.size < 3) return
                    val x = values[0]
                    val y = values[1]
                    val z = values[2]
                    if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return
                    val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                    val now = System.currentTimeMillis()
                    if (gForce > 2.7f &&
                        now - lastTrigger > 5000L &&
                        countdownRemaining == null &&
                        !isPreparingSos &&
                        !waitingForLocationPermForSos &&
                        preparedSos == null
                    ) {
                        lastTrigger = now
                        countdownRemaining = prefs.sosCountdownSeconds.coerceIn(3, 15)
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (sm != null && accel != null) {
                runCatching { sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI) }
            }
            onDispose {
                if (sm != null) runCatching { sm.unregisterListener(listener) }
            }
        }
    }

    LaunchedEffect(countdownRemaining) {
        val rem = countdownRemaining ?: return@LaunchedEffect
        if (rem > 0) {
            delay(1000L)
            countdownRemaining = rem - 1
        } else {
            countdownRemaining = null
            if (!isPreparingSos) {
                vm.prepareAndTriggerSos()
            }
        }
    }

    // A new confirmed SOS requests SMS permission once, then submits directly when granted.
    // Reopening a prepared summary never triggers a second send automatically.
    LaunchedEffect(preparedSos?.requestId, isLifecycleResumed) {
        val payload = preparedSos ?: return@LaunchedEffect
        if (!isLifecycleResumed) return@LaunchedEffect
        smsSendStatus = null
        if (!payload.autoSendOnCreate || !vm.claimSosAutoSend(payload.requestId)) return@LaunchedEffect
        if (vm.safetyHelper.hasSmsPermission()) {
            submitPreparedSos(payload)
        } else {
            requestSmsPermissionSafely()
        }
    }

    val activeJourney = journeys.firstOrNull { it.status == "ACTIVE" || it.status == "MISSED_CHECKIN" }

    Column(modifier = Modifier.fillMaxSize().testTag("safe_screen")) {
        AureliaTopBar(
            title = s.aureliaSafe,
            subtitle = if (isOnline) "Network: Online" else "Low/No Network — SMS & Dialer Ready",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showSafetySettingsDialog = true }) {
                    Icon(Icons.Default.Tune, contentDescription = "Safety Settings")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("safe_lazy_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Honest Disclaimer & Readiness Status
            item {
                AureliaCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(10.dp))
                            Text(s.safeDisclaimer, style = MaterialTheme.typography.bodySmall)
                        }
                        if (contacts.isEmpty()) {
                            Text(
                                "Readiness: Add at least 1 trusted contact below so SOS can prefill your SMS recipients.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("safe_no_contacts_notice")
                            )
                        }
                        if (!hasLocationPerm || !isGpsEnabled) {
                            Text(
                                if (!hasLocationPerm) "Location permission is not granted yet — tap Check Location or SOS to allow GPS coordinates."
                                else "Device GPS/Location service appears turned off — enable GPS in system settings for coordinates.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("safe_location_notice")
                            )
                        }
                    }
                }
            }

            // Prominent SOS Card
            item {
                AureliaCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (countdownRemaining != null) {
                            Text(
                                "${s.sosCancellingIn} ${countdownRemaining}s...",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("sos_countdown_text")
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { countdownRemaining = null },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("cancel_sos_countdown_btn")
                            ) {
                                Text("CANCEL SOS", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (isPreparingSos || countdownRemaining != null || waitingForLocationPermForSos || preparedSos != null) {
                                        return@Button
                                    }
                                    hasLocationPerm = vm.safetyHelper.hasLocationPermission()
                                    isGpsEnabled = vm.safetyHelper.isLocationProviderEnabled()
                                    isOnline = vm.safetyHelper.isNetworkOnline()
                                    if (!hasLocationPerm) {
                                        waitingForLocationPermForSos = true
                                        sawPauseDuringPermRequest = false
                                        val launched = runCatching {
                                            locationPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                            true
                                        }.getOrDefault(false)
                                        if (!launched) {
                                            waitingForLocationPermForSos = false
                                            beginSosCountdownOrPrepare()
                                        }
                                    } else {
                                        beginSosCountdownOrPrepare()
                                    }
                                },
                                enabled = !isPreparingSos && !waitingForLocationPermForSos,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.size(152.dp).testTag("sos_emergency_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Warning, contentDescription = "SOS Emergency", modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        when {
                                            isPreparingSos -> "..."
                                            waitingForLocationPermForSos -> "..."
                                            else -> "SOS"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(s.sosHoldOrTap, style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(onClick = {
                                hasLocationPerm = vm.safetyHelper.hasLocationPermission()
                                isGpsEnabled = vm.safetyHelper.isLocationProviderEnabled()
                                isOnline = vm.safetyHelper.isNetworkOnline()
                                if (hasLocationPerm) {
                                    vm.refreshLocation()
                                } else {
                                    runCatching {
                                        locationPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }.onFailure {
                                        vm.emitMessage("Could not open location permission prompt")
                                    }
                                }
                            }) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Check Location", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = {
                                    val targetNum = contacts.firstOrNull {
                                        vm.safetyHelper.sanitizePhoneNumber(it.phone) != null
                                    }?.phone ?: "999"
                                    if (!vm.safetyHelper.openEmergencyDialer(targetNum, context)) {
                                        vm.emitMessage("No phone dialer app available on this device")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.emergencyCall, maxLines = 1, softWrap = false)
                            }
                        }

                        lastLoc?.let { loc ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Location Status: ${loc.statusNote} (${DateUtils.formatDateTime(loc.timestampMillis)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Re-open / Retry Banner when returning from SMS composer or cancellation
            lastPreparedSummary?.let { summary ->
                item {
                    AureliaCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.testTag("sos_last_prepared_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "Prepared SOS Alert Ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "If you cancelled or still need to send your alert, open it again or copy the message below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { vm.reopenLastPreparedSos() },
                                    modifier = Modifier.testTag("reopen_prepared_sos_btn")
                                ) {
                                    Text("Review & Send", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching { clipboard.setText(AnnotatedString(summary.message)) }
                                        vm.emitMessage("Emergency message copied to clipboard")
                                    }
                                ) {
                                    Text("Copy Message", maxLines = 1, softWrap = false)
                                }
                                TextButton(onClick = { vm.clearLastPreparedSosSummary() }) {
                                    Text("Dismiss", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            // Safe Journey Tracker
            item {
                SectionHeader(
                    title = s.safeJourney,
                    actionLabel = if (activeJourney == null) s.startJourney else null,
                    onAction = { showJourneyDialog = true }
                )
                if (activeJourney != null) {
                    val missed = activeJourney.status == "MISSED_CHECKIN"
                    AureliaCard(
                        containerColor = if (missed) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = if (missed) "Check-In Overdue: ${activeJourney.destination}" else "Active Journey: ${activeJourney.destination}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Expected Arrival: ${DateUtils.formatDateTime(activeJourney.expectedArrivalMillis, prefs.use24HourTime)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (missed) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Are you safe? Check in below or prepare an SOS alert.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(onClick = { vm.checkInSafeJourney(activeJourney) }) {
                                Text(s.checkInSafe, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(onClick = { vm.extendSafeJourney(activeJourney, 15) }) {
                                Text("+15m", maxLines = 1, softWrap = false)
                            }
                            TextButton(onClick = { vm.cancelSafeJourney(activeJourney) }) {
                                Text(s.cancel, maxLines = 1, softWrap = false)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val shared = vm.safetyHelper.shareTextMessage(
                                "Share AURELIA Safe Journey",
                                "I started a Safe Journey to ${activeJourney.destination}. Expected arrival: ${DateUtils.formatDateTime(activeJourney.expectedArrivalMillis)}.",
                                context
                            )
                            if (!shared) vm.emitMessage("No sharing app available on this device")
                        }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Journey Status")
                        }
                    }
                } else {
                    AureliaCard(onClick = { showJourneyDialog = true }) {
                        Text(s.startJourney, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Set your destination and expected arrival time for check-in reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Trusted Contacts (Up to 15)
            item {
                SectionHeader(
                    title = "${s.trustedContacts} (${contacts.size}/15)",
                    actionLabel = if (contacts.size < 15) s.add else null,
                    onAction = {
                        if (contacts.size >= 15) {
                            vm.emitMessage("Maximum 15 trusted contacts reached")
                        } else {
                            editingContact = null
                            pickedContactDraft = null
                            showContactDialog = true
                        }
                    }
                )
            }
            if (contacts.isEmpty()) {
                item {
                    AureliaEmptyState(
                        title = s.noDataTitle,
                        description = "Add up to 15 trusted family members or friends so SOS can prefill your SMS alert.",
                        icon = Icons.Default.Contacts,
                        actionLabel = s.add,
                        onAction = {
                            editingContact = null
                            pickedContactDraft = null
                            showContactDialog = true
                        },
                        sticker = AureliaSticker.BUTTERFLY
                    )
                }
            } else {
                items(contacts, key = { it.id }) { contact ->
                    AureliaCard(modifier = Modifier.testTag("trusted_contact_card_${contact.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${contact.name} (Priority ${contact.priority})", style = MaterialTheme.typography.titleMedium)
                                Text("${contact.phone} • ${contact.relationship}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (contact.notes.isNotBlank()) Text(contact.notes, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = {
                                if (!vm.safetyHelper.openEmergencyDialer(contact.phone, context)) {
                                    vm.emitMessage("No phone dialer app available")
                                }
                            }) {
                                Icon(Icons.Default.Call, contentDescription = "Call ${contact.name}", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                editingContact = contact
                                pickedContactDraft = null
                                showContactDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = s.edit)
                            }
                            IconButton(onClick = { deletingContact = contact }) {
                                Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // SOS Activity History (Real events only)
            if (logs.isNotEmpty()) {
                item { SectionHeader(title = "SOS Activity History (${logs.size})") }
                items(logs.take(10), key = { it.id }) { log ->
                    AureliaCard {
                        Text(
                            "[SOS] ${DateUtils.formatDateTime(log.timestampMillis)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(log.statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text(log.messageText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp).testTag("safe_bottom_spacer")) }
        }
    }

    // Direct SOS SMS status and fallback actions
    preparedSos?.let { payload ->
        AlertDialog(
            onDismissRequest = { vm.dismissPreparedSos() },
            modifier = Modifier.testTag("sos_prepared_dialog"),
            title = { Text("SOS Emergency Message") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("A confirmed SOS sends this message directly to your trusted contacts after SMS permission is granted.", style = MaterialTheme.typography.bodySmall)
                    smsSendStatus?.let { status ->
                        Text(status, style = MaterialTheme.typography.bodyMedium, color = if (status.startsWith("Android accepted")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, modifier = Modifier.testTag("sos_send_status"))
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            payload.message,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp).testTag("sos_prepared_message_text")
                        )
                    }
                    Text(
                        "Location: ${payload.locationStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (payload.validPhones.isEmpty()) {
                        Text(
                            "No valid trusted contact phone numbers saved yet. Add a trusted contact before sending.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            "Recipients (${payload.validPhones.size}): ${payload.validPhones.take(4).joinToString(", ")}${if (payload.validPhones.size > 4) "…" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (payload.invalidPhoneCount > 0) {
                        Text(
                            "Skipped ${payload.invalidPhoneCount} contact(s) with invalid phone numbers.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                runCatching { clipboard.setText(AnnotatedString(payload.message)) }
                                vm.emitMessage("Emergency message copied to clipboard")
                            },
                            modifier = Modifier.testTag("sos_copy_message_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        TextButton(
                            onClick = {
                                val shared = vm.safetyHelper.shareTextMessage("Emergency Location", payload.message, context)
                                if (!shared) vm.emitMessage("No sharing app available on this device")
                                else vm.emitMessage("Share sheet opened — choose an app to send your alert")
                                vm.dismissPreparedSos()
                            },
                            modifier = Modifier.testTag("sos_share_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.share)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vm.safetyHelper.hasSmsPermission()) {
                            submitPreparedSos(payload)
                        } else {
                            requestSmsPermissionSafely()
                        }
                    },
                    modifier = Modifier.testTag("sos_open_sms_btn")
                ) { Text("Send SOS SMS") }
            },
            dismissButton = {
                TextButton(
                    onClick = { vm.dismissPreparedSos() },
                    modifier = Modifier.testTag("sos_dismiss_dialog_btn")
                ) { Text(s.cancel) }
            }
        )
    }

    if (showContactDialog) {
        var name by remember(editingContact?.id) { mutableStateOf(editingContact?.name ?: "") }
        var phone by remember(editingContact?.id) { mutableStateOf(editingContact?.phone ?: "") }
        var relation by remember(editingContact?.id) { mutableStateOf(editingContact?.relationship ?: "Family") }
        var priority by remember(editingContact?.id) { mutableStateOf((editingContact?.priority ?: 1).toString()) }
        var notes by remember(editingContact?.id) { mutableStateOf(editingContact?.notes ?: "") }
        var err by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(pickedContactDraft) {
            pickedContactDraft?.let { draft ->
                if (draft.name.isNotBlank()) name = draft.name
                if (draft.phone.isNotBlank()) phone = draft.phone
                err = draft.error
                pickedContactDraft = null
            }
        }

        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text(if (editingContact == null) "Add Trusted Contact" else s.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                            runCatching { contactPickerLauncher.launch(pickIntent) }
                                .onFailure { err = "No Contacts app available — enter details below." }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_phone_contact_btn")
                    ) {
                        Icon(Icons.Default.ContactPhone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick from Phone Contacts")
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; err = null },
                        label = { Text("Phone Number*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_phone_input")
                    )
                    err?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("contact_dialog_error")
                        )
                    }
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Relationship") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priority,
                        onValueChange = { priority = it.filter(Char::isDigit).take(1) },
                        label = { Text("Priority (1-5)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanedPhone = phone.filter { it.isDigit() || it == '+' }
                        val digitCount = cleanedPhone.count { it.isDigit() }
                        if (name.isBlank()) {
                            err = s.validationRequired
                            return@Button
                        }
                        if (digitCount < 7) {
                            err = s.validationInvalidPhone
                            return@Button
                        }
                        if (editingContact == null && contacts.size >= 15) {
                            err = "Maximum 15 trusted contacts can be saved."
                            return@Button
                        }
                        val entity = (editingContact ?: TrustedContactEntity(name = name.trim(), phone = cleanedPhone)).copy(
                            name = name.trim(),
                            phone = cleanedPhone,
                            relationship = relation.ifBlank { "Family" },
                            priority = priority.toIntOrNull()?.coerceIn(1, 5) ?: 1,
                            notes = notes.trim()
                        )
                        vm.saveTrustedContact(entity)
                        showContactDialog = false
                    },
                    modifier = Modifier.testTag("save_contact_btn")
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showContactDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showJourneyDialog) {
        var destination by remember { mutableStateOf("") }
        var minutes by remember { mutableStateOf("30") }
        var notes by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showJourneyDialog = false },
            title = { Text(s.startJourney) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = destination, onValueChange = { destination = it; err = null }, label = { Text("Destination*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit).take(3) }, label = { Text("Expected Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Transport / Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (destination.isBlank()) { err = s.validationRequired; return@Button }
                    vm.startSafeJourney(destination.trim(), minutes.toIntOrNull()?.coerceIn(1, 720) ?: 30, notes.trim())
                    showJourneyDialog = false
                }) { Text(s.startJourney) }
            },
            dismissButton = { TextButton(onClick = { showJourneyDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showSafetySettingsDialog) {
        var confirmEnabled by remember { mutableStateOf(prefs.sosConfirmEnabled) }
        var countdown by remember { mutableStateOf(prefs.sosCountdownSeconds.toString()) }
        var shakeEnabled by remember { mutableStateOf(prefs.shakeToSosEnabled) }
        var infoCard by remember { mutableStateOf(prefs.emergencyInfoCard) }

        AlertDialog(
            onDismissRequest = { showSafetySettingsDialog = false },
            title = { Text("AURELIA SAFE Options") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("SOS Countdown Confirmation")
                        Switch(checked = confirmEnabled, onCheckedChange = { confirmEnabled = it })
                    }
                    OutlinedTextField(value = countdown, onValueChange = { countdown = it.filter(Char::isDigit).take(2) }, label = { Text("Countdown Seconds (3-15)") }, singleLine = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Shake-to-SOS")
                        Switch(checked = shakeEnabled, onCheckedChange = { shakeEnabled = it })
                    }
                    OutlinedTextField(value = infoCard, onValueChange = { infoCard = it }, label = { Text("Emergency Info Card (Blood Group / Allergies)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveSafetySettings(confirmEnabled, countdown.toIntOrNull()?.coerceIn(3, 15) ?: 5, shakeEnabled, infoCard.trim())
                    showSafetySettingsDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showSafetySettingsDialog = false }) { Text(s.cancel) } }
        )
    }

    deletingContact?.let { contact ->
        ConfirmDeleteDialog(
            title = "Remove Trusted Contact?",
            message = "Remove ${contact.name} (${contact.phone}) from your AURELIA SAFE emergency contacts?",
            onConfirm = {
                vm.deleteTrustedContact(contact.id)
                deletingContact = null
            },
            onDismiss = { deletingContact = null }
        )
    }
}
