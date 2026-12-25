package az.sozxana.app.domain.engine

import az.sozxana.app.domain.model.ArrowType
import az.sozxana.app.domain.model.Direction
import az.sozxana.app.domain.model.Position

data class Vector(val dr: Int, val dc: Int)

data class ParsedArrow(
    val stepDirection: Direction,
    val answerDirection: Direction,
    val isBent: Boolean
)

data class ArrowGeometry(
    val points: List<Pair<Float, Float>>, // in 100x100 cell coordinate space
    val headTip: Pair<Float, Float>,
    val headLeft: Pair<Float, Float>,
    val headRight: Pair<Float, Float>
)

object Directions {
    fun vector(direction: Direction): Vector = when (direction) {
        Direction.RIGHT -> Vector(0, 1)
        Direction.LEFT -> Vector(0, -1)
        Direction.DOWN -> Vector(1, 0)
        Direction.UP -> Vector(-1, 0)
    }

    fun parseArrowType(arrowType: ArrowType): ParsedArrow = when (arrowType) {
        ArrowType.RIGHT -> ParsedArrow(Direction.RIGHT, Direction.RIGHT, false)
        ArrowType.LEFT -> ParsedArrow(Direction.LEFT, Direction.LEFT, false)
        ArrowType.DOWN -> ParsedArrow(Direction.DOWN, Direction.DOWN, false)
        ArrowType.UP -> ParsedArrow(Direction.UP, Direction.UP, false)
        ArrowType.DOWN_RIGHT -> ParsedArrow(Direction.DOWN, Direction.RIGHT, true)
        ArrowType.DOWN_LEFT -> ParsedArrow(Direction.DOWN, Direction.LEFT, true)
        ArrowType.UP_RIGHT -> ParsedArrow(Direction.UP, Direction.RIGHT, true)
        ArrowType.UP_LEFT -> ParsedArrow(Direction.UP, Direction.LEFT, true)
        ArrowType.RIGHT_DOWN -> ParsedArrow(Direction.RIGHT, Direction.DOWN, true)
        ArrowType.RIGHT_UP -> ParsedArrow(Direction.RIGHT, Direction.UP, true)
        ArrowType.LEFT_DOWN -> ParsedArrow(Direction.LEFT, Direction.DOWN, true)
        ArrowType.LEFT_UP -> ParsedArrow(Direction.LEFT, Direction.UP, true)
    }

    fun isHorizontal(direction: Direction): Boolean =
        direction == Direction.RIGHT || direction == Direction.LEFT

    fun computeStartFromClue(cluePosition: Position, arrowType: ArrowType): Position {
        val vec = vector(parseArrowType(arrowType).stepDirection)
        return Position(cluePosition.row + vec.dr, cluePosition.col + vec.dc)
    }

    fun computeWordCells(startPosition: Position, direction: Direction, length: Int): List<Position> {
        val vec = vector(direction)
        return List(length) { i ->
            Position(startPosition.row + vec.dr * i, startPosition.col + vec.dc * i)
        }
    }

