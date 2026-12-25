package az.sozxana.app.domain.generator

import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.locale.AzLocale
import az.sozxana.app.domain.model.ArrowType
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.CrosswordWord
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.Direction
import az.sozxana.app.domain.model.Position
import az.sozxana.app.domain.model.QuestionItem
import az.sozxana.app.domain.validator.PuzzleValidator
import kotlin.random.Random

data class TemplateSlot(
    val id: String,
    val cluePosition: Position,
    val arrowType: ArrowType,
    val clueSlot: Int,
    val length: Int
)

data class PuzzleTemplate(
    val id: String,
    val difficulty: DifficultyId,
    val rows: Int,
    val columns: Int,
    val slots: List<TemplateSlot>,
    val blockedCells: List<Position>
)

private data class ResolvedSlot(
    val id: String,
    val cluePosition: Position,
    val startPosition: Position,
    val direction: Direction,
    val arrowType: ArrowType,
    val clueSlot: Int,
    val length: Int,
    val cells: List<Position>
)

private data class SlotCrossing(
    val selfIndex: Int,
    val otherSlotIdx: Int,
    val otherIndex: Int
)

data class GeneratorResult(
    val success: Boolean,
    val puzzle: CrosswordPuzzle? = null,
    val error: String? = null
)

object CrosswordGenerator {

    private data class WordSpan(val fixed: Int, val start: Int, val end: Int, val preferBent: Boolean = false)

    private fun buildTemplate(
        id: String,
        difficulty: DifficultyId,
        rows: Int,
        columns: Int,
        hWords: List<WordSpan>,
        vWords: List<WordSpan>
    ): PuzzleTemplate {
        val occupied = mutableSetOf<String>()
        data class Raw(val id: String, val dir: Direction, val start: Position, val len: Int, val bent: Boolean)
        val rawSlots = mutableListOf<Raw>()

        hWords.forEachIndexed { idx, hw ->
            val len = hw.end - hw.start + 1
            if (len >= 3) {
                rawSlots.add(Raw("h${idx + 1}", Direction.RIGHT, Position(hw.fixed, hw.start), len, hw.preferBent))
                for (c in hw.start..hw.end) occupied.add(CrosswordEngine.cellKey(hw.fixed, c))
            }
        }
        vWords.forEachIndexed { idx, vw ->
            val len = vw.end - vw.start + 1
            if (len >= 3) {
                rawSlots.add(Raw("v${idx + 1}", Direction.DOWN, Position(vw.start, vw.fixed), len, vw.preferBent))
                for (r in vw.start..vw.end) occupied.add(CrosswordEngine.cellKey(r, vw.fixed))
            }
        }

        val clueCounts = mutableMapOf<String, Int>()
        val slots = mutableListOf<TemplateSlot>()

        fun canUseClue(r: Int, c: Int): Boolean {
            if (r !in 0 until rows || c !in 0 until columns) return false
            val k = CrosswordEngine.cellKey(r, c)
            if (k in occupied) return false
            return (clueCounts[k] ?: 0) < 2
        }

        for (rs in rawSlots) {
            val candidates = if (rs.dir == Direction.RIGHT) {
                if (rs.bent) listOf(
                    Triple(rs.start.row - 1, rs.start.col, ArrowType.DOWN_RIGHT),
                    Triple(rs.start.row, rs.start.col - 1, ArrowType.RIGHT),
                    Triple(rs.start.row + 1, rs.start.col, ArrowType.UP_RIGHT)
                ) else listOf(
                    Triple(rs.start.row, rs.start.col - 1, ArrowType.RIGHT),
                    Triple(rs.start.row - 1, rs.start.col, ArrowType.DOWN_RIGHT),
                    Triple(rs.start.row + 1, rs.start.col, ArrowType.UP_RIGHT)
                )
            } else {
                if (rs.bent) listOf(
                    Triple(rs.start.row, rs.start.col - 1, ArrowType.RIGHT_DOWN),
                    Triple(rs.start.row - 1, rs.start.col, ArrowType.DOWN),
                    Triple(rs.start.row, rs.start.col + 1, ArrowType.LEFT_DOWN)
                ) else listOf(
                    Triple(rs.start.row - 1, rs.start.col, ArrowType.DOWN),
                    Triple(rs.start.row, rs.start.col - 1, ArrowType.RIGHT_DOWN),
                    Triple(rs.start.row, rs.start.col + 1, ArrowType.LEFT_DOWN)
                )
            }
            val avail = candidates.filter { canUseClue(it.first, it.second) }
            val chosen = if (rs.bent) {
                avail.firstOrNull()
            } else {
                avail.minByOrNull { clueCounts[CrosswordEngine.cellKey(it.first, it.second)] ?: 0 }
            }
            if (chosen != null) {
                val ck = CrosswordEngine.cellKey(chosen.first, chosen.second)
                val slotNum = clueCounts[ck] ?: 0
                clueCounts[ck] = slotNum + 1
                slots.add(TemplateSlot(rs.id, Position(chosen.first, chosen.second), chosen.third, slotNum, rs.len))
            }
        }

        val used = occupied + clueCounts.keys
        val blocked = mutableListOf<Position>()
        for (r in 0 until rows) {
            for (c in 0 until columns) {
                if (CrosswordEngine.cellKey(r, c) !in used) blocked.add(Position(r, c))
            }
        }
        return PuzzleTemplate(id, difficulty, rows, columns, slots, blocked)
    }

