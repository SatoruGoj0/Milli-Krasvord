package az.sozxana.app

import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.engine.ScoringEngine
import az.sozxana.app.domain.model.ArrowType
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.CrosswordWord
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.Direction
import az.sozxana.app.domain.model.GameMode
import az.sozxana.app.domain.model.GridCellKind
import az.sozxana.app.domain.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrosswordEngineTest {

    private fun miniPuzzle() = CrosswordPuzzle(
        id = "mini",
        title = "Mini",
        rows = 5,
        columns = 5,
        difficulty = DifficultyId.BEGINNER,
        words = listOf(
            CrosswordWord(
                id = "w1",
                clueId = "c1",
                clue = "Azərbaycanın paytaxtı",
                shortClue = "Paytaxt",
                answer = "BAKI",
                cluePosition = Position(0, 1),
                startPosition = Position(1, 1),
                direction = Direction.RIGHT,
                arrowType = ArrowType.DOWN_RIGHT,
                clueSlot = 0,
                cells = Directions.computeWordCells(Position(1, 1), Direction.RIGHT, 4)
            ),
            CrosswordWord(
                id = "w2",
                clueId = "c2",
                clue = "Atanın atası",
                shortClue = "Baba",
                answer = "BABA",
                cluePosition = Position(1, 0),
                startPosition = Position(1, 1),
                direction = Direction.DOWN,
                arrowType = ArrowType.RIGHT_DOWN,
                clueSlot = 0,
                cells = Directions.computeWordCells(Position(1, 1), Direction.DOWN, 4)
            )
        )
    )

    @Test
    fun all12ArrowTypesResolveAdjacentStartCells() {
        assertEquals(12, ArrowType.entries.size)
        for (arrow in ArrowType.entries) {
            val start = Directions.computeStartFromClue(Position(2, 2), arrow)
            assertEquals(1, kotlin.math.abs(start.row - 2) + kotlin.math.abs(start.col - 2))
        }
    }

    @Test
    fun doubleClueCellsRenderBothSlots() {
        val base = miniPuzzle()
        val dbl = base.copy(
            words = listOf(
                base.words[0].copy(cluePosition = Position(0, 1), clueSlot = 0, arrowType = ArrowType.DOWN_RIGHT),
                base.words[1].copy(cluePosition = Position(0, 1), clueSlot = 1, arrowType = ArrowType.DOWN)
            )
        )
        val grid = CrosswordEngine.createGrid(dbl)
        assertEquals(GridCellKind.DOUBLE_CLUE, grid[0][1].kind)
        assertEquals(2, grid[0][1].clues.size)
    }

    @Test
    fun intersectionToggleEnterDeleteAndRevealLock() {
        val p = miniPuzzle()
        var s = CrosswordEngine.createInitialGameState(p)
        assertEquals("w1", s.selectedWordId)
        s = CrosswordEngine.selectCell(p, s, Position(1, 1))
        assertEquals("w2", s.selectedWordId)
        s = CrosswordEngine.selectCell(p, s, Position(1, 1))
        assertEquals("w1", s.selectedWordId)

        s = CrosswordEngine.enterLetter(p, s, "b")
        assertEquals("B", s.userLetters[CrosswordEngine.cellKey(1, 1)])
        assertEquals(Position(1, 2), s.selectedCell)

        s = CrosswordEngine.deleteLetter(p, s)
        assertNull(s.userLetters[CrosswordEngine.cellKey(1, 1)])

        val rev = CrosswordEngine.revealLetter(p, CrosswordEngine.selectCell(p, s, Position(1, 1)))
        assertNotNull(rev.revealedKey)
        val afterDel = CrosswordEngine.deleteLetter(p, rev.state)
        assertEquals("B", afterDel.userLetters[CrosswordEngine.cellKey(1, 1)])
    }

    @Test
    fun uniqueCellProgressAndAntiDuplicateScoring() {
        val p = miniPuzzle()
        val wrong = mapOf(
            "1,1" to "X", "1,2" to "X", "1,3" to "X", "1,4" to "X",
            "2,1" to "X", "3,1" to "X", "4,1" to "X"
        )
        val sWrong = CrosswordEngine.createInitialGameState(p).copy(userLetters = wrong)
        val prW = CrosswordEngine.calculateProgress(p, sWrong)
        assertEquals(7, prW.totalUniqueCells)
        assertTrue(prW.isAllFilled)
        assertFalse(prW.isSolved)

        val (first, ids) = ScoringEngine.calculateWordScoreDelta(listOf("w1", "w2"), emptyList())
        assertEquals(20, first)
        val (second, _) = ScoringEngine.calculateWordScoreDelta(listOf("w1", "w2"), ids)
        assertEquals(0, second)
        assertEquals(3, ScoringEngine.calculateStars(0, 0))
        assertEquals(0, ScoringEngine.calculateCompletionCoins(GameMode.CLASSIC, true))
    }
}
