package az.sozxana.app.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.CompletionOutcome
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.GameState
import az.sozxana.app.domain.model.HintType
import az.sozxana.app.domain.model.Position
import az.sozxana.app.domain.model.ProgressStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ToastTone { INFO, SUCCESS, ERROR }

data class PlayToast(
    val id: Long,
    val message: String,
    val tone: ToastTone = ToastTone.INFO
)

data class PlayUiState(
    val puzzle: CrosswordPuzzle? = null,
    val gameState: GameState? = null,
    val progress: ProgressStats? = null,
    val isPaused: Boolean = false,
    val timerStarted: Boolean = false,
    val completionOutcome: CompletionOutcome? = null,
    val extraHintDialogText: String? = null,
    val toast: PlayToast? = null,
    val lastCompletedWordFlash: String? = null,
    val lastEnteredCellKey: String? = null
)

class PlayViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PlayUiState())
    val uiState: StateFlow<PlayUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var toastJob: Job? = null
    private var lastTickRealtimeMs: Long = 0L
    private var appVm: AppViewModel? = null

    fun initialize(appViewModel: AppViewModel, puzzle: CrosswordPuzzle, mode: GameMode) {
        this.appVm = appViewModel
        val current = _uiState.value
        if (current.puzzle?.id == puzzle.id && current.gameState?.mode == mode && current.gameState.isCompleted.not()) {
            return
        }

        val saved = appViewModel.uiState.value.snapshot.sessions[puzzle.id]
        val state = if (saved != null && !saved.isCompleted && saved.mode == mode) {
            saved
        } else {
            val limit = if (mode == GameMode.TIME_ATTACK) puzzle.difficulty.timeAttackSeconds else null
            CrosswordEngine.createInitialGameState(puzzle, mode, limit)
        }

        _uiState.value = PlayUiState(
            puzzle = puzzle,
            gameState = state,
            progress = CrosswordEngine.calculateProgress(puzzle, state),
            timerStarted = state.elapsedSeconds > 0,
            isPaused = false,
            completionOutcome = null
        )
        startTimerLoopIfNeeded()
    }

    private fun startTimerLoopIfNeeded() {
        timerJob?.cancel()
        lastTickRealtimeMs = SystemClock.elapsedRealtime()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(300L)
                val ui = _uiState.value
                val gs = ui.gameState ?: continue
                if (!ui.timerStarted || ui.isPaused || gs.isCompleted || gs.isTimedOut) {
                    lastTickRealtimeMs = SystemClock.elapsedRealtime()
                    continue
                }
                val now = SystemClock.elapsedRealtime()
                val deltaSec = ((now - lastTickRealtimeMs) / 1000L).toInt()
                if (deltaSec >= 1) {
                    lastTickRealtimeMs += deltaSec * 1000L
                    val nextElapsed = gs.elapsedSeconds + deltaSec
                    val timedOut = gs.mode == GameMode.TIME_ATTACK &&
                        gs.timeLimitSeconds != null &&
                        nextElapsed >= gs.timeLimitSeconds
                    val updated = gs.copy(
                        elapsedSeconds = if (timedOut) gs.timeLimitSeconds!! else nextElapsed,
                        isTimedOut = timedOut
                    )
                    _uiState.value = ui.copy(gameState = updated)
                    if (timedOut) appVm?.saveSession(updated)
                }
            }
        }
    }

    private fun showToast(message: String, tone: ToastTone = ToastTone.INFO) {
        toastJob?.cancel()
        _uiState.value = _uiState.value.copy(toast = PlayToast(System.nanoTime(), message, tone))
        toastJob = viewModelScope.launch {
            delay(2300L)
            _uiState.value = _uiState.value.copy(toast = null)
        }
    }

    private fun commit(puzzle: CrosswordPuzzle, rawNext: GameState, enteredCellKey: String? = null) {
        val stats = CrosswordEngine.calculateProgress(puzzle, rawNext)
        val (addedScore, scoredIds) = ScoringEngine.calculateWordScoreDelta(
            stats.completedWordIds,
            rawNext.scoredWordIds
        )
        val flashedWord = if (addedScore > 0) {
            stats.completedWordIds.firstOrNull { it !in rawNext.scoredWordIds }
        } else null

        var next = rawNext.copy(
            score = rawNext.score + addedScore,
            scoredWordIds = scoredIds
        )

        var outcome: CompletionOutcome? = _uiState.value.completionOutcome
        if (stats.isSolved && !next.isCompleted) {
            val remaining = if (next.mode == GameMode.TIME_ATTACK && next.timeLimitSeconds != null) {
                (next.timeLimitSeconds!! - next.elapsedSeconds).coerceAtLeast(0)
            } else 0
            val finalScore = ScoringEngine.calculateFinalScore(
                baseWordScore = next.score,
                hintsUsed = next.hintsUsed,
                mistakes = next.mistakes,
                mode = next.mode,
                remainingSeconds = remaining
            )
            val stars = ScoringEngine.calculateStars(next.hintsUsed, next.mistakes)
            next = next.copy(score = finalScore, isCompleted = true)
            outcome = appVm?.recordCompletion(
                puzzle = puzzle,
                mode = next.mode,
                score = finalScore,
                timeSeconds = next.elapsedSeconds,
                stars = stars,
                mistakes = next.mistakes,
                hintsUsed = next.hintsUsed,
                dailyDate = if (next.mode == GameMode.DAILY) AzLocale.formatBakuDate() else null
            )
        } else if (!next.isCompleted) {
            appVm?.saveSession(next)
        }

        _uiState.value = _uiState.value.copy(
            gameState = next,
            progress = stats,
            completionOutcome = outcome,
            lastCompletedWordFlash = flashedWord ?: _uiState.value.lastCompletedWordFlash,
            lastEnteredCellKey = enteredCellKey
        )
    }

    fun onEnterLetter(letter: String) {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return
        val gs = ui.gameState ?: return
        if (ui.isPaused || gs.isCompleted || gs.isTimedOut) return
        if (!ui.timerStarted) {
            lastTickRealtimeMs = SystemClock.elapsedRealtime()
            _uiState.value = ui.copy(timerStarted = true)
        }
        val settings = appVm?.uiState?.value?.snapshot?.settings
        val enteredKey = gs.selectedCell?.let { CrosswordEngine.cellKey(it.row, it.col) }
        var next = CrosswordEngine.enterLetter(puzzle, gs, letter, settings?.autoAdvance ?: true)
        if (settings?.autoCheck == true) {
            val checked = CrosswordEngine.checkPuzzle(puzzle, next)
            next = next.copy(verifiedCells = checked.correctKeys, wrongCells = checked.wrongKeys)
        }
        commit(puzzle, next, enteredCellKey = enteredKey)
    }

    fun onBackspace() {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return
        val gs = ui.gameState ?: return
        if (ui.isPaused || gs.isCompleted || gs.isTimedOut) return
        if (!ui.timerStarted) {
            lastTickRealtimeMs = SystemClock.elapsedRealtime()
            _uiState.value = ui.copy(timerStarted = true)
        }
        commit(puzzle, CrosswordEngine.deleteLetter(puzzle, gs))
    }

    fun onSelectCell(pos: Position) {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return
        val gs = ui.gameState ?: return
        if (ui.isPaused || gs.isCompleted) return
        if (!ui.timerStarted) {
            lastTickRealtimeMs = SystemClock.elapsedRealtime()
            _uiState.value = ui.copy(timerStarted = true)
        }
        val next = CrosswordEngine.selectCell(puzzle, gs, pos)
        _uiState.value = _uiState.value.copy(gameState = next)
        appVm?.saveSession(next)
    }

    fun onSelectClue(wordId: String) {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return
        val gs = ui.gameState ?: return
        if (ui.isPaused || gs.isCompleted) return
        if (!ui.timerStarted) {
            lastTickRealtimeMs = SystemClock.elapsedRealtime()
            _uiState.value = ui.copy(timerStarted = true)
        }
        val next = CrosswordEngine.selectWord(puzzle, gs, wordId)
        _uiState.value = _uiState.value.copy(gameState = next)
        appVm?.saveSession(next)
    }

    fun onToggleDirection() {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return
        val gs = ui.gameState ?: return
        val next = CrosswordEngine.toggleDirectionAtCurrentCell(puzzle, gs)
        _uiState.value = ui.copy(gameState = next)
    }

    fun onPrevClue() {
        val puzzle = _uiState.value.puzzle ?: return
        val gs = _uiState.value.gameState ?: return
        CrosswordEngine.getPreviousWord(puzzle, gs.selectedWordId)?.let { onSelectClue(it.id) }
    }

    fun onNextClue() {
        val puzzle = _uiState.value.puzzle ?: return
        val gs = _uiState.value.gameState ?: return
        CrosswordEngine.getNextWord(puzzle, gs.selectedWordId)?.let { onSelectClue(it.id) }
    }

    fun onCheckActiveWord(): Int {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return 0
        val gs = ui.gameState ?: return 0
        val wordId = gs.selectedWordId ?: return 0
        if (!ui.timerStarted) _uiState.value = ui.copy(timerStarted = true)

        val res = CrosswordEngine.checkWord(puzzle, gs, wordId)
        commit(puzzle, res.state)
        when {
            res.wrongKeys.isNotEmpty() -> showToast("${res.wrongKeys.size} səhv hərf tapıldı", ToastTone.ERROR)
            res.isCorrect -> showToast("Söz tam düzgündür!", ToastTone.SUCCESS)
            else -> showToast("Bu sözdə boş xanalar var", ToastTone.INFO)
        }
        return res.wrongKeys.size
    }

    fun onUseHint(type: HintType): Boolean {
        val ui = _uiState.value
        val puzzle = ui.puzzle ?: return false
        val gs = ui.gameState ?: return false
        val vm = appVm ?: return false
        if (gs.isCompleted) return false

        val coins = vm.uiState.value.snapshot.wallet.balance
        if (coins < type.price) {
            showToast("Kifayət qədər qızılınız yoxdur.", ToastTone.ERROR)
            return false
        }

        return when (type) {
            HintType.REVEAL_LETTER -> {
                val res = CrosswordEngine.revealLetter(puzzle, gs)
                if (res.revealedKey == null) {
                    showToast("Bu xana artıq düzgündür.", ToastTone.INFO)
                    false
                } else if (!vm.spendCoins(type.price, type.labelAz, "hint_ltr_${gs.sessionId}_${res.revealedKey}")) {
                    showToast("Kifayət qədər qızılınız yoxdur.", ToastTone.ERROR)
                    false
                } else {
                    commit(puzzle, res.state, enteredCellKey = res.revealedKey)
                    showToast("Bir hərf açıldı", ToastTone.SUCCESS)
                    true
                }
            }
            HintType.SHOW_MISTAKES -> {
                val res = CrosswordEngine.checkPuzzle(puzzle, gs)
                if (res.wrongKeys.isEmpty()) {
                    showToast("Hazırda səhv hərf tapılmadı.", ToastTone.SUCCESS)
                    true
                } else if (!vm.spendCoins(type.price, type.labelAz, "hint_err_${gs.sessionId}_${System.currentTimeMillis()}")) {
                    showToast("Kifayət qədər qızılınız yoxdur.", ToastTone.ERROR)
                    false
                } else {
                    commit(puzzle, res.state.copy(hintsUsed = gs.hintsUsed + 1))
                    showToast("${res.wrongKeys.size} səhv hərf işarələndi", ToastTone.INFO)
                    true
                }
            }
            HintType.EXTRA_HINT -> {
                val word = CrosswordEngine.getWordById(puzzle, gs.selectedWordId) ?: return false
                val text = word.additionalHint
                    ?: "Söz \"${word.answer.first()}\" hərfi ilə başlayır və ${word.answer.length} hərflidir."
                if (word.id in gs.extraHintWordIds) {
                    _uiState.value = ui.copy(extraHintDialogText = text)
                    true
                } else if (!vm.spendCoins(type.price, type.labelAz, "hint_ext_${gs.sessionId}_${word.id}")) {
                    showToast("Kifayət qədər qızılınız yoxdur.", ToastTone.ERROR)
                    false
                } else {
                    val next = gs.copy(
                        extraHintWordIds = gs.extraHintWordIds + word.id,
                        hintsUsed = gs.hintsUsed + 1
                    )
                    commit(puzzle, next)
                    _uiState.value = _uiState.value.copy(extraHintDialogText = text)
                    true
                }
            }
            HintType.REVEAL_WORD -> {
                val word = CrosswordEngine.getWordById(puzzle, gs.selectedWordId) ?: return false
                val res = CrosswordEngine.revealWord(puzzle, gs)
                if (res.revealedCount == 0) {
                    showToast("Bu söz artıq tam düzgündür.", ToastTone.INFO)
                    false
                } else if (!vm.spendCoins(type.price, type.labelAz, "hint_wrd_${gs.sessionId}_${word.id}")) {
                    showToast("Kifayət qədər qızılınız yoxdur.", ToastTone.ERROR)
                    false
                } else {
                    commit(puzzle, res.state)
                    showToast("Söz tam açıldı", ToastTone.SUCCESS)
                    true
                }
            }
        }
    }

    fun dismissExtraHint() {
        _uiState.value = _uiState.value.copy(extraHintDialogText = null)
    }

    fun setPaused(paused: Boolean) {
        if (!paused) lastTickRealtimeMs = SystemClock.elapsedRealtime()
        _uiState.value = _uiState.value.copy(isPaused = paused)
        if (paused) _uiState.value.gameState?.let { if (!it.isCompleted) appVm?.saveSession(it) }
    }

    fun restart() {
        val puzzle = _uiState.value.puzzle ?: return
        val mode = _uiState.value.gameState?.mode ?: GameMode.CLASSIC
        appVm?.clearSession(puzzle.id)
        val limit = if (mode == GameMode.TIME_ATTACK) puzzle.difficulty.timeAttackSeconds else null
        val fresh = CrosswordEngine.createInitialGameState(puzzle, mode, limit)
        _uiState.value = PlayUiState(
            puzzle = puzzle,
            gameState = fresh,
            progress = CrosswordEngine.calculateProgress(puzzle, fresh),
            timerStarted = false,
            isPaused = false,
            completionOutcome = null
        )
    }

    fun persistOnPause() {
        val ui = _uiState.value
        val gs = ui.gameState ?: return
        if (!gs.isCompleted) {
            appVm?.saveSession(gs)
            if (ui.timerStarted) setPaused(true)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        toastJob?.cancel()
    }
}
