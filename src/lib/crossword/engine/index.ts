import type {
  CrosswordPuzzle,
  CrosswordWord,
  Direction,
  GameMode,
  GameState,
  GridCell,
  Position,
  ProgressStats,
} from "@/types/crossword";
import { splitAzLetters, toAzUpper, isAzLetter } from "@/lib/localization/azerbaijani";
import { isHorizontalDirection, DIRECTION_VECTORS } from "@/lib/crossword/directions";

export function cellKey(row: number, col: number): string {
  return `${row},${col}`;
}

export function parseCellKey(key: string): Position {
  const [r, c] = key.split(",").map(Number);
  return { row: r ?? 0, col: c ?? 0 };
}

/**
 * Initialize a 2D grid matrix for a Scandinavian crossword puzzle.
 */
export function createGrid(puzzle: CrosswordPuzzle): GridCell[][] {
  const grid: GridCell[][] = [];
  for (let r = 0; r < puzzle.rows; r++) {
    const row: GridCell[] = [];
    for (let c = 0; c < puzzle.columns; c++) {
      row.push({
        row: r,
        col: c,
        key: cellKey(r, c),
        kind: "empty",
        wordIds: [],
        clues: [],
      });
    }
    grid.push(row);
  }

  // Mark blocked cells
  for (const blocked of puzzle.blockedCells) {
    const cell = grid[blocked.row]?.[blocked.col];
    if (cell) {
      cell.kind = "blocked";
    }
  }

  // Place all words and clues
  for (const word of puzzle.words) {
    placeWord(grid, word);
  }

  return grid;
}

/**
 * Place a single CrosswordWord (its clue cell reference and answer cells) onto the grid.
 */
export function placeWord(grid: GridCell[][], word: CrosswordWord): void {
  const clueCell = grid[word.cluePosition.row]?.[word.cluePosition.col];
  if (clueCell) {
    clueCell.clues.push({
      wordId: word.id,
      clueId: word.clueId,
      shortClue: word.shortClue,
      clue: word.clue,
      direction: word.direction,
      arrowType: word.arrowType,
      slot: word.clueSlot,
      startPosition: word.startPosition,
    });
    clueCell.clues.sort((a, b) => a.slot - b.slot);
    clueCell.kind = clueCell.clues.length >= 2 ? "double_clue" : "clue";
  }

  const letters = splitAzLetters(word.answer);
  for (let i = 0; i < word.cells.length; i++) {
    const pos = word.cells[i];
    if (!pos) continue;
    const cell = grid[pos.row]?.[pos.col];
    if (!cell) continue;
    cell.kind = "answer";
    if (!cell.wordIds.includes(word.id)) {
      cell.wordIds.push(word.id);
    }
    const ch = letters[i];
    if (ch && !cell.solution) {
      cell.solution = ch;
    }
  }
}

export function getCell(grid: GridCell[][], pos: Position): GridCell | null {
  return grid[pos.row]?.[pos.col] ?? null;
}

export function getWordById(puzzle: CrosswordPuzzle, wordId: string | null): CrosswordWord | null {
  if (!wordId) return null;
  return puzzle.words.find((w) => w.id === wordId) ?? null;
}

export function getWordCells(puzzle: CrosswordPuzzle, wordId: string): Position[] {
  const word = getWordById(puzzle, wordId);
  return word ? word.cells : [];
}

export function getWordsAtCell(puzzle: CrosswordPuzzle, pos: Position): CrosswordWord[] {
  return puzzle.words.filter((w) =>
    w.cells.some((c) => c.row === pos.row && c.col === pos.col)
  );
}

/**
 * Create a fresh initial GameState for a puzzle.
 */
