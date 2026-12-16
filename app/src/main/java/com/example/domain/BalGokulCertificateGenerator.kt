package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a high-resolution Royal Sage-Green (#1E4635) & Antique Gold (#C5A059)
 * PNG Digital Appreciation Certificate ("બગલા પરિવાર • બાળ ગોપાલ પ્રશંસા પત્ર").
 */
object BalGokulCertificateGenerator {

    fun renderCertificateBitmap(
        record: CommunityRecord,
        language: AppLanguage
    ): Bitmap {
        val isGu = language == AppLanguage.GUJARATI
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val sageGreen = Color.rgb(30, 70, 53)       // #1E4635
        val sageDeep = Color.rgb(19, 44, 33)        // #132C21
        val antiqueGold = Color.rgb(197, 160, 89)   // #C5A059
        val softGold = Color.rgb(245, 224, 173)
        val creamBg = Color.rgb(250, 248, 245)      // #FAF8F5
        val inkDark = Color.rgb(28, 36, 32)
        val inkMuted = Color.rgb(92, 108, 100)

        // 1. Parchment Cream Background
        canvas.drawColor(creamBg)

        // 2. Outer Royal Sage-Green Frame + Double Antique Gold Border
        val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageGreen
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, height - 28f), 32f, 32f, outerStroke)

        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 24f, 24f, goldStroke)

        val thinGoldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(RectF(62f, 62f, width - 62f, height - 62f), 18f, 18f, thinGoldStroke)

        // 3. Top Royal Sage-Green Header Banner
        val headerRect = RectF(78f, 80f, width - 78f, 300f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                headerRect.left,
                headerRect.top,
                headerRect.right,
                headerRect.bottom,
                sageGreen,
                sageDeep,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(headerRect, 22f, 22f, headerPaint)
        canvas.drawRoundRect(headerRect, 22f, 22f, goldStroke)

        val invocationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softGold
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "॥ શ્રી ગણેશાય નમઃ ॥" else "|| SHREE GANESHAYA NAMAH ||",
            width / 2f,
            134f,
            invocationPaint
        )

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "બગલા પરિવાર • બાળ ગોપાલ પ્રશંસા પત્ર",
            width / 2f,
            204f,
            headerTitlePaint
        )

        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softGold
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "બાળ પ્રતિભા અને ગૌરવ સન્માન" else "BAGLA PARIVAR • CERTIFICATE OF APPRECIATION",
            width / 2f,
            258f,
            headerSubPaint
        )

        // 4. Gold Medal Seal
        val sealCenterY = 390f
        val sealFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = antiqueGold }
        val sealInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen }
        canvas.drawCircle(width / 2f, sealCenterY, 56f, sealFill)
        canvas.drawCircle(width / 2f, sealCenterY, 46f, sealInner)
        val medalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softGold
            textSize = 42f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("🏅", width / 2f, sealCenterY + 15f, medalTextPaint)

        // 5. "આથી પ્રમાણપત્ર આપવામાં આવે છે કે" Intro Line
        val introPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "આથી સહર્ષ ગૌરવ સહ પ્રમાણિત કરવામાં આવે છે કે"
            else "This certificate is proudly presented to",
            width / 2f,
            496f,
            introPaint
        )

        // 6. Child's Name
        val childName = record.subtitle.trim().ifBlank {
            if (isGu) "બગલા પરિવારનું તેજસ્વી બાળક" else "Bagla Parivar Young Star"
        }
        val childNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageGreen
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        var y = 574f
        val nameLines = wrapText(childName, childNamePaint, width - 200f, maxLines = 2)
        nameLines.forEach { line ->
            canvas.drawText(line, width / 2f, y, childNamePaint)
            y += 64f
        }

        // Standard / Age & Village Subtitle
        if (record.location.isNotBlank()) {
            val locPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkMuted
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("📍 ${record.location.trim()}", width / 2f, y + 8f, locPaint)
            y += 48f
        }

        // Gold ornamental divider
        y += 14f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            strokeWidth = 3f
        }
        canvas.drawLine(220f, y, width - 220f, y, divPaint)
        y += 54f

        // 7. Achievement Honor Box
        val spec = BalGokulHelper.categorySpecFor(record.category)
        val boxTop = y
        val boxBottom = (boxTop + 340f).coerceAtMost(height - 340f)
        val honorRect = RectF(110f, boxTop, width - 110f, boxBottom)
        canvas.drawRoundRect(
            honorRect,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        )
        canvas.drawRoundRect(honorRect, 24f, 24f, goldStroke)

        val catLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(124, 90, 22)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}",
            width / 2f,
            boxTop + 56f,
            catLabelPaint
        )

        val achTitle = if (isGu) {
            record.gujaratiTitle.ifBlank { record.title }
        } else {
            record.title.ifBlank { record.gujaratiTitle }
        }
        val achPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        var boxY = boxTop + 124f
        wrapText(achTitle, achPaint, width - 270f, maxLines = 2).forEach { line ->
            canvas.drawText(line, width / 2f, boxY, achPaint)
            boxY += 52f
        }

        if (record.details.isNotBlank()) {
            val detailsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkMuted
                textSize = 27f
                textAlign = Paint.Align.CENTER
            }
            boxY += 10f
            wrapText(record.details.trim(), detailsPaint, width - 290f, maxLines = 2).forEach { line ->
                if (boxY < boxBottom - 26f) {
                    canvas.drawText(line, width / 2f, boxY, detailsPaint)
                    boxY += 36f
                }
            }
        }

        // 8. Blessings Count + Date Row
        val count = BalGokulHelper.effectiveBlessingCount(record)
        val dateRaw = record.eventDate.trim().ifBlank { ContactAndExportHelpers.todayIsoDate() }
        val metaY = boxBottom + 74f

        val metaPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(232, 240, 236) // #E8F0EC
        }
        val metaPillRect = RectF(150f, metaY - 42f, width - 150f, metaY + 28f)
        canvas.drawRoundRect(metaPillRect, 35f, 35f, metaPillPaint)
        canvas.drawRoundRect(metaPillRect, 35f, 35f, thinGoldStroke)

        val metaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageGreen
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val countDisplay = if (isGu) BalGokulHelper.toGujaratiDigits(count) else count.toString()
        canvas.drawText(
            if (isGu) "👏 $countDisplay વડીલોના શુભ આશીર્વાદ   •   🗓️ $dateRaw"
            else "👏 $countDisplay Elders' Blessings   •   🗓️ $dateRaw",
            width / 2f,
            metaY + 2f,
            metaTextPaint
        )

        // 9. Bottom Signature & Blessing Strip
        val footerRect = RectF(110f, height - 184f, width - 110f, height - 98f)
        canvas.drawRoundRect(
            footerRect,
            22f,
            22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sageGreen }
        )
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "બગલા પરિવારનું ગૌરવ — ઉજ્જવળ ભવિષ્ય માટે હાર્દિક શુભેચ્છાઓ 🙏"
            else "Pride of Bagla Parivar — Wishing You a Bright Future 🙏",
            width / 2f,
            footerRect.centerY() + 9f,
            footerPaint
        )

        return bitmap
    }

    fun shareCertificateBitmap(
        context: Context,
        bitmap: Bitmap,
        caption: String,
        preferWhatsApp: Boolean
    ): Result<File> = DigitalInvitationGenerator.shareInvitationBitmap(
        context = context,
        bitmap = bitmap,
        caption = caption,
        preferWhatsApp = preferWhatsApp
    )

    fun saveCertificateToGallery(
        context: Context,
        bitmap: Bitmap,
        childName: String
    ): Result<String> = DigitalInvitationGenerator.saveBitmapToGallery(
        context = context,
        bitmap = bitmap,
        fileBaseName = "BalGopal_Certificate_${childName.take(18)}"
    )

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
                if (lines.size >= maxLines) break
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current)
        }
        return lines.take(maxLines)
    }
}
