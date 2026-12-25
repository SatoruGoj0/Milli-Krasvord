package az.sozxana.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import az.sozxana.app.domain.engine.CrosswordEngine
import az.sozxana.app.domain.engine.Directions
import az.sozxana.app.domain.model.CrosswordPuzzle
import az.sozxana.app.domain.model.GridCellKind
import az.sozxana.app.domain.model.Position
import az.sozxana.app.ui.theme.NotoSansFamily
import az.sozxana.app.ui.theme.NotoSerifFamily
import az.sozxana.app.ui.theme.SoxzanaTheme
import kotlin.math.floor
import kotlin.math.min

/**
 * Hardware-accelerated 120Hz Jetpack Compose Canvas Scandinavian crossword board.
 * Supports:
 * - Single & double clue cells with crisp horizontal divider & wrapped Azerbaijani clues
 * - All 12 straight and bent vector arrows
 * - Active word highlight, active cell gold frame, revealed emerald pip, non-color error bar
 * - Smooth pinch-to-zoom, clamped pan, double-tap zoom toggle, and active-word auto-centering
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
        val padPx = with(density) { 12.dp.toPx() }

        val availW = (vpW - padPx * 2f).coerceAtLeast(120f)
        val availH = (vpH - padPx * 2f).coerceAtLeast(120f)
        val baseCellPx = floor(min(availW / puzzle.columns, availH / puzzle.rows)).coerceAtLeast(18f)
        val gridW = baseCellPx * puzzle.columns
        val gridH = baseCellPx * puzzle.rows

        fun clampPan(offset: Offset, z: Float): Offset {
            if (z <= 1.02f) return Offset.Zero
            val maxX = ((gridW * z - vpW) / 2f + padPx * 2f).coerceAtLeast(0f)
            val maxY = ((gridH * z - vpH) / 2f + padPx * 2f).coerceAtLeast(0f)
            return Offset(
                offset.x.coerceIn(-maxX, maxX),
                offset.y.coerceIn(-maxY, maxY)
            )
        }

        // Auto-center active word on large grids when user switches word
        LaunchedEffect(selectedWordId) {
            if (activeWord != null && targetZoom > 1.15f) {
                val mid = activeWord.cells[activeWord.cells.size / 2]
                val cx = (mid.col + 0.5f) * baseCellPx - gridW / 2f
                val cy = (mid.row + 0.5f) * baseCellPx - gridH / 2f
                targetPan = clampPan(Offset(-cx * targetZoom, -cy * targetZoom), targetZoom)
            }
        }

        fun hitTest(tap: Offset) {
            // Convert screen tap into un-transformed grid local coordinates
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
                // Soft editorial card drop shadow under grid
                drawRoundRect(
                    color = Color(0x1F0E1A2E),
                    topLeft = Offset(-2f, 4f),
                    size = Size(gridW + 4f, gridH + 4f),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                val borderStroke = with(density) { 1.dp.toPx() }
                val outerStroke = with(density) { 2.dp.toPx() }

                // Draw cells
                for (r in 0 until puzzle.rows) {
                    for (c in 0 until puzzle.columns) {
                        val cell = grid[r][c]
                        val x = c * baseCellPx
                        val y = r * baseCellPx
                        val tl = Offset(x, y)
                        val sz = Size(baseCellPx, baseCellPx)

                        when (cell.kind) {
                            GridCellKind.BLOCKED, GridCellKind.EMPTY -> {
                                drawRect(color = palette.blockedCell, topLeft = tl, size = sz)
                            }
                            GridCellKind.CLUE, GridCellKind.DOUBLE_CLUE -> {
                                drawRect(color = palette.clueCell, topLeft = tl, size = sz)
                                val isDouble = cell.clues.size >= 2
                                cell.clues.forEachIndexed { idx, clue ->
                                    val slotH = if (isDouble) baseCellPx / 2f else baseCellPx
                                    val slotY = y + idx * slotH
                                    val isClueActive = clue.wordId == selectedWordId
                                    if (isClueActive) {
                                        drawRect(
                                            color = palette.activeWord,
                                            topLeft = Offset(x, slotY),
                                            size = Size(baseCellPx, slotH)
                                        )
                                    }
                                    if (isDouble && idx > 0) {
                                        drawLine(
                                            color = palette.gridBorder,
                                            start = Offset(x, slotY),
                                            end = Offset(x + baseCellPx, slotY),
                                            strokeWidth = borderStroke
                                        )
                                    }
                                    val fontPx = (baseCellPx * (if (isDouble) 0.165f else 0.205f)).coerceIn(7f, 18f)
                                    val fontSp = with(density) { fontPx.toSp() }
                                    val measured = textMeasurer.measure(
                                        text = clue.shortClue,
                                        style = TextStyle(
                                            fontFamily = NotoSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = fontSp,
                                            lineHeight = fontSp * 1.06f,
                                            color = if (isClueActive) Color(0xFF0E1A2E) else palette.clueText,
                                            textAlign = TextAlign.Center
                                        ),
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 2,
                                        constraints = Constraints(
                                            maxWidth = (baseCellPx - 4f).toInt().coerceAtLeast(10),
                                            maxHeight = (slotH - 2f).toInt().coerceAtLeast(8)
                                        )
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            x + (baseCellPx - measured.size.width) / 2f,
                                            slotY + (slotH - measured.size.height) / 2f
                                        )
                                    )
                                }
                            }
                            GridCellKind.ANSWER -> {
                                val isSel = selectedCell?.row == r && selectedCell.col == c
                                val inWord = cell.key in activeWordKeys
                                val isRev = cell.key in revealedSet
                                val isVer = cell.key in verifiedSet
                                val isWrong = showMistakes && cell.key in wrongSet

                                val bg = when {
                                    isSel -> palette.activeCell
                                    inWord -> palette.activeWord
                                    isRev -> palette.revealedBg
                                    isWrong -> palette.errorBg
                                    else -> palette.answerCell
                                }
                                drawRect(color = bg, topLeft = tl, size = sz)

                                val letter = userLetters[cell.key]
                                if (!letter.isNullOrEmpty()) {
                                    val txtColor = when {
                                        isWrong -> palette.error
                                        isRev -> palette.revealedText
                                        isSel -> palette.activeCellText
                                        inWord -> palette.activeWordText
                                        else -> palette.ink
                                    }
                                    val fontPx = (baseCellPx * 0.56f).coerceIn(11f, 44f)
                                    val measured = textMeasurer.measure(
                                        text = letter,
                                        style = TextStyle(
                                            fontFamily = NotoSerifFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = with(density) { fontPx.toSp() },
                                            color = txtColor
                                        )
                                    )
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            x + (baseCellPx - measured.size.width) / 2f,
                                            y + (baseCellPx - measured.size.height) / 2f
                                        )
                                    )
                                }

                                // Non-color accessibility indicators
                                if (isWrong) {
                                    val bw = baseCellPx * 0.56f
                                    drawRoundRect(
                                        color = palette.error,
                                        topLeft = Offset(x + (baseCellPx - bw) / 2f, y + baseCellPx - 6f),
                                        size = Size(bw, 3.5f),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                } else if (isRev) {
                                    drawCircle(
                                        color = palette.revealedText,
                                        radius = (baseCellPx * 0.065f).coerceIn(2.5f, 5f),
                                        center = Offset(x + baseCellPx - 7f, y + 7f)
                                    )
                                } else if (isVer && !isSel) {
                                    drawCircle(
                                        color = palette.success.copy(alpha = 0.8f),
                                        radius = (baseCellPx * 0.055f).coerceIn(2f, 4f),
                                        center = Offset(x + baseCellPx - 7f, y + baseCellPx - 7f)
                                    )
                                }
                            }
                        }

                        // Cell grid lines
                        drawRect(
                            color = palette.gridBorder,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = borderStroke)
                        )
                    }
                }

                // Crisp outer frame
                drawRect(
                    color = palette.gridBorder,
                    topLeft = Offset.Zero,
                    size = Size(gridW, gridH),
                    style = Stroke(width = outerStroke)
                )

                // Active cell inner focus ring
                selectedCell?.let { sel ->
                    if (sel.row in 0 until puzzle.rows && sel.col in 0 until puzzle.columns) {
                        val inset = outerStroke * 0.9f
                        drawRect(
                            color = Color(0xFF0E1A2E),
                            topLeft = Offset(sel.col * baseCellPx + inset, sel.row * baseCellPx + inset),
                            size = Size(baseCellPx - inset * 2f, baseCellPx - inset * 2f),
                            style = Stroke(width = outerStroke * 1.15f)
                        )
                    }
                }

                // Vector straight & bent arrow overlay (scaled cleanly from 100-unit cell space)
                val unit = baseCellPx / 100f
                val inactiveArrowItems = mutableListOf<Pair<az.sozxana.app.domain.engine.ArrowGeometry, Boolean>>()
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
                            inactiveArrowItems.add(geom to (clue.wordId == selectedWordId))
                        }
                    }
                }

                inactiveArrowItems.sortedBy { if (it.second) 1 else 0 }.forEach { (geom, isActive) ->
                    val arrowColor = if (isActive) Color(0xFF0E1A2E) else palette.gridBorder.copy(alpha = 0.88f)
                    val strokeW = (if (isActive) 8f else 5.8f) * unit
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
                        style = Stroke(
                            width = strokeW,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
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

        // Compact floating zoom controls pill (large grids or when zoomed in)
        if (isLarge || targetZoom > 1.05f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
                    .shadow(4.dp, CircleShape),
                shape = CircleShape,
                color = palette.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.borderSubtle)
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
                        color = palette.textSecondary,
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
