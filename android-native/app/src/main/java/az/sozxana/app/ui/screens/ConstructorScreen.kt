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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.generator.CrosswordGenerator
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.validator.PuzzleValidator
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import az.sozxana.app.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
fun ConstructorScreen(
    uiState: AppUiState,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onPlay: (String, GameMode) -> Unit
) {
    val c = SoxzanaTheme.colors
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf("gen") }
    var title by remember { mutableStateOf("Xüsusi Krossvord") }
    var diff by remember { mutableStateOf(DifficultyId.EASY) }
    var catFilter by remember { mutableStateOf("all") }
    var draft by remember { mutableStateOf<CrosswordPuzzle?>(null) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var pattern by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var qCat by remember { mutableStateOf("all") }

    val filteredQuestions = remember(uiState.questions, pattern, query, qCat) {
        CrosswordGenerator.searchQuestions(uiState.questions, pattern, qCat, query).take(60)
    }

    val validation = remember(draft) { draft?.let { PuzzleValidator.validate(it) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                }
                Text("Konstruktor", fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.7).sp, color = c.ink)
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
                listOf("gen" to "Krossvord yarat", "db" to "Sual bazası (${uiState.questions.size})").forEach { (id, label) ->
                    val active = tab == id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .border(if (active) 1.dp else 0.dp, if (active) c.activeClueBorder else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { tab = id }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (active) c.ink else c.textSecondary)
                    }
                }
            }
        }

        if (tab == "gen") {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Krossvordun adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Text("ÖLÇÜ / ÇƏTİNLİK", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = c.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DifficultyId.entries) { d ->
                                FilterChip(
                                    selected = diff == d,
                                    onClick = { diff = d },
                                    label = { Text("${d.labelAz} ${d.rows}×${d.columns}", fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accentVioletBright, selectedLabelColor = Color.White, containerColor = c.surfaceMuted, labelColor = c.ink)
                                )
                            }
                        }

                        Text("MÖVZU", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = c.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = catFilter == "all",
                                    onClick = { catFilter = "all" },
                                    label = { Text("Qarışıq", fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accentVioletBright, selectedLabelColor = Color.White, containerColor = c.surfaceMuted, labelColor = c.ink)
                                )
                            }
                            items(uiState.categories) { cat ->
                                FilterChip(
                                    selected = catFilter == cat.id,
                                    onClick = { catFilter = cat.id },
                                    label = { Text(cat.name, fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.accentVioletBright, selectedLabelColor = Color.White, containerColor = c.surfaceMuted, labelColor = c.ink)
                                )
                            }
                        }

                        NeonGradientButton(
                            onClick = {
                                if (busy) return@NeonGradientButton
                                busy = true
                                errorMsg = null
                                scope.launch {
                                    val res = appViewModel.generatePuzzleAsync(
                                        difficulty = diff,
                                        title = title.trim().ifEmpty { "Xüsusi Krossvord" },
                                        preferredCategoryIds = if (catFilter == "all") emptySet() else setOf(catFilter)
                                    )
                                    busy = false
                                    if (res.success && res.puzzle != null) draft = res.puzzle
                                    else errorMsg = res.error ?: "Krossvord yaradıla bilmədi."
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 48.dp
                        ) {
                            if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            else Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (busy) "Yaradılır..." else "Avtomatik generasiya et", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            errorMsg?.let { err ->
                item {
                    GlassPanel(borderColor = c.error, shape = RoundedCornerShape(12.dp)) {
                        Text(err, color = c.error, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            draft?.let { d ->
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), borderColor = c.success.copy(alpha = 0.6f)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(d.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.ink)
                                    Text("${d.rows}×${d.columns} • ${d.words.size} söz", fontSize = 12.sp, color = c.textSecondary)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (validation?.isValid == true) c.successBg else c.errorBg)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (validation?.isValid == true) c.success else c.error, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (validation?.isValid == true) "Etibarlıdır" else "Xətalı", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (validation?.isValid == true) c.success else c.error)
                                    }
                                }
                            }

                            d.words.forEach { w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.surfaceMuted)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(w.answer, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.accentCyan)
                                    Text("${w.arrowType.name} • ${w.shortClue}", fontSize = 11.sp, color = c.textSecondary)
                                }
                            }

                            NeonGradientButton(
                                onClick = {
                                    if (validation?.isValid == true) {
                                        appViewModel.saveCustomPuzzle(d)
                                        onPlay(d.id, GameMode.CLASSIC)
                                    }
                                },
                                enabled = validation?.isValid == true,
                                modifier = Modifier.fillMaxWidth(),
                                height = 46.dp
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yayınla və oyna", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("Hərf şablonu (məs: B_K_)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Sual və ya cavab axtar") }, leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = qCat == "all", onClick = { qCat = "all" }, label = { Text("Hamısı", fontSize = 11.sp) })
                            }
                            items(uiState.categories) { cat ->
                                FilterChip(selected = qCat == cat.id, onClick = { qCat = cat.id }, label = { Text(cat.name, fontSize = 11.sp) })
                            }
                        }
                    }
                }
            }

            items(filteredQuestions) { q ->
                GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), elevation = 2.dp) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.normalizedAnswer, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.accentCyan)
                            Text(q.fullClue, fontSize = 12.sp, color = c.textSecondary)
                        }
                        Box(modifier = Modifier.clip(CircleShape).background(c.surfaceMuted).padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text("${q.length} hərf", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
