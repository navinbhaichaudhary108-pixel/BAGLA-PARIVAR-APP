package com.example.domain

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.FamilyBusiness
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Generates RFC-2426 vCard 3.0 payloads and crisp, camera-scannable ISO-18004 QR code Bitmaps
 * for the BAGLA PARIVAR VVIP Digital Business Visiting Card and high-res PNG exporter.
 */
object VCardQrHelper {

    /**
     * Normalizes proprietor names with clean spacing after initials/periods
     * (e.g. "Okhabhai J.Patel" -> "Okhabhai J. Patel").
     */
    fun formatProprietorName(rawName: String): String {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return ""
        return trimmed
            .replace(Regex("\\.(\\S)"), ". $1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Formats business hours cleanly for visiting card display.
     * Converts standard English ranges (e.g. "9:00 AM - 8:00 PM", "09:00 AM to 08:00 PM", "9 AM - 8 PM")
     * into natural Gujarati format ("સવારે ૯:૦૦ થી રાત્રે ૮:૦૦") in Gujarati mode, or neat en-dash format
     * ("9:00 AM – 8:00 PM") in English mode, while cleanly preserving custom text.
     */
    fun formatBusinessHours(rawHours: String, isGu: Boolean): String {
        val trimmed = rawHours.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""

        val rangeRegex = Regex(
            pattern = """^(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?\s*(?:-|–|—|to|થી)\s*(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?$""",
            option = RegexOption.IGNORE_CASE
        )
        val match = rangeRegex.matchEntire(trimmed)
        if (match != null) {
            val startH = match.groupValues[1].toIntOrNull()
            val startM = match.groupValues[2].ifBlank { "00" }
            val startPeriod = match.groupValues[3].replace(".", "").uppercase()
            val endH = match.groupValues[4].toIntOrNull()
            val endM = match.groupValues[5].ifBlank { "00" }
            val endPeriod = match.groupValues[6].replace(".", "").uppercase()

            if (startH != null && endH != null && startH in 0..23 && endH in 0..23) {
                val resolvedStartPeriod = when {
                    startPeriod.isNotBlank() -> startPeriod
                    startH >= 12 -> "PM"
                    else -> "AM"
                }
                val resolvedEndPeriod = when {
                    endPeriod.isNotBlank() -> endPeriod
                    endH >= 12 -> "PM"
                    endH in 1..11 && resolvedStartPeriod == "AM" -> "PM"
                    else -> "PM"
                }
                val normStartH = when {
                    startH == 0 -> 12
                    startH > 12 -> startH - 12
                    else -> startH
                }
                val normEndH = when {
                    endH == 0 -> 12
                    endH > 12 -> endH - 12
                    else -> endH
                }

                return if (isGu) {
                    val startLabel = gujaratiTimePeriod(normStartH, resolvedStartPeriod)
                    val endLabel = gujaratiTimePeriod(normEndH, resolvedEndPeriod)
                    "$startLabel ${toGujaratiDigits("$normStartH:$startM")} થી $endLabel ${toGujaratiDigits("$normEndH:$endM")}"
                } else {
                    "$normStartH:$startM $resolvedStartPeriod – $normEndH:$endM $resolvedEndPeriod"
                }
            }
        }
        return if (isGu) {
            toGujaratiDigits(trimmed)
        } else {
            trimmed
        }
    }

    private fun gujaratiTimePeriod(hour12: Int, amPm: String): String {
        return if (amPm == "AM") {
            "સવારે"
        } else {
            when {
                hour12 == 12 || hour12 in 1..3 -> "બપોરે"
                hour12 in 4..6 -> "સાંજે"
                else -> "રાત્રે"
            }
        }
    }

    private fun toGujaratiDigits(input: String): String {
        val gu = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(gu[ch - '0']) else append(ch)
            }
        }
    }

    /**
     * Builds a standard vCard 3.0 payload containing owner name, business organization,
     * phone number, office address, and Google Maps link so any phone camera can save the contact instantly.
     */
    fun buildBusinessVCardPayload(
        business: FamilyBusiness,
        displayTitle: String,
        displayOwner: String,
        displayPhone: String,
        displayAddress: String,
        mapUrl: String
    ): String {
        fun esc(s: String): String = s
            .replace("\\", "\\\\")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .trim()

        val formattedOwner = formatProprietorName(displayOwner).ifBlank { displayTitle.trim() }
        val digitsPhone = displayPhone.filter { it.isDigit() || it == '+' }
        val normalizedPhone = when {
            digitsPhone.startsWith("+") -> digitsPhone
            digitsPhone.length == 10 -> "+91$digitsPhone"
            digitsPhone.length == 12 && digitsPhone.startsWith("91") -> "+$digitsPhone"
            else -> digitsPhone
        }
        val safeMapUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(mapUrl).orEmpty()

        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${esc(formattedOwner)}")
            if (displayTitle.isNotBlank()) {
                appendLine("ORG:${esc(displayTitle)}")
            }
            if (normalizedPhone.isNotBlank()) {
                appendLine("TEL;TYPE=CELL,WORK:$normalizedPhone")
            }
            if (displayAddress.isNotBlank()) {
                appendLine("ADR;TYPE=WORK:;;${esc(displayAddress)};;;;")
            }
            if (safeMapUrl.isNotBlank()) {
                appendLine("URL:$safeMapUrl")
            }
            appendLine("NOTE:Bagla Parivar Verified Business")
            append("END:VCARD")
        }
    }

    /**
     * Renders a crisp square QR code Bitmap using ZXing with zero quiet-zone padding
     * (callers draw their own rounded white container & metallic gold frame around it).
     */
    fun generateQrBitmap(
        payload: String,
        sizePx: Int = 360,
        darkColor: Int = Color.parseColor("#0B1F17"),
        lightColor: Int = Color.WHITE
    ): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 0
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }.getOrNull()
}
