package az.sozxana.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.sozxana.app.domain.engine.ArrowGeometry
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.GridCellKind
import az.sozxana.app.domain.model.Position
import az.sozxana.app.ui.theme.NotoSansFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import kotlin.math.floor
import kotlin.math.min

/**
 * Hardware-accelerated 120Hz Jetpack Compose Canvas Scandinavian crossword board,
 * styled in Aurora Light & Neon Glass Dark with rounded luminous tiles, glowing cyan
 * active-cell halo, single & double clue cells, and crisp vector straight/bent arrows.
 */
@Composable
fun CrosswordBoard(
    puzzle: CrosswordPuzzle,
    userLetters: Map<String, String>,
    revealedCells: List<String>,
    verifiedCells: List<String>,
    wrongCells: List<String>,
    selectedCell: Position?,
    selectedWordId: String?,
    showMistakes: Boolean,
    onSelectAnswerCell: (Position) -> Unit,
    onSelectClue: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SoxzanaTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val grid = remember(puzzle) { CrosswordEngine.createGrid(puzzle) }
    val activeWord = remember(puzzle, selectedWordId) {
        CrosswordEngine.getWordById(puzzle, selectedWordId)
    }
    val activeWordKeys = remember(activeWord) {
        activeWord?.cells?.map { CrosswordEngine.cellKey(it.row, it.col) }?.toSet() ?: emptySet()
    }
    val revealedSet = remember(revealedCells) { revealedCells.toSet() }
    val verifiedSet = remember(verifiedCells) { verifiedCells.toSet() }
    val wrongSet = remember(wrongCells) { wrongCells.toSet() }

    val isLarge = puzzle.rows >= 12 || puzzle.columns >= 12

    var targetZoom by remember(puzzle.id) { mutableFloatStateOf(if (isLarge) 1.45f else 1f) }
    var targetPan by remember(puzzle.id) { mutableStateOf(Offset.Zero) }
    var isGesturing by remember { mutableStateOf(false) }

    val animZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(stiffness = if (isGesturing) 5000f else Spring.StiffnessMediumLow),
        label = "boardZoom"
    )
    val animPan by animateOffsetAsState(
        targetValue = targetPan,
        animationSpec = spring(stiffness = if (isGesturing) 5000f else Spring.StiffnessMediumLow),
        label = "boardPan"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val vpW = with(density) { maxWidth.toPx() }
        val vpH = with(density) { maxHeight.toPx() }
        val outerPadPx = with(density) { 10.dp.toPx() }
        val framePadPx = with(density) { 7.dp.toPx() }

        val availW = (vpW - (outerPadPx + framePadPx) * 2f).coerceAtLeast(120f)
        val availH = (vpH - (outerPadPx + framePadPx) * 2f).coerceAtLeast(120f)
        val baseCellPx = floor(min(availW / puzzle.columns, availH / puzzle.rows)).coerceAtLeast(18f)
        val gapPx = (baseCellPx * 0.085f).coerceIn(1.5f, 3.8f)
        val gridW = baseCellPx * puzzle.columns
        val gridH = baseCellPx * puzzle.rows

        fun clampPan(offset: Offset, z: Float): Offset {
            if (z <= 1.02f) return Offset.Zero
            val maxX = ((gridW * z - vpW) / 2f + outerPadPx * 2.5f).coerceAtLeast(0f)
            val maxY = ((gridH * z - vpH) / 2f + outerPadPx * 2.5f).coerceAtLeast(0f)
            return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
        }

        LaunchedEffect(selectedWordId) {
            if (activeWord != null && targetZoom > 1.15f) {
                val mid = activeWord.cells[activeWord.cells.size / 2]
                val cx = (mid.col + 0.5f) * baseCellPx - gridW / 2f
                val cy = (mid.row + 0.5f) * baseCellPx - gridH / 2f
                targetPan = clampPan(Offset(-cx * targetZoom, -cy * targetZoom), targetZoom)
            }
        }

        fun hitTest(tap: Offset) {
            val originX = (vpW - gridW) / 2f
            val originY = (vpH - gridH) / 2f
            val localX = (tap.x - vpW / 2f - animPan.x) / animZoom + vpW / 2f - originX
            val localY = (tap.y - vpH / 2f - animPan.y) / animZoom + vpH / 2f - originY
            if (localX < 0f || localY < 0f || localX >= gridW || localY >= gridH) return

            val col = (localX / baseCellPx).toInt().coerceIn(0, puzzle.columns - 1)
            val row = (localY / baseCellPx).toInt().coerceIn(0, puzzle.rows - 1)
            val cell = grid[row][col]

            when (cell.kind) {
                GridCellKind.ANSWER -> onSelectAnswerCell(Position(row, col))
                GridCellKind.CLUE -> cell.clues.firstOrNull()?.let { onSelectClue(it.wordId) }
                GridCellKind.DOUBLE_CLUE -> {
                    val cellLocalY = localY - row * baseCellPx
                    val slotIdx = if (cellLocalY < baseCellPx / 2f) 0 else 1
                    val clue = cell.clues.getOrNull(slotIdx) ?: cell.clues.firstOrNull()
                    clue?.let { onSelectClue(it.wordId) }
                }
                else -> Unit
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(puzzle.id, gridW, gridH) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        isGesturing = true
                        val nextZ = (targetZoom * zoomChange).coerceIn(1f, 2.8f)
                        val nextPan = clampPan(targetPan + panChange, nextZ)
                        targetZoom = nextZ
                        targetPan = nextPan
                        isGesturing = false
                    }
                }
                .pointerInput(puzzle.id, animZoom, animPan, gridW, gridH, baseCellPx) {
                    detectTapGestures(
                        onTap = { tap -> hitTest(tap) },
                        onDoubleTap = {
                            if (targetZoom > 1.2f) {
                                targetZoom = 1f
                                targetPan = Offset.Zero
                            } else {
                                targetZoom = if (isLarge) 2.0f else 1.65f
                                targetPan = clampPan(targetPan, targetZoom)
                            }
                        }
                    )
                }
        ) {
            val originX = (size.width - gridW) / 2f
            val originY = (size.height - gridH) / 2f

            withTransform({
                translate(left = size.width / 2f + animPan.x, top = size.height / 2f + animPan.y)
                scale(scaleX = animZoom, scaleY = animZoom, pivot = Offset.Zero)
                translate(left = -size.width / 2f + originX, top = -size.height / 2f + originY)
            }) {
                val frameR = with(density) { 14.dp.toPx() }
                val tileR = (baseCellPx * 0.14f).coerceIn(3f, 7f)
                val strokeThin = with(density) { 1.dp.toPx() }

                // Ambient glow behind board container
                drawRoundRect(
                    color = palette.boardGlow,
                    topLeft = Offset(-framePadPx - 6f, -framePadPx - 2f),
                    size = Size(gridW + (framePadPx + 6f) * 2f, gridH + (framePadPx + 8f) * 2f),
                    cornerRadius = CornerRadius(frameR + 6f, frameR + 6f)
                )

                // Board gradient container
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.boardBgStart, palette.boardBgEnd),
                        center = Offset(gridW / 2f, gridH * 0.15f),
                        radius = maxOf(gridW, gridH) * 0.85f
                    ),
                    topLeft = Offset(-framePadPx, -framePadPx),
                    size = Size(gridW + framePadPx * 2f, gridH + framePadPx * 2f),
                    cornerRadius = CornerRadius(frameR, frameR)
                )
                drawRoundRect(
                    color = palette.boardBorder,
                    topLeft = Offset(-framePadPx, -framePadPx),
                    size = Size(gridW + framePadPx * 2f, gridH + framePadPx * 2f),
                    cornerRadius = CornerRadius(frameR, frameR),
                    style = Stroke(width = with(density) { 1.2.dp.toPx() })
                )

                // Draw cells with rounded luminous tiles
                val halfGap = gapPx / 2f
                val innerSz = baseCellPx - gapPx
                val corner = CornerRadius(tileR, tileR)

                for (r in 0 until puzzle.rows) {
                    for (c in 0 until puzzle.columns) {
                        val cell = grid[r][c]
                        val x = c * baseCellPx + halfGap
                        val y = r * baseCellPx + halfGap
                        val tl = Offset(x, y)
                        val sz = Size(innerSz, innerSz)

                        when (cell.kind) {
                            GridCellKind.BLOCKED, GridCellKind.EMPTY -> {
                                drawRoundRect(color = palette.blockedCell, topLeft = tl, size = sz, cornerRadius = corner)
                                drawLine(
                                    color = palette.blockedSheen,
                                    start = Offset(x + 2f, y + innerSz - 2f),
                                    end = Offset(x + innerSz - 2f, y + 2f),
                                    strokeWidth = strokeThin
                                )
                            }
                            GridCellKind.CLUE, GridCellKind.DOUBLE_CLUE -> {
                                drawRoundRect(color = palette.clueCell, topLeft = tl, size = sz, cornerRadius = corner)
                                val isDouble = cell.clues.size >= 2
                                cell.clues.forEachIndexed { idx, clue ->
                                    val slotH = if (isDouble) innerSz / 2f else innerSz
                                    val slotY = y + idx * slotH
                                    val isClueActive = clue.wordId == selectedWordId
                                    if (isClueActive) {
                                        drawRoundRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(palette.wordStart, palette.wordEnd),
                                                start = Offset(x, slotY),
                                                end = Offset(x + innerSz, slotY + slotH)
                                            ),
                                            topLeft = Offset(x, slotY),
                                            size = Size(innerSz, slotH),
                                            cornerRadius = corner
                                        )
                                    }
                                    if (isDouble && idx > 0) {
                                        drawLine(
                                            color = palette.gridLine,
                                            start = Offset(x + 2f, slotY),
                                            end = Offset(x + innerSz - 2f, slotY),
                                            strokeWidth = strokeThin
                                        )
                                    }
                                    val fontPx = (innerSz * (if (isDouble) 0.175f else 0.215f)).coerceIn(6.8f, 17f)
                                    val fontSp = with(density) { fontPx.toSp() }
                                    val measured = textMeasurer.measure(
                                        text = clue.shortClue,
                                        style = TextStyle(
                                            fontFamily = NotoSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = fontSp,
                                            lineHeight = fontSp * 1.06f,
                                            color = if (isClueActive && palette.isDark) Color.White
                                            else if (isClueActive) Color(0xFF30206D)
                                            else palette.clueText,
                                            textAlign = TextAlign.Center
                                        ),
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 2,
                                        constraints = Constraints(
                                            maxWidth = (innerSz - 3f).toInt().coerceAtLeast(10),
                                            maxHeight = (slotH - 2f).toInt().coerceAtLeast(8)
                                        )
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            x + (innerSz - measured.size.width) / 2f,
                                            slotY + (slotH - measured.size.height) / 2f
                                        )
                                    )
                                }
                                drawRoundRect(
                                    color = palette.gridLine,
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = corner,
                                    style = Stroke(width = strokeThin)
                                )
                            }
                            GridCellKind.ANSWER -> {
                                val isSel = selectedCell?.row == r && selectedCell.col == c
                                val inWord = cell.key in activeWordKeys
                                val isRev = cell.key in revealedSet
                                val isVer = cell.key in verifiedSet
                                val isWrong = showMistakes && cell.key in wrongSet

                                // Glowing cyan outer halo for selected cell
                                if (isSel) {
                                    drawRoundRect(
                                        color = palette.currentRing.copy(alpha = if (palette.isDark) 0.45f else 0.50f),
                                        topLeft = Offset(x - 3f, y - 3f),
                                        size = Size(innerSz + 6f, innerSz + 6f),
                                        cornerRadius = CornerRadius(tileR + 3f, tileR + 3f)
                                    )
                                }

                                val gradBrush = when {
                                    isSel -> Brush.linearGradient(listOf(palette.currentStart, palette.currentEnd), tl, Offset(x + innerSz, y + innerSz))
                                    inWord -> Brush.linearGradient(listOf(palette.wordStart, palette.wordEnd), tl, Offset(x + innerSz, y + innerSz))
                                    isRev -> Brush.linearGradient(listOf(palette.revealedBg, palette.revealedBg), tl, Offset(x + innerSz, y + innerSz))
                                    isWrong -> Brush.linearGradient(listOf(palette.errorBg, palette.errorBg), tl, Offset(x + innerSz, y + innerSz))
                                    else -> Brush.linearGradient(listOf(palette.answerStart, palette.answerEnd), tl, Offset(x + innerSz, y + innerSz))
                                }

                                drawRoundRect(brush = gradBrush, topLeft = tl, size = sz, cornerRadius = corner)

                                val tileBorderColor = when {
                                    isSel -> palette.currentRing
                                    inWord -> palette.wordBorder
                                    isWrong -> palette.error
                                    else -> palette.answerBorder
                                }
                                drawRoundRect(
                                    color = tileBorderColor,
                                    topLeft = tl,
                                    size = sz,
                                    cornerRadius = corner,
                                    style = Stroke(width = if (isSel) strokeThin * 2.1f else strokeThin)
                                )

                                val letter = userLetters[cell.key]
                                if (!letter.isNullOrEmpty()) {
                                    val txtColor = when {
                                        isWrong -> palette.error
                                        isRev -> palette.revealedText
                                        isSel -> palette.currentText
                                        inWord && palette.isDark -> Color.White
                                        inWord -> Color(0xFF30206D)
                                        else -> palette.ink
                                    }
                                    val fontPx = (innerSz * 0.56f).coerceIn(11f, 44f)
                                    val measured = textMeasurer.measure(
                                        text = letter,
                                        style = TextStyle(
                                            fontFamily = NotoSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = with(density) { fontPx.toSp() },
                                            color = txtColor
                                        )
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            x + (innerSz - measured.size.width) / 2f,
                                            y + (innerSz - measured.size.height) / 2f
                                        )
                                    )
                                }

                                // Non-color indicators for accessibility
                                if (isWrong) {
                                    val bw = innerSz * 0.54f
                                    drawRoundRect(
                                        color = palette.error,
                                        topLeft = Offset(x + (innerSz - bw) / 2f, y + innerSz - 5.5f),
                                        size = Size(bw, 3f),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                } else if (isRev) {
                                    drawCircle(
                                        color = palette.revealedText,
                                        radius = (innerSz * 0.068f).coerceIn(2.5f, 5f),
                                        center = Offset(x + innerSz - 6.5f, y + 6.5f)
                                    )
                                } else if (isVer && !isSel) {
                                    drawCircle(
                                        color = palette.success.copy(alpha = 0.85f),
                                        radius = (innerSz * 0.058f).coerceIn(2f, 4f),
                                        center = Offset(x + innerSz - 6.5f, y + innerSz - 6.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Vector straight & bent arrow overlay
                val unit = baseCellPx / 100f
                val arrowItems = mutableListOf<Pair<ArrowGeometry, Boolean>>()
                for (row in grid) {
                    for (cell in row) {
                        if (cell.clues.isEmpty()) continue
                        val isDouble = cell.clues.size >= 2
                        for (clue in cell.clues) {
                            val geom = Directions.buildArrowGeometry(
                                Position(cell.row, cell.col),
                                clue.arrowType,
                                clue.slot,
                                isDouble
                            )
                            arrowItems.add(geom to (clue.wordId == selectedWordId))
                        }
                    }
                }

                arrowItems.sortedBy { if (it.second) 1 else 0 }.forEach { (geom, isActive) ->
                    val arrowColor = when {
                        isActive && palette.isDark -> Color(0xFF65E8FF)
                        isActive -> Color(0xFF087F9C)
                        palette.isDark -> Color(0xCCB9C6E8)
                        else -> Color(0xCC55608C)
                    }
                    val strokeW = (if (isActive) 8.4f else 6f) * unit
                    val path = Path().apply {
                        val first = geom.points.first()
                        moveTo(first.first * unit, first.second * unit)
                        for (i in 1 until geom.points.size) {
                            lineTo(geom.points[i].first * unit, geom.points[i].second * unit)
                        }
                    }
                    drawPath(
                        path = path,
                        color = arrowColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    val head = Path().apply {
                        moveTo(geom.headTip.first * unit, geom.headTip.second * unit)
                        lineTo(geom.headLeft.first * unit, geom.headLeft.second * unit)
                        lineTo(geom.headRight.first * unit, geom.headRight.second * unit)
                        close()
                    }
                    drawPath(path = head, color = arrowColor)
                }
            }
        }

        // Compact floating zoom controls pill
        if (isLarge || targetZoom > 1.05f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
                    .shadow(6.dp, CircleShape),
                shape = CircleShape,
                color = palette.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, palette.panelBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val next = (targetZoom - 0.35f).coerceAtLeast(1f)
                            targetZoom = next
                            targetPan = clampPan(targetPan, next)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kiçilt", tint = palette.ink, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${(targetZoom * 100).toInt()}%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentCyan,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = {
                            val next = (targetZoom + 0.35f).coerceAtMost(2.8f)
                            targetZoom = next
                            targetPan = clampPan(targetPan, next)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Böyüt", tint = palette.ink, modifier = Modifier.size(16.dp))
                    }
                    if (targetZoom > 1.05f) {
                        IconButton(
                            onClick = {
                                targetZoom = 1f
                                targetPan = Offset.Zero
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.FitScreen, contentDescription = "Ekrana sığdır", tint = palette.ink, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}
