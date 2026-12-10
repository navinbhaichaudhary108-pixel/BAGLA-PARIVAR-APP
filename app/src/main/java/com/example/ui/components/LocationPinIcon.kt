package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RoyalMaroon

/**
 * Crisp Lucide-style `MapPin` vector icon (24x24 viewport, clean outline pin + inner circle)
 * for consistent village, ancestral village, city, and event venue display across BAGLA PARIVAR.
 */
val LucideMapPinIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LucideMapPin",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Outer teardrop pin path: M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 10f)
            curveTo(20f, 14.993f, 14.461f, 20.193f, 12.601f, 21.799f)
            curveTo(12.25f, 22.08f, 11.75f, 22.08f, 11.399f, 21.799f)
            curveTo(9.539f, 20.193f, 4f, 14.993f, 4f, 10f)
            curveTo(4f, 5.582f, 7.582f, 2f, 12f, 2f)
            curveTo(16.418f, 2f, 20f, 5.582f, 20f, 10f)
            close()
        }
        // Inner center circle: cx="12" cy="10" r="3"
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(15f, 10f)
            curveTo(15f, 11.657f, 13.657f, 13f, 12f, 13f)
            curveTo(10.343f, 13f, 9f, 11.657f, 9f, 10f)
            curveTo(9f, 8.343f, 10.343f, 7f, 12f, 7f)
            curveTo(13.657f, 7f, 15f, 8.343f, 15f, 10f)
            close()
        }
    }.build()
}

val LocationPinAccentColor = Color(0xFFB45309) // Warm subtle terracotta/gold-amber accent
val LocationPinOnDarkAccent = Color(0xFFFDE68A) // Crisp warm gold accent for dark/maroon headers

/**
 * Formats Ancestral Village ("મૂળ ગામ") and Current Location ("હાલનું મુખ્ય સ્થળ") cleanly without duplication:
 * - If identical (ignoring case/whitespace) or only one is set -> displays once (e.g. "રાણેસરી")
 * - If different -> displays both clearly ("મૂળ ગામ: ... • હાલનું સ્થળ: ...")
 */
fun formatDeduplicatedVillageLocation(
    mainVillage: String,
    currentLocation: String,
    isGu: Boolean
): String {
    val v = mainVillage.trim()
    val c = currentLocation.trim()
    return when {
        v.isBlank() && c.isBlank() -> ""
        v.isBlank() -> c
        c.isBlank() -> v
        v.equals(c, ignoreCase = true) -> v
        else -> if (isGu) "મૂળ ગામ: $v • હાલનું સ્થળ: $c" else "Origin: $v • Current: $c"
    }
}

@Composable
fun MapPinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = RoyalMaroon.copy(alpha = 0.85f),
    contentDescription: String? = null
) {
    Icon(
        imageVector = LucideMapPinIcon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun LocationPinLabel(
    text: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 14.dp,
    iconTint: Color = LocationPinAccentColor,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1
) {
    if (text.isBlank()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MapPinIcon(size = iconSize, tint = iconTint)
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight,
            color = textColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}
