package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

// Editorial & Botanical palette for Navin AI & BAGLA PARIVAR
val NavinAiEmerald = Color(0xFF1E7E3E)
val NavinAiEmeraldLight = Color(0xFF4ADE80)
val NavinAiSoftSageContainerLight = Color(0xFFE4F0EA)
val NavinAiSoftSageContainerDark = Color(0xFF22362C)
val NavinAiHaloContainerLight = Color(0xFFF0F7F3)
val NavinAiHaloContainerDark = Color(0xFF192820)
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
 * Classic Navin AI emblem: solid Royal Sage-Green (`#1E4635`) circular container with crisp
 * white 3-star sparkle icon (`Icons.Filled.AutoAwesome`: one large + two smaller 4-point stars).
 * When [showGoldenLeafAccents] is true (center welcome avatar), renders a soft light sage/mint
 * circular halo ring around the `#1E4635` circle.
 */
@Composable
fun NavinAiBanyanEmblem(
    size: Dp,
    showGoldenLeafAccents: Boolean = false,
    contentDescriptionText: String? = "Navin AI",
    containerColor: Color? = null,
    borderColor: Color? = null,
    isDark: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier
) {
    val outerSize = if (showGoldenLeafAccents) size * 1.24f else size
    val resolvedBg = containerColor ?: RoyalSageGreen
    val resolvedBorder = borderColor ?: if (isDark && !showGoldenLeafAccents) {
        RoyalSageGreenDarkAccent.copy(alpha = 0.28f)
    } else {
        null
    }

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
            val haloFill = if (isDark) NavinAiSoftSageContainerDark else NavinAiSoftSageContainerLight
            val haloBorder = if (isDark) {
                RoyalSageGreenDarkAccent.copy(alpha = 0.22f)
            } else {
                RoyalSageGreen.copy(alpha = 0.12f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(haloFill)
                    .border(BorderStroke(1.dp, haloBorder), CircleShape)
            )
        }
        val innerMod = Modifier
            .size(size)
            .clip(CircleShape)
            .background(resolvedBg)
            .let { mod ->
                if (resolvedBorder != null) {
                    mod.border(BorderStroke(1.dp, resolvedBorder), CircleShape)
                } else {
                    mod
                }
            }
        Box(
            modifier = innerMod,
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
 * Active state: dark Royal Sage-Green (`#1E4635`) filled 3-star sparkle inside the soft sage/mint pill.
 * Inactive state: standard outline 3-star sparkle matching the other navigation icons.
 */
@Composable
fun NavinAiNavBadgeIcon(
    selected: Boolean,
    isDark: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier
) {
    val activeTint = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    Icon(
        imageVector = if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
        contentDescription = "Navin AI",
        tint = if (selected) activeTint else LocalContentColor.current,
        modifier = modifier.size(24.dp)
    )
}

/**
 * Ultra-subtle 3% opacity botanical leaf line-art watermark layer for the Navin AI welcome screen.
 * Keeps contrast minimal so text and chat messages remain crisp and distraction-free.
 */
@Composable
fun NavinAiBotanicalWatermarkCanvas(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val watermarkTint = if (isDark) Color.White else Color(0xFF1E4635)
    val leafFill = watermarkTint.copy(alpha = 0.03f)
    val leafStroke = watermarkTint.copy(alpha = 0.03f)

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
