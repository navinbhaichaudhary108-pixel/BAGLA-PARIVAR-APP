package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AUDIO_OVERVIEW_LANGUAGES
import com.example.data.ChatResponseLength
import com.example.data.ChatResponseStyle
import com.example.data.SitesPayload
import com.example.data.StudioToolType
import com.example.ui.theme.DeepInk
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen

private val NotebookGold = Color(0xFFC5A059)
private val NotebookSoftSage = Color(0xFFE8F0EC)
private val NotebookSoftGoldBg = Color(0xFFFCF6E8)
private val NotebookDarkSageSurface = Color(0xFF1E2B24)
private val NotebookDarkGoldSurface = Color(0xFF2D2618)

/**
 * 4 clean action buttons beneath the AI Source Summary Card and every AI reply:
 * Pin/Save to Note, Copy, Thumbs Up, Thumbs Down (all 48.dp touch targets).
 */
@Composable
fun ChatResponseActionsRow(
    isGu: Boolean,
    feedback: Int,
    accent: Color,
    mutedCol: Color,
    tagPrefix: String,
    onPinToNote: () -> Unit,
    onCopy: () -> Unit,
    onThumbsUp: () -> Unit,
    onThumbsDown: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_actions_row"),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPinToNote,
            modifier = Modifier.testTag("${tagPrefix}_pin_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = if (isGu) "નોટમાં પિન કરો" else "Save to note",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onCopy,
            modifier = Modifier.testTag("${tagPrefix}_copy_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = if (isGu) "કોપી કરો" else "Copy",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onThumbsUp,
            modifier = Modifier.testTag("${tagPrefix}_thumbs_up_btn")
        ) {
            Icon(
                imageVector = if (feedback == 1) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                contentDescription = if (isGu) "સારો જવાબ" else "Good response",
                tint = if (feedback == 1) RoyalSageGreen else mutedCol,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onThumbsDown,
            modifier = Modifier.testTag("${tagPrefix}_thumbs_down_btn")
        ) {
            Icon(
                imageVector = if (feedback == -1) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                contentDescription = if (isGu) "ખરાબ જવાબ" else "Bad response",
                tint = if (feedback == -1) Color(0xFFB91C1C) else mutedCol,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Rounded floating NotebookLM Chat input bar with:
 * - Left Settings/Filter icon (style/length + voice)
 * - Input: "Ask a question or create something"
 * - Active source counter pill (`📄 (N)`)
 * - Circular send arrow (`↑`)
 * - Subtle disclaimer below input bar
 */
@Composable
fun ChatFloatingInputBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    activeSourceCount: Int,
    isGu: Boolean,
    busy: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onOpenSettings: () -> Unit,
    onSourcesPillClick: () -> Unit,
    onSend: () -> Unit
) {
    val canSend = !busy && inputText.isNotBlank()
    val pillBg = if (dark) NotebookDarkSageSurface else NotebookSoftSage

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_floating_input_bar"),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = BorderStroke(1.2.dp, if (inputText.isNotBlank()) NotebookGold else borderCol),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("chat_style_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = if (isGu) "જવાબની શૈલી સેટિંગ્સ" else "Response style settings",
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (isGu) "પ્રશ્ન પૂછો અથવા કંઈક બનાવો" else "Ask a question or create something",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 13.5.sp,
                            color = mutedCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        maxLines = 3,
                        textStyle = TextStyle(
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 14.sp,
                            color = titleCol
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notebook_chat_input")
                    )
                }

                Spacer(Modifier.width(4.dp))

                // Active Source Counter Pill: 📄 (1)
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSourcesPillClick)
                        .testTag("chat_source_counter_pill"),
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "($activeSourceCount)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                    }
                }

                // Circular Send Arrow (↑)
                IconButton(
                    onClick = { if (canSend) onSend() },
                    enabled = canSend,
                    modifier = Modifier.testTag("notebook_chat_send_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (canSend) RoyalSageGreen else pillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = if (isGu) "મોકલો" else "Send",
                            tint = if (canSend) Color.White else accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = if (isGu) {
                "Navin AI નોટબુકથી ભૂલ થઈ શકે છે, તેથી ફરીથી ચકાસી લો."
            } else {
                "Navin AI Notebook can make mistakes, so double-check it."
            },
            fontFamily = NotoSansGujaratiFamily,
            fontSize = 11.sp,
            color = mutedCol,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("chat_disclaimer_text")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatStyleSettingsDialog(
    isGu: Boolean,
    selectedStyle: ChatResponseStyle,
    selectedLength: ChatResponseLength,
    onSelectStyle: (ChatResponseStyle) -> Unit,
    onSelectLength: (ChatResponseLength) -> Unit,
    onStartVoiceInput: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftStyle by remember(selectedStyle) { mutableStateOf(selectedStyle) }
    var draftLength by remember(selectedLength) { mutableStateOf(selectedLength) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "જવાબની શૈલી અને લંબાઈ" else "Configure Chat Style",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isGu) "જવાબની શૈલી (Style)" else "Response Style",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChatResponseStyle.entries.forEach { st ->
                        val active = st == draftStyle
                        FilterChip(
                            selected = active,
                            onClick = { draftStyle = st },
                            label = {
                                Text(
                                    text = if (isGu) st.guLabel else st.enLabel,
                                    fontSize = 12.5.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalSageGreen,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("chat_style_opt_${st.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = if (isGu) "જવાબની લંબાઈ (Length)" else "Response Length",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChatResponseLength.entries.forEach { len ->
                        val active = len == draftLength
                        FilterChip(
                            selected = active,
                            onClick = { draftLength = len },
                            label = {
                                Text(
                                    text = if (isGu) len.guLabel else len.enLabel,
                                    fontSize = 12.5.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NotebookGold,
                                selectedLabelColor = DeepInk
                            ),
                            modifier = Modifier.testTag("chat_len_opt_${len.name.lowercase()}")
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onStartVoiceInput()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "વૉઇસ દ્વારા પ્રશ્ન પૂછો" else "Ask by Voice",
                        color = RoyalSageGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSelectStyle(draftStyle)
                    onSelectLength(draftLength)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier.testTag("chat_style_apply_btn")
            ) {
                Text(if (isGu) "લાગુ કરો" else "Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

/**
 * Studio Tab Top Language Banner listing all 10 Audio Overview languages.
 */
@Composable
fun StudioAudioLanguagesBanner(
    selectedLanguage: String,
    isGu: Boolean,
    dark: Boolean,
    accent: Color,
    titleCol: Color,
    onSelectLanguage: (String) -> Unit
) {
    val bgColor = if (dark) NotebookDarkSageSurface else NotebookSoftSage
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_languages_banner"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isGu) "Audio Overview ભાષા પસંદ કરો:" else "Create an Audio Overview in:",
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AUDIO_OVERVIEW_LANGUAGES.forEach { lang ->
                    val isSelected = lang == selectedLanguage
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(30.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectLanguage(lang) }
                            .testTag("studio_lang_$lang"),
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) RoyalSageGreen else Color.Transparent,
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (isSelected) NotebookGold else accent.copy(alpha = 0.35f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lang,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else titleCol,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Immersive Audio Promo Banner with "Try it" button & `×` dismiss icon.
 */
@Composable
fun StudioImmersiveAudioPromoBanner(
    isGu: Boolean,
    dark: Boolean,
    busy: Boolean,
    onTryIt: () -> Unit,
    onDismiss: () -> Unit
) {
    val bgColor = if (dark) NotebookDarkGoldSurface else NotebookSoftGoldBg
    val textCol = if (dark) Color(0xFFF6E7C1) else DeepInk

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_immersive_promo_banner"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, NotebookGold.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(RoyalSageGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = if (isGu) {
                    "નવો ઇમર્સિવ ઓડિયો વિકલ્પ અજમાવો!"
                } else {
                    "Try the new Immersive Audio option!"
                },
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textCol,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onTryIt,
                enabled = !busy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("studio_immersive_try_btn")
            ) {
                Text(
                    text = if (isGu) "અજમાવો" else "Try it",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("studio_immersive_dismiss_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isGu) "બંધ કરો" else "Dismiss",
                    tint = textCol.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Clean 2-Column Studio Action Grid Card with optional `New!` badge.
 */
@Composable
fun StudioToolGridCard(
    tool: StudioToolType,
    isGu: Boolean,
    dark: Boolean,
    busy: Boolean,
    cardBg: Color,
    borderCol: Color,
    titleCol: Color,
    mutedCol: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !busy, onClick = onClick)
            .testTag("studio_tool_${tool.name.lowercase()}"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (tool.isNew) NotebookGold.copy(alpha = 0.8f) else borderCol)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (dark) NotebookDarkSageSurface else NotebookSoftSage),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = tool.emoji, fontSize = 18.sp)
                }
                if (tool.isNew) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalSageGreen,
                        border = BorderStroke(0.8.dp, NotebookGold)
                    ) {
                        Text(
                            text = if (isGu) "નવું!" else "New!",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF7E5B4),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = NotebookGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = if (isGu) tool.guTitle else tool.enTitle,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isGu) tool.guSubtitle else tool.enSubtitle,
                fontSize = 11.sp,
                color = mutedCol,
                lineHeight = 14.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Centered Studio Output Area Empty State with Sparkle icon.
 */
@Composable
fun StudioEmptyOutputState(
    isGu: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_empty_output_state"),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (dark) NotebookDarkSageSurface else NotebookSoftSage,
                border = BorderStroke(1.2.dp, NotebookGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = if (isGu) "તમે બનાવેલી વસ્તુઓ અહીં દેખાશે" else "Things you create will land here",
                fontFamily = NavinAiGujaratiSerifFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = titleCol,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isGu) {
                    "તમારા સોર્સના આધારે કંઈક નવું બનાવવા ઉપરના કોઈપણ વિકલ્પ પર ટૅપ કરો."
                } else {
                    "Click an option above to create something new based on your sources."
                },
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 12.5.sp,
                color = mutedCol,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Clean web-style Study Guide Microsite viewer for the 10th Studio Tool (`Sites`).
 */
@Composable
fun SitesGuideViewer(
    payload: SitesPayload,
    isGu: Boolean,
    dark: Boolean
) {
    val cardBg = if (dark) Color(0xFF1A241F) else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else Color(0xFFE2E8E4)
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(RoyalSageGreen, Color(0xFF11291F))))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isGu) "🌐 સ્ટડી ગાઇડ સાઇટ" else "🌐 Study Guide Site",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5D893)
                )
                Text(
                    text = payload.siteTitle,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White
                )
                if (payload.tagline.isNotBlank()) {
                    Text(
                        text = payload.tagline,
                        fontSize = 13.sp,
                        color = Color(0xFFD6E7DE)
                    )
                }
                if (payload.heroSummary.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = payload.heroSummary,
                        fontSize = 13.5.sp,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        payload.sections.forEachIndexed { idx, sec ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${idx + 1}. ${sec.heading}",
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (dark) Color(0xFF81C5A3) else RoyalSageGreen
                    )
                    if (sec.summary.isNotBlank()) {
                        Text(
                            text = sec.summary,
                            fontSize = 13.5.sp,
                            color = titleCol,
                            lineHeight = 20.sp
                        )
                    }
                    sec.highlights.forEach { hl ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("✦", color = NotebookGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = hl,
                                fontSize = 13.sp,
                                color = titleCol,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
