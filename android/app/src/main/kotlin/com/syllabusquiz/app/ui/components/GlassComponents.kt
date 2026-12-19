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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val spotlight = lerp(bg, Color(0xFF4A3B31), 0.24f)
    val vignetteEdge = lerp(bg, Color.Black, 0.45f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        spotlight,
                        bg,
                        vignetteEdge
                    )
                )
            )
            .drawBehind {
                // Subtle leather/linen woven grain texture
                val step = 10.dp.toPx()
                val grainLight = Color(0xFFFFF3DC).copy(alpha = 0.025f)
                val grainDark = Color.Black.copy(alpha = 0.10f)
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = grainDark,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    drawLine(
                        color = grainLight,
                        start = Offset(0f, y + 1.5f),
                        end = Offset(size.width, y + 1.5f),
                        strokeWidth = 0.8f
                    )
                    y += step
                }
            }
    ) {
        content()
    }
}

private fun Modifier.skeuoCastShadow(
    cornerRadius: Dp,
    debossed: Boolean
): Modifier = if (debossed) {
    this
} else {
    this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        drawIntoCanvas { canvas ->
            // Broad ambient drop shadow
            val ambientPaint = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = Color.Black.copy(alpha = 0.62f).toArgb()
                    maskFilter = BlurMaskFilter(11.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
            }
            val dy = 5.dp.toPx()
            canvas.drawRoundRect(
                left = 1.dp.toPx(),
                top = dy,
                right = size.width + 1.dp.toPx(),
                bottom = size.height + dy,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = ambientPaint
            )

            // Crisp contact shadow directly beneath card edge
            val contactPaint = Paint().apply {
                asFrameworkPaint().apply {
                    isAntiAlias = true
                    color = Color.Black.copy(alpha = 0.78f).toArgb()
                    maskFilter = BlurMaskFilter(3.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawRoundRect(
                left = 0f,
                top = 2.dp.toPx(),
                right = size.width,
                bottom = size.height + 2.dp.toPx(),
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = contactPaint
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
    // Crisp machined/stitched hardware radii
    val skeuoRadius = cornerRadius.coerceAtMost(14.dp)
    val shape = RoundedCornerShape(skeuoRadius)
    val surf = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary

    val resolvedBase = if (containerColor != Color.Unspecified) {
        containerColor.compositeOver(surf)
    } else {
        surf
    }

    val topGloss = lerp(resolvedBase, Color(0xFFFFF1D6), if (debossed) 0.02f else 0.11f)
    val bottomShade = lerp(resolvedBase, Color.Black, if (debossed) 0.34f else 0.28f)

    val surfaceBrush = Brush.verticalGradient(
        colors = if (debossed) {
            listOf(
                bottomShade,
                resolvedBase,
                lerp(resolvedBase, Color.White, 0.04f)
            )
        } else {
            listOf(
                topGloss,
                resolvedBase,
                bottomShade
            )
        }
    )

    val bevelBorder = if (borderColor != Color.Unspecified) {
        BorderStroke(
            width = 1.5.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lerp(borderColor, Color.White, 0.28f),
                    borderColor,
                    lerp(borderColor, Color.Black, 0.35f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 1.25.dp,
            brush = Brush.verticalGradient(
                colors = if (debossed) {
                    listOf(
                        Color.Black.copy(alpha = 0.72f),
                        Color.Black.copy(alpha = 0.30f),
                        Color(0xFFFFF3DC).copy(alpha = 0.18f)
                    )
                } else {
                    listOf(
                        Color(0xFFFFF3DC).copy(alpha = 0.28f),
                        Color(0xFFFFF3DC).copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.65f)
                    )
                }
            )
        )
    }

    Surface(
        modifier = modifier.skeuoCastShadow(
            cornerRadius = skeuoRadius,
            debossed = debossed
        ),
        shape = shape,
        color = resolvedBase,
        border = bevelBorder,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(surfaceBrush)
                .drawBehind {
                    // Subtle brushed-grain lines across the physical surface
                    val grainStep = 4.dp.toPx()
                    val brushLine = Color.White.copy(alpha = 0.022f)
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = brushLine,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 0.8f
                        )
                        y += grainStep
                    }

                    // Classic skeuomorphic stitched leather / machined groove inset
                    if (!debossed && skeuoRadius >= 10.dp && size.width > 36.dp.toPx() && size.height > 36.dp.toPx()) {
                        val inset = 4.5.dp.toPx()
                        val innerRadius = (skeuoRadius - 3.dp).coerceAtLeast(4.dp).toPx()
                        drawRoundRect(
                            color = primary.copy(alpha = 0.18f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(innerRadius, innerRadius),
                            style = Stroke(
                                width = 0.9.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                            )
                        )
                    }
                },
            propagateMinConstraints = true
        ) {
            Column(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}
