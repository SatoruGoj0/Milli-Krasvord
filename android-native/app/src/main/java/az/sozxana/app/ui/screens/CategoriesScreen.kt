package az.sozxana.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun CategoriesScreen(
    uiState: AppUiState,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onPlay: (String, GameMode) -> Unit
) {
    val c = SoxzanaTheme.colors
    val scope = rememberCoroutineScope()
    var selectedDiff by remember { mutableStateOf(DifficultyId.BEGINNER) }
    var busyCatId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                }
                Column {
                    Text("Kateqoriyalar", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Text("Mövzu seçin — cihazda yeni krossvord yaradılsın", fontSize = 12.sp, color = c.textSecondary)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(DifficultyId.BEGINNER, DifficultyId.EASY, DifficultyId.MEDIUM, DifficultyId.HARD)) { diff ->
                    FilterChip(
                        selected = selectedDiff == diff,
                        onClick = { selectedDiff = diff },
                        label = { Text("${diff.labelAz} (${diff.rows}×${diff.columns})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.gold,
                            selectedLabelColor = Color(0xFF0E1A2E)
                        )
                    )
                }
            }
        }

        errorMsg?.let { err ->
            item {
                Surface(shape = RoundedCornerShape(12.dp), color = c.errorBg, border = BorderStroke(1.dp, c.error)) {
                    Text(err, color = c.error, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }

        items(uiState.categories.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { cat ->
                    val qCount = uiState.questions.count { it.categoryId == cat.id }
                    val busy = busyCatId == cat.id
                    Surface(
                        onClick = {
                            if (busyCatId != null) return@Surface
                            errorMsg = null
                            busyCatId = cat.id
                            scope.launch {
                                val res = appViewModel.generatePuzzleAsync(
                                    difficulty = selectedDiff,
                                    title = "${cat.name} — ${selectedDiff.labelAz}",
                                    preferredCategoryIds = setOf(cat.id),
                                    puzzleIdPrefix = "cat_${cat.id}"
                                )
                                busyCatId = null
                                if (res.success && res.puzzle != null) {
                                    appViewModel.saveCustomPuzzle(res.puzzle)
                                    onPlay(res.puzzle.id, GameMode.CATEGORY)
                                } else {
                                    errorMsg = res.error ?: "Krossvord yaradıla bilmədi."
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(88.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.borderSubtle),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(13.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = c.goldDeep)
                            }
                            Text(if (busy) "Yaradılır..." else "$qCount sual", fontSize = 11.sp, color = c.textSecondary)
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
