package az.sozxana.app.domain.engine

import az.sozxana.app.domain.model.GameMode

object ScoringEngine {
    const val INITIAL_COINS = 100
    const val WORD_CORRECT_POINTS = 10
    const val NO_HINTS_BONUS = 100
    const val NO_MISTAKES_BONUS = 150
    const val TIME_ATTACK_BONUS_PER_SEC = 1
    const val LEVEL_COMPLETE_COINS = 25
    const val DAILY_COMPLETE_COINS = 50
    const val STREAK_7_COINS = 200

    fun calculateWordScoreDelta(
        completedWordIds: List<String>,
        alreadyScoredWordIds: List<String>
    ): Pair<Int, List<String>> {
        val scoredSet = alreadyScoredWordIds.toMutableSet()
        var newlyScored = 0
        for (id in completedWordIds) {
            if (scoredSet.add(id)) newlyScored++
        }
        return (newlyScored * WORD_CORRECT_POINTS) to scoredSet.toList()
    }

    fun calculateFinalScore(
        baseWordScore: Int,
        hintsUsed: Int,
        mistakes: Int,
        mode: GameMode,
        remainingSeconds: Int = 0
    ): Int {
        var total = baseWordScore
        if (hintsUsed == 0) total += NO_HINTS_BONUS
        if (mistakes == 0) total += NO_MISTAKES_BONUS
        if (mode == GameMode.TIME_ATTACK && remainingSeconds > 0) {
            total += remainingSeconds * TIME_ATTACK_BONUS_PER_SEC
        }
        return total
    }

    fun calculateStars(hintsUsed: Int, mistakes: Int): Int = when {
        hintsUsed == 0 && mistakes <= 1 -> 3
        hintsUsed <= 2 && mistakes <= 4 -> 2
        else -> 1
    }

    fun calculateCompletionCoins(mode: GameMode, rewardAlreadyClaimed: Boolean): Int {
        if (rewardAlreadyClaimed) return 0
        return if (mode == GameMode.DAILY) DAILY_COMPLETE_COINS else LEVEL_COMPLETE_COINS
    }
}
