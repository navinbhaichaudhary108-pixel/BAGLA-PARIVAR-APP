package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.AppLanguage
import com.example.data.ComicsPayload
import com.example.data.InfographicPayload
import com.example.data.MindMapPayload
import com.example.data.SlideDeckPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) PNGs for Mind Maps, Infographics,
 * and Comic Strips, plus multi-page Landscape Slide Deck PDFs for "📓 બગલા સ્માર્ટ નોટબુક".
 */
object SmartNotebookExportHelper {

    private val SAGE = Color.rgb(30, 70, 53)
    private val SAGE_DARK = Color.rgb(19, 44, 33)
    private val SAGE_SOFT = Color.rgb(232, 240, 236)
    private val GOLD = Color.rgb(197, 160, 89)
    private val CREAM = Color.rgb(250, 248, 245)
    private val INK = Color.rgb(26, 36, 31)
    private val MUTED = Color.rgb(92, 108, 100)

    fun renderMindMapPng(payload: MindMapPayload): Bitmap {
        val branches = payload.branches.ifEmpty { emptyList() }
        val w = 1400
        val rowHeight = 170
        val h = (320 + branches.size.coerceAtLeast(3) * rowHeight).coerceIn(960, 2200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(CREAM)

        drawHeaderBand(canvas, w, "🧠 બગલા સ્માર્ટ નોટબુક • માઇન્ડ મેપ", payload.centralTopic)

        val centerRect = RectF(64f, (h / 2f) - 56f, 410f, (h / 2f) + 56f)
        val sageFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SAGE
            strokeWidth = 3.5f
        }
        val whiteCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val softFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE_SOFT }

        canvas.drawRoundRect(centerRect, 22f, 22f, sageFill)
        canvas.drawRoundRect(centerRect, 22f, 22f, goldStroke)
        drawCenteredStaticText(canvas, payload.centralTopic, centerRect, Color.WHITE, 26f, true)

        val topStart = 200f
        val availH = h - topStart - 70f
        val stepY = if (branches.isNotEmpty()) availH / branches.size else 160f

