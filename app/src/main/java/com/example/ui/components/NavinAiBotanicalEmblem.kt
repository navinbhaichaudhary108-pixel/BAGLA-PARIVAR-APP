package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Editorial & Botanical palette for Navin AI & BAGLA PARIVAR
val NavinAiEmerald = Color(0xFF1E7E3E)
val NavinAiEmeraldLight = Color(0xFF4ADE80)
val NavinEditorialCream = Color(0xFFF7F5EE)
val NavinEditorialCreamElevated = Color(0xFFFCFBF7)
val NavinEditorialCharcoal = Color(0xFF1F2937)
val NavinEditorialTerracotta = Color(0xFFB84A27)
val NavinEditorialTerracottaDark = Color(0xFFEA8A66)
val NavinEditorialBodyInk = Color(0xFF232B26)
val NavinEditorialMutedInk = Color(0xFF55625B)
val NavinEditorialTableHeaderBg = Color(0xFFEFECE4)
val NavinEditorialTableHeaderBgDark = Color(0xFF233029)
val NavinEditorialTableBorder = Color(0xFFE2DFD7)
val NavinEditorialTableBorderDark = Color(0xFF33443B)
val NavinEditorialDivider = Color(0xFFE5E2D9)
val NavinEditorialDividerDark = Color(0xFF2E3D35)

val BotanicalDeepForest = Color(0xFF143326)
val BotanicalEarthyMoss = Color(0xFF3D5A4C)
val BotanicalDeepOlive = Color(0xFF193B2C)
val BotanicalSoftSage = Color(0xFF526E60)
val BotanicalCharcoalGreen = Color(0xFF12261D)
val BotanicalNavInactive = Color(0xFF456355)
val NavinSageDeep = Color(0xFF1E7E3E)
val NavinSageDarker = Color(0xFF14532D)
val NavinSageMid = Color(0xFF2B6B44)
val NavinSageMuted = Color(0xFF567365)
val NavinAntiqueGold = Color(0xFFC59B27)
val NavinSoftGold = Color(0xFFE8C86A)
val NavinPaleGold = Color(0xFFF6E6AE)
val NavinParchmentTop = Color(0xFFF7F5EE)
val NavinParchmentBottom = Color(0xFFF7F5EE)
val NavinDarkCanvasTop = Color(0xFF111815)
val NavinDarkCanvasBottom = Color(0xFF151E19)
val NavinChipBorder = Color(0xFFE2DFD7)
val NavinDarkChipBorder = Color(0xFF2F443A)

/**
 * Signature Navin AI 3-Star Sparkle logo (`Icons.Filled.AutoAwesome`) in vibrant emerald green
 * (`#1B873F`) with crisp white sparkle icon, matching the Home Screen AI tile & Bottom Nav tab.
 *
 * Scales cleanly across all Navin AI touchpoints:
 * 1. Header badge (40.dp)
 * 2. Center welcome emblem (76.dp with soft emerald glow ring)
 * 3. Input capsule leading badge (24.dp)
 * 4. Chat assistant avatar, typing indicator, overlay top bar & history dialog
 */
@Composable
fun NavinAiBanyanEmblem(
    size: Dp,
    showGoldenLeafAccents: Boolean = false,
    contentDescriptionText: String? = "Navin AI",
    containerColor: Color = NavinAiEmerald,
    modifier: Modifier = Modifier
) {
    val outerSize = if (showGoldenLeafAccents) size * 1.28f else size
    val semanticMod = if (contentDescriptionText != null) {
        modifier.semantics {
            contentDescription = contentDescriptionText
            role = Role.Image
        }
    } else {
        modifier
    }

    Box(
        modifier = semanticMod.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        if (showGoldenLeafAccents) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                containerColor.copy(alpha = 0.22f),
                                containerColor.copy(alpha = 0.07f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

/**
 * Center bottom-navigation icon for Navin AI.
 * Matches the clean emerald-green AutoAwesome 3-star sparkle style in the bottom navigation bar
 * (`Icons.Filled.AutoAwesome` when selected, `Icons.Outlined.AutoAwesome` when unselected).
 */
@Composable
fun NavinAiNavBadgeIcon(
    selected: Boolean,
    isDark: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
        contentDescription = "Navin AI",
        tint = if (isDark) NavinAiEmeraldLight else NavinAiEmerald,
        modifier = modifier.size(24.dp)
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
