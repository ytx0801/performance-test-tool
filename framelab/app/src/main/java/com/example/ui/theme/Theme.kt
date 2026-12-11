package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FrameLabDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = CarbonVoid,
    primaryContainer = CyanMuted,
    onPrimaryContainer = CyanElectric,
    secondary = VoltEmerald,
    onSecondary = CarbonVoid,
    secondaryContainer = VoltMuted,
    onSecondaryContainer = VoltEmerald,
    tertiary = SolarAmber,
    onTertiary = CarbonVoid,
    tertiaryContainer = SolarMuted,
    onTertiaryContainer = SolarAmber,
    error = CrimsonPulse,
    onError = Color.White,
    errorContainer = CrimsonMuted,
    onErrorContainer = CrimsonPulse,
    background = CarbonVoid,
    onBackground = TextPrimaryDark,
    surface = CarbonSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = CarbonSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = CarbonVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurfaceElevated,
    surfaceContainerHigh = CarbonSurfaceBright,
    outline = CarbonBorder,
    outlineVariant = Color(0xFF1E293B),
)

private val FrameLabLightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7FF),
    onPrimaryContainer = Color(0xFF003642),
    secondary = EmeraldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = SolarAmber,
    onTertiary = Color.Black,
    error = CrimsonPulse,
    onError = Color.White,
    background = LabLightBg,
    onBackground = TextPrimaryLight,
    surface = LabLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LabLightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LabLightBorder,
)

val FrameLabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FrameLabTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FrameLabDarkColorScheme else FrameLabLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FrameLabTypography,
        shapes = FrameLabShapes,
        content = content,
    )
}
