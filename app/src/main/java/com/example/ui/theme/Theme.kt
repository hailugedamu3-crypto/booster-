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

private val BoostoraDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = SoftLavender,
    secondary = CyanPulse,
    onSecondary = ObsidianNavy,
    secondaryContainer = Color(0xFF123654),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = ElectricBlue,
    onTertiary = Color.White,
    background = ObsidianNavy,
    onBackground = Color(0xFFF8FAFC),
    surface = DeepNavySurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = ElevatedNavyCard,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = ElevatedNavyCard,
    surfaceContainerHigh = HighestNavyCard,
    outline = SubtleDarkOutline,
    outlineVariant = Color(0xFF1D2A4A),
    error = CoralError,
    onError = Color.White,
)

private val BoostoraLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    background = LightCloudBackground,
    onBackground = DeepInk,
    surface = LightSurface,
    onSurface = DeepInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedInk,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = SubtleLightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
)

val BoostoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BoostoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BoostoraDarkColorScheme else BoostoraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BoostoraTypography,
        shapes = BoostoraShapes,
        content = content,
    )
}
