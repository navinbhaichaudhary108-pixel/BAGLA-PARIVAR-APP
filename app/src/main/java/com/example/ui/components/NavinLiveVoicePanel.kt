package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.navinEditorialUiFontFamily

enum class LiveVoiceLanguage(
    val bcp47: String,
    val shortLabel: String
) {
    GUJARATI("gu-IN", "ગુજરાતી"),
    HINDI("hi-IN", "हिन्दी"),
    ENGLISH("en-IN", "English")
}

enum class LiveVoiceStage {
    LISTENING,
    THINKING,
    SPEAKING,
    READY
}

/**
 * Hands-Free Two-Way Live Voice Conversation Panel for Navin AI.
 * Designed for elders and family members with clear visual status, Gujarati/Hindi/English
 * voice selector, real-time speech preview, Mute toggle, Stop Speaking, and End Live Talk controls.
 */
@Composable
fun NavinLiveVoicePanel(
    stage: LiveVoiceStage,
    selectedLang: LiveVoiceLanguage,
    isMuted: Boolean,
    partialTranscript: String,
    isGu: Boolean,
    isDark: Boolean,
    onSelectLang: (LiveVoiceLanguage) -> Unit,
    onToggleMute: () -> Unit,
    onStopSpeaking: () -> Unit,
    onTapListenNow: () -> Unit,
    onEndLiveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiFont = navinEditorialUiFontFamily(isGu)
    val pulseTransition = rememberInfiniteTransition(label = "liveVoicePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val gradientBg = Brush.horizontalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF142E23), Color(0xFF1E4635))
        } else {
            listOf(Color(0xFF183B2C), Color(0xFF1E4635))
        }
    )
    val softSageAccent = Color(0xFFE8F0EC)
    val mintHighlight = Color(0xFF86C5A7)
    val statusText = when (stage) {
        LiveVoiceStage.LISTENING -> if (isGu) "🎙️ સાંભળી રહ્યા છીએ... નિરાંતે બોલો" else "🎙️ Listening... Speak naturally"
        LiveVoiceStage.THINKING -> if (isGu) "✨ Navin AI જવાબ તૈયાર કરી રહ્યા છે..." else "✨ Navin AI is thinking..."
        LiveVoiceStage.SPEAKING -> if (isGu) "🔊 Navin AI બોલી રહ્યા છે..." else "🔊 Navin AI is speaking..."
        LiveVoiceStage.READY -> if (isGu) "🎙️ લાઈવ વાતચીત ચાલુ છે — બોલવા માટે ટૅપ કરો" else "🎙️ Live Voice active — Tap to speak"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("navin_live_voice_panel"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, mintHighlight.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .scale(if (stage == LiveVoiceStage.LISTENING || stage == LiveVoiceStage.SPEAKING) pulseScale else 1f)
                        .clip(CircleShape)
                        .background(
                            when (stage) {
                                LiveVoiceStage.LISTENING -> Color(0xFF22C55E).copy(alpha = 0.28f)
                                LiveVoiceStage.SPEAKING -> mintHighlight.copy(alpha = 0.26f)
                                else -> Color.White.copy(alpha = 0.14f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (stage) {
                            LiveVoiceStage.SPEAKING -> Icons.AutoMirrored.Filled.VolumeUp
                            LiveVoiceStage.LISTENING -> Icons.Filled.Mic
                            else -> Icons.Filled.GraphicEq
                        },
                        contentDescription = statusText,
                        tint = softSageAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "લાઈવ વૉઇસ વાતચીત • હેન્ડ્સ-ફ્રી" else "Live Voice Talk • Hands-Free",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mintHighlight
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEndLiveVoice,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("navin_live_voice_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isGu) "લાઈવ વૉઇસ બંધ કરો" else "Close Live Voice",
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            if (partialTranscript.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“$partialTranscript”",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Language pills (ગુજરાતી / हिन्दी / English)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveVoiceLanguage.entries.forEach { lang ->
                    val selected = lang == selectedLang
                    Surface(
                        onClick = { onSelectLang(lang) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.White else Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 34.dp)
                            .testTag("navin_live_voice_lang_${lang.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang.shortLabel,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color(0xFF1E4635) else Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Action row: Mute/Unmute + Primary contextual button (Stop Speaking OR Speak Now)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleMute,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isMuted) Color(0xFFFCA5A5) else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("navin_live_voice_mute")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isMuted) {
                            if (isGu) "મ્યૂટ છે" else "Muted"
                        } else {
                            if (isGu) "અવાજ ચાલુ" else "Voice On"
                        },
                        style = TextStyle(fontFamily = uiFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }

                if (stage == LiveVoiceStage.SPEAKING) {
                    FilledTonalButton(
                        onClick = onStopSpeaking,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("navin_live_voice_stop_speak")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop Speaking",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "બોલવાનું રોકો" else "Stop Speaking",
                            style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = onTapListenNow,
                        enabled = stage != LiveVoiceStage.THINKING,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = softSageAccent,
                            contentColor = Color(0xFF1E4635)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("navin_live_voice_listen_now")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Speak Now",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when (stage) {
                                LiveVoiceStage.LISTENING -> if (isGu) "સાંભળી રહ્યા છીએ..." else "Listening..."
                                LiveVoiceStage.THINKING -> if (isGu) "જવાબ આવે છે..." else "Thinking..."
                                else -> if (isGu) "હવે બોલો" else "Speak Now"
                            },
                            style = TextStyle(fontFamily = uiFont, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
