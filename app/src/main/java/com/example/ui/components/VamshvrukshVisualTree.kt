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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.unit.Constraints
import com.example.domain.TreeCoupleUnit
import com.example.domain.VamshvrukshTreeLayoutEngine
import kotlin.math.roundToInt

private val FLOATING_BAR_HEIGHT = 36.dp
private val FLOATING_BAR_RADIUS = 18.dp
internal const val DEFAULT_INITIAL_TREE_ZOOM = 0.55f

/**
 * Symmetrical Bottom Floating Bar matching the exact compact height (36dp), corner radius (18dp),
 * and subtle floating surface styling on both Left (Legend Pill: ● પુરુષ  ○ સ્ત્રી  સ્વ. પૂર્વજ)
 * and Right (Zoom Bar: - 55% + ⛶).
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
    val pillBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    }
    val pillBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val themeAccent = MaterialTheme.colorScheme.primary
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
        // Left Floating Legend Pill: ● પુરુષ  ○ સ્ત્રી  સ્વ. પૂર્વજ
        Surface(
            modifier = Modifier
                .height(FLOATING_BAR_HEIGHT)
                .testTag("tree_color_legend_row"),
            shape = RoundedCornerShape(FLOATING_BAR_RADIUS),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // ● પુરુષ
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(maleColor)
                    )
                    Text(
                        text = if (isGu) "પુરુષ" else "Male",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                // ○ સ્ત્રી
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(femaleFill)
                            .border(1.4.dp, femaleBorder, CircleShape)
                    )
                    Text(
                        text = if (isGu) "સ્ત્રી" else "Female",
                        fontSize = 10.sp,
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        // Right Floating Zoom Bar: -  55%  +  ⛶ (EXACT SAME 36dp HEIGHT, 18dp RADIUS & FLOATING SURFACE)
        Surface(
            modifier = Modifier
                .height(FLOATING_BAR_HEIGHT)
                .testTag("tree_zoom_bar"),
            shape = RoundedCornerShape(FLOATING_BAR_RADIUS),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onZoomOut)
                        .testTag("tree_zoom_out"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = if (isGu) "ઝૂમ આઉટ" else "Zoom Out",
                        tint = themeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetFit)
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                        .testTag("tree_zoom_reset"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(scale * 100).roundToInt()}%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onZoomIn)
                        .testTag("tree_zoom_in"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isGu) "ઝૂમ ઇન" else "Zoom In",
                        tint = themeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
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
                        tint = themeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/**
 * Measures its child at 100% unconstrained base size, scales the entire child container uniformly
 * via graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TopStart), and reports
 * the true scaled bounds to parent scroll containers so zooming in never clips or overlaps cards.
 */
@Composable
private fun ScaledUnboundedTreeContainer(
    scale: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            ) {
                content()
            }
        }
    ) { measurables, _ ->
        val placeable = measurables.first().measure(Constraints())
        val scaledWidth = (placeable.width * scale).roundToInt().coerceAtLeast(1)
        val scaledHeight = (placeable.height * scale).roundToInt().coerceAtLeast(1)
        layout(scaledWidth, scaledHeight) {
            placeable.placeRelative(0, 0)
        }
    }
}

