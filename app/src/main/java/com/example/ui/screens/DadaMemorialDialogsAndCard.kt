package com.example.ui.screens

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.CommunityRecord
import com.example.domain.ContactAndExportHelpers
import com.example.domain.NavinAiMediaHelpers
import com.example.ui.theme.RoyalSageGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

internal object DadaMemorialCardExporter {

    private fun renderMemorialCardBitmap(
        context: Context,
        name: String,
        subtitle: String,
        dateAndVillage: String,
        biography: String,
        photoUri: String,
        isGu: Boolean = true
    ): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Soft warm alabaster canvas background
        canvas.drawColor(android.graphics.Color.parseColor("#F5F7F6"))

        // Main crisp white card with subtle rounded frame and golden inner hairline
        val cardRect = RectF(56f, 56f, width - 56f, height - 56f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            setShadowLayer(24f, 0f, 8f, android.graphics.Color.argb(30, 30, 70, 53))
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.parseColor("#DCE5E0")
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, borderPaint)

        val goldInnerRect = RectF(84f, 84f, width - 84f, height - 84f)
        val goldInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = android.graphics.Color.argb(145, 197, 160, 89)
        }
        canvas.drawRoundRect(goldInnerRect, 30f, 30f, goldInnerPaint)

        // Top dark-green pill badge
        val pillWidth = 560f
        val pillHeight = 68f
        val pillLeft = (width - pillWidth) / 2f
        val pillTop = 136f
        val pillRect = RectF(pillLeft, pillTop, pillLeft + pillWidth, pillTop + pillHeight)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
        }
        canvas.drawRoundRect(pillRect, 34f, 34f, pillPaint)

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "🙏 ભાવભીની શ્રદ્ધાંજલિ" else "🙏 Heartfelt Tribute",
            width / 2f,
            pillTop + 45f,
            pillTextPaint
        )

        // Soft, warm, ethereal spiritual halo glow smoothly radiating outward from behind portrait
        val cx = width / 2f
        val cy = 408f
        val haloRadius = 212f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                haloRadius,
                intArrayOf(
                    android.graphics.Color.argb(110, 255, 240, 198),
                    android.graphics.Color.argb(68, 224, 191, 118),
                    android.graphics.Color.argb(26, 197, 160, 89),
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0.45f, 0.66f, 0.84f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, haloRadius, haloPaint)

        // Circular portrait with thin gold border
        val radius = 140f
        val photoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E8F0EC")
        }
        canvas.drawCircle(cx, cy, radius, photoBgPaint)

        val decodedPhoto = loadBitmapSafely(context, photoUri)
        if (decodedPhoto != null) {
            canvas.save()
            val clipPath = Path().apply { addCircle(cx, cy, radius - 4f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            val srcSize = minOf(decodedPhoto.width, decodedPhoto.height)
            val srcLeft = (decodedPhoto.width - srcSize) / 2
            val srcTop = (decodedPhoto.height - srcSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
            val dstRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawBitmap(decodedPhoto, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            decodedPhoto.recycle()
        } else {
            val fallbackTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#1E4635")
                textSize = 96f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("🙏", cx, cy + 32f, fallbackTextPaint)
        }

        val goldRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = android.graphics.Color.parseColor("#C5A059")
        }
        canvas.drawCircle(cx, cy, radius, goldRingPaint)

        // Grandfather's Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1A2420")
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(name, cx, 646f, namePaint)

        // Centered "॥ ૐ શાંતિ ॥" in golden-brown typography
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#A67C2E")
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subtitle.ifBlank { if (isGu) "॥ ૐ શાંતિ ॥" else "॥ Om Shanti ॥" }, cx, 706f, subtitlePaint)

        // Combined Date & Village Pill
        val datePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#E8F0EC")
        }
        val dateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val datePillWidth = (dateTextPaint.measureText(dateAndVillage) + 88f).coerceAtMost(840f)
        val datePillRect = RectF(cx - datePillWidth / 2f, 742f, cx + datePillWidth / 2f, 808f)
        canvas.drawRoundRect(datePillRect, 33f, 33f, datePillPaint)
        canvas.drawText(dateAndVillage, cx, 786f, dateTextPaint)

        // Thin golden divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(140, 197, 160, 89)
            strokeWidth = 2.5f
        }
        canvas.drawLine(240f, 862f, width - 240f, 862f, divPaint)

        // Tribute Paragraph (multiline centered)
        val bioTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#2A3530")
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bioWidth = width - 240
        val bioLayout = StaticLayout.Builder
            .obtain(biography, 0, biography.length, bioTextPaint, bioWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.0f)
            .setMaxLines(7)
            .build()
        canvas.save()
        canvas.translate(120f, 908f)
        bioLayout.draw(canvas)
        canvas.restore()

        // Footer seal
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1E4635")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isGu) "બગલા પરિવાર • દાદાની સ્મૃતિ" else "Bagla Parivar • Dada Memorial",
            cx,
            height - 134f,
            footerPaint
        )

        return bitmap
    }

    private fun loadBitmapSafely(context: Context, uriString: String): Bitmap? {
        return ContactAndExportHelpers.decodeSafeImageBitmap(
            context = context,
            rawUri = uriString,
            allowRemoteHttps = true
        )
    }

    suspend fun saveToGallery(
        context: Context,
        name: String,
        subtitle: String,
        dateAndVillage: String,
        biography: String,
        photoUri: String,
        isGu: Boolean = true
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderMemorialCardBitmap(context, name, subtitle, dateAndVillage, biography, photoUri, isGu)
            val fileName = "BaglaParivar_Dada_Memorial_${System.currentTimeMillis()}.png"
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

    suspend fun shareMemorialImage(
        context: Context,
        name: String,
        subtitle: String,
        dateAndVillage: String,
        biography: String,
        photoUri: String,
        caption: String,
        isGu: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = renderMemorialCardBitmap(context, name, subtitle, dateAndVillage, biography, photoUri, isGu)
            val cacheDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(cacheDir, "dada_memorial_ecard.png")
            try {
                FileOutputStream(outFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            } finally {
                bmp.recycle()
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, name))
            }
        }
    }
}

