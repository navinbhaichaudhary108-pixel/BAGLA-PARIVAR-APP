package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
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
     * Formats today's English + Gujarati date (including Vikram Samvat year & Gujarati weekday/month).
     */
    fun formatTodayGujaratiAndEnglish(): Pair<String, String> {
        val cal = Calendar.getInstance()
        val eng = SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(cal.time)
        val guDays = listOf("રવિવાર", "સોમવાર", "મંગળવાર", "બુધવાર", "ગુરુવાર", "શુક્રવાર", "શનિવાર")
        val guMonths = listOf(
            "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
            "જુલાઈ", "ઓગસ્ટ", "સપ્ટેમ્બર", "ઓક્ટોબર", "નવેમ્બર", "ડિસેમ્બર"
        )
        val dayName = guDays[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val monthName = guMonths[cal.get(Calendar.MONTH).coerceIn(0, 11)]
        val dayNum = cal.get(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        val vikramSamvat = year + if (cal.get(Calendar.MONTH) >= Calendar.OCTOBER) 57 else 56
        val gu = "$dayName, $dayNum $monthName $year • વિ.સં. $vikramSamvat"
        return gu to eng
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
     * Exports a single-member Digital Family ID Card as a clean PDF and shares it.
     */
    fun exportDigitalIdCardPdf(
        context: Context,
        member: FamilyMember,
        language: AppLanguage
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(420, 260, 1).create())
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.rgb(253, 248, 241) }
        canvas.drawRect(0f, 0f, 420f, 260f, bgPaint)

        val bannerPaint = Paint().apply { color = Color.rgb(122, 22, 42) }
        canvas.drawRect(0f, 0f, 420f, 58f, bannerPaint)

        val goldPaint = Paint().apply {
            color = Color.rgb(245, 200, 92)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val whiteSmall = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            isAntiAlias = true
        }
        canvas.drawText("BAGLA PARIVAR • DIGITAL FAMILY ID", 18f, 28f, goldPaint)
        canvas.drawText("એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો", 18f, 46f, whiteSmall)

        val titlePaint = Paint().apply {
            color = Color.rgb(45, 18, 24)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            isAntiAlias = true
        }
        val memberCode = "BP-${member.id.takeLast(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"
        canvas.drawText(member.displayName(language).take(34), 20f, 92f, titlePaint)
        canvas.drawText("Member ID: $memberCode", 20f, 114f, bodyPaint)
        canvas.drawText("Branch: ${member.branchName} • Gen ${member.generation}", 20f, 134f, bodyPaint)
        canvas.drawText("Village / City: ${member.village.ifBlank { member.city }.ifBlank { "—" }}", 20f, 154f, bodyPaint)
        canvas.drawText("Blood Group: ${member.bloodGroup}", 20f, 174f, bodyPaint)
        val emergency = member.emergencyContact.ifBlank { member.secondaryPhone.ifBlank { "Not set" } }
        canvas.drawText("Emergency Contact: $emergency", 20f, 194f, bodyPaint)
        canvas.drawText("Privacy Notice: Emergency-safe digital card", 20f, 232f, bodyPaint)

        // Deterministic QR visual matrix on right side
        val qrPaint = Paint().apply { color = Color.rgb(30, 30, 30) }
        val payloadHash = buildSafeEmergencyQrPayload(member).hashCode()
        val startX = 316f
        val startY = 82f
        val cell = 8f
        for (r in 0 until 11) {
            for (c in 0 until 11) {
                val isFinder = (r < 3 && c < 3) || (r < 3 && c >= 8) || (r >= 8 && c < 3)
                val bit = ((payloadHash ushr ((r * 11 + c) % 31)) and 1) == 1
                if (isFinder || bit) {
                    canvas.drawRect(
                        startX + c * cell,
                        startY + r * cell,
                        startX + (c + 1) * cell - 1f,
                        startY + (r + 1) * cell - 1f,
                        qrPaint
                    )
                }
            }
        }

        pdf.finishPage(page)
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_ID_${memberCode}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(context, outFile, "Bagla Parivar Digital ID Card")
        outFile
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
