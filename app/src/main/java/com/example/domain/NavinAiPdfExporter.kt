package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates clean, multi-page A4 Gujarati/English PDF documents directly from any Navin AI
 * response (letters, invitations, biodata, study notes, essays, lists, or summaries).
 * Uses Android's StaticLayout + TextPaint so Gujarati Unicode conjuncts & matras shape accurately.
 */
object NavinAiPdfExporter {

    private const val PAGE_W = 595 // A4 width (points)
    private const val PAGE_H = 842 // A4 height (points)
    private const val MARGIN_X = 44f
    private const val CONTENT_W = (PAGE_W - 88)
    private const val TOP_START_Y = 98f
    private const val FOOTER_LIMIT_Y = 786f

    private val SAGE_GREEN = Color.rgb(30, 126, 62)
    private val DEEP_FOREST = Color.rgb(30, 70, 53)
    private val WARM_GOLD = Color.rgb(197, 155, 39)
    private val PARCHMENT = Color.rgb(247, 245, 238)
    private val SOFT_CREAM_CARD = Color.rgb(239, 236, 228)
    private val CHARCOAL = Color.rgb(31, 41, 55)
    private val BODY_INK = Color.rgb(42, 48, 45)
    private val TERRACOTTA = Color.rgb(184, 74, 39)
    private val MUTED_INK = Color.rgb(107, 114, 128)
    private val DIVIDER_COLOR = Color.rgb(224, 219, 207)

