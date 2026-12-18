package com.syllabusquiz.app.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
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
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(bg, primary, 0.08f),
                        bg,
                        lerp(bg, Color.Black, 0.14f)
                    )
                )
            )
    ) {
        // Soft playful clay-like ambient bubbles in background
        Box(
            modifier = Modifier
                .offset(x = (-60).dp, y = (-30).dp)
                .size(220.dp)
                .blur(75.dp)
                .background(
                    color = primary.copy(alpha = 0.16f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 70.dp, y = 40.dp)
                .size(240.dp)
                .blur(85.dp)
                .background(
                    color = secondary.copy(alpha = 0.12f),
                    shape = CircleShape
                )
        )
        content()
    }
}

private fun Modifier.clayShadow(
    cornerRadius: Dp,
    shadowColor: Color,
    offsetX: Dp,
    offsetY: Dp,
    blurRadius: Dp
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    val blurPx = blurRadius.toPx()

    drawIntoCanvas { canvas ->
        val shadowPaint = Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                color = shadowColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
        canvas.drawRoundRect(
            left = dx,
            top = dy,
            right = size.width + dx,
            bottom = size.height + dy,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = shadowPaint
        )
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
    // Chunkier, puffier corners characteristic of Claymorphism
    val clayRadius = (cornerRadius + 6.dp).coerceAtLeast(22.dp)
    val shape = RoundedCornerShape(clayRadius)
    val bg = MaterialTheme.colorScheme.background
    val surf = MaterialTheme.colorScheme.surface

    val resolvedBase = if (containerColor != Color.Unspecified) {
        containerColor.compositeOver(surf)
    } else {
        surf
    }

    val outerShadow = lerp(bg, Color.Black, 0.78f).copy(alpha = if (debossed) 0.45f else 0.72f)
    val innerHighlight = lerp(resolvedBase, Color.White, if (debossed) 0.08f else 0.20f)
    val innerShade = lerp(resolvedBase, Color.Black, if (debossed) 0.26f else 0.34f)

    // Puffy 3D clay pillow gradient (bright top-left dome -> rich clay body -> shaded bottom-right)
    val clayBodyBrush = Brush.linearGradient(
        colors = if (debossed) {
            listOf(
                lerp(resolvedBase, Color.Black, 0.16f),
                resolvedBase,
                innerHighlight
            )
        } else {
            listOf(
                innerHighlight,
                resolvedBase,
                innerShade
            )
        }
    )

    val clayBorder = if (borderColor != Color.Unspecified) {
        BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    borderColor,
                    borderColor.copy(alpha = 0.70f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (debossed) 0.10f else 0.28f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Black.copy(alpha = 0.26f)
                )
            )
        )
    }

    Surface(
        modifier = modifier.clayShadow(
            cornerRadius = clayRadius,
            shadowColor = outerShadow,
            offsetX = if (debossed) 2.dp else 6.dp,
            offsetY = if (debossed) 3.dp else 9.dp,
            blurRadius = if (debossed) 6.dp else 14.dp
        ),
        shape = shape,
        color = resolvedBase,
        border = clayBorder,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(clayBodyBrush),
            propagateMinConstraints = true
        ) {
            Column(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}
