package com.example.ui.screens

import android.media.MediaPlayer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.domain.GeneratedParivarTrack
import com.example.domain.ParivarMusicMood
import com.example.domain.ParivarMusicStudioEngine
import com.example.ui.theme.homeHeritageFontFamily
import com.example.ui.theme.notionHeadingFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StudioRoyalEmerald = Color(0xFF1E4635)
private val StudioDeepEmerald = Color(0xFF0E2B20)
private val StudioGold = Color(0xFFC69320)
private val StudioGoldSoft = Color(0xFFF6D983)
private val StudioCreamBg = Color(0xFFF7F5EE)
private val StudioDarkBg = Color(0xFF111814)
private val StudioCardBorder = Color(0xFFE5E7EB)

/**
 * "🎵 પરિવાર મ્યુઝિક અને ધૂન સ્ટુડિયો" (AI Celebration & Bhajan Audio Generator)
 * Allows Bagla Parivar members to generate celebratory Gujarati instrumental tunes
 * (Wedding Shehnai, Morning Bhajan, Birthday Wishes, Sneh Milan, Diwali/Garba) with
 * Play/Pause waveform scrubber, zero-permission MediaStore Download, and WhatsApp Share.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParivarMusicStudioScreen(
    language: AppLanguage,
    apiKey: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val uiFont = homeHeritageFontFamily(isGu)
    val headingFont = notionHeadingFontFamily(isGu)

    val pageBg = if (isDark) StudioDarkBg else StudioCreamBg
    val cardBg = if (isDark) Color(0xFF1A231E) else Color.White
    val cardBorder = if (isDark) Color(0xFF2D3C34) else StudioCardBorder
    val primaryInk = if (isDark) Color(0xFFF3F6F4) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7BDB1) else Color(0xFF55635C)

    var selectedMood by remember { mutableStateOf(ParivarMusicMood.LAGNA_SHARNAI) }
    var customPrompt by remember { mutableStateOf("") }
    var durationSeconds by remember { mutableIntStateOf(18) }
    var generating by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val generatedTracks = remember { mutableStateListOf<GeneratedParivarTrack>() }
    var activeTrack by remember { mutableStateOf<GeneratedParivarTrack?>(null) }

    // MediaPlayer lifecycle management
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var totalDurationMs by remember { mutableIntStateOf(18_000) }

    fun stopAndReleasePlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isPlaying = false
        playbackProgress = 0f
        currentPosMs = 0
    }

    fun startTrackPlayback(track: GeneratedParivarTrack) {
        stopAndReleasePlayer()
        activeTrack = track
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(track.audioFile.absolutePath)
                prepare()
                setOnCompletionListener {
                    isPlaying = false
                    playbackProgress = 1f
                    currentPosMs = duration.coerceAtLeast(1)
                }
                start()
            }
            mediaPlayer = mp
            totalDurationMs = mp.duration.coerceAtLeast(1000)
            isPlaying = true
        }.onFailure { err ->
            statusNotice = if (isGu) {
                "ઓડિયો ચલાવવામાં મુશ્કેલી આવી: ${err.localizedMessage ?: ""}"
            } else {
                "Could not play audio: ${err.localizedMessage ?: ""}"
            }
        }
    }

    fun togglePlayPause(track: GeneratedParivarTrack) {
        if (activeTrack?.id != track.id || mediaPlayer == null) {
            startTrackPlayback(track)
            return
        }
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                if (playbackProgress >= 0.99f) {
                    mp.seekTo(0)
                }
                mp.start()
                isPlaying = true
            }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying && mediaPlayer != null) {
            val mp = mediaPlayer ?: break
            val dur = runCatching { mp.duration }.getOrDefault(totalDurationMs).coerceAtLeast(1)
            val pos = runCatching { mp.currentPosition }.getOrDefault(0).coerceIn(0, dur)
            totalDurationMs = dur
            currentPosMs = pos
            playbackProgress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            delay(180L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAndReleasePlayer() }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = pageBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageBg,
                    titleContentColor = primaryInk
                ),
                title = {
                    Column {
                        Text(
                            text = if (isGu) "પરિવાર મ્યુઝિક સ્ટુડિયો" else "Parivar Music Studio",
                            style = TextStyle(
                                fontFamily = headingFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryInk
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "શુભ પ્રસંગ, લગ્ન શરણાઈ અને ભજન ધૂન" else "Celebration Tunes & Bhajan Melodies",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedInk
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            stopAndReleasePlayer()
                            onBack()
                        },
                        modifier = Modifier.testTag("music_studio_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Royal Heritage Music Studio Hero Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, StudioGold.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(StudioDeepEmerald, StudioRoyalEmerald, Color(0xFF143628))
                                    )
                                )
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = StudioGoldSoft.copy(alpha = 0.18f),
                                border = BorderStroke(1.5.dp, StudioGoldSoft),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = "Music Studio",
                                        tint = StudioGoldSoft,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isGu) "🎵 પરિવાર મ્યુઝિક અને ધૂન સ્ટુડિયો" else "🎵 Parivar Music & Tune Studio",
                                    style = TextStyle(
                                        fontFamily = headingFont,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioGoldSoft
                                    )
                                )
                                Text(
                                    text = if (isGu) {
                                        "લગ્ન શરણાઈ, પ્રભાતિયા ભજન, જન્મદિવસ કે સ્નેહમિલન માટે ક્ષણભરમાં શુભ ધૂન બનાવો અને પરિવારમાં શેર કરો."
                                    } else {
                                        "Compose auspicious Shehnai, morning Bhajan, Birthday, or Sneh Milan tunes instantly and share with family."
                                    },
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        color = Color.White.copy(alpha = 0.90f)
                                    )
                                )
                            }
                        }
                    }
                }

                // 2. Active Track Player Card (Shown immediately once a tune is generated)
                activeTrack?.let { current ->
                    item(key = "active_player_${current.id}") {
                        ParivarAudioPlayerCard(
                            track = current,
                            isPlaying = isPlaying,
                            progress = playbackProgress,
                            currentPosMs = currentPosMs,
                            totalDurationMs = totalDurationMs,
                            isGu = isGu,
                            isDark = isDark,
                            onTogglePlayPause = { togglePlayPause(current) },
                            onSeek = { newFraction ->
                                val mp = mediaPlayer
                                if (mp != null) {
                                    val targetMs = (newFraction * totalDurationMs).toInt().coerceIn(0, totalDurationMs)
                                    runCatching { mp.seekTo(targetMs) }
                                    currentPosMs = targetMs
                                    playbackProgress = newFraction
                                }
                            },
                            onDownload = {
                                coroutineScope.launch {
                                    val res = ParivarMusicStudioEngine.saveTrackToDownloads(context, current)
                                    res.fold(
                                        onSuccess = { savedPath ->
                                            Toast.makeText(
                                                context,
                                                if (isGu) "ધૂન સેવ થઈ ગઈ: $savedPath" else "Saved tune: $savedPath",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        },
                                        onFailure = {
                                            Toast.makeText(
                                                context,
                                                if (isGu) "ધૂન સેવ કરવામાં મુશ્કેલી આવી." else "Could not save audio file.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            },
                            onShare = {
                                ParivarMusicStudioEngine.shareTrackAudio(context, current, language)
                            }
                        )
                    }
                }

                // 3. Mood Preset Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isGu) "૧. શુભ પ્રસંગ અથવા મૂડ પસંદ કરો" else "1. Choose Celebration Mood",
                            style = TextStyle(
                                fontFamily = headingFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryInk
                            )
                        )
                        ParivarMusicMood.entries.forEach { mood ->
                            val isSelected = mood == selectedMood
                            Surface(
                                onClick = { selectedMood = mood },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    if (isDark) Color(0xFF1A3A2C) else Color(0xFFEDF6F1)
                                } else {
                                    cardBg
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) StudioRoyalEmerald else cardBorder
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.5.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_mood_${mood.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) StudioRoyalEmerald else StudioRoyalEmerald.copy(alpha = 0.10f),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = mood.emoji, fontSize = 20.sp)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mood.title(language),
                                            style = TextStyle(
                                                fontFamily = headingFont,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk
                                            )
                                        )
                                        Text(
                                            text = mood.subtitle(language),
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 12.sp,
                                                color = mutedInk
                                            )
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = StudioRoyalEmerald
                                        ) {
                                            Text(
                                                text = if (isGu) "પસંદ કરેલ" else "Selected",
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Optional Custom Prompt & Duration + Generate Button
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isGu) "૨. ખાસ પ્રસંગ કે પસંદગી લખો (વૈકલ્પિક)" else "2. Custom Theme or Occasion (Optional)",
                                style = TextStyle(
                                    fontFamily = headingFont,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryInk
                                )
                            )
                            OutlinedTextField(
                                value = customPrompt,
                                onValueChange = { customPrompt = it.take(140) },
                                placeholder = {
                                    Text(
                                        text = if (isGu) "દા.ત. દાદાજીના જન્મદિવસ માટે શાંત વાંસળી ધૂન..." else "e.g. Joyful wedding shehnai for family celebration...",
                                        style = TextStyle(fontFamily = uiFont, fontSize = 13.5.sp)
                                    )
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioRoyalEmerald,
                                    unfocusedBorderColor = cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_studio_prompt_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isGu) "અવધિ:" else "Length:",
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = mutedInk
                                    )
                                )
                                listOf(15, 22).forEach { secs ->
                                    val selectedDur = durationSeconds == secs
                                    Surface(
                                        onClick = { durationSeconds = secs },
                                        shape = RoundedCornerShape(99.dp),
                                        color = if (selectedDur) StudioRoyalEmerald else Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedDur) StudioRoyalEmerald else cardBorder
                                        ),
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isGu) "$secs સેકન્ડ" else "${secs}s",
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selectedDur) Color.White else primaryInk
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            if (statusNotice != null) {
                                Text(
                                    text = statusNotice!!,
                                    style = TextStyle(fontFamily = uiFont, fontSize = 12.5.sp, color = Color(0xFFB45309))
                                )
                            }

                            Button(
                                onClick = {
                                    if (generating) return@Button
                                    generating = true
                                    statusNotice = null
                                    stopAndReleasePlayer()
                                    coroutineScope.launch {
                                        val res = runCatching {
                                            ParivarMusicStudioEngine.generateTrack(
                                                context = context,
                                                mood = selectedMood,
                                                customPrompt = customPrompt,
                                                durationSeconds = durationSeconds,
                                                apiKey = apiKey,
                                                language = language
                                            )
                                        }
                                        generating = false
                                        res.fold(
                                            onSuccess = { track ->
                                                generatedTracks.add(0, track)
                                                startTrackPlayback(track)
                                            },
                                            onFailure = { err ->
                                                statusNotice = if (isGu) {
                                                    "ધૂન બનાવવામાં મુશ્કેલી આવી. ફરી પ્રયાસ કરો."
                                                } else {
                                                    "Could not generate tune: ${err.localizedMessage ?: "Please try again."}"
                                                }
                                            }
                                        )
                                    }
                                },
                                enabled = !generating,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioRoyalEmerald,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("music_studio_generate_button")
                            ) {
                                if (generating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.4.dp,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (isGu) "શુભ ધૂન તૈયાર થઈ રહી છે..." else "Composing celebration tune...",
                                        style = TextStyle(fontFamily = uiFont, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isGu) "🎵 શુભ ધૂન બનાવો" else "🎵 Generate Festive Tune",
                                        style = TextStyle(fontFamily = uiFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Recent Generated Tunes in This Session
                if (generatedTracks.size > 1) {
                    item {
                        Text(
                            text = if (isGu) "બનાવેલી ધૂનો" else "Created Tunes",
                            style = TextStyle(
                                fontFamily = headingFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryInk
                            )
                        )
                    }
                    items(generatedTracks, key = { it.id }) { trk ->
                        val isCurrent = activeTrack?.id == trk.id
                        Surface(
                            onClick = { togglePlayPause(trk) },
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) StudioRoyalEmerald else cardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = trk.mood.emoji, fontSize = 20.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGu) trk.titleGu else trk.titleEn,
                                        style = TextStyle(
                                            fontFamily = headingFont,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryInk
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${trk.durationSeconds}s • ${trk.source.label(language)}",
                                        style = TextStyle(fontFamily = uiFont, fontSize = 11.5.sp, color = mutedInk),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (isCurrent && isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play",
                                    tint = StudioRoyalEmerald
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun ParivarAudioPlayerCard(
    track: GeneratedParivarTrack,
    isPlaying: Boolean,
    progress: Float,
    currentPosMs: Int,
    totalDurationMs: Int,
    isGu: Boolean,
    isDark: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit
) {
    val uiFont = homeHeritageFontFamily(isGu)
    val headingFont = notionHeadingFontFamily(isGu)
    val cardBg = if (isDark) Color(0xFF16271F) else Color.White
    val primaryInk = if (isDark) Color(0xFFF3F6F4) else Color(0xFF17251E)
    val mutedInk = if (isDark) Color(0xFFA7BDB1) else Color(0xFF55635C)

    val waveAnim = rememberInfiniteTransition(label = "musicWave")
    val wavePhase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wavePhase"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.5.dp, StudioGold.copy(alpha = 0.65f)),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_studio_player_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = StudioRoyalEmerald,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("music_studio_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = StudioGoldSoft,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) track.titleGu else track.titleEn,
                        style = TextStyle(
                            fontFamily = headingFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.subtitleGu,
                        style = TextStyle(fontFamily = uiFont, fontSize = 12.sp, color = mutedInk),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Source Badge
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = StudioRoyalEmerald.copy(alpha = if (isDark) 0.35f else 0.10f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = if (isDark) StudioGoldSoft else StudioRoyalEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = track.source.label(if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH),
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) StudioGoldSoft else StudioRoyalEmerald
                        )
                    )
                }
            }

            // Animated Waveform Bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                track.waveformBars.forEachIndexed { idx, amp ->
                    val barFrac = idx.toFloat() / track.waveformBars.size.coerceAtLeast(1)
                    val isPlayed = barFrac <= progress
                    val liveBounce = if (isPlaying) {
                        val mod = if (idx % 2 == 0) wavePhase else (1f - wavePhase)
                        (amp * (0.72f + 0.36f * mod)).coerceIn(0.18f, 1f)
                    } else {
                        amp
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((liveBounce * 38f).dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (isPlayed) StudioRoyalEmerald else StudioGold.copy(alpha = 0.38f)
                            )
                    )
                }
            }

            // Scrubber + Elapsed/Total Time
            Column {
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = onSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = StudioRoyalEmerald,
                        activeTrackColor = StudioRoyalEmerald,
                        inactiveTrackColor = StudioGold.copy(alpha = 0.25f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(currentPosMs),
                        style = TextStyle(fontFamily = uiFont, fontSize = 11.5.sp, color = mutedInk)
                    )
                    Text(
                        text = formatMs(totalDurationMs),
                        style = TextStyle(fontFamily = uiFont, fontSize = 11.5.sp, color = mutedInk)
                    )
                }
            }

            // Download & Share Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDownload,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioRoyalEmerald.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDark) StudioGoldSoft else StudioRoyalEmerald
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("music_studio_download")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "સેવ કરો" else "Save WAV",
                        style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
                FilledTonalButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = StudioRoyalEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("music_studio_share")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "શેર કરો" else "Share",
                        style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%02d:%02d".format(mins, secs)
}
