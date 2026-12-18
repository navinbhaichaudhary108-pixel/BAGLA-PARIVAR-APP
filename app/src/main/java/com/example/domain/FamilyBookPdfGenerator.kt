package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FamilyBookMetadata(
    val kuldeviName: String = "",
    val ancestralVillage: String = "",
    val filterLabel: String = ""
)

/**
 * Generates a rich, structured, multi-section printable Gujarati/English PDF Family Directory Book:
 * - Page 1: Royal "BAGLA PARIVAR" Cover Page with Kuldevi, Ancestral Village, Total Members & Print Date
 * - Middle Pages: Branch-wise & Generation-wise Member Directory (Name, Father/Spouse, Mobile, Blood Group, Village, Occupation)
 * - Back Page(s): Emergency Blood Donor Directory grouped by Blood Group
 */
object FamilyBookPdfGenerator {

    private const val PAGE_W = 595 // A4 width in PostScript points
    private const val PAGE_H = 842 // A4 height in PostScript points
    private val MAROON = Color.rgb(114, 16, 34)
    private val DEEP_MAROON = Color.rgb(74, 10, 22)
    private val GOLD = Color.rgb(212, 175, 55)
    private val IVORY = Color.rgb(255, 250, 241)
    private val TINT_ROW = Color.rgb(249, 244, 240)
    private val INK = Color.rgb(32, 22, 24)
    private val MUTED = Color.rgb(100, 82, 86)
    private val BLOOD_RED = Color.rgb(185, 28, 28)

    private val ALL_BLOOD_GROUPS = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")

