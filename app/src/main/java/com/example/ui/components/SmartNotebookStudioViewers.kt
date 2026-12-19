package com.example.ui.components

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.AudioOverviewPayload
import com.example.data.MindMapPayload
import com.example.data.SlideDeckPayload
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.data.VideoExplainerPayload
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.SmartNotebookExportHelper
import com.example.domain.SmartNotebookHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal val StudioGold = Color(0xFFC5A059)
internal val StudioBorderLight = Color(0xFFE2E8E4)
internal val StudioSoftSage = Color(0xFFE8F0EC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartNotebookStudioViewerDialog(
    output: StudioOutput,
    language: AppLanguage,
    sources: List<com.example.data.NotebookSource> = emptyList(),
    onDismiss: () -> Unit,
    onShareText: (title: String, body: String) -> Unit,
    onUpdateProgress: (completedCount: Int, totalCount: Int) -> Unit = { _, _ -> },
    onRegenerate: () -> Unit = {},
    onFeedbackChange: (Int) -> Unit = {},
    onSavePayload: (newTitle: String, newPayloadJson: String) -> Unit = { _, _ -> },
    onUpdateFlashcardStatuses: (Map<String, String>, Int) -> Unit = { _, _ -> },
    onUpdateQuizProgress: (Map<String, Int>, Int, Int) -> Unit = { _, _, _ -> },
    onExplainFlashcard: (String, String, (Result<String>) -> Unit) -> Unit = { _, _, cb ->
        cb(Result.failure(IllegalStateException("Unavailable")))
    }
) {
    val isGu = language == AppLanguage.GUJARATI
    val dark = isSystemInDarkTheme()
    val pageBg = if (dark) Color(0xFF111814) else HomeCreamBackground
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val cardBg = if (dark) HomeCardDarkSurface else Color.White

    if (output.toolType == StudioToolType.MIND_MAP) {
        val payload = remember(output.payloadJson) {
            runCatching { SmartNotebookHelper.parseMindMapPayload(output.payloadJson) }
                .getOrElse { MindMapPayload(output.title, emptyList()) }
        }
        InteractiveMindMapDialog(
            title = output.title,
            payload = payload,
            sources = sources,
            sourceCount = output.sourceCount,
            feedback = output.feedback,
            isGu = isGu,
            dark = dark,
            onDismiss = onDismiss,
            onShare = {
                val summary = SmartNotebookHelper.buildStudioShareSummary(
                    output.toolType,
                    output.title,
                    output.payloadJson,
                    isGu
                )
                onShareText(output.title, summary)
            },
            onRegenerate = onRegenerate,
            onFeedbackChange = onFeedbackChange
        )
        return
    }

    var showSourcesDialog by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isPlaying by remember(output.id) { mutableStateOf(false) }
    var editCounter by remember(output.id) { mutableIntStateOf(0) }
    var expandAllCounter by remember(output.id) { mutableIntStateOf(0) }
    var collapseAllCounter by remember(output.id) { mutableIntStateOf(0) }

    val supportsPlay = output.toolType in setOf(
        StudioToolType.COMICS,
        StudioToolType.SLIDE_DECK
    )
    val supportsEdit = output.toolType in setOf(
        StudioToolType.COMICS,
        StudioToolType.INFOGRAPHIC,
        StudioToolType.SLIDE_DECK,
        StudioToolType.FLASHCARDS,
        StudioToolType.REPORTS
    )

    val overflowExtras = remember(output.toolType, isGu) {
        buildList {
            if (output.toolType == StudioToolType.REPORTS) {
                add(StudioOverflowAction(if (isGu) "બધા વિભાગો ખોલો" else "Expand all") { expandAllCounter += 1 })
                add(StudioOverflowAction(if (isGu) "બધા વિભાગો બંધ કરો" else "Collapse all") { collapseAllCounter += 1 })
            }
            if (supportsEdit) {
                add(StudioOverflowAction(if (isGu) "સંપાદિત કરો" else "Edit content") { editCounter += 1 })
            }
        }
    }

    val effectiveSourceCount = output.sourceCount.coerceAtLeast(sources.size)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("studio_viewer_dialog_${output.toolType.name.lowercase()}"),
            containerColor = pageBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!isFullscreen) {
                    StudioViewerTopChrome(
                        title = output.title.ifBlank { if (isGu) output.toolType.guTitle else output.toolType.enTitle },
                        sourceCount = effectiveSourceCount,
                        isGu = isGu,
                        dark = dark,
                        onBack = onDismiss,
                        onClose = onDismiss,
                        onViewSources = { showSourcesDialog = true },
                        onPlayClick = if (supportsPlay) ({ isPlaying = !isPlaying }) else null,
                        isPlaying = isPlaying,
                        onEditClick = if (supportsEdit) ({ editCounter += 1 }) else null,
                        onShareClick = {
                            val summary = SmartNotebookHelper.buildStudioShareSummary(
                                output.toolType,
                                output.title,
                                output.payloadJson,
                                isGu
                            )
                            onShareText(output.title, summary)
                        },
                        onOpenInNewClick = { isFullscreen = true },
                        onRegenerateClick = onRegenerate,
                        overflowActions = overflowExtras
                    )
                }
            },
            bottomBar = {
                if (!isFullscreen) {
                    StudioViewerFeedbackFooter(
                        feedback = output.feedback,
                        isGu = isGu,
                        dark = dark,
                        isReport = output.toolType == StudioToolType.REPORTS,
                        onFeedbackChange = onFeedbackChange
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (output.toolType) {
                    StudioToolType.AUDIO -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseAudioPayload(output.payloadJson) }
                                .getOrElse { AudioOverviewPayload(output.title, "2 મિનિટ", emptyList()) }
                        }
                        AudioOverviewViewer(payload = payload, isGu = isGu)
                    }
                    StudioToolType.VIDEO -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseVideoPayload(output.payloadJson) }
                                .getOrElse { VideoExplainerPayload(output.title, emptyList()) }
                        }
                        VideoExplainerViewer(payload = payload, isGu = isGu)
                    }
                    StudioToolType.MIND_MAP -> {
                        // Handled above via InteractiveMindMapDialog
                    }
                    StudioToolType.SLIDE_DECK -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseSlideDeckPayload(output.payloadJson) }
                                .getOrElse { SlideDeckPayload(output.title, emptyList()) }
                        }
                        NotebookSlideDeckViewer(
                            payload = payload,
                            language = language,
                            dark = dark,
                            slideshowMode = isPlaying,
                            onExitSlideshow = { isPlaying = false },
                            editRequestCounter = editCounter,
                            onSaveEditedPayload = { edited ->
                                onSavePayload(edited.deckTitle, SmartNotebookHelper.slideDeckToJson(edited))
                            }
                        )
                    }
                    StudioToolType.FLASHCARDS -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseFlashcardsPayload(output.payloadJson) }
                                .getOrElse { com.example.data.FlashcardsPayload(output.title, emptyList()) }
                        }
                        NotebookFlashcardsViewer(
                            payload = payload,
                            initialStatuses = output.flashcardStatuses,
                            isGu = isGu,
                            dark = dark,
                            editRequestCounter = editCounter,
                            onStatusesChange = { map, total ->
                                onUpdateFlashcardStatuses(map, total)
                                val known = map.values.count { it == com.example.data.FlashcardMastery.KNOW.name }
                                onUpdateProgress(known, total)
                            },
                            onSaveEditedPayload = { edited ->
                                onSavePayload(edited.deckTitle, SmartNotebookHelper.flashcardsToJson(edited))
                            },
                            onExplainCard = onExplainFlashcard
                        )
                    }
                    StudioToolType.QUIZ -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseQuizPayload(output.payloadJson) }
                                .getOrElse { com.example.data.QuizPayload(output.title, emptyList()) }
                        }
                        NotebookQuizViewer(
                            payload = payload,
                            initialSelections = output.quizSelections,
                            isGu = isGu,
                            dark = dark,
                            onQuizProgressChange = { selections, score, total ->
                                onUpdateQuizProgress(selections, score, total)
                                onUpdateProgress(selections.size, total)
                            }
                        )
                    }
                    StudioToolType.INFOGRAPHIC -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseInfographicPayload(output.payloadJson) }
                                .getOrElse { com.example.data.InfographicPayload(output.title, "", emptyList(), emptyList(), "") }
                        }
                        NotebookInfographicViewer(
                            payload = payload,
                            isGu = isGu,
                            dark = dark,
                            editRequestCounter = editCounter,
                            onSaveEditedPayload = { edited ->
                                onSavePayload(edited.title, SmartNotebookHelper.infographicToJson(edited))
                            }
                        )
                    }
                    StudioToolType.REPORTS -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseReportPayload(output.payloadJson) }
                                .getOrElse { com.example.data.ReportPayload(output.title, output.payloadJson) }
                        }
                        NotebookReportsViewer(
                            payload = payload,
                            language = language,
                            dark = dark,
                            editRequestCounter = editCounter,
                            expandAllSignal = expandAllCounter,
                            collapseAllSignal = collapseAllCounter,
                            onSaveEditedPayload = { edited ->
                                onSavePayload(edited.title, SmartNotebookHelper.reportToJson(edited))
                            }
                        )
                    }
                    StudioToolType.SITES -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseSitesPayload(output.payloadJson) }
                                .getOrElse { com.example.data.SitesPayload(output.title, "", "", emptyList()) }
                        }
                        SitesGuideViewer(payload = payload, isGu = isGu, dark = dark)
                    }
                    StudioToolType.COMICS -> {
                        val payload = remember(output.payloadJson) {
                            runCatching { SmartNotebookHelper.parseComicsPayload(output.payloadJson) }
                                .getOrElse { com.example.data.ComicsPayload(output.title, emptyList()) }
                        }
                        NotebookComicsViewer(
                            payload = payload,
                            isGu = isGu,
                            dark = dark,
                            isPlaying = isPlaying,
                            onStopPlaying = { isPlaying = false },
                            editRequestCounter = editCounter,
                            onSaveEditedPayload = { edited ->
                                onSavePayload(edited.storyTitle, SmartNotebookHelper.comicsToJson(edited))
                            }
                        )
                    }
                }

                if (isFullscreen) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(CircleShape)
                            .clickable { isFullscreen = false }
                            .testTag("studio_exit_fullscreen_btn"),
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, StudioGold),
                        shadowElevation = 4.dp
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "ફુલસ્ક્રીન બંધ કરો" else "Exit fullscreen",
                            tint = accent,
                            modifier = Modifier.padding(12.dp).size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showSourcesDialog) {
        StudioSourcesDialog(
            sources = sources,
            isGu = isGu,
            dark = dark,
            onDismiss = { showSourcesDialog = false }
        )
    }
}

