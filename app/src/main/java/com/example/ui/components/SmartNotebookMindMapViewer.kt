package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MindMapPayload
import com.example.data.NotebookSource
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.SmartNotebookExportHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val MindMapGold = Color(0xFFC5A059)
private val MindMapLineLight = Color(0xFF4C725F)
private val MindMapLineDark = Color(0xFF7DB097)

private data class BranchPalette(val bgLight: Color, val bgDark: Color, val border: Color, val textLight: Color)

private val BranchPalettes = listOf(
    BranchPalette(Color(0xFFE6F0EB), Color(0xFF1F332A), Color(0xFF1E4635), Color(0xFF1A3D2E)),
    BranchPalette(Color(0xFFFCF3DF), Color(0xFF332917), Color(0xFFC5A059), Color(0xFF6B4F12)),
    BranchPalette(Color(0xFFE6EFF2), Color(0xFF1D2E35), Color(0xFF3B6E82), Color(0xFF234B5A)),
    BranchPalette(Color(0xFFF3EAE6), Color(0xFF322520), Color(0xFF8E5A47), Color(0xFF613A2C)),
    BranchPalette(Color(0xFFECEFE4), Color(0xFF262D1F), Color(0xFF5D7043), Color(0xFF3B4A27)),
    BranchPalette(Color(0xFFEDEAF4), Color(0xFF282336), Color(0xFF67568B), Color(0xFF443662))
)

