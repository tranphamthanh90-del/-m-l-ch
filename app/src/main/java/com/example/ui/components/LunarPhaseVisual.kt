package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.LocalLunarColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

/**
 * Custom Canvas visual depicting the real moon phase for any Vietnamese lunar day (1..30).
 */
@Composable
fun LunarPhaseVisual(
    lunarDay: Int,
    modifier: Modifier = Modifier,
    description: String = "Pha trăng ngày $lunarDay âm lịch"
) {
    val lunarColors = LocalLunarColors.current
    val litColor = lunarColors.moonLit
    val darkColor = lunarColors.moonDark
    val glowColor = lunarColors.moonGlow

    Canvas(
        modifier = modifier.semantics {
            contentDescription = description
        }
    ) {
        val diameter = min(size.width, size.height)
        val radius = diameter * 0.40f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle atmospheric halo (brightest around Rằm 15)
        val fullness = 1f - abs((lunarDay.coerceIn(1, 30) - 15f) / 14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = 0.25f + 0.45f * fullness),
                    Color.Transparent
                ),
                center = center,
                radius = diameter * 0.50f
            ),
            radius = diameter * 0.50f,
            center = center
        )

        val circlePath = Path().apply {
            addOval(Rect(center = center, radius = radius))
        }

        clipPath(circlePath) {
            // Base dark moon disc
            drawCircle(color = darkColor, radius = radius, center = center)

            // Phase angle: day 1 -> 0 (new moon), day 15 -> PI (full moon), day 29.5 -> 2*PI
            val phase = ((lunarDay.coerceIn(1, 30) - 1) / 29.53) * 2.0 * PI
            val waxing = phase <= PI
            val k = cos(phase).toFloat() // +1 at new, 0 at quarter, -1 at full

            // Draw lit semicircle on right (waxing) or left (waning)
            drawArc(
                color = litColor,
                startAngle = if (waxing) -90f else 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )

            // Terminator ellipse
            val ellipseWidth = abs(k) * radius
            val ellipseRect = Rect(
                left = center.x - ellipseWidth,
                top = center.y - radius,
                right = center.x + ellipseWidth,
                bottom = center.y + radius
            )

            // When k > 0 (crescent), terminator covers lit side with darkColor.
            // When k < 0 (gibbous), terminator expands lit side with litColor.
            val terminatorColor = if (k > 0f) darkColor else litColor
            drawOval(
                color = terminatorColor,
                topLeft = Offset(ellipseRect.left, ellipseRect.top),
                size = Size(ellipseRect.width, ellipseRect.height)
            )
        }

        // Crisp golden rim ring
        drawCircle(
            color = litColor.copy(alpha = 0.72f),
            radius = radius,
            center = center,
            style = Stroke(width = diameter * 0.03f)
        )
    }
}
