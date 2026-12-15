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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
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
import java.net.URL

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
                // Fallback to system share sheet so user can save on older Android versions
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
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        val caption = buildString {
            appendLine(if (isGu) "🏆 બગલા પરિવારનું ગૌરવ • Family Pride" else "🏆 Bagla Parivar • Family Pride")
            appendLine("✨ ${record.displayTitle(language)}")
            if (record.subtitle.isNotBlank()) appendLine("🎖️ ${record.subtitle}")
            if (record.category.isNotBlank()) appendLine("🏛️ ${record.category}")
            if (record.location.isNotBlank()) appendLine("📍 ${record.location}")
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
        val width = 1080
        val height = 1280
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

        // Subtle corner diamond accents
        drawCornerAccent(canvas, 84f, 84f, antiqueGold)
        drawCornerAccent(canvas, width - 84f, 84f, antiqueGold)
        drawCornerAccent(canvas, 84f, height - 84f, antiqueGold)
        drawCornerAccent(canvas, width - 84f, height - 84f, antiqueGold)

        // 3. Top Royal Sage-Green Header Crest Pill
        val headerPillRect = RectF(160f, 96f, width - 160f, 176f)
        val headerPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageGreen
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(headerPillRect, 40f, 40f, headerPillPaint)
        canvas.drawRoundRect(headerPillRect, 40f, 40f, innerBorder)

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 31f
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headerLabel = "બગલા પરિવારનું ગૌરવ • Family Pride"
        canvas.drawText(headerLabel, width / 2f, headerPillRect.centerY() + 11f, headerTextPaint)

        // 4. Circular Member Portrait with Antique-Gold Ring (#C5A059)
        val avatarCenterX = width / 2f
        val avatarCenterY = 365f
        val avatarRadius = 132f

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 197, 160, 89)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(avatarCenterX, avatarCenterY, avatarRadius + 20f, haloPaint)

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
            val fallbackCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sageGreen
                style = Paint.Style.FILL
            }
            canvas.drawCircle(avatarCenterX, avatarCenterY, avatarRadius, fallbackCirclePaint)
            val initials = record.displayTitle(language)
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().toString().uppercase() }
                .ifBlank { "BP" }
            val initialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 82f
                typeface = Typeface.create(serifTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(initials, avatarCenterX, avatarCenterY + 28f, initialPaint)
        }
        canvas.drawCircle(avatarCenterX, avatarCenterY, avatarRadius, goldRingPaint)

        // Small Verified Royal Sage Badge at bottom-right of avatar
        if (record.verified) {
            val badgeX = avatarCenterX + avatarRadius * 0.72f
            val badgeY = avatarCenterY + avatarRadius * 0.72f
            canvas.drawCircle(badgeX, badgeY, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(badgeX, badgeY, 21f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen })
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
        var cursorY = 562f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 54f
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
        }
        val displayName = record.displayTitle(language).ifBlank {
            if (isGu) "પરિવારનું રત્ન" else "Family Pride Member"
        }
        cursorY = drawCenteredWrappedText(canvas, displayName, namePaint, width - 170, width / 2f, cursorY, 2)
        cursorY += 26f

        // 6. Department Pill
        if (record.category.isNotBlank()) {
            val deptLabel = "${departmentEmojiFor(record.category)} ${record.category}"
            val deptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sageGreen
                textSize = 32f
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val pillWidth = (deptPaint.measureText(deptLabel) + 74f).coerceIn(280f, width - 170f)
            val pillRect = RectF(
                (width - pillWidth) / 2f,
                cursorY,
                (width + pillWidth) / 2f,
                cursorY + 66f
            )
            canvas.drawRoundRect(pillRect, 33f, 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageTint })
            canvas.drawRoundRect(
                pillRect,
                33f,
                33f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = sageGreen
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                }
            )
            canvas.drawText(deptLabel, width / 2f, pillRect.centerY() + 11f, deptPaint)
            cursorY += 102f
        }

        // 7. Designation (હોદ્દો)
        if (record.subtitle.isNotBlank()) {
            val desigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = darkInk
                textSize = 38f
                typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            }
            cursorY = drawCenteredWrappedText(canvas, record.subtitle, desigPaint, width - 180, width / 2f, cursorY, 2)
            cursorY += 22f
        }

        // 8. Village (📍 ગામ)
        if (record.location.isNotBlank()) {
            val villagePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 33f
                typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            }
            val villageText = "📍 ${record.location}"
            cursorY = drawCenteredWrappedText(canvas, villageText, villagePaint, width - 190, width / 2f, cursorY, 2)
            cursorY += 26f
        }

        // 9. Optional Short Achievement Highlight Note
        if (record.details.isNotBlank()) {
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = goldSoft
                strokeWidth = 2f
            }
            canvas.drawLine(width * 0.30f, cursorY, width * 0.70f, cursorY, dividerPaint)
            cursorY += 26f

            val detailsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedInk
                textSize = 28f
                typeface = Typeface.create(sansTypeface, Typeface.NORMAL)
            }
            drawCenteredWrappedText(
                canvas,
                record.details.take(140),
                detailsPaint,
                width - 210,
                width / 2f,
                cursorY,
                3
            )
        }

        // 10. Clean Footer Crest Strip
        val footerRect = RectF(96f, height - 154f, width - 96f, height - 86f)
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
        if (uriString.isBlank()) return null
        return runCatching {
            when {
                uriString.startsWith("http://") || uriString.startsWith("https://") -> {
                    URL(uriString).openStream().use { BitmapFactory.decodeStream(it) }
                }
                else -> {
                    val uri = Uri.parse(uriString)
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }
            }
        }.getOrNull()
    }

    fun departmentEmojiFor(category: String): String {
        val lower = category.lowercase()
        return when {
            lower.contains("forest") || lower.contains("ફોરેસ્ટ") || lower.contains("વન") -> "🌳"
            lower.contains("police") || lower.contains("પોલીસ") || lower.contains("psi") -> "👮"
            lower.contains("government") || lower.contains("સરકારી") || lower.contains("ias") || lower.contains("gpsc") -> "🏛️"
            lower.contains("doctor") || lower.contains("ડૉક્ટર") || lower.contains("medical") -> "🩺"
            lower.contains("lawyer") || lower.contains("ca") || lower.contains("વકીલ") -> "⚖️"
            lower.contains("engineer") || lower.contains("એન્જિનિયર") -> "⚙️"
            lower.contains("teacher") || lower.contains("શિક્ષક") -> "📚"
            lower.contains("sport") || lower.contains("રમત") -> "🏅"
            else -> "🏆"
        }
    }
}
