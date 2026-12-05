package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexColorScheme = darkColorScheme(
    primary = RacingCrimson,
    onPrimary = TextPrimary,
    primaryContainer = RacingCrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = SolarAmber,
    onSecondary = CarbonVoid,
    tertiary = TelemetryCyan,
    onTertiary = CarbonVoid,
    background = CarbonVoid,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary,
    outline = CarbonBorder,
)

private val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun ApexDriveTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ApexColorScheme,
        typography = AppTypography,
        shapes = ApexShapes,
        content = content,
    )
}
