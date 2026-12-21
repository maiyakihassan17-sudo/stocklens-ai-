package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StockLensColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = PureWhite,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = InkPrimary,
    onSecondary = PureWhite,
    secondaryContainer = SegmentedTrack,
    onSecondaryContainer = InkPrimary,
    tertiary = EmeraldVerified,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    error = CrimsonAlert,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
    background = FieldCanvas,
    onBackground = InkPrimary,
    surface = FieldCanvas,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceLow,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SegmentedTrack,
    surfaceContainerHigh = HairlineOutline,
    outline = ControlOutline,
    outlineVariant = HairlineOutline
)

val StockLensShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun StockLensTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StockLensColorScheme,
        typography = StockLensTypography,
        shapes = StockLensShapes,
        content = content
    )
}
