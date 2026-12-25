package az.sozxana.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import az.sozxana.app.ui.theme.SoxzanaTheme

/**
 * Native Compose Canvas recreation of the glowing orbital medallion emblem
 * from the Aurora Light & Neon Glass Dark references.
 */
@Composable
fun NeonOrbitalMedallion(
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val c = SoxzanaTheme.colors
    val angle = if (animate) {
        val transition = rememberInfiniteTransition(label = "orbit")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
            label = "orbitAngle"
        )
        a
    } else 0f

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.34f

        // Outer soft neon aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (c.isDark) listOf(Color(0x887859FF), Color.Transparent)
                else listOf(Color(0x668B71E8), Color.Transparent),
                center = Offset(cx, cy),
                radius = radius * 1.68f
            ),
            radius = radius * 1.68f,
            center = Offset(cx, cy)
        )

        // Back orbital ring 1 (cyan)
        rotate(degrees = -26f + angle * 0.04f, pivot = Offset(cx, cy)) {
            drawOval(
                color = if (c.isDark) Color(0x9983E9FF) else Color(0xFF61E8FF),
                topLeft = Offset(cx - radius * 1.48f, cy - radius * 0.56f),
                size = Size(radius * 2.96f, radius * 1.12f),
                style = Stroke(width = size.minDimension * 0.015f)
            )
            if (!c.isDark) {
                drawOval(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = Offset(cx - radius * 1.48f, cy - radius * 0.56f),
                    size = Size(radius * 2.96f, radius * 1.12f),
                    style = Stroke(width = size.minDimension * 0.008f)
                )
            }
        }

        // Luminous sphere medallion
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (c.isDark) {
                    listOf(
                        Color(0xFFB49DFF),
                        Color(0xFF7049F1),
                        Color(0xFF342289),
                        Color(0xFF13B9E4)
                    )
                } else {
                    listOf(
                        Color(0xFFF9EDFF),
                        Color(0xFFC2A8FF),
                        Color(0xFF8065F2),
                        Color(0xFF55E5F2)
                    )
                },
                center = Offset(cx - radius * 0.34f, cy - radius * 0.42f),
                radius = radius * 1.95f
            ),
            radius = radius,
            center = Offset(cx, cy)
        )

        // Crisp rim highlight
        drawCircle(
            color = if (c.isDark) Color(0x99E3D6FF) else Color.White.copy(alpha = 0.95f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = size.minDimension * 0.012f)
        )

        // Geometric diamond-compass emblem inside sphere
        val dOuter = Path().apply {
            moveTo(cx, cy - radius * 0.62f)
            lineTo(cx + radius * 0.62f, cy)
            lineTo(cx, cy + radius * 0.62f)
            lineTo(cx - radius * 0.62f, cy)
            close()
        }
        val dInner = Path().apply {
            moveTo(cx, cy - radius * 0.40f)
            lineTo(cx + radius * 0.40f, cy)
            lineTo(cx, cy + radius * 0.40f)
            lineTo(cx - radius * 0.40f, cy)
            close()
        }
        val dCenter = Path().apply {
            moveTo(cx, cy - radius * 0.19f)
            lineTo(cx + radius * 0.19f, cy)
            lineTo(cx, cy + radius * 0.19f)
            lineTo(cx - radius * 0.19f, cy)
            close()
        }
        val emblemColor = Color.White.copy(alpha = 0.94f)
        val stroke = Stroke(width = size.minDimension * 0.016f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(dOuter, color = emblemColor, style = stroke)
        drawPath(dInner, color = emblemColor.copy(alpha = 0.85f), style = stroke)
        drawLine(emblemColor, Offset(cx, cy - radius * 0.62f), Offset(cx, cy + radius * 0.62f), strokeWidth = size.minDimension * 0.012f)
        drawLine(emblemColor, Offset(cx - radius * 0.62f, cy), Offset(cx + radius * 0.62f, cy), strokeWidth = size.minDimension * 0.012f)
        drawPath(dCenter, color = emblemColor)

        // Front orbital ring 2 (violet)
        rotate(degrees = 36f - angle * 0.03f, pivot = Offset(cx, cy)) {
            drawOval(
                color = if (c.isDark) Color(0xBBC69DFF) else Color(0xFFAD7AFF),
                topLeft = Offset(cx - radius * 1.32f, cy - radius * 0.62f),
                size = Size(radius * 2.64f, radius * 1.24f),
                style = Stroke(width = size.minDimension * 0.015f)
            )
            if (!c.isDark) {
                drawOval(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(cx - radius * 1.32f, cy - radius * 0.62f),
                    size = Size(radius * 2.64f, radius * 1.24f),
                    style = Stroke(width = size.minDimension * 0.007f)
                )
            }
        }
    }
}
