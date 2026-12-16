package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class BookingDeepLink(
    val providerId: String,
    val labelGu: String,
    val labelEn: String,
    val category: String, // TRAIN, BUS, FLIGHT, HOTEL, CAB
    val url: String,
    val packageName: String? = null
)

data class DeviceContactMatch(
    val name: String,
    val phone: String,
    val source: String // "FAMILY" or "PHONE"
)

data class WeatherForecastResult(
    val locationDisplay: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val conditionEmoji: String,
    val conditionGu: String,
    val conditionEn: String,
    val maxTempC: Double?,
    val minTempC: Double?,
    val rainChancePercent: Int?
)

/**
 * Real Android Intent & Live API toolkit backing the AI Agent Super-Assistant:
 * - Google Maps & Live Navigation (`google.navigation:q=...`, `geo:0,0?q=...`)
 * - Travel & Bookings (IRCTC, GSRTC, RedBus, Google Flights, Google Hotels, MakeMyTrip, Uber, Ola)
 * - Open-Meteo Live Weather API (free, no key needed)
 * - Android Phone Contacts (`ContactsContract`) + Family Directory resolution
 * - Calling (`ACTION_CALL` with permission fallback to `ACTION_DIAL`) & WhatsApp
 * - Native Alarms, Timers, Google Calendar events, YouTube, Google Keep & UPI/Utility apps
 */
object PersonalAssistantHelpers {

    private val weatherHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun encodeUrlParam(raw: String): String =
        runCatching { URLEncoder.encode(raw.trim(), "UTF-8") }.getOrDefault(raw.trim())

    // --- 1. GOOGLE MAPS & NAVIGATION ---

    fun buildMapsNavigationUri(destination: String): String {
        val clean = destination.trim()
        val encoded = runCatching { URLEncoder.encode(clean, "UTF-8").replace("+", "%20") }.getOrDefault(clean)
        return "google.navigation:q=$encoded"
    }

    fun buildMapsSearchUri(query: String): String {
        val clean = query.trim()
        val encoded = runCatching { URLEncoder.encode(clean, "UTF-8").replace("+", "%20") }.getOrDefault(clean)
        return "geo:0,0?q=$encoded"
    }

    fun buildMapsWebFallbackUrl(queryOrDestination: String, isNavigate: Boolean): String {
        val encoded = encodeUrlParam(queryOrDestination)
        return if (isNavigate) {
            "https://www.google.com/maps/dir/?api=1&destination=$encoded"
        } else {
            "https://www.google.com/maps/search/?api=1&query=$encoded"
        }
    }

