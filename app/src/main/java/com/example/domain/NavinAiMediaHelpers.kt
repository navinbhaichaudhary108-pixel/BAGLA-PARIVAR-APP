package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NavinAiAttachmentKind {
    IMAGE,
    DOCUMENT
}

enum class NavinAiAssistMode {
    AUTO,
    IMAGE_GEN,
    IMAGE_EDIT,
    PDF_DOC
}

data class PendingAiAttachment(
    val kind: NavinAiAttachmentKind,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val base64Data: String,
    val byteSize: Long
)

/**
 * Zero-storage-permission media, document, camera, gallery-save, and WhatsApp share utilities
 * for Navin AI's multimodal workflows (Photo Upload/Capture, PDF Upload, AI Image Download & Share).
 */
object NavinAiMediaHelpers {

    private const val MAX_IMAGE_DIM_PX = 1280
    private const val MAX_DOCUMENT_BYTES = 14 * 1024 * 1024L // 14 MB safe inline limit

    fun createCameraTempUri(context: Context): Uri {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val imageFile = File(exportsDir, "navin_ai_cam_$stamp.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    suspend fun prepareImageAttachment(
        context: Context,
        uri: Uri
    ): Result<PendingAiAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(context, uri) ?: "photo_${System.currentTimeMillis()}.jpg"

            // 1. Measure dimensions first to avoid OOM on high-res camera shots
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth.coerceAtLeast(1)
            val srcH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while ((srcW / sampleSize) > MAX_IMAGE_DIM_PX * 2 || (srcH / sampleSize) > MAX_IMAGE_DIM_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("ફોટો વાંચી શકાયો નથી.")

            val maxSide = maxOf(decoded.width, decoded.height)
            val scaledBitmap = if (maxSide > MAX_IMAGE_DIM_PX) {
                val ratio = MAX_IMAGE_DIM_PX.toFloat() / maxSide.toFloat()
                val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            val bytes = out.toByteArray()
            scaledBitmap.recycle()

            PendingAiAttachment(
                kind = NavinAiAttachmentKind.IMAGE,
                uriString = uri.toString(),
                displayName = displayName,
                mimeType = "image/jpeg",
                base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                byteSize = bytes.size.toLong()
            )
        }
    }

    suspend fun prepareDocumentAttachment(
        context: Context,
        uri: Uri
    ): Result<PendingAiAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = queryDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}.pdf"
            val detectedMime = resolver.getType(uri)?.takeIf { it.isNotBlank() }
                ?: inferMimeTypeFromName(displayName)

            val bytes = resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_DOCUMENT_BYTES) {
                        throw IllegalArgumentException("ફાઈલ 14 MB કરતાં મોટી છે. કૃપા કરીને નાની PDF/ફાઈલ પસંદ કરો.")
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: throw IllegalStateException("ફાઈલ વાંચી શકાઈ નથી.")

            if (bytes.isEmpty()) {
                throw IllegalArgumentException("પસંદ કરેલી ફાઈલ ખાલી છે.")
            }

            PendingAiAttachment(
                kind = NavinAiAttachmentKind.DOCUMENT,
                uriString = uri.toString(),
                displayName = displayName,
                mimeType = detectedMime,
                base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP),
                byteSize = bytes.size.toLong()
            )
        }
    }

    fun decodeBase64Bitmap(base64Data: String?): Bitmap? {
        if (base64Data.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun normalizeImageForExport(rawBytes: ByteArray, mimeType: String): Triple<ByteArray, String, String> {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        if ("png" in lowerMime) {
            return Triple(rawBytes, "png", "image/png")
        }
        if ("jpeg" in lowerMime || "jpg" in lowerMime) {
            return Triple(rawBytes, "jpg", "image/jpeg")
        }
        // Convert WebP or other formats to high-quality JPEG so Gallery & WhatsApp open seamlessly
        val decoded = runCatching { BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) }.getOrNull()
        if (decoded != null) {
            val out = ByteArrayOutputStream()
            decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
            decoded.recycle()
            return Triple(out.toByteArray(), "jpg", "image/jpeg")
        }
        return Triple(rawBytes, "png", "image/png")
    }

    suspend fun saveGeneratedImageToGallery(
        context: Context,
        base64Data: String,
        mimeType: String = "image/jpeg",
        filePrefix: String = "NavinAI"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = Base64.decode(base64Data, Base64.DEFAULT)
            val (bytes, ext, safeMime) = normalizeImageForExport(rawBytes, mimeType)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "${filePrefix}_$stamp.$ext"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, safeMime)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BaglaParivar")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("ગેલેરીમાં સેવ કરી શકાયું નથી.")
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: throw IllegalStateException("ફોટો લખી શકાયો નથી.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                fileName
            } else {
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportsDir, fileName)
                FileOutputStream(outFile).use { it.write(bytes) }
                outFile.name
            }
        }
    }

    suspend fun shareGeneratedImage(
        context: Context,
        base64Data: String,
        mimeType: String = "image/jpeg",
        caption: String = "",
        preferWhatsApp: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = Base64.decode(base64Data, Base64.DEFAULT)
            val (bytes, ext, safeMime) = normalizeImageForExport(rawBytes, mimeType)
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(exportsDir, "navin_ai_share_$stamp.$ext")
            FileOutputStream(outFile).use { it.write(bytes) }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            withContext(Dispatchers.Main) {
                val baseIntent = Intent(Intent.ACTION_SEND).apply {
                    type = safeMime
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    if (caption.isNotBlank()) {
                        putExtra(Intent.EXTRA_TEXT, caption.take(500))
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }

                if (preferWhatsApp) {
                    val waIntent = Intent(baseIntent).apply { setPackage("com.whatsapp") }
                    val launchedWa = runCatching { context.startActivity(waIntent) }.isSuccess
                    if (!launchedWa) {
                        val chooser = Intent.createChooser(baseIntent, "Navin AI ફોટો શેર કરો").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(chooser)
                    }
                } else {
                    val chooser = Intent.createChooser(baseIntent, "Navin AI ફોટો શેર કરો").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                }
            }
        }
    }

    fun formatReadableFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    fun detectMimeType(context: Context, uri: Uri): String {
        val displayName = queryDisplayName(context, uri).orEmpty()
        return context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
            ?: inferMimeTypeFromName(displayName)
    }

    suspend fun readPlainTextFromUri(context: Context, uri: Uri, maxChars: Int = 40_000): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = queryDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}.txt"
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    reader.readText().take(maxChars)
                }.orEmpty().trim()
                if (text.isBlank()) throw IllegalArgumentException("પસંદ કરેલી ફાઈલ ખાલી છે.")
                displayName to text
            }
        }

    fun inferMimeTypeFromName(name: String): String {
        val lower = name.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".txt") -> "text/plain"
            lower.endsWith(".md") -> "text/markdown"
            lower.endsWith(".csv") -> "text/csv"
            lower.endsWith(".json") -> "application/json"
            lower.endsWith(".html") || lower.endsWith(".htm") -> "text/html"
            lower.endsWith(".doc") -> "application/msword"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".rtf") -> "application/rtf"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".m4a") -> "audio/mp4"
            lower.endsWith(".aac") -> "audio/aac"
            lower.endsWith(".ogg") -> "audio/ogg"
            lower.endsWith(".flac") -> "audio/flac"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            else -> "application/pdf"
        }
    }
}
