import { describe, expect, it } from "vitest";
import type { CrosswordPuzzle } from "@/types/crossword";
import {
  ALL_ARROW_TYPES,
  computeStartFromClue,
  computeWordCells,
  parseArrowType,
} from "@/lib/crossword/directions";
import {
  calculateProgress,
  cellKey,
  createGrid,
  createInitialGameState,
  deleteLetter,
  enterLetter,
  restoreGame,
  revealLetter,
  selectCell,
  selectWord,
  serializeGame,
} from "@/lib/crossword/engine";

const MINI_PUZZLE: CrosswordPuzzle = {
  id: "mini_test",
  version: 1,
  title: "Test Mini",
  rows: 5,
  columns: 5,
  difficulty: "beginner",
  blockedCells: [],
  words: [
    {
      id: "w1",
      clueId: "c1",
      clue: "Azərbaycanın paytaxtı",
      shortClue: "Paytaxt",
      answer: "BAKI",
      cluePosition: { row: 0, col: 1 },
      startPosition: { row: 1, col: 1 },
      direction: "RIGHT",
      arrowType: "DOWN_RIGHT",
      clueSlot: 0,
      cells: computeWordCells({ row: 1, col: 1 }, "RIGHT", 4),
      difficulty: 1,
      categoryId: "az_cografiya",
    },
    {
      id: "w2",
      clueId: "c2",
      clue: "Dəmirçi aləti",
      shortClue: "Çay",
      answer: "BABA",
      cluePosition: { row: 1, col: 0 },
      startPosition: { row: 1, col: 1 },
      direction: "DOWN",
      arrowType: "RIGHT_DOWN",
      clueSlot: 0,
      cells: computeWordCells({ row: 1, col: 1 }, "DOWN", 4),
      difficulty: 1,
      categoryId: "qarisiq",
    },
  ],
};

describe("Directions & bent arrows", () => {
  it("supports all 12 straight and bent arrow types", () => {
    expect(ALL_ARROW_TYPES).toHaveLength(12);
    for (const arrow of ALL_ARROW_TYPES) {
      const parsed = parseArrowType(arrow);
      const start = computeStartFromClue({ row: 2, col: 2 }, arrow);
      expect(Math.abs(start.row - 2) + Math.abs(start.col - 2)).toBe(1);
      expect(["RIGHT", "LEFT", "DOWN", "UP"]).toContain(parsed.answerDirection);
    }
    expect(computeStartFromClue({ row: 2, col: 3 }, "DOWN_RIGHT")).toEqual({ row: 3, col: 3 });
    expect(parseArrowType("DOWN_RIGHT").answerDirection).toBe("RIGHT");
    expect(parseArrowType("RIGHT_DOWN").answerDirection).toBe("DOWN");
  });
});

describe("Crossword engine", () => {
  it("handles double clue cells properly", () => {
    const doublePuzzle: CrosswordPuzzle = {
      ...MINI_PUZZLE,
      words: [
        { ...MINI_PUZZLE.words[0]!, cluePosition: { row: 0, col: 1 }, clueSlot: 0, arrowType: "DOWN_RIGHT" },
        { ...MINI_PUZZLE.words[1]!, cluePosition: { row: 0, col: 1 }, clueSlot: 1, arrowType: "DOWN", startPosition: { row: 1, col: 1 } },
      ],
    };
    const grid = createGrid(doublePuzzle);
    expect(grid[0]?.[1]?.kind).toBe("double_clue");
    expect(grid[0]?.[1]?.clues).toHaveLength(2);
  });

  it("toggles direction when tapping an intersection cell twice", () => {
    let state = createInitialGameState(MINI_PUZZLE);
    expect(state.selectedWordId).toBe("w1");
    state = selectCell(MINI_PUZZLE, state, { row: 1, col: 1 });
    expect(state.selectedWordId).toBe("w2");
    state = selectCell(MINI_PUZZLE, state, { row: 1, col: 1 });
    expect(state.selectedWordId).toBe("w1");
  });

  it("enters Azerbaijani letters, deletes cleanly, and preserves revealed cells", () => {
    let state = createInitialGameState(MINI_PUZZLE);
    state = selectWord(MINI_PUZZLE, state, "w1");
    state = enterLetter(MINI_PUZZLE, state, "b");
    expect(state.userLetters[cellKey(1, 1)]).toBe("B");
    expect(state.selectedCell).toEqual({ row: 1, col: 2 });

    // Backspace when current cell is empty moves back and clears previous cell
    state = deleteLetter(MINI_PUZZLE, state);
    expect(state.userLetters[cellKey(1, 1)]).toBeUndefined();

    // Reveal locks the cell
    const rev = revealLetter(MINI_PUZZLE, selectCell(MINI_PUZZLE, state, { row: 1, col: 1 }));
    expect(rev.revealedKey).toBe(cellKey(1, 1));
    const afterDel = deleteLetter(MINI_PUZZLE, rev.state);
    expect(afterDel.userLetters[cellKey(1, 1)]).toBe("B");
  });

  it("counts unique cells in progress and distinguishes filled from solved", () => {
    const state = createInitialGameState(MINI_PUZZLE);
    // Enter wrong letters across w1 and w2
    state.userLetters = {
      [cellKey(1, 1)]: "X",
      [cellKey(1, 2)]: "X",
      [cellKey(1, 3)]: "X",
      [cellKey(1, 4)]: "X",
      [cellKey(2, 1)]: "X",
      [cellKey(3, 1)]: "X",
      [cellKey(4, 1)]: "X",
    };
    const pWrong = calculateProgress(MINI_PUZZLE, state);
    expect(pWrong.totalUniqueCells).toBe(7); // 4 + 4 - 1 intersection
    expect(pWrong.isAllFilled).toBe(true);
    expect(pWrong.isSolved).toBe(false);

    // Fix all letters
    state.userLetters = {
      [cellKey(1, 1)]: "B",
      [cellKey(1, 2)]: "A",
      [cellKey(1, 3)]: "K",
      [cellKey(1, 4)]: "I",
      [cellKey(2, 1)]: "A",
      [cellKey(3, 1)]: "B",
      [cellKey(4, 1)]: "A",
    };
    const pSolved = calculateProgress(MINI_PUZZLE, state);
    expect(pSolved.isSolved).toBe(true);
    expect(pSolved.solvePercent).toBe(100);
  });

  it("serializes and restores game state cleanly", () => {
    let state = createInitialGameState(MINI_PUZZLE);
    state = enterLetter(MINI_PUZZLE, state, "B");
    state.elapsedSeconds = 42;
    const restored = restoreGame(serializeGame(state), MINI_PUZZLE);
    expect(restored).not.toBeNull();
    expect(restored?.elapsedSeconds).toBe(42);
    expect(restored?.userLetters[cellKey(1, 1)]).toBe("B");
  });
});