        branches.forEachIndexed { idx, br ->
            val cy = topStart + stepY * idx + stepY / 2f
            val brRect = RectF(500f, cy - 38f, 840f, cy + 38f)
            canvas.drawLine(centerRect.right, centerRect.centerY(), brRect.left, brRect.centerY(), linePaint)
            canvas.drawRoundRect(brRect, 16f, 16f, softFill)
            canvas.drawRoundRect(brRect, 16f, 16f, goldStroke)
            drawCenteredStaticText(canvas, br.title, brRect, SAGE, 21f, true)

            val kids = br.children.take(4)
            val kidBlockH = (stepY - 16f).coerceAtLeast(100f)
            val kidStep = if (kids.isNotEmpty()) kidBlockH / kids.size else 34f
            val kidTop = cy - kidBlockH / 2f
            kids.forEachIndexed { kIdx, kid ->
                val ky = kidTop + kidStep * kIdx + kidStep / 2f
                val kRect = RectF(910f, ky - 22f, w - 54f, ky + 22f)
                canvas.drawLine(brRect.right, brRect.centerY(), kRect.left, kRect.centerY(), linePaint)
                canvas.drawRoundRect(kRect, 12f, 12f, whiteCard)
                canvas.drawRoundRect(kRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(214, 224, 218)
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                })
                drawLeftStaticText(canvas, "• $kid", RectF(kRect.left + 14f, kRect.top + 6f, kRect.right - 12f, kRect.bottom - 4f), INK, 18f, false)
            }
        }

        return bmp
    }

    fun renderInfographicPng(payload: InfographicPayload): Bitmap {
        val w = 1080
        val h = 1520
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(CREAM)

        drawHeaderBand(canvas, w, "📈 બગલા સ્માર્ટ નોટબુક • ઇન્ફોગ્રાફિક", payload.title)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 26f
        }
        var y = 210f
        if (payload.subtitle.isNotBlank()) {
            y += drawStaticBlock(canvas, payload.subtitle, subPaint, 64f, y, w - 128) + 24f
        }

        // 2x2 KPI Stats Grid
        val stats = payload.stats.take(4)
        val cardW = (w - 152f) / 2f
        val cardH = 148f
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GOLD
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        stats.forEachIndexed { idx, st ->
            val col = idx % 2
            val row = idx / 2
            val left = 64f + col * (cardW + 24f)
            val top = y + row * (cardH + 20f)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 20f, 20f, whiteFill)
            canvas.drawRoundRect(rect, 20f, 20f, goldBorder)
            drawCenteredStaticText(canvas, st.value, RectF(left + 14f, top + 18f, left + cardW - 14f, top + 82f), SAGE, 40f, true)
            drawCenteredStaticText(canvas, st.label, RectF(left + 14f, top + 84f, left + cardW - 14f, top + cardH - 12f), MUTED, 22f, false)
        }
        val statRows = (stats.size + 1) / 2
        y += statRows * (cardH + 20f) + 20f

        // Comparison / Key Insights Rows
        payload.comparisons.take(5).forEach { row ->
            if (y > h - 250f) return@forEach
            val rowRect = RectF(64f, y, w - 64f, y + 114f)
            canvas.drawRoundRect(rowRect, 16f, 16f, whiteFill)
            canvas.drawRoundRect(rowRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(218, 226, 221)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            })
            val barRect = RectF(64f, y, 78f, y + 114f)
            canvas.drawRoundRect(barRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE })

            drawLeftStaticText(canvas, row.topic, RectF(98f, y + 12f, w - 84f, y + 50f), SAGE, 25f, true)
            drawLeftStaticText(canvas, row.detail, RectF(98f, y + 50f, w - 84f, y + 106f), INK, 22f, false)
            y += 130f
        }

        // Bottom Key Takeaway Strip
        if (payload.keyTakeaway.isNotBlank()) {
            val box = RectF(64f, h - 188f, w - 64f, h - 68f)
            canvas.drawRoundRect(box, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE })
            canvas.drawRoundRect(box, 20f, 20f, goldBorder)
            drawCenteredStaticText(canvas, "💡 ${payload.keyTakeaway}", RectF(box.left + 20f, box.top + 14f, box.right - 20f, box.bottom - 14f), Color.WHITE, 25f, true)
        }
        return bmp
    }

    fun renderComicsPng(payload: ComicsPayload): Bitmap {
        val panels = payload.panels.take(6)
        val w = 1080
        val rows = ((panels.size + 1) / 2).coerceAtLeast(1)
        val panelH = 380f
        val h = (260 + rows * (panelH.toInt() + 26) + 70).coerceAtLeast(900)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(CREAM)

        drawHeaderBand(canvas, w, "💬 બગલા સ્માર્ટ નોટબુક • કોમિક સ્ટોરી", payload.storyTitle)

        val panelColors = listOf(
            Color.rgb(232, 240, 236),
            Color.rgb(252, 246, 232),
            Color.rgb(235, 243, 248),
            Color.rgb(245, 239, 248),
            Color.rgb(240, 247, 236),
            Color.rgb(253, 242, 233)
        )
        val panelW = (w - 148f) / 2f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SAGE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val bubbleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        panels.forEachIndexed { idx, p ->
            val col = idx % 2
            val row = idx / 2
            val left = 60f + col * (panelW + 28f)
            val top = 210f + row * (panelH + 26f)
            val rect = RectF(left, top, left + panelW, top + panelH)
            canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = panelColors[idx % panelColors.size]
            })
            canvas.drawRoundRect(rect, 18f, 18f, borderPaint)

            // Panel number & setting badge
            val topBar = RectF(left, top, left + panelW, top + 58f)
            canvas.drawRoundRect(topBar, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE })
            drawLeftStaticText(
                canvas,
                "#${p.panelNumber} • ${p.setting.ifBlank { p.speaker }}",
                RectF(left + 16f, top + 14f, left + panelW - 14f, top + 52f),
                Color.WHITE,
                21f,
                true
            )

            // Speech bubble
            val bubbleRect = RectF(left + 16f, top + 74f, left + panelW - 16f, top + panelH - 86f)
            canvas.drawRoundRect(bubbleRect, 18f, 18f, bubbleFill)
            canvas.drawRoundRect(bubbleRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GOLD
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            })
            drawLeftStaticText(
                canvas,
                "${p.speaker}:\n\"${p.dialogue}\"",
                RectF(bubbleRect.left + 14f, bubbleRect.top + 12f, bubbleRect.right - 14f, bubbleRect.bottom - 10f),
                INK,
                22f,
                false
            )

            // Bottom caption
            if (p.caption.isNotBlank()) {
                drawLeftStaticText(
                    canvas,
                    p.caption,
                    RectF(left + 16f, top + panelH - 76f, left + panelW - 16f, top + panelH - 12f),
                    SAGE_DARK,
                    19f,
                    true
                )
            }
        }
        return bmp
    }

    suspend fun exportSlideDeckPdf(
        context: Context,
        payload: SlideDeckPayload,
        language: AppLanguage,
        shareImmediately: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = PdfDocument()
            val pageW = 842 // A4 Landscape
            val pageH = 595
            val slides = payload.slides.ifEmpty { emptyList() }
            slides.forEachIndexed { idx, slide ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(CREAM)

                // Top header bar
                canvas.drawRect(0f, 0f, pageW.toFloat(), 108f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE })
                canvas.drawRect(0f, 108f, pageW.toFloat(), 114f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })

                drawLeftStaticText(canvas, payload.deckTitle, RectF(44f, 16f, pageW - 140f, 44f), Color.rgb(243, 213, 144), 14f, true)
                drawLeftStaticText(canvas, slide.title, RectF(44f, 44f, pageW - 120f, 98f), Color.WHITE, 22f, true)
                drawCenteredStaticText(canvas, "${idx + 1}/${slides.size}", RectF(pageW - 108f, 34f, pageW - 36f, 76f), Color.WHITE, 16f, true)

                var y = 140f
                if (slide.subtitle.isNotBlank()) {
                    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = MUTED
                        textSize = 16f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    y += drawStaticBlock(canvas, slide.subtitle, subPaint, 48f, y, pageW - 96) + 18f
                }

                val bulletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK
                    textSize = 17f
                }
                slide.bullets.forEach { b ->
                    if (y < pageH - 110f) {
                        y += drawStaticBlock(canvas, "•  $b", bulletPaint, 56f, y, pageW - 112) + 14f
                    }
                }

                if (slide.takeaway.isNotBlank()) {
                    val box = RectF(44f, pageH - 92f, pageW - 44f, pageH - 34f)
                    canvas.drawRoundRect(box, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SAGE_SOFT })
                    canvas.drawRoundRect(box, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = GOLD
                        style = Paint.Style.STROKE
                        strokeWidth = 2f
                    })
                    drawLeftStaticText(canvas, "💡 ${slide.takeaway}", RectF(box.left + 16f, box.top + 12f, box.right - 16f, box.bottom - 10f), SAGE_DARK, 15f, true)
                }
                pdf.finishPage(page)
            }

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val pdfFile = File(exportsDir, "Bagla_Notebook_Slides_$stamp.pdf")
            FileOutputStream(pdfFile).use { pdf.writeTo(it) }
            pdf.close()

            if (shareImmediately) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, payload.deckTitle)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    if (language == AppLanguage.GUJARATI) "સ્લાઇડ ડેક PDF શેર કરો" else "Share Slide Deck PDF"
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(chooser)
            }
            pdfFile.absolutePath
        }
    }

    private fun drawHeaderBand(canvas: Canvas, width: Int, kicker: String, headline: String) {
        val rect = RectF(0f, 0f, width.toFloat(), 178f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), 178f, SAGE, SAGE_DARK, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(rect, p)
        canvas.drawRect(0f, 178f, width.toFloat(), 186f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
        drawCenteredStaticText(canvas, kicker, RectF(48f, 22f, width - 48f, 64f), Color.rgb(243, 213, 144), 24f, true)
        drawCenteredStaticText(canvas, headline, RectF(48f, 68f, width - 48f, 162f), Color.WHITE, 36f, true)
    }

    private fun drawCenteredStaticText(canvas: Canvas, text: String, rect: RectF, color: Int, size: Float, bold: Boolean) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val availW = rect.width().toInt().coerceAtLeast(40)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(3)
            .build()
        val dy = rect.top + ((rect.height() - layout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(rect.left, dy)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawLeftStaticText(canvas: Canvas, text: String, rect: RectF, color: Int, size: Float, bold: Boolean) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = size
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        val availW = rect.width().toInt().coerceAtLeast(40)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, availW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(6)
            .build()
        canvas.save()
        canvas.translate(rect.left, rect.top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawStaticBlock(canvas: Canvas, text: String, paint: TextPaint, x: Float, y: Float, maxW: Int): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxW.coerceAtLeast(80))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.25f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }
}
