package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Soothing botanical palette for Navin AI
val NavinSageDeep = Color(0xFF1E4635)
val NavinSageDarker = Color(0xFF143125)
val NavinSageMid = Color(0xFF2B5E48)
val NavinSageMuted = Color(0xFF567365)
val NavinAntiqueGold = Color(0xFFC59B27)
val NavinSoftGold = Color(0xFFE8C86A)
val NavinPaleGold = Color(0xFFF6E6AE)
val NavinParchmentTop = Color(0xFFF7F5EE)
val NavinParchmentBottom = Color(0xFFECECE1)
val NavinDarkCanvasTop = Color(0xFF101915)
val NavinDarkCanvasBottom = Color(0xFF17231D)
val NavinChipBorder = Color(0xFFDCD6C3)
val NavinDarkChipBorder = Color(0xFF2F443A)

/**
 * Custom organic Banyan tree & botanical leaf emblem framed inside a gold-bordered
 * deep sage-green circular badge (#1E4635 & #C59B27).
 *
 * Scales cleanly across all 4 Navin AI touchpoints:
 * 1. Header badge (40.dp)
 * 2. Center welcome emblem (78.dp with delicate golden leaf accents)
 * 3. Input capsule leading badge (24.dp)
 * 4. Bottom navigation center tab badge (26.dp)
 */
@Composable
fun NavinAiBanyanEmblem(
    size: Dp,
    showGoldenLeafAccents: Boolean = false,
    contentDescriptionText: String? = "Navin AI Banyan Emblem",
    modifier: Modifier = Modifier
) {
    val canvasSize = if (showGoldenLeafAccents) size * 1.44f else size
    val semanticMod = if (contentDescriptionText != null) {
        modifier.semantics {
            contentDescription = contentDescriptionText
            role = Role.Image
        }
    } else {
        modifier
    }

    Box(
        modifier = semanticMod.size(canvasSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val badgeRadius = if (showGoldenLeafAccents) {
                minOf(w, h) * 0.345f
            } else {
                minOf(w, h) * 0.47f
            }

            val goldGradient = Brush.linearGradient(
                colors = listOf(NavinPaleGold, NavinSoftGold, NavinAntiqueGold, Color(0xFFA67E1A)),
                start = Offset(cx - badgeRadius, cy - badgeRadius),
                end = Offset(cx + badgeRadius, cy + badgeRadius)
            )

            // Optional soft botanical halo & delicate flanking golden leaves for center hero
            if (showGoldenLeafAccents) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NavinSoftGold.copy(alpha = 0.24f),
                            NavinSageDeep.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = minOf(w, h) * 0.50f
                    ),
                    radius = minOf(w, h) * 0.50f,
                    center = Offset(cx, cy)
                )

                // Subtle outer dashed-style fine botanical ring
                drawCircle(
                    color = NavinAntiqueGold.copy(alpha = 0.28f),
                    radius = badgeRadius * 1.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = badgeRadius * 0.025f)
                )

                // Delicate golden leaf sprigs flanking left, right, and top-sides of the medallion
                drawFlankingGoldenLeaves(
                    cx = cx,
                    cy = cy,
                    r = badgeRadius,
                    goldBrush = goldGradient
                )
            }

            // Deep sage-green circular coin background
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NavinSageMid, NavinSageDeep, NavinSageDarker),
                    center = Offset(cx - badgeRadius * 0.16f, cy - badgeRadius * 0.22f),
                    radius = badgeRadius * 1.25f
                ),
                radius = badgeRadius,
                center = Offset(cx, cy)
            )

            // Metallic antique gold circular rim
            val rimWidth = (badgeRadius * 0.095f).coerceAtLeast(1.3f)
            drawCircle(
                brush = goldGradient,
                radius = badgeRadius - rimWidth * 0.5f,
                center = Offset(cx, cy),
                style = Stroke(width = rimWidth)
            )

            // Fine inner heirloom hairline ring (visible cleanly on medium/large emblems)
            if (badgeRadius >= 22f) {
                drawCircle(
                    color = NavinPaleGold.copy(alpha = 0.35f),
                    radius = badgeRadius * 0.855f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (badgeRadius * 0.024f).coerceAtLeast(0.8f))
                )
            }

            // Organic Banyan Tree & Botanical Leaves inside the circular badge
            drawOrganicBanyanTree(
                cx = cx,
                cy = cy,
                r = badgeRadius,
                goldBrush = goldGradient
            )
        }
    }
}

