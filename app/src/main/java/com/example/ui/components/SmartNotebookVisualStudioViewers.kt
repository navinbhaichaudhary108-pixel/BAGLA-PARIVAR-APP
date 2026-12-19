package com.example.ui.components

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ComicPanel
import com.example.data.ComicsPayload
import com.example.data.DeckSlide
import com.example.data.InfographicPayload
import com.example.data.SlideDeckPayload
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.SmartNotebookExportHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// =========================================================================
// 1. COMICS VIEWER — Vertically Scrollable Illustrated Comic Strip
// =========================================================================

@Composable
internal fun NotebookComicsViewer(
    payload: ComicsPayload,
    isGu: Boolean,
    dark: Boolean,
    isPlaying: Boolean,
    onStopPlaying: () -> Unit,
    editRequestCounter: Int = 0,
    onSaveEditedPayload: (ComicsPayload) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    val panelTintsLight = listOf(
        Color(0xFFE8F1EC), Color(0xFFFCF6E6), Color(0xFFE8F1F6),
        Color(0xFFF4EDF5), Color(0xFFEEF6EA), Color(0xFFFDF1E8)
    )
    val panelTintsDark = listOf(
        Color(0xFF1A2B23), Color(0xFF2E2717), Color(0xFF192831),
        Color(0xFF29202D), Color(0xFF1F2B1D), Color(0xFF30231B)
    )

    var activePanelIdx by remember { mutableIntStateOf(0) }
    var editingPanelIdx by remember { mutableStateOf<Int?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    LaunchedEffect(editRequestCounter) {
        if (editRequestCounter > 0 && payload.panels.isNotEmpty()) {
            editingPanelIdx = activePanelIdx.coerceIn(0, payload.panels.lastIndex)
        }
    }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine?.setLanguage(if (isGu) Locale("gu", "IN") else Locale.US)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.setLanguage(Locale("hi", "IN"))
                }
            }
        }
        tts = engine
        onDispose {
            engine?.stop()
            engine?.shutdown()
        }
    }

    LaunchedEffect(isPlaying, activePanelIdx, payload.panels.size) {
        if (isPlaying && payload.panels.isNotEmpty()) {
            val idx = activePanelIdx.coerceIn(0, payload.panels.lastIndex)
            listState.animateScrollToItem(idx + 1)
            val panel = payload.panels[idx]
            val engine = tts
            if (engine != null) {
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (isPlaying && idx + 1 < payload.panels.size) {
                            activePanelIdx = idx + 1
                        } else {
                            onStopPlaying()
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onStopPlaying()
                    }
                })
                engine.speak("${panel.speaker}: ${panel.dialogue}", TextToSpeech.QUEUE_FLUSH, null, "comic_$idx")
            } else {
                delay(3200)
                if (idx + 1 < payload.panels.size) activePanelIdx = idx + 1 else onStopPlaying()
            }
        } else {
            tts?.stop()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("comics_panel_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "comic_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = RoyalSageGreen,
                border = BorderStroke(1.5.dp, StudioGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "ગુજરાતી ઇલસ્ટ્રેટેડ કોમિક સ્ટ્રીપ" else "ILLUSTRATED COMIC STRIP",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Color(0xFFF3D590)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = payload.storyTitle,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = StudioGold.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, StudioGold)
                    ) {
                        Text(
                            text = "${payload.panels.size}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        itemsIndexed(payload.panels, key = { idx, p -> "comic_${idx}_${p.panelNumber}" }) { idx, panel ->
            val bgTint = if (dark) panelTintsDark[idx % panelTintsDark.size] else panelTintsLight[idx % panelTintsLight.size]
            val isSpeakerRight = idx % 2 == 1
            val isActive = isPlaying && idx == activePanelIdx

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { activePanelIdx = idx }
                    .testTag("comic_panel_$idx"),
                shape = RoundedCornerShape(18.dp),
                color = bgTint,
                border = BorderStroke(if (isActive) 2.5.dp else 1.8.dp, if (isActive) StudioGold else RoyalSageGreen),
                shadowElevation = if (isActive) 5.dp else 2.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle Comic Halftone Dots Backdrop
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val dotCol = (if (dark) Color.White else RoyalSageGreen).copy(alpha = 0.045f)
                        val step = 28f
                        var y = step
                        while (y < size.height) {
                            var x = step
                            while (x < size.width) {
                                drawCircle(dotCol, radius = 2.4f, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top Panel Header Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoyalSageGreen)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "PANEL ${panel.panelNumber} • ${panel.setting.ifBlank { panel.speaker }}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "#${idx + 1}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF3D590)
                            )
                        }

                        // Illustrated Character + Speech Dialogue Bubble Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isSpeakerRight) {
                                ComicCharacterAvatar(
                                    speaker = panel.speaker,
                                    accentColor = RoyalSageGreen,
                                    badgeColor = StudioGold
                                )
                            }

                            // Speech Dialogue Bubble with Pointer Tail
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(
                                        topStart = if (isSpeakerRight) 18.dp else 4.dp,
                                        topEnd = if (isSpeakerRight) 4.dp else 18.dp,
                                        bottomStart = 18.dp,
                                        bottomEnd = 18.dp
                                    ),
                                    color = cardBg,
                                    border = BorderStroke(1.5.dp, StudioGold),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = panel.speaker,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "\"${panel.dialogue}\"",
                                            fontFamily = NotoSansGujaratiFamily,
                                            fontSize = 14.sp,
                                            color = titleCol,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }

                            if (isSpeakerRight) {
                                ComicCharacterAvatar(
                                    speaker = panel.speaker,
                                    accentColor = Color(0xFF365E72),
                                    badgeColor = StudioGold
                                )
                            }
                        }

                        // Clear Bottom Caption Box
                        if (panel.caption.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = if (dark) Color(0xFF282418) else Color(0xFFFFF8E6),
                                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.75f))
                            ) {
                                Text(
                                    text = panel.caption,
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (dark) Color(0xFFF3D590) else Color(0xFF5D440E),
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export PNG Buttons
        item(key = "comic_exports") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderComicsPng(payload) }
                            val res = withContext(Dispatchers.IO) {
                                DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_ComicStrip")
                            }
                            Toast.makeText(
                                context,
                                if (res.isSuccess) (if (isGu) "કોમિક PNG ગેલેરીમાં સેવ થઈ ✓" else "Comic PNG saved ✓")
                                else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "PNG સેવ" else "Save PNG")
                }
                Button(
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderComicsPng(payload) }
                            withContext(Dispatchers.IO) {
                                DigitalInvitationGenerator.shareInvitationBitmap(context, bmp, payload.storyTitle, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "PNG શેર" else "Export PNG", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    editingPanelIdx?.let { pIdx ->
        val orig = payload.panels[pIdx]
        var speakerDraft by remember(pIdx) { mutableStateOf(orig.speaker) }
        var dialogueDraft by remember(pIdx) { mutableStateOf(orig.dialogue) }
        var captionDraft by remember(pIdx) { mutableStateOf(orig.caption) }
        AlertDialog(
            onDismissRequest = { editingPanelIdx = null },
            containerColor = cardBg,
            title = { Text(if (isGu) "પેનલ ${orig.panelNumber} સંપાદિત કરો" else "Edit Panel ${orig.panelNumber}", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = speakerDraft, onValueChange = { speakerDraft = it }, label = { Text(if (isGu) "પાત્ર" else "Speaker") })
                    OutlinedTextField(value = dialogueDraft, onValueChange = { dialogueDraft = it }, label = { Text(if (isGu) "સંવાદ" else "Dialogue") }, minLines = 2)
                    OutlinedTextField(value = captionDraft, onValueChange = { captionDraft = it }, label = { Text(if (isGu) "કેપ્શન" else "Caption") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = payload.panels.toMutableList().apply {
                            set(pIdx, ComicPanel(orig.panelNumber, orig.setting, speakerDraft.trim().ifBlank { orig.speaker }, dialogueDraft.trim(), captionDraft.trim()))
                        }
                        onSaveEditedPayload(payload.copy(panels = updated))
                        editingPanelIdx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingPanelIdx = null }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

@Composable
private fun ComicCharacterAvatar(
    speaker: String,
    accentColor: Color,
    badgeColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(accentColor),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Stylized head + shoulders character portrait
                drawCircle(color = badgeColor.copy(alpha = 0.25f), radius = size.minDimension * 0.48f)
                drawCircle(color = Color(0xFFF6E3C5), radius = size.minDimension * 0.20f, center = Offset(size.width / 2f, size.height * 0.36f))
                val shoulders = Path().apply {
                    moveTo(size.width * 0.16f, size.height * 0.90f)
                    quadraticTo(size.width * 0.50f, size.height * 0.50f, size.width * 0.84f, size.height * 0.90f)
                    close()
                }
                drawPath(shoulders, color = badgeColor)
            }
            Text(
                text = speaker.take(1).uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DeepInk,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = speaker,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// =========================================================================
// 2. INFOGRAPHIC VIEWER — Single-Page Canvas + Floating Zoom Pill (+/-)
// =========================================================================

@Composable
internal fun NotebookInfographicViewer(
    payload: InfographicPayload,
    isGu: Boolean,
    dark: Boolean,
    editRequestCounter: Int = 0,
    onSaveEditedPayload: (InfographicPayload) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(editRequestCounter) { if (editRequestCounter > 0) showEditDialog = true }

    val statIcons = listOf(Icons.Filled.Insights, Icons.Filled.Timeline, Icons.Filled.Verified, Icons.Filled.Star)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val nextZoom = (zoom * zoomChange).coerceIn(0.65f, 2.3f)
                    zoom = nextZoom
                    if (nextZoom > 1.02f) {
                        panOffset += pan
                    } else {
                        panOffset = Offset.Zero
                    }
                }
            }
            .testTag("infographic_zoom_canvas")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panOffset.x
                    translationY = panOffset.y
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .padding(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Single-page Infographic Poster Sheet
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.5.dp, StudioGold),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Poster Title Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(RoyalSageGreen, Color(0xFF132C21))))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isGu) "વિઝ્યુઅલ ઇન્ફોગ્રાફિક સારાંશ" else "INFOGRAPHIC SUMMARY",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = Color(0xFFF3D590)
                            )
                            Text(
                                text = payload.title,
                                fontFamily = NavinAiGujaratiSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = Color.White,
                                lineHeight = 27.sp
                            )
                            if (payload.subtitle.isNotBlank()) {
                                Text(text = payload.subtitle, fontSize = 12.5.sp, color = Color(0xFFD6E7DE))
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(StudioGold))

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 2-Column Icon-Based Summary Cards
                        payload.stats.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEachIndexed { colIdx, st ->
                                    val ic = statIcons[(rowIdx * 2 + colIdx) % statIcons.size]
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (dark) Color(0xFF1B2721) else StudioSoftSage,
                                        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.65f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(RoyalSageGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(ic, contentDescription = null, tint = Color(0xFFF3D590), modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = st.value,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accent,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = st.label,
                                                fontSize = 11.5.sp,
                                                color = titleCol,
                                                textAlign = TextAlign.Center,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }

                        // Central Visual Focus Card with Proportional Visual Bars
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (dark) Color(0xFF282215) else Color(0xFFFFF8E8),
                            border = BorderStroke(1.5.dp, StudioGold)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = StudioGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (isGu) "મુખ્ય કેન્દ્રબિંદુ (Key Focus)" else "CENTRAL VISUAL FOCUS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        color = if (dark) Color(0xFFF3D590) else RoyalSageGreen
                                    )
                                }
                                if (payload.keyTakeaway.isNotBlank()) {
                                    Text(
                                        text = payload.keyTakeaway,
                                        fontFamily = NavinAiGujaratiSerifFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = titleCol,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 21.sp
                                    )
                                }
                                if (payload.stats.isNotEmpty()) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    ) {
                                        val segCount = payload.stats.size.coerceAtLeast(1)
                                        val colors = listOf(RoyalSageGreen, StudioGold, Color(0xFF3E7083), Color(0xFF6B8453))
                                        val segW = size.width / segCount
                                        for (i in 0 until segCount) {
                                            drawRect(
                                                color = colors[i % colors.size],
                                                topLeft = Offset(i * segW, 0f),
                                                size = androidx.compose.ui.geometry.Size(segW - 3f, size.height)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clean Bottom Summary Table (Key Facts / Landmark Comparisons)
                        if (payload.comparisons.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, borderCol)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(RoyalSageGreen)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isGu) "મુખ્ય મુદ્દો" else "KEY TOPIC",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFF3D590),
                                            modifier = Modifier.weight(0.36f)
                                        )
                                        Text(
                                            text = if (isGu) "વિગત / તુલના" else "SUMMARY / IMPACT",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier.weight(0.64f)
                                        )
                                    }
                                    payload.comparisons.forEachIndexed { idx, row ->
                                        if (idx > 0) HorizontalDivider(color = borderCol)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (idx % 2 == 1) (if (dark) Color(0xFF1A221E) else Color(0xFFF5F8F6))
                                                    else Color.Transparent
                                                )
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = row.topic,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.weight(0.36f)
                                            )
                                            Text(
                                                text = row.detail,
                                                fontSize = 12.5.sp,
                                                color = titleCol,
                                                lineHeight = 17.sp,
                                                modifier = Modifier.weight(0.64f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Export PNG Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderInfographicPng(payload) }
                                        val res = withContext(Dispatchers.IO) {
                                            DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_Infographic")
                                        }
                                        Toast.makeText(
                                            context,
                                            if (res.isSuccess) (if (isGu) "ઇન્ફોગ્રાફિક PNG સેવ થયું ✓" else "Saved PNG ✓")
                                            else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(46.dp).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "PNG સેવ" else "Save PNG", fontSize = 12.5.sp)
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderInfographicPng(payload) }
                                        withContext(Dispatchers.IO) {
                                            DigitalInvitationGenerator.shareInvitationBitmap(context, bmp, payload.title, true)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(46.dp).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "PNG શેર" else "Share PNG", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Floating `+` / `-` Zoom Control Pill at Bottom-Right Corner
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 14.dp)
                .testTag("infographic_zoom_pill"),
            shape = RoundedCornerShape(50),
            color = cardBg.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.7f)),
            shadowElevation = 5.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                IconButton(
                    onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.65f); if (zoom <= 1.02f) panOffset = Offset.Zero },
                    modifier = Modifier.testTag("infographic_zoom_out_btn")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Zoom Out", tint = accent, modifier = Modifier.size(19.dp))
                }
                Text(
                    text = "${(zoom * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { zoom = 1f; panOffset = Offset.Zero }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
                IconButton(
                    onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.3f) },
                    modifier = Modifier.testTag("infographic_zoom_in_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Zoom In", tint = accent, modifier = Modifier.size(19.dp))
                }
            }
        }
    }

    if (showEditDialog) {
        var titleDraft by remember { mutableStateOf(payload.title) }
        var subDraft by remember { mutableStateOf(payload.subtitle) }
        var takeDraft by remember { mutableStateOf(payload.keyTakeaway) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = cardBg,
            title = { Text(if (isGu) "ઇન્ફોગ્રાફિક સંપાદિત કરો" else "Edit Infographic", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text(if (isGu) "શીર્ષક" else "Title") })
                    OutlinedTextField(value = subDraft, onValueChange = { subDraft = it }, label = { Text(if (isGu) "ઉપશીર્ષક" else "Subtitle") })
                    OutlinedTextField(value = takeDraft, onValueChange = { takeDraft = it }, label = { Text(if (isGu) "મુખ્ય સારાંશ" else "Key Focus") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEditedPayload(payload.copy(title = titleDraft.trim().ifBlank { payload.title }, subtitle = subDraft.trim(), keyTakeaway = takeDraft.trim()))
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

// =========================================================================
// 3. SLIDE DECK VIEWER — Vertically Scrollable Deck + Play Slideshow Mode
// =========================================================================

@Composable
internal fun NotebookSlideDeckViewer(
    payload: SlideDeckPayload,
    language: AppLanguage,
    dark: Boolean,
    slideshowMode: Boolean,
    onExitSlideshow: () -> Unit,
    editRequestCounter: Int = 0,
    onSaveEditedPayload: (SlideDeckPayload) -> Unit = {}
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    val slides = payload.slides
    if (slides.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ સ્લાઇડ ઉપલબ્ધ નથી." else "No slides available.", color = HomeMutedGray)
        }
        return
    }

    var editingSlideIdx by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(editRequestCounter) {
        if (editRequestCounter > 0) editingSlideIdx = 0
    }

    if (slideshowMode) {
        val pagerState = rememberPagerState(pageCount = { slides.size })
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .testTag("slide_deck_slideshow_mode"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGu) "સ્લાઇડશો • ${pagerState.currentPage + 1} / ${slides.size}"
                    else "Slideshow • ${pagerState.currentPage + 1} / ${slides.size}",
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 13.5.sp
                )
                TextButton(onClick = onExitSlideshow) {
                    Icon(Icons.Filled.CloseFullscreen, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "ડેક વ્યૂ" else "Deck View", color = accent, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                SlideCardItem(
                    deckTitle = payload.deckTitle,
                    slide = slides[page],
                    index = page,
                    total = slides.size,
                    isGu = isGu,
                    dark = dark,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } },
                    enabled = pagerState.currentPage > 0,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "પાછલી" else "Prev")
                }
                Button(
                    onClick = { scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(slides.lastIndex)) } },
                    enabled = pagerState.currentPage < slides.lastIndex,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (isGu) "આગળની" else "Next")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
                }
            }
        }
    } else {
        // Default: Vertically Scrollable Presentation Deck (Title Slide, Origins/Flow Diagram Slide, Content Slides)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("slide_deck_vertical_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(slides, key = { idx, s -> "slide_${idx}_${s.title}" }) { idx, slide ->
                SlideCardItem(
                    deckTitle = payload.deckTitle,
                    slide = slide,
                    index = idx,
                    total = slides.size,
                    isGu = isGu,
                    dark = dark,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slide_card_$idx")
                )
            }
            item(key = "slide_pdf_export") {
                Button(
                    onClick = {
                        scope.launch {
                            val res = SmartNotebookExportHelper.exportSlideDeckPdf(context, payload, language, true)
                            if (res.isFailure) {
                                Toast.makeText(
                                    context,
                                    if (isGu) "PDF એક્સપોર્ટ નિષ્ફળ ગયું." else "PDF export failed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("slide_deck_export_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGu) "સ્લાઇડ ડેક PDF એક્સપોર્ટ" else "Export Deck PDF", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    editingSlideIdx?.let { sIdx ->
        val orig = slides[sIdx]
        var titleDraft by remember(sIdx) { mutableStateOf(orig.title) }
        var subDraft by remember(sIdx) { mutableStateOf(orig.subtitle) }
        var takeDraft by remember(sIdx) { mutableStateOf(orig.takeaway) }
        AlertDialog(
            onDismissRequest = { editingSlideIdx = null },
            containerColor = cardBg,
            title = { Text(if (isGu) "સ્લાઇડ ${sIdx + 1} સંપાદિત કરો" else "Edit Slide ${sIdx + 1}", fontWeight = FontWeight.Bold, color = accent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text(if (isGu) "શીર્ષક" else "Title") })
                    OutlinedTextField(value = subDraft, onValueChange = { subDraft = it }, label = { Text(if (isGu) "ઉપશીર્ષક" else "Subtitle") })
                    OutlinedTextField(value = takeDraft, onValueChange = { takeDraft = it }, label = { Text(if (isGu) "મુખ્ય ટેકઅવે" else "Takeaway") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = slides.toMutableList().apply {
                            set(sIdx, DeckSlide(titleDraft.trim().ifBlank { orig.title }, subDraft.trim(), orig.bullets, takeDraft.trim()))
                        }
                        onSaveEditedPayload(payload.copy(slides = updated))
                        editingSlideIdx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
                ) { Text(if (isGu) "સેવ કરો" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSlideIdx = null }) { Text(if (isGu) "રદ કરો" else "Cancel") }
            }
        )
    }
}

@Composable
private fun SlideCardItem(
    deckTitle: String,
    slide: DeckSlide,
    index: Int,
    total: Int,
    isGu: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    modifier: Modifier = Modifier
) {
    when (index) {
        // Title Slide
        0 -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(18.dp),
                color = RoyalSageGreen,
                border = BorderStroke(1.6.dp, StudioGold),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = StudioGold.copy(alpha = 0.24f), border = BorderStroke(1.dp, StudioGold)) {
                            Text(
                                text = if (isGu) "ટાઇટલ સ્લાઇડ • 1/$total" else "TITLE SLIDE • 1/$total",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF3D590),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = Color(0xFFF3D590), modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = slide.title.ifBlank { deckTitle },
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color.White,
                        lineHeight = 30.sp
                    )
                    Box(modifier = Modifier.width(64.dp).height(3.dp).background(StudioGold, RoundedCornerShape(2.dp)))
                    if (slide.subtitle.isNotBlank()) {
                        Text(text = slide.subtitle, fontSize = 14.sp, color = Color(0xFFD6E7DE), lineHeight = 20.sp)
                    }
                    slide.bullets.forEach { b ->
                        Text(text = "• $b", fontSize = 13.5.sp, color = Color.White, lineHeight = 20.sp)
                    }
                    if (slide.takeaway.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.14f)) {
                            Text(
                                text = "💡 ${slide.takeaway}",
                                fontSize = 12.5.sp,
                                color = Color(0xFFF3D590),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
        // Slide 2: Component Origins / Visual Diagram Slide with arrows between nodes
        1 -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.2.dp, StudioGold),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) "માળખું / ડાયાગ્રામ • 2/$total" else "COMPONENT FLOW • 2/$total",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = StudioGold
                        )
                    }
                    Text(
                        text = slide.title,
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = accent
                    )
                    if (slide.subtitle.isNotBlank()) {
                        Text(text = slide.subtitle, fontSize = 12.5.sp, color = HomeMutedGray)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        slide.bullets.forEachIndexed { bIdx, b ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(26.dp).clip(CircleShape).background(RoyalSageGreen),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${bIdx + 1}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    Text(text = b, fontSize = 13.5.sp, color = titleCol, modifier = Modifier.weight(1f))
                                }
                            }
                            if (bIdx < slide.bullets.lastIndex) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = StudioGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (slide.takeaway.isNotBlank()) {
                        Text(text = "💡 ${slide.takeaway}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = accent)
                    }
                }
            }
        }
        // Content / Architecture Slides
        else -> {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 2.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (dark) Color(0xFF1A2A22) else StudioSoftSage)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$deckTitle • ${index + 1}/$total",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = StudioGold
                            )
                            Text(
                                text = slide.title,
                                fontFamily = NavinAiGujaratiSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = accent
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(StudioGold))
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (slide.subtitle.isNotBlank()) {
                            Text(text = slide.subtitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HomeMutedGray)
                        }
                        slide.bullets.forEach { b ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(StudioGold)
                                )
                                Text(text = b, fontSize = 14.sp, color = titleCol, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                            }
                        }
                        if (slide.takeaway.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "💡 ${slide.takeaway}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
