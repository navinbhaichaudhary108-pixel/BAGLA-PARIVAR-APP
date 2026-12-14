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
