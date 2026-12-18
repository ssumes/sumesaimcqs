package com.syllabusquiz.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig

// UI Style #3: Claymorphism (chunky, soft 3D clay-like shapes, playful and tactile)
private val ClaymorphicColors = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1A1038),
    primaryContainer = Color(0xFF3D2E73),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF042B1E),
    secondaryContainer = Color(0xFF154D3D),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFDBA74),
    onTertiary = Color(0xFF381E05),
    background = Color(0xFF17132B),
    surface = Color(0xFF28214A),
    surfaceVariant = Color(0xFF322A5B),
    onBackground = Color(0xFFFAF7FF),
    onSurface = Color(0xFFFAF7FF),
    onSurfaceVariant = Color(0xFFC4BBE0),
    outline = Color(0x45FFFFFF),
    outlineVariant = Color(0x28FFFFFF),
    error = Color(0xFFFB7185)
)

private val ClayShapes = Shapes(
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp)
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
        val p = parseHexOrDefault(rc?.getString("theme_primary_hex").orEmpty(), Color(0xFFA78BFA))
        val s = parseHexOrDefault(rc?.getString("theme_secondary_hex").orEmpty(), Color(0xFF34D399))
        val bg = parseHexOrDefault(rc?.getString("theme_bg_hex").orEmpty(), Color(0xFF17132B))
        val surf = parseHexOrDefault(rc?.getString("theme_surface_hex").orEmpty(), Color(0xFF28214A))
        ClaymorphicColors.copy(primary = p, secondary = s, background = bg, surface = surf)
    }
    MaterialTheme(
        colorScheme = colors,
        shapes = ClayShapes,
        typography = CompactTypography,
        content = content
    )
}
