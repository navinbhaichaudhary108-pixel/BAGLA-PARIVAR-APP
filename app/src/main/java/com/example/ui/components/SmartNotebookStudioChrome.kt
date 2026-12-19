package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NotebookSource
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

data class StudioOverflowAction(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: () -> Unit
)

/**
 * Shared NotebookLM-style Header for ALL Studio Viewers:
 * - Row 1: Back (`←`), truncated title, `⋮` Menu, Close (`×`)
 * - Row 2: `View X source` clickable pill badge + action icons (Play/Slideshow, Edit, Share, Open in New, Regenerate)
 */
@Composable
internal fun StudioViewerTopChrome(
    title: String,
    sourceCount: Int,
    isGu: Boolean,
    dark: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onViewSources: () -> Unit,
    onPlayClick: (() -> Unit)? = null,
    isPlaying: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    onShareClick: () -> Unit,
    onOpenInNewClick: (() -> Unit)? = null,
    onRegenerateClick: () -> Unit,
    overflowActions: List<StudioOverflowAction> = emptyList()
) {
    val bg = if (dark) Color(0xFF111814) else Color(0xFFFAF8F5)
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight

    var overflowOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .statusBarsPadding()
    ) {
        // Row 1: Back Arrow + Truncated Title + Overflow Menu + Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("studio_viewer_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isGu) "પાછા" else "Back",
                    tint = accent
                )
            }
            Text(
                text = title,
                fontFamily = NavinAiGujaratiSerifFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                color = titleCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .testTag("studio_viewer_title")
            )
            Box {
                IconButton(
                    onClick = { overflowOpen = true },
                    modifier = Modifier.testTag("studio_viewer_overflow_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = if (isGu) "વધુ વિકલ્પો" else "More options",
                        tint = accent
                    )
                }
                DropdownMenu(
                    expanded = overflowOpen,
                    onDismissRequest = { overflowOpen = false }
                ) {
                    overflowActions.forEach { act ->
                        DropdownMenuItem(
                            text = { Text(act.label, fontFamily = NotoSansGujaratiFamily) },
                            leadingIcon = act.icon?.let { ic ->
                                { Icon(ic, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) }
                            },
                            onClick = {
                                overflowOpen = false
                                act.onClick()
                            }
                        )
                    }
                    if (overflowActions.isNotEmpty()) {
                        HorizontalDivider()
                    }
                    DropdownMenuItem(
                        text = { Text(if (isGu) "સ્ત્રોતો જુઓ" else "View sources", fontFamily = NotoSansGujaratiFamily) },
                        leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            overflowOpen = false
                            onViewSources()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isGu) "શેર કરો" else "Share", fontFamily = NotoSansGujaratiFamily) },
                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            overflowOpen = false
                            onShareClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isGu) "ફરીથી બનાવો" else "Regenerate", fontFamily = NotoSansGujaratiFamily) },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = StudioGold, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            overflowOpen = false
                            onRegenerateClick()
                        }
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("studio_viewer_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isGu) "બંધ કરો" else "Close",
                    tint = accent
                )
            }
        }

        // Row 2: `View X source` Pill Badge + Compact Action Icons (Play, Edit, Share, Open in New, Regenerate)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val safeCount = sourceCount.coerceAtLeast(1)
            val srcLabel = if (isGu) {
                "$safeCount સ્ત્રોત જુઓ"
            } else {
                if (safeCount == 1) "View 1 source" else "View $safeCount sources"
            }
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onViewSources)
                    .testTag("studio_viewer_view_source_badge"),
                shape = RoundedCornerShape(50),
                color = cardBg,
                border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = srcLabel,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (onPlayClick != null) {
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.testTag("studio_viewer_play_btn")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) {
                                if (isGu) "થોભો" else "Pause"
                            } else {
                                if (isGu) "ચલાવો / સ્લાઇડશો" else "Play / Slideshow"
                            },
                            tint = accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                if (onEditClick != null) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("studio_viewer_edit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "સંપાદિત કરો" else "Edit",
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.testTag("studio_viewer_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = if (isGu) "શેર કરો" else "Share",
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (onOpenInNewClick != null) {
                    IconButton(
                        onClick = onOpenInNewClick,
                        modifier = Modifier.testTag("studio_viewer_open_new_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = if (isGu) "ફુલસ્ક્રીનમાં ખોલો" else "Open in new / Fullscreen",
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRegenerateClick,
                    modifier = Modifier.testTag("studio_viewer_regenerate_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = if (isGu) "ફરીથી બનાવો" else "Regenerate",
                        tint = StudioGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = borderCol, thickness = 1.dp)
    }
}

/**
 * Shared Fixed Bottom Feedback Bar for ALL Studio Viewers:
 * Rounded pill buttons for `Good content` / `Bad content` (or `Good report` / `Bad report`).
 */
@Composable
internal fun StudioViewerFeedbackFooter(
    feedback: Int,
    isGu: Boolean,
    dark: Boolean,
    isReport: Boolean = false,
    onFeedbackChange: (Int) -> Unit
) {
    val bg = if (dark) Color(0xFF111814) else Color(0xFFFAF8F5)
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else StudioBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val goodSelected = feedback == 1
    val badSelected = feedback == -1

    val goodLabel = if (isReport) {
        if (isGu) "સારો રિપોર્ટ" else "Good report"
    } else {
        if (isGu) "સારી સામગ્રી" else "Good content"
    }
    val badLabel = if (isReport) {
        if (isGu) "સુધારા જરૂરી" else "Bad report"
    } else {
        if (isGu) "સુધારા જરૂરી" else "Bad content"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = borderCol, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("studio_viewer_feedback_bar"),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onFeedbackChange(1) }
                    .testTag("studio_good_feedback_btn"),
                shape = RoundedCornerShape(50),
                color = if (goodSelected) accent else cardBg,
                border = BorderStroke(1.dp, if (goodSelected) accent else borderCol)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (goodSelected) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = goodLabel,
                        tint = if (goodSelected) Color.White else accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = goodLabel,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (goodSelected) Color.White else accent,
                        maxLines = 1
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onFeedbackChange(-1) }
                    .testTag("studio_bad_feedback_btn"),
                shape = RoundedCornerShape(50),
                color = if (badSelected) Color(0xFFB91C1C) else cardBg,
                border = BorderStroke(1.dp, if (badSelected) Color(0xFFB91C1C) else borderCol)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (badSelected) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = badLabel,
                        tint = if (badSelected) Color.White else HomeMutedGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = badLabel,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (badSelected) Color.White else HomeMutedGray,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun StudioSourcesDialog(
    sources: List<NotebookSource>,
    isGu: Boolean,
    dark: Boolean,
    onDismiss: () -> Unit
) {
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (dark) HomeCardDarkSurface else Color.White,
        title = {
            Text(
                text = if (isGu) "જોડાયેલ સ્ત્રોતો (${sources.size})" else "Referenced Sources (${sources.size})",
                fontFamily = NavinAiGujaratiSerifFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        },
        text = {
            if (sources.isEmpty()) {
                Text(
                    text = if (isGu) "કોઈ સ્ત્રોત ઉપલબ્ધ નથી." else "No sources linked yet.",
                    color = HomeMutedGray
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sources.forEach { src ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (dark) Color(0xFF1F2D26) else StudioSoftSage,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${src.type.emoji} ${src.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = titleCol
                                )
                                Text(
                                    text = if (isGu) src.type.guLabel else src.type.enLabel,
                                    fontSize = 11.5.sp,
                                    color = HomeMutedGray
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "બંધ કરો" else "Close", color = accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
