package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import okio.Buffer
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Enables zero-configuration Cross-Device Cloud Photo Sync across all BAGLA PARIVAR devices:
 * 1. Converts local Photo Picker `content://` URIs into compact, downsampled JPEG
 *    `data:image/jpeg;base64,...` strings right before Firestore sync so every family
 *    member sees uploaded avatars, ID photos, event invitations, bulletins, and gallery photos.
 * 2. Registers a lightweight Coil Fetcher on the app-wide ImageLoader so every `AsyncImage`
 *    across all screens renders `data:image/...;base64,...`, `https://`, and `content://` seamlessly.
 */
object CloudPhotoEncoder {

    const val MAX_SINGLE_PHOTO_CHARS = 120_000
    const val MAX_ARRAY_PHOTO_CHARS = 24_000
    private const val DATA_IMAGE_PREFIX = "data:image/"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var imageLoaderInstalled = false

    fun install(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (!imageLoaderInstalled) {
            synchronized(this) {
                if (!imageLoaderInstalled) {
                    val loader = ImageLoader.Builder(app)
                        .components {
                            add(Base64DataUriFetcher.Factory())
                        }
                        .crossfade(true)
                        .build()
                    Coil.setImageLoader(loader)
                    imageLoaderInstalled = true
                }
            }
        }
    }

    fun isCloudSafePhotoUri(uri: String): Boolean {
        val trimmed = uri.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith(DATA_IMAGE_PREFIX, ignoreCase = true)
    }

    /**
     * Converts a local `content://` or `file://` image URI into a compact Base64 JPEG data URI
     * that fits safely inside Firestore documents and renders on all family members' devices.
     * Existing `https://` and `data:image/...` URIs are preserved as-is within the size bound.
     */
    fun encodeForCloudSync(
        rawUri: String,
        maxDimension: Int = 560,
        maxChars: Int = MAX_SINGLE_PHOTO_CHARS
    ): String {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed.take(500)
        }
        if (trimmed.startsWith(DATA_IMAGE_PREFIX, ignoreCase = true)) {
            return if (trimmed.length <= maxChars) trimmed else trimmed.take(maxChars)
        }

        val ctx = appContext ?: return trimmed.take(500)
        val isContentUri = trimmed.startsWith("content://", ignoreCase = true)
        val isSafeCacheFile = if (trimmed.startsWith("file://", ignoreCase = true)) {
            runCatching {
                val targetPath = Uri.parse(trimmed).path ?: return@runCatching false
                val canonicalTarget = java.io.File(targetPath).canonicalPath
                val canonicalCache = ctx.cacheDir.canonicalPath
                canonicalTarget.startsWith(canonicalCache + java.io.File.separator)
            }.getOrDefault(false)
        } else {
            false
        }
        if (!isContentUri && !isSafeCacheFile) {
            return ""
        }

        return runCatching {
            val uri = Uri.parse(trimmed)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@runCatching trimmed.take(500)
            }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension * 2 ||
                bounds.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = ctx.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@runCatching trimmed.take(500)

            val scaled = scaleDownIfNeeded(decoded, maxDimension)
            if (scaled !== decoded) decoded.recycle()

            try {
                compressToDataUri(scaled, maxChars) ?: trimmed.take(500)
            } finally {
                scaled.recycle()
            }
        }.getOrElse {
            trimmed.take(500)
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun compressToDataUri(bitmap: Bitmap, maxChars: Int): String? {
        val qualities = intArrayOf(78, 65, 52, 40)
        val out = ByteArrayOutputStream()
        for (q in qualities) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
            val bytes = out.toByteArray()
            val encoded = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length <= maxChars) {
                return encoded
            }
        }
        return null
    }
}

private class Base64DataUriFetcher(
    private val dataUri: String,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val commaIndex = dataUri.indexOf(',')
        require(commaIndex > 0) { "Invalid data URI format" }
        val header = dataUri.substring(0, commaIndex)
        val payload = dataUri.substring(commaIndex + 1)
        val mimeType = header
            .removePrefix("data:")
            .substringBefore(';')
            .ifBlank { "image/jpeg" }
        val bytes = Base64.decode(payload, Base64.DEFAULT)
        val buffer = Buffer().write(bytes)
        return SourceResult(
            source = ImageSource(source = buffer, context = options.context),
            mimeType = mimeType,
            dataSource = DataSource.MEMORY
        )
    }

    class Factory : Fetcher.Factory<Any> {
        override fun create(data: Any, options: Options, imageLoader: ImageLoader): Fetcher? {
            val raw = when (data) {
                is String -> data
                is Uri -> data.toString()
                else -> return null
            }
            if (!raw.startsWith("data:image/", ignoreCase = true) || !raw.contains(";base64,")) {
                return null
            }
            return Base64DataUriFetcher(raw, options)
        }
    }
}
