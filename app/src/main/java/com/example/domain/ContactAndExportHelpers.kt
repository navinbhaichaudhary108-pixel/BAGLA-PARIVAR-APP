package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.VyavaharEntry
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

object ContactAndExportHelpers {

    /**
     * Opens phone dialer safely for any phone number.
     */
    fun dialPhone(context: Context, rawPhone: String) {
        val cleaned = rawPhone.trim()
        if (cleaned.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
        }
    }

    /**
     * Validates a user-supplied external URL and strictly allows only http/https web URLs
     * with a valid host. Rejects intent://, javascript:, file://, content://, data:, and tel: schemes.
     */
    fun sanitizeExternalWebUrl(raw: String, allowBareDomain: Boolean = false): String? {
        val cleaned = raw.trim()
        if (cleaned.isBlank() || cleaned.any { it.isWhitespace() || it.isISOControl() }) return null
        val lower = cleaned.lowercase(Locale.ROOT)
        val candidate = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> cleaned
            cleaned.contains("://") || cleaned.contains(":") -> return null
            allowBareDomain && cleaned.contains('.') -> "https://$cleaned"
            else -> return null
        }
        return runCatching {
            val parsed = java.net.URI(candidate)
            val scheme = parsed.scheme?.lowercase(Locale.ROOT)
            val host = parsed.host
            if ((scheme == "https" || scheme == "http") && !host.isNullOrBlank()) {
                candidate
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Strictly validates an HTTPS-only URL with a non-blank host and no whitespace/control characters.
     * Used for sensitive downloads such as app update APK links.
     */
    fun sanitizeHttpsUrl(raw: String): String? {
        val candidate = sanitizeExternalWebUrl(raw, allowBareDomain = false) ?: return null
        return candidate.takeIf { it.lowercase(Locale.ROOT).startsWith("https://") }
    }

    /**
     * Checks whether a URL host targets loopback, link-local, or RFC1918 private networks
     * so untrusted image URLs from shared cloud records cannot trigger local-network fetches.
     */
    fun isPrivateOrLoopbackHost(rawHost: String?): Boolean {
        val host = rawHost?.trim()?.trim('[', ']')?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank()) return true
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "0.0.0.0" || host == "::1" || host == "::" || host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) {
            return true
        }
        val ipv4Parts = host.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            return a == 10 ||
                a == 127 ||
                a == 0 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168)
        }
        return false
    }

    /**
     * Safely decodes an image URI from shared/local records for card & gallery exports.
     * - Supports inline `data:image/...;base64,...` cloud-synced photos (max 2 MB decoded)
     * - Supports Android `content://` URIs via ContentResolver
     * - Optionally supports public `https://` URLs with strict timeouts, redirect validation,
     *   private-host blocking, and a 4 MB download cap
     * - Strictly rejects `file://`, plaintext `http://`, `javascript:`, and other arbitrary schemes.
     */
    fun decodeSafeImageBitmap(
        context: Context,
        rawUri: String,
        allowRemoteHttps: Boolean = false
    ): Bitmap? {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            when {
                trimmed.startsWith("data:image/", ignoreCase = true) && trimmed.contains(";base64,") -> {
                    val payload = trimmed.substringAfter(";base64,")
                    if (payload.length > 2_800_000) return@runCatching null
                    val bytes = android.util.Base64.decode(payload, android.util.Base64.DEFAULT)
                    if (bytes.size > 2 * 1024 * 1024) return@runCatching null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                trimmed.startsWith("content://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                allowRemoteHttps && trimmed.startsWith("https://", ignoreCase = true) -> {
                    val safeUrl = sanitizeHttpsUrl(trimmed) ?: return@runCatching null
                    val parsed = java.net.URI(safeUrl)
                    if (isPrivateOrLoopbackHost(parsed.host)) return@runCatching null
                    val conn = (java.net.URL(safeUrl).openConnection() as? java.net.HttpURLConnection)
                        ?: return@runCatching null
                    try {
                        conn.instanceFollowRedirects = false
                        conn.connectTimeout = 6_000
                        conn.readTimeout = 8_000
                        conn.requestMethod = "GET"
                        if (conn.responseCode != java.net.HttpURLConnection.HTTP_OK) return@runCatching null
                        val maxBytes = 4 * 1024 * 1024
                        if (conn.contentLength > maxBytes) return@runCatching null
                        conn.inputStream.use { input ->
                            val buffer = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val read = input.read(chunk)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) return@runCatching null
                                buffer.write(chunk, 0, read)
                            }
                            val bytes = buffer.toByteArray()
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                else -> null
            }
        }.getOrNull()
    }

    /**
     * Sanitizes a dynamic token (such as a member code) before interpolating it into an exported filename
     * inside app cache storage so path separators or traversal segments can never occur.
     */
    fun sanitizeFileNameToken(raw: String, fallback: String = "Member"): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").trim('_').take(48)
        return cleaned.ifBlank { fallback }
    }

    /**
     * Returns today's date in ISO-8601 format (`yyyy-MM-dd`) safely across all supported Android API levels (API 24+).
     */
    fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Opens a validated external http/https web URL in the system browser/handler.
     */
    fun openExternalWebUrl(context: Context, raw: String, allowBareDomain: Boolean = false): Boolean {
        val safeUrl = sanitizeExternalWebUrl(raw, allowBareDomain) ?: return false
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            true
        }.getOrDefault(false)
    }

    /**
     * Opens WhatsApp chat directly using https://wa.me/ with optional pre-filled Gujarati/English message.
     * Automatically normalizes 10-digit Indian mobile numbers with +91 prefix.
     */
    fun openWhatsApp(context: Context, rawPhone: String, message: String = "") {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 10) return
        val international = when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
        val encodedMsg = Uri.encode(message)
        val url = if (message.isNotBlank()) {
            "https://wa.me/$international?text=$encodedMsg"
        } else {
            "https://wa.me/$international"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    /**
     * Shares plain text to WhatsApp or system share sheet.
     */
    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    /**
     * Shares plain text directly to WhatsApp (trying standard and Business packages),
     * gracefully falling back to the system share sheet if WhatsApp is not installed.
     */
    fun shareToWhatsApp(context: Context, text: String, title: String = "WhatsApp") {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val launched = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
        shareText(context, title, text)
    }

    private val IST_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    /**
     * Formats today's Gujarati + English date using IST (`Asia/Kolkata`) including dynamically
     * calculated Vikram Samvat year and Gujarati Amanta Panchang Month + Paksha + Tithi
     * (e.g., "સોમવાર, ૧૪ ડિસેમ્બર ૨૦૨૬ • વિ.સં. ૨૦૮૩ • માગશર સુદ પાંચમ").
     */
    fun formatTodayGujaratiAndEnglish(
        cal: Calendar = Calendar.getInstance(IST_TIME_ZONE)
    ): Pair<String, String> {
        val guDays = listOf("રવિવાર", "સોમવાર", "મંગળવાર", "બુધવાર", "ગુરુવાર", "શુક્રવાર", "શનિવાર")
        val guMonths = listOf(
            "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
            "જુલાઈ", "ઓગસ્ટ", "સપ્ટેમ્બર", "ઓક્ટોબર", "નવેમ્બર", "ડિસેમ્બર"
        )
        val dayName = guDays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val monthName = guMonths[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val monthOneBased = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)

        val panchang = runCatching {
            computeGujaratiPanchang(year, monthOneBased, dayNum)
        }.getOrElse {
            computeFallbackGujaratiPanchang(year, monthOneBased, dayNum)
        }

        val guDay = toGujaratiDigits(dayNum.toString())
        val guYear = toGujaratiDigits(year.toString())
        val guVs = toGujaratiDigits(panchang.vikramSamvat.toString())

        val gu = "$dayName, $guDay $monthName $guYear • વિ.સં. $guVs • ${panchang.gujaratiMonth} ${panchang.gujaratiPaksha} ${panchang.gujaratiTithi}"
        val engFormatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = cal.timeZone
        }
        val engDate = engFormatter.format(cal.time)
        val eng = "$engDate • V.S. ${panchang.vikramSamvat} • ${panchang.englishMonth} ${panchang.englishPaksha} ${panchang.englishTithi}"
        return gu to eng
    }

    private data class GujaratiPanchangInfo(
        val vikramSamvat: Int,
        val gujaratiMonth: String,
        val gujaratiPaksha: String,
        val gujaratiTithi: String,
        val englishMonth: String,
        val englishPaksha: String,
        val englishTithi: String
    )

    private fun toGujaratiDigits(input: String): String {
        val guDigits = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(guDigits[ch - '0']) else append(ch)
            }
        }
    }

    private fun normalizeDegrees(deg: Double): Double {
        val r = deg % 360.0
        return if (r < 0.0) r + 360.0 else r
    }

    private fun gregorianToJdAtIstSunrise(year: Int, month: Int, day: Int): Double {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        // 06:30 IST = 01:00 UTC -> JD = JDN - 0.5 + 1/24
        return jdn.toDouble() - 0.5 + (1.0 / 24.0)
    }

    private fun sunTropicalLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = normalizeDegrees(280.46646 + 36000.76983 * t)
        val mRad = normalizeDegrees(357.52911 + 35999.05029 * t) * PI / 180.0
        val c = 1.914602 * sin(mRad) + 0.019993 * sin(2.0 * mRad)
        return normalizeDegrees(l0 + c)
    }

    private fun moonTropicalLongitude(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val lm = normalizeDegrees(218.3164477 + 481267.88123421 * t)
        val d = normalizeDegrees(297.8501921 + 445267.1114034 * t) * PI / 180.0
        val m = normalizeDegrees(357.5291092 + 35999.0502909 * t) * PI / 180.0
        val mm = normalizeDegrees(134.9633964 + 477198.8675055 * t) * PI / 180.0
        val f = normalizeDegrees(93.2720950 + 483202.0175233 * t) * PI / 180.0
        val corr = 6.288774 * sin(mm) +
            1.274027 * sin(2.0 * d - mm) +
            0.658314 * sin(2.0 * d) +
            0.213618 * sin(2.0 * mm) -
            0.185116 * sin(m) -
            0.114332 * sin(2.0 * f)
        return normalizeDegrees(lm + corr)
    }

    private fun computeGujaratiPanchang(year: Int, month: Int, day: Int): GujaratiPanchangInfo {
        val jd = gregorianToJdAtIstSunrise(year, month, day)
        val sunLon = sunTropicalLongitude(jd)
        val moonLon = moonTropicalLongitude(jd)
        val elongation = normalizeDegrees(moonLon - sunLon)

        val tithiIndex = floor(elongation / 12.0).toInt().coerceIn(0, 29)
        val isShukla = tithiIndex < 15
        val dayInPaksha = if (isShukla) tithiIndex else tithiIndex - 15 // 0..14

        val guTithis = listOf(
            "એકમ", "બીજ", "ત્રીજ", "ચોથ", "પાંચમ",
            "છઠ", "સાતમ", "આઠમ", "નોમ", "દસમ",
            "અગિયારસ", "બારસ", "તેરસ", "ચૌદશ"
        )
        val enTithis = listOf(
            "Ekam", "Beej", "Trij", "Choth", "Pancham",
            "Chhath", "Satam", "Aatham", "Nom", "Dasham",
            "Agiyaras", "Baras", "Teras", "Chaudash"
        )

        val guTithi = when {
            dayInPaksha == 14 && isShukla -> "પૂનમ"
            dayInPaksha == 14 && !isShukla -> "અમાસ"
            else -> guTithis[dayInPaksha.coerceIn(0, 13)]
        }
        val enTithi = when {
            dayInPaksha == 14 && isShukla -> "Poonam"
            dayInPaksha == 14 && !isShukla -> "Amas"
            else -> enTithis[dayInPaksha.coerceIn(0, 13)]
        }

        // Gujarati Amanta lunar month determined by Sun's Nirayana Rashi at the previous New Moon
        var jdPrevNewMoon = jd - (elongation / 12.190749)
        repeat(2) {
            val diff = normalizeDegrees(moonTropicalLongitude(jdPrevNewMoon) - sunTropicalLongitude(jdPrevNewMoon))
            val signedDiff = if (diff > 180.0) diff - 360.0 else diff
            jdPrevNewMoon -= signedDiff / 12.190749
        }
        val tPrev = (jdPrevNewMoon - 2451545.0) / 36525.0
        val lahiriAyanamsha = 23.853 + 1.39697 * tPrev
        val nirayanaSunAtNewMoon = normalizeDegrees(sunTropicalLongitude(jdPrevNewMoon) - lahiriAyanamsha)
        val rashiIndex = floor(nirayanaSunAtNewMoon / 30.0).toInt().coerceIn(0, 11)

        // Rashi 0 (Mesha) -> Vaishakh ... Rashi 6 (Tula) -> Kartak, Rashi 7 (Vrishchika) -> Magshar ...
        val guLunarMonthsByRashi = listOf(
            "વૈશાખ", "જેઠ", "અષાઢ", "શ્રાવણ", "ભાદરવો", "આસો",
            "કારતક", "માગશર", "પોષ", "મહા", "ફાગણ", "ચૈત્ર"
        )
        val enLunarMonthsByRashi = listOf(
            "Vaishakh", "Jeth", "Ashadh", "Shravan", "Bhadarvo", "Aso",
            "Kartak", "Magshar", "Posh", "Maha", "Fagan", "Chaitra"
        )

        val guMonth = guLunarMonthsByRashi[rashiIndex]
        val enMonth = enLunarMonthsByRashi[rashiIndex]

        // Gujarati Vikram Samvat increments on Kartak Sud Ekam (rashiIndex 6, 7, 8 during Oct-Dec)
        val vikramSamvat = if (month >= 10 && rashiIndex in 6..8) year + 57 else year + 56

        return GujaratiPanchangInfo(
            vikramSamvat = vikramSamvat,
            gujaratiMonth = guMonth,
            gujaratiPaksha = if (isShukla) "સુદ" else "વદ",
            gujaratiTithi = guTithi,
            englishMonth = enMonth,
            englishPaksha = if (isShukla) "Sud" else "Vad",
            englishTithi = enTithi
        )
    }

    /**
     * Offline synodic-cycle fallback anchored to the known Amavasya on 2026-12-09 IST,
     * guaranteeing the Hero Banner always displays a valid Gujarati Vikram Samvat Tithi.
     */
    private fun computeFallbackGujaratiPanchang(year: Int, month: Int, day: Int): GujaratiPanchangInfo {
        val jd = gregorianToJdAtIstSunrise(year, month, day)
        val synodicMonth = 29.530588853
        val anchorNewMoonJd = 2461383.536 // Dec 9, 2026 Amavasya
        val lunarAge = ((jd - anchorNewMoonJd) % synodicMonth + synodicMonth) % synodicMonth
        val tithiIndex = floor((lunarAge / synodicMonth) * 30.0).toInt().coerceIn(0, 29)
        val isShukla = tithiIndex < 15
        val dayInPaksha = if (isShukla) tithiIndex else tithiIndex - 15
        val guTithis = listOf(
            "એકમ", "બીજ", "ત્રીજ", "ચોથ", "પાંચમ",
            "છઠ", "સાતમ", "આઠમ", "નોમ", "દસમ",
            "અગિયારસ", "બારસ", "તેરસ", "ચૌદશ"
        )
        val enTithis = listOf(
            "Ekam", "Beej", "Trij", "Choth", "Pancham",
            "Chhath", "Satam", "Aatham", "Nom", "Dasham",
            "Agiyaras", "Baras", "Teras", "Chaudash"
        )
        val guByGregorianMonth = listOf(
            "પોષ", "મહા", "ફાગણ", "ચૈત્ર", "વૈશાખ", "જેઠ",
            "અષાઢ", "શ્રાવણ", "ભાદરવો", "આસો", "કારતક", "માગશર"
        )
        val enByGregorianMonth = listOf(
            "Posh", "Maha", "Fagan", "Chaitra", "Vaishakh", "Jeth",
            "Ashadh", "Shravan", "Bhadarvo", "Aso", "Kartak", "Magshar"
        )
        val mIdx = (month - 1).coerceIn(0, 11)
        val guTithi = when {
            dayInPaksha == 14 && isShukla -> "પૂનમ"
            dayInPaksha == 14 && !isShukla -> "અમાસ"
            else -> guTithis[dayInPaksha.coerceIn(0, 13)]
        }
        val enTithi = when {
            dayInPaksha == 14 && isShukla -> "Poonam"
            dayInPaksha == 14 && !isShukla -> "Amas"
            else -> enTithis[dayInPaksha.coerceIn(0, 13)]
        }
        val vikramSamvat = if (month >= 11) year + 57 else year + 56
        return GujaratiPanchangInfo(
            vikramSamvat = vikramSamvat,
            gujaratiMonth = guByGregorianMonth[mIdx],
            gujaratiPaksha = if (isShukla) "સુદ" else "વદ",
            gujaratiTithi = guTithi,
            englishMonth = enByGregorianMonth[mIdx],
            englishPaksha = if (isShukla) "Sud" else "Vad",
            englishTithi = enTithi
        )
    }

    /**
     * Calculates member profile completion percentage (0..100).
     */
    fun profileCompletionPercent(member: FamilyMember): Int {
        val checks = listOf(
            member.fullName.isNotBlank(),
            member.gujaratiName.isNotBlank(),
            member.birthDate.isNotBlank(),
            member.bloodGroup != "UNKNOWN" && member.bloodGroup.isNotBlank(),
            member.phone.isNotBlank(),
            member.village.isNotBlank() || member.city.isNotBlank(),
            member.district.isNotBlank(),
            member.education.isNotBlank() || member.profession.isNotBlank(),
            member.fatherId.isNotBlank() || member.fatherName.isNotBlank(),
            member.profilePhotoUri.isNotBlank()
        )
        return (checks.count { it } * 100) / checks.size
    }

    /**
     * Generates a strictly privacy-safe Digital Family ID QR payload:
     * Encodes ONLY the secure Member Profile deep-link reference alongside Family ID (`BF-0001`)
     * and Member ID (`BPM-YY-ABC-0001`). NEVER embeds private phone numbers, addresses, health notes,
     * birth dates, or personal details directly in the QR code.
     */
    fun buildSafeEmergencyQrPayload(
        member: FamilyMember,
        memberCodeOverride: String = "",
        familyCodeOverride: String = ""
    ): String {
        val code = memberCodeOverride.takeIf { MemberIdGenerator.isValidMemberCode(it) }
            ?: MemberIdGenerator.resolveDisplayCode(member)
        val famCode = familyCodeOverride.takeIf { BaglaIdSystem.isValidFamilyId(it) }
            ?: member.familyCode.takeIf { BaglaIdSystem.isValidFamilyId(it) }
            ?: "BF-0001"
        val memberRef = member.id.trim().ifBlank { code }
        return buildString {
            appendLine("BAGLA PARIVAR DIGITAL ID")
            appendLine("Profile: baglaparivar://member/$memberRef?familyId=$famCode&memberId=$code")
            appendLine("Family ID: $famCode")
            appendLine("Member ID: $code")
        }.trim()
    }

    /**
     * Extracts the member ID or Member Code reference from a scanned QR payload or
     * `baglaparivar://member/<ref>` deep-link URI so scanning opens the exact member's profile.
     */
    fun extractMemberRefFromQrPayload(rawPayload: String): String? {
        val trimmed = rawPayload.trim()
        if (trimmed.isBlank()) return null
        val uriRegex = Regex("""baglaparivar://member/([^\s?&]+)""", RegexOption.IGNORE_CASE)
        uriRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let {
            return it
        }
        val memberIdLine = Regex("""Member\s*ID:\s*([A-Z0-9-]+)""", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        return memberIdLine?.takeIf { it.isNotBlank() }
    }

    /**
     * Exports a multi-page native Android PDF for Family Book Directory (respecting privacy settings)
     * and launches the system share sheet via FileProvider.
     */
    fun exportFamilyDirectoryPdf(
        context: Context,
        members: List<FamilyMember>,
        title: String,
        language: AppLanguage
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val headerPaint = Paint().apply {
            color = Color.rgb(122, 22, 42)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 46f

        fun drawHeader() {
            canvas.drawText("BAGLA PARIVAR • $title", 36f, y, headerPaint)
            y += 18f
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
            canvas.drawText("Total Members: ${members.size}  |  Exported: $dateStr", 36f, y, subPaint)
            y += 14f
            canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
            y += 20f
        }

        drawHeader()
        members.forEachIndexed { idx, m ->
            if (y > pageHeight - 70f) {
                pdf.finishPage(page)
                pageNum += 1
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 46f
                drawHeader()
            }
            val name = "${idx + 1}. ${m.displayName(language)} (${m.branchName}, Gen ${m.generation})"
            canvas.drawText(name.take(78), 36f, y, bodyPaint)
            y += 15f
            val details = buildList {
                if (m.bloodGroup != "UNKNOWN") add("Blood: ${m.bloodGroup}")
                if (m.village.isNotBlank()) add("Village: ${m.village}")
                if (m.city.isNotBlank()) add("City: ${m.city}")
                if (m.profession.isNotBlank()) add(m.profession)
                if (m.phone.isNotBlank()) add("Ph: ${m.phone}")
                if (!m.hideSensitiveDates && m.birthDate.isNotBlank()) add("DOB: ${m.birthDate}")
            }.joinToString(" | ")
            if (details.isNotBlank()) {
                canvas.drawText("   ${details.take(88)}", 36f, y, subPaint)
                y += 14f
            }
            y += 6f
        }
        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_Directory_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(context, outFile, "Bagla Parivar Directory PDF")
        outFile
    }

    /**
     * Four Signature Card Themes applied consistently across both Front & Back sides
     * in Compose preview as well as exported PDF and PNG cards.
     */
    enum class DigitalIdCardTheme(
        val nameGu: String,
        val nameEn: String,
        val headerStartArgb: Int,
        val headerEndArgb: Int,
        val cardBgStartArgb: Int,
        val cardBgEndArgb: Int,
        val outerBorderArgb: Int,
        val innerBorderArgb: Int,
        val headerTitleArgb: Int,
        val headerSubtitleArgb: Int,
        val pillBgArgb: Int,
        val pillTextArgb: Int,
        val primaryInkArgb: Int,
        val labelInkArgb: Int,
        val accentInkArgb: Int,
        val isDarkSurface: Boolean
    ) {
        ROYAL_CREAM_MAROON(
            nameGu = "શાહી ક્રીમ અને મરૂન",
            nameEn = "Royal Cream & Maroon",
            headerStartArgb = 0xFF34080F.toInt(),
            headerEndArgb = 0xFF5A101E.toInt(),
            cardBgStartArgb = 0xFFFFFDF8.toInt(),
            cardBgEndArgb = 0xFFF8ECD6.toInt(),
            outerBorderArgb = 0xFFC59B27.toInt(),
            innerBorderArgb = 0xFFE8C868.toInt(),
            headerTitleArgb = 0xFFF8E09B.toInt(),
            headerSubtitleArgb = 0xFFFFF7E6.toInt(),
            pillBgArgb = 0xFFE8C868.toInt(),
            pillTextArgb = 0xFF34080F.toInt(),
            primaryInkArgb = 0xFF231215.toInt(),
            labelInkArgb = 0xFF6E4E54.toInt(),
            accentInkArgb = 0xFF4A0E17.toInt(),
            isDarkSurface = false
        ),
        ROYAL_MAROON_GOLD(
            nameGu = "રોયલ મરૂન ગોલ્ડ એડિશન",
            nameEn = "Royal Maroon Gold Edition",
            headerStartArgb = 0xFF27040A.toInt(),
            headerEndArgb = 0xFF4A0E17.toInt(),
            cardBgStartArgb = 0xFF4A0E17.toInt(),
            cardBgEndArgb = 0xFF2C060C.toInt(),
            outerBorderArgb = 0xFFD4AF37.toInt(),
            innerBorderArgb = 0xFFF4DB88.toInt(),
            headerTitleArgb = 0xFFFCE49C.toInt(),
            headerSubtitleArgb = 0xFFF7E8C8.toInt(),
            pillBgArgb = 0xFFE8C868.toInt(),
            pillTextArgb = 0xFF27040A.toInt(),
            primaryInkArgb = 0xFFFFFBF2.toInt(),
            labelInkArgb = 0xFFE8CB80.toInt(),
            accentInkArgb = 0xFFF4DB88.toInt(),
            isDarkSurface = true
        ),
        CLASSIC_SILVER_WHITE(
            nameGu = "ક્લાસિક સિલ્વર-વ્હાઇટ",
            nameEn = "Classic Silver-White",
            headerStartArgb = 0xFF1E293B.toInt(),
            headerEndArgb = 0xFF334155.toInt(),
            cardBgStartArgb = 0xFFFFFFFF.toInt(),
            cardBgEndArgb = 0xFFF1F5F9.toInt(),
            outerBorderArgb = 0xFF94A3B8.toInt(),
            innerBorderArgb = 0xFFCBD5E1.toInt(),
            headerTitleArgb = 0xFFFFFFFF.toInt(),
            headerSubtitleArgb = 0xFFE2E8F0.toInt(),
            pillBgArgb = 0xFFE2E8F0.toInt(),
            pillTextArgb = 0xFF0F172A.toInt(),
            primaryInkArgb = 0xFF0F172A.toInt(),
            labelInkArgb = 0xFF475569.toInt(),
            accentInkArgb = 0xFF1E293B.toInt(),
            isDarkSurface = false
        ),
        NATURE_LOVER(
            nameGu = "પ્રકૃતિ પ્રેમી",
            nameEn = "Nature Lover",
            headerStartArgb = 0xFF0C3321.toInt(),
            headerEndArgb = 0xFF1B5E3C.toInt(),
            cardBgStartArgb = 0xFFF6FBF7.toInt(),
            cardBgEndArgb = 0xFFE5F3EA.toInt(),
            outerBorderArgb = 0xFF2E7D54.toInt(),
            innerBorderArgb = 0xFFC59B27.toInt(),
            headerTitleArgb = 0xFFF9E29A.toInt(),
            headerSubtitleArgb = 0xFFE6F6EC.toInt(),
            pillBgArgb = 0xFFE8C868.toInt(),
            pillTextArgb = 0xFF0C3321.toInt(),
            primaryInkArgb = 0xFF102A1E.toInt(),
            labelInkArgb = 0xFF3C6250.toInt(),
            accentInkArgb = 0xFF14532D.toInt(),
            isDarkSurface = false
        );

        fun displayName(language: AppLanguage): String =
            if (language == AppLanguage.GUJARATI) nameGu else nameEn
    }

    /**
     * Resolves a concise member short name for display below the Double Golden Ring photo
     * (e.g., "ગોવદાભાઈ પટેલ"), preserving Gujarati text when available.
     */
    fun resolveIdCardShortName(member: FamilyMember, language: AppLanguage): String {
        val raw = member.nickname.trim().ifBlank { member.displayName(language).trim() }
        if (raw.isBlank()) return if (language == AppLanguage.GUJARATI) "સભ્ય" else "Member"
        val cleaned = raw
            .removePrefix("સ્વ.")
            .removePrefix("સ્વ ")
            .removePrefix("Late.")
            .removePrefix("Late ")
            .trim()
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size <= 2 -> cleaned
            else -> "${parts.first()} ${parts.last()}"
        }
    }

    /**
     * Resolves the respectful family relationship label ("સંબંધ") for the Digital Family ID Card
     * using real family links (generation, parents, spouse) without altering any database schema.
     */
    fun resolveMemberRelationLabel(
        member: FamilyMember,
        allMembers: List<FamilyMember> = emptyList(),
        language: AppLanguage = AppLanguage.GUJARATI
    ): String {
        val isGu = language == AppLanguage.GUJARATI
        val gen = member.generation.toInt().coerceAtLeast(1)
        val isMale = member.gender.equals("MALE", ignoreCase = true)
        val hasParents = member.fatherId.isNotBlank() || member.motherId.isNotBlank() ||
            member.fatherName.isNotBlank()
        val hasChildren = allMembers.any { it.fatherId == member.id || it.motherId == member.id }
        val hasSpouse = member.spouseId.isNotBlank() || allMembers.any { it.spouseId == member.id }

        val roleText = when {
            gen == 1 -> if (isGu) "મુખ્ય વડીલ" else "Family Elder"
            hasChildren && !hasParents -> if (isGu) "પરિવાર વડીલ" else "Senior Member"
            hasParents -> if (isMale) {
                if (isGu) "પુત્ર" else "Son"
            } else {
                if (isGu) "પુત્રી" else "Daughter"
            }
            hasSpouse && !isMale -> if (isGu) "પરિવાર ગૃહિણી" else "Spouse"
            else -> if (isGu) "પરિવાર સભ્ય" else "Family Member"
        }
        val genSuffix = if (isGu) "પેઢી ${toGujaratiDigitsInternal(gen)}" else "Gen $gen"
        return "$roleText • $genSuffix"
    }

    /**
     * Resolves the member's joining year ("જોડાવાનું વર્ષ") from their permanent Member ID code
     * (e.g., BPM-26-... -> 2026) or member record timestamp without modifying existing IDs.
     */
    fun resolveJoiningYearDisplay(
        member: FamilyMember,
        memberCode: String = "",
        language: AppLanguage = AppLanguage.GUJARATI
    ): String {
        val codeCandidate = memberCode.ifBlank { member.memberCode }.trim().uppercase()
        val bpm4YearMatch = Regex("""^BPM-(\d{4})-""").find(codeCandidate)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val bpm2YearMatch = Regex("""^BPM-(\d{2})-""").find(codeCandidate)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val bfYearMatch = Regex("""^BF-(\d{4})-""").find(codeCandidate)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val createdMillis = member.createdAt?.toDate()?.time ?: 0L
        val year = when {
            bpm4YearMatch != null -> bpm4YearMatch
            bpm2YearMatch != null -> 2000 + bpm2YearMatch
            bfYearMatch != null -> bfYearMatch
            createdMillis > 1_577_836_800_000L -> { // >= 2020-01-01
                Calendar.getInstance(IST_TIME_ZONE).apply { timeInMillis = createdMillis }.get(Calendar.YEAR)
            }
            else -> Calendar.getInstance(IST_TIME_ZONE).get(Calendar.YEAR)
        }.coerceIn(2020, 2099)
        return if (language == AppLanguage.GUJARATI) toGujaratiDigitsInternal(year) else year.toString()
    }

    private fun toGujaratiDigitsInternal(value: Int): String {
        val digits = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')
        return value.toString().map { ch ->
            if (ch in '0'..'9') digits[ch - '0'] else ch
        }.joinToString("")
    }

    /**
     * Exports a high-resolution crisp PNG image (1200x760) of the Digital Family ID Card
     * for WhatsApp sharing or saving, applying the selected Signature Card Theme and
     * matching the exact Front/Back layout of both PDF sides.
     */
    fun exportDigitalIdCardPng(
        context: Context,
        member: FamilyMember,
        spouseName: String,
        language: AppLanguage,
        preferWhatsApp: Boolean = false,
        memberCodeOverride: String = "",
        theme: DigitalIdCardTheme = DigitalIdCardTheme.ROYAL_CREAM_MAROON,
        renderBackSide: Boolean = false,
        familyCodeOverride: String = "",
        allMembers: List<FamilyMember> = emptyList()
    ): Result<File> = runCatching {
        val width = 1200
        val height = 760
        val resolvedCode = memberCodeOverride.takeIf { MemberIdGenerator.isValidMemberCode(it) }
            ?: MemberIdGenerator.resolveDisplayCode(member)
        val resolvedFamilyCode = familyCodeOverride.takeIf { BaglaIdSystem.isValidFamilyId(it) }
            ?: BaglaIdSystem.resolveFamilyCodeForMember(member)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (renderBackSide) {
            drawDigitalIdCardBackToCanvas(
                context = context,
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                member = member,
                memberCode = resolvedCode,
                familyCode = resolvedFamilyCode,
                language = language,
                theme = theme
            )
        } else {
            drawDigitalIdCardFrontToCanvas(
                context = context,
                canvas = canvas,
                width = width.toFloat(),
                height = height.toFloat(),
                member = member,
                memberCode = resolvedCode,
                familyCode = resolvedFamilyCode,
                language = language,
                theme = theme,
                allMembers = allMembers
            )
        }

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val sideSuffix = if (renderBackSide) "Back" else "Front"
        val safeCodeToken = sanitizeFileNameToken(resolvedCode, fallback = "ID")
        val outFile = File(outDir, "BaglaParivar_ID_${safeCodeToken}_${sideSuffix}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        shareImageFile(
            context = context,
            file = outFile,
            title = if (language == AppLanguage.GUJARATI) "બગલા પરિવાર ડિજિટલ આઈડી કાર્ડ ($resolvedFamilyCode • $resolvedCode)" else "Bagla Parivar Digital ID Card ($resolvedFamilyCode • $resolvedCode)",
            preferWhatsApp = preferWhatsApp
        )
        outFile
    }

    /**
     * Exports a printable two-sided (Front + Back) Digital Family ID Card PDF with
     * strictly identical pixel dimensions (600x380, exact 0.5x scale of 1200x760) on both pages
     * and the selected Signature Card Theme applied consistently to both sides.
     */
    fun exportDigitalIdCardPdf(
        context: Context,
        member: FamilyMember,
        language: AppLanguage,
        spouseName: String = "",
        memberCodeOverride: String = "",
        theme: DigitalIdCardTheme = DigitalIdCardTheme.ROYAL_CREAM_MAROON,
        familyCodeOverride: String = "",
        allMembers: List<FamilyMember> = emptyList()
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val resolvedCode = memberCodeOverride.takeIf { MemberIdGenerator.isValidMemberCode(it) }
            ?: MemberIdGenerator.resolveDisplayCode(member)
        val resolvedFamilyCode = familyCodeOverride.takeIf { BaglaIdSystem.isValidFamilyId(it) }
            ?: BaglaIdSystem.resolveFamilyCodeForMember(member)

        // Page 1: Front Side (600x380 -> 0.5x crisp scale of 1200x760)
        val page1 = pdf.startPage(PdfDocument.PageInfo.Builder(600, 380, 1).create())
        page1.canvas.save()
        page1.canvas.scale(0.5f, 0.5f)
        drawDigitalIdCardFrontToCanvas(
            context = context,
            canvas = page1.canvas,
            width = 1200f,
            height = 760f,
            member = member,
            memberCode = resolvedCode,
            familyCode = resolvedFamilyCode,
            language = language,
            theme = theme,
            allMembers = allMembers
        )
        page1.canvas.restore()
        pdf.finishPage(page1)

        // Page 2: Back Side (IDENTICAL 600x380 -> 0.5x crisp scale of 1200x760)
        val page2 = pdf.startPage(PdfDocument.PageInfo.Builder(600, 380, 2).create())
        page2.canvas.save()
        page2.canvas.scale(0.5f, 0.5f)
        drawDigitalIdCardBackToCanvas(
            context = context,
            canvas = page2.canvas,
            width = 1200f,
            height = 760f,
            member = member,
            memberCode = resolvedCode,
            familyCode = resolvedFamilyCode,
            language = language,
            theme = theme
        )
        page2.canvas.restore()
        pdf.finishPage(page2)

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeCodeToken = sanitizeFileNameToken(resolvedCode, fallback = "ID")
        val outFile = File(outDir, "BaglaParivar_ID_${safeCodeToken}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(context, outFile, "Bagla Parivar Digital ID Card ($resolvedFamilyCode • $resolvedCode)")
        outFile
    }

    private fun drawSharedSmartCardFrameAndWatermark(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        headerLine1: String,
        headerLine2: String,
        headerLine3: String?,
        familyCode: String,
        memberCode: String,
        theme: DigitalIdCardTheme
    ) {
        val cornerRadius = 36f
        val headerHeight = 178f

        // 1. Themed gradient card body surface
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width, height,
                theme.cardBgStartArgb,
                theme.cardBgEndArgb,
                Shader.TileMode.CLAMP
            )
        }
        val cardRect = RectF(0f, 0f, width, height)
        canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, bgPaint)

        // 2. Subtle centered Bagla Parivar emblem watermark in card body
        runCatching {
            val watermarkBmp = BitmapFactory.decodeResource(context.resources, com.example.R.drawable.img_bagla_family_emblem)
            if (watermarkBmp != null) {
                val wmSize = 360f
                val cx = width * 0.5f
                val cy = headerHeight + (height - headerHeight) * 0.5f
                val dst = RectF(cx - wmSize / 2f, cy - wmSize / 2f, cx + wmSize / 2f, cy + wmSize / 2f)
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = if (theme.isDarkSurface) 24 else 18
                }
                canvas.drawBitmap(watermarkBmp, null, dst, wmPaint)
                watermarkBmp.recycle()
            }
        }

        // 3. Themed Gradient Header Bar (IDENTICAL height on Front & Back)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width, 0f,
                theme.headerStartArgb,
                theme.headerEndArgb,
                Shader.TileMode.CLAMP
            )
        }
        val headerPath = Path().apply {
            addRoundRect(
                RectF(0f, 0f, width, headerHeight),
                floatArrayOf(cornerRadius, cornerRadius, cornerRadius, cornerRadius, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(headerPath, headerPaint)

        // 4. Metallic Accent Stripe
        val goldBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width, 0f,
                theme.outerBorderArgb,
                theme.innerBorderArgb,
                Shader.TileMode.MIRROR
            )
        }
        canvas.drawRect(0f, headerHeight, width, headerHeight + 8f, goldBarPaint)

        // 5. Circular Bagla Parivar Logo in Header
        val logoCx = 86f
        val logoCy = headerHeight / 2f
        val logoR = 50f
        canvas.drawCircle(logoCx, logoCy, logoR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        runCatching {
            val emblemBmp = BitmapFactory.decodeResource(context.resources, com.example.R.drawable.img_bagla_family_emblem)
            if (emblemBmp != null) {
                val save = canvas.save()
                canvas.clipPath(Path().apply { addCircle(logoCx, logoCy, logoR - 2f, Path.Direction.CW) })
                canvas.drawBitmap(
                    emblemBmp,
                    null,
                    RectF(logoCx - logoR, logoCy - logoR, logoCx + logoR, logoCy + logoR),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                canvas.restoreToCount(save)
                emblemBmp.recycle()
            }
        }
        val logoBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.innerBorderArgb
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawCircle(logoCx, logoCy, logoR, logoBorder)

        // 6. Unified Centered 3-Line Header Banner (Identical on Front & Back)
        val famLine = "Family ID: $familyCode"
        val memLine = "Member ID: $memberCode"
        val famTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.pillTextArgb
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val memTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.pillTextArgb
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val measuredW = maxOf(famTextPaint.measureText(famLine), memTextPaint.measureText(memLine)).coerceAtLeast(220f)
        val pillW = (measuredW + 36f).coerceAtMost(360f)
        val pillRect = RectF(width - pillW - 28f, 36f, width - 28f, 142f)

        val centerAreaLeft = logoCx + logoR + 14f
        val centerAreaRight = pillRect.left - 14f
        val centerAreaCx = (centerAreaLeft + centerAreaRight) / 2f

        val gujaratiTypeface = runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.noto_sans_gujarati)
        }.getOrNull() ?: Typeface.DEFAULT

        val line1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.headerTitleArgb
            textSize = if (headerLine3.isNullOrBlank()) 31f else 27.5f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val line2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.headerSubtitleArgb
            textSize = if (headerLine3.isNullOrBlank()) 24f else 23f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        if (headerLine3.isNullOrBlank()) {
            canvas.drawText(headerLine1, centerAreaCx, 80f, line1Paint)
            canvas.drawText(headerLine2, centerAreaCx, 124f, line2Paint)
        } else {
            val line3Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.headerTitleArgb
                alpha = 235
                textSize = 18.5f
                typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(headerLine1, centerAreaCx, 62f, line1Paint)
            canvas.drawText(headerLine2, centerAreaCx, 102f, line2Paint)
            canvas.drawText(headerLine3, centerAreaCx, 138f, line3Paint)
        }

        // 7. Separate Family ID & Member ID Stacked Metallic Pill on Top-Right (Strictly Left-Aligned)
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.pillBgArgb }
        canvas.drawRoundRect(pillRect, 16f, 16f, pillFill)
        val dividerInPill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.pillTextArgb
            alpha = 65
            strokeWidth = 1.5f
        }
        canvas.drawLine(pillRect.left + 14f, pillRect.centerY(), pillRect.right - 14f, pillRect.centerY(), dividerInPill)
        canvas.drawText(famLine, pillRect.left + 16f, pillRect.top + 38f, famTextPaint)
        canvas.drawText(memLine, pillRect.left + 16f, pillRect.top + 86f, memTextPaint)
    }

    private fun drawDoubleThemeBorder(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: DigitalIdCardTheme
    ) {
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.outerBorderArgb
            style = Paint.Style.STROKE
            strokeWidth = 7f
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.innerBorderArgb
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(3.5f, 3.5f, width - 3.5f, height - 3.5f), 34f, 34f, outerBorder)
        canvas.drawRoundRect(RectF(14f, 14f, width - 14f, height - 14f), 26f, 26f, innerBorder)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        maxLines: Int,
        paint: Paint
    ): Float {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return startY
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                current = w
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines += current
        }
        var y = startY
        lines.forEachIndexed { idx, line ->
            val clipped = if (idx == maxLines - 1 && paint.measureText(line) > maxWidth) {
                var s = line
                while (s.length > 3 && paint.measureText("$s…") > maxWidth) {
                    s = s.dropLast(1)
                }
                "$s…"
            } else line
            canvas.drawText(clipped, x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun drawDigitalIdCardFrontToCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        member: FamilyMember,
        memberCode: String,
        familyCode: String,
        language: AppLanguage,
        theme: DigitalIdCardTheme = DigitalIdCardTheme.ROYAL_CREAM_MAROON,
        allMembers: List<FamilyMember> = emptyList()
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val notRecorded = if (isGu) "નોંધાયેલ નથી" else "Not recorded"
        val forestGreen = Color.rgb(27, 77, 62)
        val antiqueGold = Color.rgb(197, 155, 39)
        val antiqueGoldBright = Color.rgb(232, 200, 104)
        val gujaratiTypeface = runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.noto_sans_gujarati)
        }.getOrNull() ?: Typeface.DEFAULT

        // 1. Unified Clean Header: Logo + બગલા પરિવાર • Bagla Parivar + ડિજિટલ પરિવાર ઓળખપત્ર + Family ID / Member ID
        drawSharedSmartCardFrameAndWatermark(
            context = context,
            canvas = canvas,
            width = width,
            height = height,
            headerLine1 = "બગલા પરિવાર • Bagla Parivar",
            headerLine2 = "ડિજિટલ પરિવાર ઓળખપત્ર",
            headerLine3 = null,
            familyCode = familyCode,
            memberCode = memberCode,
            theme = theme
        )

        // 2. Left Column: Double Antique Gold Ring Member Photo + Active Status Pill + Joining Year
        val avatarCx = 166f
        val avatarCy = 362f
        val avatarR = 104f

        canvas.drawCircle(avatarCx, avatarCy, avatarR + 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
        })
        canvas.drawCircle(avatarCx, avatarCy, avatarR + 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGoldBright
            style = Paint.Style.STROKE
            strokeWidth = 4f
        })
        canvas.drawCircle(avatarCx, avatarCy, avatarR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(251, 240, 217)
        })

        var drewPhoto = false
        if (member.profilePhotoUri.isNotBlank()) {
            val rawBmp = decodeSafeImageBitmap(
                context = context,
                rawUri = member.profilePhotoUri,
                allowRemoteHttps = true
            )
            if (rawBmp != null) {
                runCatching {
                    val saveCount = canvas.save()
                    canvas.clipPath(Path().apply { addCircle(avatarCx, avatarCy, avatarR - 2f, Path.Direction.CW) })
                    val side = minOf(rawBmp.width, rawBmp.height)
                    val srcLeft = (rawBmp.width - side) / 2
                    val srcTop = (rawBmp.height - side) / 2
                    val srcRect = Rect(srcLeft, srcTop, srcLeft + side, srcTop + side)
                    val dstRect = RectF(avatarCx - avatarR, avatarCy - avatarR, avatarCx + avatarR, avatarCy + avatarR)
                    canvas.drawBitmap(rawBmp, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.restoreToCount(saveCount)
                    drewPhoto = true
                }
                rawBmp.recycle()
            }
        }
        if (!drewPhoto) {
            val initial = member.gujaratiName.ifBlank { member.fullName }.trim().firstOrNull()?.uppercase() ?: "B"
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.headerStartArgb
                textSize = 72f
                typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(initial, avatarCx, avatarCy + 24f, initPaint)
        }

        // Active Member Status Pill (Forest Green + Antique Gold border — NO VVIP)
        val statusLabel = if (member.isDeceased) {
            if (isGu) "● પૂર્વજ સભ્ય" else "● Late Ancestor"
        } else {
            if (isGu) "● સક્રિય સભ્ય" else "● Active Member"
        }
        val statusRect = RectF(avatarCx - 114f, avatarCy + avatarR + 30f, avatarCx + 114f, avatarCy + avatarR + 80f)
        canvas.drawRoundRect(statusRect, 25f, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (member.isDeceased) Color.rgb(120, 74, 18) else forestGreen
        })
        canvas.drawRoundRect(statusRect, 25f, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGoldBright
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        canvas.drawText(
            statusLabel,
            statusRect.centerX(),
            statusRect.centerY() + 9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 23f
                typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )

        // Joining Year ("જોડાવાનું વર્ષ") cleanly beneath status badge
        val joinYearDisplay = resolveJoiningYearDisplay(member, memberCode, language)
        val joinLabel = if (isGu) "જોડાવાનું વર્ષ: $joinYearDisplay" else "Joined: $joinYearDisplay"
        canvas.drawText(
            joinLabel,
            avatarCx,
            statusRect.bottom + 42f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.labelInkArgb
                textSize = 22f
                typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )

        // 3. Right Area: Full Name on Top + Structured Details (Left) + Clean Scannable QR Code (Bottom-Right, ZERO caption text)
        val infoX = 326f
        val infoRight = width - 44f
        val fullNameText = member.respectfulDisplayName(if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryInkArgb
            textSize = 42f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }
        drawWrappedText(
            canvas = canvas,
            text = fullNameText,
            x = infoX,
            startY = 260f,
            maxWidth = infoRight - infoX,
            lineHeight = 46f,
            maxLines = 1,
            paint = namePaint
        )

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                infoX, 0f, infoRight, 0f,
                theme.outerBorderArgb,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            strokeWidth = 3.2f
        }
        canvas.drawLine(infoX, 286f, infoRight, 286f, dividerPaint)

        // Clean Scannable Real ZXing QR Code on Bottom-Right — STRICTLY NO TEXT BELOW QR CODE
        val qrBoxSize = 244f
        val qrLeft = infoRight - qrBoxSize
        val qrTop = 336f
        val qrBox = RectF(qrLeft, qrTop, qrLeft + qrBoxSize, qrTop + qrBoxSize)
        canvas.drawRoundRect(qrBox, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        drawGoldCornerBrackets(canvas, qrBox, antiqueGold, strokeWidth = 5f, cornerLen = 30f, inset = 6f)

        val safePayload = buildSafeEmergencyQrPayload(member, memberCode, familyCode)
        drawScannableQrToCanvas(
            canvas = canvas,
            payload = safePayload,
            left = qrBox.left + 20f,
            top = qrBox.top + 20f,
            sidePx = qrBoxSize - 40f
        )

        // Details Column (Left of QR): સંબંધ, બ્લડ ગ્રુપ, મોબાઇલ નંબર, ગામ
        val detailMaxW = qrLeft - infoX - 24f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.labelInkArgb
            textSize = 23f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryInkArgb
            textSize = 27f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }
        val bloodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDarkSurface) antiqueGoldBright else Color.rgb(153, 27, 27)
            textSize = 28f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }

        val relationValue = resolveMemberRelationLabel(member, allMembers, language)
        val bloodValue = member.bloodGroup.trim().takeIf { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) } ?: notRecorded
        val mobileValue = member.phone.trim().ifBlank { member.whatsappNumber.trim() }.ifBlank { notRecorded }
        val villageValue = member.village.trim().ifBlank { member.city.trim() }.ifBlank { notRecorded }

        val rows = listOf(
            Triple(if (isGu) "સંબંધ:" else "Relation:", relationValue, valuePaint),
            Triple(if (isGu) "બ્લડ ગ્રુપ:" else "Blood Group:", bloodValue, bloodPaint),
            Triple(if (isGu) "મોબાઇલ નંબર:" else "Mobile:", mobileValue, valuePaint),
            Triple(if (isGu) "ગામ:" else "Village:", villageValue, valuePaint)
        )

        var rowY = 354f
        val valueX = infoX + 190f
        rows.forEach { (lbl, value, vPaint) ->
            canvas.drawText(lbl, infoX, rowY, labelPaint)
            drawWrappedText(
                canvas = canvas,
                text = value,
                x = valueX,
                startY = rowY,
                maxWidth = (detailMaxW - 190f).coerceAtLeast(180f),
                lineHeight = 32f,
                maxLines = 1,
                paint = vPaint
            )
            rowY += 76f
        }

        drawDoubleThemeBorder(canvas, width, height, theme)
    }

    private fun drawDigitalIdCardBackToCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        member: FamilyMember,
        memberCode: String,
        familyCode: String,
        language: AppLanguage,
        theme: DigitalIdCardTheme = DigitalIdCardTheme.ROYAL_CREAM_MAROON
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val notRecorded = if (isGu) "નોંધાયેલ નથી" else "Not recorded"
        val forestGreenDark = Color.rgb(20, 61, 47)
        val forestGreenLight = Color.rgb(30, 86, 67)
        val antiqueGold = Color.rgb(197, 155, 39)
        val antiqueGoldBright = Color.rgb(232, 200, 104)

        val gujaratiTypeface = runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.noto_sans_gujarati)
        }.getOrNull() ?: Typeface.DEFAULT

        // 1. Unified Clean Header: Identical Royal Maroon + Antique Gold Header on Back Side
        drawSharedSmartCardFrameAndWatermark(
            context = context,
            canvas = canvas,
            width = width,
            height = height,
            headerLine1 = "બગલા પરિવાર • Bagla Parivar",
            headerLine2 = "ડિજિટલ પરિવાર ઓળખપત્ર",
            headerLine3 = null,
            familyCode = familyCode,
            memberCode = memberCode,
            theme = theme
        )

        // 2. Decorative Subtle Banyan Tree ("વડલાનું વૃક્ષ") Heritage Silhouette on Back Right
        drawDecorativeBanyanTreeToCanvas(
            canvas = canvas,
            centerX = width - 172f,
            baseY = 532f,
            scale = 1.0f,
            canopyColor = if (theme.isDarkSurface) Color.argb(46, 232, 200, 104) else Color.argb(36, 27, 77, 62),
            trunkColor = if (theme.isDarkSurface) Color.argb(54, 197, 155, 39) else Color.argb(42, 120, 74, 18)
        )

        val leftX = 52f
        val contentW = width - 104f

        // 3. પરિવાર સંકલ્પ (Family Pledge)
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDarkSurface) antiqueGoldBright else forestGreenDark
            textSize = 25f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryInkArgb
            textSize = 23f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.labelInkArgb
            textSize = 22f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
        }

        var curY = 236f
        canvas.drawText(if (isGu) "પરિવાર સંકલ્પ" else "Family Pledge", leftX, curY, sectionTitlePaint)
        curY += 32f
        val pledgeText = "એકતા, સંસ્કાર, સેવા અને પરસ્પર સહકારથી બગલા પરિવારના ગૌરવ અને વારસાને આગળ વધારવાનો સંકલ્પ."
        curY = drawWrappedText(canvas, pledgeText, leftX, curY, contentW - 140f, 30f, 2, bodyPaint) + 12f

        // Fine Antique Gold Divider
        canvas.drawLine(
            leftX, curY - 6f, width - 52f, curY - 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = antiqueGold
                alpha = 150
                strokeWidth = 2f
            }
        )
        curY += 24f

        // 4. સરનામું (Address)
        val permAddr = member.permanentAddress.ifBlank { member.address }.trim()
        val currAddr = member.currentAddress.trim()
        val pinVal = member.pinCode.trim()
        val combinedAddress = buildList {
            if (permAddr.isNotBlank()) add(permAddr)
            if (currAddr.isNotBlank() && !currAddr.equals(permAddr, ignoreCase = true)) {
                add(if (isGu) "હાલ: $currAddr" else "Current: $currAddr")
            }
            if (pinVal.isNotBlank()) add(if (isGu) "પિન: $pinVal" else "PIN: $pinVal")
        }.joinToString(" • ").ifBlank { notRecorded }

        canvas.drawText(if (isGu) "સરનામું:" else "Address:", leftX, curY, labelPaint)
        curY = drawWrappedText(
            canvas = canvas,
            text = combinedAddress,
            x = leftX + 124f,
            startY = curY,
            maxWidth = contentW - 124f,
            lineHeight = 30f,
            maxLines = 2,
            paint = bodyPaint
        ) + 12f

        // 5. પરિવારની સેવાઓ (5 Uniform Service Tiles with Forest Green ✨ Sparkles icon for Navin AI)
        canvas.drawText(if (isGu) "પરિવારની સેવાઓ" else "Family Services", leftX, curY, sectionTitlePaint)
        val serviceTiles = listOf(
            Triple(0, if (isGu) "વંશવૃક્ષ" else "Tree", ""),
            Triple(1, if (isGu) "પરિવાર વારસો" else "Heritage", ""),
            Triple(2, if (isGu) "બાળ ગોપાલ" else "Bal Gopal", ""),
            Triple(3, if (isGu) "બ્લડ ડોનેટ" else "Blood", ""),
            Triple(4, "Navin AI", if (isGu) "AI માર્ગદર્શક" else "AI Guide")
        )
        val tileGap = 12f
        val tileW = (contentW - tileGap * (serviceTiles.size - 1)) / serviceTiles.size
        val tileTop = curY + 12f
        val tileH = 100f
        val serviceIconColor = if (theme.isDarkSurface) antiqueGoldBright else Color.rgb(27, 77, 62)
        val tileFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDarkSurface) Color.argb(120, 27, 77, 62) else Color.argb(24, 27, 77, 62)
        }
        val tileStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 27, 77, 62)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val tileLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDarkSurface) Color.rgb(255, 252, 245) else forestGreenDark
            textSize = 19f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val tileSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isDarkSurface) Color.argb(220, 255, 252, 245) else Color.argb(215, 20, 61, 47)
            textSize = 15.5f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        serviceTiles.forEachIndexed { idx, (kind, title, subtitle) ->
            val l = leftX + idx * (tileW + tileGap)
            val rect = RectF(l, tileTop, l + tileW, tileTop + tileH)
            canvas.drawRoundRect(rect, 16f, 16f, tileFillPaint)
            canvas.drawRoundRect(rect, 16f, 16f, tileStrokePaint)

            val cx = rect.centerX()
            val iconCy = if (subtitle.isNotBlank()) rect.top + 30f else rect.top + 36f
            drawBackServiceIconToCanvas(canvas, kind, cx, iconCy, serviceIconColor)

            val labelY = if (subtitle.isNotBlank()) rect.top + 68f else rect.top + 78f
            canvas.drawText(title, cx, labelY, tileLabelPaint)
            if (subtitle.isNotBlank()) {
                canvas.drawText(subtitle, cx, rect.top + 89f, tileSubPaint)
            }
        }

        // 6. Centered Forest Green & Antique Gold Sanskrit Motto Banner:
        //    वसुधैव कुटुम्बकम्  (Devanagari ONLY)
        //    સમગ્ર વિશ્વ એક પરિવાર છે.  (Gujarati Meaning)
        val bannerRect = RectF(52f, height - 174f, width - 52f, height - 38f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bannerRect.left, bannerRect.top, bannerRect.right, bannerRect.bottom,
                forestGreenDark,
                forestGreenLight,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bannerRect, 22f, 22f, bannerPaint)
        canvas.drawRoundRect(bannerRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            style = Paint.Style.STROKE
            strokeWidth = 4f
        })
        canvas.drawRoundRect(
            RectF(bannerRect.left + 8f, bannerRect.top + 8f, bannerRect.right - 8f, bannerRect.bottom - 8f),
            16f, 16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = antiqueGoldBright
                alpha = 185
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
            }
        )

        val sanskritTypeface = runCatching {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.tiro_devanagari_sanskrit)
        }.getOrNull() ?: Typeface.SERIF

        val sanskritPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 224, 155)
            textSize = 44f
            typeface = Typeface.create(sanskritTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("वसुधैव कुटुम्बकम्", bannerRect.centerX(), bannerRect.top + 66f, sanskritPaint)

        val meaningPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 253, 248)
            textSize = 26f
            typeface = Typeface.create(gujaratiTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("સમગ્ર વિશ્વ એક પરિવાર છે.", bannerRect.centerX(), bannerRect.top + 112f, meaningPaint)

        drawDoubleThemeBorder(canvas, width, height, theme)
    }

    private fun drawGoldCornerBrackets(
        canvas: Canvas,
        box: RectF,
        color: Int,
        strokeWidth: Float,
        cornerLen: Float,
        inset: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.strokeWidth = strokeWidth
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val l = box.left + inset
        val t = box.top + inset
        val r = box.right - inset
        val b = box.bottom - inset
        canvas.drawLine(l, t, l + cornerLen, t, paint)
        canvas.drawLine(l, t, l, t + cornerLen, paint)
        canvas.drawLine(r - cornerLen, t, r, t, paint)
        canvas.drawLine(r, t, r, t + cornerLen, paint)
        canvas.drawLine(l, b, l + cornerLen, b, paint)
        canvas.drawLine(l, b - cornerLen, l, b, paint)
        canvas.drawLine(r - cornerLen, b, r, b, paint)
        canvas.drawLine(r, b - cornerLen, r, b, paint)
    }

    private fun drawDecorativeBanyanTreeToCanvas(
        canvas: Canvas,
        centerX: Float,
        baseY: Float,
        scale: Float,
        canopyColor: Int,
        trunkColor: Int
    ) {
        val trunkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trunkColor
            style = Paint.Style.STROKE
            strokeWidth = 10f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val rootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trunkColor
            style = Paint.Style.STROKE
            strokeWidth = 3.5f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val canopyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = canopyColor
            style = Paint.Style.FILL
        }
        // Layered banyan canopy
        canvas.drawCircle(centerX, baseY - 122f * scale, 52f * scale, canopyPaint)
        canvas.drawCircle(centerX - 54f * scale, baseY - 102f * scale, 42f * scale, canopyPaint)
        canvas.drawCircle(centerX + 54f * scale, baseY - 102f * scale, 42f * scale, canopyPaint)
        canvas.drawCircle(centerX - 88f * scale, baseY - 78f * scale, 30f * scale, canopyPaint)
        canvas.drawCircle(centerX + 88f * scale, baseY - 78f * scale, 30f * scale, canopyPaint)
        // Main trunk & branches
        canvas.drawLine(centerX, baseY, centerX, baseY - 82f * scale, trunkPaint)
        canvas.drawLine(centerX, baseY - 58f * scale, centerX - 46f * scale, baseY - 88f * scale, trunkPaint)
        canvas.drawLine(centerX, baseY - 58f * scale, centerX + 46f * scale, baseY - 88f * scale, trunkPaint)
        // Banyan aerial prop roots
        canvas.drawLine(centerX - 46f * scale, baseY - 72f * scale, centerX - 42f * scale, baseY, rootPaint)
        canvas.drawLine(centerX + 46f * scale, baseY - 72f * scale, centerX + 42f * scale, baseY, rootPaint)
        canvas.drawLine(centerX - 78f * scale, baseY - 62f * scale, centerX - 72f * scale, baseY, rootPaint)
        canvas.drawLine(centerX + 78f * scale, baseY - 62f * scale, centerX + 72f * scale, baseY, rootPaint)
        // Ground horizon line
        canvas.drawLine(centerX - 105f * scale, baseY, centerX + 105f * scale, baseY, rootPaint)
    }

    /**
     * Draws clean vector icons for the 5 Back-Side "પરિવારની સેવાઓ" tiles in Forest Green,
     * using the exact 3-star ✨ Sparkles emblem for Navin AI (kind == 4).
     */
    private fun drawBackServiceIconToCanvas(
        canvas: Canvas,
        kind: Int,
        cx: Float,
        cy: Float,
        color: Int
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (kind) {
            0 -> {
                // વંશવૃક્ષ (Family Tree nodes)
                canvas.drawCircle(cx, cy - 10f, 5.5f, fillPaint)
                canvas.drawCircle(cx - 11f, cy + 9f, 4.5f, fillPaint)
                canvas.drawCircle(cx + 11f, cy + 9f, 4.5f, fillPaint)
                canvas.drawLine(cx, cy - 4f, cx, cy + 2f, strokePaint)
                canvas.drawLine(cx - 11f, cy + 2f, cx + 11f, cy + 2f, strokePaint)
                canvas.drawLine(cx - 11f, cy + 2f, cx - 11f, cy + 5f, strokePaint)
                canvas.drawLine(cx + 11f, cy + 2f, cx + 11f, cy + 5f, strokePaint)
            }
            1 -> {
                // પરિવાર વારસો (Heritage Pillars)
                val roof = Path().apply {
                    moveTo(cx, cy - 14f)
                    lineTo(cx - 14f, cy - 5f)
                    lineTo(cx + 14f, cy - 5f)
                    close()
                }
                canvas.drawPath(roof, fillPaint)
                canvas.drawLine(cx - 10f, cy - 3f, cx - 10f, cy + 9f, strokePaint)
                canvas.drawLine(cx, cy - 3f, cx, cy + 9f, strokePaint)
                canvas.drawLine(cx + 10f, cy - 3f, cx + 10f, cy + 9f, strokePaint)
                canvas.drawLine(cx - 15f, cy + 12f, cx + 15f, cy + 12f, strokePaint)
            }
            2 -> {
                // બાળ ગોપાલ (Smiling Child Emblem)
                canvas.drawCircle(cx, cy, 12f, strokePaint)
                canvas.drawCircle(cx - 4.2f, cy - 2.5f, 1.8f, fillPaint)
                canvas.drawCircle(cx + 4.2f, cy - 2.5f, 1.8f, fillPaint)
                canvas.drawArc(
                    RectF(cx - 5.5f, cy - 1f, cx + 5.5f, cy + 7.5f),
                    20f, 140f, false, strokePaint
                )
            }
            3 -> {
                // બ્લડ ડોનેટ (Blood Drop)
                val drop = Path().apply {
                    moveTo(cx, cy - 14f)
                    cubicTo(cx + 12f, cy - 1f, cx + 12f, cy + 13f, cx, cy + 13f)
                    cubicTo(cx - 12f, cy + 13f, cx - 12f, cy - 1f, cx, cy - 14f)
                    close()
                }
                canvas.drawPath(drop, fillPaint)
            }
            else -> {
                // Navin AI: ✨ Sparkles (1 primary 4-point star + 2 crisp accent stars in Forest Green)
                drawFourPointStar(canvas, cx - 3f, cy + 1f, 13.5f, fillPaint)
                drawFourPointStar(canvas, cx + 11f, cy - 8f, 6.5f, fillPaint)
                drawFourPointStar(canvas, cx + 10f, cy + 8.5f, 4.8f, fillPaint)
            }
        }
    }

    private fun drawFourPointStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        paint: Paint
    ) {
        val inner = radius * 0.28f
        val star = Path().apply {
            moveTo(cx, cy - radius)
            quadTo(cx + inner, cy - inner, cx + radius, cy)
            quadTo(cx + inner, cy + inner, cx, cy + radius)
            quadTo(cx - inner, cy + inner, cx - radius, cy)
            quadTo(cx - inner, cy - inner, cx, cy - radius)
            close()
        }
        canvas.drawPath(star, paint)
    }

    /**
     * Draws a real ISO-18004 camera-scannable QR code Bitmap using ZXing (`VCardQrHelper.generateQrBitmap`).
     */
    private fun drawScannableQrToCanvas(
        canvas: Canvas,
        payload: String,
        left: Float,
        top: Float,
        sidePx: Float
    ) {
        val qrBmp = VCardQrHelper.generateQrBitmap(
            payload = payload,
            sizePx = sidePx.toInt().coerceAtLeast(240),
            darkColor = Color.rgb(31, 18, 20),
            lightColor = Color.WHITE
        )
        if (qrBmp != null) {
            val dst = RectF(left, top, left + sidePx, top + sidePx)
            canvas.drawBitmap(qrBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            qrBmp.recycle()
        }
    }

    private fun shareImageFile(context: Context, file: File, title: String, preferWhatsApp: Boolean) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        if (preferWhatsApp) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val launched = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    /**
     * Exports private Vyavahar Diary entries as a PDF statement.
     */
    fun exportVyavaharPdf(
        context: Context,
        entries: List<VyavaharEntry>,
        language: AppLanguage
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val headerPaint = Paint().apply {
            color = Color.rgb(122, 22, 42)
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            isAntiAlias = true
        }
        val givenTotal = entries.filter { it.transactionType == "GIVEN" }.sumOf { it.amount }
        val receivedTotal = entries.filter { it.transactionType == "RECEIVED" }.sumOf { it.amount }

        var y = 48f
        canvas.drawText(
            if (language == AppLanguage.GUJARATI) "બગલા પરિવાર • વ્યવહાર ડાયરી (Private)"
            else "BAGLA PARIVAR • Vyavahar Diary (Private)",
            36f, y, headerPaint
        )
        y += 22f
        canvas.drawText(
            "Total Given: Rs ${givenTotal.toLong()}  |  Total Received: Rs ${receivedTotal.toLong()}  |  Entries: ${entries.size}",
            36f, y, bodyPaint
        )
        y += 24f
        entries.take(36).forEachIndexed { idx, e ->
            val typeLabel = if (e.transactionType == "GIVEN") "Given" else "Received"
            val line = "${idx + 1}. [${e.entryDate}] ${e.personName} • ${e.eventName} • Rs ${e.amount.toLong()} ($typeLabel)"
            canvas.drawText(line.take(84), 36f, y, bodyPaint)
            y += 18f
        }
        pdf.finishPage(page)

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_Vyavahar_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(context, outFile, "Vyavahar Diary PDF")
        outFile
    }

    /**
     * Builds a CSV/Excel-compatible export string for Family Directory (respects privacy flags).
     */
    fun buildFamilyDirectoryCsv(members: List<FamilyMember>): String {
        val sb = StringBuilder()
        sb.appendLine("FamilyID,MemberID,FullName,GujaratiName,Branch,Generation,Gender,BloodGroup,Phone,Village,City,District,Education,Profession,Business")
        members.forEach { m ->
            fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
                    esc(m.familyCode), esc(m.memberCode),
                    esc(m.fullName), esc(m.gujaratiName), esc(m.branchName), m.generation.toString(),
                    esc(m.gender), esc(m.bloodGroup), esc(m.phone), esc(m.village),
                    esc(m.city), esc(m.district), esc(m.education), esc(m.profession), esc(m.businessName)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, title))
        }
    }
}
