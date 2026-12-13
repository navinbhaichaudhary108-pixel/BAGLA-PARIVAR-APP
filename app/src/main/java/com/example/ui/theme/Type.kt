package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Unified high-contrast botanical typography system for BAGLA PARIVAR & Navin AI:
 * - Headings & Center Greeting: "Noto Serif Gujarati" paired with "Merriweather".
 * - All UI Text, Buttons, Chat Messages & Navigation: "Hind Vadodara" paired with "Plus Jakarta Sans".
 */
@OptIn(ExperimentalTextApi::class)
val MerriweatherSerifFamily = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.merriweather, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.merriweather, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.merriweather, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.merriweather, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.merriweather, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

@OptIn(ExperimentalTextApi::class)
val NavinAiGujaratiSerifFamily = FontFamily(
    Font(R.font.noto_serif_gujarati, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.noto_serif_gujarati, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.noto_serif_gujarati, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.noto_serif_gujarati, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.noto_serif_gujarati, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.noto_serif_gujarati, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

// Hind Vadodara is a static single-weight TTF; registering at Normal allows Android to render
// crisp SemiBold (600), Bold (700), and ExtraBold (800) strokes across Gujarati & Latin text.
val HindVadodaraFamily = FontFamily(
    Font(R.font.hind_vadodara, FontWeight.Normal)
)

@OptIn(ExperimentalTextApi::class)
val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.plus_jakarta_sans, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

@OptIn(ExperimentalTextApi::class)
val NotoSansGujaratiFamily = FontFamily(
    Font(R.font.noto_sans_gujarati, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.noto_sans_gujarati, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.noto_sans_gujarati, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.noto_sans_gujarati, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.noto_sans_gujarati, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.noto_sans_gujarati, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

val TiroDevanagariSanskritFamily = FontFamily(
    Font(R.font.tiro_devanagari_sanskrit, FontWeight.Normal)
)

@OptIn(ExperimentalTextApi::class)
val NotoSerifDevanagariFamily = FontFamily(
    Font(R.font.noto_serif_devanagari, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.noto_serif_devanagari, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.noto_serif_devanagari, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.noto_serif_devanagari, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.noto_serif_devanagari, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

@OptIn(ExperimentalTextApi::class)
val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.inter, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.inter, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
)

// Backwards-compatible aliases used throughout the BAGLA PARIVAR app
val HeritageDisplayFamily: FontFamily = MerriweatherSerifFamily
val GujaratiSansFamily: FontFamily = NotoSansGujaratiFamily
val CleanSansFamily: FontFamily = InterFontFamily

// Editorial Navin AI typography pairs:
// - Major headings, titles & AI section headers: Noto Serif Gujarati
// - Body, lists, tables & UI labels: Noto Sans Gujarati paired with Inter (for English & numbers)
val NavinEditorialHeadingFamily: FontFamily = NavinAiGujaratiSerifFamily
val NavinEditorialGujaratiBodyFamily: FontFamily = NotoSansGujaratiFamily
val NavinEditorialLatinBodyFamily: FontFamily = InterFontFamily

fun navinEditorialUiFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

fun botanicalHeadingFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NavinAiGujaratiSerifFamily else MerriweatherSerifFamily

fun botanicalUiFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

fun homeHeritageFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else PlusJakartaSansFamily

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 44.sp
    ),
    displayMedium = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp
    ),
    displaySmall = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.8.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 21.5.sp
    ),
    bodySmall = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = HindVadodaraFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp
    )
)
