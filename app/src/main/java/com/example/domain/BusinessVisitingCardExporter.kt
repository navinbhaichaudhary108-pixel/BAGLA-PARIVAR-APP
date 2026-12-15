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
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and saves/shares a high-resolution (1200x720) theme-matched luxury PNG Digital
 * Business Visiting Card with matte cotton-linen paper texture, single refined hairline border,
 * scannable ivory-framed vCard QR code, and clean directory footer strip (zero interactive buttons).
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
        shareAfterSave: Boolean = false,
        ownerPhotoUri: String = "",
        theme: VisitingCardTheme = VisitingCardTheme.WARM_SANDSTONE
    ): Result<String> = runCatching {
        val isGu = language == AppLanguage.GUJARATI
        val bitmap = renderVisitingCardBitmap(
            context = context,
            business = business,
            displayTitle = displayTitle,
            displaySubtitle = displaySubtitle,
            displayCategory = displayCategory,
            displayOwner = displayOwner,
            displayPhone = displayPhone,
            displayAddress = displayAddress,
            displayHours = displayHours,
            language = language,
            ownerPhotoUri = ownerPhotoUri,
            theme = theme
        )

        val safeName = business.businessName
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "BaglaBusiness" }
            .take(28)
        val fileName = "BaglaParivar_VisitingCard_${safeName}_${theme.id}_${System.currentTimeMillis() % 10000}.png"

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
                if (isGu) "વિઝિટિંગ કાર્ડ સેવ / શેર કરો" else "Save / Share Visiting Card"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }

        if (savedToGallery) {
            if (isGu) "વિઝિટિંગ કાર્ડ (${theme.labelGu}) ગેલેરીમાં ડાઉનલોડ થયું!" else "Visiting card (${theme.labelEn}) downloaded to Gallery!"
        } else {
            if (isGu) "વિઝિટિંગ કાર્ડ (${theme.labelGu}) તૈયાર છે!" else "Visiting card (${theme.labelEn}) ready!"
        }
    }

    internal fun renderVisitingCardBitmap(
        context: Context,
        business: FamilyBusiness,
        displayTitle: String,
        displaySubtitle: String,
        displayCategory: String,
        displayOwner: String,
        displayPhone: String,
        displayAddress: String,
        displayHours: String,
        language: AppLanguage,
        ownerPhotoUri: String = "",
        theme: VisitingCardTheme = VisitingCardTheme.WARM_SANDSTONE
    ): Bitmap {
        val isGu = language == AppLanguage.GUJARATI
        val width = 1200
        val height = 720
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Load bundled Notion & Royal Serif fonts with safe system fallback
        val serifFont = runCatching {
            ResourcesCompat.getFont(
                context,
                if (isGu) R.font.noto_serif_gujarati else R.font.lora
            )
        }.getOrNull() ?: Typeface.SERIF
        val sansFont = runCatching {
            ResourcesCompat.getFont(
                context,
                if (isGu) R.font.noto_sans_gujarati else R.font.inter
            )
        }.getOrNull() ?: Typeface.SANS_SERIF
        val interFont = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val bgStart = theme.bgStartArgb.toInt()
        val bgEnd = theme.bgEndArgb.toInt()
        val hairlineBorderColor = theme.borderArgb.toInt()
        val primaryTextColor = theme.primaryTextArgb.toInt()
        val secondaryTextColor = theme.secondaryTextArgb.toInt()
        val accentColor = theme.accentArgb.toInt()
        val badgeBgColor = theme.badgeBgArgb.toInt()
        val badgeTextColor = theme.badgeTextArgb.toInt()
        val iconCircleBgColor = theme.iconCircleBgArgb.toInt()
        val iconTintColor = theme.iconTintArgb.toInt()
        val qrContainerBgColor = theme.qrContainerBgArgb.toInt()
        val qrDarkColor = theme.qrDarkArgb.toInt()
        val textureBaseColor = theme.paperTextureArgb.toInt()

        // 1. Tactile Theme Gradient Base (Clipped to Rounded Card)
        val cardRect = RectF(18f, 18f, width - 18f, height - 18f)
        val cardRadius = 38f
        val clipCardPath = Path().apply {
            addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipCardPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                bgStart, bgEnd, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, bgPaint)

        // Subtle matte cotton-linen paper texture (~4% opacity) — zero diagonal grid, zero L-brackets
        val tr = Color.red(textureBaseColor)
        val tg = Color.green(textureBaseColor)
        val tb = Color.blue(textureBaseColor)
        val fiberHPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(10, tr, tg, tb)
            strokeWidth = 1.2f
            style = Paint.Style.STROKE
        }
        val fiberVPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(8, tr, tg, tb)
            strokeWidth = 1.1f
            style = Paint.Style.STROKE
        }
        var fy = cardRect.top + 8f
        var rowIdx = 0
        while (fy < cardRect.bottom) {
            val sx = if (rowIdx % 2 == 0) cardRect.left else cardRect.left + 12f
            canvas.drawLine(sx, fy, cardRect.right, fy, fiberHPaint)
            fy += 15f
            rowIdx++
        }
        var fx = cardRect.left + 10f
        while (fx < cardRect.right) {
            canvas.drawLine(fx, cardRect.top, fx, cardRect.bottom, fiberVPaint)
            fx += 24f
        }
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(11, tr, tg, tb)
            style = Paint.Style.FILL
        }
        var seed = 1337
        repeat(160) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val gx = cardRect.left + ((seed % 1000) / 1000f) * cardRect.width()
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val gy = cardRect.top + ((seed % 1000) / 1000f) * cardRect.height()
            canvas.drawCircle(gx, gy, 1.5f, grainPaint)
        }
        canvas.restore()

        // 2. Single Refined Hairline Border (No artificial L-brackets or double inner frame)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = hairlineBorderColor
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

        // 3. Executive Header Bar: Emblem + Brand Title (Top-Left) & Refined Verified Seal (Top-Right)
        val contentLeft = 64f
        val contentRight = width - 64f
        drawMiniCrown(canvas, contentLeft + 14f, 76f, 24f, accentColor)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 23f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        canvas.drawText(
            if (isGu) "બગલા પરિવાર • બિઝનેસ કાર્ડ" else "BAGLA PARIVAR • BUSINESS CARD",
            contentLeft + 38f,
            84f,
            brandPaint
        )

        val verifiedText = if (isGu) "✓  વેરિફાઇડ" else "✓  Verified"
        val verifiedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeTextColor
            textSize = 21f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
        }
        val verTextW = verifiedTextPaint.measureText(verifiedText)
        val verPillRect = RectF(contentRight - verTextW - 44f, 54f, contentRight, 98f)
        val verFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeBgColor
        }
        val verStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = Color.argb(195, Color.red(hairlineBorderColor), Color.green(hairlineBorderColor), Color.blue(hairlineBorderColor))
        }
        canvas.drawRoundRect(verPillRect, 22f, 22f, verFillPaint)
        canvas.drawRoundRect(verPillRect, 22f, 22f, verStrokePaint)
        canvas.drawText(verifiedText, verPillRect.left + 22f, 83f, verifiedTextPaint)

        // 4. Business Identity Row: Ringed Circular Emblem + Serif Business Name + Category Pill
        // (Proprietor name appears ONLY ONCE in the contact grid below next to the person icon)
        val avatarCx = contentLeft + 66f
        val avatarCy = 192f
        val avatarRadius = 62f

        val avatarUri = business.logoUri.ifBlank { ownerPhotoUri }
        runCatching {
            val rawBmp = decodeBusinessAvatarBitmap(context, avatarUri)
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_bagla_family_emblem)
            if (rawBmp != null) {
                canvas.save()
                val clipPath = Path().apply {
                    addCircle(avatarCx, avatarCy, avatarRadius, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawColor(qrContainerBgColor)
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
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            color = hairlineBorderColor
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius, ringPaint)

        val identityLeft = avatarCx + avatarRadius + 30f
        val identityMaxW = contentRight - identityLeft

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textSize = 45f
            typeface = Typeface.create(serifFont, Typeface.BOLD)
        }
        val titleEllipsized = ellipsizeLine(displayTitle, titlePaint, identityMaxW)
        canvas.drawText(titleEllipsized, identityLeft, 184f, titlePaint)

        // Category Tag Pill cleanly positioned below title
        val cleanCategory = displayCategory.trim().ifBlank { displaySubtitle.trim() }
        if (cleanCategory.isNotBlank()) {
            val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeTextColor
                textSize = 21f
                typeface = Typeface.create(sansFont, Typeface.BOLD)
            }
            val catText = ellipsizeLine(cleanCategory, catPaint, identityMaxW - 36f)
            val catW = catPaint.measureText(catText)
            val catPillRect = RectF(identityLeft, 206f, identityLeft + catW + 34f, 244f)
            val catBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeBgColor
            }
            val catStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.argb(175, Color.red(hairlineBorderColor), Color.green(hairlineBorderColor), Color.blue(hairlineBorderColor))
            }
            canvas.drawRoundRect(catPillRect, 19f, 19f, catBgPaint)
            canvas.drawRoundRect(catPillRect, 19f, 19f, catStrokePaint)
            canvas.drawText(catText, catPillRect.left + 17f, 232f, catPaint)
        }

        // 5. Refined Horizontal Hairline Divider
        val dividerY = 294f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.8f
            shader = LinearGradient(
                contentLeft, dividerY, contentRight, dividerY,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(175, Color.red(hairlineBorderColor), Color.green(hairlineBorderColor), Color.blue(hairlineBorderColor)),
                    Color.argb(175, Color.red(hairlineBorderColor), Color.green(hairlineBorderColor), Color.blue(hairlineBorderColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.10f, 0.90f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(contentLeft, dividerY, contentRight, dividerY, dividerPaint)

        // 6. Structured 2-Column Body: Left 70% Icon-Led Contact Grid + Right 30% Ivory-Framed vCard QR
        val qrBoxSize = 224f
        val qrRight = contentRight - 8f
        val qrLeft = qrRight - qrBoxSize
        val qrTop = 328f
        val leftColMaxW = (qrLeft - contentLeft - 38f).coerceAtLeast(360f)

        val formattedOwner = VCardQrHelper.formatProprietorName(displayOwner)
        val formattedHours = VCardQrHelper.formatBusinessHours(displayHours, isGu)

        val contactPrimaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textSize = 27f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
        }
        val phonePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme.isLightPaper) primaryTextColor else accentColor
            textSize = 29f
            typeface = Typeface.create(interFont, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        val contactBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextColor
            textSize = 25f
            typeface = Typeface.create(sansFont, Typeface.NORMAL)
        }
        val iconCircleBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconCircleBgColor
        }
        val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconTintColor
            strokeWidth = 2.4f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconTintColor
            style = Paint.Style.FILL
        }

        var rowY = 362f
        val textX = contentLeft + 48f

        if (formattedOwner.isNotBlank()) {
            drawContactIcon(canvas, contentLeft + 18f, rowY - 9f, 18f, ContactGlyph.PERSON, iconCircleBg, iconStrokePaint, iconFillPaint)
            canvas.drawText(ellipsizeLine(formattedOwner, contactPrimaryPaint, leftColMaxW - 48f), textX, rowY, contactPrimaryPaint)
            rowY += 54f
        }
        if (displayPhone.isNotBlank()) {
            drawContactIcon(canvas, contentLeft + 18f, rowY - 9f, 18f, ContactGlyph.PHONE, iconCircleBg, iconStrokePaint, iconFillPaint)
            canvas.drawText(ellipsizeLine(displayPhone, phonePaint, leftColMaxW - 48f), textX, rowY, phonePaint)
            rowY += 54f
        }
        if (displayAddress.isNotBlank()) {
            drawContactIcon(canvas, contentLeft + 18f, rowY - 9f, 18f, ContactGlyph.LOCATION, iconCircleBg, iconStrokePaint, iconFillPaint)
            val addrLines = wrapTextToLines(displayAddress, contactBodyPaint, leftColMaxW - 48f, maxLines = 2)
            addrLines.forEachIndexed { idx, line ->
                canvas.drawText(line, textX, rowY + (idx * 34f), contactBodyPaint)
            }
            rowY += if (addrLines.size > 1) 82f else 54f
        }
        if (formattedHours.isNotBlank()) {
            drawContactIcon(canvas, contentLeft + 18f, rowY - 9f, 18f, ContactGlyph.CLOCK, iconCircleBg, iconStrokePaint, iconFillPaint)
            canvas.drawText(ellipsizeLine(formattedHours, contactBodyPaint, leftColMaxW - 48f), textX, rowY, contactBodyPaint)
        }

        // Right 30% Column: Clean Ivory (#FBF8F1) Container with 10dp-equivalent Rounded Corners & Delicate Rim
        val mapUrl = BusinessLocationHelper.resolveShopMapUrl(business)
        val vCardPayload = VCardQrHelper.buildBusinessVCardPayload(
            business = business,
            displayTitle = displayTitle,
            displayOwner = formattedOwner,
            displayPhone = displayPhone,
            displayAddress = displayAddress,
            mapUrl = mapUrl
        )
        val qrRect = RectF(qrLeft, qrTop, qrRight, qrTop + qrBoxSize)
        val qrCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = qrContainerBgColor }
        val qrCardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = hairlineBorderColor
        }
        canvas.drawRoundRect(qrRect, 20f, 20f, qrCardBg)
        canvas.drawRoundRect(qrRect, 20f, 20f, qrCardBorder)

        val qrBmp = VCardQrHelper.generateQrBitmap(
            payload = vCardPayload,
            sizePx = 400,
            darkColor = qrDarkColor,
            lightColor = qrContainerBgColor
        )
        if (qrBmp != null) {
            val qrPad = 14f
            val qrDst = RectF(
                qrRect.left + qrPad,
                qrRect.top + qrPad,
                qrRect.right - qrPad,
                qrRect.bottom - qrPad
            )
            val sharpPaint = Paint().apply { isFilterBitmap = false }
            canvas.drawBitmap(qrBmp, null, qrDst, sharpPaint)
            qrBmp.recycle()
        }

        val qrCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 18f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "સ્કેન કરો • vCard" else "Scan • Save Contact",
            qrRect.centerX(),
            qrRect.bottom + 28f,
            qrCaptionPaint
        )

        // 7. Clean Export-Only Footer Strip (Omits "Google Maps લોકેશન જુઓ" button)
        val footerDividerY = height - 94f
        canvas.drawLine(contentLeft, footerDividerY, contentRight, footerDividerY, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 22f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.03f
        }
        val footerText = if (isGu) {
            "બગલા પરિવાર ડિજિટલ બિઝનેસ ડિરેક્ટરી • એક પરિવાર – એક ઓળખ"
        } else {
            "Bagla Parivar Digital Business Directory • One Family – One Identity"
        }
        canvas.drawText(footerText, width / 2f, height - 52f, footerPaint)

        return bitmap
    }

    private enum class ContactGlyph { PERSON, PHONE, LOCATION, CLOCK }

    private fun drawContactIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        glyph: ContactGlyph,
        bgPaint: Paint,
        strokePaint: Paint,
        fillPaint: Paint
    ) {
        canvas.drawCircle(cx, cy, radius, bgPaint)
        when (glyph) {
            ContactGlyph.PERSON -> {
                canvas.drawCircle(cx, cy - 4.5f, 4.5f, fillPaint)
                val body = RectF(cx - 8f, cy + 2f, cx + 8f, cy + 12f)
                canvas.drawArc(body, 180f, 180f, true, fillPaint)
            }
            ContactGlyph.PHONE -> {
                val p = Path().apply {
                    moveTo(cx - 6f, cy - 7f)
                    lineTo(cx - 2f, cy - 3f)
                    quadTo(cx - 3f, cy + 1f, cx + 2f, cy + 3f)
                    lineTo(cx + 6f, cy + 6f)
                }
                canvas.drawPath(p, strokePaint)
                canvas.drawCircle(cx - 5f, cy - 6f, 2.2f, fillPaint)
                canvas.drawCircle(cx + 5.5f, cy + 5.5f, 2.2f, fillPaint)
            }
            ContactGlyph.LOCATION -> {
                canvas.drawCircle(cx, cy - 3f, 5.5f, strokePaint)
                canvas.drawCircle(cx, cy - 3f, 2f, fillPaint)
                val tip = Path().apply {
                    moveTo(cx - 4.5f, cy + 0.5f)
                    lineTo(cx, cy + 8.5f)
                    lineTo(cx + 4.5f, cy + 0.5f)
                }
                canvas.drawPath(tip, strokePaint)
            }
            ContactGlyph.CLOCK -> {
                canvas.drawCircle(cx, cy, 8f, strokePaint)
                canvas.drawLine(cx, cy, cx, cy - 4.5f, strokePaint)
                canvas.drawLine(cx, cy, cx + 3.8f, cy + 1.8f, strokePaint)
            }
        }
    }

    private fun drawMiniCrown(canvas: Canvas, cx: Float, cy: Float, size: Float, color: Int) {
        val half = size / 2f
        val path = Path().apply {
            moveTo(cx - half, cy + half * 0.45f)
            lineTo(cx - half * 0.85f, cy - half * 0.35f)
            lineTo(cx - half * 0.3f, cy + half * 0.05f)
            lineTo(cx, cy - half * 0.55f)
            lineTo(cx + half * 0.3f, cy + half * 0.05f)
            lineTo(cx + half * 0.85f, cy - half * 0.35f)
            lineTo(cx + half, cy + half * 0.45f)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
    }

    private fun ellipsizeLine(text: String, paint: TextPaint, maxWidth: Float): String {
        val clean = text.trim()
        if (paint.measureText(clean) <= maxWidth) return clean
        val ellipsis = "…"
        var end = clean.length
        while (end > 1 && paint.measureText(clean.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return clean.substring(0, end).trimEnd() + ellipsis
    }

    private fun wrapTextToLines(text: String, paint: TextPaint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    if (lines.size >= maxLines) {
                        lines[maxLines - 1] = ellipsizeLine("${lines[maxLines - 1]} $word", paint, maxWidth)
                        return lines
                    }
                    current = StringBuilder(word)
                } else {
                    lines.add(ellipsizeLine(word, paint, maxWidth))
                    if (lines.size >= maxLines) return lines
                }
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(ellipsizeLine(current.toString(), paint, maxWidth))
        }
        return lines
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
                trimmed.startsWith("content://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                else -> null
            }
        }.getOrNull()
    }
}