    fun exportRichFamilyBookPdf(
        context: Context,
        members: List<FamilyMember>,
        allMembersForRelatives: List<FamilyMember>,
        metadata: FamilyBookMetadata,
        language: AppLanguage,
        preferWhatsApp: Boolean = false
    ): Result<File> = runCatching {
        val isGu = language == AppLanguage.GUJARATI
        val memberById = allMembersForRelatives.associateBy { it.id }
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val printDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        val pdf = PdfDocument()
        var pageNum = 1

        // 1. COVER PAGE
        val coverPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        drawCoverPage(
            canvas = coverPage.canvas,
            members = normalized,
            metadata = metadata,
            printDate = printDate,
            isGu = isGu
        )
        pdf.finishPage(coverPage)

        // Shared paints for directory pages
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MAROON }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val branchBannerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 238, 224) }
        val branchTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DEEP_MAROON
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val genLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(154, 96, 12)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = INK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 9.2f
        }
        val bloodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BLOOD_RED
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TINT_ROW }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(228, 218, 212)
            strokeWidth = 0.8f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }

        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f

        fun finishCurrentPage() {
            val c = canvas ?: return
            val p = page ?: return
            c.drawLine(32f, PAGE_H - 36f, PAGE_W - 32f, PAGE_H - 36f, dividerPaint)
            c.drawText(
                if (isGu) "BAGLA PARIVAR • પરિવાર ડિરેક્ટરી બુક  |  પૃષ્ઠ $pageNum"
                else "BAGLA PARIVAR • Family Directory Book  |  Page $pageNum",
                PAGE_W / 2f,
                PAGE_H - 20f,
                footerPaint
            )
            pdf.finishPage(p)
            page = null
            canvas = null
        }

        fun startSectionPage(sectionTitle: String, isBloodSection: Boolean = false) {
            finishCurrentPage()
            pageNum += 1
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page!!.canvas
            val c = canvas!!
            val barPaint = if (isBloodSection) Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BLOOD_RED } else headerBgPaint
            c.drawRect(0f, 0f, PAGE_W.toFloat(), 44f, barPaint)
            c.drawRect(0f, 44f, PAGE_W.toFloat(), 47f, goldPaint)
            c.drawText(sectionTitle, 32f, 28f, headerTextPaint)
            y = 66f
        }

        fun ensureSpace(needed: Float, sectionTitle: String, isBloodSection: Boolean = false) {
            if (canvas == null || y + needed > PAGE_H - 52f) {
                startSectionPage(sectionTitle, isBloodSection)
            }
        }

        // 2. BRANCH-WISE & GENERATION-WISE MEMBER DIRECTORY
        val dirHeader = if (isGu) "બગલા પરિવાર • શાખા અને પેઢી પ્રમાણે સભ્ય ડિરેક્ટરી" else "BAGLA PARIVAR • Branch & Generation Directory"
        val groupedByBranch = normalized
            .groupBy { it.branchName.ifBlank { if (isGu) "મુખ્ય શાખા" else "Main Branch" } }
            .entries
            .sortedByDescending { it.value.size }

        var globalIndex = 0
        groupedByBranch.forEach { (branchName, branchMembers) ->
            ensureSpace(58f, dirHeader)
            val c = canvas!!
            val bannerRect = RectF(30f, y - 14f, PAGE_W - 30f, y + 12f)
            c.drawRoundRect(bannerRect, 6f, 6f, branchBannerBg)
            c.drawText(
                if (isGu) "શાખા: $branchName (${branchMembers.size} સભ્યો)" else "Branch: $branchName (${branchMembers.size} members)",
                40f,
                y + 3f,
                branchTitlePaint
            )
            y += 24f

            val byGeneration = branchMembers.groupBy { it.generation.coerceAtLeast(1) }.toSortedMap()
            byGeneration.forEach { (gen, genMembers) ->
                ensureSpace(34f, dirHeader)
                canvas!!.drawText(
                    if (isGu) "— પેઢી $gen (${genMembers.size}) —" else "— Generation $gen (${genMembers.size}) —",
                    36f,
                    y,
                    genLabelPaint
                )
                y += 14f

                FamilyTreeGraphBuilder.sortMembersBySeniority(genMembers, normalized).forEachIndexed { idx, m ->
                    ensureSpace(44f, dirHeader)
                    val curCanvas = canvas!!
                    globalIndex += 1
                    if (idx % 2 == 0) {
                        curCanvas.drawRoundRect(
                            RectF(30f, y - 11f, PAGE_W - 30f, y + 26f),
                            5f,
                            5f,
                            rowBgPaint
                        )
                    }
                    val prefix = if (m.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""
                    val memberName = "$globalIndex. $prefix${m.displayName(language)}"
                    curCanvas.drawText(memberName.take(46), 38f, y + 2f, namePaint)

                    val hasBlood = m.bloodGroup.isNotBlank() && !m.bloodGroup.equals("UNKNOWN", ignoreCase = true)
                    if (hasBlood) {
                        curCanvas.drawText("Blood: ${m.bloodGroup}", PAGE_W - 118f, y + 2f, bloodPaint)
                    }

                    // Line 2: Father / Spouse, Mobile, Village, Occupation
                    val fatherResolved = memberById[m.fatherId]?.displayName(language) ?: m.fatherName
                    val spouseResolved = memberById[m.spouseId]?.displayName(language).orEmpty()
                    val metaParts = buildList {
                        if (fatherResolved.isNotBlank()) {
                            add("${if (isGu) "પિતા" else "Father"}: ${fatherResolved.take(22)}")
                        }
                        if (spouseResolved.isNotBlank()) {
                            add("${if (isGu) "જીવનસાથી" else "Spouse"}: ${spouseResolved.take(20)}")
                        }
                        val phone = m.phone.ifBlank { m.whatsappNumber }
                        if (phone.isNotBlank()) add("Ph: $phone")
                        val loc = m.primaryLocation()
                        if (loc.isNotBlank()) add(loc.take(20))
                        val occ = m.profession.ifBlank { m.businessName }
                        if (occ.isNotBlank()) add(occ.take(22))
                    }
                    val line2 = metaParts.joinToString("  |  ")
                    if (line2.isNotBlank()) {
                        curCanvas.drawText(line2.take(94), 44f, y + 17f, detailPaint)
                    }
                    y += 38f
                }
                y += 6f
            }
            y += 8f
        }

        // 3. BACK PAGE(S): EMERGENCY BLOOD DONOR DIRECTORY
        val bloodHeader = if (isGu) "🚨 ઇમરજન્સી બ્લડ ડોનર ડિરેક્ટરી (BAGLA PARIVAR)" else "🚨 Emergency Blood Donor Directory (BAGLA PARIVAR)"
        val livingDonors = normalized.filter {
            !it.isDeceased && it.bloodGroup.isNotBlank() && !it.bloodGroup.equals("UNKNOWN", ignoreCase = true)
        }
        startSectionPage(bloodHeader, isBloodSection = true)

        if (livingDonors.isEmpty()) {
            canvas!!.drawText(
                if (isGu) "હજી કોઈ બ્લડ ગ્રુપ દાતા નોંધાયેલ નથી." else "No blood donors recorded yet.",
                36f,
                y + 12f,
                detailPaint
            )
        } else {
            ALL_BLOOD_GROUPS.forEach { bg ->
                val groupDonors = livingDonors.filter { it.bloodGroup.equals(bg, ignoreCase = true) }
                if (groupDonors.isNotEmpty()) {
                    ensureSpace(44f, bloodHeader, isBloodSection = true)
                    val c = canvas!!
                    c.drawRoundRect(
                        RectF(30f, y - 12f, PAGE_W - 30f, y + 10f),
                        6f,
                        6f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 226, 226) }
                    )
                    c.drawText(
                        if (isGu) "બ્લડ ગ્રુપ $bg  —  ${groupDonors.size} દાતા" else "Blood Group $bg  —  ${groupDonors.size} Donors",
                        40f,
                        y + 3f,
                        bloodPaint
                    )
                    y += 22f

                    groupDonors.forEachIndexed { idx, donor ->
                        ensureSpace(22f, bloodHeader, isBloodSection = true)
                        val phone = donor.phone.ifBlank { donor.whatsappNumber }.ifBlank { "-" }
                        val loc = donor.primaryLocation().ifBlank { "-" }
                        val rowText = "${idx + 1}. ${donor.displayName(language).take(28)}  |  $loc  |  Ph: $phone"
                        canvas!!.drawText(rowText.take(92), 40f, y, detailPaint)
                        y += 17f
                    }
                    y += 8f
                }
            }
        }

        finishCurrentPage()

        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, "BaglaParivar_Book_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        sharePdfFile(
            context = context,
            file = outFile,
            title = if (isGu) "બગલા પરિવાર ડિરેક્ટરી બુક (PDF)" else "Bagla Parivar Directory Book (PDF)",
            preferWhatsApp = preferWhatsApp
        )
        outFile
    }

    private fun drawCoverPage(
        canvas: Canvas,
        members: List<FamilyMember>,
        metadata: FamilyBookMetadata,
        printDate: String,
        isGu: Boolean
    ) {
        // Warm ivory background
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), Paint().apply { color = IVORY })

        // Double royal frame
        canvas.drawRoundRect(
            RectF(20f, 20f, PAGE_W - 20f, PAGE_H - 20f),
            18f,
            18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = MAROON
                style = Paint.Style.STROKE
                strokeWidth = 10f
            }
        )
        canvas.drawRoundRect(
            RectF(34f, 34f, PAGE_W - 34f, PAGE_H - 34f),
            12f,
            12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GOLD
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )

        // Royal Maroon Top Hero Banner
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 36f, PAGE_W.toFloat(), 290f, DEEP_MAROON, MAROON, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(36f, 36f, PAGE_W - 36f, 278f), 10f, 10f, heroPaint)
        canvas.drawRect(36f, 272f, PAGE_W - 36f, 278f, Paint().apply { color = GOLD })

        val invocPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 230, 138)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (isGu) "॥ શ્રી ગણેશાય નમઃ ॥" else "|| SHREE GANESHAYA NAMAH ||", PAGE_W / 2f, 92f, invocPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BAGLA PARIVAR", PAGE_W / 2f, 152f, brandPaint)

        val guBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 243, 199)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("બગલા પરિવાર", PAGE_W / 2f, 196f, guBrandPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "સંપૂર્ણ પરિવાર ડિરેક્ટરી & ઇમરજન્સી બ્લડ બુક" else "Complete Family Directory & Blood Donor Book",
            PAGE_W / 2f,
            242f,
            subtitlePaint
        )

        // Heritage & Census Summary Box
        val infoBox = RectF(64f, 326f, PAGE_W - 64f, 650f)
        canvas.drawRoundRect(infoBox, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            infoBox,
            16f,
            16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GOLD
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        )

        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 11.5f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DEEP_MAROON
            textSize = 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val branchCount = members.map { it.branchName.ifBlank { "મુખ્ય શાખા" } }.distinct().size
        val donorCount = members.count { !it.isDeceased && it.bloodGroup.isNotBlank() && !it.bloodGroup.equals("UNKNOWN", ignoreCase = true) }

        var y = 368f
        fun drawCoverRow(label: String, value: String) {
            canvas.drawText(label, 90f, y, lblPaint)
            canvas.drawText(value.take(42), 90f, y + 22f, valPaint)
            y += 54f
        }

        drawCoverRow(
            if (isGu) "કુળદેવી / પરિવાર વારસો" else "Kuldevi / Heritage",
            metadata.kuldeviName.ifBlank { if (isGu) "બગલા પરિવાર કુળદેવી" else "Bagla Parivar Kuldevi" }
        )
        drawCoverRow(
            if (isGu) "મૂળ ગામ" else "Ancestral Village",
            metadata.ancestralVillage.ifBlank { if (isGu) "ગુજરાત" else "Gujarat" }
        )
        drawCoverRow(
            if (isGu) "કુલ સભ્યો / શાખા / બ્લડ દાતા" else "Total Members / Branches / Blood Donors",
            if (isGu) "${members.size} સભ્યો  •  $branchCount શાખા  •  $donorCount દાતા"
            else "${members.size} Members  •  $branchCount Branches  •  $donorCount Donors"
        )
        if (metadata.filterLabel.isNotBlank()) {
            drawCoverRow(
                if (isGu) "પસંદ કરેલ વિભાગ" else "Directory Scope",
                metadata.filterLabel
            )
        }
        drawCoverRow(
            if (isGu) "પ્રિન્ટ તારીખ" else "Print Date",
            printDate
        )

        // Footer tagline
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MAROON
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
            PAGE_W / 2f,
            PAGE_H - 96f,
            footerPaint
        )
        canvas.drawText(
            if (isGu) "પાછળના પૃષ્ઠ પર ઇમરજન્સી બ્લડ ડોનર યાદી સામેલ છે."
            else "Includes Back-Page Emergency Blood Donor Directory.",
            PAGE_W / 2f,
            PAGE_H - 68f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = MUTED
                textSize = 10.5f
                textAlign = Paint.Align.CENTER
            }
        )
    }

    private fun sharePdfFile(context: Context, file: File, title: String, preferWhatsApp: Boolean) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (preferWhatsApp) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val opened = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (opened) return
        }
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