    fun launchGoogleMaps(
        context: Context,
        destinationOrQuery: String,
        mode: String = "NAVIGATE"
    ): Boolean {
        val clean = destinationOrQuery.trim()
        if (clean.isBlank()) return false
        val isNav = mode.equals("NAVIGATE", ignoreCase = true) || mode.equals("DIRECTIONS", ignoreCase = true)
        val mapUri = Uri.parse(if (isNav) buildMapsNavigationUri(clean) else buildMapsSearchUri(clean))
        val mapsIntent = Intent(Intent.ACTION_VIEW, mapUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        val openedApp = runCatching {
            context.startActivity(mapsIntent)
            true
        }.getOrDefault(false)
        if (openedApp) return true

        val genericGeo = Intent(Intent.ACTION_VIEW, mapUri)
        val openedGeneric = runCatching {
            context.startActivity(genericGeo)
            true
        }.getOrDefault(false)
        if (openedGeneric) return true

        return ContactAndExportHelpers.openExternalWebUrl(
            context,
            buildMapsWebFallbackUrl(clean, isNav)
        )
    }

    // --- 2. TRAVEL & BOOKINGS (IRCTC, GSRTC, REDBUS, FLIGHTS, HOTELS, UBER, OLA) ---

    fun buildBookingOptions(
        origin: String,
        destination: String,
        date: String,
        travelMode: String
    ): List<BookingDeepLink> {
        val from = origin.trim()
        val to = destination.trim()
        val d = date.trim()
        val routeQuery = listOf(from, to).filter { it.isNotBlank() }.joinToString(" to ")
        val modeUpper = travelMode.trim().uppercase(Locale.ROOT)

        val allLinks = listOf(
            BookingDeepLink(
                providerId = "IRCTC",
                labelGu = "🚆 IRCTC ટ્રેન બુકિંગ",
                labelEn = "🚆 IRCTC Train Booking",
                category = "TRAIN",
                url = "https://www.irctc.co.in/nget/train-search",
                packageName = "cris.org.in.prs.ima"
            ),
            BookingDeepLink(
                providerId = "GSRTC",
                labelGu = "🚌 GSRTC બસ બુકિંગ",
                labelEn = "🚌 GSRTC Bus Booking",
                category = "BUS",
                url = "https://gsrtc.in/site/",
                packageName = null
            ),
            BookingDeepLink(
                providerId = "REDBUS",
                labelGu = "🚌 RedBus ટિકિટ",
                labelEn = "🚌 RedBus Tickets",
                category = "BUS",
                url = if (from.isNotBlank() && to.isNotBlank()) {
                    "https://www.redbus.in/bus-tickets/${slugifyCity(from)}-to-${slugifyCity(to)}"
                } else {
                    "https://www.redbus.in/"
                },
                packageName = "in.redbus.android"
            ),
            BookingDeepLink(
                providerId = "FLIGHTS",
                labelGu = "✈️ Google Flights",
                labelEn = "✈️ Google Flights",
                category = "FLIGHT",
                url = if (routeQuery.isNotBlank()) {
                    val q = listOf("Flights", from.ifBlank { null }, to.ifBlank { null }, d.ifBlank { null })
                        .filterNotNull()
                        .joinToString(" ")
                    "https://www.google.com/travel/flights?q=${encodeUrlParam(q)}"
                } else {
                    "https://www.google.com/travel/flights"
                }
            ),
            BookingDeepLink(
                providerId = "HOTELS",
                labelGu = "🏨 Google Hotels",
                labelEn = "🏨 Google Hotels",
                category = "HOTEL",
                url = if (to.isNotBlank()) {
                    "https://www.google.com/travel/hotels/${encodeUrlParam(to)}"
                } else {
                    "https://www.google.com/travel/hotels"
                }
            ),
            BookingDeepLink(
                providerId = "MAKEMYTRIP",
                labelGu = "🧳 MakeMyTrip",
                labelEn = "🧳 MakeMyTrip",
                category = "HOTEL",
                url = "https://www.makemytrip.com/",
                packageName = "com.makemytrip"
            ),
            BookingDeepLink(
                providerId = "UBER",
                labelGu = "🚕 Uber કેબ",
                labelEn = "🚕 Uber Cab",
                category = "CAB",
                url = if (to.isNotBlank()) {
                    "uber://?action=setPickup&pickup=my_location&dropoff[formatted_address]=${encodeUrlParam(to)}"
                } else {
                    "uber://?action=setPickup"
                },
                packageName = "com.ubercab"
            ),
            BookingDeepLink(
                providerId = "OLA",
                labelGu = "🚖 Ola કેબ",
                labelEn = "🚖 Ola Cab",
                category = "CAB",
                url = if (to.isNotBlank()) {
                    "olacabs://app/launch?landing_page=bk&drop_name=${encodeUrlParam(to)}"
                } else {
                    "olacabs://app/launch"
                },
                packageName = "com.olacabs.customer"
            )
        )

        return when (modeUpper) {
            "TRAIN", "RAIL" -> allLinks.filter { it.category in setOf("TRAIN", "CAB", "HOTEL") }
            "BUS" -> allLinks.filter { it.category in setOf("BUS", "CAB") }
            "FLIGHT", "AIR" -> allLinks.filter { it.category in setOf("FLIGHT", "HOTEL", "CAB") }
            "HOTEL", "STAY" -> allLinks.filter { it.category in setOf("HOTEL", "CAB") }
            "CAB", "TAXI", "AUTO" -> allLinks.filter { it.category in setOf("CAB", "TRAIN", "BUS") }
            else -> allLinks
        }
    }

    private fun slugifyCity(raw: String): String =
        raw.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "gujarat" }

