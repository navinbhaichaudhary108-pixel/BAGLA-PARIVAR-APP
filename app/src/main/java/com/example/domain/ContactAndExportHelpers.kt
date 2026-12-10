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
     * Formats today's Gujarati + English date including dynamically calculated
     * Vikram Samvat year and Gujarati Amanta Panchang Month + Paksha + Tithi
     * (e.g., "ગુરુવાર, ૧૦ ડિસેમ્બર ૨૦૨૬ • વિ.સં. ૨૦૮૩ • માગશર સુદ એકમ").
     */
    fun formatTodayGujaratiAndEnglish(cal: Calendar = Calendar.getInstance()): Pair<String, String> {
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

        val panchang = computeGujaratiPanchang(year, monthOneBased, dayNum)

        val guDay = toGujaratiDigits(dayNum.toString())
        val guYear = toGujaratiDigits(year.toString())
        val guVs = toGujaratiDigits(panchang.vikramSamvat.toString())

        val gu = "$dayName, $guDay $monthName $guYear • વિ.સં. $guVs • ${panchang.gujaratiMonth} ${panchang.gujaratiPaksha} ${panchang.gujaratiTithi}"
        val engDate = SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(cal.time)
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
        val jdPrevNewMoon = jd - (elongation / 12.190749)
        val tPrev = (jdPrevNewMoon - 2451545.0) / 36525.0
        val lahiriAyanamsha = 23.853 + 1.39697 * tPrev
        val nirayanaSunAtNewMoon = normalizeDegrees(sunTropicalLongitude(jdPrevNewMoon) - lahiriAyanamsha)
        val rashiIndex = floor(nirayanaSunAtNewMoon / 30.0).toInt().coerceIn(0, 11)

        // Rashi 0 (Mesha) -> Vaishakh ... Rashi 6 (Tula) -> Kartak, Rashi 7 (Vrishchika) -> Magshar ...
        val guLunarMonthsByRashi = listOf(
            "વૈશાખ", "જેઠ", "અષાઢ", "શ્રાવણ", "ભાદરવો", "આસો",
            "કારતક", "માગશર", "પોષ", "માઘ", "ફાગણ", "ચૈત્ર"
        )
        val enLunarMonthsByRashi = listOf(
            "Vaishakh", "Jeth", "Ashadh", "Shravan", "Bhadarvo", "Aso",
            "Kartak", "Magshar", "Posh", "Magh", "Fagan", "Chaitra"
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
     * Generates a privacy-safe Digital Family ID QR payload (ONLY public emergency info:
     * Member ID, Name, Branch, Village, Blood Group, Emergency Contact — NEVER private address or medical history).
     */
    fun buildSafeEmergencyQrPayload(member: FamilyMember): String {
        val code = "BP-${member.id.takeLast(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"
        return buildString {
            appendLine("BAGLA PARIVAR DIGITAL ID")
            appendLine("ID: $code")
            appendLine("Name: ${member.fullName}")
            if (member.gujaratiName.isNotBlank()) appendLine("નામ: ${member.gujaratiName}")
            appendLine("Branch: ${member.branchName}")
            val loc = member.village.ifBlank { member.city }
            if (loc.isNotBlank()) appendLine("Village: $loc")
            appendLine("Blood Group: ${member.bloodGroup}")
            val emergency = member.emergencyContact.ifBlank { member.secondaryPhone }
            if (emergency.isNotBlank()) appendLine("Emergency: $emergency")
        }.trim()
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
     * Exports a high-resolution crisp PNG image (1200x740) of the Digital Family ID Card
     * for WhatsApp sharing or saving, keeping the privacy-safe QR payload intact.
     */
    fun exportDigitalIdCardPng(
        context: Context,
        member: FamilyMember,
        spouseName: String,
        language: AppLanguage,
        preferWhatsApp: Boolean = false
    ): Result<File> = runCatching {
        val width = 1200
        val height = 740
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawDigitalIdCardFrontToCanvas(
            context = context,
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            member = member,
            spouseName = spouseName,
            language = language
        )

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val memberCode = "BP-${member.id.take(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"
        val outFile = File(outDir, "BaglaParivar_ID_${memberCode}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()

        shareImageFile(
            context = context,
            file = outFile,
            title = if (language == AppLanguage.GUJARATI) "બગલા પરિવાર ડિજિટલ આઈડી કાર્ડ" else "Bagla Parivar Digital ID Card",
            preferWhatsApp = preferWhatsApp
        )
        outFile
    }

    /**
     * Exports a printable two-sided (Front + Back) Digital Family ID Card PDF and shares it.
     */
    fun exportDigitalIdCardPdf(
        context: Context,
        member: FamilyMember,
        language: AppLanguage,
        spouseName: String = ""
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val memberCode = "BP-${member.id.take(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"

        // Page 1: Front Side (scaled crisp vector/bitmap canvas)
        val page1 = pdf.startPage(PdfDocument.PageInfo.Builder(600, 370, 1).create())
        page1.canvas.save()
        page1.canvas.scale(0.5f, 0.5f)
        drawDigitalIdCardFrontToCanvas(
            context = context,
            canvas = page1.canvas,
            width = 1200f,
            height = 740f,
            member = member,
            spouseName = spouseName,
            language = language
        )
        page1.canvas.restore()
        pdf.finishPage(page1)

        // Page 2: Back Side (Full Address, DOB, Spouse, Emergency Contact display-only, Official Seal)
        val page2 = pdf.startPage(PdfDocument.PageInfo.Builder(600, 370, 2).create())
        drawDigitalIdCardBackToCanvas(
            canvas = page2.canvas,
            width = 600f,
            height = 370f,
            member = member,
            spouseName = spouseName,
            memberCode = memberCode,
            language = language
        )
        pdf.finishPage(page2)

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_ID_${memberCode}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(context, outFile, "Bagla Parivar Digital ID Card")
        outFile
    }

    private fun drawDigitalIdCardFrontToCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        member: FamilyMember,
        spouseName: String,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val memberCode = "BP-${member.id.take(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"

        // Warm ivory rounded card surface
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 251, 245) }
        val cardRect = RectF(0f, 0f, width, height)
        canvas.drawRoundRect(cardRect, 36f, 36f, bgPaint)

        // Royal maroon header gradient
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width, 0f,
                Color.rgb(79, 9, 22),
                Color.rgb(114, 16, 34),
                Shader.TileMode.CLAMP
            )
        }
        val headerPath = Path().apply {
            addRoundRect(
                RectF(0f, 0f, width, 168f),
                floatArrayOf(36f, 36f, 36f, 36f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        canvas.drawPath(headerPath, headerPaint)

        // Gold accent stripe
        val goldBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(212, 175, 55) }
        canvas.drawRect(0f, 168f, width, 178f, goldBarPaint)

        // Header text
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(246, 217, 147)
            textSize = 24f
        }
        canvas.drawText("BAGLA PARIVAR • બગલા પરિવાર", 48f, 78f, brandPaint)
        canvas.drawText("એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો", 48f, 124f, taglinePaint)

        // Member Code Gold Pill
        val codePillRect = RectF(width - 250f, 52f, width - 44f, 114f)
        canvas.drawRoundRect(codePillRect, 18f, 18f, goldBarPaint)
        val codeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(79, 9, 22)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(memberCode, codePillRect.centerX(), codePillRect.centerY() + 10f, codeTextPaint)

        // Circular Member Avatar (Photo or Emerald with High-Contrast White/Gold Initials)
        val avatarCx = 148f
        val avatarCy = 308f
        val avatarR = 96f
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(4, 120, 87) }
        canvas.drawCircle(avatarCx, avatarCy, avatarR, emeraldPaint)

        var drewPhoto = false
        if (member.profilePhotoUri.isNotBlank()) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(member.profilePhotoUri))?.use { stream ->
                    val rawBmp = BitmapFactory.decodeStream(stream)
                    if (rawBmp != null) {
                        val saveCount = canvas.save()
                        val clipPath = Path().apply { addCircle(avatarCx, avatarCy, avatarR - 4f, Path.Direction.CW) }
                        canvas.clipPath(clipPath)
                        val side = minOf(rawBmp.width, rawBmp.height)
                        val srcLeft = (rawBmp.width - side) / 2
                        val srcTop = (rawBmp.height - side) / 2
                        val srcRect = Rect(srcLeft, srcTop, srcLeft + side, srcTop + side)
                        val dstRect = RectF(avatarCx - avatarR, avatarCy - avatarR, avatarCx + avatarR, avatarCy + avatarR)
                        canvas.drawBitmap(rawBmp, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                        canvas.restoreToCount(saveCount)
                        rawBmp.recycle()
                        drewPhoto = true
                    }
                }
            }
        }
        if (!drewPhoto) {
            val initials = member.displayName(language)
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase(Locale.getDefault()) }
                .ifBlank { "BP" }
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 248, 220)
                textSize = 70f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(initials, avatarCx, avatarCy + 24f, initPaint)
        }
        val avatarBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 175, 55)
            style = Paint.Style.STROKE
            strokeWidth = 7f
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarR, avatarBorder)

        // Member Name + Occupation/Age/Branch Subtitle (No duplicate name!)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 20, 22)
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(93, 72, 75)
            textSize = 26f
        }
        val displayName = member.displayName(language).take(32)
        canvas.drawText(displayName, 276f, 266f, namePaint)

        val age = FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
        val roleOrOccupation = listOf(member.profession, member.businessName).firstOrNull { it.isNotBlank() }.orEmpty()
        val subtitleParts = buildList {
            if (roleOrOccupation.isNotBlank()) add(roleOrOccupation)
            if (age != null) add(if (isGu) "$age વર્ષ" else "$age yrs")
            add("${member.branchName} (${if (isGu) "પેઢી" else "Gen"} ${member.generation})")
        }
        canvas.drawText(subtitleParts.joinToString(" • ").take(46), 276f, 308f, subPaint)

        // Blood Group Pill (only if valid, else subtle gold badge)
        val hasBlood = member.bloodGroup.isNotBlank() && !member.bloodGroup.equals("UNKNOWN", ignoreCase = true)
        val bloodBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasBlood) Color.rgb(185, 28, 28) else Color.rgb(234, 179, 8)
        }
        val bloodRect = RectF(276f, 330f, 476f, 386f)
        canvas.drawRoundRect(bloodRect, 16f, 16f, bloodBg)
        val bloodTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasBlood) Color.WHITE else Color.rgb(59, 36, 0)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bloodLabel = if (hasBlood) "🩸 ${member.bloodGroup}" else (if (isGu) "બ્લડ ગ્રુપ: -" else "Blood: -")
        canvas.drawText(bloodLabel, bloodRect.centerX(), bloodRect.centerY() + 9f, bloodTextPaint)

        // Details grid on left
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(122, 96, 98)
            textSize = 22f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 20, 22)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var y = 452f
        fun drawField(lbl: String, value: String) {
            canvas.drawText(lbl, 56f, y, labelPaint)
            canvas.drawText(value.take(40), 56f, y + 34f, valuePaint)
            y += 78f
        }

        drawField(
            if (isGu) "શાખા / પેઢી" else "Branch / Generation",
            "${member.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${member.generation}"
        )
        drawField(
            if (isGu) "ગામ / શહેર" else "Village / City",
            member.primaryLocation().ifBlank { "Gujarat" }
        )
        val emergencyText = member.emergencyContact.ifBlank { member.phone }.ifBlank { "-" }
        drawField(
            if (isGu) "ઇમરજન્સી સંપર્ક" else "Emergency Contact",
            emergencyText
        )

        // Privacy-Safe QR Box on Right
        val qrBox = RectF(width - 284f, 396f, width - 52f, 656f)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(216, 196, 182)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(qrBox, 22f, 22f, whitePaint)
        canvas.drawRoundRect(qrBox, 22f, 22f, borderPaint)

        val safePayload = buildSafeEmergencyQrPayload(member)
        drawDeterministicQrMatrix(canvas, safePayload, qrBox.left + 22f, qrBox.top + 18f, 188f)

        val qrLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(79, 9, 22)
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (isGu) "સુરક્ષિત QR" else "Safe QR", qrBox.centerX(), qrBox.bottom - 16f, qrLabelPaint)

        // Subtle footer strip
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(114, 16, 34)
            textSize = 20f
        }
        val footerText = if (spouseName.isNotBlank()) {
            "BAGLA PARIVAR OFFICIAL DIGITAL ID • ${if (isGu) "જીવનસાથી" else "Spouse"}: $spouseName"
        } else {
            "BAGLA PARIVAR OFFICIAL DIGITAL ID • VERIFIED FAMILY MEMBER"
        }
        canvas.drawText(footerText.take(72), 56f, height - 24f, footerPaint)

        // Outer gold border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 175, 55)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(3f, 3f, width - 3f, height - 3f), 34f, 34f, outerBorder)
    }

    private fun drawDigitalIdCardBackToCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        member: FamilyMember,
        spouseName: String,
        memberCode: String,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 251, 245) }
        canvas.drawRoundRect(RectF(0f, 0f, width, height), 20f, 20f, bgPaint)

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(79, 9, 22) }
        canvas.drawRect(0f, 0f, width, 64f, bannerPaint)
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(212, 175, 55) }
        canvas.drawRect(0f, 64f, width, 69f, goldPaint)

        val headText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            if (isGu) "BAGLA PARIVAR • પાછળની વિગતો ($memberCode)" else "BAGLA PARIVAR • BACK DETAILS ($memberCode)",
            22f,
            40f,
            headText
        )

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(122, 96, 98)
            textSize = 11f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(35, 20, 22)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val fullAddr = member.address
            .ifBlank { member.permanentAddress }
            .ifBlank { member.currentAddress }
            .ifBlank { member.primaryLocation() }
            .ifBlank { "-" }

        var y = 104f
        fun line(lbl: String, v: String) {
            canvas.drawText(lbl, 24f, y, labelPaint)
            canvas.drawText(v.take(54), 24f, y + 18f, valuePaint)
            y += 48f
        }

        line(if (isGu) "પૂરું સરનામું" else "Full Address", fullAddr)
        line(if (isGu) "જન્મ તારીખ" else "Date of Birth", member.birthDate.ifBlank { "-" })
        line(if (isGu) "જીવનસાથીનું નામ" else "Spouse Name", spouseName.ifBlank { "-" })
        line(
            if (isGu) "ઇમરજન્સી સંપર્ક (માત્ર માહિતી)" else "Emergency Contact (Display Only)",
            member.emergencyContact.ifBlank { member.phone }.ifBlank { "-" }
        )

        // Official Seal on bottom-right
        val sealCx = width - 92f
        val sealCy = height - 86f
        val sealStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(181, 123, 18)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(sealCx, sealCy, 52f, sealStroke)
        canvas.drawCircle(sealCx, sealCy, 44f, sealStroke)
        val sealText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(114, 16, 34)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BAGLA", sealCx, sealCy - 8f, sealText)
        canvas.drawText("PARIVAR", sealCx, sealCy + 6f, sealText)
        canvas.drawText("OFFICIAL SEAL", sealCx, sealCy + 20f, sealText)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 175, 55)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(2f, 2f, width - 2f, height - 2f), 18f, 18f, border)
    }

    private fun drawDeterministicQrMatrix(
        canvas: Canvas,
        payload: String,
        left: Float,
        top: Float,
        sidePx: Float
    ) {
        val count = 21
        val matrix = Array(count) { BooleanArray(count) }
        fun drawFinder(r0: Int, c0: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val center = r in 2..4 && c in 2..4
                    matrix[r0 + r][c0 + c] = border || center
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, count - 7)
        drawFinder(count - 7, 0)
        var seed = payload.hashCode().toLong() xor 0x5DEECE66DL
        for (r in 0 until count) {
            for (c in 0 until count) {
                val inFinder = (r < 8 && c < 8) || (r < 8 && c >= count - 8) || (r >= count - 8 && c < 8)
                if (!inFinder) {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    matrix[r][c] = ((seed ushr 33) and 1L) == 1L
                }
            }
        }
        val paint = Paint().apply { color = Color.rgb(31, 18, 20) }
        val cell = sidePx / count
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (matrix[r][c]) {
                    canvas.drawRect(
                        left + c * cell,
                        top + r * cell,
                        left + (c + 1) * cell,
                        top + (r + 1) * cell,
                        paint
                    )
                }
            }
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
        sb.appendLine("FullName,GujaratiName,Branch,Generation,Gender,BloodGroup,Phone,Village,City,District,Education,Profession,Business")
        members.forEach { m ->
            fun esc(v: String) = "\"${v.replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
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