/**
 * Full-screen NotebookLM-style Interactive Mind Map Viewer Dialog:
 * - Top Header: Back (`←`), truncated title, Share, Expand/Fullscreen, Sparkle/Regenerate, `⋮` Menu, Close (`×`)
 * - Source badge pill: `View 1 source`
 * - Left vertical floating controls: Expand/Collapse All (`↕`), Zoom In (`+`), Zoom Out (`-`), Download (`↓`)
 * - Smooth pan/zoom interactive tree canvas with curved Bézier lines, color-coded topic nodes,
 *   and clickable `>` / `<` circular chevrons to dynamically expand/collapse sub-topics
 * - Fixed bottom Feedback pills: `Good content` (👍) and `Bad content` (👎)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveMindMapDialog(
    title: String,
    payload: MindMapPayload,
    sources: List<NotebookSource>,
    sourceCount: Int,
    feedback: Int,
    isGu: Boolean,
    dark: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onFeedbackChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageBg = if (dark) Color(0xFF111814) else HomeCreamBackground
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk
    val borderCol = if (dark) Color(0xFF2B3831) else Color(0xFFE2E8E4)

    var isFullscreen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var showSourcesDialog by remember { mutableStateOf(false) }

    var rootExpanded by remember { mutableStateOf(true) }
    val expandedBranches = remember(payload) {
        mutableStateMapOf<Int, Boolean>().apply {
            payload.branches.indices.forEach { put(it, true) }
        }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val anyCollapsed = !rootExpanded || payload.branches.indices.any { expandedBranches[it] != true }

    fun expandAll() {
        rootExpanded = true
        payload.branches.indices.forEach { expandedBranches[it] = true }
    }

    fun collapseAll() {
        payload.branches.indices.forEach { expandedBranches[it] = false }
    }

    fun exportPng() {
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
    }

    val effectiveSourceCount = sourceCount.coerceAtLeast(sources.size)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("interactive_mind_map_dialog"),
            containerColor = pageBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!isFullscreen) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = pageBg),
                        navigationIcon = {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("mind_map_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isGu) "પાછા" else "Back",
                                    tint = accent
                                )
                            }
                        },
                        title = {
                            Text(
                                text = title.ifBlank { payload.centralTopic },
                                fontFamily = NavinAiGujaratiSerifFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = titleCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = onShare,
                                modifier = Modifier.testTag("mind_map_share_btn")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = if (isGu) "શેર કરો" else "Share", tint = accent, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { isFullscreen = true },
                                modifier = Modifier.testTag("mind_map_fullscreen_btn")
                            ) {
                                Icon(Icons.Filled.OpenInFull, contentDescription = if (isGu) "ફુલસ્ક્રીન" else "Fullscreen", tint = accent, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = onRegenerate,
                                modifier = Modifier.testTag("mind_map_regenerate_btn")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = if (isGu) "ફરીથી બનાવો" else "Regenerate", tint = MindMapGold, modifier = Modifier.size(20.dp))
                            }
                            Box {
                                IconButton(
                                    onClick = { overflowOpen = true },
                                    modifier = Modifier.testTag("mind_map_overflow_btn")
                                ) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = if (isGu) "વધુ વિકલ્પો" else "More", tint = accent, modifier = Modifier.size(20.dp))
                                }
                                DropdownMenu(
                                    expanded = overflowOpen,
                                    onDismissRequest = { overflowOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isGu) "વ્યૂ રીસેટ કરો" else "Reset view") },
                                        onClick = {
                                            overflowOpen = false
                                            zoom = 1f
                                            panOffset = Offset.Zero
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isGu) "બધા ખોલો" else "Expand all") },
                                        onClick = {
                                            overflowOpen = false
                                            expandAll()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isGu) "બધા બંધ કરો" else "Collapse all") },
                                        onClick = {
                                            overflowOpen = false
                                            collapseAll()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isGu) "PNG ડાઉનલોડ" else "Download PNG") },
                                        onClick = {
                                            overflowOpen = false
                                            exportPng()
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("studio_viewer_close_btn")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = if (isGu) "બંધ કરો" else "Close", tint = accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Interactive Pan/Zoom Mind Map Canvas
                InteractiveMindMapCanvas(
                    payload = payload,
                    rootExpanded = rootExpanded,
                    expandedSnapshot = expandedBranches.toMap(),
                    zoom = zoom,
                    panOffset = panOffset,
                    dark = dark,
                    onToggleRoot = { rootExpanded = !rootExpanded },
                    onToggleBranch = { idx ->
                        val curr = expandedBranches[idx] ?: true
                        expandedBranches[idx] = !curr
                    },
                    onTransform = { panDelta, zoomDelta ->
                        zoom = (zoom * zoomDelta).coerceIn(0.45f, 2.2f)
                        panOffset += panDelta
                    }
                )

                // Top-left Source Badge Pill (`View 1 source`)
                if (!isFullscreen) {
                    val srcLabel = if (isGu) {
                        "$effectiveSourceCount સ્ત્રોત જુઓ"
                    } else {
                        if (effectiveSourceCount == 1) "View 1 source" else "View $effectiveSourceCount sources"
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 14.dp, top = 8.dp)
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showSourcesDialog = true }
                            .testTag("mind_map_view_source_badge"),
                        shape = RoundedCornerShape(50),
                        color = cardBg,
                        border = BorderStroke(1.dp, MindMapGold.copy(alpha = 0.7f)),
                        shadowElevation = 2.dp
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
                } else {
                    // Compact Exit Fullscreen Button
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(CircleShape)
                            .clickable { isFullscreen = false }
                            .testTag("mind_map_exit_fullscreen_btn"),
                        shape = CircleShape,
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol),
                        shadowElevation = 3.dp
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloseFullscreen,
                            contentDescription = if (isGu) "ફુલસ્ક્રીન બંધ કરો" else "Exit fullscreen",
                            tint = accent,
                            modifier = Modifier.padding(12.dp).size(20.dp)
                        )
                    }
                }

                // Left Vertical Floating Controls: Expand/Collapse All, Zoom In, Zoom Out, Download
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .testTag("mind_map_left_controls"),
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, borderCol),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = { if (anyCollapsed) expandAll() else collapseAll() },
                            modifier = Modifier.testTag("mind_map_expand_collapse_all_btn")
                        ) {
                            Icon(
                                imageVector = if (anyCollapsed) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                                contentDescription = if (anyCollapsed) {
                                    if (isGu) "બધા ખોલો" else "Expand all"
                                } else {
                                    if (isGu) "બધા બંધ કરો" else "Collapse all"
                                },
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.2f) },
                            modifier = Modifier.testTag("mind_map_zoom_in_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = if (isGu) "ઝૂમ ઇન" else "Zoom in",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.5f) },
                            modifier = Modifier.testTag("mind_map_zoom_out_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = if (isGu) "ઝૂમ આઉટ" else "Zoom out",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { exportPng() },
                            modifier = Modifier.testTag("mind_map_download_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = if (isGu) "PNG ડાઉનલોડ" else "Download PNG",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Bottom Fixed Feedback Pills: Good content (👍) | Bad content (👎)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("mind_map_feedback_row"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val goodActive = feedback == 1
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onFeedbackChange(if (goodActive) 0 else 1) }
                            .testTag("mind_map_good_content_btn"),
                        shape = RoundedCornerShape(50),
                        color = if (goodActive) RoyalSageGreen else cardBg,
                        border = BorderStroke(1.dp, if (goodActive) MindMapGold else borderCol),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (goodActive) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = null,
                                tint = if (goodActive) Color.White else accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isGu) "સારી સામગ્રી" else "Good content",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (goodActive) Color.White else titleCol
                            )
                        }
                    }

                    val badActive = feedback == -1
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onFeedbackChange(if (badActive) 0 else -1) }
                            .testTag("mind_map_bad_content_btn"),
                        shape = RoundedCornerShape(50),
                        color = if (badActive) Color(0xFFB91C1C) else cardBg,
                        border = BorderStroke(1.dp, if (badActive) Color(0xFFB91C1C) else borderCol),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (badActive) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                contentDescription = null,
                                tint = if (badActive) Color.White else Color(0xFFB91C1C),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isGu) "ખરાબ સામગ્રી" else "Bad content",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (badActive) Color.White else titleCol
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSourcesDialog) {
        AlertDialog(
            onDismissRequest = { showSourcesDialog = false },
            title = {
                Text(
                    text = if (isGu) "ઉપયોગમાં લીધેલા સ્ત્રોતો" else "Referenced Sources",
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sources.isEmpty()) {
                        Text(
                            text = if (isGu) "$effectiveSourceCount સ્ત્રોત પરથી બનાવેલ માઇન્ડ મેપ." else "Generated from $effectiveSourceCount source(s).",
                            fontSize = 13.sp
                        )
                    } else {
                        sources.forEach { src ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = if (dark) Color(0xFF1F2D26) else Color(0xFFE8F0EC),
                                border = BorderStroke(0.8.dp, MindMapGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${src.type.emoji} ${src.title}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleCol,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourcesDialog = false }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }
}

private data class PositionedLeaf(val branchIdx: Int, val text: String, val x: Float, val y: Float)
private data class PositionedBranch(
    val idx: Int,
    val title: String,
    val x: Float,
    val y: Float,
    val childCount: Int,
    val expanded: Boolean,
    val leaves: List<PositionedLeaf>
)

@Composable
private fun InteractiveMindMapCanvas(
    payload: MindMapPayload,
    rootExpanded: Boolean,
    expandedSnapshot: Map<Int, Boolean>,
    zoom: Float,
    panOffset: Offset,
    dark: Boolean,
    onToggleRoot: () -> Unit,
    onToggleBranch: (Int) -> Unit,
    onTransform: (panDelta: Offset, zoomDelta: Float) -> Unit
) {
    val density = LocalDensity.current
    val lineColor = if (dark) MindMapLineDark else MindMapLineLight
    val leafBg = if (dark) Color(0xFF1A241F) else Color.White
    val leafBorder = if (dark) Color(0xFF314239) else Color(0xFFD5DED8)
    val leafTextCol = if (dark) Color(0xFFEAF0EC) else DeepInk

    // Fixed logical node dimensions in dp
    val rootW = 140.dp
    val rootH = 54.dp
    val branchW = 152.dp
    val branchH = 46.dp
    val leafW = 186.dp
    val leafH = 42.dp

    val rootWpx = with(density) { rootW.toPx() }
    val rootHpx = with(density) { rootH.toPx() }
    val branchWpx = with(density) { branchW.toPx() }
    val branchHpx = with(density) { branchH.toPx() }
    val leafHpx = with(density) { leafH.toPx() }
    val leafGapPx = with(density) { 10.dp.toPx() }
    val branchGapPx = with(density) { 22.dp.toPx() }
    val colGap1Px = with(density) { 52.dp.toPx() }
    val colGap2Px = with(density) { 52.dp.toPx() }
    val padPx = with(density) { 64.dp.toPx() }

    val positionedBranches = remember(payload, rootExpanded, expandedSnapshot) {
        if (!rootExpanded) return@remember emptyList<PositionedBranch>()
        var cursorY = padPx
        payload.branches.mapIndexed { idx, branch ->
            val isExp = expandedSnapshot[idx] ?: true
            val visibleChildren = if (isExp) branch.children else emptyList()
            val leavesHeight = if (visibleChildren.isEmpty()) {
                branchHpx
            } else {
                visibleChildren.size * leafHpx + (visibleChildren.size - 1) * leafGapPx
            }
            val blockHeight = maxOf(branchHpx, leavesHeight)
            val branchX = padPx + rootWpx + colGap1Px
            val branchY = cursorY + (blockHeight - branchHpx) / 2f
            val leafX = branchX + branchWpx + colGap2Px
            val leavesStartY = cursorY + (blockHeight - leavesHeight) / 2f
            val leaves = visibleChildren.mapIndexed { cIdx, text ->
                PositionedLeaf(
                    branchIdx = idx,
                    text = text,
                    x = leafX,
                    y = leavesStartY + cIdx * (leafHpx + leafGapPx)
                )
            }
            cursorY += blockHeight + branchGapPx
            PositionedBranch(
                idx = idx,
                title = branch.title,
                x = branchX,
                y = branchY,
                childCount = branch.children.size,
                expanded = isExp,
                leaves = leaves
            )
        }
    }

    val totalHeightPx = remember(positionedBranches) {
        if (positionedBranches.isEmpty()) {
            padPx * 2 + rootHpx
        } else {
            val maxLeafY = positionedBranches.flatMap { it.leaves }.maxOfOrNull { it.y + leafHpx } ?: 0f
            val maxBranchY = positionedBranches.maxOfOrNull { it.y + branchHpx } ?: 0f
            maxOf(maxLeafY, maxBranchY) + padPx
        }
    }
    val rootX = padPx
    val rootY = (totalHeightPx - rootHpx) / 2f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    onTransform(pan, gestureZoom)
                }
            }
            .testTag("mind_map_interactive_canvas")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoom,
                    scaleY = zoom,
                    transformOrigin = TransformOrigin(0f, 0f),
                    translationX = panOffset.x + with(density) { 12.dp.toPx() },
                    translationY = panOffset.y
                )
        ) {
            // Curved cubic Bézier connecting lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rootCenterY = rootY + rootHpx / 2f
                val rootRightX = rootX + rootWpx

                positionedBranches.forEach { b ->
                    val pal = BranchPalettes[b.idx % BranchPalettes.size]
                    val branchCenterY = b.y + branchHpx / 2f
                    val branchLeftX = b.x
                    val midX1 = (rootRightX + branchLeftX) / 2f
                    val rootPath = Path().apply {
                        moveTo(rootRightX, rootCenterY)
                        cubicTo(midX1, rootCenterY, midX1, branchCenterY, branchLeftX, branchCenterY)
                    }
                    drawPath(
                        path = rootPath,
                        color = lineColor.copy(alpha = 0.72f),
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )

                    val branchRightX = b.x + branchWpx
                    b.leaves.forEach { leaf ->
                        val leafCenterY = leaf.y + leafHpx / 2f
                        val midX2 = (branchRightX + leaf.x) / 2f
                        val leafPath = Path().apply {
                            moveTo(branchRightX, branchCenterY)
                            cubicTo(midX2, branchCenterY, midX2, leafCenterY, leaf.x, leafCenterY)
                        }
                        drawPath(
                            path = leafPath,
                            color = pal.border.copy(alpha = 0.65f),
                            style = Stroke(width = 3f, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Root Central Topic Node with clickable `<` / `>` chevron
            Box(
                modifier = Modifier
                    .offset { IntOffset(rootX.roundToInt(), rootY.roundToInt()) }
                    .width(rootW)
                    .height(rootH)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalSageGreen,
                    border = BorderStroke(2.dp, MindMapGold),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = payload.centralTopic,
                            color = Color.White,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 16.dp)
                        )
                    }
                }
                if (payload.branches.isNotEmpty()) {
                    NodeChevronBadge(
                        expanded = rootExpanded,
                        accent = RoyalSageGreen,
                        borderCol = MindMapGold,
                        contentDescription = if (rootExpanded) "Collapse branches" else "Expand branches",
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 12.dp)
                            .testTag("mind_map_root_chevron"),
                        onClick = onToggleRoot
                    )
                }
            }

            // Color-coded Main Branch Nodes + Clickable `<` / `>` Chevrons + Leaf Topic Nodes
            positionedBranches.forEach { b ->
                val pal = BranchPalettes[b.idx % BranchPalettes.size]
                Box(
                    modifier = Modifier
                        .offset { IntOffset(b.x.roundToInt(), b.y.roundToInt()) }
                        .width(branchW)
                        .height(branchH)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (dark) pal.bgDark else pal.bgLight,
                        border = BorderStroke(1.3.dp, pal.border),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = b.childCount > 0) { onToggleBranch(b.idx) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = b.title,
                                color = if (dark) Color(0xFFF1F5F2) else pal.textLight,
                                fontFamily = NotoSansGujaratiFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 16.dp)
                            )
                        }
                    }
                    if (b.childCount > 0) {
                        NodeChevronBadge(
                            expanded = b.expanded,
                            accent = pal.border,
                            borderCol = pal.border,
                            contentDescription = if (b.expanded) "Collapse sub-topics" else "Expand sub-topics",
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .offset(x = 12.dp)
                                .testTag("mind_map_branch_chevron_${b.idx}"),
                            onClick = { onToggleBranch(b.idx) }
                        )
                    }
                }

                // Leaf child nodes
                b.leaves.forEachIndexed { lIdx, leaf ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = leafBg,
                        border = BorderStroke(1.dp, leafBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .offset { IntOffset(leaf.x.roundToInt(), leaf.y.roundToInt()) }
                            .width(leafW)
                            .height(leafH)
                            .testTag("mind_map_leaf_${b.idx}_$lIdx")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = leaf.text,
                                color = leafTextCol,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NodeChevronBadge(
    expanded: Boolean,
    accent: Color,
    borderCol: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(24.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.3.dp, borderCol),
            shadowElevation = 2.dp,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft
                    } else {
                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                    },
                    contentDescription = contentDescription,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