/**
 * Mode 1: "આડું" (Horizontal Branch Flow)
 * Left-to-right expandable genealogy tree with uniform 140x136dp cards, strict minimum spacing,
 * unified container zoom scaling, thin black orthogonal lines, and symmetrical bottom floating controls.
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
    currentUserMemberId: String? = null,
    canvasHeight: Dp = 540.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var scale by remember { mutableFloatStateOf(0.80f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(canvasHeight))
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
                .padding(start = 16.dp, top = 16.dp, end = 44.dp, bottom = 66.dp)
        ) {
            ScaledUnboundedTreeContainer(scale = scale) {
                Column(verticalArrangement = Arrangement.spacedBy(36.dp)) {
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
        }

        // Symmetrical bottom floating legend + zoom bar
        TreeBottomFloatingControls(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = { scale = (scale + 0.14f).coerceAtMost(1.8f) },
            onZoomOut = { scale = (scale - 0.14f).coerceAtLeast(0.32f) },
            onResetFit = { scale = 0.80f },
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
                    .width(18.dp)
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
                Spacer(Modifier.width(8.dp))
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
                        .width(18.dp)
                        .height(TREE_NODE_BORDER_WIDTH)
                        .background(stemColor)
                )

                Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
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
                                    .width(22.dp)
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
 * - Uses deterministic [VamshvrukshTreeLayoutEngine] coordinates at 100% base scale
 *   with strictly fixed 140dp x 136dp cards, >= 24dp spouse gap, >= 28dp sibling gap,
 *   and >= 52dp vertical generation separation so cards NEVER overlap.
 * - Renders ALL member cards and ALL connecting lines inside ONE unbounded unified container
 *   transformed by a single graphicsLayer(scaleX, scaleY, translationX, translationY, TopCenter)
 *   so layout proportions and connector alignment remain mathematically locked at every zoom level.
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
    currentUserMemberId: String? = null,
    canvasHeight: Dp = 540.dp
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val normalLineColor = if (isDark) TreeConnectorBlackDark else TreeConnectorBlackLight

    val layoutPlan = remember(roots, highlightedLineageIds) {
        VamshvrukshTreeLayoutEngine.computeTopDownLayout(
            roots = roots,
            highlightedLineageIds = highlightedLineageIds
        )
    }

    val treeWidthPx = with(density) { layoutPlan.totalWidthDp.dp.toPx() }
    val treeHeightPx = with(density) { layoutPlan.totalHeightDp.dp.toPx() }

    var scale by remember { mutableFloatStateOf(DEFAULT_INITIAL_TREE_ZOOM) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var hasAutoFitted by remember(roots) { mutableStateOf(false) }

    // Keep default initial zoom readable (~55%) so member names are clearly legible immediately
    fun computeReadableInitialScale(): Float {
        if (viewportWidthPx <= 0 || treeWidthPx <= 0f) return DEFAULT_INITIAL_TREE_ZOOM
        val horizontalPadPx = with(density) { 20.dp.toPx() }
        val bottomReservedPx = with(density) { 56.dp.toPx() }
        val availW = (viewportWidthPx - horizontalPadPx).coerceAtLeast(120f)
        val availH = (viewportHeightPx - bottomReservedPx - with(density) { 16.dp.toPx() }).coerceAtLeast(120f)
        val scaleW = availW / treeWidthPx
        val scaleH = if (treeHeightPx > 0f) availH / treeHeightPx else 1f
        val fitScale = minOf(scaleW, scaleH)
        return fitScale.coerceIn(DEFAULT_INITIAL_TREE_ZOOM, 0.78f)
    }

    fun clampPan(rawPan: Offset, targetScale: Float): Offset {
        if (viewportWidthPx <= 0 || viewportHeightPx <= 0) return rawPan
        val scaledW = treeWidthPx * targetScale
        val scaledH = treeHeightPx * targetScale
        val marginPx = with(density) { 64.dp.toPx() }
        val maxPanX = maxOf(scaledW / 2f + marginPx, viewportWidthPx * 0.45f)
        val minPanY = -(scaledH - viewportHeightPx * 0.30f).coerceAtLeast(0f) - marginPx
        val maxPanY = viewportHeightPx * 0.35f
        return Offset(
            x = rawPan.x.coerceIn(-maxPanX, maxPanX),
            y = rawPan.y.coerceIn(minPanY, maxPanY)
        )
    }

    LaunchedEffect(viewportWidthPx, viewportHeightPx, layoutPlan.totalWidthDp, layoutPlan.totalHeightDp, roots) {
        if (!hasAutoFitted && viewportWidthPx > 0 && treeWidthPx > 0f) {
            scale = computeReadableInitialScale()
            panOffset = Offset.Zero
            hasAutoFitted = true
        }
    }

    val canvasTopPadPx = with(density) { 10.dp.roundToPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(canvasHeight))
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
            .pointerInput(treeWidthPx, treeHeightPx) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(0.25f, 2.2f)
                    val zoomRatio = if (oldScale > 0f) newScale / oldScale else 1f
                    scale = newScale
                    panOffset = clampPan(
                        rawPan = Offset(
                            x = panOffset.x * zoomRatio + pan.x,
                            y = panOffset.y * zoomRatio + pan.y
                        ),
                        targetScale = newScale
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

        // Unbounded Viewport Host -> NEVER clamps the unified tree container to viewport width!
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                // Single Unified Tree Graph Container: ALL connectors + ALL cards share one rigid zoom transform
                Box(
                    modifier = Modifier
                        .requiredSize(
                            width = layoutPlan.totalWidthDp.dp,
                            height = layoutPlan.totalHeightDp.dp
                        )
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = panOffset.x
                            translationY = panOffset.y
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .testTag("tree_unified_zoom_container")
                ) {
                    // Layer 1: All parent-child orthogonal lines & spouse marriage bars in exact dp coordinates
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val normalStrokePx = TREE_NODE_BORDER_WIDTH.toPx()
                        val highlightStrokePx = 2.2.dp.toPx()
                        layoutPlan.connectorSegments.forEach { seg ->
                            drawLine(
                                color = if (seg.isHighlighted) LineageGlowGold else normalLineColor,
                                start = Offset(seg.startXDp.dp.toPx(), seg.startYDp.dp.toPx()),
                                end = Offset(seg.endXDp.dp.toPx(), seg.endYDp.dp.toPx()),
                                strokeWidth = if (seg.isHighlighted) highlightStrokePx else normalStrokePx,
                                cap = StrokeCap.Square
                            )
                        }
                    }

                    // Layer 2: All member cards placed at deterministic non-overlapping coordinates
                    layoutPlan.memberCards.forEach { placed ->
                        MemberNodeTile(
                            member = placed.member,
                            language = language,
                            isHighlighted = placed.member.id in highlightedLineageIds,
                            compact = true,
                            onClick = { onMemberClick(placed.member) },
                            modifier = Modifier.offset(x = placed.xDp.dp, y = placed.yDp.dp)
                        )
                    }

                    // Layer 3: Decorative Heart badge centered at midpoint of every spouse marriage bar
                    val spouseBadgeSizeDp = 22f
                    val spouseBadgeHalfDp = spouseBadgeSizeDp / 2f
                    layoutPlan.connectorSegments
                        .asSequence()
                        .filter { it.isSpouseLine }
                        .distinctBy { "${it.startXDp}_${it.startYDp}_${it.endXDp}" }
                        .forEachIndexed { index, seg ->
                            val midXDp = (seg.startXDp + seg.endXDp) / 2f
                            val midYDp = (seg.startYDp + seg.endYDp) / 2f
                            SpouseHeartBadge(
                                isHighlighted = seg.isHighlighted,
                                badgeSize = spouseBadgeSizeDp.dp,
                                unitId = "topdown_$index",
                                modifier = Modifier.offset(
                                    x = (midXDp - spouseBadgeHalfDp).dp,
                                    y = (midYDp - spouseBadgeHalfDp).dp
                                )
                            )
                        }
                }
            }
        ) { measurables, constraints ->
            val treePlaceable = measurables.first().measure(Constraints())
            val vw = constraints.maxWidth
            val vh = constraints.maxHeight
            val centerX = (vw - treePlaceable.width) / 2
            layout(vw, vh) {
                treePlaceable.placeRelative(centerX, canvasTopPadPx)
            }
        }

        // Symmetrical Bottom Floating Controls: Left Legend Pill + Right Zoom Bar (same 36dp height)
        TreeBottomFloatingControls(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = {
                val oldScale = scale
                val newScale = (oldScale + 0.14f).coerceAtMost(2.2f)
                val ratio = if (oldScale > 0f) newScale / oldScale else 1f
                scale = newScale
                panOffset = clampPan(panOffset * ratio, newScale)
            },
            onZoomOut = {
                val oldScale = scale
                val newScale = (oldScale - 0.14f).coerceAtLeast(0.25f)
                val ratio = if (oldScale > 0f) newScale / oldScale else 1f
                scale = newScale
                panOffset = clampPan(panOffset * ratio, newScale)
            },
            onResetFit = {
                scale = computeReadableInitialScale()
                panOffset = Offset.Zero
            },
            onToggleFullScreen = onToggleFullScreen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )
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