// 1. AUDIO OVERVIEW — 2-Host Gujarati Conversational TTS Player
@Composable
private fun AudioOverviewViewer(
    payload: AudioOverviewPayload,
    isGu: Boolean
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    var isPlaying by remember { mutableStateOf(false) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val guLocale = Locale("gu", "IN")
                val res = engine?.setLanguage(guLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.setLanguage(Locale("hi", "IN"))
                }
                ttsReady = true
            }
        }
        ttsInstance = engine
        onDispose {
            engine?.stop()
            engine?.shutdown()
            ttsInstance = null
        }
    }

    fun speakTurn(idx: Int) {
        val tts = ttsInstance ?: return
        val turns = payload.turns
        if (idx !in turns.indices) {
            isPlaying = false
            return
        }
        val turn = turns[idx]
        val isSecondHost = idx % 2 == 1 || turn.speaker.contains("મીરા") || turn.speaker.contains("Meera", ignoreCase = true)
        tts.setPitch(if (isSecondHost) 1.18f else 0.94f)
        tts.setSpeechRate(0.98f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                val next = idx + 1
                if (isPlaying && next < turns.size) {
                    currentIndex = next
                    speakTurn(next)
                } else {
                    isPlaying = false
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isPlaying = false
            }
        })
        tts.speak(turn.text, TextToSpeech.QUEUE_FLUSH, null, "nb_turn_$idx")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Royal Sage Player Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = RoyalSageGreen,
            border = BorderStroke(1.2.dp, StudioGold)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(StudioGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🎧", fontSize = 22.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = payload.title,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isGu) {
                                "૨-હોસ્ટ પોડકાસ્ટ (આરવ & મીરા) • ${payload.durationLabel} • ${payload.turns.size} સંવાદ"
                            } else {
                                "2-Host Podcast (Aarav & Meera) • ${payload.durationLabel}"
                            },
                            fontSize = 12.sp,
                            color = Color(0xFFD6E7DE)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (payload.turns.isEmpty()) return@Button
                            if (isPlaying) {
                                isPlaying = false
                                ttsInstance?.stop()
                            } else if (ttsReady) {
                                isPlaying = true
                                speakTurn(currentIndex.coerceIn(0, payload.turns.lastIndex))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = DeepInk),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) (if (isGu) "થોભો" else "Pause") else (if (isGu) "ઓડિયો ચલાવો" else "Play Audio"),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = {
                            if (payload.turns.isNotEmpty()) {
                                val next = (currentIndex + 1) % payload.turns.size
                                currentIndex = next
                                if (isPlaying) speakTurn(next)
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            isPlaying = false
                            currentIndex = 0
                            ttsInstance?.stop()
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = Color.White)
                    }
                }
            }
        }

        // Conversational Transcript
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            itemsIndexed(payload.turns) { idx, turn ->
                val active = idx == currentIndex && isPlaying
                val isSecond = idx % 2 == 1
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            currentIndex = idx
                            if (ttsReady) {
                                isPlaying = true
                                speakTurn(idx)
                            }
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) StudioSoftSage else cardBg,
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) RoyalSageGreen else borderCol)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${if (isSecond) "👩🏽‍🏫" else "👨🏽‍🏫"} ${turn.speaker}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSecond) StudioGold else RoyalSageGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = turn.text,
                            fontSize = 13.5.sp,
                            color = titleCol,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

