import { describe, expect, it } from "vitest";
import type { CrosswordPuzzle } from "@/types/crossword";
import { validatePuzzle } from "@/lib/crossword/validator";
import { computeWordCells } from "@/lib/crossword/directions";
import { generateCrossword } from "@/lib/crossword/generator/solver";
import { QUESTIONS } from "@/data/questions";

describe("Validator & Generator", () => {
  it("rejects mismatched intersections and invalid arrow paths", () => {
    const broken: CrosswordPuzzle = {
      id: "broken",
      version: 1,
      title: "Broken",
      rows: 5,
      columns: 5,
      difficulty: "beginner",
      blockedCells: [],
      words: [
        {
          id: "w1",
          clueId: "c1",
          clue: "Test 1",
          shortClue: "T1",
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
          clue: "Test 2",
          shortClue: "T2",
          answer: "ALMA", // intersection at (1,1) is B vs A -> mismatch!
          cluePosition: { row: 1, col: 0 },
          startPosition: { row: 1, col: 1 },
          direction: "DOWN",
          arrowType: "DOWN", // arrow mismatch too!
          clueSlot: 0,
          cells: computeWordCells({ row: 1, col: 1 }, "DOWN", 4),
          difficulty: 1,
          categoryId: "bitkiler",
        },
      ],
    };
    const res = validatePuzzle(broken);
    expect(res.isValid).toBe(false);
    expect(res.errors.some((e) => e.type === "INTERSECTION_MISMATCH")).toBe(true);
    expect(res.errors.some((e) => e.type === "ARROW_MISMATCH")).toBe(true);
  });

  it("generates deterministic, strictly valid puzzles for the same seed", () => {
    const a = generateCrossword({
      difficulty: "beginner",
      seed: 12345,
      questions: QUESTIONS,
    });
    const b = generateCrossword({
      difficulty: "beginner",
      seed: 12345,
      questions: QUESTIONS,
    });
    expect(a.success).toBe(true);
    expect(b.success).toBe(true);
    expect(a.puzzle?.words.map((w) => w.answer)).toEqual(
      b.puzzle?.words.map((w) => w.answer)
    );
    expect(validatePuzzle(a.puzzle!).isValid).toBe(true);
  });
});
