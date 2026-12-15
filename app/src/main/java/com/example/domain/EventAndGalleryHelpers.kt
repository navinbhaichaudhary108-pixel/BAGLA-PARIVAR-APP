package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.GalleryItem
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

data class EventTypeOption(
    val code: String,
    val guLabel: String,
    val enLabel: String,
    val isCondolence: Boolean = false
)

val EVENT_TYPE_OPTIONS_GU: List<EventTypeOption> = listOf(
    EventTypeOption("WEDDING", "શુભ પ્રસંગ / લગ્ન", "Wedding / Auspicious Event"),
    EventTypeOption("GATHERING", "સ્નેહમિલન / સભા", "Family Gathering / Meeting"),
    EventTypeOption("RELIGIOUS", "ધાર્મિક પ્રસંગ", "Religious Event"),
    EventTypeOption("ANNOUNCEMENT", "મહત્વની સૂચના", "Important Announcement"),
    EventTypeOption("BESNA", "શોક સમાચાર / બેસણું", "Condolence / Besnu", isCondolence = true)
)

fun eventCategoryLabel(category: String, language: AppLanguage): String {
    val match = EVENT_TYPE_OPTIONS_GU.firstOrNull { it.code.equals(category, ignoreCase = true) }
    if (match != null) {
        return if (language == AppLanguage.GUJARATI) match.guLabel else match.enLabel
    }
    val isGu = language == AppLanguage.GUJARATI
    return when (category.uppercase(Locale.US)) {
        "BIRTHDAY" -> if (isGu) "જન્મદિવસ" else "Birthday"
        "ANNIVERSARY" -> if (isGu) "લગ્નતિથિ" else "Anniversary"
        "ENGAGEMENT" -> if (isGu) "સગાઈ" else "Engagement"
        "DEATH_ANNIVERSARY", "SHRADHANJALI" -> if (isGu) "શ્રદ્ધાંજલિ / પુણ્યતિથિ" else "Remembrance"
        "DOCUMENT" -> if (isGu) "પરિવાર દસ્તાવેજ" else "Family Document"
        else -> if (isGu) "પરિવાર પ્રસંગ" else "Family Event"
    }
}

fun isCondolenceEvent(category: String): Boolean =
    category.uppercase(Locale.US) in setOf("BESNA", "SHRADHANJALI", "DEATH_ANNIVERSARY")

/**
 * Cleanly encodes & decodes structured optional event fields (Time, Maps URL, Host Name)
 * inside FamilyEvent.description while preserving 100% Firestore rules compatibility (max 600 chars)
 * and remaining readable as plain text.
 */
data class ParsedEventDetails(
    val time: String = "",
    val mapsUrl: String = "",
    val hostName: String = "",
    val notes: String = ""
)

object EventMetadataCodec {
    private const val PREFIX_TIME = "સમય:"
    private const val PREFIX_MAPS = "નકશો:"
    private const val PREFIX_HOST = "આયોજક:"

    fun encode(
        time: String,
        mapsUrl: String,
        hostName: String,
        notes: String
    ): String {
        val lines = mutableListOf<String>()
        if (time.isNotBlank()) lines.add("$PREFIX_TIME ${time.trim().take(60)}")
        if (mapsUrl.isNotBlank()) lines.add("$PREFIX_MAPS ${mapsUrl.trim().take(200)}")
        if (hostName.isNotBlank()) lines.add("$PREFIX_HOST ${hostName.trim().take(80)}")
        if (notes.isNotBlank()) lines.add(notes.trim())
        return lines.joinToString("\n").take(600)
    }

