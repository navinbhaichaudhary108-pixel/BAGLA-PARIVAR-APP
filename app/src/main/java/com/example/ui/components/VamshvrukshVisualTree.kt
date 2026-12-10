package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.TreeCoupleUnit
import kotlin.math.roundToInt

/**
 * Clean zoom & viewport control bar replacing duplicate magnifying glasses with
 * unmistakable `+`, `-`, `Reset / Fit`, and `Full Screen` controls.
 */
@Composable
fun TreeViewportControlsBar(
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tree_zoom_out")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = if (isGu) "ઝૂમ આઉટ" else "Zoom Out"
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "${(scale * 100).roundToInt()}%",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            IconButton(
                onClick = onZoomIn,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tree_zoom_in")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = if (isGu) "ઝૂમ ઇન" else "Zoom In"
                )
            }

            IconButton(
                onClick = onResetFit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tree_zoom_reset")
            ) {
                Icon(
                    imageVector = Icons.Filled.FitScreen,
                    contentDescription = if (isGu) "રીસેટ / ફિટ" else "Reset & Fit"
                )
            }

            IconButton(
                onClick = onToggleFullScreen,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tree_fullscreen_toggle")
            ) {
                Icon(
                    imageVector = if (isFullScreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = if (isFullScreen) {
                        if (isGu) "ફુલ સ્ક્રીન બંધ કરો" else "Exit Full Screen"
                    } else {
                        if (isGu) "ફુલ સ્ક્રીન" else "Full Screen"
                    }
                )
            }
        }
    }
}

/**
 * Mode 2: "આડું" (Horizontal Branch Flow)
 * Left-to-right expandable genealogy tree with Couple Cards, crisp orthogonal connector lines,
 * and clear `+` / `-` collapse toggles.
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
    val isGu = language == AppLanguage.GUJARATI
    var scale by remember { mutableFloatStateOf(0.95f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(480.dp))
            .clip(RoundedCornerShape(if (isFullScreen) 0.dp else 18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .testTag("horizontal_branch_flow_canvas")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
                .padding(start = 16.dp, top = 68.dp, end = 40.dp, bottom = 32.dp)
        ) {
            Column(
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                },
                verticalArrangement = Arrangement.spacedBy(24.dp)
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

        // Top floating Zoom & Full Screen controls
        TreeViewportControlsBar(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = { scale = (scale + 0.15f).coerceAtMost(1.9f) },
            onZoomOut = { scale = (scale - 0.15f).coerceAtLeast(0.55f) },
            onResetFit = { scale = 0.95f },
            onToggleFullScreen = onToggleFullScreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        )

        // Subtle helper chip
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f)
        ) {
            Text(
                text = if (isGu) "ડાબેથી જમણે શાખા • + / − થી ખોલો" else "Left-to-right • Tap + / −",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
    val hasChildren = unit.children.isNotEmpty()
    val isCollapsed = unit.id in collapsedUnitIds
    val isUnitHighlighted = unit.containsAny(highlightedLineageIds)
    val normalLineColor = MaterialTheme.colorScheme.outlineVariant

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
            // Short horizontal stem + clear "+" / "-" toggle button
            val stemColor = if (isUnitHighlighted && unit.children.any { it.containsAny(highlightedLineageIds) }) {
                LineageGlowGold
            } else {
                normalLineColor
            }

            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(2.5.dp)
                    .background(stemColor)
            )

            Surface(
                onClick = { onToggleCollapse(unit.id) },
                shape = CircleShape,
                color = if (isCollapsed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(34.dp)
                    .testTag("branch_toggle_${unit.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Filled.Add else Icons.Filled.Remove,
                        contentDescription = if (isCollapsed) "Expand branch" else "Collapse branch",
                        tint = if (isCollapsed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(2.5.dp)
                        .background(stemColor)
                )

                // Children column with vertical connector spine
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
                                    .width(20.dp)
                                    .fillMaxHeight()
                            ) {
                                val midY = size.height / 2f
                                val strokePx = if (childHighlighted) 3.dp.toPx() else 2.dp.toPx()
                                // Vertical spine segment
                                if (unit.children.size > 1) {
                                    val topY = if (isFirst) midY else 0f
                                    val bottomY = if (isLast) midY else size.height
                                    drawLine(
                                        color = normalLineColor,
                                        start = Offset(0f, topY),
                                        end = Offset(0f, bottomY),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                // Horizontal elbow into child node
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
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
 * Mode 3: "ટ્રી ફોર્મેટ" (Classic Top-Down Visual Tree)
 * Root ancestor at top center branching downward via crisp curved/orthogonal Canvas connector lines
 * to coupled parents and children. Supports smooth 2-finger pinch-to-zoom AND drag/pan in all
 * directions, plus `+`, `-`, `Reset / Fit`, and `Full Screen` controls.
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
    var scale by remember { mutableFloatStateOf(0.82f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isFullScreen) Modifier.fillMaxSize() else Modifier.height(520.dp))
            .clip(RoundedCornerShape(if (isFullScreen) 0.dp else 18.dp))
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.32f, 2.4f)
                    scale = newScale
                    panOffset = Offset(
                        x = panOffset.x + pan.x,
                        y = panOffset.y + pan.y
                    )
                }
            }
            .testTag("classic_top_down_tree_canvas")
    ) {
        // Subtle heritage dot-grid backdrop so panning feels tactile and clear
        val dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 26.dp.toPx()
            var x = spacing / 2f
            while (x < size.width) {
                var y = spacing / 2f
                while (y < size.height) {
                    drawCircle(color = dotColor, radius = 1.3.dp.toPx(), center = Offset(x, y))
                    y += spacing
                }
                x += spacing
            }
        }

        // Pan & Zoom transformed visual tree centered at top
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 68.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = panOffset.x
                        translationY = panOffset.y
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(42.dp),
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

        // Top-right Zoom & Full Screen controls (+, -, Reset/Fit, Full Screen)
        TreeViewportControlsBar(
            scale = scale,
            isFullScreen = isFullScreen,
            language = language,
            onZoomIn = { scale = (scale + 0.18f).coerceAtMost(2.4f) },
            onZoomOut = { scale = (scale - 0.18f).coerceAtLeast(0.32f) },
            onResetFit = {
                scale = 0.82f
                panOffset = Offset.Zero
            },
            onToggleFullScreen = onToggleFullScreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        )

        // Top-left elder-friendly gesture guide pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
        ) {
            Text(
                text = if (isGu) "પિંચ ઝૂમ • આંગળીથી ખસેડો" else "Pinch zoom • Drag to pan",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Recursive custom Compose Layout that centers each parent Couple Card precisely over its
 * children and draws smooth curved orthogonal connectors from parent bottom-center to every
 * child top-center.
 */
