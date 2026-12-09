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

private val DiwaliLightColorScheme = BaglaLightColorScheme.copy(
    primary = DiwaliAmber,
    primaryContainer = WarmGoldContainer,
    onPrimaryContainer = OnWarmGoldContainer,
    secondary = RoyalMaroon,
    secondaryContainer = SoftMaroonContainer,
    onSecondaryContainer = OnSoftMaroonContainer
)

private val DiwaliDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = BrightGold,
    onPrimary = Color(0xFF3B2400),
    primaryContainer = DiwaliDeepGold,
    onPrimaryContainer = WarmGoldContainer
)

private val NavratriLightColorScheme = BaglaLightColorScheme.copy(
    primary = NavratriSaffron,
    primaryContainer = Color(0xFFFFDBD2),
    onPrimaryContainer = Color(0xFF3D0A00),
    secondary = SaffronGold
)

private val NavratriDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = Color(0xFFFFB5A0),
    onPrimary = Color(0xFF561200),
    primaryContainer = NavratriDeepCrimson,
    onPrimaryContainer = Color(0xFFFFDBD2)
)

private val UttarayanLightColorScheme = BaglaLightColorScheme.copy(
    primary = UttarayanTeal,
    primaryContainer = HeritageTealContainer,
    onPrimaryContainer = Color(0xFF00201D),
    secondary = SaffronGold
)

private val UttarayanDarkColorScheme = BaglaDarkColorScheme.copy(
    primary = Color(0xFF7FD9CE),
    onPrimary = Color(0xFF003731),
    primaryContainer = UttarayanDeepTeal,
    onPrimaryContainer = HeritageTealContainer
)

@Composable
fun BaglaParivarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    festivalTheme: FestivalTheme = FestivalTheme.CLASSIC,
    content: @Composable () -> Unit
) {
    val colorScheme = when (festivalTheme) {
        FestivalTheme.CLASSIC -> if (darkTheme) BaglaDarkColorScheme else BaglaLightColorScheme
        FestivalTheme.DIWALI -> if (darkTheme) DiwaliDarkColorScheme else DiwaliLightColorScheme
        FestivalTheme.NAVRATRI -> if (darkTheme) NavratriDarkColorScheme else NavratriLightColorScheme
        FestivalTheme.UTTARAYAN -> if (darkTheme) UttarayanDarkColorScheme else UttarayanLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
