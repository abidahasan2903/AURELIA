package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.core.DateUtils
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class LocationSnapshot(
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Float?,
    val timestampMillis: Long,
    val isLastKnownFallback: Boolean,
    val statusNote: String
) {
    val mapsLink: String?
        get() = if (latitude != null && longitude != null && latitude.isFinite() && longitude.isFinite()) {
            "https://maps.google.com/?q=$latitude,$longitude"
        } else null
}

enum class SosLaunchResult {
    OPENED_SMS_COMPOSER,
    OPENED_SHARE_FALLBACK,
    NO_MESSAGING_APP
}

class SafetyLocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        return runCatching {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            fine || coarse
        }.getOrDefault(false)
    }

    fun isNetworkOnline(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun isLocationProviderEnabled(): Boolean {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    private fun isPlayServicesAvailable(): Boolean {
        return runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        }.getOrDefault(false)
    }

    private fun isValidLocation(loc: Location?): Boolean {
        if (loc == null) return false
        val lat = loc.latitude
        val lon = loc.longitude
        return lat.isFinite() && lon.isFinite() &&
            lat in -90.0..90.0 && lon in -180.0..180.0 &&
            !(lat == 0.0 && lon == 0.0 && loc.accuracy == 0.0f)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchBestAvailableLocation(): LocationSnapshot {
        val now = System.currentTimeMillis()
        if (!hasLocationPermission()) {
            return LocationSnapshot(
                latitude = null,
                longitude = null,
                accuracyMeters = null,
                timestampMillis = now,
                isLastKnownFallback = false,
                statusNote = "Location permission not granted"
            )
        }

        // 1. Safely try FusedLocationProviderClient when Google Play Services is available
        if (isPlayServicesAvailable()) {
            val fusedResult = runCatching {
                withTimeoutOrNull(4000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        try {
                            val client = LocationServices.getFusedLocationProviderClient(context)
                            val cts = CancellationTokenSource()
                            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                                .addOnSuccessListener { loc ->
                                    runCatching { if (cont.isActive) cont.resume(loc) }
                                }
                                .addOnFailureListener {
                                    runCatching { if (cont.isActive) cont.resume(null) }
                                }
                                .addOnCanceledListener {
                                    runCatching { if (cont.isActive) cont.resume(null) }
                                }
                            cont.invokeOnCancellation { runCatching { cts.cancel() } }
                        } catch (_: Throwable) {
                            runCatching { if (cont.isActive) cont.resume(null) }
                        }
                    }
                }
            }.getOrNull()

            if (isValidLocation(fusedResult) && fusedResult != null) {
                val acc = fusedResult.accuracy.takeIf { it.isFinite() && it >= 0f } ?: 0f
                return LocationSnapshot(
                    latitude = fusedResult.latitude,
                    longitude = fusedResult.longitude,
                    accuracyMeters = acc,
                    timestampMillis = fusedResult.time.takeIf { it > 0 } ?: now,
                    isLastKnownFallback = false,
                    statusNote = "Live GPS fix (±${acc.toInt()}m)"
                )
            }
        }

        val lm = runCatching { context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager }.getOrNull()

        // 2. Fallback to LocationManagerCompat current location if a provider is active
        if (lm != null && isLocationProviderEnabled()) {
            val provider = when {
                runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                else -> null
            }
            if (provider != null) {
                val compatResult = runCatching {
                    withTimeoutOrNull(2500L) {
                        suspendCancellableCoroutine<Location?> { cont ->
                            val signal = CancellationSignal()
                            cont.invokeOnCancellation { runCatching { signal.cancel() } }
                            try {
                                LocationManagerCompat.getCurrentLocation(
                                    lm,
                                    provider,
                                    signal,
                                    ContextCompat.getMainExecutor(context)
                                ) { loc ->
                                    runCatching { if (cont.isActive) cont.resume(loc) }
                                }
                            } catch (_: Throwable) {
                                runCatching { if (cont.isActive) cont.resume(null) }
                            }
                        }
                    }
                }.getOrNull()

                if (isValidLocation(compatResult) && compatResult != null) {
                    val acc = compatResult.accuracy.takeIf { it.isFinite() && it >= 0f } ?: 0f
                    return LocationSnapshot(
                        latitude = compatResult.latitude,
                        longitude = compatResult.longitude,
                        accuracyMeters = acc,
                        timestampMillis = compatResult.time.takeIf { it > 0 } ?: now,
                        isLastKnownFallback = false,
                        statusNote = "Live GPS fix (±${acc.toInt()}m)"
                    )
                }
            }
        }

        // 3. Fallback safely to LocationManager last known location
        val bestLast = withContext(Dispatchers.Default) {
            if (lm == null) null
            else listOfNotNull(
                runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
                runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
                runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
            ).filter { isValidLocation(it) }.maxByOrNull { it.time }
        }

        return if (bestLast != null) {
            val acc = bestLast.accuracy.takeIf { it.isFinite() && it >= 0f } ?: 0f
            val ageMin = ((now - bestLast.time) / 60_000L).coerceAtLeast(0)
            LocationSnapshot(
                latitude = bestLast.latitude,
                longitude = bestLast.longitude,
                accuracyMeters = acc,
                timestampMillis = bestLast.time.takeIf { it > 0 } ?: now,
                isLastKnownFallback = true,
                statusNote = "Last known location (${ageMin}m old, ±${acc.toInt()}m)"
            )
        } else {
            val providerHint = if (!isLocationProviderEnabled()) {
                "GPS / Location service is turned off on device"
            } else {
                "Location currently unavailable — check GPS signal"
            }
            LocationSnapshot(
                latitude = null,
                longitude = null,
                accuracyMeters = null,
                timestampMillis = now,
                isLastKnownFallback = true,
                statusNote = providerHint
            )
        }
    }

    fun sanitizePhoneNumber(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val hasLeadingPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length < 3) return null
        return if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
    }

    fun buildSosMessage(snapshot: LocationSnapshot?, customNote: String? = ""): String {
        val safeSnap = snapshot ?: LocationSnapshot(
            latitude = null,
            longitude = null,
            accuracyMeters = null,
            timestampMillis = System.currentTimeMillis(),
            isLastKnownFallback = true,
            statusNote = "Location unavailable"
        )
        val timeText = DateUtils.formatDateTime(System.currentTimeMillis())
        val locPart = safeSnap.mapsLink ?: "Location unavailable (${safeSnap.statusNote})"
        val ageWarning = if (safeSnap.isLastKnownFallback && safeSnap.mapsLink != null) {
            " [${safeSnap.statusNote}]"
        } else ""
        val trimmedNote = customNote?.trim().orEmpty()
        val extra = if (trimmedNote.isNotBlank()) "\nInfo: $trimmedNote" else ""
        return "I need help. This is an emergency. My current location is: $locPart$ageWarning. Time: $timeText. Please contact me immediately.$extra"
    }

    private fun findActivity(ctx: Context): Activity? {
        var current: Context? = ctx
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private fun startActivitySafely(launchContext: Context, intent: Intent): Boolean {
        return runCatching {
            val pm = launchContext.packageManager ?: return false
            if (intent.resolveActivity(pm) == null) return false
            val activity = findActivity(launchContext)
            if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                activity.startActivity(intent)
            } else {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                launchContext.startActivity(intent)
            }
            true
        }.getOrDefault(false)
    }

    fun launchSosMessaging(
        phoneNumbers: List<String>,
        message: String,
        launchContext: Context = context
    ): SosLaunchResult {
        val validNumbers = phoneNumbers.mapNotNull { sanitizePhoneNumber(it) }.distinct()
        val safeMessage = message.ifBlank { "I need help. This is an emergency." }
        val recipients = validNumbers.joinToString(";")

        val sendToUri = Uri.parse(if (recipients.isBlank()) "smsto:" else "smsto:$recipients")
        val sendToIntent = Intent(Intent.ACTION_SENDTO, sendToUri).apply {
            putExtra("sms_body", safeMessage)
        }
        if (startActivitySafely(launchContext, sendToIntent)) {
            return SosLaunchResult.OPENED_SMS_COMPOSER
        }

        val viewSmsUri = Uri.parse(if (recipients.isBlank()) "sms:" else "sms:$recipients")
        val viewSmsIntent = Intent(Intent.ACTION_VIEW, viewSmsUri).apply {
            putExtra("sms_body", safeMessage)
        }
        if (startActivitySafely(launchContext, viewSmsIntent)) {
            return SosLaunchResult.OPENED_SMS_COMPOSER
        }

        if (shareTextMessage("Send SOS Alert", safeMessage, launchContext)) {
            return SosLaunchResult.OPENED_SHARE_FALLBACK
        }

        return SosLaunchResult.NO_MESSAGING_APP
    }

    fun openSmsComposer(
        phoneNumbers: List<String>,
        message: String,
        launchContext: Context = context
    ): Boolean = launchSosMessaging(phoneNumbers, message, launchContext) != SosLaunchResult.NO_MESSAGING_APP

    fun openEmergencyDialer(number: String = "999", launchContext: Context = context): Boolean {
        val cleaned = sanitizePhoneNumber(number) ?: "999"
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
        return startActivitySafely(launchContext, intent)
    }

    fun shareTextMessage(title: String, message: String, launchContext: Context = context): Boolean {
        return runCatching {
            val pm = launchContext.packageManager ?: return false
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            if (sendIntent.resolveActivity(pm) == null) return false
            val chooser = Intent.createChooser(sendIntent, title)
            val activity = findActivity(launchContext)
            if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                activity.startActivity(chooser)
            } else {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                launchContext.startActivity(chooser)
            }
            true
        }.getOrDefault(false)
    }
}
