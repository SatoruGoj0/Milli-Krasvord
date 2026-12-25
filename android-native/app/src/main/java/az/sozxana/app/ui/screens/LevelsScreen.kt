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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.NeonProgressBar
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState

@Composable
fun LevelsScreen(
    uiState: AppUiState,
    onPlay: (String, GameMode) -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    val c = SoxzanaTheme.colors
    var selectedDiff by remember { mutableStateOf<DifficultyId?>(null) }
    val snap = uiState.snapshot

    val visibleBuiltIn = if (selectedDiff == null) uiState.builtInPuzzles
    else uiState.builtInPuzzles.filter { it.difficulty == selectedDiff }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Səviyyələr", fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.8).sp, color = c.ink)
            Text("${uiState.allPuzzles.size} təsdiqlənmiş skandinav krossvordu", fontSize = 12.5.sp, color = c.textSecondary)
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedDiff == null,
                        onClick = { selectedDiff = null },
                        label = { Text("Hamısı", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.accentVioletBright,
                            selectedLabelColor = Color.White,
                            containerColor = c.panelStart,
                            labelColor = c.ink
                        )
                    )
                }
                items(DifficultyId.entries) { diff ->
                    FilterChip(
                        selected = selectedDiff == diff,
                        onClick = { selectedDiff = diff },
                        label = { Text("${diff.labelAz} (${diff.rows}×${diff.columns})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.accentVioletBright,
                            selectedLabelColor = Color.White,
                            containerColor = c.panelStart,
                            labelColor = c.ink
                        )
                    )
                }
            }
        }

        items(visibleBuiltIn.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { puzzle ->
                    LevelGridCard(puzzle, uiState, { onPlay(puzzle.id, GameMode.CLASSIC) }, Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        if (snap.customPuzzles.isNotEmpty() && selectedDiff == null) {
            item {
                Text("YARADILMIŞ KROSSVORDLAR", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = c.textSecondary, modifier = Modifier.padding(top = 8.dp))
            }
            items(snap.customPuzzles) { puzzle ->
                GlassPanel(onClick = { onPlay(puzzle.id, GameMode.CLASSIC) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(puzzle.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${puzzle.rows}×${puzzle.columns} • ${puzzle.words.size} söz", fontSize = 11.5.sp, color = c.textSecondary)
                        }
                        IconButton(onClick = { onDeleteCustom(puzzle.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = c.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelGridCard(
    puzzle: CrosswordPuzzle,
    uiState: AppUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    val done = uiState.snapshot.completions[puzzle.id]
    val session = uiState.snapshot.sessions[puzzle.id]?.takeIf { !it.isCompleted }
    val pct = if (session != null) CrosswordEngine.calculateProgress(puzzle, session).fillPercent else 0

    GlassPanel(
        onClick = onClick,
        modifier = modifier.height(106.dp),
        shape = RoundedCornerShape(16.dp),
        borderColor = if (done != null) c.success.copy(alpha = 0.65f) else c.panelBorder,
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = puzzle.levelNumber?.let { "Səviyyə $it" } ?: puzzle.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("${puzzle.difficulty.labelAz} • ${puzzle.rows}×${puzzle.columns}", fontSize = 11.sp, color = c.textSecondary)
                }
                if (done != null) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(c.successBg)
                            .border(1.dp, c.success.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(13.dp))
                    }
                }
            }

            when {
                done != null -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row {
                            for (n in 1..3) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = if (n <= done.stars) Color(0xFFFFC857) else c.borderSubtle, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text("${done.bestScore} xal", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.accentCyan)
                    }
                }
                pct > 0 -> {
                    Column {
                        Text("Davam: $pct%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.accentCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        NeonProgressBar(progress = pct / 100f, height = 4.dp)
                    }
                }
                else -> Text("${puzzle.words.size} söz", fontSize = 11.5.sp, color = c.textSecondary)
            }
        }
    }
}