@Composable
internal fun DadaMemorialShareDialog(
    isGu: Boolean,
    isBusy: Boolean,
    onShareCardImage: () -> Unit,
    onDownloadCardImage: () -> Unit,
    onShareTextOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "શ્રદ્ધાંજલિ ઈ-કાર્ડ શેર / ડાઉનલોડ" else "Share / Download E-Card",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isGu) {
                        "દાદાનું સુંદર શ્રદ્ધાંજલિ ઈ-કાર્ડ ફોટો સ્વરૂપે WhatsApp પર શેર કરો અથવા ગેલેરીમાં સેવ કરો."
                    } else {
                        "Share Dada's memorial e-card as an image or save it directly to your gallery."
                    },
                    fontSize = 13.5.sp,
                    color = Color(0xFF4D5D56)
                )
                Button(
                    onClick = onShareCardImage,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGu) "ઈ-કાર્ડ ફોટો શેર કરો" else "Share E-Card Image", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDownloadCardImage,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalSageGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGu) "ગેલેરીમાં ડાઉનલોડ કરો" else "Download to Gallery", fontWeight = FontWeight.SemiBold)
                }
                Surface(
                    onClick = onShareTextOnly,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF3F6F4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.TextSnippet, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGu) "માત્ર લખાણ શેર કરો" else "Share Tribute Text Only",
                            color = RoyalSageGreen,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "બંધ કરો" else "Close")
            }
        }
    )
}