@Composable
private fun TopDownTreeNodeSubtree(
    unit: TreeCoupleUnit,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    onMemberClick: (FamilyMember) -> Unit,
    currentUserMemberId: String? = null
) {
    val isUnitHighlighted = unit.containsAny(highlightedLineageIds)
    val normalLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val density = LocalDensity.current
    val verticalGapPx = with(density) { 42.dp.roundToPx() }
    val siblingGapPx = with(density) { 24.dp.roundToPx() }

    // Remember measured layout geometry for Canvas connector drawing
    var connectorGeometry by remember(unit.id, unit.children.size) {
        mutableStateOf<TopDownConnectorGeometry?>(null)
    }

    Layout(
        modifier = Modifier.drawBehind {
            val geom = connectorGeometry ?: return@drawBehind
            if (geom.childCentersX.isEmpty()) return@drawBehind

            val normalStroke = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val highlightStroke = Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            val midY = geom.parentBottomY + (geom.childrenTopY - geom.parentBottomY) * 0.5f

            // Draw non-highlighted connectors first so highlighted gold path draws cleanly on top
            geom.childCentersX.forEachIndexed { idx, childX ->
                val child = unit.children.getOrNull(idx) ?: return@forEachIndexed
                val isPathHighlighted = isUnitHighlighted && child.containsAny(highlightedLineageIds)
                if (!isPathHighlighted) {
                    val path = buildSmoothElbowPath(
                        startX = geom.parentCenterX,
                        startY = geom.parentBottomY,
                        midY = midY,
                        endX = childX,
                        endY = geom.childrenTopY
                    )
                    drawPath(path = path, color = normalLineColor, style = normalStroke)
                }
            }

            // Draw highlighted lineage connectors on top in glowing gold
            geom.childCentersX.forEachIndexed { idx, childX ->
                val child = unit.children.getOrNull(idx) ?: return@forEachIndexed
                val isPathHighlighted = isUnitHighlighted && child.containsAny(highlightedLineageIds)
                if (isPathHighlighted) {
                    val path = buildSmoothElbowPath(
                        startX = geom.parentCenterX,
                        startY = geom.parentBottomY,
                        midY = midY,
                        endX = childX,
                        endY = geom.childrenTopY
                    )
                    drawPath(path = path, color = LineageGlowGold, style = highlightStroke)
                }
            }

            // Small decorative junction dot below parent card
            val anyChildHighlighted = isUnitHighlighted && unit.children.any { it.containsAny(highlightedLineageIds) }
            drawCircle(
                color = if (anyChildHighlighted) LineageGlowGold else normalLineColor,
                radius = 3.5.dp.toPx(),
                center = Offset(geom.parentCenterX, geom.parentBottomY)
            )
        },
        content = {
            // Child 0: Parent Couple Card
            CoupleTreeCard(
                unit = unit,
                language = language,
                highlightedLineageIds = highlightedLineageIds,
                onMemberClick = onMemberClick,
                compactTreeNode = true,
                currentUserMemberId = currentUserMemberId
            )
            // Children 1..N: Recursive Child Subtrees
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
    val parentBottomY: Float,
    val childrenTopY: Float,
    val childCentersX: List<Float>
)

/**
 * Builds a clean rounded-elbow SVG/Canvas connector path from parent bottom-center
 * down to sibling rail and into child top-center.
 */
private fun buildSmoothElbowPath(
    startX: Float,
    startY: Float,
    midY: Float,
    endX: Float,
    endY: Float
): Path {
    return Path().apply {
        moveTo(startX, startY)
        val dx = endX - startX
        if (kotlin.math.abs(dx) < 2f) {
            lineTo(endX, endY)
        } else {
            val cornerRadius = minOf(14f, kotlin.math.abs(dx) / 2f, (midY - startY) / 2f)
            val dir = if (dx > 0f) 1f else -1f
            lineTo(startX, midY - cornerRadius)
            quadraticTo(startX, midY, startX + dir * cornerRadius, midY)
            lineTo(endX - dir * cornerRadius, midY)
            quadraticTo(endX, midY, endX, midY + cornerRadius)
            lineTo(endX, endY)
        }
    }
}

/**
 * Full-Screen Interactive Modal Overlay for exploring the Vamshvruksh in Horizontal or
 * Classic Top-Down Tree mode with maximum screen real estate and elder-friendly controls.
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
                // Top bar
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
