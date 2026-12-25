package az.sozxana.app

import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.model.ArrowType
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.CrosswordWord
import az.sozxana.app.domain.model.DifficultyId
import az.sozxana.app.domain.model.Direction
import az.sozxana.app.domain.model.Position
import az.sozxana.app.domain.validator.PuzzleValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorAndGeneratorTest {
    @Test
    fun rejectsMismatchedIntersectionAndInvalidArrow() {
        val broken = CrosswordPuzzle(
            id = "broken",
            title = "Broken",
            rows = 5,
            columns = 5,
            difficulty = DifficultyId.BEGINNER,
            words = listOf(
                CrosswordWord(
                    id = "w1", clueId = "c1", clue = "T1", shortClue = "T1", answer = "BAKI",
                    cluePosition = Position(0, 1), startPosition = Position(1, 1),
                    direction = Direction.RIGHT, arrowType = ArrowType.DOWN_RIGHT, clueSlot = 0,
                    cells = Directions.computeWordCells(Position(1, 1), Direction.RIGHT, 4)
                ),
                CrosswordWord(
                    id = "w2", clueId = "c2", clue = "T2", shortClue = "T2", answer = "ALMA",
                    cluePosition = Position(1, 0), startPosition = Position(1, 1),
                    direction = Direction.DOWN, arrowType = ArrowType.DOWN, clueSlot = 0,
                    cells = Directions.computeWordCells(Position(1, 1), Direction.DOWN, 4)
                )
            )
        )
        val res = PuzzleValidator.validate(broken)
        assertFalse(res.isValid)
        assertTrue(res.errors.any { it.type == "INTERSECTION_MISMATCH" })
        assertTrue(res.errors.any { it.type == "ARROW_MISMATCH" })
    }
}
