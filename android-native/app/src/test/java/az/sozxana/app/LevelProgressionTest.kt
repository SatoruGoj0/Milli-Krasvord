package az.sozxana.app

import az.sozxana.app.domain.engine.LevelProgression
import az.sozxana.app.domain.model.CompletionRecord
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.GameMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelProgressionTest {

    private fun builtIn(level: Int): CrosswordPuzzle = CrosswordPuzzle(
        id = "lvl_${level.toString().padStart(3, '0')}",
        levelNumber = level,
        title = "Səviyyə $level",
        rows = 7,
        columns = 7,
        difficulty = DifficultyId.BEGINNER,
        words = emptyList()
    )

    private fun completion(puzzle: CrosswordPuzzle): CompletionRecord = CompletionRecord(
        puzzleId = puzzle.id,
        puzzleTitle = puzzle.title,
        mode = GameMode.CLASSIC,
        difficulty = puzzle.difficulty,
        bestScore = 100,
        bestTimeSeconds = 45,
        stars = 3,
        mistakes = 0,
        hintsUsed = 0,
        totalWords = 6,
        rewardClaimed = true,
        completedAtIso = "2026-12-28T12:00:00Z"
    )

    @Test
    fun onlyLevelOneIsUnlockedInitially() {
        val levels = (1..200).map(::builtIn)
        val completions = emptyMap<String, CompletionRecord>()

        assertTrue(LevelProgression.isPuzzleUnlocked(levels[0], levels, completions))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[1], levels, completions))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[199], levels, completions))
        assertEquals(1, LevelProgression.unlockedBuiltInCount(levels, completions))
        assertEquals(levels[0].id, LevelProgression.nextPlayableBuiltIn(levels, completions)?.id)
    }

    @Test
    fun completingLevelUnlocksOnlyImmediateNextLevel() {
        val levels = (1..5).map(::builtIn)
        val afterOne = mapOf(levels[0].id to completion(levels[0]))

        assertTrue(LevelProgression.isPuzzleUnlocked(levels[0], levels, afterOne))
        assertTrue(LevelProgression.isPuzzleUnlocked(levels[1], levels, afterOne))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[2], levels, afterOne))
        assertEquals(2, LevelProgression.unlockedBuiltInCount(levels, afterOne))
        assertEquals(levels[1].id, LevelProgression.nextPlayableBuiltIn(levels, afterOne)?.id)

        val afterTwo = afterOne + (levels[1].id to completion(levels[1]))
        assertTrue(LevelProgression.isPuzzleUnlocked(levels[2], levels, afterTwo))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[3], levels, afterTwo))
        assertEquals(3, LevelProgression.unlockedBuiltInCount(levels, afterTwo))
        assertEquals(levels[2].id, LevelProgression.nextPlayableBuiltIn(levels, afterTwo)?.id)
    }

    @Test
    fun customAndDailyPuzzlesAlwaysUnlockedAndDoNotUnlockCampaign() {
        val levels = (1..3).map(::builtIn)
        val daily = levels[1].copy(id = "daily_2026-12-28", levelNumber = null, title = "Günün krossvordu")
        val custom = levels[0].copy(id = "custom_123", levelNumber = null, isCustom = true, title = "Özəl")

        val completions = mapOf(
            daily.id to completion(daily),
            custom.id to completion(custom)
        )

        assertTrue(LevelProgression.isPuzzleUnlocked(daily, levels, completions))
        assertTrue(LevelProgression.isPuzzleUnlocked(custom, levels, completions))
        assertTrue(LevelProgression.isPuzzleUnlocked(levels[0], levels, completions))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[1], levels, completions))
        assertFalse(LevelProgression.isPuzzleUnlocked(levels[2], levels, completions))
        assertNull(LevelProgression.nextSequentialBuiltIn(daily, levels))
        assertEquals(levels[1].id, LevelProgression.nextSequentialBuiltIn(levels[0], levels)?.id)
        assertNull(LevelProgression.nextSequentialBuiltIn(levels[2], levels))
    }
}
