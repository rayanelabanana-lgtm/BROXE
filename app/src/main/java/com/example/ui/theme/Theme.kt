package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BroxeLightColors = lightColorScheme(
    primary = BroxeObsidian,
    onPrimary = BroxeAlabaster,
    primaryContainer = BroxeStone,
    onPrimaryContainer = BroxeObsidian,
    secondary = BroxeVermilion,
    onSecondary = Color.White,
    secondaryContainer = BroxeVermilionSoft,
    onSecondaryContainer = BroxeVermilion,
    tertiary = BroxeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = BroxeEmeraldSoft,
    onTertiaryContainer = BroxeEmerald,
    background = BroxeAlabaster,
    onBackground = BroxeObsidian,
    surface = BroxePaper,
    onSurface = BroxeObsidian,
    surfaceVariant = BroxeStone,
    onSurfaceVariant = BroxeGraphite,
    outline = BroxeSandBorder,
    outlineVariant = Color(0xFFE7E2DA),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val BroxeDarkColors = darkColorScheme(
    primary = BroxeDarkOnSurface,
    onPrimary = BroxeObsidian,
    primaryContainer = BroxeDarkElevated,
    onPrimaryContainer = BroxeDarkOnSurface,
    secondary = BroxeVermilion,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3E1912),
    onSecondaryContainer = Color(0xFFFFB4A3),
    tertiary = Color(0xFF3BC18D),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = Color(0xFF103628),
    onTertiaryContainer = Color(0xFF9DF2CA),
    background = BroxeDarkBg,
    onBackground = BroxeDarkOnSurface,
    surface = BroxeDarkSurface,
    onSurface = BroxeDarkOnSurface,
    surfaceVariant = BroxeDarkElevated,
    onSurfaceVariant = BroxeDarkMuted,
    outline = BroxeDarkOutline,
    outlineVariant = Color(0xFF26262F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val BroxeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BroxeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BroxeDarkColors else BroxeLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BroxeTypography,
        shapes = BroxeShapes,
        content = content
    )
}
