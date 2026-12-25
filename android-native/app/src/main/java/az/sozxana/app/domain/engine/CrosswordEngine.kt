package az.sozxana.app.domain.engine

import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.ClueRef
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.CrosswordWord
import az.sozxana.app.domain.model.Direction
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.GameState
import az.sozxana.app.domain.model.GridCell
import az.sozxana.app.domain.model.GridCellKind
import az.sozxana.app.domain.model.Position
import az.sozxana.app.domain.model.ProgressStats
import java.time.Instant
import java.util.UUID

data class CheckResult(
    val state: GameState,
    val isCorrect: Boolean,
    val wrongKeys: List<String>,
    val correctKeys: List<String>
)

data class RevealLetterResult(
    val state: GameState,
    val revealedKey: String?
)

data class RevealWordResult(
    val state: GameState,
    val revealedCount: Int
)

object CrosswordEngine {
    fun cellKey(row: Int, col: Int): String = "$row,$col"

    fun createGrid(puzzle: CrosswordPuzzle): List<List<GridCell>> {
        val mutable = Array(puzzle.rows) { r ->
            Array(puzzle.columns) { c ->
                GridCell(row = r, col = c, key = cellKey(r, c))
            }
        }

        for (b in puzzle.blockedCells) {
            if (b.row in 0 until puzzle.rows && b.col in 0 until puzzle.columns) {
                mutable[b.row][b.col] = mutable[b.row][b.col].copy(kind = GridCellKind.BLOCKED)
            }
        }

        for (word in puzzle.words) {
            val cp = word.cluePosition
            if (cp.row in 0 until puzzle.rows && cp.col in 0 until puzzle.columns) {
                val cell = mutable[cp.row][cp.col]
                val updatedClues = (cell.clues + ClueRef(
                    wordId = word.id,
                    clueId = word.clueId,
                    shortClue = word.shortClue,
                    clue = word.clue,
                    direction = word.direction,
                    arrowType = word.arrowType,
                    slot = word.clueSlot,
                    startPosition = word.startPosition
                )).sortedBy { it.slot }
                mutable[cp.row][cp.col] = cell.copy(
                    clues = updatedClues,
                    kind = if (updatedClues.size >= 2) GridCellKind.DOUBLE_CLUE else GridCellKind.CLUE
                )
            }

            val letters = AzLocale.splitLetters(word.answer)
            for (i in word.cells.indices) {
                val pos = word.cells[i]
                if (pos.row !in 0 until puzzle.rows || pos.col !in 0 until puzzle.columns) continue
                val cell = mutable[pos.row][pos.col]
                val nextIds = if (word.id in cell.wordIds) cell.wordIds else cell.wordIds + word.id
                val ch = letters.getOrNull(i)
                mutable[pos.row][pos.col] = cell.copy(
                    kind = GridCellKind.ANSWER,
                    wordIds = nextIds,
                    solution = cell.solution ?: ch
                )
            }
        }

        return mutable.map { it.toList() }
    }

    fun getWordById(puzzle: CrosswordPuzzle, wordId: String?): CrosswordWord? =
        if (wordId == null) null else puzzle.words.firstOrNull { it.id == wordId }

    fun getWordsAtCell(puzzle: CrosswordPuzzle, pos: Position): List<CrosswordWord> =
        puzzle.words.filter { w -> w.cells.any { it.row == pos.row && it.col == pos.col } }

    fun createInitialGameState(
        puzzle: CrosswordPuzzle,
        mode: GameMode = GameMode.CLASSIC,
        timeLimitSeconds: Int? = null
    ): GameState {
        val now = Instant.now().toString()
        val firstWord = puzzle.words.firstOrNull()
        return GameState(
            puzzleId = puzzle.id,
            puzzleVersion = puzzle.version,
            sessionId = "${puzzle.id}-${UUID.randomUUID().toString().take(8)}",
            mode = mode,
            selectedCell = firstWord?.cells?.firstOrNull(),
            selectedWordId = firstWord?.id,
            activeDirection = firstWord?.direction ?: Direction.RIGHT,
            timeLimitSeconds = timeLimitSeconds,
            startedAtIso = now,
            updatedAtIso = now
        )
    }

    fun selectWord(puzzle: CrosswordPuzzle, state: GameState, wordId: String): GameState {
        val word = getWordById(puzzle, wordId) ?: return state
        val revealed = state.revealedCells.toSet()
        val target = word.cells.firstOrNull { c ->
            val k = cellKey(c.row, c.col)
            k !in revealed && state.userLetters[k].isNullOrEmpty()
        } ?: word.cells.firstOrNull { c ->
            cellKey(c.row, c.col) !in revealed
        } ?: word.cells.firstOrNull()

        return state.copy(
            selectedWordId = word.id,
            selectedCell = target,
            activeDirection = word.direction,
            updatedAtIso = Instant.now().toString()
        )
    }

