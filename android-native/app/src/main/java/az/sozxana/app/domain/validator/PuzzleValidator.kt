package az.sozxana.app.domain.validator

import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.Position

data class ValidationIssue(
    val type: String,
    val message: String,
    val wordId: String? = null,
    val position: Position? = null,
    val isWarning: Boolean = false
)

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<ValidationIssue>,
    val warnings: List<ValidationIssue>
)

object PuzzleValidator {
    private const val MAX_GRID_SIZE = 25
    private const val MAX_SHORT_CLUE_CHARS = 24

    fun validate(puzzle: CrosswordPuzzle): ValidationResult {
        val errors = mutableListOf<ValidationIssue>()
        val warnings = mutableListOf<ValidationIssue>()

        if (puzzle.rows !in 3..MAX_GRID_SIZE || puzzle.columns !in 3..MAX_GRID_SIZE) {
            errors.add(ValidationIssue("INVALID_DIMENSIONS", "Yanlış ölçü: ${puzzle.rows}×${puzzle.columns}"))
            return ValidationResult(false, errors, warnings)
        }
        if (puzzle.words.isEmpty()) {
            errors.add(ValidationIssue("EMPTY_WORDS", "Krossvordda heç bir söz yoxdur."))
            return ValidationResult(false, errors, warnings)
        }

        fun inBounds(r: Int, c: Int) = r in 0 until puzzle.rows && c in 0 until puzzle.columns
        val blockedSet = puzzle.blockedCells.map { CrosswordEngine.cellKey(it.row, it.col) }.toSet()
        val seenIds = mutableSetOf<String>()
        val seenAnswers = mutableMapOf<String, String>()
        val clueSlots = mutableMapOf<String, MutableSet<Int>>()
        val answerLetters = mutableMapOf<String, String>()
        val hOccupied = mutableMapOf<String, String>()
        val vOccupied = mutableMapOf<String, String>()
        val cellToWords = mutableMapOf<String, MutableList<String>>()

        for (word in puzzle.words) {
            if (!seenIds.add(word.id)) {
                errors.add(ValidationIssue("DUPLICATE_WORD_ID", "Təkrarlanan söz ID: ${word.id}", word.id))
            }
            if (word.clue.isBlank() || word.shortClue.isBlank()) {
                errors.add(ValidationIssue("MISSING_CLUE", "Sual mətni boşdur: ${word.id}", word.id))
            } else if (word.shortClue.trim().length > MAX_SHORT_CLUE_CHARS) {
                warnings.add(
                    ValidationIssue("CLUE_TOO_LONG", "Qısa sual çox uzundur: ${word.shortClue}", word.id, word.cluePosition, true)
                )
            }

            val norm = AzLocale.normalizeAnswer(word.answer)
            if (norm.isEmpty()) {
                errors.add(ValidationIssue("EMPTY_ANSWER", "Boş cavab: ${word.id}", word.id))
                continue
            }
            if (!AzLocale.isValidAzWord(word.answer)) {
                errors.add(ValidationIssue("INVALID_CHAR", "Dəstəklənməyən simvol: ${word.answer}", word.id))
            }
            val prevWord = seenAnswers.putIfAbsent(norm, word.id)
            if (prevWord != null) {
                errors.add(ValidationIssue("DUPLICATE_ANSWER", "Təkrarlanan cavab: $norm ($prevWord, ${word.id})", word.id))
            }

            val letters = AzLocale.splitLetters(word.answer)
            if (word.cells.size != letters.size) {
                errors.add(ValidationIssue("LENGTH_MISMATCH", "Uzunluq uyğun deyil: ${word.id}", word.id))
                continue
            }

            val expectedCells = Directions.computeWordCells(word.startPosition, word.direction, letters.size)
            if (expectedCells != word.cells) {
                errors.add(ValidationIssue("CELL_PATH_MISMATCH", "Xana yolu uyğun deyil: ${word.id}", word.id, word.startPosition))
            }

            if (!inBounds(word.cluePosition.row, word.cluePosition.col)) {
                errors.add(ValidationIssue("OUT_OF_BOUNDS", "Sual hüdudlardan kənarda: ${word.id}", word.id, word.cluePosition))
            } else {
                val ck = CrosswordEngine.cellKey(word.cluePosition.row, word.cluePosition.col)
                if (ck in blockedSet) {
                    errors.add(ValidationIssue("CLUE_OVERLAP", "Sual bloklanmış xanadadır: ${word.id}", word.id, word.cluePosition))
                }
                val slots = clueSlots.getOrPut(ck) { mutableSetOf() }
                if (word.clueSlot !in 0..1 || !slots.add(word.clueSlot)) {
                    errors.add(ValidationIssue("CLUE_SLOT_INVALID", "Yanlış clueSlot (${word.clueSlot}): ${word.id}", word.id, word.cluePosition))
                }
            }

            val expectedStart = Directions.computeStartFromClue(word.cluePosition, word.arrowType)
            val expectedDir = Directions.parseArrowType(word.arrowType).answerDirection
            if (expectedStart != word.startPosition || expectedDir != word.direction) {
                errors.add(ValidationIssue("ARROW_MISMATCH", "Ox uyğunsuzluğu (${word.arrowType}): ${word.id}", word.id, word.cluePosition))
            }

            val isH = Directions.isHorizontal(word.direction)
            for (i in word.cells.indices) {
                val pos = word.cells[i]
                val ch = letters[i]
                if (!inBounds(pos.row, pos.col)) {
                    errors.add(ValidationIssue("OUT_OF_BOUNDS", "Cavab xanası kənarda: ${word.id}", word.id, pos))
                    continue
                }
                val ak = CrosswordEngine.cellKey(pos.row, pos.col)
                if (ak in blockedSet) {
                    errors.add(ValidationIssue("CLUE_OVERLAP", "Cavab bloklanmış xanadadır: ${word.id}", word.id, pos))
                }
                val axisMap = if (isH) hOccupied else vOccupied
                val existingOnAxis = axisMap.putIfAbsent(ak, word.id)
                if (existingOnAxis != null) {
                    errors.add(ValidationIssue("SAME_AXIS_OVERLAP", "Eyni oxda üst-üstə düşən sözlər: $existingOnAxis, ${word.id}", word.id, pos))
                }
                val existingLetter = answerLetters.putIfAbsent(ak, ch)
                if (existingLetter != null && existingLetter != ch) {
                    errors.add(ValidationIssue("INTERSECTION_MISMATCH", "Kəsişmə uyğunsuzluğu ($ak): $existingLetter != $ch", word.id, pos))
                }
                cellToWords.getOrPut(ak) { mutableListOf() }.add(word.id)
            }
        }

        for (ck in clueSlots.keys) {
            if (ck in answerLetters) {
                errors.add(ValidationIssue("CLUE_OVERLAP", "Sual və cavab xanası üst-üstə düşür: $ck"))
            }
        }

        for (r in 0 until puzzle.rows) {
            for (c in 0 until puzzle.columns) {
                val k1 = CrosswordEngine.cellKey(r, c)
                if (k1 !in answerLetters) continue
                if (c + 1 < puzzle.columns) {
                    val k2 = CrosswordEngine.cellKey(r, c + 1)
                    if (k2 in answerLetters) {
                        val w1 = hOccupied[k1]
                        val w2 = hOccupied[k2]
                        if (w1 == null || w2 == null || w1 != w2) {
                            errors.add(ValidationIssue("UNINTENDED_RUN", "Təsadüfi üfüqi ardıcıllıq: ($r,$c)–($r,${c + 1})", position = Position(r, c)))
                        }
                    }
                }
                if (r + 1 < puzzle.rows) {
                    val k2 = CrosswordEngine.cellKey(r + 1, c)
                    if (k2 in answerLetters) {
                        val w1 = vOccupied[k1]
                        val w2 = vOccupied[k2]
                        if (w1 == null || w2 == null || w1 != w2) {
                            errors.add(ValidationIssue("UNINTENDED_RUN", "Təsadüfi şaquli ardıcıllıq: ($r,$c)–(${r + 1},$c)", position = Position(r, c)))
                        }
                    }
                }
            }
        }

        if (puzzle.words.size > 1) {
            val adj = mutableMapOf<String, MutableSet<String>>()
            puzzle.words.forEach { adj[it.id] = mutableSetOf() }
            for (owners in cellToWords.values) {
                for (i in owners.indices) {
                    for (j in (i + 1) until owners.size) {
                        adj[owners[i]]?.add(owners[j])
                        adj[owners[j]]?.add(owners[i])
                    }
                }
            }
            val visited = mutableSetOf<String>()
            val queue = ArrayDeque<String>()
            queue.add(puzzle.words.first().id)
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                if (!visited.add(curr)) continue
                adj[curr]?.forEach { if (it !in visited) queue.add(it) }
            }
            if (visited.size != puzzle.words.size) {
                errors.add(ValidationIssue("DISCONNECTED_PUZZLE", "Bütün sözlər əlaqəli deyil."))
            }
        }

        return ValidationResult(errors.isEmpty(), errors, warnings)
    }
}
