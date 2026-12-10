package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DriveDeckDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = CockpitAmber,
    onSecondary = OnCockpitAmber,
    secondaryContainer = CockpitAmberContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalEmerald,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = TextPrimary,
    error = AlertCoral,
    onError = ObsidianCanvas,
    errorContainer = AlertCoralContainer,
    onErrorContainer = TextPrimary,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CockpitSurface,
    surfaceContainer = CockpitSurfaceElevated,
    surfaceContainerHigh = CockpitSurfaceBright,
    outline = CockpitOutline,
    outlineVariant = CockpitOutlineSubtle
)

val DriveDeckShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DriveDeckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DriveDeckDarkColorScheme,
        typography = DriveDeckTypography,
        shapes = DriveDeckShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    DriveDeckTheme(content = content)
}
