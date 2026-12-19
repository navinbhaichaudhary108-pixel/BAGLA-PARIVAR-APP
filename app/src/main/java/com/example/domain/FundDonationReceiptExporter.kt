package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.ContributionVerificationStatus
import com.example.data.FundContribution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates crisp, branded "BAGLA PARIVAR" Royal Sage-Green (#1E4635) & Antique Gold (#C5A059)
 * Digital Donation Receipt Cards for WhatsApp sharing and Gallery download.
 */
object FundDonationReceiptExporter {

    private fun renderReceiptBitmap(
        contribution: FundContribution,
        campaignTitle: String,
        isGu: Boolean
    ): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm off-white background
        canvas.drawColor(android.graphics.Color.parseColor("#F5F7F5"))

        // Outer card
        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            setShadowLayer(22f, 0f, 8f, android.graphics.Color.argb(35, 30, 70, 53))
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        // Outer Royal Sage-Green border
        val greenBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = android.graphics.Color.parseColor("#1E4635")
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, greenBorder)

        // Inner Antique Gold border
        val goldInner = RectF(74f, 74f, width - 74f, height - 74f)
        val goldBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.parseColor("#C5A059")
        }
        canvas.drawRoundRect(goldInner, 28f, 28f, goldBorder)

        // Royal Sage-Green Top Header Banner
        val headerRect = RectF(74f, 74f, width - 74f, 300f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
        }
        canvas.drawRoundRect(headerRect, 28f, 28f, headerPaint)
        // Square bottom edge of header banner
        canvas.drawRect(74f, 240f, width - 74f, 300f, headerPaint)

        // Gold hairline below header
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#C5A059")
            strokeWidth = 4f
        }
        canvas.drawLine(74f, 300f, width - 74f, 300f, goldLinePaint)

        val cx = width / 2f

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#EBD9B1")
            textSize = 30f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BAGLA PARIVAR", cx, 146f, brandPaint)

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "ડિજિટલ દાન રસીદ" else "Digital Donation Receipt",
            cx,
            214f,
            headerTitlePaint
        )

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(225, 255, 255, 255)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "🙏 હાર્દિક આભાર અને શુભેચ્છા" else "🙏 With Gratitude & Blessings",
            cx,
            262f,
            subHeaderPaint
        )

        // Receipt Number & Verification Badge Row
        val receiptNo = contribution.receiptNumber.ifBlank { "BP-${contribution.id.take(6).uppercase()}" }
        val isVerified = contribution.verificationEnum() == ContributionVerificationStatus.VERIFIED

        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isVerified) android.graphics.Color.parseColor("#E8F0EC")
            else android.graphics.Color.parseColor("#FEF3C7")
        }
        val badgeRect = RectF(cx - 170f, 342f, cx + 170f, 400f)
        canvas.drawRoundRect(badgeRect, 29f, 29f, badgeBg)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isVerified) android.graphics.Color.parseColor("#1E4635")
            else android.graphics.Color.parseColor("#92400E")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isVerified) "✓ Verified Receipt" else if (isGu) "⏳ ચકાસણી બાકી" else "⏳ Pending Verification",
            cx,
            380f,
            badgeTextPaint
        )

        // Highlighted Amount Box
        val amountBox = RectF(136f, 434f, width - 136f, 594f)
        val amountBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FAF6EC")
        }
        canvas.drawRoundRect(amountBox, 26f, 26f, amountBoxPaint)
        canvas.drawRoundRect(amountBox, 26f, 26f, goldBorder)

        val amountLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#7A5C22")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "પ્રાપ્ત દાન રકમ" else "CONTRIBUTION AMOUNT",
            cx,
            484f,
            amountLabelPaint
        )

        val amountValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
            textSize = 68f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            FundraisingHelper.formatInrCurrency(contribution.amount),
            cx,
            562f,
            amountValuePaint
        )

        // Detail Rows (Bold Labels / Normal Values)
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1F2925")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rowDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E3EAE6")
            strokeWidth = 2f
        }

        val rows = buildList {
            add(
                (if (isGu) "દાતાનું નામ" else "Donor Name") to
                    contribution.displayDonorName(isGu)
            )
            add((if (isGu) "અભિયાન" else "Campaign") to campaignTitle)
            if (!contribution.anonymous && contribution.villageOrCity.isNotBlank()) {
                add((if (isGu) "ગામ / શહેર" else "Village / City") to contribution.villageOrCity)
            }
            add((if (isGu) "તારીખ" else "Date") to contribution.contributionDate)
            add((if (isGu) "રસીદ નંબર" else "Receipt No.") to receiptNo)
            if (contribution.utrNumber.isNotBlank()) {
                add((if (isGu) "UTR / ટ્રાન્ઝેક્શન નં." else "UTR / Ref No.") to contribution.utrNumber.trim())
            }
            if (contribution.note.isNotBlank()) {
                add((if (isGu) "નોંધ / સંદેશ" else "Note") to contribution.note)
            }
        }

        var y = 658f
        val leftX = 136f
        val valueX = 400f
        val valueWidth = (width - 136 - valueX.toInt()).coerceAtLeast(300)

        rows.forEachIndexed { idx, (label, value) ->
            canvas.drawText(label, leftX, y, labelPaint)
            val layout = StaticLayout.Builder
                .obtain(value, 0, value.length, valuePaint, valueWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            canvas.save()
            canvas.translate(valueX, y - 26f)
            layout.draw(canvas)
            canvas.restore()

            val rowBottom = y + (layout.height.coerceAtLeast(34)) + 16f
            if (idx < rows.lastIndex) {
                canvas.drawLine(leftX, rowBottom, width - 136f, rowBottom, rowDividerPaint)
            }
            y = rowBottom + 44f
        }

        // Footer Gratitude Line
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
            textSize = 27f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "બગલા પરિવાર • પારદર્શક ફાળો અને સેવા નિધિ"
            else "BAGLA PARIVAR • Transparent Community Fund",
            cx,
            height - 122f,
            footerPaint
        )

        return bitmap
    }

    suspend fun saveReceiptToGallery(
        context: Context,
        contribution: FundContribution,
        campaignTitle: String,
        isGu: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderReceiptBitmap(contribution, campaignTitle, isGu)
            val fileName = "BaglaParivar_Receipt_${contribution.receiptNumber.ifBlank { System.currentTimeMillis() }}.png"
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BAGLA_PARIVAR")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create MediaStore entry")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                    } ?: error("Could not open output stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                } else {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "BAGLA_PARIVAR"
                    )
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, fileName)
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                }
                fileName
            } finally {
                bmp.recycle()
            }
        }
    }

    suspend fun shareReceiptImage(
        context: Context,
        contribution: FundContribution,
        campaignTitle: String,
        isGu: Boolean,
        preferWhatsApp: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderReceiptBitmap(contribution, campaignTitle, isGu)
            val cacheDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(cacheDir, "bagla_donation_receipt_${contribution.id.ifBlank { "latest" }}.png")
            try {
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            } finally {
                bmp.recycle()
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val caption = FundraisingHelper.buildWhatsAppReceiptText(contribution, campaignTitle, isGu)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                if (preferWhatsApp) {
                    val pm = context.packageManager
                    val waIntent = Intent(intent).setPackage("com.whatsapp")
                    if (waIntent.resolveActivity(pm) != null) {
                        context.startActivity(waIntent)
                        return@withContext
                    }
                }
                context.startActivity(
                    Intent.createChooser(
                        intent,
                        if (isGu) "રસીદ શેર કરો" else "Share Receipt"
                    )
                )
            }
        }
    }
}
