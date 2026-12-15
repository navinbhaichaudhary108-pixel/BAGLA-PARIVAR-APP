package com.example.domain

import com.example.data.FamilyMember

/**
 * Single member card positioned in 100%-scale tree coordinate space (in dp).
 * Because every card has strictly fixed dimensions and non-overlapping (xDp, yDp) coordinates
 * inside one unified container, scaling the container with a single graphicsLayer transform
 * guarantees zero overlap at every zoom percentage (25% .. 220%).
 */
data class PlacedTreeCard(
    val unitId: String,
    val member: FamilyMember,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val generation: Int
) {
    val rightDp: Float get() = xDp + widthDp
    val bottomDp: Float get() = yDp + heightDp
    val centerXDp: Float get() = xDp + widthDp / 2f
    val centerYDp: Float get() = yDp + heightDp / 2f
}

/**
 * Orthogonal line segment (parent-child stem, sibling bus, child drop, or spouse marriage bar)
 * expressed in the exact same 100%-scale dp coordinate space as [PlacedTreeCard].
 */
data class TreeConnectorSegment(
    val startXDp: Float,
    val startYDp: Float,
    val endXDp: Float,
    val endYDp: Float,
    val isHighlighted: Boolean = false,
    val isSpouseLine: Boolean = false
)

/**
 * Complete deterministic 2D layout plan for the Classic Top-Down Family Tree canvas.
 * Both cards and connecting lines live inside a single [totalWidthDp] x [totalHeightDp] container
 * so a single unified zoom transform keeps cards, spacing, and connectors locked together.
 */
data class VamshvrukshTreeLayoutPlan(
    val totalWidthDp: Float,
    val totalHeightDp: Float,
    val memberCards: List<PlacedTreeCard>,
    val connectorSegments: List<TreeConnectorSegment>
)

/**
 * Pure-Kotlin Family Tree 2D Layout Engine enforcing strict base-scale node geometry and
 * minimum horizontal/vertical separation so sibling, spouse, and multi-root cards never overlap.
 */
object VamshvrukshTreeLayoutEngine {
    // Fixed member card dimensions at 100% base scale (within 130dp–150dp width requirement)
    const val BASE_CARD_WIDTH_DP = 140f
    const val BASE_CARD_HEIGHT_DP = 136f

    // Strict minimum spacing at 100% base scale
    const val BASE_SPOUSE_GAP_DP = 24f     // >= 24dp between husband & wife cards
    const val BASE_SIBLING_GAP_DP = 28f    // 24dp–32dp minimum horizontal separation between siblings
    const val BASE_ROOT_GAP_DP = 44f       // Generous gap between separate root family trees
    const val BASE_LEVEL_GAP_DP = 52f      // >= 48dp minimum vertical separation between generations
    const val BASE_CANVAS_PADDING_DP = 28f // Outer padding inside the unified zoomed graph container

    private data class MeasuredSubtree(
        val unit: TreeCoupleUnit,
        val unitCardWidthDp: Float,
        val childrenRowWidthDp: Float,
        val subtreeWidthDp: Float,
        val subtreeHeightDp: Float,
        val children: List<MeasuredSubtree>
    )

