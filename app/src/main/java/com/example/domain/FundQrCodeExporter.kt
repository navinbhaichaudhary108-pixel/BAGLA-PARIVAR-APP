package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Handles saving, sharing, and launching UPI intents from the Fundraising QR modal.
 * Supports base64 data URIs (cloud-encoded QR images), content/file URIs, and HTTP(S) URLs.
 */
object FundQrCodeExporter {

    private const val GALLERY_SUBDIR = "BAGLA_PARIVAR"
    private const val SHARE_CACHE_DIR = "exports"

    fun buildSafeFileName(campaignTitle: String, timestampMs: Long = System.currentTimeMillis()): String {
        val cleaned = campaignTitle
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "Campaign" }
        return "BaglaParivar_QR_${cleaned}_$timestampMs.png"
    }

    fun buildQrShareCaption(campaignTitle: String, upiId: String, isGu: Boolean): String = buildString {
        if (isGu) {
            appendLine("🌿 *બગલા પરિવાર — ફાળો / દાન QR કોડ*")
            appendLine("*અભિયાન:* $campaignTitle")
            if (upiId.isNotBlank()) {
                appendLine("*UPI ID:* $upiId")
            }
            appendLine("ઉપરનો QR કોડ સ્કેન કરીને અથવા UPI ID પર આપનો સહયોગ મોકલી શકો છો. 🙏")
        } else {
            appendLine("🌿 *BAGLA PARIVAR — Fundraising QR Code*")
            appendLine("*Campaign:* $campaignTitle")
            if (upiId.isNotBlank()) {
                appendLine("*UPI ID:* $upiId")
            }
            appendLine("Scan the QR code or pay via UPI ID to contribute. 🙏")
        }
    }

    /**
     * Decodes a QR image URI into an opaque white-backed PNG-ready Bitmap so scanners can always read it cleanly.
     */
    internal fun decodeQrBitmap(context: Context, rawUri: String): Bitmap? {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) return null
        val decoded: Bitmap? = runCatching {
            when {
                trimmed.startsWith("data:image", ignoreCase = true) -> {
                    val base64Part = trimmed.substringAfter(",", missingDelimiterValue = "")
                    if (base64Part.isBlank()) return@runCatching null
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> {
                    val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        doInput = true
                    }
                    try {
                        conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    } finally {
                        conn.disconnect()
                    }
                }
                trimmed.startsWith("content://", ignoreCase = true) ||
                    trimmed.startsWith("file://", ignoreCase = true) -> {
                    context.contentResolver.openInputStream(Uri.parse(trimmed))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
                else -> {
                    val file = File(trimmed)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                }
            }
        }.getOrNull()

        return decoded?.let { ensureWhiteBackground(it) }
    }

    private fun ensureWhiteBackground(src: Bitmap): Bitmap {
        if (!src.hasAlpha()) return src
        val out = Bitmap.createBitmap(src.width.coerceAtLeast(1), src.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        src.recycle()
        return out
    }

    suspend fun saveQrToGallery(
        context: Context,
        qrCodeUri: String,
        campaignTitle: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = decodeQrBitmap(context, qrCodeUri)
                ?: error("Unable to decode QR code image")
            val fileName = buildSafeFileName(campaignTitle)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$GALLERY_SUBDIR")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create MediaStore entry")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: error("Could not open output stream")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        GALLERY_SUBDIR
                    )
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, fileName)
                    FileOutputStream(file).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    MediaScannerConnection.scanFile(
                        context,
                        arrayOf(file.absolutePath),
                        arrayOf("image/png"),
                        null
                    )
                }
                fileName
            } finally {
                bmp.recycle()
            }
        }
    }

    suspend fun shareQrImage(
        context: Context,
        qrCodeUri: String,
        campaignTitle: String,
        upiId: String,
        isGu: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = decodeQrBitmap(context, qrCodeUri)
                ?: error("Unable to decode QR code image")
            val exportDir = File(context.cacheDir, SHARE_CACHE_DIR).apply { mkdirs() }
            val outFile = File(exportDir, buildSafeFileName(campaignTitle))
            try {
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } finally {
                bmp.recycle()
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val caption = buildQrShareCaption(campaignTitle, upiId, isGu)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(
                    Intent.createChooser(
                        sendIntent,
                        if (isGu) "QR કોડ શેર કરો" else "Share QR Code"
                    )
                )
            }
        }
    }

    /**
     * Opens installed UPI apps (GPay, PhonePe, Paytm, BHIM) using the standard upi://pay intent.
     * Shows a clear Gujarati/English message if no UPI app is installed.
     */
    fun launchUpiPayment(
        context: Context,
        upiId: String,
        campaignTitle: String,
        amount: Long = 0L,
        isGu: Boolean
    ): Boolean {
        val uriStr = FundraisingHelper.buildUpiPaymentUri(
            upiId = upiId,
            payeeName = campaignTitle,
            amount = amount,
            note = ""
        )
        if (uriStr.isBlank()) {
            Toast.makeText(
                context,
                if (isGu) "આ અભિયાન માટે UPI ID સેટ કરેલ નથી." else "UPI ID is not set for this campaign.",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))
        return runCatching {
            val resolved = intent.resolveActivity(context.packageManager)
            if (resolved == null) {
                Toast.makeText(
                    context,
                    if (isGu) "ફોનમાં કોઈ UPI એપ મળી નથી" else "No UPI app found on this device",
                    Toast.LENGTH_LONG
                ).show()
                return@runCatching false
            }
            context.startActivity(
                Intent.createChooser(
                    intent,
                    if (isGu) "UPI એપ પસંદ કરો" else "Choose UPI App"
                )
            )
            true
        }.getOrElse {
            Toast.makeText(
                context,
                if (isGu) "ફોનમાં કોઈ UPI એપ મળી નથી" else "No UPI app found on this device",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }
}
