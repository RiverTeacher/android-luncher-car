package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DriveDeckDarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = CarbonObsidian,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = SilverPrimary,
    secondary = CyanAccent,
    onSecondary = CarbonObsidian,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = SilverPrimary,
    tertiary = AmberSignal,
    onTertiary = CarbonObsidian,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = SilverPrimary,
    error = CoralAlert,
    onError = PureWhite,
    errorContainer = CoralContainer,
    onErrorContainer = SilverPrimary,
    background = CarbonObsidian,
    onBackground = SilverPrimary,
    surface = CarbonDeep,
    onSurface = SilverPrimary,
    surfaceVariant = GlassElevated,
    onSurfaceVariant = SilverSecondary,
    surfaceContainerLowest = CarbonObsidian,
    surfaceContainerLow = CarbonDeep,
    surfaceContainer = GlassFillBottom,
    surfaceContainerHigh = GlassElevated,
    surfaceContainerHighest = GlassPillFill,
    outline = GlassSpecularEdge,
    outlineVariant = GlassBorderMid
)

val DriveDeckShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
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