    fun parse(rawDescription: String): ParsedEventDetails {
        if (rawDescription.isBlank()) return ParsedEventDetails()
        var time = ""
        var mapsUrl = ""
        var hostName = ""
        val remaining = mutableListOf<String>()
        rawDescription.lines().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith(PREFIX_TIME) -> time = trimmed.removePrefix(PREFIX_TIME).trim()
                trimmed.startsWith(PREFIX_MAPS) -> mapsUrl = trimmed.removePrefix(PREFIX_MAPS).trim()
                trimmed.startsWith(PREFIX_HOST) -> hostName = trimmed.removePrefix(PREFIX_HOST).trim()
                trimmed.isNotBlank() -> remaining.add(trimmed)
            }
        }
        return ParsedEventDetails(
            time = time,
            mapsUrl = mapsUrl,
            hostName = hostName,
            notes = remaining.joinToString("\n")
        )
    }
}

/**
 * Encodes & parses multi-user headcount RSVP entries stored in FamilyEvent.rsvpByUser:
 * Format: "YES:<guestCount>|<displayName>" or "MAYBE|<displayName>" or "NO|<displayName>".
 * Fully backward compatible with legacy "YES" / "NO" / "MAYBE" values.
 */
data class ParsedRsvpEntry(
    val userId: String,
    val choice: String,
    val guestCount: Int,
    val displayName: String
)

object RsvpCodec {
    fun encodeValue(choice: String, guestCount: Int, displayName: String): String {
        val safeChoice = choice.uppercase(Locale.US).takeIf { it in setOf("YES", "MAYBE", "NO") } ?: "YES"
        val cleanName = displayName.replace("|", " ").replace("\n", " ").trim().take(60)
        return when (safeChoice) {
            "YES" -> {
                val safeCount = guestCount.coerceIn(1, 25)
                if (cleanName.isNotBlank()) "YES:$safeCount|$cleanName" else "YES:$safeCount"
            }
            "MAYBE" -> if (cleanName.isNotBlank()) "MAYBE|$cleanName" else "MAYBE"
            else -> if (cleanName.isNotBlank()) "NO|$cleanName" else "NO"
        }
    }

    fun isValidEncodedValue(raw: String): Boolean {
        val base = raw.substringBefore("|").substringBefore(":").uppercase(Locale.US)
        return base in setOf("YES", "NO", "MAYBE")
    }

    fun parseEntry(userId: String, raw: String): ParsedRsvpEntry? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val pipeParts = trimmed.split("|", limit = 2)
        val headPart = pipeParts[0].trim()
        val namePart = pipeParts.getOrNull(1)?.trim().orEmpty()
        val colonParts = headPart.split(":", limit = 2)
        val choice = colonParts[0].trim().uppercase(Locale.US)
        if (choice !in setOf("YES", "NO", "MAYBE")) return null
        val count = if (choice == "YES") {
            colonParts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(1, 25) ?: 1
        } else {
            0
        }
        return ParsedRsvpEntry(
            userId = userId,
            choice = choice,
            guestCount = count,
            displayName = namePart.ifBlank { "પરિવાર સભ્ય" }
        )
    }

    fun parseAll(rsvpByUser: Map<String, String>): List<ParsedRsvpEntry> =
        rsvpByUser.entries.mapNotNull { (uid, raw) -> parseEntry(uid, raw) }

    fun recomputeTotals(rsvpByUser: Map<String, String>): Triple<Long, Long, Long> {
        var yesGuests = 0L
        var maybeCount = 0L
        var noCount = 0L
        parseAll(rsvpByUser).forEach { entry ->
            when (entry.choice) {
                "YES" -> yesGuests += entry.guestCount.toLong()
                "MAYBE" -> maybeCount += 1L
                "NO" -> noCount += 1L
            }
        }
        return Triple(yesGuests, maybeCount, noCount)
    }

    fun myChoiceAndCount(event: FamilyEvent, currentUserId: String): Pair<String, Int> {
        val entry = if (currentUserId.isNotBlank()) {
            event.rsvpByUser[currentUserId]?.let { parseEntry(currentUserId, it) }
        } else null
        if (entry != null) return entry.choice to entry.guestCount
        val fallbackChoice = event.myRsvp.uppercase(Locale.US)
        return fallbackChoice to if (fallbackChoice == "YES") 1 else 0
    }
}

