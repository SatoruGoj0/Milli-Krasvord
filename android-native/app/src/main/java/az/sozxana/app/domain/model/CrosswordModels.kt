package az.sozxana.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Direction {
    RIGHT,
    LEFT,
    DOWN,
    UP
}

@Serializable
enum class ArrowType {
    RIGHT,
    LEFT,
    UP,
    DOWN,
    DOWN_RIGHT,
    DOWN_LEFT,
    UP_RIGHT,
    UP_LEFT,
    RIGHT_DOWN,
    RIGHT_UP,
    LEFT_DOWN,
    LEFT_UP
}

@Serializable
data class Position(
    val row: Int,
    val col: Int
)

@Serializable
enum class DifficultyId(
    val labelAz: String,
    val rows: Int,
    val columns: Int,
    val timeAttackSeconds: Int
) {
    @SerialName("beginner")
    BEGINNER("Başlanğıc", 7, 7, 180),

    @SerialName("easy")
    EASY("Asan", 9, 9, 300),

    @SerialName("medium")
    MEDIUM("Orta", 12, 12, 480),

    @SerialName("hard")
    HARD("Çətin", 15, 15, 720),

    @SerialName("expert")
    EXPERT("Ekspert", 17, 17, 900),

    @SerialName("master")
    MASTER("Usta", 20, 20, 1200)
}

@Serializable
enum class GameMode {
    @SerialName("classic")
    CLASSIC,

    @SerialName("daily")
    DAILY,

    @SerialName("category")
    CATEGORY,

    @SerialName("time-attack")
    TIME_ATTACK
}

@Serializable
data class CrosswordWord(
    val id: String,
    val clueId: String,
    val clue: String,
    val shortClue: String,
    val answer: String,
    val displayAnswer: String? = null,
    val cluePosition: Position,
    val startPosition: Position,
    val direction: Direction,
    val arrowType: ArrowType,
    val clueSlot: Int = 0,
    val cells: List<Position>,
    val difficulty: Int = 1,
    val categoryId: String = "qarisiq",
    val additionalHint: String? = null
)

@Serializable
data class CrosswordPuzzle(
    val id: String,
    val version: Int = 1,
    val levelNumber: Int? = null,
    val title: String,
    val rows: Int,
    val columns: Int,
    val difficulty: DifficultyId,
    val categoryIds: List<String> = emptyList(),
    val words: List<CrosswordWord>,
    val blockedCells: List<Position> = emptyList(),
    val isCustom: Boolean = false,
    val seed: Long? = null
)

enum class GridCellKind {
    EMPTY,
    ANSWER,
    CLUE,
    DOUBLE_CLUE,
    BLOCKED
}

data class ClueRef(
    val wordId: String,
    val clueId: String,
    val shortClue: String,
    val clue: String,
    val direction: Direction,
    val arrowType: ArrowType,
    val slot: Int,
    val startPosition: Position
)

data class GridCell(
    val row: Int,
    val col: Int,
    val key: String,
    val kind: GridCellKind = GridCellKind.EMPTY,
    val solution: String? = null,
    val wordIds: List<String> = emptyList(),
    val clues: List<ClueRef> = emptyList()
)

@Serializable
data class GameState(
    val puzzleId: String,
    val puzzleVersion: Int = 1,
    val sessionId: String,
    val mode: GameMode = GameMode.CLASSIC,
    val selectedCell: Position? = null,
    val selectedWordId: String? = null,
    val activeDirection: Direction = Direction.RIGHT,
    val userLetters: Map<String, String> = emptyMap(),
    val revealedCells: List<String> = emptyList(),
    val verifiedCells: List<String> = emptyList(),
    val wrongCells: List<String> = emptyList(),
    val scoredWordIds: List<String> = emptyList(),
    val extraHintWordIds: List<String> = emptyList(),
    val elapsedSeconds: Int = 0,
    val timeLimitSeconds: Int? = null,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val score: Int = 0,
    val isCompleted: Boolean = false,
    val isTimedOut: Boolean = false,
    val startedAtIso: String = "",
    val updatedAtIso: String = ""
)

data class ProgressStats(
    val totalUniqueCells: Int,
    val filledCells: Int,
    val correctCells: Int,
    val fillPercent: Int,
    val solvePercent: Int,
    val isAllFilled: Boolean,
    val isSolved: Boolean,
    val completedWordIds: List<String>
)