    /**
     * Exact vector arrow path + arrowhead in grid units (1 cell = 100 units),
     * matching Scandinavian newspaper scanword ergonomics without covering clue text or letters.
     */
    fun buildArrowGeometry(
        cluePosition: Position,
        arrowType: ArrowType,
        slot: Int,
        isDoubleClue: Boolean
    ): ArrowGeometry {
        val parsed = parseArrowType(arrowType)
        val s = 100f
        val cx = cluePosition.col * s
        val cy = cluePosition.row * s
        val slotCenterY = if (isDoubleClue) (if (slot == 0) cy + 25f else cy + 75f) else cy + 50f

        val startX: Float
        val startY: Float
        val mid: Pair<Float, Float>?
        val endX: Float
        val endY: Float
        val headDir: Direction

        if (!parsed.isBent) {
            mid = null
            when (parsed.stepDirection) {
                Direction.RIGHT -> {
                    startX = cx + 92f; startY = slotCenterY
                    endX = cx + 114f; endY = slotCenterY
                    headDir = Direction.RIGHT
                }
                Direction.LEFT -> {
                    startX = cx + 8f; startY = slotCenterY
                    endX = cx - 14f; endY = slotCenterY
                    headDir = Direction.LEFT
                }
                Direction.DOWN -> {
                    startX = cx + 50f; startY = cy + 92f
                    endX = cx + 50f; endY = cy + 114f
                    headDir = Direction.DOWN
                }
                Direction.UP -> {
                    startX = cx + 50f; startY = cy + 8f
                    endX = cx + 50f; endY = cy - 14f
                    headDir = Direction.UP
                }
            }
        } else {
            val margin = 15f
            when (arrowType) {
                ArrowType.DOWN_RIGHT -> {
                    startX = cx + margin; startY = cy + 92f
                    mid = (cx + margin) to (cy + 116f)
                    endX = cx + 38f; endY = cy + 116f
                    headDir = Direction.RIGHT
                }
                ArrowType.DOWN_LEFT -> {
                    startX = cx + s - margin; startY = cy + 92f
                    mid = (cx + s - margin) to (cy + 116f)
                    endX = cx + s - 38f; endY = cy + 116f
                    headDir = Direction.LEFT
                }
                ArrowType.UP_RIGHT -> {
                    startX = cx + margin; startY = cy + 8f
                    mid = (cx + margin) to (cy - 16f)
                    endX = cx + 38f; endY = cy - 16f
                    headDir = Direction.RIGHT
                }
                ArrowType.UP_LEFT -> {
                    startX = cx + s - margin; startY = cy + 8f
                    mid = (cx + s - margin) to (cy - 16f)
                    endX = cx + s - 38f; endY = cy - 16f
                    headDir = Direction.LEFT
                }
                ArrowType.RIGHT_DOWN -> {
                    startX = cx + 92f; startY = if (isDoubleClue) slotCenterY else cy + margin
                    mid = (cx + 116f) to startY
                    endX = cx + 116f; endY = if (isDoubleClue) (startY + 28f).coerceAtMost(cy + 136f) else cy + 38f
                    headDir = Direction.DOWN
                }
                ArrowType.RIGHT_UP -> {
                    startX = cx + 92f; startY = if (isDoubleClue) slotCenterY else cy + s - margin
                    mid = (cx + 116f) to startY
                    endX = cx + 116f; endY = if (isDoubleClue) (startY - 28f).coerceAtLeast(cy - 36f) else cy + s - 38f
                    headDir = Direction.UP
                }
                ArrowType.LEFT_DOWN -> {
                    startX = cx + 8f; startY = if (isDoubleClue) slotCenterY else cy + margin
                    mid = (cx - 16f) to startY
                    endX = cx - 16f; endY = if (isDoubleClue) (startY + 28f).coerceAtMost(cy + 136f) else cy + 38f
                    headDir = Direction.DOWN
                }
                ArrowType.LEFT_UP -> {
                    startX = cx + 8f; startY = if (isDoubleClue) slotCenterY else cy + s - margin
                    mid = (cx - 16f) to startY
                    endX = cx - 16f; endY = if (isDoubleClue) (startY - 28f).coerceAtLeast(cy - 36f) else cy + s - 38f
                    headDir = Direction.UP
                }
                else -> {
                    startX = cx + 50f; startY = cy + 50f
                    mid = null
                    endX = cx + 50f; endY = cy + 50f
                    headDir = parsed.answerDirection
                }
            }
        }

        val pts = buildList {
            add(startX to startY)
            if (mid != null) add(mid)
            add(endX to endY)
        }

        val hw = 8f
        val hl = 12f
        val (tip, left, right) = when (headDir) {
            Direction.RIGHT -> Triple(
                (endX + hl * 0.55f) to endY,
                (endX - hl * 0.45f) to (endY - hw),
                (endX - hl * 0.45f) to (endY + hw)
            )
            Direction.LEFT -> Triple(
                (endX - hl * 0.55f) to endY,
                (endX + hl * 0.45f) to (endY - hw),
                (endX + hl * 0.45f) to (endY + hw)
            )
            Direction.DOWN -> Triple(
                endX to (endY + hl * 0.55f),
                (endX - hw) to (endY - hl * 0.45f),
                (endX + hw) to (endY - hl * 0.45f)
            )
            Direction.UP -> Triple(
                endX to (endY - hl * 0.55f),
                (endX - hw) to (endY + hl * 0.45f),
                (endX + hw) to (endY + hl * 0.45f)
            )
        }

        return ArrowGeometry(pts, tip, left, right)
    }
}