/**
 * Date countdown & upcoming vs completed partitioning for FamilyEvent.
 */
object EventCountdownHelper {
    private val GU_DIGITS = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')

    fun toGujaratiDigits(value: Int): String =
        value.toString().map { ch ->
            if (ch in '0'..'9') GU_DIGITS[ch - '0'] else ch
        }.joinToString("")

    fun daysUntilEvent(dateStr: String): Int? {
        val parts = dateStr.trim().split("-", "/")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year !in 1900..2200 || month !in 1..12 || day !in 1..31) return null

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = target.timeInMillis - today.timeInMillis
        return (diffMs / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun isCompleted(dateStr: String): Boolean {
        val days = daysUntilEvent(dateStr) ?: return false
        return days < 0
    }

    fun countdownBadgeText(dateStr: String, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val days = daysUntilEvent(dateStr) ?: return dateStr
        return when {
            days < 0 -> if (isGu) "✓ પૂર્ણ થયેલ" else "✓ Completed"
            days == 0 -> if (isGu) "🎉 આજે પ્રસંગ છે" else "🎉 Today!"
            days == 1 -> if (isGu) "⏳ આવતીકાલે" else "⏳ Tomorrow"
            else -> if (isGu) "⏳ ${toGujaratiDigits(days)} દિવસ બાકી" else "⏳ $days days left"
        }
    }

    fun formatReadableDate(dateStr: String, language: AppLanguage): String {
        val parts = dateStr.trim().split("-", "/")
        if (parts.size != 3) return dateStr
        val y = parts[0].toIntOrNull() ?: return dateStr
        val m = parts[1].toIntOrNull() ?: return dateStr
        val d = parts[2].toIntOrNull() ?: return dateStr
        if (m !in 1..12) return dateStr
        val guMonths = listOf(
            "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
            "જુલાઈ", "ઓગસ્ટ", "સપ્ટેમ્બર", "ઓક્ટોબર", "નવેમ્બર", "ડિસેમ્બર"
        )
        val enMonths = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        return if (language == AppLanguage.GUJARATI) {
            "${toGujaratiDigits(d)} ${guMonths[m - 1]} ${toGujaratiDigits(y)}"
        } else {
            "$d ${enMonths[m - 1]} $y"
        }
    }
}

/**
 * Cleanly encodes & decodes uploader name and synced ❤️ likes inside GalleryItem.notes (max 300 chars)
 * so it works out-of-the-box with existing Firestore gallery_items security rules.
 */
data class ParsedGalleryMeta(
    val uploaderName: String = "",
    val likeCount: Int = 0,
    val likedByKeys: Set<String> = emptySet(),
    val captionNotes: String = ""
)

object GalleryMetadataCodec {
    private const val PREFIX_UPLOADER = "અપલોડ:"
    private const val PREFIX_LIKES = "LIKES:"

    fun encode(
        uploaderName: String,
        likeCount: Int,
        likedByKeys: Set<String>,
        captionNotes: String
    ): String {
        val lines = mutableListOf<String>()
        if (uploaderName.isNotBlank()) {
            lines.add("$PREFIX_UPLOADER ${uploaderName.trim().take(48)}")
        }
        val compactKeys = likedByKeys
            .map { it.take(10) }
            .filter { it.isNotBlank() }
            .take(12)
            .joinToString(",")
        val safeCount = maxOf(likeCount, likedByKeys.size).coerceAtLeast(0)
        if (safeCount > 0 || compactKeys.isNotBlank()) {
            lines.add("$PREFIX_LIKES$safeCount|$compactKeys")
        }
        if (captionNotes.isNotBlank()) {
            lines.add(captionNotes.trim())
        }
        return lines.joinToString("\n").take(300)
    }

