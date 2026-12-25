import type {
  CrosswordPuzzle,
  ValidationIssue,
  ValidationResult,
} from "@/types/crossword";
import { DIFFICULTY_ORDER } from "@/types/crossword";
import { isValidAzWord, normalizeAnswer, splitAzLetters } from "@/lib/localization/azerbaijani";
import {
  computeStartFromClue,
  computeWordCells,
  getAnswerDirectionFromArrow,
  isHorizontalDirection,
} from "@/lib/crossword/directions";
import { cellKey } from "@/lib/crossword/engine";

const MAX_GRID_SIZE = 25;
const MAX_SHORT_CLUE_CHARS = 24;

export function validatePuzzle(puzzle: CrosswordPuzzle): ValidationResult {
  const errors: ValidationIssue[] = [];
  const warnings: ValidationIssue[] = [];

  // 1. Dimensions check
  if (
    !Number.isInteger(puzzle.rows) ||
    !Number.isInteger(puzzle.columns) ||
    puzzle.rows < 3 ||
    puzzle.columns < 3 ||
    puzzle.rows > MAX_GRID_SIZE ||
    puzzle.columns > MAX_GRID_SIZE
  ) {
    errors.push({
      type: "INVALID_DIMENSIONS",
      message: `Yanlış ölçü: ${puzzle.rows}×${puzzle.columns}. İcazə verilən: 3–${MAX_GRID_SIZE}.`,
      severity: "error",
    });
    return { isValid: false, errors, warnings };
  }

  // 2. Difficulty check
  if (!DIFFICULTY_ORDER.includes(puzzle.difficulty)) {
    errors.push({
      type: "INVALID_DIFFICULTY",
      message: `Yanlış çətinlik səviyyəsi: ${String(puzzle.difficulty)}`,
      severity: "error",
    });
  }

  // 3. Non-empty words
  if (!Array.isArray(puzzle.words) || puzzle.words.length === 0) {
    errors.push({
      type: "EMPTY_WORDS",
      message: "Krossvordda heç bir söz yoxdur.",
      severity: "error",
    });
    return { isValid: false, errors, warnings };
  }

  const inBounds = (r: number, c: number) =>
    r >= 0 && r < puzzle.rows && c >= 0 && c < puzzle.columns;

  const blockedSet = new Set(puzzle.blockedCells.map((p) => cellKey(p.row, p.col)));
  const seenWordIds = new Set<string>();
  const seenAnswers = new Map<string, string>();
  const clueSlotsByCell = new Map<string, Set<number>>();
  const answerLetters = new Map<string, string>();
  const hOccupied = new Map<string, string>();
  const vOccupied = new Map<string, string>();
  const cellToWords = new Map<string, string[]>();

  for (const word of puzzle.words) {
    // Duplicate word ID
    if (seenWordIds.has(word.id)) {
      errors.push({
        type: "DUPLICATE_WORD_ID",
        message: `Təkrarlanan söz ID: ${word.id}`,
        wordId: word.id,
        severity: "error",
      });
    }
    seenWordIds.add(word.id);

    // Clue text checks
    if (!word.clue?.trim() || !word.shortClue?.trim()) {
      errors.push({
        type: "MISSING_CLUE",
        message: `Söz üçün sual mətni çatışmır: ${word.id}`,
        wordId: word.id,
        severity: "error",
      });
    } else if (word.shortClue.trim().length > MAX_SHORT_CLUE_CHARS) {
      warnings.push({
        type: "CLUE_TOO_LONG",
        message: `Qısa sual çox uzundur (${word.shortClue.length} simvol): "${word.shortClue}"`,
        wordId: word.id,
        position: word.cluePosition,
        severity: "warning",
        suggestion: "Xana daxilində rahat oxunması üçün 24 simvoldan qısa yazın.",
      });
    }

    // Answer checks
    const norm = normalizeAnswer(word.answer);
    if (!word.answer || norm.length === 0) {
      errors.push({
        type: "EMPTY_ANSWER",
        message: `Boş cavab: ${word.id}`,
        wordId: word.id,
        severity: "error",
      });
      continue;
    }

    if (!isValidAzWord(word.answer)) {
      errors.push({
        type: "INVALID_CHAR",
        message: `Cavabda dəstəklənməyən simvol var: "${word.answer}"`,
        wordId: word.id,
        severity: "error",
      });
    }

    const prevAnswerWordId = seenAnswers.get(norm);
    if (prevAnswerWordId) {
      errors.push({
        type: "DUPLICATE_ANSWER",
        message: `Təkrarlanan cavab "${norm}" (${prevAnswerWordId} və ${word.id}).`,
        wordId: word.id,
        severity: "error",
      });
    } else {
      seenAnswers.set(norm, word.id);
    }

    // Length & cells path check
    const letters = splitAzLetters(word.answer);
    if (word.cells.length !== letters.length) {
      errors.push({
        type: "LENGTH_MISMATCH",
        message: `Söz uzunluğu uyğunsuzluğu (${word.id}): ${word.cells.length} xana, ${letters.length} hərf.`,
        wordId: word.id,
        severity: "error",
      });
      continue;
    }

    const expectedCells = computeWordCells(
      word.startPosition,
      word.direction,
      letters.length
    );
    const pathMatches = expectedCells.every(
      (ec, i) => word.cells[i]?.row === ec.row && word.cells[i]?.col === ec.col
    );
    if (!pathMatches) {
      errors.push({
        type: "CELL_PATH_MISMATCH",
        message: `Sözün xanaları startPosition və direction ilə uyğun gəlmir: ${word.id}`,
        wordId: word.id,
        position: word.startPosition,
        severity: "error",
      });
    }

    // Clue cell bounds and slots
    if (!inBounds(word.cluePosition.row, word.cluePosition.col)) {
      errors.push({
        type: "OUT_OF_BOUNDS",
        message: `Sual xanası hüdudlardan kənardadır: ${word.id}`,
        wordId: word.id,
        position: word.cluePosition,
        severity: "error",
      });
    } else {
      const ck = cellKey(word.cluePosition.row, word.cluePosition.col);
      if (blockedSet.has(ck)) {
        errors.push({
          type: "CLUE_OVERLAP",
          message: `Sual xanası bloklanmış xananın üzərindədir: ${word.id}`,
          wordId: word.id,
          position: word.cluePosition,
          severity: "error",
        });
      }
      const slots = clueSlotsByCell.get(ck) ?? new Set<number>();
      if (word.clueSlot !== 0 && word.clueSlot !== 1) {
        errors.push({
          type: "CLUE_SLOT_INVALID",
          message: `Yanlış clueSlot (${word.clueSlot}): yalnız 0 və ya 1 olmalıdır.`,
          wordId: word.id,
          position: word.cluePosition,
          severity: "error",
        });
      } else if (slots.has(word.clueSlot)) {
        errors.push({
          type: "CLUE_SLOT_INVALID",
          message: `Eyni sual xanasında (${ck}) slot ${word.clueSlot} artıq istifadə olunub.`,
          wordId: word.id,
          position: word.cluePosition,
          severity: "error",
        });
      }
      slots.add(word.clueSlot);
      clueSlotsByCell.set(ck, slots);
    }

    // Arrow consistency check
    const expectedStart = computeStartFromClue(word.cluePosition, word.arrowType);
    const expectedDir = getAnswerDirectionFromArrow(word.arrowType);
    if (
      expectedStart.row !== word.startPosition.row ||
      expectedStart.col !== word.startPosition.col ||
      expectedDir !== word.direction
    ) {
      errors.push({
        type: "ARROW_MISMATCH",
        message: `Ox növü (${word.arrowType}) sualdan başlanğıc xanaya və istiqamətə uyğun deyil (${word.id}).`,
        wordId: word.id,
        position: word.cluePosition,
        severity: "error",
      });
    }

    // Answer cell bounds, intersections, and axis overlap
    const isH = isHorizontalDirection(word.direction);
    for (let i = 0; i < word.cells.length; i++) {
      const pos = word.cells[i];
      const ch = letters[i];
      if (!pos || !ch) continue;
      if (!inBounds(pos.row, pos.col)) {
        errors.push({
          type: "OUT_OF_BOUNDS",
          message: `Cavab xanası hüdudlardan kənardadır: ${word.id}`,
          wordId: word.id,
          position: pos,
          severity: "error",
        });
        continue;
      }

      const ak = cellKey(pos.row, pos.col);
      if (blockedSet.has(ak)) {
        errors.push({
          type: "CLUE_OVERLAP",
          message: `Cavab xanası bloklanmış xananın üzərindədir: ${word.id}`,
          wordId: word.id,
          position: pos,
          severity: "error",
        });
      }

      const axisMap = isH ? hOccupied : vOccupied;
      const existingOnAxis = axisMap.get(ak);
      if (existingOnAxis) {
        errors.push({
          type: "SAME_AXIS_OVERLAP",
          message: `Eyni oxda kəsişən sözlər (${existingOnAxis} və ${word.id}) xana ${ak}.`,
          wordId: word.id,
          position: pos,
          severity: "error",
        });
      } else {
        axisMap.set(ak, word.id);
      }

      const existingLetter = answerLetters.get(ak);
      if (existingLetter && existingLetter !== ch) {
        errors.push({
          type: "INTERSECTION_MISMATCH",
          message: `Kəsişmə hərf uyğunsuzluğu (${ak}): "${existingLetter}" != "${ch}" (${word.id}).`,
          wordId: word.id,
          position: pos,
          severity: "error",
        });
      } else {
        answerLetters.set(ak, ch);
      }

      const owners = cellToWords.get(ak) ?? [];
      owners.push(word.id);
      cellToWords.set(ak, owners);
    }
  }

  // Clue vs answer overlap check
  for (const ck of clueSlotsByCell.keys()) {
    if (answerLetters.has(ck)) {
      errors.push({
        type: "CLUE_OVERLAP",
        message: `Sual xanası və cavab xanası üst-üstə düşür: ${ck}`,
        severity: "error",
      });
    }
  }

  // Unintended contiguous answer runs of length >= 2 along horizontal or vertical axis
  // (every consecutive pair of answer cells on the same axis must share at least one word along that axis)
  for (let r = 0; r < puzzle.rows; r++) {
    for (let c = 0; c < puzzle.columns; c++) {
      const k1 = cellKey(r, c);
      if (!answerLetters.has(k1)) continue;

      // Check right neighbor
      if (c + 1 < puzzle.columns) {
        const k2 = cellKey(r, c + 1);
        if (answerLetters.has(k2)) {
          const w1 = hOccupied.get(k1);
          const w2 = hOccupied.get(k2);
          if (!w1 || !w2 || w1 !== w2) {
            errors.push({
              type: "UNINTENDED_RUN",
              message: `Təsadüfi üfüqi ardıcıllıq aşkarlandı: (${r},${c})–(${r},${c + 1}).`,
              position: { row: r, col: c },
              severity: "error",
            });
          }
        }
      }

      // Check bottom neighbor
      if (r + 1 < puzzle.rows) {
        const k2 = cellKey(r + 1, c);
        if (answerLetters.has(k2)) {
          const w1 = vOccupied.get(k1);
          const w2 = vOccupied.get(k2);
          if (!w1 || !w2 || w1 !== w2) {
            errors.push({
              type: "UNINTENDED_RUN",
              message: `Təsadüfi şaquli ardıcıllıq aşkarlandı: (${r},${c})–(${r + 1},${c}).`,
              position: { row: r, col: c },
              severity: "error",
            });
          }
        }
      }
    }
  }

  // Word graph connectivity check (BFS over shared cells)
  if (puzzle.words.length > 1) {
    const adjacency = new Map<string, Set<string>>();
    for (const word of puzzle.words) adjacency.set(word.id, new Set());
    for (const owners of cellToWords.values()) {
      for (let i = 0; i < owners.length; i++) {
        for (let j = i + 1; j < owners.length; j++) {
          const a = owners[i];
          const b = owners[j];
          if (!a || !b) continue;
          adjacency.get(a)?.add(b);
          adjacency.get(b)?.add(a);
        }
      }
    }

    const startId = puzzle.words[0]?.id;
    const visited = new Set<string>();
    const queue = startId ? [startId] : [];
    while (queue.length > 0) {
      const curr = queue.shift()!;
      if (visited.has(curr)) continue;
      visited.add(curr);
      for (const nxt of adjacency.get(curr) ?? []) {
        if (!visited.has(nxt)) queue.push(nxt);
      }
    }

    if (visited.size !== puzzle.words.length) {
      const disconnected = puzzle.words
        .filter((w) => !visited.has(w.id))
        .map((w) => w.id)
        .join(", ");
      errors.push({
        type: "DISCONNECTED_PUZZLE",
        message: `Bütün sözlər əlaqəli deyil. Ayrı qalan sözlər: ${disconnected}`,
        severity: "error",
      });
    }
  }

  return {
    isValid: errors.length === 0,
    errors,
    warnings,
  };
}