    suspend fun exportAiResponseToPdf(
        context: Context,
        documentTitle: String,
        markdownText: String,
        language: AppLanguage,
        shareImmediately: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val isGu = language == AppLanguage.GUJARATI
            val normalized = SarthiTextSanitizer.normalizeEditorialMarkdown(markdownText)
            val stamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
            val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "NavinAI_Document_$fileStamp.pdf"

            val pdf = PdfDocument()
            var pageNum = 1
            var page = startStyledPage(pdf, pageNum, documentTitle, stamp, isGu)
            var canvas = page.canvas
            var cursorY = TOP_START_Y

            fun ensureSpace(neededHeight: Float) {
                if (cursorY + neededHeight > FOOTER_LIMIT_Y) {
                    drawFooter(canvas, pageNum, isGu)
                    pdf.finishPage(page)
                    pageNum++
                    page = startStyledPage(pdf, pageNum, documentTitle, stamp, isGu)
                    canvas = page.canvas
                    cursorY = TOP_START_Y
                }
            }

            val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DEEP_FOREST
                textSize = 15f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val h3Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TERRACOTTA
                textSize = 13f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = BODY_INK
                textSize = 11.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = CHARCOAL
                textSize = 11.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SOFT_CREAM_CARD }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DIVIDER_COLOR
                strokeWidth = 1f
            }

            fun drawWrappedBlock(
                text: String,
                paint: TextPaint,
                leftOffset: Float = 0f,
                spacingAfter: Float = 7f,
                lineMult: Float = 1.38f
            ) {
                val clean = text.trim()
                if (clean.isEmpty()) return
                val availW = (CONTENT_W - leftOffset.toInt()).coerceAtLeast(120)
                val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, availW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, lineMult)
                    .setIncludePad(true)
                    .build()

                ensureSpace(layout.height.toFloat() + spacingAfter)
                canvas.save()
                canvas.translate(MARGIN_X + leftOffset, cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height.toFloat() + spacingAfter
            }

            val lines = normalized.lines()
            var idx = 0
            while (idx < lines.size) {
                val rawLine = lines[idx]
                val trimmed = rawLine.trim()

                when {
                    trimmed.isEmpty() -> {
                        cursorY += 5f
                        idx++
                    }
                    trimmed.matches(Regex("^[-*_]{3,}$")) -> {
                        ensureSpace(14f)
                        cursorY += 4f
                        canvas.drawLine(MARGIN_X, cursorY, PAGE_W - MARGIN_X, cursorY, dividerPaint)
                        cursorY += 10f
                        idx++
                    }
                    trimmed.startsWith("### ") -> {
                        cursorY += 4f
                        val heading = stripInlineMarkers(trimmed.removePrefix("### "))
                        drawWrappedBlock(heading, h3Paint, spacingAfter = 6f, lineMult = 1.3f)
                        idx++
                    }
                    trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                        cursorY += 6f
                        val heading = stripInlineMarkers(trimmed.removePrefix("## ").removePrefix("# "))
                        drawWrappedBlock(heading, h2Paint, spacingAfter = 7f, lineMult = 1.3f)
                        idx++
                    }
                    trimmed.startsWith("|") && trimmed.endsWith("|") -> {
                        // Collect Markdown table block
                        val tableRows = mutableListOf<List<String>>()
                        while (idx < lines.size) {
                            val rowLine = lines[idx].trim()
                            if (!rowLine.startsWith("|")) break
                            val isSeparator = rowLine.matches(Regex("^\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?$"))
                            if (!isSeparator) {
                                val cells = rowLine.trim('|').split('|').map { stripInlineMarkers(it.trim()) }
                                if (cells.isNotEmpty()) tableRows.add(cells)
                            }
                            idx++
                        }
                        if (tableRows.isNotEmpty()) {
                            val colCount = tableRows.maxOf { it.size }.coerceIn(1, 5)
                            val colW = CONTENT_W / colCount
                            tableRows.forEachIndexed { rowIndex, row ->
                                val cellLayouts = (0 until colCount).map { c ->
                                    val cellText = row.getOrNull(c).orEmpty()
                                    val cellPaint = if (rowIndex == 0) boldBodyPaint else bodyPaint
                                    StaticLayout.Builder.obtain(
                                        cellText,
                                        0,
                                        cellText.length,
                                        cellPaint,
                                        (colW - 10).coerceAtLeast(48)
                                    )
                                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                                        .setLineSpacing(0f, 1.25f)
                                        .build()
                                }
                                val rowH = (cellLayouts.maxOfOrNull { it.height } ?: 16) + 12f
                                ensureSpace(rowH + 4f)
                                if (rowIndex == 0) {
                                    canvas.drawRect(
                                        MARGIN_X,
                                        cursorY,
                                        PAGE_W - MARGIN_X,
                                        cursorY + rowH,
                                        tableHeaderBg
                                    )
                                }
                                cellLayouts.forEachIndexed { c, layout ->
                                    canvas.save()
                                    canvas.translate(MARGIN_X + c * colW + 5f, cursorY + 6f)
                                    layout.draw(canvas)
                                    canvas.restore()
                                }
                                canvas.drawLine(
                                    MARGIN_X,
                                    cursorY + rowH,
                                    PAGE_W - MARGIN_X,
                                    cursorY + rowH,
                                    dividerPaint
                                )
                                cursorY += rowH
                            }
                            cursorY += 8f
                        }
                    }
                    rawLine.startsWith("  - ") || rawLine.startsWith("  * ") || rawLine.startsWith("    - ") -> {
                        val content = stripInlineMarkers(trimmed.removePrefix("- ").removePrefix("* "))
                        drawWrappedBlock("○  $content", bodyPaint, leftOffset = 18f, spacingAfter = 5f)
                        idx++
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                        val content = stripInlineMarkers(
                            trimmed.removePrefix("- ").removePrefix("* ").removePrefix("• ")
                        )
                        drawWrappedBlock("•  $content", bodyPaint, leftOffset = 6f, spacingAfter = 6f)
                        idx++
                    }
                    else -> {
                        val clean = stripInlineMarkers(trimmed)
                        drawWrappedBlock(clean, bodyPaint, spacingAfter = 7f)
                        idx++
                    }
                }
            }

            drawFooter(canvas, pageNum, isGu)
            pdf.finishPage(page)

            // Save inside cacheDir/exports/ for immediate FileProvider share/view
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cachePdfFile = File(exportsDir, fileName)
            FileOutputStream(cachePdfFile).use { pdf.writeTo(it) }
            pdf.close()

            // Also persist a copy into MediaStore.Downloads (API 29+) so user finds it in Downloads/BaglaParivar
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BaglaParivar")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val dlUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (dlUri != null) {
                        resolver.openOutputStream(dlUri)?.use { out ->
                            cachePdfFile.inputStream().use { inp -> inp.copyTo(out) }
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(dlUri, values, null, null)
                    }
                }
            }

            if (shareImmediately) {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cachePdfFile
                )
                withContext(Dispatchers.Main) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        putExtra(Intent.EXTRA_SUBJECT, documentTitle.ifBlank { "Navin AI Document" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(
                        shareIntent,
                        if (isGu) "PDF શેર અથવા સેવ કરો" else "Share or Open PDF"
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                }
            }

            fileName
        }
    }

    private fun startStyledPage(
        pdf: PdfDocument,
        pageNum: Int,
        title: String,
        timestamp: String,
        isGu: Boolean
    ): PdfDocument.Page {
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        val canvas = page.canvas

        // Soft parchment background tint
        canvas.drawColor(PARCHMENT)

        // Organic forest-green top header bar
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DEEP_FOREST }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 66f, headerPaint)

        // Warm gold bottom accent strip under header
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WARM_GOLD }
        canvas.drawRect(0f, 66f, PAGE_W.toFloat(), 70f, goldPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 238, 229)
            textSize = 9.5f
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 228, 174)
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        val headerTitle = if (title.isNotBlank()) {
            title.take(46)
        } else if (isGu) {
            "Navin AI • બગલા પરિવાર દસ્તાવેજ"
        } else {
            "Navin AI • Bagla Parivar Document"
        }
        canvas.drawText(headerTitle, MARGIN_X, 31f, brandPaint)
        canvas.drawText(
            if (isGu) "બગલા પરિવાર • વસુધૈવ કુટુંબકમ્ • Navin AI" else "BAGLA PARIVAR • Vasudhaiva Kutumbakam • Navin AI",
            MARGIN_X,
            50f,
            subtitlePaint
        )
        canvas.drawText(timestamp, PAGE_W - MARGIN_X, 31f, datePaint)

        // Subtle inner document card frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DIVIDER_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val cardRect = RectF(28f, 82f, PAGE_W - 28f, PAGE_H - 42f)
        canvas.drawRoundRect(cardRect, 10f, 10f, framePaint)
        canvas.drawRoundRect(cardRect, 10f, 10f, frameStroke)

        return page
    }

    private fun drawFooter(canvas: Canvas, pageNum: Int, isGu: Boolean) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_INK
            textSize = 8.8f
            textAlign = Paint.Align.CENTER
        }
        val label = if (isGu) {
            "Navin AI • બગલા પરિવાર ડિજિટલ સહાયક  •  પાનું $pageNum"
        } else {
            "Navin AI • Bagla Parivar Digital Assistant  •  Page $pageNum"
        }
        canvas.drawText(label, PAGE_W / 2f, PAGE_H - 18f, footerPaint)
    }

    private fun stripInlineMarkers(text: String): String {
        return text
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .trim()
    }
}
