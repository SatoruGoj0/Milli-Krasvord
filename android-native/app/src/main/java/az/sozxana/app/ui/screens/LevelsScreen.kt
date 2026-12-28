package az.sozxana.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.HapticManager
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.components.NeonProgressBar
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppUiState
import kotlinx.coroutines.delay

private const val MAX_VISIBLE_LEVELS = 50

@Composable
fun LevelsScreen(
    uiState: AppUiState,
    onPlay: (String, GameMode) -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    val c = SoxzanaTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    var selectedDiff by remember { mutableStateOf<DifficultyId?>(null) }
    var lockedToast by remember { mutableStateOf<String?>(null) }
    val snap = uiState.snapshot

    LaunchedEffect(lockedToast) {
        if (lockedToast != null) {
            delay(2400L)
            lockedToast = null
        }
    }

    val visibleBuiltIn = remember(uiState.builtInPuzzles, selectedDiff) {
        if (selectedDiff == null) uiState.builtInPuzzles
        else uiState.builtInPuzzles.filter { it.difficulty == selectedDiff }
    }

    val unlockedCount = uiState.unlockedBuiltInCount()
    val completedBuiltIn = uiState.builtInPuzzles.count { it.id in snap.completions }
    val frontier = uiState.currentFrontierLevel()

    val highestUnlockedIdx = remember(visibleBuiltIn, snap.completions) {
        visibleBuiltIn.indexOfLast { uiState.isPuzzleUnlocked(it) }.coerceAtLeast(0)
    }
    val maxUnlockedPage = highestUnlockedIdx / MAX_VISIBLE_LEVELS
    var currentPage by remember(selectedDiff, maxUnlockedPage) { mutableIntStateOf(maxUnlockedPage) }

    val pagedLevels = remember(visibleBuiltIn, currentPage) {
        visibleBuiltIn.drop(currentPage * MAX_VISIBLE_LEVELS).take(MAX_VISIBLE_LEVELS)
    }
    val hasMoreAhead = ((currentPage + 1) * MAX_VISIBLE_LEVELS < visibleBuiltIn.size) ||
        (selectedDiff != null && selectedDiff != DifficultyId.MASTER)

    val firstShownNum = pagedLevels.firstOrNull()?.levelNumber
    val lastShownNum = pagedLevels.lastOrNull()?.levelNumber

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Səviyyələr", fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.8).sp, color = c.ink)
                Text(
                    text = "Açıq: $unlockedCount • Bitmiş: $completedBuiltIn",
                    fontSize = 12.5.sp,
                    color = c.textSecondary
                )
            }

            if (frontier != null && frontier.id !in snap.completions) {
                item {
                    val activePct = snap.sessions[frontier.id]?.takeIf { !it.isCompleted }
                        ?.let { CrosswordEngine.calculateProgress(frontier, it).fillPercent } ?: 0
                    GlassPanel(
                        onClick = { onPlay(frontier.id, GameMode.CLASSIC) },
                        shape = RoundedCornerShape(18.dp),
                        borderColor = c.accentCyan.copy(alpha = 0.65f),
                        elevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd)))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CARİ SƏVİYYƏ",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                    color = c.accentCyan
                                )
                                Text(
                                    text = frontier.levelNumber?.let { "Səviyyə $it — ${frontier.difficulty.labelAz}" } ?: frontier.title,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (activePct > 0) "Davam edir: $activePct% • ${frontier.rows}×${frontier.columns}" else "${frontier.rows}×${frontier.columns} • ${frontier.words.size} söz",
                                    fontSize = 11.5.sp,
                                    color = c.textSecondary
                                )
                            }
                            NeonGradientButton(
                                onClick = { onPlay(frontier.id, GameMode.CLASSIC) },
                                height = 38.dp,
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.width(96.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Oyna", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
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
                            label = { Text(diff.labelAz, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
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

            if (maxUnlockedPage > 0) {
                item {
                    GlassPanel(
                        shape = RoundedCornerShape(13.dp),
                        elevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val canPrev = currentPage > 0
                            val canNext = currentPage < maxUnlockedPage
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable(enabled = canPrev) { currentPage-- }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .alpha(if (canPrev) 1f else 0.35f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Əvvəlki", tint = c.accentCyan, modifier = Modifier.size(18.dp))
                                Text("Əvvəlki", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            }
                            Text(
                                text = if (firstShownNum != null && lastShownNum != null) "Səviyyə $firstShownNum–$lastShownNum" else "Bölmə ${currentPage + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.accentCyan
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable(enabled = canNext) { currentPage++ }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .alpha(if (canNext) 1f else 0.35f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Növbəti", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Növbəti", tint = c.accentCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            items(pagedLevels.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { puzzle ->
                        val isUnlocked = uiState.isPuzzleUnlocked(puzzle)
                        val isFrontier = frontier?.id == puzzle.id
                        LevelGridCard(
                            puzzle = puzzle,
                            uiState = uiState,
                            isUnlocked = isUnlocked,
                            isFrontier = isFrontier,
                            onClick = {
                                if (isUnlocked) {
                                    HapticManager.cellSelect(context, view, snap.settings.haptics)
                                    onPlay(puzzle.id, GameMode.CLASSIC)
                                } else {
                                    HapticManager.errorBump(context, view, snap.settings.haptics)
                                    val prevNum = (puzzle.levelNumber ?: 2) - 1
                                    lockedToast = "Bu səviyyəni açmaq üçün əvvəlcə Səviyyə $prevNum tamamlayın"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            if (hasMoreAhead) {
                item {
                    GlassPanel(
                        shape = RoundedCornerShape(18.dp),
                        borderColor = c.activeClueBorder,
                        elevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd)))
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accentCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Davamı var...",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.ink
                                )
                            }
                            Text(
                                text = "Səviyyələri tamamladıqca yeni mərhələlər avtomatik açılacaq",
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                repeat(3) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == 1) c.accentCyan else c.accentViolet.copy(alpha = 0.65f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (snap.customPuzzles.isNotEmpty() && selectedDiff == null) {
                item {
                    Text(
                        "YARADILMIŞ KROSSVORDLAR",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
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

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        AnimatedVisibility(
            visible = lockedToast != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            lockedToast?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (c.isDark) Color(0xFF202B4B) else Color.White,
                    border = BorderStroke(1.2.dp, c.accentViolet.copy(alpha = 0.75f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.accentViolet, modifier = Modifier.size(16.dp))
                        Text(msg, color = c.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
    isUnlocked: Boolean,
    isFrontier: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    val done = uiState.snapshot.completions[puzzle.id]
    val session = if (isUnlocked) uiState.snapshot.sessions[puzzle.id]?.takeIf { !it.isCompleted } else null
    val pct = if (session != null) CrosswordEngine.calculateProgress(puzzle, session).fillPercent else 0

    val borderCol = when {
        done != null -> c.success.copy(alpha = 0.65f)
        isFrontier -> c.accentCyan.copy(alpha = 0.78f)
        !isUnlocked -> c.borderSubtle.copy(alpha = 0.7f)
        else -> c.panelBorder
    }

    GlassPanel(
        onClick = onClick,
        modifier = modifier
            .height(108.dp)
            .alpha(if (isUnlocked) 1f else 0.56f),
        shape = RoundedCornerShape(16.dp),
        borderColor = borderCol,
        elevation = if (isUnlocked) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = puzzle.levelNumber?.let { "Səviyyə $it" } ?: puzzle.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        color = if (isUnlocked) c.ink else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("${puzzle.difficulty.labelAz} • ${puzzle.rows}×${puzzle.columns}", fontSize = 11.sp, color = c.textSecondary)
                }
                when {
                    done != null -> {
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
                    !isUnlocked -> {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(c.surfaceMuted)
                                .border(1.dp, c.borderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Bağlı", tint = c.textSecondary, modifier = Modifier.size(13.dp))
                        }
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
                !isUnlocked -> {
                    val prevNum = (puzzle.levelNumber ?: 2) - 1
                    Text(
                        text = "Səviyyə $prevNum tələb olunur",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                pct > 0 -> {
                    Column {
                        Text("Davam: $pct%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.accentCyan)
                        Spacer(modifier = Modifier.height(4.dp))
                        NeonProgressBar(progress = pct / 100f, height = 4.dp)
                    }
                }
                isFrontier -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${puzzle.words.size} söz", fontSize = 11.sp, color = c.textSecondary)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.coinBg)
                                .border(1.dp, c.coinBorder, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Açıq", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.coinText)
                        }
                    }
                }
                else -> Text("${puzzle.words.size} söz", fontSize = 11.5.sp, color = c.textSecondary)
            }
        }
    }
}
