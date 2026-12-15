package com.cadence.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0A0D12)
val ChromeSurface = Color(0xFF11161F)
val CardSurface = Color(0xFF171D28)
val ElevatedSurface = Color(0xFF1F2736)
val BorderHairline = Color(0xFF263042)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextTertiary = Color(0xFF64748B)

val TealAccent = Color(0xFF2DD4BF)
val AmberAccent = Color(0xFFF59E0B)
val CoralAccent = Color(0xFFF43F5E)
val MintAccent = Color(0xFF34D399)
val SkyAccent = Color(0xFF38BDF8)

val TagSwatchPalette = listOf(
    0xFF2DD4BFL, // Teal
    0xFF38BDF8L, // Sky Blue
    0xFF34D399L, // Emerald
    0xFFF59E0BL, // Warm Amber
    0xFFF43F5EL, // Coral
    0xFFFB923CL, // Sunset Orange
    0xFFEC4899L, // Rose
    0xFF94A3B8L  // Cool Slate
)

private val CadenceColors = darkColorScheme(
    primary = TealAccent,
    onPrimary = Color(0xFF06201D),
    secondary = AmberAccent,
    onSecondary = Color(0xFF241600),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderHairline,
    error = CoralAccent,
    onError = Color.White
)

@Composable
fun CadenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CadenceColors, content = content)
}