    fun selectCell(puzzle: CrosswordPuzzle, state: GameState, pos: Position): GameState {
        val words = getWordsAtCell(puzzle, pos)
        if (words.isEmpty()) return state

        val isSame = state.selectedCell == pos
        val chosen = when {
            isSame && words.size > 1 -> {
                val idx = words.indexOfFirst { it.id == state.selectedWordId }.coerceAtLeast(0)
                words[(idx + 1) % words.size]
            }
            state.selectedWordId != null && words.any { it.id == state.selectedWordId } -> {
                words.first { it.id == state.selectedWordId }
            }
            else -> {
                val preferH = Directions.isHorizontal(state.activeDirection)
                words.firstOrNull { Directions.isHorizontal(it.direction) == preferH } ?: words.first()
            }
        }

        return state.copy(
            selectedCell = pos,
            selectedWordId = chosen.id,
            activeDirection = chosen.direction,
            updatedAtIso = Instant.now().toString()
        )
    }

    fun getNextCell(
        puzzle: CrosswordPuzzle,
        state: GameState,
        from: Position,
        skipRevealed: Boolean = true,
        preferEmpty: Boolean = false
    ): Position? {
        val word = getWordById(puzzle, state.selectedWordId) ?: return null
        val idx = word.cells.indexOf(from)
        if (idx < 0) return null
        val revealed = state.revealedCells.toSet()

        if (preferEmpty) {
            for (i in (idx + 1) until word.cells.size) {
                val c = word.cells[i]
                val k = cellKey(c.row, c.col)
                if (skipRevealed && k in revealed) continue
                if (state.userLetters[k].isNullOrEmpty()) return c
            }
        }
        for (i in (idx + 1) until word.cells.size) {
            val c = word.cells[i]
            val k = cellKey(c.row, c.col)
            if (skipRevealed && k in revealed) continue
            return c
        }
        return null
    }

    fun getPreviousCell(
        puzzle: CrosswordPuzzle,
        state: GameState,
        from: Position,
        skipRevealed: Boolean = true
    ): Position? {
        val word = getWordById(puzzle, state.selectedWordId) ?: return null
        val idx = word.cells.indexOf(from)
        if (idx < 0) return null
        val revealed = state.revealedCells.toSet()
        for (i in (idx - 1) downTo 0) {
            val c = word.cells[i]
            val k = cellKey(c.row, c.col)
            if (skipRevealed && k in revealed) continue
            return c
        }
        return null
    }

    fun getNextWord(
        puzzle: CrosswordPuzzle,
        currentWordId: String?,
        onlyIncomplete: Boolean = false,
        state: GameState? = null
    ): CrosswordWord? {
        if (puzzle.words.isEmpty()) return null
        val curIdx = if (currentWordId != null) puzzle.words.indexOfFirst { it.id == currentWordId } else -1
        for (step in 1..puzzle.words.size) {
            val idx = (curIdx + step + puzzle.words.size) % puzzle.words.size
            val candidate = puzzle.words[idx]
            if (!onlyIncomplete || state == null) return candidate
            val hasEmpty = candidate.cells.any { state.userLetters[cellKey(it.row, it.col)].isNullOrEmpty() }
            if (hasEmpty) return candidate
        }
        return puzzle.words.getOrNull(curIdx.coerceAtLeast(0))
    }

    fun getPreviousWord(puzzle: CrosswordPuzzle, currentWordId: String?): CrosswordWord? {
        if (puzzle.words.isEmpty()) return null
        val curIdx = if (currentWordId != null) puzzle.words.indexOfFirst { it.id == currentWordId } else 0
        val idx = (curIdx - 1 + puzzle.words.size) % puzzle.words.size
        return puzzle.words[idx]
    }

    fun toggleDirectionAtCurrentCell(puzzle: CrosswordPuzzle, state: GameState): GameState {
        val cell = state.selectedCell ?: return state
        return selectCell(puzzle, state, cell)
    }