    private val templates: List<PuzzleTemplate> = listOf(
        buildTemplate(
            "t7_a", DifficultyId.BEGINNER, 7, 7,
            listOf(WordSpan(1, 1, 6, true), WordSpan(3, 1, 5), WordSpan(5, 1, 6)),
            listOf(WordSpan(1, 1, 6, true), WordSpan(3, 1, 5), WordSpan(5, 1, 6))
        ),
        buildTemplate(
            "t7_b", DifficultyId.BEGINNER, 7, 7,
            listOf(WordSpan(1, 1, 4), WordSpan(3, 1, 6, true), WordSpan(5, 2, 6)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 6), WordSpan(5, 2, 6))
        ),
        buildTemplate(
            "t9_a", DifficultyId.EASY, 9, 9,
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 5), WordSpan(5, 3, 8, true), WordSpan(7, 3, 8)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 7), WordSpan(5, 1, 7), WordSpan(7, 4, 8))
        ),
        buildTemplate(
            "t9_b", DifficultyId.EASY, 9, 9,
            listOf(WordSpan(1, 1, 5), WordSpan(3, 3, 7, true), WordSpan(5, 1, 5), WordSpan(7, 3, 8)),
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 7), WordSpan(5, 3, 8), WordSpan(7, 3, 7))
        ),
        buildTemplate(
            "t12_a", DifficultyId.MEDIUM, 12, 12,
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 5), WordSpan(5, 3, 7), WordSpan(7, 5, 9, true), WordSpan(9, 7, 11), WordSpan(11, 7, 11)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 6), WordSpan(5, 3, 8), WordSpan(7, 5, 11, true), WordSpan(9, 7, 11), WordSpan(11, 8, 11))
        ),
        buildTemplate(
            "t15_a", DifficultyId.HARD, 15, 15,
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 5), WordSpan(5, 3, 7), WordSpan(7, 5, 9, true), WordSpan(9, 7, 11), WordSpan(11, 9, 13), WordSpan(13, 9, 13, true)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 6), WordSpan(5, 3, 8), WordSpan(7, 5, 10, true), WordSpan(9, 7, 13), WordSpan(11, 9, 14), WordSpan(13, 10, 14, true))
        ),
        buildTemplate(
            "t17_a", DifficultyId.EXPERT, 17, 17,
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 5), WordSpan(5, 3, 7), WordSpan(7, 5, 9, true), WordSpan(9, 7, 11), WordSpan(11, 9, 13), WordSpan(13, 11, 15, true), WordSpan(15, 11, 15)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 6), WordSpan(5, 3, 8), WordSpan(7, 5, 10, true), WordSpan(9, 7, 12), WordSpan(11, 9, 15), WordSpan(13, 11, 16, true), WordSpan(15, 12, 16))
        ),
        buildTemplate(
            "t20_a", DifficultyId.MASTER, 20, 20,
            listOf(WordSpan(1, 1, 5, true), WordSpan(3, 1, 5), WordSpan(5, 3, 7), WordSpan(7, 5, 9, true), WordSpan(9, 7, 11), WordSpan(11, 9, 13), WordSpan(13, 11, 15, true), WordSpan(15, 13, 17), WordSpan(17, 15, 19)),
            listOf(WordSpan(1, 1, 4, true), WordSpan(3, 1, 6), WordSpan(5, 3, 8), WordSpan(7, 5, 10, true), WordSpan(9, 7, 12), WordSpan(11, 9, 14), WordSpan(13, 11, 16, true), WordSpan(15, 13, 18), WordSpan(17, 15, 19))
        )
    )

    fun generate(
        difficulty: DifficultyId,
        questions: List<QuestionItem>,
        seed: Long,
        puzzleId: String = "gen_${difficulty.name.lowercase()}_$seed",
        title: String = "${difficulty.labelAz} krossvord",
        preferredCategoryIds: Set<String> = emptySet(),
        maxBacktracks: Int = 25000,
        timeBudgetMs: Long = 3500L
    ): GeneratorResult {
        val candidatesTpl = templates.filter { it.difficulty == difficulty }
        if (candidatesTpl.isEmpty()) return GeneratorResult(false, error = "Şablon tapılmadı.")
        val rng = Random(seed)
        val template = candidatesTpl[rng.nextInt(candidatesTpl.size)]

        val slots = template.slots.map { s ->
            val start = Directions.computeStartFromClue(s.cluePosition, s.arrowType)
            val dir = Directions.parseArrowType(s.arrowType).answerDirection
            ResolvedSlot(s.id, s.cluePosition, start, dir, s.arrowType, s.clueSlot, s.length, Directions.computeWordCells(start, dir, s.length))
        }

        val orderedByLen = mutableMapOf<Int, List<QuestionItem>>()
        val posIndex = mutableMapOf<Int, List<Map<String, Set<Int>>>>()
        for ((len, group) in questions.groupBy { it.length }) {
            val shuffled = group.shuffled(rng).let { list ->
                if (preferredCategoryIds.isNotEmpty()) {
                    list.sortedBy { if (it.categoryId in preferredCategoryIds) 0 else 1 }
                } else list
            }
            orderedByLen[len] = shuffled
            val maps = List(len) { mutableMapOf<String, MutableSet<Int>>() }
            shuffled.forEachIndexed { wi, q ->
                val letters = AzLocale.splitLetters(q.normalizedAnswer)
                for (p in 0 until len) {
                    maps[p].getOrPut(letters[p]) { mutableSetOf() }.add(wi)
                }
            }
            posIndex[len] = maps
        }

        val cellMap = mutableMapOf<String, MutableList<Pair<Int, Int>>>()
        slots.forEachIndexed { si, slot ->
            slot.cells.forEachIndexed { li, pos ->
                cellMap.getOrPut(CrosswordEngine.cellKey(pos.row, pos.col)) { mutableListOf() }.add(si to li)
            }
        }
        val crossings = List(slots.size) { mutableListOf<SlotCrossing>() }
        for (entries in cellMap.values) {
            for (i in entries.indices) {
                for (j in (i + 1) until entries.size) {
                    val (aS, aL) = entries[i]
                    val (bS, bL) = entries[j]
                    crossings[aS].add(SlotCrossing(aL, bS, bL))
                    crossings[bS].add(SlotCrossing(bL, aS, aL))
                }
            }
        }

        for (slot in slots) {
            if (orderedByLen[slot.length].isNullOrEmpty()) {
                return GeneratorResult(false, error = "${slot.length} hərfli söz tapılmadı.")
            }
        }

        val assigned = arrayOfNulls<QuestionItem>(slots.size)
        val used = mutableSetOf<String>()
        val started = System.currentTimeMillis()
        var backtracks = 0

        fun getCandidates(slotIdx: Int): List<Int> {
            val slot = slots[slotIdx]
            val pool = orderedByLen[slot.length] ?: return emptyList()
            val maps = posIndex[slot.length] ?: return emptyList()
            var intersected: MutableSet<Int>? = null

            for (cr in crossings[slotIdx]) {
                val other = assigned[cr.otherSlotIdx] ?: continue
                val req = AzLocale.splitLetters(other.normalizedAnswer)[cr.otherIndex]
                val bucket = maps[cr.selfIndex][req] ?: return emptyList()
                if (intersected == null) {
                    intersected = bucket.toMutableSet()
                } else {
                    intersected.retainAll(bucket)
                    if (intersected.isEmpty()) return emptyList()
                }
            }

            return if (intersected == null) {
                pool.indices.filter { pool[it].normalizedAnswer !in used }
            } else {
                intersected.filter { pool[it].normalizedAnswer !in used }
            }
        }

        fun solve(depth: Int): Boolean {
            if (depth == slots.size) return true
            if (backtracks > maxBacktracks || System.currentTimeMillis() - started > timeBudgetMs) return false

            var bestSlot = -1
            var bestCands = emptyList<Int>()
            var bestDeg = -1

            for (i in slots.indices) {
                if (assigned[i] != null) continue
                val cands = getCandidates(i)
                if (cands.isEmpty()) return false
                val deg = crossings[i].size
                if (bestSlot == -1 || cands.size < bestCands.size || (cands.size == bestCands.size && deg > bestDeg)) {
                    bestSlot = i; bestCands = cands; bestDeg = deg
                    if (cands.size == 1) break
                }
            }
            if (bestSlot == -1) return false

            val pool = orderedByLen[slots[bestSlot].length]!!
            val limit = minOf(bestCands.size, 96)
            for (k in 0 until limit) {
                val q = pool[bestCands[k]]
                assigned[bestSlot] = q
                used.add(q.normalizedAnswer)

                val ok = crossings[bestSlot].all { cr ->
                    assigned[cr.otherSlotIdx] != null || getCandidates(cr.otherSlotIdx).isNotEmpty()
                }
                if (ok && solve(depth + 1)) return true

                assigned[bestSlot] = null
                used.remove(q.normalizedAnswer)
                backtracks++
                if (backtracks > maxBacktracks || System.currentTimeMillis() - started > timeBudgetMs) return false
            }
            return false
        }

        if (!solve(0)) {
            return GeneratorResult(false, error = "Uyğun krossvord tapılmadı. Yenidən cəhd edin.")
        }

        val words = slots.mapIndexed { i, slot ->
            val q = assigned[i]!!
            CrosswordWord(
                id = "${puzzleId}_${slot.id}",
                clueId = q.id,
                clue = q.fullClue,
                shortClue = q.shortClue,
                answer = q.normalizedAnswer,
                displayAnswer = q.answer,
                cluePosition = slot.cluePosition,
                startPosition = slot.startPosition,
                direction = slot.direction,
                arrowType = slot.arrowType,
                clueSlot = slot.clueSlot,
                cells = slot.cells,
                difficulty = q.difficulty,
                categoryId = q.categoryId,
                additionalHint = q.additionalHint
            )
        }

        val puzzle = CrosswordPuzzle(
            id = puzzleId,
            version = 1,
            title = title,
            rows = template.rows,
            columns = template.columns,
            difficulty = difficulty,
            categoryIds = words.map { it.categoryId }.distinct(),
            words = words,
            blockedCells = template.blockedCells,
            isCustom = true,
            seed = seed
        )

        val check = PuzzleValidator.validate(puzzle)
        if (!check.isValid) {
            return GeneratorResult(false, error = check.errors.firstOrNull()?.message ?: "Validasiya xətası")
        }
        return GeneratorResult(true, puzzle)
    }

    fun searchQuestions(
        questions: List<QuestionItem>,
        pattern: String,
        categoryId: String = "all",
        query: String = ""
    ): List<QuestionItem> {
        val cleanPat = AzLocale.toAzUpper(pattern).replace(" ", "")
        val cleanQ = AzLocale.toAzLower(query.trim())
        return questions.filter { q ->
            if (categoryId != "all" && q.categoryId != categoryId) return@filter false
            if (cleanPat.isNotEmpty()) {
                if (q.length != cleanPat.length) return@filter false
                for (i in cleanPat.indices) {
                    val p = cleanPat[i]
                    if (p != '_' && p != '*' && q.normalizedAnswer[i] != p) return@filter false
                }
            }
            if (cleanQ.isNotEmpty()) {
                val hay = AzLocale.toAzLower("${q.normalizedAnswer} ${q.shortClue} ${q.fullClue}")
                if (!hay.contains(cleanQ)) return@filter false
            }
            true
        }
    }
}