    fun parse(rawNotes: String): ParsedGalleryMeta {
        if (rawNotes.isBlank()) return ParsedGalleryMeta()
        var uploader = ""
        var likeCount = 0
        val likedBy = linkedSetOf<String>()
        val remaining = mutableListOf<String>()
        rawNotes.lines().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith(PREFIX_UPLOADER) -> {
                    uploader = trimmed.removePrefix(PREFIX_UPLOADER).trim()
                }
                trimmed.startsWith(PREFIX_LIKES) -> {
                    val payload = trimmed.removePrefix(PREFIX_LIKES)
                    val parts = payload.split("|", limit = 2)
                    likeCount = parts[0].trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val keys = parts.getOrNull(1).orEmpty()
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    likedBy.addAll(keys)
                    if (likeCount < likedBy.size) likeCount = likedBy.size
                }
                trimmed.isNotBlank() -> remaining.add(trimmed)
            }
        }
        return ParsedGalleryMeta(
            uploaderName = uploader,
            likeCount = likeCount,
            likedByKeys = likedBy,
            captionNotes = remaining.joinToString("\n")
        )
    }

    fun toggleLike(item: GalleryItem, userKey: String): GalleryItem {
        val parsed = parse(item.notes)
        val shortKey = userKey.ifBlank { "member" }.take(10)
        val mutableKeys = parsed.likedByKeys.toMutableSet()
        val newCount = if (shortKey in mutableKeys) {
            mutableKeys.remove(shortKey)
            (parsed.likeCount - 1).coerceAtLeast(0)
        } else {
            mutableKeys.add(shortKey)
            parsed.likeCount + 1
        }
        return item.copy(
            notes = encode(
                uploaderName = parsed.uploaderName,
                likeCount = newCount,
                likedByKeys = mutableKeys,
                captionNotes = parsed.captionNotes
            )
        )
    }
}

/**
 * Generates festive branded BAGLA PARIVAR Gujarati Digital Invitation Cards (1080x1440 PNG)
 * and provides zero-permission MediaStore download + WhatsApp/System image sharing.
 */
object DigitalInvitationGenerator {