    fun enterLetter(
        puzzle: CrosswordPuzzle,
        state: GameState,
        rawLetter: String,
        autoAdvanceWord: Boolean = true
    ): GameState {
        if (state.isCompleted || state.isTimedOut) return state
        val sel = state.selectedCell ?: return state
        val normalized = AzLocale.toAzUpper(rawLetter)
        if (!AzLocale.isAzLetter(normalized)) return state

        val key = cellKey(sel.row, sel.col)
        if (key in state.revealedCells) {
            val next = getNextCell(puzzle, state, sel, skipRevealed = true, preferEmpty = false) ?: return state
            return enterLetter(puzzle, state.copy(selectedCell = next), normalized, autoAdvanceWord)
        }

        val updatedLetters = state.userLetters.toMutableMap().apply { put(key, normalized) }
        var nextState = state.copy(
            userLetters = updatedLetters,
            wrongCells = state.wrongCells - key,
            verifiedCells = state.verifiedCells - key,
            updatedAtIso = Instant.now().toString()
        )

        val nextEmpty = getNextCell(puzzle, nextState, sel, skipRevealed = true, preferEmpty = true)
        if (nextEmpty != null) {
            nextState = nextState.copy(selectedCell = nextEmpty)
        } else {
            val nextAny = getNextCell(puzzle, nextState, sel, skipRevealed = true, preferEmpty = false)
            if (nextAny != null) {
                nextState = nextState.copy(selectedCell = nextAny)
            } else if (autoAdvanceWord) {
                val nextWord = getNextWord(puzzle, nextState.selectedWordId, onlyIncomplete = true, state = nextState)
                if (nextWord != null && nextWord.id != nextState.selectedWordId) {
                    nextState = selectWord(puzzle, nextState, nextWord.id)
                }
            }
        }
        return nextState
    }

    fun deleteLetter(puzzle: CrosswordPuzzle, state: GameState): GameState {
        if (state.isCompleted || state.isTimedOut) return state
        val sel = state.selectedCell ?: return state
        val curKey = cellKey(sel.row, sel.col)
        val curLocked = curKey in state.revealedCells
        val curVal = state.userLetters[curKey]

        if (!curLocked && !curVal.isNullOrEmpty()) {
            val nextLetters = state.userLetters.toMutableMap().apply { remove(curKey) }
            return state.copy(
                userLetters = nextLetters,
                wrongCells = state.wrongCells - curKey,
                verifiedCells = state.verifiedCells - curKey,
                updatedAtIso = Instant.now().toString()
            )
        }

        val prev = getPreviousCell(puzzle, state, sel, skipRevealed = true) ?: return state
        val prevKey = cellKey(prev.row, prev.col)
        val nextLetters = state.userLetters.toMutableMap().apply { remove(prevKey) }
        return state.copy(
            selectedCell = prev,
            userLetters = nextLetters,
            wrongCells = state.wrongCells - prevKey,
            verifiedCells = state.verifiedCells - prevKey,
            updatedAtIso = Instant.now().toString()
        )
    }

    fun checkWord(puzzle: CrosswordPuzzle, state: GameState, wordId: String): CheckResult {
        val word = getWordById(puzzle, wordId) ?: return CheckResult(state, false, emptyList(), emptyList())
        val letters = AzLocale.splitLetters(word.answer)
        val wrong = mutableListOf<String>()
        val correct = mutableListOf<String>()

        for (i in word.cells.indices) {
            val pos = word.cells[i]
            val expected = letters.getOrNull(i) ?: continue
            val k = cellKey(pos.row, pos.col)
            val actual = state.userLetters[k] ?: continue
            if (AzLocale.toAzUpper(actual) == expected) correct.add(k) else wrong.add(k)
        }

        val isCorrect = wrong.isEmpty() && correct.size == word.cells.size
        val verifiedSet = state.verifiedCells.toMutableSet()
        val wrongSet = state.wrongCells.toMutableSet()
        correct.forEach { verifiedSet.add(it); wrongSet.remove(it) }
        wrong.forEach { wrongSet.add(it); verifiedSet.remove(it) }

        return CheckResult(
            state = state.copy(
                verifiedCells = verifiedSet.toList(),
                wrongCells = wrongSet.toList(),
                mistakes = state.mistakes + wrong.size,
                updatedAtIso = Instant.now().toString()
            ),
            isCorrect = isCorrect,
            wrongKeys = wrong,
            correctKeys = correct
        )
    }

    fun checkPuzzle(puzzle: CrosswordPuzzle, state: GameState): CheckResult {
        val grid = createGrid(puzzle)
        val wrong = mutableListOf<String>()
        val correct = mutableListOf<String>()
        var total = 0

        for (row in grid) {
            for (cell in row) {
                if (cell.kind != GridCellKind.ANSWER || cell.solution == null) continue
                total++
                val actual = state.userLetters[cell.key] ?: continue
                if (AzLocale.toAzUpper(actual) == cell.solution) correct.add(cell.key) else wrong.add(cell.key)
            }
        }

        val isSolved = total > 0 && wrong.isEmpty() && correct.size == total
        return CheckResult(
            state = state.copy(
                verifiedCells = correct,
                wrongCells = wrong,
                mistakes = state.mistakes + wrong.size,
                updatedAtIso = Instant.now().toString()
            ),
            isCorrect = isSolved,
            wrongKeys = wrong,
            correctKeys = correct
        )
    }

