package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 1. Natural Theme (Option 3) Female Member Card Palette
val FemaleNaturalBgLight = Color(0xFFF6E9D4)       // Warm, soft beige-gold background
val FemaleNaturalBorderLight = Color(0xFFB58338)   // Warm earthy gold / ochre border & avatar accent
val FemaleNaturalBgDark = Color(0xFF332818)        // Harmonious dark warm amber-umber surface
val FemaleNaturalBorderDark = Color(0xFFE5C185)    // Soft luminous champagne-ochre border

// 2. Logged-In User ("તમે" / You) Royal Golden Highlight Palette
val RoyalUserGold = Color(0xFFD4AF37)              // Rich metallic gold (#D4AF37)
val RoyalUserGoldLight = Color(0xFFF3D878)         // Highlight sheen
val RoyalUserGoldDeep = Color(0xFF9F7514)          // Deep antique gold shadow/text
val RoyalUserGoldPillBg = Color(0xFFFFF6D6)        // Soft royal cream-gold pill fill

// 3. Deceased Member Traditional Floral Garland (ફૂલોની સુશોભિત બોર્ડર) Palette
private val GarlandVineGold = Color(0xFFC8922D)
private val GarlandInnerGold = Color(0xFFE2B969)
private val GarlandLeafDeep = Color(0xFF3D7A4A)
private val GarlandLeafSoft = Color(0xFF5C9E67)
private val MarigoldSaffron = Color(0xFFE87A1E)
private val MarigoldGolden = Color(0xFFF6B93B)
private val MarigoldCenter = Color(0xFFA83224)
private val JasmineIvory = Color(0xFFFFFDF7)

/**
 * Rich metallic gold gradient brush for the logged-in user's 2.5dp Royal Golden Border.
 */
fun royalGoldenBorderBrush(): Brush = Brush.linearGradient(
    colors = listOf(
        RoyalUserGoldLight,
        RoyalUserGold,
        RoyalUserGoldDeep,
        RoyalUserGold,
        RoyalUserGoldLight
    )
)

/**
 * Paints a soft, luminous golden outer halo behind the logged-in user's card so it stands out
 * immediately across all Android versions and scaled Family Tree canvases.
 */
fun Modifier.royalGoldenUserGlow(
    enabled: Boolean,
    cornerRadius: Dp = 14.dp
): Modifier {
    if (!enabled) return this
    return this.drawBehind {
        val baseRadius = cornerRadius.toPx()
        val glowLayers = listOf(
            7.dp.toPx() to 0.11f,
            4.5.dp.toPx() to 0.20f,
            2.2.dp.toPx() to 0.34f
        )
        glowLayers.forEach { (spread, alpha) ->
            drawRoundRect(
                color = RoyalUserGold.copy(alpha = alpha),
                topLeft = Offset(-spread, -spread),
                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                cornerRadius = CornerRadius(baseRadius + spread * 0.7f, baseRadius + spread * 0.7f)
            )
        }
    }
}

/**
 * Subtle royal metallic gold pill badge ("તમે" / "You") shown on the logged-in user's tree card.
 */
@Composable
fun CurrentUserGoldenBadge(
    isGu: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, RoyalUserGoldLight)
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(RoyalUserGoldDeep, RoyalUserGold, RoyalUserGoldDeep)
                    )
                )
                .padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = if (isGu) "તમે" else "You",
                tint = Color.White,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = if (isGu) "તમે" else "You",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/**
 * Draws a respectful, traditional Indian marigold & flower-vine garland border frame
 * (ફૂલોની સુશોભિત બોર્ડર) cleanly along the perimeter edges of a deceased member's card,
 * keeping the interior text area crisp and unobstructed.
 */
