package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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

@Composable
fun BaglaParivarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BaglaDarkColorScheme else BaglaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