// 2. VIDEO EXPLAINER — Illustrated Scene-by-Scene Slideshow with Narration TTS
@Composable
private fun VideoExplainerViewer(
    payload: VideoExplainerPayload,
    isGu: Boolean
) {
    val context = LocalContext.current
    val scenes = payload.scenes
    if (scenes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ દ્રશ્ય ઉપલબ્ધ નથી." else "No scenes available.")
        }
        return
    }
    var sceneIdx by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { st ->
            if (st == TextToSpeech.SUCCESS) {
                val res = engine?.setLanguage(Locale("gu", "IN"))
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

    LaunchedEffect(playing, sceneIdx) {
        val engine = tts ?: return@LaunchedEffect
        if (playing) {
            val s = scenes[sceneIdx]
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (playing && sceneIdx + 1 < scenes.size) {
                        sceneIdx += 1
                    } else {
                        playing = false
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    playing = false
                }
            })
            engine.speak(s.narration.ifBlank { s.title }, TextToSpeech.QUEUE_FLUSH, null, "vid_$sceneIdx")
        } else {
            engine.stop()
        }
    }

    val current = scenes[sceneIdx]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Illustrated Visual Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(listOf(RoyalSageGreen, Color(0xFF132C21)))
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, StudioGold)
                    ) {
                        Text(
                            text = if (isGu) "🎬 દ્રશ્ય ${sceneIdx + 1} / ${scenes.size}" else "🎬 Scene ${sceneIdx + 1} / ${scenes.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF3D590),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(text = "✨", fontSize = 20.sp)
                }

                Text(
                    text = current.title,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White
                )

                if (current.visualPrompt.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "🎨 ${current.visualPrompt}",
                            fontSize = 12.5.sp,
                            color = Color(0xFFE6EFEA),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                current.bulletPoints.forEach { pt ->
                    Text(
                        text = "•  $pt",
                        fontSize = 14.sp,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Narration Script Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (isGu) "🎙️ ગુજરાતી વર્ણન (Narration)" else "🎙️ Narration",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = current.narration,
                    fontSize = 14.sp,
                    color = DeepInk,
                    lineHeight = 21.sp
                )
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { if (sceneIdx > 0) sceneIdx -= 1 },
                enabled = sceneIdx > 0,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Button(
                onClick = { playing = !playing },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (playing) (if (isGu) "થોભો" else "Pause") else (if (isGu) "વિડિઓ ચલાવો" else "Play Slideshow"))
            }
            OutlinedButton(
                onClick = { if (sceneIdx < scenes.lastIndex) sceneIdx += 1 },
                enabled = sceneIdx < scenes.lastIndex,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

// 3. MIND MAP — Interactive Hierarchical Tree Diagram with Zoom + PNG Save & Share
@Composable
private fun MindMapViewer(
    payload: MindMapPayload,
    isGu: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var zoom by remember { mutableFloatStateOf(1f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Zoom & PNG Export Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.7f) }) {
                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = RoyalSageGreen)
            }
            Text(
                text = "${(zoom * 100).toInt()}%",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
            IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.8f) }) {
                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = RoyalSageGreen)
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderMindMapPng(payload) }
                        val res = withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_MindMap")
                        }
                        Toast.makeText(
                            context,
                            if (res.isSuccess) (if (isGu) "માઇન્ડ મેપ ગેલેરીમાં સેવ થયો ✓" else "Mind Map saved ✓")
                            else (if (isGu) "સેવ કરવામાં મુશ્કેલી આવી." else "Save failed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PNG", fontSize = 12.sp)
            }
            Button(
                onClick = {
                    scope.launch {
                        val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderMindMapPng(payload) }
                        withContext(Dispatchers.IO) {
                            DigitalInvitationGenerator.shareInvitationBitmap(context, bmp, payload.centralTopic, false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isGu) "શેર" else "Share", fontSize = 12.sp)
            }
        }

        // Scrollable Interactive Tree Diagram
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll)
                    .verticalScroll(vScroll)
                    .padding(16.dp)
            ) {
                val nodeScale = zoom
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((22 * nodeScale).dp)
                ) {
                    // Central Topic Node
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalSageGreen,
                        border = BorderStroke(2.dp, StudioGold),
                        modifier = Modifier.width((165 * nodeScale).dp)
                    ) {
                        Text(
                            text = payload.centralTopic,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = (14.5f * nodeScale).sp,
                            modifier = Modifier.padding((14 * nodeScale).dp)
                        )
                    }

                    // Connector Canvas Spine
                    Canvas(modifier = Modifier.width((28 * nodeScale).dp).height((payload.branches.size.coerceAtLeast(1) * 110 * nodeScale).dp)) {
                        val midY = size.height / 2f
                        drawLine(RoyalSageGreen, Offset(0f, midY), Offset(size.width / 2f, midY), strokeWidth = 4f)
                        drawLine(RoyalSageGreen, Offset(size.width / 2f, 24f), Offset(size.width / 2f, size.height - 24f), strokeWidth = 4f)
                        val count = payload.branches.size.coerceAtLeast(1)
                        val step = size.height / count
                        for (i in 0 until count) {
                            val y = step * i + step / 2f
                            drawLine(RoyalSageGreen, Offset(size.width / 2f, y), Offset(size.width, y), strokeWidth = 3f)
                        }
                    }

                    // Branches & Leaf Children
                    Column(verticalArrangement = Arrangement.spacedBy((14 * nodeScale).dp)) {
                        payload.branches.forEach { branch ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((14 * nodeScale).dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioSoftSage,
                                    border = BorderStroke(1.2.dp, StudioGold),
                                    modifier = Modifier.width((155 * nodeScale).dp)
                                ) {
                                    Text(
                                        text = branch.title,
                                        color = RoyalSageGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (13f * nodeScale).sp,
                                        modifier = Modifier.padding((10 * nodeScale).dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy((6 * nodeScale).dp)) {
                                    branch.children.forEach { child ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, StudioBorderLight),
                                            modifier = Modifier.width((200 * nodeScale).dp)
                                        ) {
                                            Text(
                                                text = "• $child",
                                                color = DeepInk,
                                                fontSize = (12f * nodeScale).sp,
                                                modifier = Modifier.padding(horizontal = (10 * nodeScale).dp, vertical = (7 * nodeScale).dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. SLIDE DECK — Swipeable HorizontalPager + Multi-page PDF Export
@Composable
private fun SlideDeckViewer(
    payload: SlideDeckPayload,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val slides = payload.slides
    if (slides.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (isGu) "કોઈ સ્લાઇડ ઉપલબ્ધ નથી." else "No slides available.")
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val slide = slides[page]
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, StudioBorderLight),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalSageGreen)
                            .padding(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "${payload.deckTitle} • ${page + 1}/${slides.size}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF3D590)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = slide.title,
                                fontFamily = NavinAiGujaratiSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = Color.White
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(StudioGold)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (slide.subtitle.isNotBlank()) {
                            Text(
                                text = slide.subtitle,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HomeMutedGray
                            )
                        }
                        slide.bullets.forEach { b ->
                            Text(
                                text = "•  $b",
                                fontSize = 14.5.sp,
                                color = DeepInk,
                                lineHeight = 22.sp
                            )
                        }
                        if (slide.takeaway.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioSoftSage,
                                border = BorderStroke(1.dp, StudioGold)
                            ) {
                                Text(
                                    text = "💡 ${slide.takeaway}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RoyalSageGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slide Navigation & Export PDF Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                },
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
            }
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
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isGu) "PDF એક્સપોર્ટ" else "Export PDF", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(slides.lastIndex)) }
                },
                enabled = pagerState.currentPage < slides.lastIndex,
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
            }
        }
    }
}
