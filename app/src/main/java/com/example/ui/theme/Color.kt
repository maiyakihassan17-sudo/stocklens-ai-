package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Apple HIG-inspired StockLens Daylight Palette
val CobaltPrimary = Color(0xFF0071E3)
val CobaltContainer = Color(0xFFEBF4FF)
val OnCobaltContainer = Color(0xFF00458F)

val FieldCanvas = Color(0xFFF5F5F7)          // Cool System Gray canvas
val PureWhite = Color(0xFFFFFFFF)            // Crisp card surface
val SurfaceLow = Color(0xFFF9F9FB)           // Subtle recessed surface
val SegmentedTrack = Color(0xFFEFEFF4)       // Segmented control background
val HairlineOutline = Color(0xFFE5E5EA)      // 1dp hairline border & divider
val ControlOutline = Color(0xFFC7C7CC)       // Grab handles & secondary outlines

val InkPrimary = Color(0xFF1D1D1F)           // Near-Black Ink
val InkSecondary = Color(0xFF6E6E73)         // Secondary Slate
val InkMuted = Color(0xFF8E8E93)

val EmeraldVerified = Color(0xFF16A34A)      // Verified match / saved locally
val EmeraldContainer = Color(0xFFDCFCE7)
val OnEmeraldContainer = Color(0xFF14532D)

val WarningGold = Color(0xFFD97706)          // Low stock / aging / price alert
val WarningContainer = Color(0xFFFEF3C7)
val OnWarningContainer = Color(0xFF78350F)

val CrimsonAlert = Color(0xFFDC2626)         // Shrinkage variance / danger
val CrimsonContainer = Color(0xFFFEE2E2)
val OnCrimsonContainer = Color(0xFF7F1D1D)

// Semantic aliases preserving backward compatibility across secondary sheets
val DeepSlateNavy = InkPrimary
val SlateNavyLight = Color(0xFF2C2C2E)
val SlateNavySurface = Color(0xFF3A3A3C)
val CrispOffWhite = FieldCanvas
val SubtleBorder = HairlineOutline
val SafetyAmber = CobaltPrimary
val SafetyAmberContainer = CobaltContainer
val OnSafetyAmberContainer = OnCobaltContainer
