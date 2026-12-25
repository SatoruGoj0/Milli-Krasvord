package az.sozxana.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.CompletionRecord
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState

@Composable
fun LeaderboardScreen(uiState: AppUiState) {
    val c = SoxzanaTheme.colors
    var selectedTab by remember { mutableStateOf("all") }

    val records = remember(uiState.snapshot.completions, selectedTab) {
        val list = uiState.snapshot.completions.values.toList()
        val filtered = when (selectedTab) {
            "daily" -> list.filter { it.mode == GameMode.DAILY }
            "time-attack" -> list.filter { it.mode == GameMode.TIME_ATTACK }
            else -> list
        }
        filtered.sortedWith(compareByDescending<CompletionRecord> { it.bestScore }.thenBy { it.bestTimeSeconds })
    }

    val totalScore = records.sumOf { it.bestScore }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Şərəf kürsüsü", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp, color = c.accentViolet)
            Text("Həftənin liderləri", fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.8).sp, color = c.ink)
        }

        item {
            GlassPanel(shape = RoundedCornerShape(14.dp), elevation = 2.dp) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                    Text("Oflayn rejim: aşağıda yalnız real şəxsi rekordlarınız göstərilir.", fontSize = 12.sp, color = c.textSecondary)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceMuted)
                    .border(1.dp, c.panelBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("all" to "Ümumi", "daily" to "Günlük", "time-attack" to "Vaxtla").forEach { (id, label) ->
                    val active = selectedTab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .border(if (active) 1.dp else 0.dp, if (active) c.activeClueBorder else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { selectedTab = id }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (active) c.ink else c.textSecondary)
                    }
                }
            }
        }

        item {
            GlassPanel(shape = RoundedCornerShape(16.dp), borderColor = c.activeClueBorder) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.accentCyan, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Cəmi xal", fontSize = 12.sp, color = c.textSecondary)
                            Text("$totalScore", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tamamlanmış", fontSize = 12.sp, color = c.textSecondary)
                        Text("${records.size}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.accentCyan)
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text("Bu bölmədə hələ tamamlanmış krossvord yoxdur.", fontSize = 13.sp, color = c.textSecondary, modifier = Modifier.padding(20.dp))
                }
            }
        } else {
            itemsIndexed(records) { idx, r ->
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), borderColor = if (idx == 0) c.accentViolet else c.panelBorder) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 0) Brush.linearGradient(listOf(c.ctaStart, c.ctaEnd))
                                    else Brush.linearGradient(listOf(c.surfaceMuted, c.surfaceMuted))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (idx == 0) Color.White else c.ink)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.puzzleTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${r.difficulty.labelAz} • ${AzLocale.formatTimer(r.bestTimeSeconds)}", fontSize = 11.5.sp, color = c.textSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${r.bestScore}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.accentCyan)
                            Row {
                                for (n in 1..3) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = if (n <= r.stars) Color(0xFFFFC857) else c.borderSubtle, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