private fun DrawScope.drawOrganicBanyanTree(
    cx: Float,
    cy: Float,
    r: Float,
    goldBrush: Brush
) {
    val lineUnit = (r * 0.055f).coerceAtLeast(1.0f)

    // 1. Curved golden earth horizon arc at base of tree
    val groundPath = Path().apply {
        moveTo(cx - r * 0.44f, cy + r * 0.46f)
        quadraticTo(cx, cy + r * 0.36f, cx + r * 0.44f, cy + r * 0.46f)
    }
    drawPath(
        path = groundPath,
        brush = goldBrush,
        style = Stroke(width = lineUnit * 0.95f, cap = StrokeCap.Round)
    )

    // 2. Central tapering Banyan trunk + sweeping left & right boughs
    val trunkPath = Path().apply {
        moveTo(cx - r * 0.10f, cy + r * 0.42f)
        quadraticTo(cx - r * 0.06f, cy + r * 0.14f, cx - r * 0.07f, cy - r * 0.03f)
        quadraticTo(cx - r * 0.18f, cy - r * 0.14f, cx - r * 0.34f, cy - r * 0.12f)
        quadraticTo(cx - r * 0.17f, cy - r * 0.06f, cx - r * 0.04f, cy + r * 0.04f)
        lineTo(cx + r * 0.04f, cy + r * 0.04f)
        quadraticTo(cx + r * 0.17f, cy - r * 0.06f, cx + r * 0.34f, cy - r * 0.12f)
        quadraticTo(cx + r * 0.18f, cy - r * 0.14f, cx + r * 0.07f, cy - r * 0.03f)
        quadraticTo(cx + r * 0.06f, cy + r * 0.14f, cx + r * 0.10f, cy + r * 0.42f)
        close()
    }
    drawPath(path = trunkPath, brush = goldBrush)

    // 3. Signature hanging Banyan aerial prop roots (left & right)
    val leftOuterRoot = Path().apply {
        moveTo(cx - r * 0.30f, cy - r * 0.08f)
        quadraticTo(cx - r * 0.33f, cy + r * 0.16f, cx - r * 0.28f, cy + r * 0.42f)
    }
    val leftInnerRoot = Path().apply {
        moveTo(cx - r * 0.19f, cy - r * 0.04f)
        quadraticTo(cx - r * 0.21f, cy + r * 0.18f, cx - r * 0.17f, cy + r * 0.40f)
    }
    val rightInnerRoot = Path().apply {
        moveTo(cx + r * 0.19f, cy - r * 0.04f)
        quadraticTo(cx + r * 0.21f, cy + r * 0.18f, cx + r * 0.17f, cy + r * 0.40f)
    }
    val rightOuterRoot = Path().apply {
        moveTo(cx + r * 0.30f, cy - r * 0.08f)
        quadraticTo(cx + r * 0.33f, cy + r * 0.16f, cx + r * 0.28f, cy + r * 0.42f)
    }
    val rootStroke = Stroke(width = lineUnit * 0.68f, cap = StrokeCap.Round)
    drawPath(leftOuterRoot, brush = goldBrush, style = rootStroke)
    drawPath(leftInnerRoot, brush = goldBrush, style = rootStroke)
    drawPath(rightInnerRoot, brush = goldBrush, style = rootStroke)
    drawPath(rightOuterRoot, brush = goldBrush, style = rootStroke)

    // 4. Layered organic Banyan leaf canopy (graceful overlapping botanical leaves forming a lush crown)
    // Crown center upright leaf
    drawBotanicalLeaf(
        tip = Offset(cx, cy - r * 0.64f),
        base = Offset(cx, cy - r * 0.16f),
        width = r * 0.22f,
        brush = goldBrush
    )
    // Upper-left & upper-right leaves
    drawBotanicalLeaf(
        tip = Offset(cx - r * 0.31f, cy - r * 0.50f),
        base = Offset(cx - r * 0.04f, cy - r * 0.12f),
        width = r * 0.21f,
        brush = goldBrush
    )
    drawBotanicalLeaf(
        tip = Offset(cx + r * 0.31f, cy - r * 0.50f),
        base = Offset(cx + r * 0.04f, cy - r * 0.12f),
        width = r * 0.21f,
        brush = goldBrush
    )
    // Wide outer left & right banyan canopy leaves
    drawBotanicalLeaf(
        tip = Offset(cx - r * 0.56f, cy - r * 0.22f),
        base = Offset(cx - r * 0.12f, cy - r * 0.06f),
        width = r * 0.22f,
        brush = goldBrush
    )
    drawBotanicalLeaf(
        tip = Offset(cx + r * 0.56f, cy - r * 0.22f),
        base = Offset(cx + r * 0.12f, cy - r * 0.06f),
        width = r * 0.22f,
        brush = goldBrush
    )
    // Soft lower-side canopy buds
    drawBotanicalLeaf(
        tip = Offset(cx - r * 0.52f, cy + r * 0.02f),
        base = Offset(cx - r * 0.20f, cy - r * 0.07f),
        width = r * 0.15f,
        brush = goldBrush
    )
    drawBotanicalLeaf(
        tip = Offset(cx + r * 0.52f, cy + r * 0.02f),
        base = Offset(cx + r * 0.20f, cy - r * 0.07f),
        width = r * 0.15f,
        brush = goldBrush
    )

    // Delicate dark-sage central midrib veins inside the top 3 leaves for crisp detail on medium/large emblems
    if (r >= 24f) {
        val veinColor = NavinSageDeep.copy(alpha = 0.65f)
        val veinStroke = Stroke(width = lineUnit * 0.45f, cap = StrokeCap.Round)
        drawLine(
            color = veinColor,
            start = Offset(cx, cy - r * 0.18f),
            end = Offset(cx, cy - r * 0.51f),
            strokeWidth = veinStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = veinColor,
            start = Offset(cx - r * 0.07f, cy - r * 0.16f),
            end = Offset(cx - r * 0.24f, cy - r * 0.41f),
            strokeWidth = veinStroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = veinColor,
            start = Offset(cx + r * 0.07f, cy - r * 0.16f),
            end = Offset(cx + r * 0.24f, cy - r * 0.41f),
            strokeWidth = veinStroke.width,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFlankingGoldenLeaves(
    cx: Float,
    cy: Float,
    r: Float,
    goldBrush: Brush
) {
    // Delicate symmetrical curved golden leaf accents framing the circular badge
    val leafAlpha = 0.85f
    // Left upper & lower golden leaves
    drawBotanicalLeaf(
        tip = Offset(cx - r * 1.36f, cy - r * 0.34f),
        base = Offset(cx - r * 1.03f, cy - r * 0.04f),
        width = r * 0.18f,
        brush = goldBrush,
        alpha = leafAlpha
    )
    drawBotanicalLeaf(
        tip = Offset(cx - r * 1.32f, cy + r * 0.34f),
        base = Offset(cx - r * 1.03f, cy + r * 0.04f),
        width = r * 0.15f,
        brush = goldBrush,
        alpha = 0.72f
    )
    // Right upper & lower golden leaves
    drawBotanicalLeaf(
        tip = Offset(cx + r * 1.36f, cy - r * 0.34f),
        base = Offset(cx + r * 1.03f, cy - r * 0.04f),
        width = r * 0.18f,
        brush = goldBrush,
        alpha = leafAlpha
    )
    drawBotanicalLeaf(
        tip = Offset(cx + r * 1.32f, cy + r * 0.34f),
        base = Offset(cx + r * 1.03f, cy + r * 0.04f),
        width = r * 0.15f,
        brush = goldBrush,
        alpha = 0.72f
    )
    // Tiny golden botanical dew dots flanking top-left and top-right
    drawCircle(
        color = NavinAntiqueGold.copy(alpha = 0.75f),
        radius = r * 0.045f,
        center = Offset(cx - r * 1.10f, cy - r * 0.64f)
    )
    drawCircle(
        color = NavinAntiqueGold.copy(alpha = 0.75f),
        radius = r * 0.045f,
        center = Offset(cx + r * 1.10f, cy - r * 0.64f)
    )
}

private fun DrawScope.drawBotanicalLeaf(
    tip: Offset,
    base: Offset,
    width: Float,
    brush: Brush,
    alpha: Float = 1f
) {
    val dx = tip.x - base.x
    val dy = tip.y - base.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val midX = base.x + dx * 0.46f
    val midY = base.y + dy * 0.46f

    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(midX + nx * width, midY + ny * width, tip.x, tip.y)
        quadraticTo(midX - nx * width, midY - ny * width, base.x, base.y)
        close()
    }
    drawPath(path = path, brush = brush, alpha = alpha)
}

/**
 * Center bottom-navigation badge icon for Navin AI.
 * Displays the gold-bordered deep sage-green circular Banyan tree & leaf emblem
 * consistently when active, and a clean sage-tinted circular Banyan badge when inactive.
 */
@Composable
fun NavinAiNavBadgeIcon(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    NavinAiBanyanEmblem(
        size = if (selected) 26.dp else 24.dp,
        showGoldenLeafAccents = false,
        contentDescriptionText = "Navin AI",
        modifier = modifier
    )
}

/**
 * Soft, understated botanical Banyan leaf line-art watermark layer for the Navin AI screen.
 * Keeps contrast ultra-subtle so text and chat bubbles remain effortlessly legible.
 */
@Composable
fun NavinAiBotanicalWatermarkCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val leafFill = if (isDark) NavinSageMid.copy(alpha = 0.10f) else NavinSageDeep.copy(alpha = 0.045f)
    val leafStroke = if (isDark) NavinAntiqueGold.copy(alpha = 0.08f) else NavinAntiqueGold.copy(alpha = 0.09f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun drawWatermarkSprig(origin: Offset, scale: Float, rotationDeg: Float) {
            withTransform({
                translate(origin.x, origin.y)
                rotate(rotationDeg, pivot = Offset.Zero)
            }) {
                // Curved organic stem
                val stem = Path().apply {
                    moveTo(0f, 0f)
                    quadraticTo(45f * scale, -70f * scale, 120f * scale, -155f * scale)
                }
                drawPath(
                    path = stem,
                    color = leafStroke,
                    style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val leaves = listOf(
                    Triple(Offset(32f * scale, -46f * scale), Offset(-26f * scale, -96f * scale), 26f * scale),
                    Triple(Offset(54f * scale, -78f * scale), Offset(122f * scale, -92f * scale), 28f * scale),
                    Triple(Offset(84f * scale, -114f * scale), Offset(28f * scale, -178f * scale), 26f * scale),
                    Triple(Offset(102f * scale, -134f * scale), Offset(164f * scale, -168f * scale), 24f * scale),
                    Triple(Offset(118f * scale, -152f * scale), Offset(148f * scale, -218f * scale), 22f * scale)
                )
                leaves.forEach { (base, tip, width) ->
                    val dx = tip.x - base.x
                    val dy = tip.y - base.y
                    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -dy / len
                    val ny = dx / len
                    val midX = base.x + dx * 0.45f
                    val midY = base.y + dy * 0.45f
                    val path = Path().apply {
                        moveTo(base.x, base.y)
                        quadraticTo(midX + nx * width, midY + ny * width, tip.x, tip.y)
                        quadraticTo(midX - nx * width, midY - ny * width, base.x, base.y)
                        close()
                    }
                    drawPath(path = path, color = leafFill)
                    drawPath(
                        path = path,
                        color = leafStroke,
                        style = Stroke(width = 1.4f * scale)
                    )
                    // Midrib vein
                    drawLine(
                        color = leafStroke,
                        start = base,
                        end = Offset(base.x + dx * 0.78f, base.y + dy * 0.78f),
                        strokeWidth = 1.1f * scale,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        val s = (minOf(w, h) / 420f).coerceIn(0.75f, 1.35f)
        // Top-right soft banyan branch watermark
        drawWatermarkSprig(origin = Offset(w + 18f * s, h * 0.14f), scale = s * 1.05f, rotationDeg = 212f)
        // Lower-left soft banyan branch watermark
        drawWatermarkSprig(origin = Offset(-22f * s, h * 0.76f), scale = s * 1.15f, rotationDeg = 28f)
    }
}
