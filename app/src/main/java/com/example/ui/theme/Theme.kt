package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.FestivalTheme

private val BaglaDarkColorScheme = darkColorScheme(
    primary = DarkRosePrimary,
    onPrimary = Color(0xFF4B0714),
    primaryContainer = RoyalMaroon,
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = DarkGoldAccent,
    onSecondary = Color(0xFF3A2700),
    secondaryContainer = Color(0xFF5A3E00),
    onSecondaryContainer = WarmGoldContainer,
    tertiary = Color(0xFF8BD4C9),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = HeritageTeal,
    onTertiaryContainer = HeritageTealContainer,
    background = DarkHeritageBackground,
    onBackground = DarkTextPrimary,
    surface = DarkHeritageSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkHeritageSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF6B5357)
)

private val BaglaLightColorScheme = lightColorScheme(
    primary = RoyalMaroon,
    onPrimary = Color.White,
    primaryContainer = SoftMaroonContainer,
    onPrimaryContainer = OnSoftMaroonContainer,
    secondary = SaffronGold,
    onSecondary = Color.White,
    secondaryContainer = WarmGoldContainer,
    onSecondaryContainer = OnWarmGoldContainer,
    tertiary = HeritageTeal,
    onTertiary = Color.White,
    tertiaryContainer = HeritageTealContainer,
    onTertiaryContainer = Color(0xFF093630),
    background = WarmIvoryBackground,
    onBackground = DeepInk,
    surface = SandstoneSurface,
    onSurface = DeepInk,
    surfaceVariant = SandstoneSurfaceHigh,
    onSurfaceVariant = MutedInk,
    outline = WarmOutline
)

// 2. કૃષ્ણ થીમ — Royal Golden & Peacock/Divine Palette
private val DiwaliLightColorScheme = BaglaLightColorScheme.copy(
    primary = DiwaliAmber,
    onPrimary = Color.White,
    primaryContainer = WarmGoldContainer,
    onPrimaryContainer = OnWarmGoldContainer,
    secondary = KrishnaPeacock,
    onSecondary = Color.White,
    secondaryContainer = KrishnaPeacockContainer,
    onSecondaryContainer = Color(0xFF062C38),
    tertiary = KrishnaPeacock,
    tertiaryContainer = KrishnaPeacockContainer,
    background = Color(0xFFFCF9F0),
    surface = Color(0xFFFFFDF7),
    surfaceVariant = Color(0xFFF6EDD6),
    outline = Color(0xFFD6C296)
)

private val DiwaliDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = BrightGold,
    onPrimary = Color(0xFF3B2400),
    primaryContainer = DiwaliDeepGold,
    onPrimaryContainer = WarmGoldContainer,
    secondary = KrishnaDarkPeacock,
    onSecondary = Color(0xFF003544),
    secondaryContainer = Color(0xFF0B4659),
    onSecondaryContainer = KrishnaPeacockContainer,
    background = Color(0xFF17130B),
    surface = Color(0xFF221C11),
    surfaceVariant = Color(0xFF302819),
    outline = Color(0xFF6B5B3E)
)

// 3. શિવ થીમ — Sacred Saffron/Rudraksha & Serene Palette
private val NavratriLightColorScheme = BaglaLightColorScheme.copy(
    primary = NavratriSaffron,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDD1),
    onPrimaryContainer = Color(0xFF3B1100),
    secondary = ShivSereneSlate,
    onSecondary = Color.White,
    secondaryContainer = ShivSereneContainer,
    onSecondaryContainer = Color(0xFF172636),
    tertiary = ShivSereneSlate,
    tertiaryContainer = ShivSereneContainer,
    background = Color(0xFFF8F5F3),
    surface = Color(0xFFFFFBF9),
    surfaceVariant = Color(0xFFEDE4DF),
    outline = Color(0xFFCBB9B0)
)

private val NavratriDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = Color(0xFFFFB599),
    onPrimary = Color(0xFF541800),
    primaryContainer = NavratriDeepCrimson,
    onPrimaryContainer = Color(0xFFFFDDD1),
    secondary = ShivDarkSlate,
    onSecondary = Color(0xFF17293B),
    secondaryContainer = Color(0xFF2B3E52),
    onSecondaryContainer = ShivSereneContainer,
    background = Color(0xFF151214),
    surface = Color(0xFF201B1E),
    surfaceVariant = Color(0xFF2E262B),
    outline = Color(0xFF695960)
)

// 4. પ્રકૃતિ થીમ — Natural Earthy Green & Sky/Organic Palette
private val UttarayanLightColorScheme = BaglaLightColorScheme.copy(
    primary = UttarayanTeal,
    onPrimary = Color.White,
    primaryContainer = PrakritiLeafContainer,
    onPrimaryContainer = Color(0xFF062916),
    secondary = PrakritiSkyAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2EEF5),
    onSecondaryContainer = Color(0xFF082E38),
    tertiary = PrakritiSkyAccent,
    background = PrakritiOrganicBg,
    surface = PrakritiOrganicSurface,
    surfaceVariant = Color(0xFFE3EFE5),
    outline = Color(0xFFB5CEBC)
)

private val UttarayanDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = PrakritiDarkLeaf,
    onPrimary = Color(0xFF00391D),
    primaryContainer = UttarayanDeepTeal,
    onPrimaryContainer = PrakritiLeafContainer,
    secondary = Color(0xFF83D2E5),
    onSecondary = Color(0xFF003642),
    secondaryContainer = Color(0xFF114B59),
    onSecondaryContainer = Color(0xFFD2EEF5),
    background = Color(0xFF0F1912),
    surface = Color(0xFF17241B),
    surfaceVariant = Color(0xFF223327),
    outline = Color(0xFF4B6653)
)

/**
 * Primary & secondary swatch colors displayed on the 2x2 Theme selector pills.
 */
fun themePreviewColors(theme: FestivalTheme): Pair<Color, Color> = when (theme) {
    FestivalTheme.CLASSIC -> RoyalMaroon to SaffronGold
    FestivalTheme.DIWALI -> DiwaliAmber to KrishnaPeacock
    FestivalTheme.NAVRATRI -> NavratriSaffron to ShivSereneSlate
    FestivalTheme.UTTARAYAN -> UttarayanTeal to PrakritiSkyAccent
}

fun baglaColorSchemeFor(
    festivalTheme: FestivalTheme,
    darkTheme: Boolean
) = when (festivalTheme) {
    FestivalTheme.CLASSIC -> if (darkTheme) BaglaDarkColorScheme else BaglaLightColorScheme
    FestivalTheme.DIWALI -> if (darkTheme) DiwaliDarkColorScheme else DiwaliLightColorScheme
    FestivalTheme.NAVRATRI -> if (darkTheme) NavratriDarkColorScheme else NavratriLightColorScheme
    FestivalTheme.UTTARAYAN -> if (darkTheme) UttarayanDarkColorScheme else UttarayanLightColorScheme
}

@Composable
fun BaglaParivarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    festivalTheme: FestivalTheme = FestivalTheme.CLASSIC,
    content: @Composable () -> Unit
) {
    val colorScheme = baglaColorSchemeFor(festivalTheme = festivalTheme, darkTheme = darkTheme)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