@Composable
internal fun EditDadaMemorialProfileDialog(
    initial: CommunityRecord?,
    defaultName: String,
    defaultDate: String,
    defaultSubtitle: String,
    defaultVillage: String,
    defaultBio: String,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var guName by remember(initial?.id) {
        mutableStateOf(
            initial?.gujaratiTitle
                ?.takeIf { it.isNotBlank() && it != "પૂજ્ય સ્વ. દાદાશ્રી" }
                ?: defaultName
        )
    }
    var enName by remember(initial?.id) {
        mutableStateOf(
            initial?.title
                ?.takeIf { it.isNotBlank() && it != "Beloved Late Dada" }
                ?: "Jagshibhai Govdabhai Patel"
        )
    }
    var subtitle by remember(initial?.id) { mutableStateOf(initial?.subtitle?.ifBlank { defaultSubtitle } ?: defaultSubtitle) }
    var dateText by remember(initial?.id) { mutableStateOf(initial?.eventDate?.ifBlank { defaultDate } ?: defaultDate) }
    var village by remember(initial?.id) { mutableStateOf(initial?.location?.ifBlank { defaultVillage } ?: defaultVillage) }
    var biography by remember(initial?.id) { mutableStateOf(initial?.details?.ifBlank { defaultBio } ?: defaultBio) }
    var photoUri by remember(initial?.id) { mutableStateOf(initial?.photoUri.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "દાદાની સ્મૃતિ વિગત સુધારો" else "Edit Dada Memorial",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = guName,
                    onValueChange = { guName = it },
                    label = { Text(if (isGu) "દાદાનું નામ (ગુજરાતી) *" else "Dada's Name (Gujarati) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = enName,
                    onValueChange = { enName = it },
                    label = { Text(if (isGu) "English નામ (વૈકલ્પિક)" else "English Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(if (isGu) "પરિચય પંક્તિ" else "Tribute Subtitle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text(if (isGu) "સ્વર્ગવાસ તારીખ" else "Remembrance Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text(if (isGu) "ગામ" else "Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = biography,
                    onValueChange = { biography = it },
                    label = { Text(if (isGu) "જીવન ઝાંખી અને શ્રદ્ધાંજલિ" else "Life Tribute & Biography") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "દાદાનો ફોટો પસંદ કરો" else "Pick Dada's Photo"
                        } else {
                            if (isGu) "ફોટો પસંદ થયો ✓" else "Photo Selected ✓"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeGu = normalizeDadaMemorialName(guName.trim().ifBlank { DEFAULT_DADA_NAME_GU })
                    val safeEn = enName.trim().ifBlank { safeGu }
                    val updated = (initial ?: CommunityRecord(
                        moduleType = "HERITAGE_STORY",
                        category = DADA_MEMORIAL_PROFILE_CATEGORY
                    )).copy(
                        moduleType = "HERITAGE_STORY",
                        category = DADA_MEMORIAL_PROFILE_CATEGORY,
                        title = safeEn,
                        gujaratiTitle = safeGu,
                        subtitle = subtitle.trim().ifBlank { DEFAULT_DADA_SUBTITLE_GU },
                        location = village.trim().ifBlank { DEFAULT_DADA_VILLAGE_GU },
                        eventDate = dateText.trim().ifBlank { DEFAULT_DADA_DATE_GU },
                        details = biography.trim(),
                        photoUri = photoUri,
                        status = "ACTIVE",
                        verified = true,
                        consentGiven = true
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
internal fun AddDadaTributeDialog(
    isGu: Boolean,
    initial: CommunityRecord? = null,
    defaultAuthorName: String = "",
    initialMessage: String = "",
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isEditing = initial != null && initial.id.isNotBlank()
    var authorName by remember(initial, defaultAuthorName) {
        mutableStateOf(
            if (initial != null) initial.gujaratiTitle.ifBlank { initial.title } else defaultAuthorName
        )
    }
    var relation by remember(initial) {
        mutableStateOf(initial?.subtitle.orEmpty())
    }
    var message by remember(initial, initialMessage) {
        mutableStateOf(initial?.details ?: initialMessage)
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalSageGreen,
        focusedLabelColor = RoyalSageGreen,
        cursorColor = RoyalSageGreen
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dada_tribute_dialog"),
        title = {
            Text(
                text = if (isEditing) {
                    if (isGu) "સંદેશ સુધારો" else "Edit Message"
                } else {
                    if (isGu) "🙏 શ્રદ્ધાંજલિ / સ્મૃતિ લખો" else "🙏 Add Prayer or Memory"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text(if (isGu) "નામ *" else "Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dada_tribute_name_input")
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text(if (isGu) "સંબંધ (ઉદા. પૌત્ર, પરિવારજન)" else "Relation (e.g. Grandson, Family)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dada_tribute_relation_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(if (isGu) "સંદેશ / પ્રાર્થના *" else "Message / Prayer *") },
                    minLines = 3,
                    maxLines = 8,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dada_tribute_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (authorName.isNotBlank() && message.isNotBlank()) {
                        val updated = (initial ?: CommunityRecord(
                            moduleType = "HERITAGE_STORY",
                            category = DADA_MEMORIAL_TRIBUTE_CATEGORY
                        )).copy(
                            moduleType = "HERITAGE_STORY",
                            category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                            title = authorName.trim(),
                            gujaratiTitle = authorName.trim(),
                            subtitle = relation.trim(),
                            eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                                ?: ContactAndExportHelpers.todayIsoDate(),
                            details = message.trim(),
                            status = "ACTIVE",
                            verified = true,
                            consentGiven = true
                        )
                        onSave(updated)
                    }
                },
                enabled = authorName.isNotBlank() && message.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("dada_tribute_save_btn")
            ) {
                Text(
                    text = if (isEditing) {
                        if (isGu) "સેવ કરો" else "Save"
                    } else {
                        if (isGu) "અર્પણ કરો" else "Submit"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
internal fun AddDadaGalleryPhotoDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var caption by remember { mutableStateOf("") }
    var yearOrOccasion by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "ફોટો ગેલેરીમાં યાદ ઉમેરો" else "Add Photo to Gallery",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "ફોટો પસંદ કરો *" else "Choose Photo *"
                        } else {
                            if (isGu) "ફોટો પસંદ થયો ✓" else "Photo Selected ✓"
                        }
                    )
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(if (isGu) "ફોટોની વિગત / શીર્ષક *" else "Photo Caption *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = yearOrOccasion,
                    onValueChange = { yearOrOccasion = it },
                    label = { Text(if (isGu) "વર્ષ અથવા પ્રસંગ (વૈકલ્પિક)" else "Year or Occasion (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (photoUri.isNotBlank() && caption.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = "HERITAGE_STORY",
                                category = DADA_MEMORIAL_PHOTO_CATEGORY,
                                title = caption.trim(),
                                gujaratiTitle = caption.trim(),
                                subtitle = yearOrOccasion.trim(),
                                eventDate = ContactAndExportHelpers.todayIsoDate(),
                                photoUri = photoUri,
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = photoUri.isNotBlank() && caption.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White)
            ) {
                Text(if (isGu) "ઉમેરો" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
internal fun AddDadaLifeMilestoneDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    var yearLabel by remember { mutableStateOf("") }
    var milestoneTitle by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "જીવન સફર પ્રસંગ ઉમેરો" else "Add Life Milestone",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = yearLabel,
                    onValueChange = { yearLabel = it },
                    label = { Text(if (isGu) "વર્ષ / સમયગાળો (ઉદા. ૧૯૫૫) *" else "Year / Era *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = milestoneTitle,
                    onValueChange = { milestoneTitle = it },
                    label = { Text(if (isGu) "પ્રસંગનું શીર્ષક *" else "Milestone Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "વિગતવાર વર્ણન" else "Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (yearLabel.isNotBlank() && milestoneTitle.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = "HERITAGE_STORY",
                                category = DADA_MEMORIAL_MILESTONE_CATEGORY,
                                title = milestoneTitle.trim(),
                                gujaratiTitle = milestoneTitle.trim(),
                                eventDate = yearLabel.trim(),
                                details = details.trim(),
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = yearLabel.isNotBlank() && milestoneTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
internal fun AddEditDadaDonationDialog(
    isGu: Boolean,
    initial: CommunityRecord? = null,
    defaultDonorName: String = "",
    defaultLocation: String = "",
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    var donorName by remember(initial?.id) {
        mutableStateOf(
            initial?.let { it.gujaratiTitle.ifBlank { it.title } }
                ?: defaultDonorName
        )
    }
    var purpose by remember(initial?.id) {
        mutableStateOf(
            initial?.let { it.details.ifBlank { it.subtitle } }.orEmpty()
        )
    }
    var amountOrItem by remember(initial?.id) {
        mutableStateOf(initial?.amountOrSeats.orEmpty())
    }
    var dateText by remember(initial?.id) {
        mutableStateOf(
            initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                ?: ContactAndExportHelpers.todayIsoDate()
        )
    }
    var locationText by remember(initial?.id) {
        mutableStateOf(initial?.location?.ifBlank { defaultLocation } ?: defaultLocation)
    }
    var photoUri by remember(initial?.id) { mutableStateOf(initial?.photoUri.orEmpty()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            photoUri = captured.toString()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = NavinAiMediaHelpers.createCameraTempUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(
                context,
                if (isGu) "ફોટો પાડવા કેમેરા પરવાનગી જરૂરી છે." else "Camera permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val isFormValid = donorName.isNotBlank() && purpose.isNotBlank() && amountOrItem.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isGu) "દાદાની યાદમાં દાન ઉમેરો" else "Add Memorial Donation"
                } else {
                    if (isGu) "દાનની વિગત સુધારો" else "Edit Memorial Donation"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = donorName,
                    onValueChange = { donorName = it },
                    label = { Text(if (isGu) "દાતાનું નામ *" else "Donor Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("donation_donor_input")
                )
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text(if (isGu) "દાનની વિગત / હેતુ *" else "Purpose / Description *") },
                    placeholder = {
                        Text(
                            if (isGu) "ગૌશાળા, અન્નક્ષેત્ર, મંદિર, શાળા, વગેરે"
                            else "e.g. Gaushala, Annakshetra, Temple, School",
                            fontSize = 12.sp
                        )
                    },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("donation_purpose_input")
                )
                OutlinedTextField(
                    value = amountOrItem,
                    onValueChange = { amountOrItem = it },
                    label = { Text(if (isGu) "રકમ અથવા વસ્તુ *" else "Amount or Item Donated *") },
                    placeholder = {
                        Text(
                            if (isGu) "દા.ત. ₹૫,૧૦૧ અથવા અનાજ/કપડાં સેવા"
                            else "e.g. ₹5,101 or Grain Distribution",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("donation_amount_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text(if (isGu) "તારીખ" else "Date") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("donation_date_input")
                    )
                    OutlinedTextField(
                        value = locationText,
                        onValueChange = { locationText = it },
                        label = { Text(if (isGu) "સ્થળ" else "Location") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("donation_location_input")
                    )
                }

                Text(
                    text = if (isGu) "ફોટો અપલોડ (રસીદ અથવા સેવા પ્રસંગ)" else "Photo Upload (Receipt or Event)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RoyalSageGreen,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalSageGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("donation_gallery_btn")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isGu) "ગેલેરી" else "Gallery",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFC5A059)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("donation_camera_btn")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isGu) "કેમેરા" else "Camera",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                if (photoUri.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color(0xFFC5A059).copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = if (isGu) "પસંદ કરેલ દાન ફોટો" else "Selected Donation Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            IconButton(
                                onClick = { photoUri = "" },
                                modifier = Modifier.testTag("donation_remove_photo_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeDonor = donorName.trim().take(160)
                    val safePurpose = purpose.trim().take(1900)
                    val safeAmount = amountOrItem.trim().take(80)
                    if (safeDonor.isNotEmpty() && safePurpose.isNotEmpty() && safeAmount.isNotEmpty()) {
                        val base = initial ?: CommunityRecord(
                            moduleType = "HERITAGE_STORY",
                            category = DADA_MEMORIAL_DONATION_CATEGORY
                        )
                        onSave(
                            base.copy(
                                moduleType = "HERITAGE_STORY",
                                category = DADA_MEMORIAL_DONATION_CATEGORY,
                                title = safeDonor,
                                gujaratiTitle = safeDonor,
                                subtitle = safePurpose.take(180),
                                details = safePurpose,
                                amountOrSeats = safeAmount,
                                eventDate = dateText.trim().take(30),
                                location = locationText.trim().take(160),
                                photoUri = photoUri,
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true
                            )
                        )
                    }
                },
                enabled = isFormValid,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                modifier = Modifier.testTag("donation_save_btn")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}