    fun computeTopDownLayout(
        roots: List<TreeCoupleUnit>,
        highlightedLineageIds: Set<String> = emptySet(),
        cardWidthDp: Float = BASE_CARD_WIDTH_DP,
        cardHeightDp: Float = BASE_CARD_HEIGHT_DP,
        spouseGapDp: Float = BASE_SPOUSE_GAP_DP,
        siblingGapDp: Float = BASE_SIBLING_GAP_DP,
        rootGapDp: Float = BASE_ROOT_GAP_DP,
        levelGapDp: Float = BASE_LEVEL_GAP_DP,
        canvasPaddingDp: Float = BASE_CANVAS_PADDING_DP
    ): VamshvrukshTreeLayoutPlan {
        if (roots.isEmpty()) {
            return VamshvrukshTreeLayoutPlan(
                totalWidthDp = canvasPaddingDp * 2f,
                totalHeightDp = canvasPaddingDp * 2f,
                memberCards = emptyList(),
                connectorSegments = emptyList()
            )
        }

        val effectiveSpouseGap = spouseGapDp.coerceAtLeast(BASE_SPOUSE_GAP_DP)
        val effectiveSiblingGap = siblingGapDp.coerceAtLeast(BASE_SIBLING_GAP_DP)
        val effectiveRootGap = rootGapDp.coerceAtLeast(effectiveSiblingGap)
        val effectiveLevelGap = levelGapDp.coerceAtLeast(BASE_LEVEL_GAP_DP)

        fun measure(unit: TreeCoupleUnit): MeasuredSubtree {
            val unitWidth = if (unit.spouse != null) {
                cardWidthDp * 2f + effectiveSpouseGap
            } else {
                cardWidthDp
            }
            val measuredChildren = unit.children.map { measure(it) }
            val childrenRowWidth = if (measuredChildren.isEmpty()) {
                0f
            } else {
                measuredChildren.sumOf { it.subtreeWidthDp.toDouble() }.toFloat() +
                    effectiveSiblingGap * (measuredChildren.size - 1)
            }
            val subtreeWidth = maxOf(unitWidth, childrenRowWidth)
            val subtreeHeight = if (measuredChildren.isEmpty()) {
                cardHeightDp
            } else {
                cardHeightDp + effectiveLevelGap + measuredChildren.maxOf { it.subtreeHeightDp }
            }
            return MeasuredSubtree(
                unit = unit,
                unitCardWidthDp = unitWidth,
                childrenRowWidthDp = childrenRowWidth,
                subtreeWidthDp = subtreeWidth,
                subtreeHeightDp = subtreeHeight,
                children = measuredChildren
            )
        }

        val measuredRoots = roots.map { measure(it) }
        val allRootsWidth = measuredRoots.sumOf { it.subtreeWidthDp.toDouble() }.toFloat() +
            effectiveRootGap * (measuredRoots.size - 1).coerceAtLeast(0)
        val maxRootHeight = measuredRoots.maxOf { it.subtreeHeightDp }

        val totalWidthDp = allRootsWidth + canvasPaddingDp * 2f
        val totalHeightDp = maxRootHeight + canvasPaddingDp * 2f

        val placedCards = mutableListOf<PlacedTreeCard>()
        val normalSegments = mutableListOf<TreeConnectorSegment>()
        val highlightedSegments = mutableListOf<TreeConnectorSegment>()

        fun addSegment(
            startX: Float,
            startY: Float,
            endX: Float,
            endY: Float,
            highlighted: Boolean,
            isSpouseLine: Boolean = false
        ) {
            val seg = TreeConnectorSegment(
                startXDp = startX,
                startYDp = startY,
                endXDp = endX,
                endYDp = endY,
                isHighlighted = highlighted,
                isSpouseLine = isSpouseLine
            )
            if (highlighted) highlightedSegments += seg else normalSegments += seg
        }

        fun place(node: MeasuredSubtree, originX: Float, originY: Float): Float {
            val unit = node.unit
            val unitLeftX = originX + (node.subtreeWidthDp - node.unitCardWidthDp) / 2f
            val unitTopY = originY
            val unitCenterX = unitLeftX + node.unitCardWidthDp / 2f
            val cardMidY = unitTopY + cardHeightDp / 2f
            val cardBottomY = unitTopY + cardHeightDp
            val isUnitHighlighted = unit.containsAny(highlightedLineageIds)

            // Place primary member card
            placedCards += PlacedTreeCard(
                unitId = unit.id,
                member = unit.primary,
                xDp = unitLeftX,
                yDp = unitTopY,
                widthDp = cardWidthDp,
                heightDp = cardHeightDp,
                generation = unit.generation
            )

            // Place spouse card + crisp horizontal spouse connector bar centered vertically
            if (unit.spouse != null) {
                val spouseX = unitLeftX + cardWidthDp + effectiveSpouseGap
                placedCards += PlacedTreeCard(
                    unitId = unit.id,
                    member = unit.spouse,
                    xDp = spouseX,
                    yDp = unitTopY,
                    widthDp = cardWidthDp,
                    heightDp = cardHeightDp,
                    generation = unit.generation
                )
                addSegment(
                    startX = unitLeftX + cardWidthDp,
                    startY = cardMidY,
                    endX = spouseX,
                    endY = cardMidY,
                    highlighted = isUnitHighlighted,
                    isSpouseLine = true
                )
            }

            // Place children subtrees & emit orthogonal parent-child connector lines
            if (node.children.isNotEmpty()) {
                val childrenStartX = originX + (node.subtreeWidthDp - node.childrenRowWidthDp) / 2f
                val childrenTopY = cardBottomY + effectiveLevelGap
                val busMidY = cardBottomY + effectiveLevelGap / 2f
                val parentStemStartY = if (unit.spouse != null) cardMidY else cardBottomY

                var cursorX = childrenStartX
                val childAnchors = mutableListOf<Triple<MeasuredSubtree, Float, Float>>()
                for (childNode in node.children) {
                    val childCenterX = place(childNode, cursorX, childrenTopY)
                    val childTargetY = if (childNode.unit.spouse != null) {
                        childrenTopY + cardHeightDp / 2f
                    } else {
                        childrenTopY
                    }
                    childAnchors += Triple(childNode, childCenterX, childTargetY)
                    cursorX += childNode.subtreeWidthDp + effectiveSiblingGap
                }

                val anyChildHighlighted = isUnitHighlighted &&
                    node.children.any { it.unit.containsAny(highlightedLineageIds) }

                // 1. Vertical stem down from parent (center of single card bottom or couple marriage bar) to bus
                addSegment(
                    startX = unitCenterX,
                    startY = parentStemStartY,
                    endX = unitCenterX,
                    endY = busMidY,
                    highlighted = anyChildHighlighted
                )

                // 2. Horizontal orthogonal bus spanning all children
                val minBusX = minOf(unitCenterX, childAnchors.minOf { it.second })
                val maxBusX = maxOf(unitCenterX, childAnchors.maxOf { it.second })
                if (maxBusX - minBusX > 0.5f) {
                    addSegment(
                        startX = minBusX,
                        startY = busMidY,
                        endX = maxBusX,
                        endY = busMidY,
                        highlighted = false
                    )
                }

                // 3. Vertical drops into each child's exact horizontal center (plus highlighted bus overlay)
                for ((childNode, childX, childTargetY) in childAnchors) {
                    val isPathHighlighted = isUnitHighlighted &&
                        childNode.unit.containsAny(highlightedLineageIds)
                    if (isPathHighlighted && kotlin.math.abs(childX - unitCenterX) > 0.5f) {
                        addSegment(
                            startX = unitCenterX,
                            startY = busMidY,
                            endX = childX,
                            endY = busMidY,
                            highlighted = true
                        )
                    }
                    addSegment(
                        startX = childX,
                        startY = busMidY,
                        endX = childX,
                        endY = childTargetY,
                        highlighted = isPathHighlighted
                    )
                }
            }

            return unitCenterX
        }

        var rootCursorX = canvasPaddingDp
        for (rootNode in measuredRoots) {
            place(rootNode, rootCursorX, canvasPaddingDp)
            rootCursorX += rootNode.subtreeWidthDp + effectiveRootGap
        }

        return VamshvrukshTreeLayoutPlan(
            totalWidthDp = totalWidthDp,
            totalHeightDp = totalHeightDp,
            memberCards = placedCards,
            // Draw normal segments first so highlighted lineage paths render cleanly on top
            connectorSegments = normalSegments + highlightedSegments
        )
    }
}
