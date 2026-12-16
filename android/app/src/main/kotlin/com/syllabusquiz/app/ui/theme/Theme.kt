package com.syllabusquiz.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig

private val GlassDarkColors = darkColorScheme(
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

private val CompactTypography = Typography(
    headlineSmall = TextStyle(fontSize = 18.sp, lineHeight = 24.sp),
    titleLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    titleSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    bodyLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodyMedium = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    bodySmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
    labelLarge = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp),
    labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 13.sp)
)

private fun parseHexOrDefault(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun SumesaiTheme(
    themeKey: Any = Unit,
    content: @Composable () -> Unit
) {
    val colors = remember(themeKey) {
        val rc = try { FirebaseRemoteConfig.getInstance() } catch (_: Exception) { null }
        val p = parseHexOrDefault(rc?.getString("theme_primary_hex").orEmpty(), Color(0xFF7C8CFF))
        val s = parseHexOrDefault(rc?.getString("theme_secondary_hex").orEmpty(), Color(0xFF2DD4BF))
        val bg = parseHexOrDefault(rc?.getString("theme_bg_hex").orEmpty(), Color(0xFF090D1A))
        val surf = parseHexOrDefault(rc?.getString("theme_surface_hex").orEmpty(), Color(0xFF12182B))
        GlassDarkColors.copy(primary = p, secondary = s, background = bg, surface = surf)
    }
    MaterialTheme(
        colorScheme = colors,
        typography = CompactTypography,
        content = content
    )
}
