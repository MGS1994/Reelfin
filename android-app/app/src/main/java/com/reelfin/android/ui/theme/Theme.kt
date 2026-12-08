package com.reelfin.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF070709)
val CarbonSurface = Color(0xFF111216)
val CarbonElevated = Color(0xFF181A22)
val CinemaAmber = Color(0xFFE5A93C)
val TextPrimary = Color(0xFFF4F4F6)
val TextSecondary = Color(0xFF9498A8)

private val ReelFinDarkScheme = darkColorScheme(
    primary = CinemaAmber,
    onPrimary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = TextSecondary
)

@Composable
fun ReelFinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReelFinDarkScheme,
        content = content
    )
}