    fun renderInvitationBitmap(
        event: FamilyEvent,
        language: AppLanguage,
        defaultHostName: String = ""
    ): Bitmap {
        val isGu = language == AppLanguage.GUJARATI
        val parsed = EventMetadataCodec.parse(event.description)
        val isCondolence = isCondolenceEvent(event.category)

        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val primaryColor = if (isCondolence) Color.rgb(55, 65, 81) else Color.rgb(114, 16, 34)
        val deepPrimary = if (isCondolence) Color.rgb(31, 41, 55) else Color.rgb(74, 10, 22)
        val accentGold = if (isCondolence) Color.rgb(156, 163, 175) else Color.rgb(212, 175, 55)
        val creamBgTop = if (isCondolence) Color.rgb(249, 250, 251) else Color.rgb(255, 250, 240)
        val creamBgBot = if (isCondolence) Color.rgb(241, 245, 249) else Color.rgb(254, 243, 224)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), creamBgTop, creamBgBot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer royal border frame
        val outerFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 22f
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 42f, 42f, outerFrame)

        val innerGoldFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentGold
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 30f, 30f, innerGoldFrame)

        // Top ceremonial banner arch
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 56f, width.toFloat(), 320f, deepPrimary, primaryColor, Shader.TileMode.CLAMP)
        }
        val bannerPath = Path().apply {
            addRoundRect(
                RectF(58f, 58f, width - 58f, 330f),
                floatArrayOf(28f, 28f, 28f, 28f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(bannerPath, bannerPaint)

        // Decorative scalloped gold toran beneath banner
        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentGold }
        canvas.drawRect(58f, 326f, width - 58f, 338f, goldFill)
        if (!isCondolence) {
            val scallopCount = 12
            val startX = 76f
            val span = (width - 152f) / scallopCount
            for (i in 0 until scallopCount) {
                val cx = startX + span * i + span / 2f
                canvas.drawCircle(cx, 344f, 16f, goldFill)
                canvas.drawCircle(cx, 344f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor })
            }
        }

        // Invocation & Brand Header
        val invocationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 230, 138)
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val invocationText = if (isCondolence) {
            if (isGu) "॥ ૐ શાંતિ ॥" else "|| OM SHANTI ||"
        } else {
            if (isGu) "॥ શ્રી ગણેશાય નમઃ ॥" else "|| SHREE GANESHAYA NAMAH ||"
        }
        canvas.drawText(invocationText, width / 2f, 132f, invocationPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BAGLA PARIVAR • બગલા પરિવાર", width / 2f, 212f, brandPaint)

        val subtitleBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 243, 199)
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        val bannerSubtitle = if (isCondolence) {
            if (isGu) "શોક સંદેશ અને બેસણું સૂચના" else "Condolence & Prayer Meet Notice"
        } else {
            if (isGu) "સ્નેહભર્યું ડિજિટલ આમંત્રણ પત્રિકા" else "Official Family Digital Invitation"
        }
        canvas.drawText(bannerSubtitle, width / 2f, 274f, subtitleBannerPaint)

        // Category Pill
        val catLabel = eventCategoryLabel(event.category, language)
        val catPillRect = RectF(width / 2f - 260f, 392f, width / 2f + 260f, 464f)
        canvas.drawRoundRect(
            catPillRect,
            36f,
            36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(32, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)) }
        )
        canvas.drawRoundRect(
            catPillRect,
            36f,
            36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentGold
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        val catTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(catLabel, width / 2f, 439f, catTextPaint)

        // Event Title (wrapped nicely up to 3 lines)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deepPrimary
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val titleLines = wrapText(event.displayTitle(language), titlePaint, width - 190f, maxLines = 3)
        var y = 556f
        titleLines.forEach { line ->
            canvas.drawText(line, width / 2f, y, titlePaint)
            y += 74f
        }

        // Ornamental divider
        y += 14f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentGold
            strokeWidth = 4f
        }
        canvas.drawLine(220f, y, width - 220f, y, divPaint)
        canvas.drawCircle(width / 2f, y, 10f, goldFill)
        y += 64f

        // Structured Detail Card
        val detailBoxTop = y
        val detailBoxBottom = (detailBoxTop + 420f).coerceAtMost(height - 270f)
        val detailRect = RectF(108f, detailBoxTop, width - 108f, detailBoxBottom)
        canvas.drawRoundRect(
            detailRect,
            28f,
            28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )
        canvas.drawRoundRect(
            detailRect,
            28f,
            28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentGold
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 90, 95)
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(31, 20, 22)
            textSize = 35f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var rowY = detailBoxTop + 62f
        fun drawDetailRow(iconPrefix: String, label: String, value: String) {
            if (value.isBlank() || rowY > detailBoxBottom - 26f) return
            canvas.drawText("$iconPrefix $label", 148f, rowY, lblPaint)
            val wrapped = wrapText(value, valPaint, width - 310f, maxLines = 2)
            rowY += 44f
            wrapped.forEach { wLine ->
                if (rowY <= detailBoxBottom - 16f) {
                    canvas.drawText(wLine, 148f, rowY, valPaint)
                    rowY += 42f
                }
            }
            rowY += 16f
        }

        val readableDate = EventCountdownHelper.formatReadableDate(event.eventDate, language)
        val dateWithTime = buildString {
            append(readableDate)
            if (parsed.time.isNotBlank()) append("  •  ${parsed.time}")
        }
        drawDetailRow(
            "📅",
            if (isGu) "તારીખ અને સમય" else "Date & Time",
            dateWithTime
        )
        drawDetailRow(
            "📍",
            if (isGu) "સ્થળ" else "Venue",
            event.location.ifBlank { if (isGu) "બગલા પરિવાર નિવાસસ્થાન" else "Bagla Parivar Venue" }
        )
        val effectiveHost = parsed.hostName.ifBlank { defaultHostName }.ifBlank {
            if (isGu) "સમસ્ત બગલા પરિવાર" else "Bagla Parivar"
        }
        drawDetailRow(
            "🙏",
            if (isGu) "નિમંત્રક / આયોજક" else "Host / Organizer",
            effectiveHost
        )

        // Notes snippet if space permits
        if (parsed.notes.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(75, 55, 58)
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
            val noteLines = wrapText(parsed.notes, notePaint, width - 210f, maxLines = 2)
            var ny = detailBoxBottom + 56f
            noteLines.forEach { nl ->
                if (ny < height - 165f) {
                    canvas.drawText(nl, width / 2f, ny, notePaint)
                    ny += 38f
                }
            }
        }

        // Bottom warm invitation footer
        val footerPill = RectF(108f, height - 156f, width - 108f, height - 84f)
        canvas.drawRoundRect(
            footerPill,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor }
        )
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val footerMsg = if (isCondolence) {
            if (isGu) "પ્રભુ દિવંગત આત્માને શાંતિ અર્પે એ જ પ્રાર્થના." else "May the departed soul rest in eternal peace."
        } else {
            if (isGu) "આપ સપરિવાર સહ પધારશો એવી ભાવભરી વિનંતી છે." else "Warmly inviting you and your family to grace the occasion."
        }
        canvas.drawText(footerMsg, width / 2f, footerPill.centerY() + 10f, footerPaint)

        return bitmap
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current)
        }
        return lines.take(maxLines)
    }

    /**
     * Saves a Bitmap to Pictures/BaglaParivar using zero-permission MediaStore on Android 10+.
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileBaseName: String): Result<String> = runCatching {
        val safeName = fileBaseName.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(40).ifBlank { "BaglaParivar" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BaglaParivar")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { os ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
            } ?: throw IllegalStateException("Could not open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            fileName
        } else {
            val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(outDir, fileName)
            FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            outFile.absolutePath
        }
    }

    fun shareInvitationBitmap(
        context: Context,
        bitmap: Bitmap,
        caption: String,
        preferWhatsApp: Boolean
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_Invite_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        shareImageFile(context, outFile, caption, preferWhatsApp)
        outFile
    }

    fun savePhotoUriToGallery(context: Context, uriString: String, title: String): Result<String> = runCatching {
        val bitmap = ContactAndExportHelpers.decodeSafeImageBitmap(
            context = context,
            rawUri = uriString,
            allowRemoteHttps = true
        ) ?: throw IllegalStateException("Unable to read image")
        try {
            saveBitmapToGallery(context, bitmap, "BaglaGallery_${title.take(18)}").getOrThrow()
        } finally {
            bitmap.recycle()
        }
    }

    fun sharePhotoUri(
        context: Context,
        uriString: String,
        caption: String,
        preferWhatsApp: Boolean
    ): Result<Unit> = runCatching {
        val bitmap = ContactAndExportHelpers.decodeSafeImageBitmap(
            context = context,
            rawUri = uriString,
            allowRemoteHttps = true
        )
        if (bitmap != null) {
            try {
                val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(outDir, "BaglaParivar_Photo_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                }
                shareImageFile(context, outFile, caption, preferWhatsApp)
            } finally {
                bitmap.recycle()
            }
        } else {
            val safeLink = ContactAndExportHelpers.sanitizeExternalWebUrl(uriString).orEmpty()
            val body = if (safeLink.isNotBlank()) "$caption\n$safeLink" else caption
            ContactAndExportHelpers.shareText(context, caption, body)
        }
    }

    private fun shareImageFile(context: Context, file: File, caption: String, preferWhatsApp: Boolean) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (preferWhatsApp) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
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
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, caption))
        }
    }
}
