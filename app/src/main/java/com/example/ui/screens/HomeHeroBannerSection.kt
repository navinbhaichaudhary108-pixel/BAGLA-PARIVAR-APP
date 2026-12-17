package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HindVadodaraFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.TiroDevanagariSanskritFamily
import com.example.ui.theme.heroBannerSerifFontFamily
import java.util.Locale

/**
 * 1. Royal Heritage Hero Banner Card — Clean Edge-to-Edge Photo & Refined Cultural Typography.
 * Preserves exact Hero Banner fonts, sizes, colors, drop shadows, short greeting, and
 * bottom two lines (Tagline above, dynamic IST Date & Vikram Samvat Tithi below).
 */
@Composable
internal fun HomeHeroBannerCard(
    isGu: Boolean,
    darkTheme: Boolean,
    displayUserName: String,
    homeFont: FontFamily,
    todayPanchangPair: Pair<String, String>,
    onPersonalNameClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_banner_card"),
        shape = RoundedCornerShape(20.dp),
        border = null,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10.2f)
                .clip(RoundedCornerShape(20.dp))
        ) {
            // Clean edge-to-edge banyan-tree courtyard family photo
            Image(
                painter = painterResource(id = R.drawable.img_home_hero_banyan),
                contentDescription = if (isGu) "બગલા પરિવાર હોમ બેનર" else "Bagla Parivar Home Banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Gentle top scrim keeping warm daylight ambiance bright across the banyan canopy
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(15, 12, 8).copy(alpha = 0.46f),
                                0.26f to Color(15, 12, 8).copy(alpha = 0.14f),
                                0.40f to Color.Transparent
                            )
                        )
                    )
            )

            // Smooth, natural dark bottom gradient scrim (rgba(18, 12, 6, 0.78)) keeping text crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.60f to Color.Transparent,
                                0.76f to Color(18, 12, 6).copy(alpha = 0.42f),
                                1.0f to Color(18, 12, 6).copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            // Top Header Row: Logo + Title/Welcome Subtitle + Theme/Language Frosted Controls
            val frostedGlassBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF4B3726).copy(alpha = 0.86f),
                    Color(0xFF2E2016).copy(alpha = 0.90f)
                )
            )
            val frostedBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
            val goldenIconTint = Color(0xFFF7C948)

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .testTag("home_banner_app_logo")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_launcher_logo),
                            contentDescription = if (isGu) "બગલા પરિવાર લોગો" else "Bagla Parivar Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                val heroTitleText = if (isGu) "બગલા પરિવાર" else "Bagla Parivar"
                val heroTitleFont = heroBannerSerifFontFamily(isGu)
                val heroTitleGoldBrush = remember {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFFCE196), Color(0xFFE5B84B))
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = heroTitleText,
                        style = TextStyle(
                            fontFamily = heroTitleFont,
                            fontSize = 16.8.sp,
                            lineHeight = 20.8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                            brush = heroTitleGoldBrush,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.85f),
                                offset = Offset(0f, 2f),
                                blurRadius = 5f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val greetingText = remember(displayUserName, isGu) {
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontFamily = if (isGu) NotoSansGujaratiFamily else homeFont)) {
                                append(if (isGu) "જય શ્રી કૃષ્ણ, " else "Jay Shree Krishna, ")
                            }
                            withStyle(SpanStyle(fontFamily = homeFont)) {
                                append(displayUserName)
                            }
                        }
                    }
                    Text(
                        text = greetingText,
                        style = TextStyle(
                            fontFamily = homeFont,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.2.sp,
                            color = Color(0xFFFFF8EB),
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.78f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 4f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable(onClick = onPersonalNameClick)
                            .testTag("home_personal_greeting_name")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = frostedBorder,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(frostedGlassBrush)
                            .clickable(onClick = onToggleTheme)
                            .testTag("theme_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (isGu) "લાઈટ / ડાર્ક મોડ બદલો" else "Toggle Light or Dark Mode",
                                tint = goldenIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = frostedBorder,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(frostedGlassBrush)
                            .clickable(onClick = onToggleLanguage)
                            .testTag("language_toggle_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = if (isGu) "ભાષા બદલો" else "Switch Language",
                                tint = goldenIconTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isGu) "EN" else "ગુ",
                                style = TextStyle(
                                    fontFamily = if (isGu) InterFontFamily else NotoSansGujaratiFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Bottom Royal Plaque Composition: Motto, Tagline, & Full IST Date + Gujarati Vikram Samvat Tithi
            val mottoDropShadow = remember {
                Shadow(
                    color = Color.Black.copy(alpha = 0.85f),
                    offset = Offset(0f, 2f),
                    blurRadius = 5f
                )
            }
            val secondaryDropShadow = remember {
                Shadow(
                    color = Color.Black.copy(alpha = 0.88f),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 4.5f
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Line 1: Sanskrit Motto
                Text(
                    text = "✦  वसुधैव कुटुम्बकम्  ✦",
                    style = TextStyle(
                        fontFamily = TiroDevanagariSanskritFamily,
                        fontSize = 13.2.sp,
                        lineHeight = 16.4.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.35.sp,
                        color = Color(0xFFF8D988),
                        shadow = mottoDropShadow
                    ),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                // Line 2 (Upper Line): Royal Family Heritage Tagline in Hind Vadodara Medium 10.5sp (#EFE2C6)
                Text(
                    text = if (isGu) {
                        "✦ એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો ✦"
                    } else {
                        "✦ One Family – One Identity – One Digital Heritage ✦"
                    },
                    style = TextStyle(
                        fontFamily = HindVadodaraFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.15.sp,
                        color = Color(0xFFEFE2C6),
                        shadow = secondaryDropShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_banner_heritage_tagline")
                )
                Spacer(Modifier.height(2.dp))
                // Line 3 (Bottom Line): Dynamic Gujarati Date & Vikram Samvat Tithi in Noto Serif Gujarati SemiBold 11.5sp (#FFFFFF)
                Text(
                    text = if (isGu) todayPanchangPair.first else todayPanchangPair.second,
                    style = TextStyle(
                        fontFamily = heroBannerSerifFontFamily(isGu),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        fontFeatureSettings = "tnum",
                        color = Color(0xFFFFFFFF),
                        shadow = secondaryDropShadow
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_banner_panchang_tithi")
                )
            }
        }
    }
}

/**
 * Formats a full personal name into a clean short greeting name (First Name + Surname only),
 * omitting middle/father's names and leading honorifics.
 * Examples:
 * - "નવીનભાઈ કાનાભાઈ ચૌધરી" -> "નવીનભાઈ ચૌધરી"
 * - "Navin Kanabhai Chaudhari" -> "Navin Chaudhari"
 * - "Navin Chaudhari" -> "Navin Chaudhari"
 */
internal fun formatShortGreetingName(rawName: String): String {
    val honorifics = setOf(
        "શ્રી", "શ્રીમતી", "સ્વ", "ડૉ", "ડો",
        "mr", "mrs", "ms", "dr", "shri", "smt", "late"
    )
    var tokens = rawName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return ""
    if (tokens.size >= 3 && tokens.first().trimEnd('.').lowercase(Locale.ROOT) in honorifics) {
        tokens = tokens.drop(1)
    }
    val shortTokens = if (tokens.size >= 3) {
        listOf(tokens.first(), tokens.last())
    } else {
        tokens
    }
    return shortTokens.joinToString(" ") { word ->
        word.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }
}

@Composable
internal fun MottoFiligreeFlourish(
    mirrored: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        val goldBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFDAB45A).copy(alpha = 0.80f),
                Color(0xFFF6E2A6),
                Color(0xFFFFF1C7)
            ),
            startX = 0f,
            endX = w
        )
        val shadowColor = Color.Black.copy(alpha = 0.55f)
        val primaryStroke = Stroke(
            width = 1.35.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val fineStroke = Stroke(
            width = 1.0.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val mainScroll = Path().apply {
            moveTo(w * 0.04f, cy)
            cubicTo(
                w * 0.18f, cy,
                w * 0.28f, h * 0.24f,
                w * 0.44f, cy
            )
            cubicTo(
                w * 0.58f, h * 0.72f,
                w * 0.70f, h * 0.36f,
                w * 0.84f, cy
            )
        }

        val upperTendril = Path().apply {
            moveTo(w * 0.40f, cy - h * 0.04f)
            cubicTo(
                w * 0.50f, h * 0.14f,
                w * 0.68f, h * 0.10f,
                w * 0.74f, h * 0.28f
            )
            cubicTo(
                w * 0.77f, h * 0.36f,
                w * 0.68f, h * 0.38f,
                w * 0.65f, h * 0.30f
            )
        }

        val lowerTendril = Path().apply {
            moveTo(w * 0.26f, cy + h * 0.04f)
            cubicTo(
                w * 0.36f, h * 0.84f,
                w * 0.54f, h * 0.88f,
                w * 0.60f, h * 0.72f
            )
            cubicTo(
                w * 0.63f, h * 0.64f,
                w * 0.54f, h * 0.62f,
                w * 0.51f, h * 0.70f
            )
        }

        val innerDiamond = Path().apply {
            val dx = w * 0.92f
            val rx = 3.2.dp.toPx()
            val ry = 2.6.dp.toPx()
            moveTo(dx, cy - ry)
            lineTo(dx + rx, cy)
            lineTo(dx, cy + ry)
            lineTo(dx - rx, cy)
            close()
        }

        val drawOrnament: (Boolean) -> Unit = { isShadow ->
            val yOffset = if (isShadow) 1.5.dp.toPx() else 0f
            withTransform({
                if (mirrored) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(w * 0.5f, cy))
                }
                if (yOffset != 0f) {
                    translate(top = yOffset)
                }
            }) {
                if (isShadow) {
                    drawPath(path = mainScroll, color = shadowColor, style = primaryStroke)
                    drawPath(path = upperTendril, color = shadowColor, style = fineStroke)
                    drawPath(path = lowerTendril, color = shadowColor, style = fineStroke)
                    drawPath(path = innerDiamond, color = shadowColor)
                    drawCircle(
                        color = shadowColor,
                        radius = 1.25.dp.toPx(),
                        center = Offset(w * 0.14f, cy)
                    )
                } else {
                    drawPath(path = mainScroll, brush = goldBrush, style = primaryStroke)
                    drawPath(path = upperTendril, brush = goldBrush, style = fineStroke)
                    drawPath(path = lowerTendril, brush = goldBrush, style = fineStroke)
                    drawPath(path = innerDiamond, color = Color(0xFFF6E2A6))
                    drawCircle(
                        color = Color(0xFFF6E2A6),
                        radius = 1.25.dp.toPx(),
                        center = Offset(w * 0.14f, cy)
                    )
                }
            }
        }

        drawOrnament(true)
        drawOrnament(false)
    }
}
