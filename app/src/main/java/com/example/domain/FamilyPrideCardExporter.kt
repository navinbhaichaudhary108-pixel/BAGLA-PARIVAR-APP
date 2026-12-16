package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and exports a refined Khadi Ivory (#F4EFE6 -> #EAE1D0) & Antique-Gold (#C5A059)
 * VVIP "ગૌરવ કાર્ડ" (Digital Family Pride Card) as a high-resolution PNG for gallery download
 * and one-tap WhatsApp group sharing.
 */
object FamilyPrideCardExporter {

    fun downloadPrideCardPng(
        context: Context,
        record: CommunityRecord,
        fallbackPhotoUri: String = "",
        language: AppLanguage
    ): Result<String> = runCatching {
        val isGu = language == AppLanguage.GUJARATI
        val bitmap = renderPrideCardBitmap(
            context = context,
            record = record,
            fallbackPhotoUri = fallbackPhotoUri,
            language = language
        )
        try {
            val fileName = buildSafeFileName(record)
            val cacheFile = writeToCache(context, bitmap, fileName)
            var savedToGallery = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/BaglaParivar"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                    )
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        }
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        context.contentResolver.update(uri, values, null, null)
                        savedToGallery = true
                    }
                }
            }
            if (!savedToGallery) {
                launchShareIntent(context, cacheFile, record, language, preferWhatsApp = false)
            }
            if (savedToGallery) {
                if (isGu) "ગૌરવ કાર્ડ ગેલેરીમાં સેવ થઈ ગયું! (Pictures/BaglaParivar)"
                else "Pride Card saved to Gallery (Pictures/BaglaParivar)!"
            } else {
                if (isGu) "ગૌરવ કાર્ડ તૈયાર છે!" else "Pride Card is ready!"
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun sharePrideCardToWhatsApp(
        context: Context,
        record: CommunityRecord,
        fallbackPhotoUri: String = "",
        language: AppLanguage
    ): Result<Unit> = runCatching {
        val bitmap = renderPrideCardBitmap(
            context = context,
            record = record,
            fallbackPhotoUri = fallbackPhotoUri,
            language = language
        )
        try {
            val fileName = buildSafeFileName(record)
            val cacheFile = writeToCache(context, bitmap, fileName)
            launchShareIntent(context, cacheFile, record, language, preferWhatsApp = true)
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildSafeFileName(record: CommunityRecord): String {
        val safeName = (record.title.ifBlank { record.gujaratiTitle })
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "FamilyPride" }
            .take(26)
        return "BaglaParivar_GauravCard_${safeName}_${System.currentTimeMillis() % 10000}.png"
    }

    private fun writeToCache(context: Context, bitmap: Bitmap, fileName: String): File {
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(cacheDir, fileName)
        FileOutputStream(file).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        return file
    }

    private fun launchShareIntent(
        context: Context,
        imageFile: File,
        record: CommunityRecord,
        language: AppLanguage,
        preferWhatsApp: Boolean
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val info = FamilyPrideMetadata.parse(record)
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        val caption = buildString {
            appendLine(if (isGu) "🏆 બગલા પરિવારનું ગૌરવ • Family Pride" else "🏆 Bagla Parivar • Family Pride")
            appendLine("✨ ${record.displayTitle(language)}")
            if (info.displayDepartment.isNotBlank() || info.degreeOrDesignation.isNotBlank()) {
                appendLine(info.buildDepartmentBadgeText())
            }
            if (info.nativeVillage.isNotBlank()) {
                appendLine("${if (isGu) "🏡 મૂળ ગામ" else "🏡 Native"}: ${info.nativeVillage}")
            }
            if (info.postingLocation.isNotBlank()) {
                appendLine("${if (isGu) "📍 ફરજનું સ્થળ" else "📍 Posting"}: ${info.postingLocation}")
            }
            val summary = info.buildPostingSummaryLine(isGu)
            if (summary.isNotBlank()) appendLine("🏛️ $summary")
        }.trim()

        if (preferWhatsApp) {
            val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
            for (pkg in packages) {
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (waIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(waIntent)
                    return
                }
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            if (isGu) "ગૌરવ કાર્ડ શેર કરો" else "Share Pride Card"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    internal fun renderPrideCardBitmap(
        context: Context,
        record: CommunityRecord,
        fallbackPhotoUri: String = "",
        language: AppLanguage
    ): Bitmap {
        val isGu = language == AppLanguage.GUJARATI
        val info = FamilyPrideMetadata.parse(record)
        val width = 1080
        val height = 1360
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val serifTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_serif_gujarati)
        }.getOrNull() ?: Typeface.SERIF
        val sansTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_sans_gujarati)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val sageGreen = Color.parseColor("#1E4635")
        val antiqueGold = Color.parseColor("#C5A059")
        val goldSoft = Color.parseColor("#DEC388")
        val darkInk = Color.parseColor("#1A2420")
        val mutedInk = Color.parseColor("#4D5D56")
        val sageTint = Color.parseColor("#E6EFEA")
        val boxSurface = Color.parseColor("#FAF6ED")

        // 1. Khadi Ivory Gradient Background (#F4EFE6 -> #EAE1D0)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#F4EFE6"),
                Color.parseColor("#EAE1D0"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle woven khadi paper micro-lines
        val texturePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(14, 140, 120, 82)
            strokeWidth = 1f
        }
        var yLine = 24f
        while (yLine < height) {
            canvas.drawLine(0f, yLine, width.toFloat(), yLine, texturePaint)
            yLine += 22f
        }

        // 2. Refined Outer & Inner Antique-Gold Frames
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = antiqueGold
            strokeWidth = 6f
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = goldSoft
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 36f, 36f, outerBorder)
        canvas.drawRoundRect(RectF(52f, 52f, width - 52f, height - 52f), 28f, 28f, innerBorder)

        drawCornerAccent(canvas, 84f, 84f, antiqueGold)
        drawCornerAccent(canvas, width - 84f, 84f, antiqueGold)
        drawCornerAccent(canvas, 84f, height - 84f, antiqueGold)
        drawCornerAccent(canvas, width - 84f, height - 84f, antiqueGold)

        // 3. Top Royal Sage-Green Header Crest Pill
        val headerPillRect = RectF(160f, 92f, width - 160f, 172f)
        canvas.drawRoundRect(headerPillRect, 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen })
        canvas.drawRoundRect(headerPillRect, 40f, 40f, innerBorder)

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 31f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("બગલા પરિવારનું ગૌરવ • Family Pride", width / 2f, headerPillRect.centerY() + 11f, headerTextPaint)

        // 4. Circular Member Portrait with Antique-Gold Ring (#C5A059)
        val avatarCenterX = width / 2f
        val avatarCenterY = 342f
        val avatarRadius = 124f

        canvas.drawCircle(
            avatarCenterX,
            avatarCenterY,
            avatarRadius + 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 197, 160, 89) }
        )

        val goldRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            style = Paint.Style.STROKE
            strokeWidth = 9f
        }

        val photoBitmap = loadAvatarBitmap(context, record.photoUri.ifBlank { fallbackPhotoUri })
        if (photoBitmap != null) {
            val saveCount = canvas.save()
            val clipPath = Path().apply {
                addCircle(avatarCenterX, avatarCenterY, avatarRadius, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            val srcSize = minOf(photoBitmap.width, photoBitmap.height)
            val srcLeft = (photoBitmap.width - srcSize) / 2
            val srcTop = (photoBitmap.height - srcSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
            val dstRect = RectF(
                avatarCenterX - avatarRadius,
                avatarCenterY - avatarRadius,
                avatarCenterX + avatarRadius,
                avatarCenterY + avatarRadius
            )
            canvas.drawBitmap(photoBitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)
            photoBitmap.recycle()
        } else {
            canvas.drawCircle(
                avatarCenterX,
                avatarCenterY,
                avatarRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen }
            )
            val initials = record.displayTitle(language)
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().toString().uppercase() }
                .ifBlank { "BP" }
            val initialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 78f
                typeface = Typeface.create(serifTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(initials, avatarCenterX, avatarCenterY + 26f, initialPaint)
        }
        canvas.drawCircle(avatarCenterX, avatarCenterY, avatarRadius, goldRingPaint)

        if (record.verified) {
            val badgeX = avatarCenterX + avatarRadius * 0.72f
            val badgeY = avatarCenterY + avatarRadius * 0.72f
            canvas.drawCircle(badgeX, badgeY, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(badgeX, badgeY, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen })
            val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                strokeWidth = 5f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val checkPath = Path().apply {
                moveTo(badgeX - 8f, badgeY + 1f)
                lineTo(badgeX - 2f, badgeY + 8f)
                lineTo(badgeX + 10f, badgeY - 7f)
            }
            canvas.drawPath(checkPath, checkPaint)
        }

        // 5. Member Bold Gujarati Name
        var cursorY = 526f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 52f
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        }
        val displayName = record.displayTitle(language).ifBlank {
            if (isGu) "પરિવારનું રત્ન" else "Family Pride Member"
        }
        cursorY = drawCenteredWrappedText(canvas, displayName, namePaint, width - 160, width / 2f, cursorY, 2)
        cursorY += 22f

        // 6. Clean Department & Degree/Designation Pill
        val deptBadge = info.buildDepartmentBadgeText().trim()
        if (deptBadge.isNotBlank()) {
            val deptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sageGreen
                textSize = 30f
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            }
            val maxBadgeWidth = width - 190
            val layout = StaticLayout.Builder
                .obtain(deptBadge, 0, deptBadge.length, deptPaint, maxBadgeWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            val textWidth = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 260f
            val pillWidth = (textWidth + 68f).coerceIn(280f, width - 150f)
            val pillHeight = (layout.height + 30f).coerceAtLeast(62f)
            val pillRect = RectF(
                (width - pillWidth) / 2f,
                cursorY,
                (width + pillWidth) / 2f,
                cursorY + pillHeight
            )
            canvas.drawRoundRect(pillRect, 31f, 31f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageTint })
            canvas.drawRoundRect(
                pillRect,
                31f,
                31f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = sageGreen
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                }
            )
            canvas.save()
            canvas.translate(width / 2f - maxBadgeWidth / 2f, pillRect.top + (pillHeight - layout.height) / 2f)
            layout.draw(canvas)
            canvas.restore()
            cursorY = pillRect.bottom + 26f
        }

        // 7. Two-Column Strip: 🏡 મૂળ ગામ | 📍 ફરજનું સ્થળ
        val hasNative = info.nativeVillage.isNotBlank()
        val hasPosting = info.postingLocation.isNotBlank()
        if (hasNative || hasPosting) {
            val stripLeft = 98f
            val stripRight = width - 98f
            val colGap = 18f
            val colWidth = (stripRight - stripLeft - colGap) / 2f
            val stripTop = cursorY
            val stripBottom = stripTop + 116f

            val cardBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxSurface }
            val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldSoft
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }

            if (hasNative && hasPosting) {
                val leftBox = RectF(stripLeft, stripTop, stripLeft + colWidth, stripBottom)
                val rightBox = RectF(stripLeft + colWidth + colGap, stripTop, stripRight, stripBottom)
                drawTwoLineInfoBox(
                    canvas = canvas,
                    rect = leftBox,
                    boxPaint = cardBoxPaint,
                    borderPaint = cardBorderPaint,
                    label = if (isGu) "🏡 મૂળ ગામ" else "🏡 Native Village",
                    value = info.nativeVillage,
                    labelColor = mutedInk,
                    valueColor = darkInk,
                    typeface = sansTypeface
                )
                drawTwoLineInfoBox(
                    canvas = canvas,
                    rect = rightBox,
                    boxPaint = cardBoxPaint,
                    borderPaint = cardBorderPaint,
                    label = if (isGu) "📍 ફરજનું સ્થળ" else "📍 Current Posting",
                    value = info.postingLocation,
                    labelColor = mutedInk,
                    valueColor = darkInk,
                    typeface = sansTypeface
                )
            } else {
                val fullBox = RectF(stripLeft, stripTop, stripRight, stripBottom)
                val label = if (hasNative) {
                    if (isGu) "🏡 મૂળ ગામ" else "🏡 Native Village"
                } else {
                    if (isGu) "📍 ફરજનું સ્થળ" else "📍 Current Posting"
                }
                val value = info.nativeVillage.ifBlank { info.postingLocation }
                drawTwoLineInfoBox(
                    canvas = canvas,
                    rect = fullBox,
                    boxPaint = cardBoxPaint,
                    borderPaint = cardBorderPaint,
                    label = label,
                    value = value,
                    labelColor = mutedInk,
                    valueColor = darkInk,
                    typeface = sansTypeface
                )
            }
            cursorY = stripBottom + 24f
        }

        // 8. Structured Posting / Workplace Summary Pill (Beat/Round/Range/Division or Hospital/Office/Station)
        val postingSummary = info.buildPostingSummaryLine(isGu)
        if (postingSummary.isNotBlank()) {
            val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sageGreen
                textSize = 27f
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            }
            val maxSumW = width - 220
            val sumLayout = StaticLayout.Builder
                .obtain(postingSummary, 0, postingSummary.length, summaryPaint, maxSumW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            val sumRect = RectF(98f, cursorY, width - 98f, cursorY + sumLayout.height + 34f)
            canvas.drawRoundRect(sumRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageTint })
            canvas.save()
            canvas.translate(width / 2f - maxSumW / 2f, sumRect.top + 17f)
            sumLayout.draw(canvas)
            canvas.restore()
            cursorY = sumRect.bottom + 22f
        }

        // 9. Optional Achievement Highlight Note
        if (info.achievementNote.isNotBlank() && cursorY < height - 210f) {
            val detailsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 26f
                typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            }
            drawCenteredWrappedText(
                canvas,
                info.achievementNote.take(140),
                detailsPaint,
                width - 210,
                width / 2f,
                cursorY,
                2
            )
        }

        // 10. Clean Footer Crest Strip
        val footerRect = RectF(96f, height - 150f, width - 96f, height - 82f)
        canvas.drawRoundRect(
            footerRect,
            18f,
            18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(18, 30, 70, 53) }
        )
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageGreen
            textSize = 26f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "BAGLA PARIVAR • બગલા પરિવાર ડિજિટલ પરિવાર" else "BAGLA PARIVAR • Digital Family Directory",
            width / 2f,
            footerRect.centerY() + 9f,
            footerPaint
        )

        return bitmap
    }

    private fun drawTwoLineInfoBox(
        canvas: Canvas,
        rect: RectF,
        boxPaint: Paint,
        borderPaint: Paint,
        label: String,
        value: String,
        labelColor: Int,
        valueColor: Int,
        typeface: Typeface
    ) {
        canvas.drawRoundRect(rect, 20f, 20f, boxPaint)
        canvas.drawRoundRect(rect, 20f, 20f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = 24f
            this.typeface = Typeface.create(typeface, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(label, rect.centerX(), rect.top + 42f, labelPaint)

        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = 30f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val maxValW = (rect.width() - 28f).toInt().coerceAtLeast(100)
        val valLayout = StaticLayout.Builder
            .obtain(value, 0, value.length, valuePaint, maxValW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(rect.centerX() - maxValW / 2f, rect.top + 56f)
        valLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawCornerAccent(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(cx, cy - 10f)
            lineTo(cx + 10f, cy)
            lineTo(cx, cy + 10f)
            lineTo(cx - 10f, cy)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawCenteredWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        maxWidth: Int,
        centerX: Float,
        topY: Float,
        maxLines: Int
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setIncludePad(true)
            .build()
        canvas.save()
        canvas.translate(centerX - maxWidth / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
        return topY + layout.height
    }

    private fun loadAvatarBitmap(context: Context, uriString: String): Bitmap? {
        return ContactAndExportHelpers.decodeSafeImageBitmap(
            context = context,
            rawUri = uriString,
            allowRemoteHttps = true
        )
    }

    fun departmentEmojiFor(category: String): String =
        FamilyPrideMetadata.departmentEmoji(category)
}
