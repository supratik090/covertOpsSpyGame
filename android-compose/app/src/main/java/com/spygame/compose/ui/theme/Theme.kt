package com.spygame.compose.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgPrimary = Color(0xFF070D14)
val BgSurface = Color(0xFF0E1722)
val BgCard = Color(0xFF121E2B)
val CyanAccent = Color(0xFF38BDF8)
val GreenAccent = Color(0xFF22C55E)
val RedAccent = Color(0xFFEF4444)
val AmberAccent = Color(0xFFF59E0B)
val TextPrimary = Color(0xFFE2E8F0)
val TextMuted = Color(0xFF94A3B8)
val BorderSubtle = Color(0xFF1E3246)

private val DarkColors = darkColorScheme(
    primary = CyanAccent,
    secondary = GreenAccent,
    tertiary = AmberAccent,
    error = RedAccent,
    background = BgPrimary,
    surface = BgSurface,
    surfaceVariant = BgCard,
    onPrimary = BgPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    outline = BorderSubtle
)

@Composable
fun ShadowProtocolTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
