package az.sozxana.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import az.sozxana.app.data.AchievementsCatalog
import az.sozxana.app.data.AssetLoader
import az.sozxana.app.data.LocalStorage
import az.sozxana.app.domain.engine.LevelProgression
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.generator.CrosswordGenerator
import az.sozxana.app.domain.generator.GeneratorResult
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.AppSnapshot
import az.sozxana.app.domain.model.CategoryItem
import az.sozxana.app.domain.model.CompletionOutcome
import az.sozxana.app.domain.model.CompletionRecord
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.DailyHistoryEntry
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.GameState
import az.sozxana.app.domain.model.QuestionItem
import az.sozxana.app.domain.model.UnlockedAchievement
import az.sozxana.app.domain.model.UserSettings
import az.sozxana.app.domain.model.WalletTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

data class AppUiState(
    val loaded: Boolean = false,
    val snapshot: AppSnapshot = AppSnapshot(),
    val builtInPuzzles: List<CrosswordPuzzle> = emptyList(),
    val questions: List<QuestionItem> = emptyList(),
    val categories: List<CategoryItem> = emptyList()
) {
    val allPuzzles: List<CrosswordPuzzle>
        get() = builtInPuzzles + snapshot.customPuzzles

    fun isPuzzleUnlocked(puzzle: CrosswordPuzzle): Boolean =
        LevelProgression.isPuzzleUnlocked(puzzle, builtInPuzzles, snapshot.completions)

    fun isPuzzleIdUnlocked(puzzleId: String): Boolean {
        val puzzle = allPuzzles.firstOrNull { it.id == puzzleId } ?: return false
        return isPuzzleUnlocked(puzzle)
    }

    fun currentFrontierLevel(): CrosswordPuzzle? =
        LevelProgression.nextPlayableBuiltIn(builtInPuzzles, snapshot.completions)

    fun unlockedBuiltInCount(): Int =
        LevelProgression.unlockedBuiltInCount(builtInPuzzles, snapshot.completions)
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = LocalStorage(application)
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                AppUiState(
                    loaded = true,
                    snapshot = storage.load(),
                    builtInPuzzles = AssetLoader.loadPuzzles(application),
                    questions = AssetLoader.loadQuestions(application),
                    categories = AssetLoader.loadCategories(application)
                )
            }
            _uiState.value = loaded
        }
    }

    private fun updateSnapshot(transform: (AppSnapshot) -> AppSnapshot) {
        val next = transform(_uiState.value.snapshot)
        _uiState.value = _uiState.value.copy(snapshot = next)
        viewModelScope.launch(Dispatchers.IO) {
            storage.save(next)
        }
    }

    fun getPuzzleById(id: String): CrosswordPuzzle? =
        _uiState.value.allPuzzles.firstOrNull { it.id == id }

    fun getDailyPuzzle(bakuDate: String = AzLocale.formatBakuDate()): CrosswordPuzzle? {
        val list = _uiState.value.builtInPuzzles
        if (list.isEmpty()) return null
        val idx = (AzLocale.fnvHash("sozxana_daily_$bakuDate") % list.size.toLong()).toInt()
        val base = list[idx]
        return base.copy(
            id = "daily_$bakuDate",
            levelNumber = null,
            title = "Günün krossvordu ($bakuDate)"
        )
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        updateSnapshot { it.copy(settings = transform(it.settings)) }
    }

    fun updateProfile(displayName: String, avatarColorHex: Long) {
        val trimmed = displayName.trim().take(24)
        if (trimmed.isEmpty()) return
        val initials = trimmed.split(Regex("\\s+"))
            .take(2)
            .mapNotNull { it.firstOrNull()?.toString() }
            .joinToString("") { AzLocale.toAzUpper(it) }
            .ifEmpty { "SX" }
        updateSnapshot {
            it.copy(
                profile = it.profile.copy(
                    displayName = trimmed,
                    avatarColorHex = avatarColorHex,
                    avatarInitials = initials
                )
            )
        }
    }

    fun saveSession(gameState: GameState) {
        updateSnapshot { snap ->
            val nextSessions = snap.sessions.toMutableMap()
            nextSessions[gameState.puzzleId] = gameState
            snap.copy(
                sessions = nextSessions,
                lastActivePuzzleId = if (gameState.isCompleted) snap.lastActivePuzzleId else gameState.puzzleId
            )
        }
    }

    fun clearSession(puzzleId: String) {
        updateSnapshot { snap ->
            val nextSessions = snap.sessions.toMutableMap().apply { remove(puzzleId) }
            snap.copy(
                sessions = nextSessions,
                lastActivePuzzleId = if (snap.lastActivePuzzleId == puzzleId) null else snap.lastActivePuzzleId
            )
        }
    }

    fun spendCoins(amount: Int, reason: String, idempotencyKey: String): Boolean {
        if (amount <= 0) return true
        val snap = _uiState.value.snapshot
        if (snap.wallet.transactions.any { it.idempotencyKey == idempotencyKey }) return true
        if (snap.wallet.balance < amount) return false

        val tx = WalletTransaction(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            idempotencyKey = idempotencyKey,
            amount = -amount,
            reason = reason,
            timestampIso = Instant.now().toString()
        )
        updateSnapshot {
            it.copy(
                wallet = it.wallet.copy(
                    balance = it.wallet.balance - amount,
                    transactions = (listOf(tx) + it.wallet.transactions).take(120)
                )
            )
        }
        return true
    }

    fun recordCompletion(
        puzzle: CrosswordPuzzle,
        mode: GameMode,
        score: Int,
        timeSeconds: Int,
        stars: Int,
        mistakes: Int,
        hintsUsed: Int,
        dailyDate: String? = null
    ): CompletionOutcome {
        val snap = _uiState.value.snapshot
        val prev = snap.completions[puzzle.id]
        val now = Instant.now().toString()
        val today = dailyDate ?: AzLocale.formatBakuDate()
        val rewardKey = if (mode == GameMode.DAILY) "reward_daily_$today" else "reward_level_${puzzle.id}"
        val alreadyClaimed =
            (prev?.rewardClaimed == true && mode != GameMode.DAILY) ||
                snap.wallet.transactions.any { it.idempotencyKey == rewardKey }

        val coinsEarned = ScoringEngine.calculateCompletionCoins(mode, alreadyClaimed)
        val isNewBest = prev == null || score > prev.bestScore

        val updatedRecord = CompletionRecord(
            puzzleId = puzzle.id,
            puzzleTitle = puzzle.title,
            mode = mode,
            difficulty = puzzle.difficulty,
            bestScore = maxOf(prev?.bestScore ?: 0, score),
            bestTimeSeconds = minOf(prev?.bestTimeSeconds ?: Int.MAX_VALUE, timeSeconds),
            stars = maxOf(prev?.stars ?: 0, stars),
            mistakes = minOf(prev?.mistakes ?: Int.MAX_VALUE, mistakes),
            hintsUsed = minOf(prev?.hintsUsed ?: Int.MAX_VALUE, hintsUsed),
            totalWords = puzzle.words.size,
            rewardClaimed = alreadyClaimed || coinsEarned > 0,
            completedAtIso = now,
            dailyDate = if (mode == GameMode.DAILY) today else prev?.dailyDate
        )

        var streak = snap.profile.currentStreak
        var bestStreak = snap.profile.bestStreak
        var lastDaily = snap.profile.lastDailyCompletedDate
        val nextDailyHistory = snap.dailyHistory.toMutableMap()
        var streakBonus = 0

        if (mode == GameMode.DAILY && snap.profile.lastDailyCompletedDate != today) {
            val yesterday = AzLocale.previousDateKey(today)
            streak = if (snap.profile.lastDailyCompletedDate == yesterday) streak + 1 else 1
            bestStreak = maxOf(bestStreak, streak)
            lastDaily = today
            nextDailyHistory[today] = DailyHistoryEntry(puzzle.id, now, score, timeSeconds)
            if (streak == 7) streakBonus = ScoringEngine.STREAK_7_COINS
        }

        val nextCompletions = snap.completions.toMutableMap().apply { put(puzzle.id, updatedRecord) }
        val completedCount = nextCompletions.size
        val nextTotalWords = snap.profile.totalWordsSolved + puzzle.words.size
        val nextTotalTime = snap.profile.totalPlayTimeSeconds + timeSeconds

        val nextAchievements = snap.achievements.toMutableMap()
        val newlyUnlocked = mutableListOf<String>()
        var achCoins = 0

        fun tryUnlock(id: String) {
            if (id in nextAchievements) return
            val def = AchievementsCatalog.ALL.firstOrNull { it.id == id } ?: return
            nextAchievements[id] = UnlockedAchievement(id, now, true)
            newlyUnlocked.add(def.title)
            achCoins += def.rewardCoins
        }

        if (completedCount >= 1) tryUnlock("first_step")
        if (hintsUsed == 0) tryUnlock("no_hints")
        if (mistakes == 0) tryUnlock("perfect_result")
        if (timeSeconds in 1..120) tryUnlock("speed_mind")
        if (completedCount >= 10) tryUnlock("ten_levels")
        if (streak >= 7) tryUnlock("streak_7")
        if (completedCount >= 100) tryUnlock("word_master")
        if (nextTotalWords >= 1000) tryUnlock("knowledge_treasure")

        val nextTx = snap.wallet.transactions.toMutableList()
        var totalAdded = 0

        if (coinsEarned > 0) {
            totalAdded += coinsEarned
            nextTx.add(0, WalletTransaction("tx_${UUID.randomUUID().toString().take(8)}", rewardKey, coinsEarned, if (mode == GameMode.DAILY) "Günün krossvordu mükafatı" else "${puzzle.title} mükafatı", now))
        }
        if (streakBonus > 0) {
            val sk = "streak_7_$today"
            if (nextTx.none { it.idempotencyKey == sk }) {
                totalAdded += streakBonus
                nextTx.add(0, WalletTransaction("tx_${UUID.randomUUID().toString().take(8)}", sk, streakBonus, "7 günlük seriya bonusu", now))
            }
        }
        if (achCoins > 0) {
            val ak = "ach_${UUID.randomUUID().toString().take(8)}"
            totalAdded += achCoins
            nextTx.add(0, WalletTransaction("tx_${UUID.randomUUID().toString().take(8)}", ak, achCoins, "Nailiyyət: ${newlyUnlocked.joinToString(", ")}", now))
        }

        val nextSessions = snap.sessions.toMutableMap().apply { remove(puzzle.id) }
        updateSnapshot {
            it.copy(
                completions = nextCompletions,
                sessions = nextSessions,
                dailyHistory = nextDailyHistory,
                achievements = nextAchievements,
                lastActivePuzzleId = if (it.lastActivePuzzleId == puzzle.id) null else it.lastActivePuzzleId,
                profile = it.profile.copy(
                    currentStreak = streak,
                    bestStreak = bestStreak,
                    lastDailyCompletedDate = lastDaily,
                    lastPlayedDate = today,
                    totalWordsSolved = nextTotalWords,
                    totalPlayTimeSeconds = nextTotalTime
                ),
                wallet = it.wallet.copy(
                    balance = it.wallet.balance + totalAdded,
                    transactions = nextTx.take(120)
                )
            )
        }

        return CompletionOutcome(
            coinsEarned = totalAdded,
            isNewPersonalBest = isNewBest,
            newlyUnlockedAchievements = newlyUnlocked,
            alreadyClaimed = alreadyClaimed
        )
    }

    fun saveCustomPuzzle(puzzle: CrosswordPuzzle) {
        updateSnapshot { snap ->
            val existingIdx = snap.customPuzzles.indexOfFirst { it.id == puzzle.id }
            val next = snap.customPuzzles.toMutableList()
            val marked = puzzle.copy(isCustom = true)
            if (existingIdx >= 0) next[existingIdx] = marked else next.add(0, marked)
            snap.copy(customPuzzles = next)
        }
    }

    fun deleteCustomPuzzle(puzzleId: String) {
        updateSnapshot { snap ->
            snap.copy(customPuzzles = snap.customPuzzles.filterNot { it.id == puzzleId })
        }
    }

    suspend fun generatePuzzleAsync(
        difficulty: DifficultyId,
        title: String,
        preferredCategoryIds: Set<String> = emptySet(),
        puzzleIdPrefix: String = "custom"
    ): GeneratorResult = withContext(Dispatchers.Default) {
        val seed = System.currentTimeMillis() and 0xFFFFFFL
        CrosswordGenerator.generate(
            difficulty = difficulty,
            questions = _uiState.value.questions,
            seed = seed,
            puzzleId = "${puzzleIdPrefix}_$seed",
            title = title,
            preferredCategoryIds = preferredCategoryIds
        )
    }

    fun resetAllData() {
        val fresh = storage.defaultSnapshot()
        _uiState.value = _uiState.value.copy(snapshot = fresh)
        viewModelScope.launch(Dispatchers.IO) {
            storage.save(fresh)
        }
    }
}
