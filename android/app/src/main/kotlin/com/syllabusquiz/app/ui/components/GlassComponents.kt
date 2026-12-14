package com.syllabusquiz.app.ui.components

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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun GlassyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF070E1C),
                        Color(0xFF0C1A32),
                        Color(0xFF10243E),
                        Color(0xFF091426)
                    )
                )
            )
    ) {
        // Luminous diffused light orbs behind frosted acrylic panes
        Box(
            modifier = Modifier
                .offset(x = (-70).dp, y = (-50).dp)
                .size(290.dp)
                .blur(95.dp)
                .background(
                    color = Color(0xFF38BDF8).copy(alpha = 0.28f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = 120.dp)
                .size(240.dp)
                .blur(90.dp)
                .background(
                    color = Color(0xFF818CF8).copy(alpha = 0.22f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 120.dp, y = 40.dp)
                .size(300.dp)
                .blur(105.dp)
                .background(
                    color = Color(0xFF2DD4BF).copy(alpha = 0.20f),
                    shape = CircleShape
                )
        )
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = Color.White.copy(alpha = 0.34f),
    containerColor: Color = Color.White.copy(alpha = 0.10f),
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.48f),
                    borderColor,
                    Color.White.copy(alpha = 0.14f)
                )
            )
        ),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(containerColor),
            propagateMinConstraints = true
        ) {
            // Frosted acrylic inner diffusion layer (blurred separately from crisp foreground content)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(18.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color(0xFF93C5FD).copy(alpha = 0.05f),
                                Color.White.copy(alpha = 0.03f)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}
