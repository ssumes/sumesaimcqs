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

// UI Style #4: Skeuomorphism (realistic textures and shadows)
private val SkeuomorphicColors = darkColorScheme(
    primary = Color(0xFFE5A93C),
    onPrimary = Color(0xFF221604),
    primaryContainer = Color(0xFF4F3811),
    onPrimaryContainer = Color(0xFFFFECC4),
    secondary = Color(0xFF38C994),
    onSecondary = Color(0xFF04261B),
    secondaryContainer = Color(0xFF124234),
    onSecondaryContainer = Color(0xFFCFFAEA),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFF291402),
    background = Color(0xFF1A1614),
    surface = Color(0xFF28221E),
    surfaceVariant = Color(0xFF1E1916),
    onBackground = Color(0xFFFBF8F3),
    onSurface = Color(0xFFFBF8F3),
    onSurfaceVariant = Color(0xFFC8BEB4),
    outline = Color(0x45FFEAD2),
    outlineVariant = Color(0x24FFEAD2),
    error = Color(0xFFF87171)
)

private val SkeuomorphicShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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
        val p = parseHexOrDefault(rc?.getString("theme_primary_hex").orEmpty(), Color(0xFFE5A93C))
        val s = parseHexOrDefault(rc?.getString("theme_secondary_hex").orEmpty(), Color(0xFF38C994))
        val bg = parseHexOrDefault(rc?.getString("theme_bg_hex").orEmpty(), Color(0xFF1A1614))
        val surf = parseHexOrDefault(rc?.getString("theme_surface_hex").orEmpty(), Color(0xFF28221E))
        SkeuomorphicColors.copy(primary = p, secondary = s, background = bg, surface = surf)
    }
    MaterialTheme(
        colorScheme = colors,
        shapes = SkeuomorphicShapes,
        typography = CompactTypography,
        content = content
    )
}
