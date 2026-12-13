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
 * Clean, editorial-grade Notion-inspired typography system for BAGLA PARIVAR:
 * - Gujarati & English Display/Headings: "Noto Serif Gujarati" paired with "Lora" (Bold 700 / Semi-Bold 600).
 * - Sanskrit Banner Motto ("वसुधैव कुटुम्बकम्"): "Tiro Devanagari Sanskrit" (Bold 700).
 * - UI Cards, Buttons, Search Bar & Body Text: "Noto Sans Gujarati" paired with "Inter"
 *   (Semi-Bold 600 for titles, Regular 400 / Medium 500 for descriptions, 1.35x line-height, 0.2.sp tracking).
 * - Numbers & Bagla Parivar IDs: "Inter" with tabular numbers (`tnum`) & "JetBrains Mono".
 */
@OptIn(ExperimentalTextApi::class)
val LoraSerifFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.lora, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.lora, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.lora, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

@OptIn(ExperimentalTextApi::class)
val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.jetbrains_mono, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.jetbrains_mono, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.jetbrains_mono, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)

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

val HindVadodaraFamily = FontFamily(
    Font(R.font.hind_vadodara, FontWeight.Normal),
    Font(R.font.hind_vadodara, FontWeight.Medium)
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

// Static Regular TTF registered at Normal so Bold (700) synthesizes crisp Devanagari strokes cleanly.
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

// Semantic aliases used throughout the BAGLA PARIVAR app
val HeritageDisplayFamily: FontFamily = LoraSerifFamily
val GujaratiSansFamily: FontFamily = NotoSansGujaratiFamily
val CleanSansFamily: FontFamily = InterFontFamily

// Editorial typography pairs (Notion-inspired)
val NavinEditorialHeadingFamily: FontFamily = NavinAiGujaratiSerifFamily
val NavinEditorialGujaratiBodyFamily: FontFamily = NotoSansGujaratiFamily
val NavinEditorialLatinBodyFamily: FontFamily = InterFontFamily

fun notionHeadingFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NavinAiGujaratiSerifFamily else LoraSerifFamily

fun notionBodyFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

fun navinEditorialUiFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

fun botanicalHeadingFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NavinAiGujaratiSerifFamily else LoraSerifFamily

fun botanicalUiFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

fun homeHeritageFontFamily(isGu: Boolean): FontFamily =
    if (isGu) NotoSansGujaratiFamily else InterFontFamily

val Typography = Typography(
    // Display & Headline styles: Classic Notion Editorial Serif (Noto Serif Gujarati / Lora)
    displayLarge = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 45.sp,
        letterSpacing = (-0.2).sp
    ),
    displayMedium = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.1).sp
    ),
    displaySmall = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.5.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.1.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.1.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.5.sp,
        letterSpacing = 0.15.sp
    ),
    // Modal titles & section headers: Serif editorial presence
    titleLarge = TextStyle(
        fontFamily = NavinAiGujaratiSerifFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.5.sp,
        letterSpacing = 0.15.sp
    ),
    // UI Cards & interactive headings: Noto Sans Gujarati paired with Inter (SemiBold 600, 1.35x LH, 0.2sp tracking)
    titleMedium = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.2.sp
    ),
    titleSmall = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.2.sp
    ),
    // Body & Descriptions: Noto Sans Gujarati (Regular 400 / Medium 500, 1.35x line-height, 0.2sp tracking)
    bodyLarge = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    // Buttons, badges & tabular labels
    labelLarge = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = NotoSansGujaratiFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.2.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)
