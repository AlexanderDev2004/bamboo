package com.bamboo.app.ui.theme

import androidx.compose.ui.graphics.Color

// Paper and bamboo
val BambooGreen = Color(0xFF2C5E3F)
val BambooDeep = Color(0xFF173F2B)
val BambooLight = Color(0xFFD3E8D7)
val BambooMist = Color(0xFFEAF2E4)
val BambooLeaf = Color(0xFF6F9C78)
val Paper = Color(0xFFFBF8F0)
val PaperWarm = Color(0xFFF5F1E6)
val Ink = Color(0xFF1A1C19)
val InkSoft = Color(0xFF4B5048)
val Clay = Color(0xFF8B4A2F)
val ClayLight = Color(0xFFFFDBCF)
val Brass = Color(0xFF7A6A42)

val LightColors = androidx.compose.material3.lightColorScheme(
    primary = BambooGreen,
    onPrimary = Color.White,
    primaryContainer = BambooLight,
    onPrimaryContainer = Color(0xFF0B2415),
    inversePrimary = Color(0xFF9CD3A8),
    secondary = Color(0xFF506353),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E8D4),
    onSecondaryContainer = Color(0xFF0E1F12),
    tertiary = Clay,
    onTertiary = Color.White,
    tertiaryContainer = ClayLight,
    onTertiaryContainer = Color(0xFF360F03),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE0E4DB),
    onSurfaceVariant = InkSoft,
    surfaceTint = BambooGreen,
    inverseSurface = Color(0xFF2F312C),
    inverseOnSurface = Color(0xFFF0F1EA),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF73796F),
    outlineVariant = Color(0xFFC3C9BF),
    scrim = Color.Black,
    surfaceDim = Color(0xFFDBDAD3),
    surfaceBright = Paper,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F2E9),
    surfaceContainer = Color(0xFFEFEDE4),
    surfaceContainerHigh = Color(0xFFE9E7DE),
    surfaceContainerHighest = Color(0xFFE3E1D8),
)

val DarkColors = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF9CD3A8),
    onPrimary = Color(0xFF00391D),
    primaryContainer = Color(0xFF154C2D),
    onPrimaryContainer = Color(0xFFD3E8D7),
    inversePrimary = BambooGreen,
    secondary = Color(0xFFB7CCB9),
    onSecondary = Color(0xFF233427),
    secondaryContainer = Color(0xFF374B3B),
    onSecondaryContainer = Color(0xFFD3E8D4),
    tertiary = Color(0xFFFFB59A),
    onTertiary = Color(0xFF53200B),
    tertiaryContainer = Color(0xFF6E2F18),
    onTertiaryContainer = ClayLight,
    background = Color(0xFF11140F),
    onBackground = Color(0xFFE2E3DC),
    surface = Color(0xFF11140F),
    onSurface = Color(0xFFE2E3DC),
    surfaceVariant = Color(0xFF43483F),
    onSurfaceVariant = Color(0xFFC3C9BF),
    surfaceTint = Color(0xFF9CD3A8),
    inverseSurface = Color(0xFFE2E3DC),
    inverseOnSurface = Color(0xFF2F312C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8D9389),
    outlineVariant = Color(0xFF43483F),
    scrim = Color.Black,
    surfaceDim = Color(0xFF11140F),
    surfaceBright = Color(0xFF373A34),
    surfaceContainerLowest = Color(0xFF0C0F0A),
    surfaceContainerLow = Color(0xFF191C16),
    surfaceContainer = Color(0xFF1D211A),
    surfaceContainerHigh = Color(0xFF282C24),
    surfaceContainerHighest = Color(0xFF32362E),
)