export function createInitialGameState(
  puzzle: CrosswordPuzzle,
  mode: GameMode = "classic",
  timeLimitSeconds?: number
): GameState {
  const now = new Date().toISOString();
  const firstWord = puzzle.words[0] ?? null;
  const firstCell = firstWord?.cells[0] ?? null;

  return {
    puzzleId: puzzle.id,
    puzzleVersion: puzzle.version,
    sessionId: `${puzzle.id}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    mode,
    selectedCell: firstCell,
    selectedWordId: firstWord?.id ?? null,
    activeDirection: firstWord?.direction ?? "RIGHT",
    userLetters: {},
    revealedCells: [],
    verifiedCells: [],
    wrongCells: [],
    scoredWordIds: [],
    extraHintWordIds: [],
    elapsedSeconds: 0,
    timeLimitSeconds,
    mistakes: 0,
    hintsUsed: 0,
    score: 0,
    isCompleted: false,
    isTimedOut: false,
    startedAt: now,
    updatedAt: now,
  };
}

/**
 * Select a clue/word: highlights the complete word and focuses its first editable empty cell
 * (or first editable cell if all filled, else first cell).
 */
export function selectWord(
  puzzle: CrosswordPuzzle,
  state: GameState,
  wordId: string
): GameState {
  const word = getWordById(puzzle, wordId);
  if (!word) return state;

  const revealedSet = new Set(state.revealedCells);
  const firstEmptyEditable = word.cells.find((c) => {
    const k = cellKey(c.row, c.col);
    return !revealedSet.has(k) && !state.userLetters[k];
  });
  const firstEditable = word.cells.find((c) => !revealedSet.has(cellKey(c.row, c.col)));
  const targetCell = firstEmptyEditable ?? firstEditable ?? word.cells[0] ?? null;

  return {
    ...state,
    selectedWordId: word.id,
    selectedCell: targetCell,
    activeDirection: word.direction,
    updatedAt: new Date().toISOString(),
  };
}

/**
 * Select an answer cell:
 * - Tapping an already-selected intersection cell toggles between horizontal and vertical words.
 * - Otherwise preserves current axis direction when possible.
 */
export function selectCell(
  puzzle: CrosswordPuzzle,
  state: GameState,
  pos: Position
): GameState {
  const words = getWordsAtCell(puzzle, pos);
  if (words.length === 0) return state;

  const isSameCell =
    state.selectedCell !== null &&
    state.selectedCell.row === pos.row &&
    state.selectedCell.col === pos.col;

  let chosen: CrosswordWord | undefined;

  if (isSameCell && words.length > 1) {
    const currentIdx = words.findIndex((w) => w.id === state.selectedWordId);
    chosen = words[(currentIdx + 1) % words.length];
  } else if (state.selectedWordId && words.some((w) => w.id === state.selectedWordId)) {
    chosen = words.find((w) => w.id === state.selectedWordId);
  } else {
    const preferHorizontal = isHorizontalDirection(state.activeDirection);
    chosen =
      words.find((w) => isHorizontalDirection(w.direction) === preferHorizontal) ??
      words[0];
  }

  if (!chosen) return state;

  return {
    ...state,
    selectedCell: pos,
    selectedWordId: chosen.id,
    activeDirection: chosen.direction,
    updatedAt: new Date().toISOString(),
  };
}

export function getNextCell(
  puzzle: CrosswordPuzzle,
  state: GameState,
  from: Position,
  skipRevealed = true,
  preferEmpty = false
): Position | null {
  const word = getWordById(puzzle, state.selectedWordId);
  if (!word) return null;

  const idx = word.cells.findIndex((c) => c.row === from.row && c.col === from.col);
  if (idx < 0) return null;

  const revealedSet = new Set(state.revealedCells);

  if (preferEmpty) {
    for (let i = idx + 1; i < word.cells.length; i++) {
      const c = word.cells[i];
      if (!c) continue;
      const k = cellKey(c.row, c.col);
      if (skipRevealed && revealedSet.has(k)) continue;
      if (!state.userLetters[k]) return c;
    }
  }

  for (let i = idx + 1; i < word.cells.length; i++) {
    const c = word.cells[i];
    if (!c) continue;
    const k = cellKey(c.row, c.col);
    if (skipRevealed && revealedSet.has(k)) continue;
    return c;
  }

  return null;
}

export function getPreviousCell(
  puzzle: CrosswordPuzzle,
  state: GameState,
  from: Position,
  skipRevealed = true
): Position | null {
  const word = getWordById(puzzle, state.selectedWordId);
  if (!word) return null;

  const idx = word.cells.findIndex((c) => c.row === from.row && c.col === from.col);
  if (idx < 0) return null;

  const revealedSet = new Set(state.revealedCells);
  for (let i = idx - 1; i >= 0; i--) {
    const c = word.cells[i];
    if (!c) continue;
    const k = cellKey(c.row, c.col);
    if (skipRevealed && revealedSet.has(k)) continue;
    return c;
  }

  return null;
}

export function getNextWord(
  puzzle: CrosswordPuzzle,
  currentWordId: string | null,
  onlyIncomplete = false,
  state?: GameState
): CrosswordWord | null {
  if (puzzle.words.length === 0) return null;
  const currentIdx = currentWordId
    ? puzzle.words.findIndex((w) => w.id === currentWordId)
    : -1;

  for (let step = 1; step <= puzzle.words.length; step++) {
    const idx = (currentIdx + step + puzzle.words.length) % puzzle.words.length;
    const candidate = puzzle.words[idx];
    if (!candidate) continue;
    if (!onlyIncomplete || !state) return candidate;
    const hasEmpty = candidate.cells.some(
      (c) => !state.userLetters[cellKey(c.row, c.col)]
    );
    if (hasEmpty) return candidate;
  }

  return puzzle.words[Math.max(0, currentIdx)] ?? null;
}

export function getPreviousWord(
  puzzle: CrosswordPuzzle,
  currentWordId: string | null
): CrosswordWord | null {
  if (puzzle.words.length === 0) return null;
  const currentIdx = currentWordId
    ? puzzle.words.findIndex((w) => w.id === currentWordId)
    : 0;
  const idx = (currentIdx - 1 + puzzle.words.length) % puzzle.words.length;
  return puzzle.words[idx] ?? null;
}

/**
 * Arrow-key spatial navigation on the grid (for physical keyboards).
 */
export function moveSelectionByArrow(
  puzzle: CrosswordPuzzle,
  grid: GridCell[][],
  state: GameState,
  arrowDir: Direction
): GameState {
  if (!state.selectedCell) return state;
  const vec = DIRECTION_VECTORS[arrowDir];
  let r = state.selectedCell.row + vec.dr;
  let c = state.selectedCell.col + vec.dc;

  while (r >= 0 && r < puzzle.rows && c >= 0 && c < puzzle.columns) {
    const cell = grid[r]?.[c];
    if (cell && cell.kind === "answer") {
      return selectCell(puzzle, { ...state, activeDirection: arrowDir }, { row: r, col: c });
    }
    r += vec.dr;
    c += vec.dc;
  }
  return state;
}

/**
 * Enter a single Azerbaijani letter into the currently selected cell.
 * Preserves hint-revealed cells, normalizes via az-AZ, advances cursor.
 */
export function enterLetter(
  puzzle: CrosswordPuzzle,
  state: GameState,
  rawLetter: string,
  options?: { autoAdvance?: boolean }
): GameState {
  if (state.isCompleted || state.isTimedOut || !state.selectedCell) return state;
  const normalized = toAzUpper(rawLetter);
  if (!isAzLetter(normalized)) return state;

  const key = cellKey(state.selectedCell.row, state.selectedCell.col);
  if (state.revealedCells.includes(key)) {
    // Skip locked revealed cell and try advancing to next editable cell
    const next = getNextCell(puzzle, state, state.selectedCell, true, false);
    if (!next) return state;
    return enterLetter(puzzle, { ...state, selectedCell: next }, normalized, options);
  }

  const nextLetters = {
    ...state.userLetters,
    [key]: normalized,
  };
  const nextWrong = state.wrongCells.filter((k) => k !== key);
  const nextVerified = state.verifiedCells.filter((k) => k !== key);

  let nextState: GameState = {
    ...state,
    userLetters: nextLetters,
    wrongCells: nextWrong,
    verifiedCells: nextVerified,
    updatedAt: new Date().toISOString(),
  };

  // Advance to next empty editable cell, or next editable cell
  const nextEmpty = getNextCell(puzzle, nextState, state.selectedCell, true, true);
  if (nextEmpty) {
    nextState = { ...nextState, selectedCell: nextEmpty };
  } else {
    const nextAny = getNextCell(puzzle, nextState, state.selectedCell, true, false);
    if (nextAny) {
      nextState = { ...nextState, selectedCell: nextAny };
    } else if (options?.autoAdvance) {
      const nextWord = getNextWord(puzzle, nextState.selectedWordId, true, nextState);
      if (nextWord && nextWord.id !== nextState.selectedWordId) {
        nextState = selectWord(puzzle, nextState, nextWord.id);
      }
    }
  }

  return nextState;
}

/**
 * Delete letter (Backspace behavior per spec Section 14):
 * - If current editable cell is filled -> clear it.
 * - Else -> move back to previous editable cell and clear it.
 * - Never clears hint-revealed cells.
 */
export function deleteLetter(puzzle: CrosswordPuzzle, state: GameState): GameState {
  if (state.isCompleted || state.isTimedOut || !state.selectedCell) return state;

  const currentKey = cellKey(state.selectedCell.row, state.selectedCell.col);
  const isCurrentLocked = state.revealedCells.includes(currentKey);
  const currentValue = state.userLetters[currentKey];

  if (!isCurrentLocked && currentValue) {
    const nextLetters = { ...state.userLetters };
    delete nextLetters[currentKey];
    return {
      ...state,
      userLetters: nextLetters,
      wrongCells: state.wrongCells.filter((k) => k !== currentKey),
      verifiedCells: state.verifiedCells.filter((k) => k !== currentKey),
      updatedAt: new Date().toISOString(),
    };
  }

  const prev = getPreviousCell(puzzle, state, state.selectedCell, true);
  if (!prev) return state;

  const prevKey = cellKey(prev.row, prev.col);
  const nextLetters = { ...state.userLetters };
  delete nextLetters[prevKey];

  return {
    ...state,
    selectedCell: prev,
    userLetters: nextLetters,
    wrongCells: state.wrongCells.filter((k) => k !== prevKey),
    verifiedCells: state.verifiedCells.filter((k) => k !== prevKey),
    updatedAt: new Date().toISOString(),
  };
}

/**
 * Check a single word against its solution.
 */
export function checkWord(
  puzzle: CrosswordPuzzle,
  state: GameState,
  wordId: string
): { state: GameState; isCorrect: boolean; wrongKeys: string[]; correctKeys: string[] } {
  const word = getWordById(puzzle, wordId);
  if (!word) return { state, isCorrect: false, wrongKeys: [], correctKeys: [] };

  const letters = splitAzLetters(word.answer);
  const wrongKeys: string[] = [];
  const correctKeys: string[] = [];

  for (let i = 0; i < word.cells.length; i++) {
    const pos = word.cells[i];
    const expected = letters[i];
    if (!pos || !expected) continue;
    const k = cellKey(pos.row, pos.col);
    const actual = state.userLetters[k];
    if (!actual) continue;
    if (toAzUpper(actual) === expected) {
      correctKeys.push(k);
    } else {
      wrongKeys.push(k);
    }
  }

  const isCorrect =
    wrongKeys.length === 0 && correctKeys.length === word.cells.length;

  const verifiedSet = new Set(state.verifiedCells);
  const wrongSet = new Set(state.wrongCells);

  for (const k of correctKeys) {
    verifiedSet.add(k);
    wrongSet.delete(k);
  }
  for (const k of wrongKeys) {
    wrongSet.add(k);
    verifiedSet.delete(k);
  }

  return {
    state: {
      ...state,
      verifiedCells: Array.from(verifiedSet),
      wrongCells: Array.from(wrongSet),
      mistakes: state.mistakes + wrongKeys.length,
      updatedAt: new Date().toISOString(),
    },
    isCorrect,
    wrongKeys,
    correctKeys,
  };
}

/**
 * Check the entire puzzle (every filled answer cell).
 */
export function checkPuzzle(
  puzzle: CrosswordPuzzle,
  state: GameState
): { state: GameState; isSolved: boolean; wrongKeys: string[]; correctKeys: string[] } {
  const grid = createGrid(puzzle);
  const wrongKeys: string[] = [];
  const correctKeys: string[] = [];
  let totalAnswerCells = 0;

  for (const row of grid) {
    for (const cell of row) {
      if (cell.kind !== "answer" || !cell.solution) continue;
      totalAnswerCells++;
      const actual = state.userLetters[cell.key];
      if (!actual) continue;
      if (toAzUpper(actual) === cell.solution) {
        correctKeys.push(cell.key);
      } else {
        wrongKeys.push(cell.key);
      }
    }
  }

  const isSolved =
    totalAnswerCells > 0 &&
    wrongKeys.length === 0 &&
    correctKeys.length === totalAnswerCells;

  return {
    state: {
      ...state,
      verifiedCells: correctKeys,
      wrongCells: wrongKeys,
      mistakes: state.mistakes + wrongKeys.length,
      updatedAt: new Date().toISOString(),
    },
    isSolved,
    wrongKeys,
    correctKeys,
  };
}

/**
 * Reveal a single letter (selected cell or first unrevealed/incorrect cell of selected word).
 */
export function revealLetter(
  puzzle: CrosswordPuzzle,
  state: GameState
): { state: GameState; revealedKey: string | null } {
  const grid = createGrid(puzzle);
  const candidates: Position[] = [];

  if (state.selectedCell) candidates.push(state.selectedCell);
  const word = getWordById(puzzle, state.selectedWordId);
  if (word) {
    for (const c of word.cells) candidates.push(c);
  }

  for (const pos of candidates) {
    const cell = getCell(grid, pos);
    if (!cell || cell.kind !== "answer" || !cell.solution) continue;
    const isAlreadyRevealed = state.revealedCells.includes(cell.key);
    const isAlreadyCorrect = state.userLetters[cell.key] === cell.solution;
    if (isAlreadyRevealed || isAlreadyCorrect) continue;

    return {
      revealedKey: cell.key,
      state: {
        ...state,
        userLetters: { ...state.userLetters, [cell.key]: cell.solution },
        revealedCells: [...state.revealedCells, cell.key],
        verifiedCells: Array.from(new Set([...state.verifiedCells, cell.key])),
        wrongCells: state.wrongCells.filter((k) => k !== cell.key),
        hintsUsed: state.hintsUsed + 1,
        updatedAt: new Date().toISOString(),
      },
    };
  }

  return { state, revealedKey: null };
}

/**
 * Reveal the entire currently selected word.
 */
export function revealWord(
  puzzle: CrosswordPuzzle,
  state: GameState
): { state: GameState; revealedCount: number } {
  const word = getWordById(puzzle, state.selectedWordId);
  if (!word) return { state, revealedCount: 0 };

  const letters = splitAzLetters(word.answer);
  const nextLetters = { ...state.userLetters };
  const revealedSet = new Set(state.revealedCells);
  const verifiedSet = new Set(state.verifiedCells);
  const wrongSet = new Set(state.wrongCells);
  let revealedCount = 0;

  for (let i = 0; i < word.cells.length; i++) {
    const pos = word.cells[i];
    const expected = letters[i];
    if (!pos || !expected) continue;
    const k = cellKey(pos.row, pos.col);
    if (!revealedSet.has(k) && nextLetters[k] !== expected) {
      revealedCount++;
    }
    nextLetters[k] = expected;
    revealedSet.add(k);
    verifiedSet.add(k);
    wrongSet.delete(k);
  }

  if (revealedCount === 0) return { state, revealedCount: 0 };

  return {
    revealedCount,
    state: {
      ...state,
      userLetters: nextLetters,
      revealedCells: Array.from(revealedSet),
      verifiedCells: Array.from(verifiedSet),
      wrongCells: Array.from(wrongSet),
      hintsUsed: state.hintsUsed + 1,
      updatedAt: new Date().toISOString(),
    },
  };
}

/**
 * Calculate unique-cell progress (intersections counted ONCE).
 * Distinguishes filling the grid from solving it correctly.
 */
export function calculateProgress(
  puzzle: CrosswordPuzzle,
  state: GameState
): ProgressStats {
  const uniqueCells = new Map<string, string>();
  for (const word of puzzle.words) {
    const letters = splitAzLetters(word.answer);
    for (let i = 0; i < word.cells.length; i++) {
      const pos = word.cells[i];
      const ch = letters[i];
      if (!pos || !ch) continue;
      uniqueCells.set(cellKey(pos.row, pos.col), ch);
    }
  }

  const totalUniqueCells = uniqueCells.size;
  let filledCells = 0;
  let correctCells = 0;

  uniqueCells.forEach((expected, key) => {
    const actual = state.userLetters[key];
    if (actual) {
      filledCells++;
      if (toAzUpper(actual) === expected) {
        correctCells++;
      }
    }
  });

  const completedWordIds: string[] = [];
  for (const word of puzzle.words) {
    const letters = splitAzLetters(word.answer);
    const allMatch = word.cells.every((pos, i) => {
      const expected = letters[i];
      return expected !== undefined && toAzUpper(state.userLetters[cellKey(pos.row, pos.col)] ?? "") === expected;
    });
    if (allMatch) {
      completedWordIds.push(word.id);
    }
  }

  const fillPercent =
    totalUniqueCells > 0 ? Math.round((filledCells / totalUniqueCells) * 100) : 0;
  const solvePercent =
    totalUniqueCells > 0 ? Math.round((correctCells / totalUniqueCells) * 100) : 0;

  return {
    totalUniqueCells,
    filledCells,
    correctCells,
    fillPercent,
    solvePercent,
    isAllFilled: totalUniqueCells > 0 && filledCells === totalUniqueCells,
    isSolved: totalUniqueCells > 0 && correctCells === totalUniqueCells,
    completedWordIds,
  };
}

export function serializeGame(state: GameState): string {
  return JSON.stringify(state);
}

export function restoreGame(raw: string, puzzle: CrosswordPuzzle): GameState | null {
  try {
    const parsed = JSON.parse(raw) as Partial<GameState>;
    if (!parsed || parsed.puzzleId !== puzzle.id) return null;
    const base = createInitialGameState(puzzle, parsed.mode ?? "classic", parsed.timeLimitSeconds);
    return {
      ...base,
      ...parsed,
      userLetters: parsed.userLetters ?? {},
      revealedCells: Array.isArray(parsed.revealedCells) ? parsed.revealedCells : [],
      verifiedCells: Array.isArray(parsed.verifiedCells) ? parsed.verifiedCells : [],
      wrongCells: Array.isArray(parsed.wrongCells) ? parsed.wrongCells : [],
      scoredWordIds: Array.isArray(parsed.scoredWordIds) ? parsed.scoredWordIds : [],
      extraHintWordIds: Array.isArray(parsed.extraHintWordIds) ? parsed.extraHintWordIds : [],
      elapsedSeconds: typeof parsed.elapsedSeconds === "number" ? parsed.elapsedSeconds : 0,
      mistakes: typeof parsed.mistakes === "number" ? parsed.mistakes : 0,
      hintsUsed: typeof parsed.hintsUsed === "number" ? parsed.hintsUsed : 0,
      score: typeof parsed.score === "number" ? parsed.score : 0,
      isCompleted: Boolean(parsed.isCompleted),
    };
  } catch {
    return null;
  }
}
