package com.cadence.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CadenceColors {
    val Canvas = Color(0xFF0D0F14)
    val SurfaceCard = Color(0xFF161922)
    val SurfaceElevated = Color(0xFF1E2230)
    val SurfaceNav = Color(0xFF12151E)
    val BorderSubtle = Color(0xFF282D3E)

    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF8E95A9)
    val TextMuted = Color(0xFF5D6478)

    val AccentIndigo = Color(0xFF7C8CFF)
    val AccentIndigoDim = Color(0x297C8CFF)

    val PriorityHigh = Color(0xFFF87171)
    val PriorityMedium = Color(0xFFFBBF24)
    val PriorityLow = Color(0xFF34D399)

    val CategoryPalette = listOf(
        0xFF7C8CFFL, // Indigo
        0xFF38BDF8L, // Sky Cyan
        0xFFFB7185L, // Soft Coral
        0xFF34D399L, // Sage Emerald
        0xFFFBBF24L, // Warm Amber
        0xFFC084FCL  // Lavender
    )
}

private val CadenceDarkColorScheme = darkColorScheme(
    primary = CadenceColors.AccentIndigo,
    onPrimary = Color(0xFF0B0E17),
    secondary = Color(0xFF38BDF8),
    background = CadenceColors.Canvas,
    onBackground = CadenceColors.TextPrimary,
    surface = CadenceColors.SurfaceCard,
    onSurface = CadenceColors.TextPrimary,
    surfaceVariant = CadenceColors.SurfaceElevated,
    onSurfaceVariant = CadenceColors.TextSecondary,
    outline = CadenceColors.BorderSubtle,
    error = CadenceColors.PriorityHigh
)

@Composable
fun CadenceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CadenceDarkColorScheme,
        content = content
    )
}
