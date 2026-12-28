package az.sozxana.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.ui.theme.NotoSansFamily
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme

/**
 * Editorial 2×2 Crossword Tile Monogram brand logo for SözXana:
 * - Top-Left: Royal Violet tile with classic serif "S"
 * - Top-Right: Warm Porcelain clue tile with subtle micro-lines & cyan dot
 * - Bottom-Left: Deep Velvet Slate blocked crossword tile with soft diagonal hatch
 * - Bottom-Right: Caspian Turquoise tile with crisp sans "X"
 * Paired with a dual-typeface serif + sans wordmark ("Söz" + "Xana").
 */
@Composable
fun SoxzanaLogo(
    fontSize: TextUnit = 21.sp,
    crestSize: Dp = 36.dp,
    showSubtitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    val squircleShape = RoundedCornerShape(crestSize * 0.28f)
    val tileLetterSp = (crestSize.value * 0.27f).sp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(crestSize)
                .shadow(
                    elevation = 10.dp,
                    shape = squircleShape,
                    ambientColor = if (c.isDark) Color(0x99352580) else Color(0x452D2C7A),
                    spotColor = if (c.isDark) Color(0x99124E78) else Color(0x452D2C7A)
                )
                .clip(squircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (c.isDark) listOf(Color(0xFF131836), Color(0xFF1F2656))
                        else listOf(Color(0xFF181E46), Color(0xFF272F64)),
                        start = Offset(0f, 0f),
                        end = Offset(120f, 120f)
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (c.isDark) Color(0x88A9B3F5) else Color.White.copy(alpha = 0.85f),
                    shape = squircleShape
                )
                .clipToBounds()
        ) {
            val pad = crestSize * 0.14f
            val gap = crestSize * 0.065f
            val tileShape = RoundedCornerShape(crestSize * 0.10f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .size(crestSize),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Top-Left: Royal Violet serif "S"
                    Box(
                        modifier = Modifier
                            .size((crestSize - pad * 2 - gap) / 2f)
                            .clip(tileShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF8E62FF), Color(0xFF5A47E2))
                                )
                            )
                            .border(0.6.dp, Color.White.copy(alpha = 0.34f), tileShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "S",
                            fontFamily = NotoSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tileLetterSp,
                            lineHeight = tileLetterSp,
                            color = Color.White
                        )
                    }

                    // Top-Right: Warm Porcelain clue tile
                    Box(
                        modifier = Modifier
                            .size((crestSize - pad * 2 - gap) / 2f)
                            .clip(tileShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFCFDFF), Color(0xFFE8EDFF))
                                )
                            )
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val stroke = (w * 0.08f).coerceAtLeast(1f)
                            val lineCol = Color(0xFF5B67A8)
                            drawLine(lineCol, Offset(w * 0.24f, h * 0.35f), Offset(w * 0.76f, h * 0.35f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawLine(lineCol, Offset(w * 0.24f, h * 0.56f), Offset(w * 0.60f, h * 0.56f), strokeWidth = stroke, cap = StrokeCap.Round)
                            drawCircle(Color(0xFF13B4DA), radius = w * 0.09f, center = Offset(w * 0.72f, h * 0.74f))
                        }
                    }
                }

                Box(modifier = Modifier.size(gap))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Bottom-Left: Deep Velvet Slate crossword blocked tile
                    Box(
                        modifier = Modifier
                            .size((crestSize - pad * 2 - gap) / 2f)
                            .clip(tileShape)
                            .background(Color(0xFF232B56))
                            .border(0.6.dp, Color(0x38ADB9FF), tileShape)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val clipP = Path().apply {
                                addRoundRect(
                                    androidx.compose.ui.geometry.RoundRect(
                                        0f, 0f, w, h, CornerRadius(w * 0.22f, w * 0.22f)
                                    )
                                )
                            }
                            clipPath(clipP) {
                                val st = (w * 0.06f).coerceAtLeast(0.8f)
                                val hc = Color(0x40ADB9FF)
                                listOf(-0.34f, 0f, 0.34f).forEach { off ->
                                    val dx = w * off
                                    drawLine(hc, Offset(dx + w * 0.12f, h * 0.92f), Offset(dx + w * 0.88f, h * 0.12f), strokeWidth = st, cap = StrokeCap.Round)
                                }
                            }
                        }
                    }

                    // Bottom-Right: Caspian Turquoise sans "X"
                    Box(
                        modifier = Modifier
                            .size((crestSize - pad * 2 - gap) / 2f)
                            .clip(tileShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF2CD6EE), Color(0xFF0C9BC4))
                                )
                            )
                            .border(0.6.dp, Color.White.copy(alpha = 0.34f), tileShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "X",
                            fontFamily = NotoSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = tileLetterSp,
                            lineHeight = tileLetterSp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.Center) {
            val wordmark = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = NotoSerifFamily,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        letterSpacing = (-0.6).sp
                    )
                ) {
                    append("Söz")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = NotoSansFamily,
                        fontWeight = FontWeight.Bold,
                        brush = Brush.linearGradient(
                            colors = if (c.isDark) listOf(Color(0xFF9E84FF), Color(0xFF7AE7FF))
                            else listOf(Color(0xFF5D45D6), Color(0xFF087F9C))
                        ),
                        letterSpacing = (-0.4).sp
                    )
                ) {
                    append("Xana")
                }
            }
            Text(
                text = wordmark,
                fontSize = fontSize,
                maxLines = 1
            )
            if (showSubtitle) {
                Text(
                    text = "SÖZ · ZƏKA · OYUN",
                    fontFamily = NotoSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 1.8.sp,
                    color = if (c.isDark) Color(0xFFB7A2FF) else c.accentViolet
                )
            }
        }
    }
}
