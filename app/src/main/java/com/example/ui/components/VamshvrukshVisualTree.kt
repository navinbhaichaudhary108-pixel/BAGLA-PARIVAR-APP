package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.TreeCoupleUnit
import kotlin.math.roundToInt

private val TREE_VERTICAL_GEN_GAP = 40.dp
private val TREE_SIBLING_GAP = 22.dp
private val FLOATING_BAR_HEIGHT = 40.dp
private val FLOATING_BAR_RADIUS = 20.dp

/**
 * Symmetrical Bottom Floating Bar matching the exact height (40dp) and corner radius (20dp)
 * on both Left (Legend Pill: ● પુરુષ  ○ સ્ત્રી  [સ્વ.] પૂર્વજ) and Right (Zoom Bar: - 32% + ⛶).
 */
@Composable
fun TreeBottomFloatingControls(
    scale: Float,
    isFullScreen: Boolean,
    language: AppLanguage,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetFit: () -> Unit,
    onToggleFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.97f)
    val pillBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    val maleColor = if (isDark) TreeMaleBorderDark else TreeMaleBorderLight
    val femaleFill = if (isDark) TreeFemaleBgDark else TreeFemaleBgLight
    val femaleBorder = if (isDark) TreeFemaleBorderDark else TreeFemaleBorderLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tree_bottom_floating_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Floating Legend Pill: ● પુરુષ  ○ સ્ત્રી  [સ્વ.] પૂર્વજ (NO "તમે")
        Surface(
            modifier = Modifier
                .height(FLOATING_BAR_HEIGHT)
                .testTag("tree_color_legend_row"),
            shape = RoundedCornerShape(FLOATING_BAR_RADIUS),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ● પુરુષ (solid blue circle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(maleColor)
                    )
                    Text(
                        text = if (isGu) "પુરુષ" else "Male",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                // ○ સ્ત્રી (warm cream-peach outlined circle)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(femaleFill)
                            .border(1.5.dp, femaleBorder, CircleShape)
                    )
                    Text(
                        text = if (isGu) "સ્ત્રી" else "Female",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                // [સ્વ.] પૂર્વજ
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DeceasedGoldenBadge(isGu = isGu)
                    Text(
                        text = if (isGu) "પૂર્વજ" else "Late",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // Right Floating Zoom Bar: -  32%  +  ⛶ (EXACT SAME 40dp HEIGHT)
        Surface(
            modifier = Modifier
                .height(FLOATING_BAR_HEIGHT)
                .testTag("tree_zoom_bar"),
            shape = RoundedCornerShape(FLOATING_BAR_RADIUS),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onZoomOut)
                        .testTag("tree_zoom_out"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = if (isGu) "ઝૂમ આઉટ" else "Zoom Out",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetFit)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("tree_zoom_reset"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(scale * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onZoomIn)
                        .testTag("tree_zoom_in"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isGu) "ઝૂમ ઇન" else "Zoom In",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFullScreen)
                        .testTag("tree_fullscreen_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = if (isFullScreen) {
                            if (isGu) "ફુલ સ્ક્રીન બંધ કરો" else "Exit Full Screen"
                        } else {
                            if (isGu) "ફુલ સ્ક્રીન" else "Full Screen"
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Mode 1: "આડું" (Horizontal Branch Flow)
 * Left-to-right expandable genealogy tree with uniform 132x126dp cards, thin black orthogonal lines,
 * and symmetrical bottom floating legend + zoom bar.
 */
@Composable
fun HorizontalBranchFlowCanvas(
    roots: List<TreeCoupleUnit>,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    collapsedUnitIds: Set<String>,
    onToggleCollapse: (String) -> Unit,
    onMemberClick: (FamilyMember) -> Unit,
    isFullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
    currentUserMemberId: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var scale by remember { mutableFloatStateOf(0.85f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(500.dp))
            .clip(RoundedCornerShape(if (isFullScreen) 0.dp else 16.dp))
            .background(if (isDark) MaterialTheme.colorScheme.surfaceContainerLowest else Color(0xFFFCFBF8))
            .border(
                width = if (isFullScreen) 0.dp else 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(if (isFullScreen) 0.dp else 16.dp)
            )
            .testTag("horizontal_branch_flow_canvas")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
                .padding(start = 16.dp, top = 16.dp, end = 40.dp, bottom = 66.dp)
        ) {
            Column(
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                },
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                roots.forEach { root ->
                    HorizontalCoupleNodeBranch(
                        unit = root,
                        language = language,
                        highlightedLineageIds = highlightedLineageIds,
                        collapsedUnitIds = collapsedUnitIds,
                        onToggleCollapse = onToggleCollapse,
                        onMemberClick = onMemberClick,
                        currentUserMemberId = currentUserMemberId
                    )
                }
            }
        }

        // Symmetrical bottom floating legend + zoom bar
        TreeBottomFloatingControls(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = { scale = (scale + 0.14f).coerceAtMost(1.8f) },
            onZoomOut = { scale = (scale - 0.14f).coerceAtLeast(0.32f) },
            onResetFit = { scale = 0.85f },
            onToggleFullScreen = onToggleFullScreen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun HorizontalCoupleNodeBranch(
    unit: TreeCoupleUnit,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    collapsedUnitIds: Set<String>,
    onToggleCollapse: (String) -> Unit,
    onMemberClick: (FamilyMember) -> Unit,
    currentUserMemberId: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hasChildren = unit.children.isNotEmpty()
    val isCollapsed = unit.id in collapsedUnitIds
    val isUnitHighlighted = unit.containsAny(highlightedLineageIds)
    val normalLineColor = if (isDark) TreeConnectorBlackDark else TreeConnectorBlackLight

    Row(verticalAlignment = Alignment.CenterVertically) {
        CoupleTreeCard(
            unit = unit,
            language = language,
            highlightedLineageIds = highlightedLineageIds,
            onMemberClick = onMemberClick,
            compactTreeNode = true,
            currentUserMemberId = currentUserMemberId
        )

        if (hasChildren) {
            val stemColor = if (isUnitHighlighted && unit.children.any { it.containsAny(highlightedLineageIds) }) {
                LineageGlowGold
            } else {
                normalLineColor
            }

            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(TREE_NODE_BORDER_WIDTH)
                    .background(stemColor)
            )

            Surface(
                onClick = { onToggleCollapse(unit.id) },
                shape = CircleShape,
                color = if (isCollapsed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(TREE_NODE_BORDER_WIDTH, normalLineColor),
                modifier = Modifier
                    .size(26.dp)
                    .testTag("branch_toggle_${unit.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Filled.Add else Icons.Filled.Remove,
                        contentDescription = if (isCollapsed) "Expand branch" else "Collapse branch",
                        tint = if (isCollapsed) MaterialTheme.colorScheme.onPrimary else normalLineColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (isCollapsed) {
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "+${unit.children.size}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(TREE_NODE_BORDER_WIDTH)
                        .background(stemColor)
                )

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    unit.children.forEachIndexed { index, child ->
                        val childHighlighted = isUnitHighlighted && child.containsAny(highlightedLineageIds)
                        val lineColor = if (childHighlighted) LineageGlowGold else normalLineColor
                        val isFirst = index == 0
                        val isLast = index == unit.children.lastIndex

                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight()
                            ) {
                                val midY = size.height / 2f
                                val strokePx = if (childHighlighted) 2.dp.toPx() else TREE_NODE_BORDER_WIDTH.toPx()
                                if (unit.children.size > 1) {
                                    val topY = if (isFirst) midY else 0f
                                    val bottomY = if (isLast) midY else size.height
                                    drawLine(
                                        color = normalLineColor,
                                        start = Offset(0f, topY),
                                        end = Offset(0f, bottomY),
                                        strokeWidth = TREE_NODE_BORDER_WIDTH.toPx(),
                                        cap = StrokeCap.Square
                                    )
                                }
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Square
                                )
                            }

                            HorizontalCoupleNodeBranch(
                                unit = child,
                                language = language,
                                highlightedLineageIds = highlightedLineageIds,
                                collapsedUnitIds = collapsedUnitIds,
                                onToggleCollapse = onToggleCollapse,
                                onMemberClick = onMemberClick,
                                currentUserMemberId = currentUserMemberId
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Mode 2: "ટ્રી ફોર્મેટ" (Classic Top-Down Visual Tree)
 * - Strictly uniform 132dp x 126dp cards across all generations
 * - Crisp thin black orthogonal connecting lines matching card border stroke width (1.25dp)
 * - Left-edge generation side-markers (૧લી પેઢી, ૨જી પેઢી, ૩જી પેઢી, ૪થી પેઢી) aligned to rows
 * - Equal-height symmetrical bottom floating Legend pill and Zoom bar (- 32% + ⛶)
 */
@Composable
fun ClassicTopDownVisualTreeCanvas(
    roots: List<TreeCoupleUnit>,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    onMemberClick: (FamilyMember) -> Unit,
    isFullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    modifier: Modifier = Modifier,
    currentUserMemberId: String? = null
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current

    var scale by remember { mutableFloatStateOf(0.55f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var treeWidthPx by remember { mutableIntStateOf(0) }
    var treeHeightPx by remember { mutableIntStateOf(0) }
    var hasAutoFitted by remember(roots) { mutableStateOf(false) }

    val generationCount = remember(roots) {
        computeMaxTreeDepth(roots).coerceAtLeast(1)
    }

    // Auto-fit entire tree cleanly into available canvas width/height on first measurement
    fun computeFitScale(): Float {
        if (viewportWidthPx <= 0 || treeWidthPx <= 0) return 0.55f
        val leftGutterPx = with(density) { 48.dp.toPx() }
        val bottomReservedPx = with(density) { 64.dp.toPx() }
        val availW = (viewportWidthPx - leftGutterPx - with(density) { 16.dp.toPx() }).coerceAtLeast(120f)
        val availH = (viewportHeightPx - bottomReservedPx - with(density) { 24.dp.toPx() }).coerceAtLeast(120f)
        val scaleW = availW / treeWidthPx.toFloat()
        val scaleH = if (treeHeightPx > 0) availH / treeHeightPx.toFloat() else 1f
        return minOf(scaleW, scaleH).coerceIn(0.28f, 0.88f)
    }

    LaunchedEffect(viewportWidthPx, viewportHeightPx, treeWidthPx, treeHeightPx, roots) {
        if (!hasAutoFitted && viewportWidthPx > 0 && treeWidthPx > 0) {
            scale = computeFitScale()
            panOffset = Offset(x = with(density) { 18.dp.toPx() }, y = 0f)
            hasAutoFitted = true
        }
    }

    val canvasTopPadDp = 16.dp
    val treeInnerPadTopDp = 8.dp
    val canvasTopPadPx = with(density) { canvasTopPadDp.toPx() }
    val treeInnerPadTopPx = with(density) { treeInnerPadTopDp.toPx() }
    val nodeHeightPx = with(density) { TREE_NODE_HEIGHT.toPx() }
    val verticalGapPx = with(density) { TREE_VERTICAL_GEN_GAP.toPx() }
    val bottomSafeCutoffPx = viewportHeightPx - with(density) { 62.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(500.dp))
            .clip(RoundedCornerShape(if (isFullScreen) 0.dp else 16.dp))
            .clipToBounds()
            .background(if (isDark) MaterialTheme.colorScheme.surfaceContainerLowest else Color(0xFFFCFBF8))
            .border(
                width = if (isFullScreen) 0.dp else 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(if (isFullScreen) 0.dp else 16.dp)
            )
            .onSizeChanged { sz ->
                viewportWidthPx = sz.width
                viewportHeightPx = sz.height
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.25f, 2.2f)
                    scale = newScale
                    panOffset = Offset(
                        x = panOffset.x + pan.x,
                        y = panOffset.y + pan.y
                    )
                }
            }
            .testTag("classic_top_down_tree_canvas")
    ) {
        // Subtle architectural dot grid
        val dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 24.dp.toPx()
            var x = spacing / 2f
            while (x < size.width) {
                var y = spacing / 2f
                while (y < size.height) {
                    drawCircle(color = dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                    y += spacing
                }
                x += spacing
            }
        }

        // Pan & Zoom transformed Top-Down Visual Tree
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = canvasTopPadDp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .onSizeChanged { sz ->
                        treeWidthPx = sz.width
                        treeHeightPx = sz.height
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = panOffset.x
                        translationY = panOffset.y
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .padding(horizontal = 24.dp, vertical = treeInnerPadTopDp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.Top
            ) {
                roots.forEach { root ->
                    TopDownTreeNodeSubtree(
                        unit = root,
                        language = language,
                        highlightedLineageIds = highlightedLineageIds,
                        onMemberClick = onMemberClick,
                        currentUserMemberId = currentUserMemberId
                    )
                }
            }
        }

        // Clean Left-Edge Generation Side-Markers (૧લી પેઢી, ૨જી પેઢી, ૩જી પેઢી, ૪થી પેઢી)
        for (genIndex in 0 until generationCount) {
            val unscaledCenterY = treeInnerPadTopPx + genIndex * (nodeHeightPx + verticalGapPx) + nodeHeightPx / 2f
            val screenCenterY = canvasTopPadPx + unscaledCenterY * scale + panOffset.y
            val badgeHalfHeightPx = with(density) { 18.dp.toPx() }
            if (screenCenterY > with(density) { 12.dp.toPx() } && screenCenterY < bottomSafeCutoffPx) {
                GenerationSideMarkerBadge(
                    generationNumber = genIndex + 1,
                    isGu = isGu,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = with(density) { 6.dp.roundToPx() },
                                y = (screenCenterY - badgeHalfHeightPx).roundToInt()
                            )
                        }
                        .testTag("gen_side_marker_${genIndex + 1}")
                )
            }
        }

        // Symmetrical Bottom Floating Controls: Left Legend Pill + Right Zoom Bar (same 40dp height)
        TreeBottomFloatingControls(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = { scale = (scale + 0.14f).coerceAtMost(2.2f) },
            onZoomOut = { scale = (scale - 0.14f).coerceAtLeast(0.25f) },
            onResetFit = {
                scale = computeFitScale()
                panOffset = Offset(x = with(density) { 18.dp.toPx() }, y = 0f)
            },
            onToggleFullScreen = onToggleFullScreen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun GenerationSideMarkerBadge(
    generationNumber: Int,
    isGu: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val labelTop = if (isGu) {
        when (generationNumber) {
            1 -> "૧લી"
            2 -> "૨જી"
            3 -> "૩જી"
            4 -> "૪થી"
            5 -> "૫મી"
            else -> "${toGujaratiDigits(generationNumber)}મી"
        }
    } else {
        when (generationNumber) {
            1 -> "1st"
            2 -> "2nd"
            3 -> "3rd"
            else -> "${generationNumber}th"
        }
    }
    val labelBottom = if (isGu) "પેઢી" else "Gen"

    Surface(
        modifier = modifier.width(36.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (isDark) Color(0xFF2B1D14).copy(alpha = 0.94f) else Color(0xFFFBF0D9).copy(alpha = 0.95f),
        border = BorderStroke(1.dp, if (isDark) Color(0xFFB48640) else Color(0xFFD4AF37)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = labelTop,
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color(0xFFFDE68A) else Color(0xFF721022),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = labelBottom,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color(0xFFE5C185) else Color(0xFF6B4226),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Recursive custom Compose Layout centering each parent over its children and drawing
 * crisp, thin black 90-degree orthogonal connector lines matching card border stroke width (1.25dp).
 */
@Composable
private fun TopDownTreeNodeSubtree(
    unit: TreeCoupleUnit,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    onMemberClick: (FamilyMember) -> Unit,
    currentUserMemberId: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isUnitHighlighted = unit.containsAny(highlightedLineageIds)
    val normalLineColor = if (isDark) TreeConnectorBlackDark else TreeConnectorBlackLight
    val density = LocalDensity.current
    val verticalGapPx = with(density) { TREE_VERTICAL_GEN_GAP.roundToPx() }
    val siblingGapPx = with(density) { TREE_SIBLING_GAP.roundToPx() }

    var connectorGeometry by remember(unit.id, unit.children.size) {
        mutableStateOf<TopDownConnectorGeometry?>(null)
    }

    Layout(
        modifier = Modifier.drawBehind {
            val geom = connectorGeometry ?: return@drawBehind
            if (geom.childCentersX.isEmpty()) return@drawBehind

            val normalStrokePx = TREE_NODE_BORDER_WIDTH.toPx()
            val highlightStrokePx = 2.2.dp.toPx()
            val nodeHalfHeightPx = TREE_NODE_HEIGHT.toPx() / 2f
            val midY = geom.parentBottomY + (geom.childrenTopY - geom.parentBottomY) * 0.5f
            val parentStartY = if (unit.spouse != null) geom.parentCenterY else geom.parentBottomY

            val anyChildHighlighted = isUnitHighlighted && unit.children.any { it.containsAny(highlightedLineageIds) }

            // 1. Vertical stem down from parent (or spouse horizontal bar center) to orthogonal bus midY
            drawLine(
                color = if (anyChildHighlighted) LineageGlowGold else normalLineColor,
                start = Offset(geom.parentCenterX, parentStartY),
                end = Offset(geom.parentCenterX, midY),
                strokeWidth = if (anyChildHighlighted) highlightStrokePx else normalStrokePx,
                cap = StrokeCap.Square
            )

            // 2. Horizontal orthogonal bus spanning all sibling children (when > 1 child or offset)
            val minBusX = minOf(geom.parentCenterX, geom.childCentersX.min())
            val maxBusX = maxOf(geom.parentCenterX, geom.childCentersX.max())
            if (maxBusX - minBusX > 0.5f) {
                drawLine(
                    color = normalLineColor,
                    start = Offset(minBusX, midY),
                    end = Offset(maxBusX, midY),
                    strokeWidth = normalStrokePx,
                    cap = StrokeCap.Square
                )
            }

            // 3. Crisp vertical drops into each child (top-center border for single, spouse bar midpoint for couple)
            geom.childCentersX.forEachIndexed { idx, childX ->
                val child = unit.children.getOrNull(idx) ?: return@forEachIndexed
                val isPathHighlighted = isUnitHighlighted && child.containsAny(highlightedLineageIds)
                val childTargetY = if (child.spouse != null) geom.childrenTopY + nodeHalfHeightPx else geom.childrenTopY
                if (!isPathHighlighted) {
                    drawLine(
                        color = normalLineColor,
                        start = Offset(childX, midY),
                        end = Offset(childX, childTargetY),
                        strokeWidth = normalStrokePx,
                        cap = StrokeCap.Square
                    )
                }
            }

            // 4. Highlighted lineage orthogonal segments on top (only when active)
            geom.childCentersX.forEachIndexed { idx, childX ->
                val child = unit.children.getOrNull(idx) ?: return@forEachIndexed
                val isPathHighlighted = isUnitHighlighted && child.containsAny(highlightedLineageIds)
                val childTargetY = if (child.spouse != null) geom.childrenTopY + nodeHalfHeightPx else geom.childrenTopY
                if (isPathHighlighted) {
                    if (kotlin.math.abs(childX - geom.parentCenterX) > 0.5f) {
                        drawLine(
                            color = LineageGlowGold,
                            start = Offset(geom.parentCenterX, midY),
                            end = Offset(childX, midY),
                            strokeWidth = highlightStrokePx,
                            cap = StrokeCap.Square
                        )
                    }
                    drawLine(
                        color = LineageGlowGold,
                        start = Offset(childX, midY),
                        end = Offset(childX, childTargetY),
                        strokeWidth = highlightStrokePx,
                        cap = StrokeCap.Square
                    )
                }
            }
        },
        content = {
            CoupleTreeCard(
                unit = unit,
                language = language,
                highlightedLineageIds = highlightedLineageIds,
                onMemberClick = onMemberClick,
                compactTreeNode = true,
                currentUserMemberId = currentUserMemberId
            )
            unit.children.forEach { child ->
                TopDownTreeNodeSubtree(
                    unit = child,
                    language = language,
                    highlightedLineageIds = highlightedLineageIds,
                    onMemberClick = onMemberClick,
                    currentUserMemberId = currentUserMemberId
                )
            }
        }
    ) { measurables, _ ->
        val unconstrained = androidx.compose.ui.unit.Constraints()
        val parentPlaceable = measurables[0].measure(unconstrained)
        val childPlaceables = measurables.drop(1).map { it.measure(unconstrained) }

        if (childPlaceables.isEmpty()) {
            connectorGeometry = null
            layout(parentPlaceable.width, parentPlaceable.height) {
                parentPlaceable.placeRelative(0, 0)
            }
        } else {
            val childrenRowWidth = childPlaceables.sumOf { it.width } +
                siblingGapPx * (childPlaceables.size - 1).coerceAtLeast(0)
            val totalWidth = maxOf(parentPlaceable.width, childrenRowWidth)
            val maxChildHeight = childPlaceables.maxOf { it.height }
            val totalHeight = parentPlaceable.height + verticalGapPx + maxChildHeight

            val parentX = (totalWidth - parentPlaceable.width) / 2
            val childrenStartX = (totalWidth - childrenRowWidth) / 2
            val childrenTopY = parentPlaceable.height + verticalGapPx

            val childCenters = mutableListOf<Float>()
            var cursorX = childrenStartX
            childPlaceables.forEach { child ->
                childCenters += cursorX + child.width / 2f
                cursorX += child.width + siblingGapPx
            }

            connectorGeometry = TopDownConnectorGeometry(
                parentCenterX = parentX + parentPlaceable.width / 2f,
                parentCenterY = parentPlaceable.height / 2f,
                parentBottomY = parentPlaceable.height.toFloat(),
                childrenTopY = childrenTopY.toFloat(),
                childCentersX = childCenters
            )

            layout(totalWidth, totalHeight) {
                parentPlaceable.placeRelative(parentX, 0)
                var placeX = childrenStartX
                childPlaceables.forEach { child ->
                    child.placeRelative(placeX, childrenTopY)
                    placeX += child.width + siblingGapPx
                }
            }
        }
    }
}

private data class TopDownConnectorGeometry(
    val parentCenterX: Float,
    val parentCenterY: Float,
    val parentBottomY: Float,
    val childrenTopY: Float,
    val childCentersX: List<Float>
)

private fun computeMaxTreeDepth(units: List<TreeCoupleUnit>): Int {
    if (units.isEmpty()) return 0
    return units.maxOf { unit ->
        1 + computeMaxTreeDepth(unit.children)
    }
}

/**
 * Full-Screen Interactive Modal Overlay for exploring the Vanshvruksh with maximum canvas space.
 */
@Composable
fun FullScreenTreeModal(
    title: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = VamshvrukshIcons.TreesFilled,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fullscreen_tree_close")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (language == AppLanguage.GUJARATI) "બંધ કરો" else "Close"
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}
