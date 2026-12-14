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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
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
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B16),
                        Color(0xFF0F172E),
                        Color(0xFF161332)
                    )
                )
            )
    ) {
        // Ambient glow orbs for glassmorphism depth
        Box(
            modifier = Modifier
                .offset(x = (-60).dp, y = (-40).dp)
                .size(260.dp)
                .blur(90.dp)
                .background(
                    color = Color(0xFF4F46E5).copy(alpha = 0.28f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .offset(x = 180.dp, y = 420.dp)
                .size(280.dp)
                .blur(100.dp)
                .background(
                    color = Color(0xFF0D9488).copy(alpha = 0.22f),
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
    borderColor: Color = Color.White.copy(alpha = 0.16f),
    containerColor: Color = Color.White.copy(alpha = 0.08f),
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    borderColor,
                    Color.White.copy(alpha = 0.05f)
                )
            )
        ),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}
