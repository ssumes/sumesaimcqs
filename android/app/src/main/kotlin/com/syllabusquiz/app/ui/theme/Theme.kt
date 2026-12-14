package com.syllabusquiz.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Daily UI Style #1: Acrylic / Frosted / Transparent UI
private val ActiveThemeColors = darkColorScheme(
    primary = Color(0xFF7C8CFF),
    onPrimary = Color(0xFF0A0F24),
    primaryContainer = Color(0xFF283268),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF090D1A),
    surface = Color(0xFF12182B),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x22FFFFFF),
    error = Color(0xFFF87171)
)

@Composable
fun SumesaiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ActiveThemeColors,
        content = content
    )
}