@Serializable
data class QuestionItem(
    val id: String,
    val fullClue: String,
    val shortClue: String,
    val answer: String,
    val normalizedAnswer: String,
    val length: Int,
    val categoryId: String,
    val difficulty: Int = 1,
    val additionalHint: String? = null,
    val status: String = "approved"
)

@Serializable
data class CategoryItem(
    val id: String,
    val name: String,
    val description: String,
    val icon: String
)

enum class HintType(val labelAz: String, val descriptionAz: String, val price: Int) {
    REVEAL_LETTER("Bir hərfi aç", "Seçilmiş xanadakı düzgün hərfi göstərir", 10),
    SHOW_MISTAKES("Səhv hərfləri göstər", "Bütün yanlış yazılmış hərfləri işarələyir", 15),
    EXTRA_HINT("Əlavə ipucu", "Aktiv söz üçün əlavə açıqlama göstərir", 20),
    REVEAL_WORD("Sözü tam aç", "Aktiv sözün bütün hərflərini açır", 50)
}

@Serializable
data class WalletTransaction(
    val id: String,
    val idempotencyKey: String,
    val amount: Int,
    val reason: String,
    val timestampIso: String
)

@Serializable
data class StoredWallet(
    val balance: Int = 100,
    val transactions: List<WalletTransaction> = emptyList()
)

@Serializable
data class CompletionRecord(
    val puzzleId: String,
    val puzzleTitle: String,
    val mode: GameMode,
    val difficulty: DifficultyId,
    val bestScore: Int,
    val bestTimeSeconds: Int,
    val stars: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    val totalWords: Int,
    val rewardClaimed: Boolean,
    val completedAtIso: String,
    val dailyDate: String? = null
)

@Serializable
data class DailyHistoryEntry(
    val puzzleId: String,
    val completedAtIso: String,
    val score: Int,
    val timeSeconds: Int
)

enum class AchievementIcon {
    FOOTPRINTS, CROWN, ZAP, EYE, SHIELD, FLAME, BOOK, STAR
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val icon: AchievementIcon,
    val target: Int
)

@Serializable
data class UnlockedAchievement(
    val id: String,
    val unlockedAtIso: String,
    val rewardClaimed: Boolean = true
)

@Serializable
enum class ThemePreference(val labelAz: String) {
    LIGHT("Açıq"),
    DARK("Tünd"),
    SYSTEM("Sistem")
}

@Serializable
enum class KeyboardLayoutStyle(val labelAz: String) {
    STANDARD("Standart"),
    COMPACT("Yığcam")
}

@Serializable
data class UserSettings(
    val theme: ThemePreference = ThemePreference.LIGHT,
    val haptics: Boolean = true,
    val autoAdvance: Boolean = true,
    val autoCheck: Boolean = false,
    val showMistakes: Boolean = true,
    val largeFont: Boolean = false,
    val animations: Boolean = true,
    val keyboardLayout: KeyboardLayoutStyle = KeyboardLayoutStyle.STANDARD
)

@Serializable
data class UserProfile(
    val username: String = "oyuncu",
    val displayName: String = "Qonaq oyunçu",
    val avatarColorHex: Long = 0xFF0E1A2E,
    val avatarInitials: String = "SX",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastDailyCompletedDate: String? = null,
    val lastPlayedDate: String? = null,
    val totalWordsSolved: Int = 0,
    val totalPlayTimeSeconds: Int = 0
)

@Serializable
data class AppSnapshot(
    val profile: UserProfile = UserProfile(),
    val settings: UserSettings = UserSettings(),
    val wallet: StoredWallet = StoredWallet(),
    val sessions: Map<String, GameState> = emptyMap(),
    val completions: Map<String, CompletionRecord> = emptyMap(),
    val dailyHistory: Map<String, DailyHistoryEntry> = emptyMap(),
    val achievements: Map<String, UnlockedAchievement> = emptyMap(),
    val customPuzzles: List<CrosswordPuzzle> = emptyList(),
    val lastActivePuzzleId: String? = null
)

data class CompletionOutcome(
    val coinsEarned: Int,
    val isNewPersonalBest: Boolean,
    val newlyUnlockedAchievements: List<String>,
    val alreadyClaimed: Boolean
)