fun Modifier.floralTributeGarlandFrame(
    enabled: Boolean,
    cornerRadius: Dp = 14.dp,
    compact: Boolean = false
): Modifier {
    if (!enabled) return this
    return this.drawWithContent {
        drawContent()

        val w = size.width
        val h = size.height
        if (w < 40f || h < 40f) return@drawWithContent

        val cr = cornerRadius.toPx()
        val inset = 2.5.dp.toPx()
        val innerInset = 5.5.dp.toPx()

        // 1. Delicate double heritage golden vine border hugging the card edges
        drawRoundRect(
            color = GarlandVineGold.copy(alpha = 0.85f),
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2f, h - inset * 2f),
            cornerRadius = CornerRadius((cr - inset).coerceAtLeast(4f)),
            style = Stroke(width = 1.25.dp.toPx())
        )
        drawRoundRect(
            color = GarlandInnerGold.copy(alpha = 0.55f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(w - innerInset * 2f, h - innerInset * 2f),
            cornerRadius = CornerRadius((cr - innerInset).coerceAtLeast(3f)),
            style = Stroke(width = 0.75.dp.toPx())
        )

        // 2. Subtle scalloped green vine wave along top and bottom borders
        val vineStroke = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
        val topY = inset + 1.2.dp.toPx()
        val bottomY = h - inset - 1.2.dp.toPx()
        val leftX = inset + 1.2.dp.toPx()
        val rightX = w - inset - 1.2.dp.toPx()

        val cornerR = if (compact) 4.4.dp.toPx() else 5.2.dp.toPx()
        val crownR = if (compact) 4.8.dp.toPx() else 5.6.dp.toPx()
        val budR = if (compact) 2.5.dp.toPx() else 3.0.dp.toPx()
        val leafLen = if (compact) 6.0.dp.toPx() else 7.2.dp.toPx()
        val leafWidth = if (compact) 2.7.dp.toPx() else 3.2.dp.toPx()

        // Subtle connecting vine arcs along top & bottom edges
        drawPath(
            path = Path().apply {
                moveTo(cr * 0.85f, topY)
                quadraticTo(w * 0.28f, topY + 2.2.dp.toPx(), w * 0.5f, topY)
                quadraticTo(w * 0.72f, topY + 2.2.dp.toPx(), w - cr * 0.85f, topY)
            },
            color = GarlandLeafSoft.copy(alpha = 0.72f),
            style = vineStroke
        )
        drawPath(
            path = Path().apply {
                moveTo(cr * 0.85f, bottomY)
                quadraticTo(w * 0.28f, bottomY - 2.2.dp.toPx(), w * 0.5f, bottomY)
                quadraticTo(w * 0.72f, bottomY - 2.2.dp.toPx(), w - cr * 0.85f, bottomY)
            },
            color = GarlandLeafSoft.copy(alpha = 0.72f),
            style = vineStroke
        )

        // 3. Four corner marigold rosettes with paired tulsi/mango leaves
        val cornerOffset = 6.2.dp.toPx()
        val corners = listOf(
            Triple(Offset(cornerOffset, cornerOffset), 15f, 75f),
            Triple(Offset(w - cornerOffset, cornerOffset), 105f, 165f),
            Triple(Offset(cornerOffset, h - cornerOffset), -75f, -15f),
            Triple(Offset(w - cornerOffset, h - cornerOffset), -165f, -105f)
        )
        corners.forEach { (center, leafAngle1, leafAngle2) ->
            drawGarlandLeaf(center, leafAngle1, leafLen, leafWidth)
            drawGarlandLeaf(center, leafAngle2, leafLen, leafWidth)
            drawMarigoldBlossom(center, cornerR)
        }

        // 4. Top-center & Bottom-center crown marigold + flanking ivory jasmine buds
        val topCenter = Offset(w / 2f, topY + 0.8.dp.toPx())
        drawGarlandLeaf(topCenter, 170f, leafLen * 1.05f, leafWidth)
        drawGarlandLeaf(topCenter, 10f, leafLen * 1.05f, leafWidth)
        drawMarigoldBlossom(topCenter, crownR)
        val jasmineSpread = if (compact) 14.dp.toPx() else 18.dp.toPx()
        if (w > jasmineSpread * 3.4f) {
            drawJasmineBud(Offset(w / 2f - jasmineSpread, topY + 1.dp.toPx()), budR)
            drawJasmineBud(Offset(w / 2f + jasmineSpread, topY + 1.dp.toPx()), budR)
        }

        val bottomCenter = Offset(w / 2f, bottomY - 0.8.dp.toPx())
        drawGarlandLeaf(bottomCenter, -170f, leafLen, leafWidth)
        drawGarlandLeaf(bottomCenter, -10f, leafLen, leafWidth)
        drawMarigoldBlossom(bottomCenter, cornerR)
        if (w > jasmineSpread * 3.4f) {
            drawJasmineBud(Offset(w / 2f - jasmineSpread, bottomY - 1.dp.toPx()), budR)
            drawJasmineBud(Offset(w / 2f + jasmineSpread, bottomY - 1.dp.toPx()), budR)
        }

        // 5. Left & Right side-edge delicate marigold/jasmine blossoms
        val sideMidY = h / 2f
        val sideBudR = if (compact) 3.3.dp.toPx() else 4.0.dp.toPx()
        drawGarlandLeaf(Offset(leftX + 1.dp.toPx(), sideMidY), -80f, leafLen * 0.9f, leafWidth * 0.9f)
        drawGarlandLeaf(Offset(leftX + 1.dp.toPx(), sideMidY), 80f, leafLen * 0.9f, leafWidth * 0.9f)
        drawMarigoldBlossom(Offset(leftX + 1.dp.toPx(), sideMidY), sideBudR)

        drawGarlandLeaf(Offset(rightX - 1.dp.toPx(), sideMidY), -100f, leafLen * 0.9f, leafWidth * 0.9f)
        drawGarlandLeaf(Offset(rightX - 1.dp.toPx(), sideMidY), 100f, leafLen * 0.9f, leafWidth * 0.9f)
        drawMarigoldBlossom(Offset(rightX - 1.dp.toPx(), sideMidY), sideBudR)

        // Additional small jasmine buds on taller cards along left/right edges
        if (h > 130.dp.toPx()) {
            val q1Y = h * 0.28f
            val q3Y = h * 0.72f
            drawJasmineBud(Offset(leftX + 1.2.dp.toPx(), q1Y), budR * 0.9f)
            drawJasmineBud(Offset(leftX + 1.2.dp.toPx(), q3Y), budR * 0.9f)
            drawJasmineBud(Offset(rightX - 1.2.dp.toPx(), q1Y), budR * 0.9f)
            drawJasmineBud(Offset(rightX - 1.2.dp.toPx(), q3Y), budR * 0.9f)
        }
    }
}

