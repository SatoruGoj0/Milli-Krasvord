package az.sozxana.app.domain.engine

import az.sozxana.app.domain.model.CompletionRecord
import az.sozxana.app.domain.model.CrosswordPuzzle

/**
 * Pure domain rules for strict sequential campaign level progression.
 * - Custom and Daily puzzles (`isCustom == true` or `levelNumber == null`) are always playable.
 * - Level 1 is always unlocked.
 * - Level N (N >= 2) unlocks strictly after level N - 1 is completed.
 */
object LevelProgression {

    fun isPuzzleUnlocked(
        puzzle: CrosswordPuzzle,
        builtInPuzzles: List<CrosswordPuzzle>,
        completions: Map<String, CompletionRecord>
    ): Boolean {
        if (puzzle.isCustom || puzzle.levelNumber == null) return true
        val num = puzzle.levelNumber
        if (num <= 1) return true
        if (puzzle.id in completions) return true
        val previous = builtInPuzzles.firstOrNull { it.levelNumber == num - 1 }
        return previous != null && previous.id in completions
    }

    fun nextPlayableBuiltIn(
        builtInPuzzles: List<CrosswordPuzzle>,
        completions: Map<String, CompletionRecord>
    ): CrosswordPuzzle? {
        if (builtInPuzzles.isEmpty()) return null
        val ordered = builtInPuzzles.sortedBy { it.levelNumber ?: Int.MAX_VALUE }
        return ordered.firstOrNull {
            isPuzzleUnlocked(it, builtInPuzzles, completions) && it.id !in completions
        } ?: ordered.lastOrNull()
    }

    fun nextSequentialBuiltIn(
        current: CrosswordPuzzle,
        builtInPuzzles: List<CrosswordPuzzle>
    ): CrosswordPuzzle? {
        val currentNum = current.levelNumber ?: return null
        return builtInPuzzles.firstOrNull { it.levelNumber == currentNum + 1 }
    }

    fun unlockedBuiltInCount(
        builtInPuzzles: List<CrosswordPuzzle>,
        completions: Map<String, CompletionRecord>
    ): Int = builtInPuzzles.count { isPuzzleUnlocked(it, builtInPuzzles, completions) }
}
