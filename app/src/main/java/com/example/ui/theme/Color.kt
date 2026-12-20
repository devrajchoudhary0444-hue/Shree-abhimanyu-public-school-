package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Modern Bright & Vibrant School Palette: Light surfaces with Purple, Green, Yellow, and Red accents
val RoyalPurple = Color(0xFF6D28D9)
val DeepPlum = Color(0xFF3B0764)
val SoftLavender = Color(0xFFEDE9FE)
val PastelPurple = Color(0xFFF3E8FF)

val EmeraldGreen = Color(0xFF059669)
val MintSurface = Color(0xFFD1FAE5)
val PastelGreen = Color(0xFFECFDF5)

val SunnyYellow = Color(0xFFD97706)
val BrightYellow = Color(0xFFFACC15)
val ButterYellow = Color(0xFFFEF3C7)
val PastelYellow = Color(0xFFFEFCE8)

val CoralRed = Color(0xFFE11D48)
val RoseSurface = Color(0xFFFFE4E6)
val PastelRed = Color(0xFFFFF1F2)

// Semantic aliases retained for compatibility across screens
val RoyalBlue = RoyalPurple
val NavyBlue = Color(0xFF5B21B6)
val DeepNavySurface = PastelPurple
val PureWhite = Color(0xFFFFFFFF)
val SoftIceBackground = Color(0xFFFAF9FE)
val LightSkyBlue = SoftLavender
val SkyAccent = EmeraldGreen
val SkyBright = Color(0xFFA78BFA)
val GoldAccent = SunnyYellow
val GoldSoft = ButterYellow
val GoldBright = BrightYellow

val InkPrimary = Color(0xFF1E1B2E)
val InkSecondary = Color(0xFF5B5670)
val OutlineSubtle = Color(0xFFE5DFF3)

val EmeraldSuccess = EmeraldGreen
val EmeraldContainer = MintSurface
val AmberWarning = SunnyYellow
val AmberContainer = ButterYellow
val CrimsonError = Color(0xFFDC2626)
val CrimsonContainer = RoseSurface

data class AccentSwatch(
    val accent: Color,
    val container: Color,
    val darkInk: Color
)

val MultiColorSwatches = listOf(
    AccentSwatch(RoyalPurple, PastelPurple, Color(0xFF4C1D95)),
    AccentSwatch(EmeraldGreen, PastelGreen, Color(0xFF065F46)),
    AccentSwatch(SunnyYellow, PastelYellow, Color(0xFF92400E)),
    AccentSwatch(CoralRed, PastelRed, Color(0xFF9F1239))
)
