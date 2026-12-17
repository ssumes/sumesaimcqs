package com.syllabusquiz.app.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        lerp(bg, Color.White, 0.03f),
                        bg,
                        lerp(bg, Color.Black, 0.10f)
                    )
                )
            )
    ) {
        content()
    }
}

private fun Modifier.neumorphicShadow(
    cornerRadius: Dp,
    highlightColor: Color,
    shadowColor: Color,
    shadowOffset: Dp = 5.dp,
    blurRadius: Dp = 10.dp,
    debossed: Boolean = false
): Modifier = if (debossed) {
    this
} else {
    this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = shadowOffset.toPx()
        val blurPx = blurRadius.toPx()

        drawIntoCanvas { canvas ->
            val lightPaint = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = highlightColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
            }
            val darkPaint = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = shadowColor.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
            }

            // Top-left soft light extrusion
            canvas.drawRoundRect(
                left = -offsetPx,
                top = -offsetPx,
                right = size.width - offsetPx,
                bottom = size.height - offsetPx,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = lightPaint
            )

            // Bottom-right soft depth shadow
            canvas.drawRoundRect(
                left = offsetPx,
                top = offsetPx,
                right = size.width + offsetPx,
                bottom = size.height + offsetPx,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = darkPaint
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = Color.Unspecified,
    containerColor: Color = Color.Unspecified,
    contentPadding: Dp = 18.dp,
    debossed: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bg = MaterialTheme.colorScheme.background
    val surf = MaterialTheme.colorScheme.surface
    val highlightColor = lerp(surf, Color.White, 0.16f)
    val shadowColor = lerp(bg, Color.Black, 0.65f)

    val resolvedBase = if (containerColor != Color.Unspecified) {
        containerColor.compositeOver(surf)
    } else {
        surf
    }

    val surfaceBrush = if (debossed) {
        Brush.linearGradient(
            colors = listOf(
                lerp(resolvedBase, Color.Black, 0.24f),
                lerp(resolvedBase, Color.Black, 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                lerp(resolvedBase, Color.White, 0.06f),
                lerp(resolvedBase, Color.Black, 0.10f)
            )
        )
    }

    val resolvedBorder = when {
        borderColor != Color.Unspecified -> BorderStroke(1.25.dp, borderColor)
        debossed -> BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    shadowColor.copy(alpha = 0.85f),
                    resolvedBase,
                    highlightColor.copy(alpha = 0.75f)
                )
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    highlightColor.copy(alpha = 0.75f),
                    Color.Transparent,
                    shadowColor.copy(alpha = 0.55f)
                )
            )
        )
    }

    Surface(
        modifier = modifier.neumorphicShadow(
            cornerRadius = cornerRadius,
            highlightColor = highlightColor.copy(alpha = 0.65f),
            shadowColor = shadowColor.copy(alpha = 0.88f),
            debossed = debossed
        ),
        shape = shape,
        color = resolvedBase,
        border = resolvedBorder,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(surfaceBrush),
            propagateMinConstraints = true
        ) {
            Column(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}
