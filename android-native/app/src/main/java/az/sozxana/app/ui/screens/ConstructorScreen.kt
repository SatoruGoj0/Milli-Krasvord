package az.sozxana.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    var title by remember { mutableStateOf("Xüsusi Krossvord") }
    var diff by remember { mutableStateOf(DifficultyId.EASY) }
    var catFilter by remember { mutableStateOf("all") }
    var draft by remember { mutableStateOf<CrosswordPuzzle?>(null) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                Column {
                    Text("Krossvord Konstruktoru", fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = (-0.7).sp, color = c.ink)
                    Text("Öz ölçün və mövzunla yeni oyun yarat", fontSize = 12.sp, color = c.textSecondary)
                }
            }
        }

        item {
            GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Krossvordun adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("ÖLÇÜ / ÇƏTİNLİK", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = c.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DifficultyId.entries) { d ->
                            FilterChip(
                                selected = diff == d,
                                onClick = { diff = d },
                                label = { Text("${d.labelAz} ${d.rows}×${d.columns}", fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.accentVioletBright,
                                    selectedLabelColor = Color.White,
                                    containerColor = c.surfaceMuted,
                                    labelColor = c.ink
                                )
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
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.accentVioletBright,
                                    selectedLabelColor = Color.White,
                                    containerColor = c.surfaceMuted,
                                    labelColor = c.ink
                                )
                            )
                        }
                        items(uiState.categories) { cat ->
                            FilterChip(
                                selected = catFilter == cat.id,
                                onClick = { catFilter = cat.id },
                                label = { Text(cat.name, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.accentVioletBright,
                                    selectedLabelColor = Color.White,
                                    containerColor = c.surfaceMuted,
                                    labelColor = c.ink
                                )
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
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    borderColor = c.success.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = c.ink)
                                Text("${d.rows}×${d.columns} • ${d.words.size} söz", fontSize = 12.sp, color = c.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (validation?.isValid == true) c.successBg else c.errorBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (validation?.isValid == true) c.success else c.error,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        if (validation?.isValid == true) "Hazırdır" else "Xətalı",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (validation?.isValid == true) c.success else c.error
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Yeni krossvord hazırdır! Başlamaq üçün aşağıdakı düyməyə toxunun.",
                            fontSize = 12.5.sp,
                            color = c.textSecondary
                        )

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
    }
}
