package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.GlassSpecularEdge
import com.example.ui.theme.GlassSpecularTop

/**
 * Unified Premium SaaS Glassmorphism surface with smoked frosted fill,
 * subtle top inner sheen, and a razor-sharp 1dp diagonal specular border.
 */
@Composable
fun CockpitPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentGlow: Color? = null,
    borderColor: Color = GlassSpecularEdge,
    content: @Composable BoxScope.() -> Unit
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
                    GlassSpecularTop,
                    borderColor,
                    GlassBorderBottom,
                    GlassBorderMid
                ),
                start = Offset(0f, 0f),
                end = Offset(600f, 600f)
            )
        ),
        shadowElevation = 12.dp
    ) {
        Box(
            modifier = Modifier.background(
                brush = Brush.verticalGradient(
                    colors = listOf(GlassFillTop, GlassFillBottom)
                )
            )
        ) {
            // Subtle glass top-edge specular sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
            )

            if (accentGlow != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = 0.13f),
                                    Color.Transparent
                                ),
                                radius = 500f
                            )
                        )
                )
            }
            content()
        }
    }
}

@Composable
fun GlassHairlineDivider(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.12f to GlassSpecularEdge,
                    0.88f to GlassSpecularEdge,
                    1.0f to Color.Transparent
                )
            )
    )
}
