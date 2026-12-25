package az.sozxana.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import az.sozxana.app.ui.theme.SoxzanaTheme

/**
 * Full-screen ambient radial glow canvas matching both Aurora Light and Neon Glass Dark mockups.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = SoxzanaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.bgGlowA, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.06f),
                    radius = size.maxDimension * 0.58f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.bgGlowB, Color.Transparent),
                    center = Offset(size.width * 0.96f, size.height * 0.30f),
                    radius = size.maxDimension * 0.62f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.bgGlowC, Color.Transparent),
                    center = Offset(size.width * 0.38f, size.height * 0.96f),
                    radius = size.maxDimension * 0.55f
                )
            )
        }
        content()
    }
}

/**
 * Frosted glass card panel with directional gradient fill and luminous translucent border.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    borderColor: Color? = null,
    elevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = SoxzanaTheme.colors
    val stroke = borderColor ?: c.panelBorder
    val base = modifier
        .shadow(
            elevation = if (c.isDark) elevation else (elevation * 0.7f),
            shape = shape,
            ambientColor = if (c.isDark) Color(0x88050818) else Color(0x306B7BAC),
            spotColor = if (c.isDark) Color(0x66050818) else Color(0x286B7BAC)
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(c.panelStart, c.panelEnd),
                start = Offset(0f, 0f),
                end = Offset(800f, 1000f)
            )
        )
        .border(width = 1.dp, color = stroke, shape = shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(modifier = base, content = content)
}

/**
 * Signature violet→indigo→cyan gradient action button.
 */
@Composable
fun NeonGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    shape: Shape = RoundedCornerShape(13.dp),
    content: @Composable RowScope.() -> Unit
) {
    val c = SoxzanaTheme.colors
    val alpha = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = c.ctaStart.copy(alpha = 0.4f),
                spotColor = c.ctaStart.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        c.ctaStart.copy(alpha = alpha),
                        c.ctaMid.copy(alpha = alpha),
                        c.ctaEnd.copy(alpha = alpha)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 120f)
                )
            )
            .border(1.dp, c.ctaBorder.copy(alpha = alpha), shape)
            .let { if (enabled) it.clickable(onClick = onClick) else it },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Smooth violet → cyan neon gradient progress track.
 */
@Composable
fun NeonProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    trackColor: Color? = null
) {
    val c = SoxzanaTheme.colors
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor ?: if (c.isDark) Color(0xFF323B61) else Color(0xFFDCE1F5))
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                if (c.isDark) Color(0xFFA77BFF) else Color(0xFF9A62FF),
                                if (c.isDark) Color(0xFF62E8FF) else Color(0xFF13CFE0)
                            )
                        )
                    )
            )
        }
    }
}
