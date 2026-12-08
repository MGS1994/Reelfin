package com.reelfin.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF06070A)
val CarbonSurface = Color(0xFF101218)
val CarbonElevated = Color(0xFF171A23)
val GlassSurface = Color(0xEB12141C)
val HairlineBorder = Color(0x1AFFFFFF)
val CinemaAmber = Color(0xFFE5A93C)
val CinemaAmberBright = Color(0xFFF3BF5C)
val TextPrimary = Color(0xFFF5F6FA)
val TextSecondary = Color(0xFF969BAD)
val TextMuted = Color(0xFF666B7E)

private val ReelFinDarkScheme = darkColorScheme(
    primary = CinemaAmber,
    onPrimary = ObsidianBg,
    secondary = CinemaAmberBright,
    onSecondary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder
)

private val ReelFinTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun ReelFinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReelFinDarkScheme,
        typography = ReelFinTypography,
        content = content
    )
}
