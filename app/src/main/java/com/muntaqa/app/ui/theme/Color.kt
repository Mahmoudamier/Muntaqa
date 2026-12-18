package com.muntaqa.app.ui.theme

import androidx.compose.ui.graphics.Color

// Brand constants
val BrandInk = Color(0xFF0B0C10)
val BrandGold = Color(0xFFF6B843)
val BrandGoldDeep = Color(0xFFE09A18)

// The feed is always cinematic, independent of the app theme.
object FeedPalette {
    val Background = Color(0xFF050608)
    val Surface = Color(0xFF111318)
    val TextPrimary = Color(0xFFF9F5EC)
    val TextSecondary = Color(0xFFF9F5EC).copy(alpha = 0.78f)
    val Gold = Color(0xFFF6B843)
    val Glass = Color.Black.copy(alpha = 0.46f)
    val GlassBorder = Color.White.copy(alpha = 0.14f)
    val Track = Color.White.copy(alpha = 0.24f)
    val Scrim = Color.Black
}

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFFF6B843),
    onPrimary = Color(0xFF2B1B00),
    primaryContainer = Color(0xFF5C3E00),
    onPrimaryContainer = Color(0xFFFFDFA0),
    inversePrimary = Color(0xFF8B5A00),
    secondary = Color(0xFFD6C6AF),
    onSecondary = Color(0xFF3A2E1D),
    secondaryContainer = Color(0xFF3B3225),
    onSecondaryContainer = Color(0xFFF2E2CA),
    tertiary = Color(0xFFB7CBC1),
    onTertiary = Color(0xFF22352D),
    tertiaryContainer = Color(0xFF344B41),
    onTertiaryContainer = Color(0xFFD2EBDF),
    background = Color(0xFF0B0C10),
    onBackground = Color(0xFFF6F1E8),
    surface = Color(0xFF0E1015),
    onSurface = Color(0xFFF6F1E8),
    surfaceVariant = Color(0xFF1B1E26),
    onSurfaceVariant = Color(0xFFB8BCC8),
    surfaceTint = Color(0xFFF6B843),
    inverseSurface = Color(0xFFF3EFE6),
    inverseOnSurface = Color(0xFF1B1C20),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF4B505D),
    outlineVariant = Color(0xFF2A2F3A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A2F39),
    surfaceDim = Color(0xFF0B0C10),
    surfaceContainerLowest = Color(0xFF08090C),
    surfaceContainerLow = Color(0xFF12141A),
    surfaceContainer = Color(0xFF161920),
    surfaceContainerHigh = Color(0xFF1C2028),
    surfaceContainerHighest = Color(0xFF242933),
)

val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = Color(0xFF995A00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE2A6),
    onPrimaryContainer = Color(0xFF2E1A00),
    inversePrimary = Color(0xFFF6B843),
    secondary = Color(0xFF6F5B3E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E0C3),
    onSecondaryContainer = Color(0xFF261A08),
    tertiary = Color(0xFF3F6656),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1ECD9),
    onTertiaryContainer = Color(0xFF002117),
    background = Color(0xFFFBF8F2),
    onBackground = Color(0xFF1C1B17),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFECE4D8),
    onSurfaceVariant = Color(0xFF514A40),
    surfaceTint = Color(0xFF995A00),
    inverseSurface = Color(0xFF31302C),
    inverseOnSurface = Color(0xFFF4F0E8),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF857B6E),
    outlineVariant = Color(0xFFD6CCBD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFDF9),
    surfaceDim = Color(0xFFDCD6CB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F3EB),
    surfaceContainer = Color(0xFFF2ECE2),
    surfaceContainerHigh = Color(0xFFECE5DA),
    surfaceContainerHighest = Color(0xFFE5DED2),
)
