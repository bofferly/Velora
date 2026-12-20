package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VeloraDarkColorScheme = darkColorScheme(
    primary = VeloraGold,
    onPrimary = VeloraObsidian,
    primaryContainer = VeloraVioletDeep,
    onPrimaryContainer = VeloraTextPrimary,
    secondary = VeloraRose,
    onSecondary = VeloraObsidian,
    secondaryContainer = Color(0xFF3E1C3D),
    onSecondaryContainer = VeloraRoseSoft,
    tertiary = VeloraViolet,
    onTertiary = VeloraObsidian,
    tertiaryContainer = VeloraSurfaceBright,
    onTertiaryContainer = VeloraTextPrimary,
    background = VeloraObsidian,
    onBackground = VeloraTextPrimary,
    surface = VeloraMidnight,
    onSurface = VeloraTextPrimary,
    surfaceVariant = VeloraSurfaceHigh,
    onSurfaceVariant = VeloraTextSecondary,
    surfaceContainerLowest = VeloraObsidian,
    surfaceContainerLow = VeloraMidnight,
    surfaceContainer = VeloraSurface,
    surfaceContainerHigh = VeloraSurfaceHigh,
    surfaceContainerHighest = VeloraSurfaceBright,
    outline = VeloraGlassBorder,
    outlineVariant = Color(0x22FFFFFF),
    error = VeloraCrimson,
    onError = Color.White,
)

private val VeloraLightColorScheme = lightColorScheme(
    primary = PearlViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DCFC),
    onPrimaryContainer = Color(0xFF28125C),
    secondary = PearlRose,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCEB),
    onSecondaryContainer = Color(0xFF530B2E),
    tertiary = PearlGold,
    onTertiary = Color.White,
    background = PearlBackground,
    onBackground = PearlTextPrimary,
    surface = PearlSurface,
    onSurface = PearlTextPrimary,
    surfaceVariant = PearlSurfaceHigh,
    onSurfaceVariant = PearlTextSecondary,
    outline = Color(0x3318112B),
    outlineVariant = Color(0x1A18112B),
    error = Color(0xFFC8284B),
    onError = Color.White,
)

val VeloraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VeloraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VeloraDarkColorScheme else VeloraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VeloraTypography,
        shapes = VeloraShapes,
        content = content
    )
}
