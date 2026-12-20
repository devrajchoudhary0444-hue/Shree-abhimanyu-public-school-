package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SchoolLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = PureWhite,
    primaryContainer = SoftLavender,
    onPrimaryContainer = DeepPlum,
    secondary = EmeraldGreen,
    onSecondary = PureWhite,
    secondaryContainer = MintSurface,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = SunnyYellow,
    onTertiary = PureWhite,
    tertiaryContainer = ButterYellow,
    onTertiaryContainer = Color(0xFF78350F),
    background = SoftIceBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFF3F0FA),
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFFEAE4F7),
    error = CoralRed,
    onError = PureWhite,
    errorContainer = RoseSurface,
    onErrorContainer = Color(0xFF881337)
)

private val SchoolDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = DeepPlum,
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = SoftLavender,
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF064E3B),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = MintSurface,
    tertiary = BrightYellow,
    onTertiary = Color(0xFF451A03),
    background = Color(0xFF151221),
    onBackground = Color(0xFFF8F7FC),
    surface = Color(0xFF1D192B),
    onSurface = Color(0xFFF8F7FC),
    surfaceVariant = Color(0xFF28223A),
    onSurfaceVariant = Color(0xFFD6D1E6),
    outline = Color(0xFF463E62),
    outlineVariant = Color(0xFF332C4A),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = RoseSurface
)

val SchoolShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SchoolTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SchoolDarkColorScheme else SchoolLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SchoolTypography,
        shapes = SchoolShapes,
        content = content
    )
}
