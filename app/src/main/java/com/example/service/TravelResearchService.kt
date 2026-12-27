package com.example.service

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.example.data.local.TravelDestination
import com.example.data.local.TravelMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LiveDestinationInfo(
    val destinationId: String,
    val liveSummary: String?,
    val thumbnailUrl: String?,
    val liveWeatherText: String?,
    val fetchedAtMillis: Long,
    val sourceNote: String
)

sealed interface TravelSearchLaunchResult {
    data class OpenedInChrome(val query: String, val url: String) : TravelSearchLaunchResult
    data class OpenedInBrowser(val query: String, val url: String) : TravelSearchLaunchResult
    data class NoBrowserAvailable(val query: String, val url: String) : TravelSearchLaunchResult
}

class TravelResearchService(private val context: Context) {

    fun isNetworkOnline(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    /**
     * Generates a distinct, mood-specific and scope-specific Google search query
     * so every mood + region combination produces tailored discovery results.
     */
    fun buildMoodSearchQuery(
        mood: TravelMood,
        withinBangladesh: Boolean,
        customPreference: String = ""
    ): String {
        val regionScope = if (withinBangladesh) {
            "in Bangladesh top travel destinations"
        } else {
            "international countries travel destinations outside Bangladesh"
        }
        val extra = customPreference.trim().takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        return "best ${mood.title.lowercase()} ${mood.searchKeywords} $regionScope$extra"
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun openMoodDestinationSearch(
        mood: TravelMood,
        withinBangladesh: Boolean,
        customPreference: String = ""
    ): TravelSearchLaunchResult {
        val query = buildMoodSearchQuery(mood, withinBangladesh, customPreference)
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        val uri = Uri.parse(url)

        val pm = context.packageManager

        // Prefer Chrome if installed
        val openedChrome = runCatching {
            val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.android.chrome")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (chromeIntent.resolveActivity(pm) != null) {
                context.startActivity(chromeIntent)
                true
            } else false
        }.getOrDefault(false)
        if (openedChrome) return TravelSearchLaunchResult.OpenedInChrome(query, url)

        // Fallback to any installed web browser
        val openedBrowser = runCatching {
            val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (browserIntent.resolveActivity(pm) != null) {
                context.startActivity(browserIntent)
                true
            } else false
        }.getOrDefault(false)

        return if (openedBrowser) {
            TravelSearchLaunchResult.OpenedInBrowser(query, url)
        } else {
            TravelSearchLaunchResult.NoBrowserAvailable(query, url)
        }
    }

    /**
     * Retrieves factual encyclopedia summary + thumbnail from Wikipedia REST API
     * and live weather from Open-Meteo when connected. Never invents prices, hours, or rules.
     */
    suspend fun fetchLiveDestinationInfo(dest: TravelDestination): LiveDestinationInfo? = withContext(Dispatchers.IO) {
        if (!isNetworkOnline()) return@withContext null

        var summary: String? = null
        var thumb: String? = null
        var weatherText: String? = null

        runCatching {
            val encodedTitle = URLEncoder.encode(dest.wikiTitle, "UTF-8").replace("+", "%20")
            val url = URL("https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("User-Agent", "AureliaAndroidApp/1.0 (TravelPlan)")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    summary = json.optString("extract").takeIf { it.isNotBlank() }
                    thumb = json.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.isNotBlank() }
                }
            } finally {
                conn.disconnect()
            }
        }

        runCatching {
            val weatherUrl = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=${dest.latitude}&longitude=${dest.longitude}&current_weather=true"
            )
            val conn = (weatherUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val cw = json.optJSONObject("current_weather")
                    if (cw != null) {
                        val temp = cw.optDouble("temperature", Double.NaN)
                        val wind = cw.optDouble("windspeed", Double.NaN)
                        if (!temp.isNaN()) {
                            weatherText = if (!wind.isNaN()) {
                                "${temp.toInt()}°C • Wind ${wind.toInt()} km/h (Live)"
                            } else {
                                "${temp.toInt()}°C (Live)"
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }

        if (summary == null && thumb == null && weatherText == null) return@withContext null

        LiveDestinationInfo(
            destinationId = dest.id,
            liveSummary = summary,
            thumbnailUrl = thumb,
            liveWeatherText = weatherText,
            fetchedAtMillis = System.currentTimeMillis(),
            sourceNote = "Live destination overview & local weather"
        )
    }

    fun openGoogleMaps(dest: TravelDestination): Boolean {
        val geoUri = Uri.parse(
            "geo:${dest.latitude},${dest.longitude}?q=${Uri.encode(dest.mapQuery)}"
        )
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedApp = runCatching {
            context.startActivity(mapIntent)
            true
        }.getOrDefault(false)

        if (openedApp) return true

        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(dest.mapQuery)}")
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    fun openGoogleSearch(dest: TravelDestination, extraTopic: String = ""): Boolean {
        val query = if (extraTopic.isBlank()) dest.searchQuery else "${dest.name} ${dest.country} $extraTopic"
        val webUri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        val openedChrome = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                setPackage("com.android.chrome")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
        if (openedChrome) return true

        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }
}
