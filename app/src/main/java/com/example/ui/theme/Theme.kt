package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RoyalDarkColorScheme = darkColorScheme(
    primary = GoldMid,
    onPrimary = TextDark,
    primaryContainer = RoyalSurfaceElevated,
    onPrimaryContainer = GoldBright,
    secondary = CardPurpleLight,
    onSecondary = TextWhite,
    secondaryContainer = RoyalBgCenter,
    onSecondaryContainer = TextWhite,
    tertiary = LudoGreen,
    onTertiary = TextWhite,
    background = RoyalBgEdge,
    onBackground = TextWhite,
    surface = RoyalBgMid,
    onSurface = TextWhite,
    surfaceVariant = RoyalSurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = RoyalBorderLight,
    error = LudoRed,
    onError = TextWhite
)

@Composable
fun LudoRoyalTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalDarkColorScheme,
        typography = Typography,
        content = content
    )
}