private fun DrawScope.drawGarlandLeaf(
    origin: Offset,
    angleDegrees: Float,
    length: Float,
    width: Float
) {
    rotate(degrees = angleDegrees, pivot = origin) {
        val leafPath = Path().apply {
            moveTo(origin.x, origin.y)
            quadraticTo(
                origin.x + length * 0.55f,
                origin.y - width,
                origin.x + length,
                origin.y
            )
            quadraticTo(
                origin.x + length * 0.55f,
                origin.y + width,
                origin.x,
                origin.y
            )
            close()
        }
        drawPath(path = leafPath, color = GarlandLeafDeep.copy(alpha = 0.88f))
        drawLine(
            color = GarlandLeafSoft.copy(alpha = 0.85f),
            start = origin,
            end = Offset(origin.x + length * 0.78f, origin.y),
            strokeWidth = 0.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMarigoldBlossom(
    center: Offset,
    radius: Float
) {
    val outerPetals = 6
    val petalDist = radius * 0.56f
    val petalR = radius * 0.48f

    // Outer warm saffron petals
    for (i in 0 until outerPetals) {
        val angle = (i * 2.0 * PI / outerPetals)
        val px = center.x + (cos(angle) * petalDist).toFloat()
        val py = center.y + (sin(angle) * petalDist).toFloat()
        drawCircle(
            color = MarigoldSaffron,
            radius = petalR,
            center = Offset(px, py)
        )
    }

    // Inner bright golden marigold petals rotated by 30 deg
    val innerDist = radius * 0.34f
    val innerR = radius * 0.36f
    for (i in 0 until outerPetals) {
        val angle = (i * 2.0 * PI / outerPetals) + (PI / outerPetals)
        val px = center.x + (cos(angle) * innerDist).toFloat()
        val py = center.y + (sin(angle) * innerDist).toFloat()
        drawCircle(
            color = MarigoldGolden,
            radius = innerR,
            center = Offset(px, py)
        )
    }

    // Deep vermilion-gold flower core
    drawCircle(
        color = MarigoldCenter,
        radius = radius * 0.28f,
        center = center
    )
    drawCircle(
        color = RoyalUserGoldLight,
        radius = radius * 0.12f,
        center = center
    )
}

private fun DrawScope.drawJasmineBud(
    center: Offset,
    radius: Float
) {
    val petals = 4
    val dist = radius * 0.48f
    for (i in 0 until petals) {
        val angle = (i * 2.0 * PI / petals) + (PI / 4.0)
        val px = center.x + (cos(angle) * dist).toFloat()
        val py = center.y + (sin(angle) * dist).toFloat()
        drawCircle(
            color = JasmineIvory,
            radius = radius * 0.52f,
            center = Offset(px, py)
        )
    }
    drawCircle(
        color = MarigoldGolden,
        radius = radius * 0.34f,
        center = center
    )
}
