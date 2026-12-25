package az.sozxana.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel

@Composable
fun DailyScreen(
    uiState: AppUiState,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onPlay: (String, GameMode) -> Unit
) {
    val c = SoxzanaTheme.colors
    val today = AzLocale.formatBakuDate()
    val puzzle = appViewModel.getDailyPuzzle(today)
    val done = uiState.snapshot.dailyHistory[today]
    val history = uiState.snapshot.dailyHistory.entries.sortedByDescending { it.key }.take(14)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                }
                Column {
                    Text("Günün krossvordu", fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.7).sp, color = c.ink)
                    Text("${AzLocale.formatBakuReadableDate()} • Bakı vaxtı", fontSize = 12.sp, color = c.textSecondary)
                }
            }
        }

        item {
            GlassPanel(borderColor = if (done != null) c.success.copy(alpha = 0.65f) else c.activeClueBorder, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(c.ctaStart, c.ctaEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (done != null) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday, contentDescription = null, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(puzzle?.let { "${it.rows}×${it.columns} Krossvord" } ?: "—", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = c.ink)
                            Text(if (done != null) "Bu gün tamamlanıb ✓" else "${puzzle?.words?.size ?: 0} söz • +50 qızıl", fontSize = 12.5.sp, color = c.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.coinBg)
                                .border(1.dp, c.coinBorder, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("✦ 50", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = c.coinText)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    NeonGradientButton(
                        onClick = { puzzle?.let { onPlay(it.id, GameMode.DAILY) } },
                        modifier = Modifier.fillMaxWidth(),
                        height = 48.dp
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (done != null) "Yenidən oyna" else "Bu günkü oyunu başlat", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassPanel(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = c.streakText)
                        Text("${uiState.snapshot.profile.currentStreak}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text("Cari seriya", fontSize = 12.sp, color = c.textSecondary)
                    }
                }
                GlassPanel(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFC857))
                        Text("${uiState.snapshot.profile.bestStreak}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text("Ən uzun seriya", fontSize = 12.sp, color = c.textSecondary)
                    }
                }
            }
        }

        item { Text("TAMAMLANMA TARİXÇƏSİ", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = c.textSecondary) }

        if (history.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("Hələlik gündəlik krossvord tamamlanmayıb. İlk seriyanı bu gün başla!", fontSize = 13.sp, color = c.textSecondary, modifier = Modifier.padding(18.dp))
                }
            }
        } else {
            items(history) { (dateKey, entry) ->
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(dateKey, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink)
                            Text("Vaxt: ${AzLocale.formatTimer(entry.timeSeconds)}", fontSize = 11.5.sp, color = c.textSecondary)
                        }
                        Text("${entry.score} xal", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.success)
                    }
                }
            }
        }
    }
}
