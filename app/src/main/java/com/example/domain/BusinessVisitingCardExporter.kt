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
import android.graphics.RadialGradient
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
 * Generates and saves/shares an ultra-luxurious high-resolution (1200x720) VVIP Emerald & Gold
 * PNG Digital Business Visiting Card with scannable vCard QR code and zero interactive buttons.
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
        ownerPhotoUri: String = ""
    ): Result<String> = runCatching {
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

        val goldLight = Color.parseColor("#F8D988")
        val goldDeep = Color.parseColor("#C69320")
        val champagneGold = Color.parseColor("#FCE196")
        val offWhite = Color.parseColor("#EAF3EE")

        // 1. Deep Royal Emerald-Charcoal 135-degree Gradient Card Base
        val cardRect = RectF(18f, 18f, width - 18f, height - 18f)
        val cardRadius = 42f
        val clipCardPath = Path().apply {
            addRoundRect(cardRect, cardRadius, cardRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipCardPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    Color.parseColor("#0D281E"),
                    Color.parseColor("#1B4332"),
                    Color.parseColor("#0B1F17")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, bgPaint)

        // Subtle warm top-right luxury gold radial ambient sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.85f, height * 0.14f, width * 0.55f,
                intArrayOf(Color.argb(30, 248, 217, 136), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cardRect, sheenPaint)

        // Subtle diagonal gold guilloche / diamond lattice watermark pattern
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(16, 248, 217, 136)
            strokeWidth = 1.4f
            style = Paint.Style.STROKE
        }
        val step = 54f
        var offset = -height.toFloat()
        while (offset < width + height) {
            canvas.drawLine(offset, 0f, offset + height, height.toFloat(), watermarkPaint)
            canvas.drawLine(offset + height, 0f, offset, height.toFloat(), watermarkPaint)
            offset += step
        }
        canvas.restore()

        // 2. Dual-Layer Metallic Antique-Gold Frame + Royal Corner Ornaments
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(goldLight, goldDeep, goldLight),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, outerBorderPaint)

        val innerInset = 14f
        val innerRect = RectF(
            cardRect.left + innerInset,
            cardRect.top + innerInset,
            cardRect.right - innerInset,
            cardRect.bottom - innerInset
        )
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            shader = LinearGradient(
                innerRect.left, innerRect.top, innerRect.right, innerRect.bottom,
                intArrayOf(
                    Color.argb(150, 248, 217, 136),
                    Color.argb(120, 198, 147, 32),
                    Color.argb(150, 248, 217, 136)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(innerRect, cardRadius - 10f, cardRadius - 10f, innerBorderPaint)

        drawRoyalCornerOrnaments(canvas, innerRect, goldLight)

        // 3. Executive Header Bar: Crown + Brand Title (Top-Left) & Gold-Rimmed Verified Seal (Top-Right)
        val contentLeft = 64f
        val contentRight = width - 64f
        drawMiniCrown(canvas, contentLeft + 14f, 76f, 24f, goldLight)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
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

        // Top-right gold-rimmed "✓ વેરિફાઇડ" seal pill
        val verifiedText = if (isGu) "✓  વેરિફાઇડ" else "✓  Verified"
        val verifiedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF8E7")
            textSize = 21f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
        }
        val verTextW = verifiedTextPaint.measureText(verifiedText)
        val verPillRect = RectF(contentRight - verTextW - 44f, 54f, contentRight, 98f)
        val verFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 10, 32, 23)
        }
        val verStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            shader = LinearGradient(
                verPillRect.left, verPillRect.top, verPillRect.right, verPillRect.bottom,
                goldLight, goldDeep, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(verPillRect, 22f, 22f, verFillPaint)
        canvas.drawRoundRect(verPillRect, 22f, 22f, verStrokePaint)
        canvas.drawText(verifiedText, verPillRect.left + 22f, 83f, verifiedTextPaint)

        // 4. Business Identity Row: Luminous Gold-Ringed Circular Emblem + Serif Business Name + Proprietor + Category Pill
        val avatarCx = contentLeft + 68f
        val avatarCy = 196f
        val avatarRadius = 64f

        // Subtle outer glow around logo ring
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                avatarCx, avatarCy, avatarRadius + 18f,
                intArrayOf(Color.argb(85, 248, 217, 136), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius + 18f, glowPaint)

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
                canvas.drawColor(Color.WHITE)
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
            strokeWidth = 5.5f
            shader = LinearGradient(
                avatarCx - avatarRadius, avatarCy - avatarRadius,
                avatarCx + avatarRadius, avatarCy + avatarRadius,
                goldLight, goldDeep, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius, ringPaint)

        val identityLeft = avatarCx + avatarRadius + 30f
        val identityMaxW = contentRight - identityLeft

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(serifFont, Typeface.BOLD)
        }
        val titleEllipsized = ellipsizeLine(displayTitle, titlePaint, identityMaxW)
        canvas.drawText(titleEllipsized, identityLeft, 174f, titlePaint)

        val formattedOwner = VCardQrHelper.formatProprietorName(displayOwner)
        val ownerHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = champagneGold
            textSize = 27f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
        }
        if (formattedOwner.isNotBlank()) {
            canvas.drawText(
                ellipsizeLine(formattedOwner, ownerHeaderPaint, identityMaxW),
                identityLeft,
                214f,
                ownerHeaderPaint
            )
        }

        // Category Tag Pill
        val cleanCategory = displayCategory.trim().ifBlank { displaySubtitle.trim() }
        if (cleanCategory.isNotBlank()) {
            val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFF8E7")
                textSize = 21f
                typeface = Typeface.create(sansFont, Typeface.BOLD)
            }
            val catText = ellipsizeLine(cleanCategory, catPaint, identityMaxW - 36f)
            val catW = catPaint.measureText(catText)
            val catPillRect = RectF(identityLeft, 232f, identityLeft + catW + 34f, 270f)
            val catBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 11, 36, 26)
            }
            val catStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.argb(145, 248, 217, 136)
            }
            canvas.drawRoundRect(catPillRect, 19f, 19f, catBgPaint)
            canvas.drawRoundRect(catPillRect, 19f, 19f, catStrokePaint)
            canvas.drawText(catText, catPillRect.left + 17f, 258f, catPaint)
        }

        // 5. Thin Horizontal Gold Gradient Divider below Header
        val dividerY = 304f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.2f
            shader = LinearGradient(
                contentLeft, dividerY, contentRight, dividerY,
                intArrayOf(Color.TRANSPARENT, goldLight, goldDeep, goldLight, Color.TRANSPARENT),
                floatArrayOf(0f, 0.12f, 0.5f, 0.88f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(contentLeft, dividerY, contentRight, dividerY, dividerPaint)

        // 6. Structured 2-Column Body: Left 70% Icon-Led Contact Grid + Right 30% Scannable Gold-Framed vCard QR
        val qrBoxSize = 224f
        val qrRight = contentRight - 8f
        val qrLeft = qrRight - qrBoxSize
        val qrTop = 336f
        val leftColMaxW = (qrLeft - contentLeft - 38f).coerceAtLeast(360f)

        val contactPrimaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 27f
            typeface = Typeface.create(sansFont, Typeface.BOLD)
        }
        val phonePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = champagneGold
            textSize = 29f
            typeface = Typeface.create(interFont, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        val contactBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = offWhite
            textSize = 25f
            typeface = Typeface.create(sansFont, Typeface.NORMAL)
        }
        val iconCircleBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(36, 248, 217, 136)
        }
        val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
            strokeWidth = 2.4f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
            style = Paint.Style.FILL
        }

        var rowY = 368f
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
        if (displayHours.isNotBlank()) {
            val hoursText = "${if (isGu) "સમય" else "Hours"}: $displayHours"
            drawContactIcon(canvas, contentLeft + 18f, rowY - 9f, 18f, ContactGlyph.CLOCK, iconCircleBg, iconStrokePaint, iconFillPaint)
            canvas.drawText(ellipsizeLine(hoursText, contactBodyPaint, leftColMaxW - 48f), textX, rowY, contactBodyPaint)
        }

        // Right 30% Column: Crisp White-Backed Rounded Gold-Framed vCard QR Code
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
        val qrCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val qrCardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            shader = LinearGradient(
                qrRect.left, qrRect.top, qrRect.right, qrRect.bottom,
                goldLight, goldDeep, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(qrRect, 22f, 22f, qrCardBg)
        canvas.drawRoundRect(qrRect, 22f, 22f, qrCardBorder)

        val qrBmp = VCardQrHelper.generateQrBitmap(
            payload = vCardPayload,
            sizePx = 400,
            darkColor = Color.parseColor("#0B1F17"),
            lightColor = Color.WHITE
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
            color = champagneGold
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

        // 7. Clean Export-Only Footer Strip (Zero Interactive Buttons)
        val footerDividerY = height - 96f
        canvas.drawLine(contentLeft, footerDividerY, contentRight, footerDividerY, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldLight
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
        canvas.drawText(footerText, width / 2f, height - 54f, footerPaint)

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
                if (isGu) "વિઝિટિંગ કાર્ડ સેવ / શેર કરો" else "Save / Share Visiting Card"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }

        if (savedToGallery) {
            if (isGu) "વિઝિટિંગ કાર્ડ ગેલેરીમાં ડાઉનલોડ થયું!" else "Visiting card downloaded to Gallery!"
        } else {
            if (isGu) "વિઝિટિંગ કાર્ડ તૈયાર છે!" else "Visiting card ready!"
        }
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

    private fun drawRoyalCornerOrnaments(canvas: Canvas, rect: RectF, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(185, Color.red(color), Color.green(color), Color.blue(color))
            strokeWidth = 2.6f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val inset = 14f
        val len = 26f
        val l = rect.left + inset
        val t = rect.top + inset
        val r = rect.right - inset
        val b = rect.bottom - inset

        // Top-left
        canvas.drawLine(l, t + len, l, t, paint)
        canvas.drawLine(l, t, l + len, t, paint)
        canvas.drawCircle(l + 7f, t + 7f, 2.5f, dotPaint)
        // Top-right
        canvas.drawLine(r - len, t, r, t, paint)
        canvas.drawLine(r, t, r, t + len, paint)
        canvas.drawCircle(r - 7f, t + 7f, 2.5f, dotPaint)
        // Bottom-left
        canvas.drawLine(l, b - len, l, b, paint)
        canvas.drawLine(l, b, l + len, b, paint)
        canvas.drawCircle(l + 7f, b - 7f, 2.5f, dotPaint)
        // Bottom-right
        canvas.drawLine(r - len, b, r, b, paint)
        canvas.drawLine(r, b, r, b - len, paint)
        canvas.drawCircle(r - 7f, b - 7f, 2.5f, dotPaint)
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
