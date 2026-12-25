package az.sozxana.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.ui.theme.NotoSansFamily
import az.sozxana.app.ui.theme.SoxzanaTheme

@Composable
fun SoxzanaLogo(
    fontSize: TextUnit = 21.sp,
    crestSize: Dp = 36.dp,
    showSubtitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(crestSize)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = c.accentVioletBright.copy(alpha = 0.55f),
                    spotColor = c.accentVioletBright.copy(alpha = 0.55f)
                )
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        colors = if (c.isDark) listOf(Color(0xFF6436C3), Color(0xFF171A43))
                        else listOf(Color(0xFF9A75FF), Color(0xFF6455ED), Color(0xFF32C6E4)),
                        start = Offset(0f, 0f),
                        end = Offset(120f, 120f)
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (c.isDark) Color(0xAAAB8AFF) else Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(crestSize * 0.58f)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.44f
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                val fg = if (c.isDark) Color(0xFFE9E3FF) else Color.White
                drawPath(path, fg, style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(fg, Offset(cx, cy - r * 0.62f), Offset(cx, cy + r * 0.62f), strokeWidth = 2f)
                drawLine(fg, Offset(cx - r * 0.62f, cy), Offset(cx + r * 0.62f, cy), strokeWidth = 2f)
            }
        }

        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = "SözXana",
                fontFamily = NotoSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = (-0.7).sp,
                color = c.ink,
                maxLines = 1
            )
            if (showSubtitle) {
                Text(
                    text = "ZƏKANIN YENİ ÖLÇÜSÜ",
                    fontFamily = NotoSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 1.6.sp,
                    color = if (c.isDark) Color(0xFFB7A2FF) else c.accentViolet
                )
            }
        }
    }
}