    fun launchBookingOption(context: Context, option: BookingDeepLink): Boolean {
        val url = option.url.trim()
        if (url.startsWith("uber://") || url.startsWith("olacabs://")) {
            val launchedDeep = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                option.packageName?.let { intent.setPackage(it) }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launchedDeep) return true

            val launchIntent = option.packageName?.let {
                context.packageManager.getLaunchIntentForPackage(it)
            }
            if (launchIntent != null && runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)) {
                return true
            }
            val webFallback = when (option.providerId) {
                "UBER" -> "https://m.uber.com/"
                "OLA" -> "https://book.olacabs.com/"
                else -> "https://www.google.com/maps"
            }
            return ContactAndExportHelpers.openExternalWebUrl(context, webFallback)
        }

        val pkg = option.packageName
        if (!pkg.isNullOrBlank()) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null && option.providerId == "IRCTC") {
                if (runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)) {
                    return true
                }
            }
        }
        return ContactAndExportHelpers.openExternalWebUrl(context, url)
    }

    // --- 3. LIVE WEATHER VIA OPEN-METEO (FREE, NO API KEY REQUIRED) ---

    suspend fun fetchLiveWeather(
        locationQuery: String,
        httpClient: OkHttpClient = weatherHttpClient
    ): Result<WeatherForecastResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanQuery = locationQuery.trim().ifBlank { "Palanpur" }
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${encodeUrlParam(cleanQuery)}&count=1&language=en&format=json"
            val geoJson = executeGetJson(httpClient, geoUrl)
            val first = geoJson.optJSONArray("results")?.optJSONObject(0)
                ?: throw IllegalStateException("Location '$cleanQuery' not found")

            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val placeName = first.optString("name", cleanQuery)
            val admin1 = first.optString("admin1", "")
            val country = first.optString("country", "")
            val displayLoc = listOf(placeName, admin1, country)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")

            val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=Asia%2FKolkata&forecast_days=1"

            val weatherJson = executeGetJson(httpClient, forecastUrl)
            val current = weatherJson.optJSONObject("current")
                ?: throw IllegalStateException("Weather payload missing current block")
            val daily = weatherJson.optJSONObject("daily")

            val temp = current.optDouble("temperature_2m", 0.0)
            val feelsLike = current.optDouble("apparent_temperature", temp)
            val humidity = current.optInt("relative_humidity_2m", 0)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val wmo = current.optInt("weather_code", 0)
            val (emoji, descGu, descEn) = describeWmoCode(wmo)

            val maxTemp = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.takeIf { !it.isNaN() }
            val minTemp = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.takeIf { !it.isNaN() }
            val rainProb = daily?.optJSONArray("precipitation_probability_max")?.optInt(0)

            WeatherForecastResult(
                locationDisplay = displayLoc,
                temperatureC = temp,
                feelsLikeC = feelsLike,
                humidityPercent = humidity,
                windKmh = wind,
                conditionEmoji = emoji,
                conditionGu = descGu,
                conditionEn = descEn,
                maxTempC = maxTemp,
                minTempC = minTemp,
                rainChancePercent = rainProb
            )
        }
    }

    private fun executeGetJson(client: OkHttpClient, url: String): JSONObject {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${body.take(120)}")
            }
            return JSONObject(body)
        }
    }

    fun describeWmoCode(code: Int): Triple<String, String, String> = when (code) {
        0 -> Triple("☀️", "સ્વચ્છ આકાશ", "Clear sky")
        1, 2 -> Triple("🌤️", "આંશિક વાદળછાયું", "Partly cloudy")
        3 -> Triple("☁️", "વાદળછાયું વાતાવરણ", "Overcast")
        45, 48 -> Triple("🌫️", "ધુમ્મસ", "Foggy")
        51, 53, 55, 56, 57 -> Triple("🌦️", "ઝરમર વરસાદ", "Drizzle")
        61, 63, 65, 66, 67, 80, 81, 82 -> Triple("🌧️", "વરસાદ", "Rain showers")
        71, 73, 75, 77, 85, 86 -> Triple("❄️", "બરફવર્ષા", "Snow")
        95, 96, 99 -> Triple("⛈️", "ગાજવીજ સાથે વરસાદ", "Thunderstorm")
        else -> Triple("🌡️", "સામાન્ય હવામાન", "Mild weather")
    }

    // --- 4. CONTACTS + PHONE CALL + WHATSAPP ---

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun searchDeviceContacts(context: Context, query: String): List<DeviceContactMatch> {
        if (!hasContactsPermission(context)) return emptyList()
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isBlank()) return emptyList()

        val results = linkedMapOf<String, DeviceContactMatch>()
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%${query.trim()}%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < 8) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
                    val digits = phone.filter { it.isDigit() }
                    if (name.isNotBlank() && digits.length >= 6) {
                        val key = "${name.lowercase(Locale.ROOT)}_$digits"
                        results.putIfAbsent(key, DeviceContactMatch(name = name, phone = phone, source = "PHONE"))
                    }
                }
            }
        }
        return results.values.toList()
    }

    fun resolveContactsCombined(
        context: Context?,
        query: String,
        familyMembers: List<FamilyMember>,
        language: AppLanguage
    ): List<DeviceContactMatch> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()

        val familyMatches = buildList {
            val lower = clean.lowercase(Locale.ROOT)
            val latLower = GujaratiTransliterator.transliterateToEnglish(clean).lowercase(Locale.ROOT)
            for (m in familyMembers) {
                val phone = m.phone.ifBlank { m.whatsappNumber }.trim()
                if (phone.isBlank()) continue
                val gu = m.gujaratiName.lowercase(Locale.ROOT)
                val en = m.fullName.lowercase(Locale.ROOT)
                val nick = m.nickname.lowercase(Locale.ROOT)
                val latName = GujaratiTransliterator.transliterateToEnglish("$gu $en $nick").lowercase(Locale.ROOT)
                val hit = gu.contains(lower) || en.contains(lower) || nick.contains(lower) ||
                    (latLower.length >= 2 && latName.contains(latLower))
                if (hit) {
                    add(
                        DeviceContactMatch(
                            name = m.displayName(language),
                            phone = phone,
                            source = "FAMILY"
                        )
                    )
                }
            }
        }.take(6)

        val deviceMatches = if (context != null) searchDeviceContacts(context, clean) else emptyList()
        return (familyMatches + deviceMatches)
            .distinctBy { it.phone.filter { ch -> ch.isDigit() }.takeLast(10) }
            .take(8)
    }

    fun placePhoneCallOrDial(context: Context, phone: String): Boolean {
        val cleaned = phone.trim()
        if (cleaned.isBlank()) return false
        if (hasCallPhonePermission(context)) {
            val called = runCatching {
                context.startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleaned")))
                true
            }.getOrDefault(false)
            if (called) return true
        }
        ContactAndExportHelpers.dialPhone(context, cleaned)
        return true
    }

    // --- 5. ALARMS, TIMERS & GOOGLE CALENDAR ---

    fun setNativeAlarm(context: Context, hour: Int, minute: Int, label: String): Boolean {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, safeHour)
            putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
            if (label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label.trim())
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun setNativeTimer(context: Context, seconds: Int, label: String): Boolean {
        val safeSeconds = seconds.coerceAtLeast(1)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
            if (label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label.trim())
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openCalendarEventInsert(
        context: Context,
        title: String,
        location: String,
        description: String,
        startMillis: Long? = null
    ): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.trim())
            if (location.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, location.trim())
            if (description.isNotBlank()) putExtra(CalendarContract.Events.DESCRIPTION, description.trim())
            if (startMillis != null && startMillis > 0L) {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
            }
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    // --- 6. MEDIA, GOOGLE KEEP & UTILITY APPS ---

    fun launchYouTubeSearch(context: Context, query: String): Boolean {
        val clean = query.trim()
        if (clean.isBlank()) return false
        val encoded = encodeUrlParam(clean)
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube://results?search_query=$encoded")).apply {
            setPackage("com.google.android.youtube")
        }
        if (runCatching { context.startActivity(appIntent); true }.getOrDefault(false)) return true
        return ContactAndExportHelpers.openExternalWebUrl(
            context,
            "https://www.youtube.com/results?search_query=$encoded"
        )
    }

    fun shareNoteToKeepOrApps(context: Context, title: String, content: String): Boolean {
        val body = buildString {
            if (title.isNotBlank()) appendLine(title.trim())
            if (content.isNotBlank()) append(content.trim())
        }.trim()
        val keepIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.google.android.keep")
            putExtra(Intent.EXTRA_SUBJECT, title.trim())
            putExtra(Intent.EXTRA_TEXT, body)
        }
        if (runCatching { context.startActivity(keepIntent); true }.getOrDefault(false)) return true
        ContactAndExportHelpers.shareText(context, title.ifBlank { "Smart Note" }, body)
        return true
    }

    fun launchUtilityApp(context: Context, appType: String, query: String = ""): Boolean {
        val upper = appType.trim().uppercase(Locale.ROOT)
        return when (upper) {
            "YOUTUBE" -> launchYouTubeSearch(context, query.ifBlank { "શ્રી કૃષ્ણ ભજન" })
            "GOOGLE_PAY", "GPAY" -> {
                val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.nbu.paisa.user")
                if (intent != null && runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                    true
                } else {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))); true }.getOrDefault(false)
                }
            }
            "PHONEPE" -> {
                val intent = context.packageManager.getLaunchIntentForPackage("com.phonepe.app")
                if (intent != null && runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
                    true
                } else {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))); true }.getOrDefault(false)
                }
            }
            "UPI" -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))); true }.getOrDefault(false)
            "CAMERA" -> runCatching { context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); true }.getOrDefault(false)
            "CALCULATOR" -> {
                val calc = runCatching {
                    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                }.getOrNull()
                if (calc != null && runCatching { context.startActivity(calc); true }.getOrDefault(false)) {
                    true
                } else {
                    val googleCalc = context.packageManager.getLaunchIntentForPackage("com.google.android.calculator")
                    googleCalc != null && runCatching { context.startActivity(googleCalc); true }.getOrDefault(false)
                }
            }
            "GOOGLE_KEEP", "KEEP" -> {
                val keep = context.packageManager.getLaunchIntentForPackage("com.google.android.keep")
                if (keep != null) runCatching { context.startActivity(keep); true }.getOrDefault(false)
                else false
            }
            "WHATSAPP" -> {
                val wa = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                wa != null && runCatching { context.startActivity(wa); true }.getOrDefault(false)
            }
            else -> false
        }
    }
}
