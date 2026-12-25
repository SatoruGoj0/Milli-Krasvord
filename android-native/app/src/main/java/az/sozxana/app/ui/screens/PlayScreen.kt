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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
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
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.HintType
import az.sozxana.app.domain.model.KeyboardLayoutStyle
import az.sozxana.app.ui.components.AzerbaijaniKeyboard
import az.sozxana.app.ui.components.CrosswordBoard
import az.sozxana.app.ui.components.SoxzanaLogo
import az.sozxana.app.ui.theme.NotoSerifFamily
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
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit,
    onNavigateNextLevel: (String) -> Unit,
    playViewModel: PlayViewModel = viewModel()
) {
    val c = SoxzanaTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val appState by appViewModel.uiState.collectAsState()
    val playState by playViewModel.uiState.collectAsState()

    var showHintSheet by remember { mutableStateOf(false) }

    val resolvedPuzzle = remember(puzzleId, mode, appState.loaded, appState.allPuzzles) {
        if (mode == GameMode.DAILY) appViewModel.getDailyPuzzle()
        else appViewModel.getPuzzleById(puzzleId) ?: appState.allPuzzles.firstOrNull()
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bg),
            contentAlignment = Alignment.Center
        ) {
            Text("Krossvord yüklənir...", color = c.textSecondary)
        }
        return
    }

    val activeWord = CrosswordEngine.getWordById(puzzle, gs.selectedWordId)
    val displayTime = if (gs.mode == GameMode.TIME_ATTACK && gs.timeLimitSeconds != null) {
        (gs.timeLimitSeconds!! - gs.elapsedSeconds).coerceAtLeast(0)
    } else gs.elapsedSeconds
    val isTimeLow = gs.mode == GameMode.TIME_ATTACK && displayTime <= 30

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // === COMPACT 2-ROW EDITORIAL HEADER ===
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = c.surface,
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            playViewModel.persistOnPause()
                            onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = c.ink)
                        }

                        SoxzanaLogo(fontSize = 20.sp, dotSize = 6.dp)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { playViewModel.setPaused(true) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Fasilə", tint = c.ink, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onOpenSettings, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Parametrlər", tint = c.ink, modifier = Modifier.size(19.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (gs.mode) {
                                GameMode.DAILY -> "Günün krossvordu"
                                GameMode.TIME_ATTACK -> "Vaxtla yarış"
                                else -> puzzle.levelNumber?.let { "Səviyyə $it" } ?: puzzle.title
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            shape = CircleShape,
                            color = if (isTimeLow) c.errorBg else c.surfaceMuted
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (isTimeLow) c.error else c.ink,
                                    modifier = Modifier.size(13.5.dp)
                                )
                                Text(
                                    text = AzLocale.formatTimer(displayTime),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTimeLow) c.error else c.ink
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 2.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFD9A300),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$coins",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.ink
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress.fillPercent / 100f },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.5.dp)
                                .clip(CircleShape),
                            color = if (progress.isSolved) c.success else c.gold,
                            trackColor = c.surfaceMuted,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${progress.fillPercent}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textSecondary
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = c.borderSubtle)

            // === HARDWARE-ACCELERATED CROSSWORD BOARD ===
            CrosswordBoard(
                puzzle = puzzle,
                userLetters = gs.userLetters,
                revealedCells = gs.revealedCells,
                verifiedCells = gs.verifiedCells,
                wrongCells = gs.wrongCells,
                selectedCell = gs.selectedCell,
                selectedWordId = gs.selectedWordId,
                showMistakes = settings.showMistakes,
                onSelectAnswerCell = playViewModel::onSelectCell,
                onSelectClue = playViewModel::onSelectClue,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            // === ACTIVE CLUE RIBBON + ACTION STRIP ===
            HorizontalDivider(thickness = 0.8.dp, color = c.borderSubtle)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = c.surface
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = playViewModel::onPrevClue,
                            shape = RoundedCornerShape(10.dp),
                            color = c.surfaceMuted,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Əvvəlki sual", tint = c.ink)
                            }
                        }

                        AnimatedContent(
                            targetState = activeWord,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            label = "clueText"
                        ) { word ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (word != null) {
                                    Text(
                                        text = "${word.answer.length} hərf  •  ${AzLocale.directionLabelAz(word.direction).uppercase()}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = c.goldDeep
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = word.clue,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.ink,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        lineHeight = 17.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text("Xana seçin", fontSize = 13.sp, color = c.textSecondary)
                                }
                            }
                        }

                        Surface(
                            onClick = playViewModel::onNextClue,
                            shape = RoundedCornerShape(10.dp),
                            color = c.surfaceMuted,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Növbəti sual", tint = c.ink)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Action Pills: İpucu / Yoxla / İstiqamət / Sil
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        GameActionPill(
                            icon = Icons.Rounded.Lightbulb,
                            label = "İpucu",
                            bg = c.activeWord,
                            fg = Color(0xFF0E1A2E),
                            border = Color(0xFFE3BE00),
                            onClick = { showHintSheet = true },
                            modifier = Modifier.weight(1.1f)
                        )
                        GameActionPill(
                            icon = Icons.Rounded.CheckCircleOutline,
                            label = "Yoxla",
                            bg = c.successBg,
                            fg = c.success,
                            border = c.success.copy(alpha = 0.5f),
                            onClick = { playViewModel.onCheckActiveWord() },
                            modifier = Modifier.weight(1.1f)
                        )
                        GameActionPill(
                            icon = Icons.Rounded.SwapHoriz,
                            label = "Yön",
                            bg = c.surfaceMuted,
                            fg = c.ink,
                            border = c.borderSubtle,
                            onClick = playViewModel::onToggleDirection,
                            modifier = Modifier.weight(0.9f)
                        )
                        GameActionPill(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            label = "Sil",
                            bg = c.surfaceMuted,
                            fg = c.ink,
                            border = c.borderSubtle,
                            onClick = playViewModel::onBackspace,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }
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

        // Floating Toast Feedback
        AnimatedVisibility(
            visible = playState.toast != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 96.dp)
        ) {
            playState.toast?.let { toast ->
                val bg = when (toast.tone) {
                    ToastTone.ERROR -> c.error
                    ToastTone.SUCCESS -> c.success
                    ToastTone.INFO -> Color(0xFF0E1A2E)
                }
                Surface(
                    shape = CircleShape,
                    color = bg,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = toast.message,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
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
                Text("İpucu seçin", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = c.ink)
                Text("Cari balans: $coins qızıl", fontSize = 13.sp, color = c.textSecondary)
                Spacer(modifier = Modifier.height(14.dp))

                HintType.entries.forEach { type ->
                    val affordable = coins >= type.price
                    Surface(
                        onClick = {
                            if (playViewModel.onUseHint(type)) {
                                showHintSheet = false
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = c.surfaceMuted,
                        border = BorderStroke(1.dp, c.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.labelAz, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = if (affordable) c.ink else c.textSecondary)
                                Text(type.descriptionAz, fontSize = 12.sp, color = c.textSecondary)
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (affordable) c.gold else c.borderSubtle
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFF0E1A2E), modifier = Modifier.size(14.dp))
                                    Text("${type.price}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E1A2E))
                                }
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
            Surface(shape = RoundedCornerShape(22.dp), color = c.surface) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFFD9A300), modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Əlavə ipucu", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = c.ink)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text, fontSize = 14.sp, color = c.textSecondary, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = playViewModel::dismissExtraHint,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF0E1A2E))
                    ) {
                        Text("Başa düşdüm", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // === PAUSE DIALOG ===
    if (playState.isPaused && !gs.isCompleted) {
        Dialog(onDismissRequest = { playViewModel.setPaused(false) }) {
            Surface(shape = RoundedCornerShape(22.dp), color = c.surface) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Fasilə", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tərəqqiniz avtomatik saxlanılıb.", fontSize = 13.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { playViewModel.setPaused(false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF0E1A2E))
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Davam et", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = playViewModel::restart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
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
            Surface(shape = RoundedCornerShape(22.dp), color = c.surface) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.error, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Vaxt bitdi!", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.ink)
                    Text("Tamamlanma: ${progress.solvePercent}%", fontSize = 14.sp, color = c.textSecondary)
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = playViewModel::restart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF0E1A2E))
                    ) {
                        Text("Yenidən oyna", fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onOpenHome) {
                        Text("Ana səhifə", color = c.textSecondary)
                    }
                }
            }
        }
    }

    // === VICTORY COMPLETION DIALOG ===
    if (gs.isCompleted && playState.completionOutcome != null) {
        val outcome = playState.completionOutcome!!
        val stars = ScoringEngine.calculateStars(gs.hintsUsed, gs.mistakes)
        Dialog(onDismissRequest = {}) {
            Surface(shape = RoundedCornerShape(24.dp), color = c.surface) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (n in 1..3) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (n <= stars) Color(0xFFFFC400) else c.borderSubtle,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Təbriklər!", fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = c.ink)
                    Text("Krossvordu uğurla tamamladınız!", fontSize = 13.5.sp, color = c.textSecondary)

                    if (outcome.isNewPersonalBest) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(shape = CircleShape, color = c.successBg) {
                            Text(
                                "Yeni şəxsi rekord!",
                                color = c.success,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = c.activeWord
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFFD9A300), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("+${outcome.coinsEarned} qızıl qazandınız!", fontWeight = FontWeight.Bold, color = Color(0xFF0E1A2E), fontSize = 14.sp)
                            }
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

                    Button(
                        onClick = {
                            val list = appState.allPuzzles
                            val idx = list.indexOfFirst { it.id == puzzle.id }
                            val next = list.getOrNull(idx + 1) ?: list.firstOrNull()
                            if (next != null) onNavigateNextLevel(next.id)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.gold, contentColor = Color(0xFF0E1A2E))
                    ) {
                        Text("Növbəti səviyyə", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = playViewModel::restart,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(12.dp)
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
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.ink)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paylaş", fontSize = 13.sp, color = c.ink)
                        }
                    }

                    TextButton(onClick = onOpenHome) {
                        Text("Ana səhifə", color = c.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(11.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun VictoryStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val c = SoxzanaTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = c.surfaceMuted,
        border = BorderStroke(1.dp, c.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, fontSize = 11.sp, color = c.textSecondary)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink)
        }
    }
}
