package az.sozxana.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.engine.LevelProgression
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.HintType
import az.sozxana.app.domain.model.KeyboardLayoutStyle
import az.sozxana.app.ui.components.AzerbaijaniKeyboard
import az.sozxana.app.ui.components.CrosswordBoard
import az.sozxana.app.ui.components.GlassPanel
import az.sozxana.app.ui.components.HapticManager
import az.sozxana.app.ui.components.NeonGradientButton
import az.sozxana.app.ui.components.NeonProgressBar
import az.sozxana.app.ui.components.SoxzanaLogo
import az.sozxana.app.ui.theme.SoxzanaTheme
import az.sozxana.app.viewmodel.AppViewModel
import az.sozxana.app.viewmodel.PlayViewModel
import az.sozxana.app.viewmodel.ToastTone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(
    appViewModel: AppViewModel,
    puzzleId: String,
    mode: GameMode,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit,
    onNavigateNextLevel: (String) -> Unit,
    playViewModel: PlayViewModel = viewModel()
) {
    val c = SoxzanaTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appState by appViewModel.uiState.collectAsState()
    val playState by playViewModel.uiState.collectAsState()

    var showHintSheet by remember { mutableStateOf(false) }
    var showCluesSheet by remember { mutableStateOf(false) }
    var clueTabHorizontal by remember { mutableStateOf(true) }

    val resolvedPuzzle = remember(puzzleId, mode, appState.loaded, appState.allPuzzles) {
        if (mode == GameMode.DAILY) appViewModel.getDailyPuzzle()
        else appViewModel.getPuzzleById(puzzleId) ?: appState.allPuzzles.firstOrNull()
    }

    val isLocked = appState.loaded && mode != GameMode.DAILY &&
        resolvedPuzzle != null && !appState.isPuzzleUnlocked(resolvedPuzzle)

    LaunchedEffect(isLocked) {
        if (isLocked) onBack()
    }

    if (isLocked) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Bu səviyyə hələ açıq deyil.", color = c.textSecondary)
        }
        return
    }

    LaunchedEffect(resolvedPuzzle?.id, mode) {
        resolvedPuzzle?.let { playViewModel.initialize(appViewModel, it, mode) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                playViewModel.persistOnPause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val puzzle = playState.puzzle
    val gs = playState.gameState
    val progress = playState.progress
    val settings = appState.snapshot.settings
    val coins = appState.snapshot.wallet.balance

    if (puzzle == null || gs == null || progress == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Krossvord yüklənir...", color = c.textSecondary)
        }
        return
    }

    val activeWord = CrosswordEngine.getWordById(puzzle, gs.selectedWordId)
    var prevCompletedCount by remember(puzzle.id) { mutableStateOf(progress.completedWordIds.size) }
    LaunchedEffect(progress.completedWordIds.size) {
        if (progress.completedWordIds.size > prevCompletedCount) {
            HapticManager.wordSuccess(context, view, settings.haptics)
        }
        prevCompletedCount = progress.completedWordIds.size
    }
    val activeWordIndex = puzzle.words.indexOfFirst { it.id == gs.selectedWordId }.let { if (it >= 0) it + 1 else 1 }
    val displayTime = if (gs.mode == GameMode.TIME_ATTACK && gs.timeLimitSeconds != null) {
        (gs.timeLimitSeconds!! - gs.elapsedSeconds).coerceAtLeast(0)
    } else gs.elapsedSeconds
    val isTimeLow = gs.mode == GameMode.TIME_ATTACK && displayTime <= 30

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // === GLASS TOP HEADER ===
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.navBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            playViewModel.persistOnPause()
                            onBack()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink, modifier = Modifier.size(20.dp))
                    }

                    SoxzanaLogo(fontSize = 17.sp, crestSize = 28.dp)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onToggleTheme, modifier = Modifier.size(34.dp)) {
                            Icon(
                                if (c.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Tema",
                                tint = c.accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { playViewModel.setPaused(true) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Fasilə", tint = c.ink, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Parametrlər", tint = c.ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // 3-column Glass Stats Strip matching HTML .stats
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceMuted)
                        .border(1.dp, c.panelBorder, RoundedCornerShape(12.dp))
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("Vaxt", fontSize = 9.5.sp, color = c.textSecondary)
                        Text(
                            text = AzLocale.formatTimer(displayTime),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTimeLow) c.error else c.ink
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(c.borderSubtle))
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text("Tapılan söz", fontSize = 9.5.sp, color = c.textSecondary)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${progress.completedWordIds.size}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.ink)
                            Text(" / ${puzzle.words.size}", fontSize = 11.sp, color = c.textSecondary)
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(c.borderSubtle))
                    Column(modifier = Modifier.weight(1.15f).padding(horizontal = 10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Tərəqqi", fontSize = 9.5.sp, color = c.textSecondary)
                            Text("${progress.fillPercent}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.accentCyan)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        NeonProgressBar(progress = progress.fillPercent / 100f, height = 4.dp)
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = c.navBorder)

            // === ACTIVE CLUE CARD (matching HTML .activeclue) ===
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd)))
                        .border(1.dp, c.activeClueBorder, RoundedCornerShape(13.dp))
                        .clickable {
                            activeWord?.let { clueTabHorizontal = Directions.isHorizontal(it.direction) }
                            showCluesSheet = true
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Glowing violet number badge matching .cluenum
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(6.dp, RoundedCornerShape(9.dp), ambientColor = c.accentVioletBright, spotColor = c.accentVioletBright)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFB08AFF), Color(0xFF7356E4)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$activeWordIndex",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    AnimatedContent(
                        targetState = activeWord,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                        label = "clue"
                    ) { word ->
                        Column {
                            if (word != null) {
                                Text(
                                    text = "${AzLocale.directionLabelAz(word.direction).uppercase()} · ${word.answer.length} HƏRF",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = if (c.isDark) Color(0xFFC6B2FF) else Color(0xFF6849BD)
                                )
                                Text(
                                    text = word.clue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = c.ink,
                                    maxLines = 2,
                                    lineHeight = 16.sp,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text("Sual seçin", fontSize = 13.sp, color = c.textSecondary)
                            }
                        }
                    }

                    IconButton(onClick = playViewModel::onNextClue, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Növbəti sual",
                            tint = c.accentCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // === HARDWARE-ACCELERATED NEON/AURORA CANVAS BOARD ===
            CrosswordBoard(
                puzzle = puzzle,
                userLetters = gs.userLetters,
                revealedCells = gs.revealedCells,
                verifiedCells = gs.verifiedCells,
                wrongCells = gs.wrongCells,
                selectedCell = gs.selectedCell,
                selectedWordId = gs.selectedWordId,
                showMistakes = settings.showMistakes,
                completedWordIds = progress.completedWordIds,
                animationsEnabled = settings.animations,
                onSelectAnswerCell = { pos ->
                    HapticManager.cellSelect(context, view, settings.haptics)
                    playViewModel.onSelectCell(pos)
                },
                onSelectClue = { wordId ->
                    HapticManager.cellSelect(context, view, settings.haptics)
                    playViewModel.onSelectClue(wordId)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            // === ACTION TOOLS STRIP (matching HTML .tools) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonGradientButton(
                    onClick = {
                        val wrongCount = playViewModel.onCheckActiveWord()
                        if (wrongCount > 0) {
                            HapticManager.errorBump(context, view, settings.haptics)
                        } else if (CrosswordEngine.getWordById(puzzle, gs.selectedWordId)?.id in progress.completedWordIds) {
                            HapticManager.wordSuccess(context, view, settings.haptics)
                        } else {
                            HapticManager.cellSelect(context, view, settings.haptics)
                        }
                    },
                    height = 40.dp,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1.15f)
                ) {
                    Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Yoxla", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                ToolGlassPill(
                    icon = Icons.Rounded.Lightbulb,
                    label = "İpucu",
                    badge = "$coins",
                    onClick = { showHintSheet = true },
                    modifier = Modifier.weight(1.15f)
                )

                ToolGlassPill(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Yön",
                    onClick = playViewModel::onToggleDirection,
                    modifier = Modifier.weight(0.78f)
                )

                ToolGlassPill(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    label = "Sil",
                    onClick = playViewModel::onBackspace,
                    modifier = Modifier.weight(0.72f)
                )
            }

            // === CUSTOM 32-LETTER AZERBAIJANI KEYBOARD ===
            AzerbaijaniKeyboard(
                onKey = playViewModel::onEnterLetter,
                onBackspace = playViewModel::onBackspace,
                hapticsEnabled = settings.haptics,
                compact = settings.keyboardLayout == KeyboardLayoutStyle.COMPACT,
                enabled = !gs.isCompleted && !gs.isTimedOut && !playState.isPaused
            )
        }

        // Floating Toast
        AnimatedVisibility(
            visible = playState.toast != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 104.dp)
        ) {
            playState.toast?.let { toast ->
                val border = when (toast.tone) {
                    ToastTone.ERROR -> c.error
                    ToastTone.SUCCESS -> c.success
                    ToastTone.INFO -> c.accentCyan
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (c.isDark) Color(0xFF202B4B) else Color.White,
                    border = BorderStroke(1.2.dp, border),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = toast.message,
                        color = c.ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }

    // === INTERACTIVE CLUES ("SUALLAR") BOTTOM SHEET ===
    if (showCluesSheet) {
        val hWords = puzzle.words.filter { Directions.isHorizontal(it.direction) }
        val vWords = puzzle.words.filter { !Directions.isHorizontal(it.direction) }
        val shown = if (clueTabHorizontal) hWords else vWords
        val solvedSet = progress.completedWordIds.toSet()

        ModalBottomSheet(
            onDismissRequest = { showCluesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Suallar", fontWeight = FontWeight.Bold, fontSize = 21.sp, color = c.ink)
                    Text("${puzzle.words.size} sual", fontSize = 12.sp, color = c.textSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(c.surfaceMuted)
                        .border(1.dp, c.panelBorder, RoundedCornerShape(11.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(true to "↔  Üfüqi (${hWords.size})", false to "↕  Şaquli (${vWords.size})").forEach { (isH, label) ->
                        val active = clueTabHorizontal == isH
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .border(if (active) 1.dp else 0.dp, if (active) c.activeClueBorder else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { clueTabHorizontal = isH }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (active) c.ink else c.textSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(shown) { idx, w ->
                        val isActive = w.id == gs.selectedWordId
                        val isDone = w.id in solvedSet
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isActive) Brush.horizontalGradient(listOf(c.activeClueStart, c.activeClueEnd))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .border(if (isActive) 1.dp else 0.dp, if (isActive) c.activeClueBorder else Color.Transparent, RoundedCornerShape(11.dp))
                                .clickable {
                                    playViewModel.onSelectClue(w.id)
                                    showCluesSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = String.format("%02d", idx + 1),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isActive) c.accentViolet else c.textSecondary
                            )
                            Text(
                                text = w.clue,
                                fontSize = 13.sp,
                                color = c.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isDone) "✓" else "${w.answer.length} hərf",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) c.success else c.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    // === HINT BOTTOM SHEET ===
    if (showHintSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHintSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text("İpucu seçin", fontWeight = FontWeight.Bold, fontSize = 21.sp, color = c.ink)
                Text("Cari balans: $coins qızıl", fontSize = 13.sp, color = c.coinText)
                Spacer(modifier = Modifier.height(14.dp))

                HintType.entries.forEach { type ->
                    val affordable = coins >= type.price
                    GlassPanel(
                        onClick = { if (playViewModel.onUseHint(type)) showHintSheet = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.labelAz, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (affordable) c.ink else c.textSecondary)
                                Text(type.descriptionAz, fontSize = 12.sp, color = c.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (affordable) c.coinBg else c.surfaceMuted)
                                    .border(1.dp, if (affordable) c.coinBorder else c.borderSubtle, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text("✦ ${type.price}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (affordable) c.coinText else c.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    // === EXTRA HINT DIALOG ===
    playState.extraHintDialogText?.let { text ->
        Dialog(onDismissRequest = playViewModel::dismissExtraHint) {
            GlassPanel(shape = RoundedCornerShape(22.dp), borderColor = c.accentViolet) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = c.accentCyan, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Əlavə ipucu", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = c.ink)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text, fontSize = 14.sp, color = c.textSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    NeonGradientButton(onClick = playViewModel::dismissExtraHint, modifier = Modifier.fillMaxWidth()) {
                        Text("Başa düşdüm", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }

    // === PAUSE DIALOG ===
    if (playState.isPaused && !gs.isCompleted) {
        Dialog(onDismissRequest = { playViewModel.setPaused(false) }) {
            GlassPanel(shape = RoundedCornerShape(22.dp), borderColor = c.accentViolet) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Fasilə", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tərəqqiniz avtomatik saxlanılıb.", fontSize = 13.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))
                    NeonGradientButton(onClick = { playViewModel.setPaused(false) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Davam et", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = playViewModel::restart,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, c.panelBorder)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = c.ink)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yenidən başla", color = c.ink, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onOpenHome) {
                        Text("Ana səhifə", color = c.textSecondary)
                    }
                }
            }
        }
    }

    // === TIME OUT DIALOG ===
    if (gs.isTimedOut && !gs.isCompleted) {
        Dialog(onDismissRequest = {}) {
            GlassPanel(shape = RoundedCornerShape(22.dp), borderColor = c.error) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.error, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Vaxt bitdi!", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Text("Tamamlanma: ${progress.solvePercent}%", fontSize = 14.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))
                    NeonGradientButton(onClick = playViewModel::restart, modifier = Modifier.fillMaxWidth()) {
                        Text("Yenidən oyna", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    TextButton(onClick = onOpenHome) { Text("Ana səhifə", color = c.textSecondary) }
                }
            }
        }
    }

    // === VICTORY DIALOG ===
    if (gs.isCompleted && playState.completionOutcome != null) {
        val outcome = playState.completionOutcome!!
        val stars = ScoringEngine.calculateStars(gs.hintsUsed, gs.mistakes)
        Dialog(onDismissRequest = {}) {
            GlassPanel(shape = RoundedCornerShape(24.dp), borderColor = c.accentCyan) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (n in 1..3) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (n <= stars) Color(0xFFFFC857) else c.borderSubtle,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Təbriklər!", fontWeight = FontWeight.Bold, fontSize = 27.sp, color = c.ink)
                    Text("Krossvordu uğurla tamamladınız!", fontSize = 13.5.sp, color = c.textSecondary)

                    if (outcome.isNewPersonalBest) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.successBg)
                                .border(1.dp, c.success.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Yeni şəxsi rekord!", color = c.success, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VictoryStatBox("Yekun xal", "${gs.score}", Modifier.weight(1f))
                        VictoryStatBox("Vaxt", AzLocale.formatTimer(gs.elapsedSeconds), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VictoryStatBox("Səhvlər", "${gs.mistakes}", Modifier.weight(1f))
                        VictoryStatBox("İpucları", "${gs.hintsUsed}", Modifier.weight(1f))
                    }

                    if (outcome.coinsEarned > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.coinBg)
                                .border(1.dp, c.coinBorder, RoundedCornerShape(12.dp))
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✦ +${outcome.coinsEarned} qızıl qazandınız!", fontWeight = FontWeight.Bold, color = c.coinText, fontSize = 14.sp)
                        }
                    }

                    if (outcome.newlyUnlockedAchievements.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Yeni nailiyyət: ${outcome.newlyUnlockedAchievements.joinToString(", ")}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.success,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    val nextSeq = LevelProgression.nextSequentialBuiltIn(puzzle, appState.builtInPuzzles)
                    NeonGradientButton(
                        onClick = {
                            if (nextSeq != null) {
                                onNavigateNextLevel(nextSeq.id)
                            } else {
                                onOpenHome()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (nextSeq != null) "Növbəti səviyyə (${nextSeq.levelNumber})" else "Ana səhifəyə qayıt",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = playViewModel::restart,
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, c.panelBorder)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.ink)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yenidən", fontSize = 13.sp, color = c.ink)
                        }
                        OutlinedButton(
                            onClick = {
                                val shareText = "SözXana — ${puzzle.title}\n${"⭐".repeat(stars)} | Xal: ${gs.score} | Vaxt: ${AzLocale.formatTimer(gs.elapsedSeconds)}\nSən də sına!"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Nəticəni paylaş"))
                            },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, c.panelBorder)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.ink)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş", fontSize = 13.sp, color = c.ink)
                        }
                    }

                    TextButton(onClick = onOpenHome) { Text("Ana səhifə", color = c.textSecondary) }
                }
            }
        }
    }
}

@Composable
private fun ToolGlassPill(
    icon: ImageVector,
    label: String,
    badge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SoxzanaTheme.colors
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (c.isDark) Color(0x66303A5B) else Color(0xFFF2F4FF))
            .border(1.dp, if (c.isDark) Color(0x38A7B4FF) else Color(0xFFD9DEF3), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (c.isDark) Color(0xFFDBE3FF) else Color(0xFF414B77), modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
        if (badge != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(badge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.accentCyan, maxLines = 1)
        }
    }
}

@Composable
private fun VictoryStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val c = SoxzanaTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceMuted)
            .border(1.dp, c.panelBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Column {
            Text(label, fontSize = 11.sp, color = c.textSecondary)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink)
        }
    }
}