    fun revealLetter(puzzle: CrosswordPuzzle, state: GameState): RevealLetterResult {
        val grid = createGrid(puzzle)
        val candidates = mutableListOf<Position>()
        state.selectedCell?.let { candidates.add(it) }
        getWordById(puzzle, state.selectedWordId)?.cells?.let { candidates.addAll(it) }

        for (pos in candidates) {
            if (pos.row !in 0 until puzzle.rows || pos.col !in 0 until puzzle.columns) continue
            val cell = grid[pos.row][pos.col]
            if (cell.kind != GridCellKind.ANSWER || cell.solution == null) continue
            if (cell.key in state.revealedCells) continue
            if (state.userLetters[cell.key] == cell.solution) continue

            val nextLetters = state.userLetters.toMutableMap().apply { put(cell.key, cell.solution) }
            return RevealLetterResult(
                state = state.copy(
                    userLetters = nextLetters,
                    revealedCells = state.revealedCells + cell.key,
                    verifiedCells = (state.verifiedCells + cell.key).distinct(),
                    wrongCells = state.wrongCells - cell.key,
                    hintsUsed = state.hintsUsed + 1,
                    updatedAtIso = Instant.now().toString()
                ),
                revealedKey = cell.key
            )
        }
        return RevealLetterResult(state, null)
    }

    fun revealWord(puzzle: CrosswordPuzzle, state: GameState): RevealWordResult {
        val word = getWordById(puzzle, state.selectedWordId) ?: return RevealWordResult(state, 0)
        val letters = AzLocale.splitLetters(word.answer)
        val nextLetters = state.userLetters.toMutableMap()
        val revealedSet = state.revealedCells.toMutableSet()
        val verifiedSet = state.verifiedCells.toMutableSet()
        val wrongSet = state.wrongCells.toMutableSet()
        var count = 0

        for (i in word.cells.indices) {
            val pos = word.cells[i]
            val expected = letters.getOrNull(i) ?: continue
            val k = cellKey(pos.row, pos.col)
            if (k !in revealedSet && nextLetters[k] != expected) count++
            nextLetters[k] = expected
            revealedSet.add(k)
            verifiedSet.add(k)
            wrongSet.remove(k)
        }

        if (count == 0) return RevealWordResult(state, 0)
        return RevealWordResult(
            state = state.copy(
                userLetters = nextLetters,
                revealedCells = revealedSet.toList(),
                verifiedCells = verifiedSet.toList(),
                wrongCells = wrongSet.toList(),
                hintsUsed = state.hintsUsed + 1,
                updatedAtIso = Instant.now().toString()
            ),
            revealedCount = count
        )
    }

    fun calculateProgress(puzzle: CrosswordPuzzle, state: GameState): ProgressStats {
        val uniqueCells = linkedMapOf<String, String>()
        for (word in puzzle.words) {
            val letters = AzLocale.splitLetters(word.answer)
            for (i in word.cells.indices) {
                val pos = word.cells[i]
                val ch = letters.getOrNull(i) ?: continue
                uniqueCells[cellKey(pos.row, pos.col)] = ch
            }
        }

        val total = uniqueCells.size
        var filled = 0
        var correct = 0
        for ((key, expected) in uniqueCells) {
            val actual = state.userLetters[key]
            if (!actual.isNullOrEmpty()) {
                filled++
                if (AzLocale.toAzUpper(actual) == expected) correct++
            }
        }

        val completedIds = puzzle.words.filter { word ->
            val letters = AzLocale.splitLetters(word.answer)
            word.cells.indices.all { i ->
                val expected = letters.getOrNull(i) ?: return@all false
                val pos = word.cells[i]
                AzLocale.toAzUpper(state.userLetters[cellKey(pos.row, pos.col)] ?: "") == expected
            }
        }.map { it.id }

        val fillPct = if (total > 0) ((filled * 100f) / total).toInt().coerceIn(0, 100) else 0
        val solvePct = if (total > 0) ((correct * 100f) / total).toInt().coerceIn(0, 100) else 0

        return ProgressStats(
            totalUniqueCells = total,
            filledCells = filled,
            correctCells = correct,
            fillPercent = fillPct,
            solvePercent = solvePct,
            isAllFilled = total > 0 && filled == total,
            isSolved = total > 0 && correct == total,
            completedWordIds = completedIds
        )
    }
}
