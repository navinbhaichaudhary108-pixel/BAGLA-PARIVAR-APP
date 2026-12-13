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
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and saves/shares a crisp high-resolution (1080x620) PNG Digital Business Visiting Card
 * for any listing in the Bagla Parivar Business Directory.
 */
object BusinessVisitingCardExporter {

    fun exportAndSaveVisitingCardPng(
        context: Context,
        business: FamilyBusiness,
        displayTitle: String,
        displaySubtitle: String,
        displayCategory: String,
        displayOwner: String,
        displayPhone: String,
        displayAddress: String,
        displayHours: String,
        displayDescription: String,
        displayRatingBadge: String = "",
        displayExperienceBadge: String = "",
        language: AppLanguage,
        shareAfterSave: Boolean = false
    ): Result<String> = runCatching {
        val width = 1080
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Warm Cream Luxury Card Background + Subtle Border
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#FDFBF7"),
                    Color.parseColor("#F7F3E9"),
                    Color.parseColor("#EFE8D8")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val cardRect = RectF(16f, 16f, width - 16f, height - 16f)
        canvas.drawRoundRect(cardRect, 34f, 34f, bgPaint)

        // 2. Royal Maroon Top Accent Header Strip
        val headerRect = RectF(16f, 16f, width - 16f, 176f)
        val headerPath = Path().apply {
            addRoundRect(
                headerRect,
                floatArrayOf(34f, 34f, 34f, 34f, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
        }
        val maroonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), 0f,
                Color.parseColor("#4F0916"),
                Color.parseColor("#721022"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(headerPath, maroonPaint)

        // Gold hairline below maroon header
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9A520")
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(16f, 176f, width - 16f, 176f, goldPaint)
        canvas.drawRoundRect(cardRect, 34f, 34f, goldPaint)

        // 3. Circular Owner / Business DP Portrait on Left of Header
        val avatarCx = 114f
        val avatarCy = 96f
        val avatarRadius = 56f
        runCatching {
            val rawBmp = decodeBusinessAvatarBitmap(context, business.logoUri)
                ?: BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_business_owner_avatar_1797129174499
                )
            if (rawBmp != null) {
                canvas.save()
                val clipPath = Path().apply {
                    addCircle(avatarCx, avatarCy, avatarRadius, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                val dst = RectF(
                    avatarCx - avatarRadius,
                    avatarCy - avatarRadius,
                    avatarCx + avatarRadius,
                    avatarCy + avatarRadius
                )
                canvas.drawBitmap(rawBmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
                rawBmp.recycle()
            }
        }
        val avatarBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2C94C")
            strokeWidth = 4.5f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius, avatarBorder)

        // Verified green check dot on avatar
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E7E3E") }
        val badgeWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 3.5f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(avatarCx + 40f, avatarCy + 40f, 16f, badgeFill)
        canvas.drawCircle(avatarCx + 40f, avatarCy + 40f, 16f, badgeWhite)

        // 4. Header Title & Subtitle
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2C94C")
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            if (language == AppLanguage.GUJARATI) "બગલા પરિવાર • ડિજિટલ વિઝિટિંગ કાર્ડ" else "BAGLA PARIVAR • DIGITAL VISITING CARD",
            194f,
            58f,
            tagPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(displayTitle.take(44), 194f, 108f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDECC8")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText(displaySubtitle.take(58), 194f, 146f, subPaint)

        // 5. Category Pill
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFE8D8") }
        val pillRect = RectF(56f, 202f, width - 56f, 254f)
        canvas.drawRoundRect(pillRect, 26f, 26f, pillBg)
        val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#721022")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(displayCategory.take(64), 80f, 236f, catPaint)

        // 6. Structured Bold Metadata Rows
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B3530")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val rows = listOf(
            (if (language == AppLanguage.GUJARATI) "માલિક:" else "Owner:") to displayOwner,
            (if (language == AppLanguage.GUJARATI) "મોબાઈલ:" else "Mobile:") to displayPhone,
            (if (language == AppLanguage.GUJARATI) "સરનામું:" else "Address:") to displayAddress,
            (if (language == AppLanguage.GUJARATI) "સમય:" else "Hours:") to displayHours
        )
        var y = 304f
        rows.forEach { (label, value) ->
            if (value.isNotBlank()) {
                canvas.drawText(label, 62f, y, labelPaint)
                canvas.drawText(value.take(56), 210f, y, valPaint)
                y += 48f
            }
        }

        // 7. Divider + Service Description
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DFD6C3")
            strokeWidth = 2f
        }
        canvas.drawLine(56f, 496f, width - 56f, 496f, divPaint)

        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#374151")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val descChunks = displayDescription.chunked(68).take(2)
        var dy = 536f
        descChunks.forEach { chunk ->
            canvas.drawText(chunk, 62f, dy, descPaint)
            dy += 34f
        }

        // Footer verified green strip (fully dynamic)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E7E3E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerParts = buildList {
            add(if (language == AppLanguage.GUJARATI) "✔ વેરિફાઇડ બિઝનેસ" else "✔ Verified Business")
            if (displayRatingBadge.isNotBlank()) add("★ $displayRatingBadge")
            if (displayExperienceBadge.isNotBlank()) add(displayExperienceBadge)
        }
        canvas.drawText(
            footerParts.joinToString("  •  "),
            62f,
            604f,
            footerPaint
        )

        val safeName = business.businessName
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "BaglaBusiness" }
            .take(28)
        val fileName = "BaglaParivar_VisitingCard_${safeName}_${System.currentTimeMillis() % 10000}.png"

        // Save directly to Gallery (Pictures/BaglaParivar) on Android 10+ and also cache for sharing
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cacheFile = File(cacheDir, fileName)
        FileOutputStream(cacheFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        var savedToGallery = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BaglaParivar")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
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
        bitmap.recycle()

        if (shareAfterSave || !savedToGallery) {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                if (language == AppLanguage.GUJARATI) "વિઝિટિંગ કાર્ડ સેવ / શેર કરો" else "Save / Share Visiting Card"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }

        if (savedToGallery) {
            if (language == AppLanguage.GUJARATI) "વિઝિટિંગ કાર્ડ ગેલેરીમાં ડાઉનલોડ થયું!" else "Visiting card downloaded to Gallery!"
        } else {
            if (language == AppLanguage.GUJARATI) "વિઝિટિંગ કાર્ડ તૈયાર છે!" else "Visiting card ready!"
        }
    }

    private fun decodeBusinessAvatarBitmap(context: Context, rawUri: String): Bitmap? {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            when {
                trimmed.startsWith("data:image/", ignoreCase = true) && trimmed.contains(";base64,") -> {
                    val payload = trimmed.substringAfter(";base64,")
                    val bytes = Base64.decode(payload, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                trimmed.startsWith("content://", ignoreCase = true) ||
                    trimmed.startsWith("file://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                else -> null
            }
        }.getOrNull()
    }
}
