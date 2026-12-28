import type { ArrowType, DifficultyId, Direction, Position } from "@/types/crossword";
import { computeStartFromClue, computeWordCells, getAnswerDirectionFromArrow } from "@/lib/crossword/directions";
import { cellKey } from "@/lib/crossword/engine";

export interface TemplateSlot {
  id: string;
  cluePosition: Position;
  arrowType: ArrowType;
  clueSlot: number; // 0 or 1
  length: number;
}

export interface PuzzleTemplate {
  id: string;
  name: string;
  difficulty: DifficultyId;
  rows: number;
  columns: number;
  slots: TemplateSlot[];
  blockedCells?: Position[];
}

export interface ResolvedSlot {
  id: string;
  cluePosition: Position;
  startPosition: Position;
  direction: Direction;
  arrowType: ArrowType;
  clueSlot: number;
  length: number;
  cells: Position[];
}

export function resolveTemplateSlots(template: PuzzleTemplate): ResolvedSlot[] {
  return template.slots.map((s) => {
    const startPosition = computeStartFromClue(s.cluePosition, s.arrowType);
    const direction = getAnswerDirectionFromArrow(s.arrowType);
    const cells = computeWordCells(startPosition, direction, s.length);
    return {
      id: s.id,
      cluePosition: s.cluePosition,
      startPosition,
      direction,
      arrowType: s.arrowType,
      clueSlot: s.clueSlot,
      length: s.length,
      cells,
    };
  });
}

/**
 * Builds an authentic Scandinavian crossword (arrowword) template from
 * interlocking 3-7 letter horizontal and vertical word segments separated by
 * gray clue cells (supports straight arrows, bent arrows, and double clue cells).
 */
function buildScanwordTemplate(params: {
  id: string;
  name: string;
  difficulty: DifficultyId;
  rows: number;
  columns: number;
  hWords: Array<{ r: number; c1: number; c2: number; preferBent?: boolean }>;
  vWords: Array<{ c: number; r1: number; r2: number; preferBent?: boolean }>;
}): PuzzleTemplate {
  const occupiedAnswer = new Set<string>();
  const rawSlots: Array<{
    id: string;
    direction: "RIGHT" | "DOWN";
    start: Position;
    length: number;
    preferBent?: boolean;
  }> = [];

  params.hWords.forEach((hw, idx) => {
    const len = hw.c2 - hw.c1 + 1;
    if (len < 3) return;
    rawSlots.push({
      id: `h${idx + 1}`,
      direction: "RIGHT",
      start: { row: hw.r, col: hw.c1 },
      length: len,
      preferBent: hw.preferBent,
    });
    for (let c = hw.c1; c <= hw.c2; c++) {
      occupiedAnswer.add(cellKey(hw.r, c));
    }
  });

  params.vWords.forEach((vw, idx) => {
    const len = vw.r2 - vw.r1 + 1;
    if (len < 3) return;
    rawSlots.push({
      id: `v${idx + 1}`,
      direction: "DOWN",
      start: { row: vw.r1, col: vw.c },
      length: len,
      preferBent: vw.preferBent,
    });
    for (let r = vw.r1; r <= vw.r2; r++) {
      occupiedAnswer.add(cellKey(r, vw.c));
    }
  });

  const clueSlots = new Map<string, number>();
  const slots: TemplateSlot[] = [];

  const canUseClue = (r: number, c: number) => {
    if (r < 0 || c < 0 || r >= params.rows || c >= params.columns) return false;
    const k = cellKey(r, c);
    if (occupiedAnswer.has(k)) return false;
    return (clueSlots.get(k) ?? 0) < 2;
  };

  const assignClue = (r: number, c: number): number => {
    const k = cellKey(r, c);
    const slot = clueSlots.get(k) ?? 0;
    clueSlots.set(k, slot + 1);
    return slot;
  };

  for (const rs of rawSlots) {
    const candidates: Array<{ r: number; c: number; arrow: ArrowType }> =
      rs.direction === "RIGHT"
        ? rs.preferBent
          ? [
              { r: rs.start.row - 1, c: rs.start.col, arrow: "DOWN_RIGHT" },
              { r: rs.start.row, c: rs.start.col - 1, arrow: "RIGHT" },
              { r: rs.start.row + 1, c: rs.start.col, arrow: "UP_RIGHT" },
            ]
          : [
              { r: rs.start.row, c: rs.start.col - 1, arrow: "RIGHT" },
              { r: rs.start.row - 1, c: rs.start.col, arrow: "DOWN_RIGHT" },
              { r: rs.start.row + 1, c: rs.start.col, arrow: "UP_RIGHT" },
            ]
        : rs.preferBent
          ? [
              { r: rs.start.row, c: rs.start.col - 1, arrow: "RIGHT_DOWN" },
              { r: rs.start.row - 1, c: rs.start.col, arrow: "DOWN" },
              { r: rs.start.row, c: rs.start.col + 1, arrow: "LEFT_DOWN" },
            ]
          : [
              { r: rs.start.row - 1, c: rs.start.col, arrow: "DOWN" },
              { r: rs.start.row, c: rs.start.col - 1, arrow: "RIGHT_DOWN" },
              { r: rs.start.row, c: rs.start.col + 1, arrow: "LEFT_DOWN" },
            ];

    const available = candidates.filter((cand) => canUseClue(cand.r, cand.c));
    let chosen = available[0];
    if (!rs.preferBent && available.length > 1) {
      available.sort(
        (a, b) =>
          (clueSlots.get(cellKey(a.r, a.c)) ?? 0) -
          (clueSlots.get(cellKey(b.r, b.c)) ?? 0)
      );
      chosen = available[0];
    }

    if (chosen) {
      slots.push({
        id: rs.id,
        cluePosition: { row: chosen.r, col: chosen.c },
        arrowType: chosen.arrow,
        clueSlot: assignClue(chosen.r, chosen.c),
        length: rs.length,
      });
    }
  }

  const usedCells = new Set<string>([...occupiedAnswer, ...clueSlots.keys()]);
  const blockedCells: Position[] = [];
  for (let r = 0; r < params.rows; r++) {
    for (let c = 0; c < params.columns; c++) {
      if (!usedCells.has(cellKey(r, c))) {
        blockedCells.push({ row: r, col: c });
      }
    }
  }

  return {
    id: params.id,
    name: params.name,
    difficulty: params.difficulty,
    rows: params.rows,
    columns: params.columns,
    slots,
    blockedCells,
  };
}

export const PUZZLE_TEMPLATES: PuzzleTemplate[] = [
  // === 7x7 Başlanğıc (6 words, 3-6 letters, bent arrows + double clue cells) ===
  buildScanwordTemplate({
    id: "tpl_7x7_a",
    name: "Başlanğıc 7×7 — Klassik",
    difficulty: "beginner",
    rows: 7,
    columns: 7,
    hWords: [
      { r: 1, c1: 1, c2: 6, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 1, c2: 6 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 6, preferBent: true },
      { c: 3, r1: 1, r2: 5 },
      { c: 5, r1: 1, r2: 6 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_7x7_b",
    name: "Başlanğıc 7×7 — Qısa",
    difficulty: "beginner",
    rows: 7,
    columns: 7,
    hWords: [
      { r: 1, c1: 1, c2: 4 },
      { r: 3, c1: 1, c2: 6, preferBent: true },
      { r: 5, c1: 2, c2: 6 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 6 },
      { c: 5, r1: 2, r2: 6 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_7x7_c",
    name: "Başlanğıc 7×7 — Kəsişmə",
    difficulty: "beginner",
    rows: 7,
    columns: 7,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 1, c2: 5 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 5 },
      { c: 3, r1: 1, r2: 5, preferBent: true },
      { c: 5, r1: 1, r2: 5 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_7x7_d",
    name: "Başlanğıc 7×7 — Şəbəkə",
    difficulty: "beginner",
    rows: 7,
    columns: 7,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 2, c2: 6 },
      { r: 5, c1: 1, c2: 5, preferBent: true },
    ],
    vWords: [
      { c: 2, r1: 1, r2: 5 },
      { c: 4, r1: 1, r2: 5, preferBent: true },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_7x7_e",
    name: "Başlanğıc 7×7 — Pəncərə",
    difficulty: "beginner",
    rows: 7,
    columns: 7,
    hWords: [
      { r: 1, c1: 2, c2: 6, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 1, c2: 4 },
    ],
    vWords: [
      { c: 1, r1: 3, r2: 6 },
      { c: 3, r1: 1, r2: 5, preferBent: true },
      { c: 5, r1: 1, r2: 4 },
    ],
  }),

  // === 9x9 Asan (8 words, 3-6 letters, bent arrows + double clues) ===
  buildScanwordTemplate({
    id: "tpl_9x9_a",
    name: "Asan 9×9 — Dörd xətt",
    difficulty: "easy",
    rows: 9,
    columns: 9,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 3, c2: 8 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 7 },
      { c: 5, r1: 1, r2: 7 },
      { c: 7, r1: 4, r2: 8 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_9x9_b",
    name: "Asan 9×9 — Zəncir",
    difficulty: "easy",
    rows: 9,
    columns: 9,
    hWords: [
      { r: 1, c1: 1, c2: 5 },
      { r: 3, c1: 3, c2: 7, preferBent: true },
      { r: 5, c1: 1, c2: 5 },
      { r: 7, c1: 3, c2: 8 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 5, preferBent: true },
      { c: 3, r1: 1, r2: 7 },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 3, r2: 7 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_9x9_c",
    name: "Asan 9×9 — Çarpaz",
    difficulty: "easy",
    rows: 9,
    columns: 9,
    hWords: [
      { r: 1, c1: 2, c2: 6, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 7 },
      { r: 7, c1: 2, c2: 6, preferBent: true },
    ],
    vWords: [
      { c: 2, r1: 1, r2: 4 },
      { c: 4, r1: 1, r2: 7, preferBent: true },
      { c: 6, r1: 4, r2: 8 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_9x9_d",
    name: "Asan 9×9 — Pillə",
    difficulty: "easy",
    rows: 9,
    columns: 9,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 6 },
      { r: 5, c1: 2, c2: 7, preferBent: true },
      { r: 7, c1: 3, c2: 8 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4 },
      { c: 3, r1: 1, r2: 5, preferBent: true },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 8, preferBent: true },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_9x9_e",
    name: "Asan 9×9 — Xəritə",
    difficulty: "easy",
    rows: 9,
    columns: 9,
    hWords: [
      { r: 1, c1: 2, c2: 6 },
      { r: 3, c1: 1, c2: 5, preferBent: true },
      { r: 5, c1: 2, c2: 7 },
      { r: 7, c1: 3, c2: 7, preferBent: true },
    ],
    vWords: [
      { c: 2, r1: 1, r2: 5, preferBent: true },
      { c: 4, r1: 1, r2: 5 },
      { c: 6, r1: 4, r2: 8, preferBent: true },
    ],
  }),

  // === 12x12 Orta (10-12 words, 3-6 letters) ===
  buildScanwordTemplate({
    id: "tpl_12x12_a",
    name: "Orta 12×12 — Pilləli",
    difficulty: "medium",
    rows: 12,
    columns: 12,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 7 },
      { r: 7, c1: 5, c2: 9, preferBent: true },
      { r: 9, c1: 7, c2: 11 },
      { r: 11, c1: 7, c2: 11 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 6 },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 11, preferBent: true },
      { c: 9, r1: 7, r2: 11 },
      { c: 11, r1: 8, r2: 11 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_12x12_b",
    name: "Orta 12×12 — Diaqonal",
    difficulty: "medium",
    rows: 12,
    columns: 12,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 3, c2: 7 },
      { r: 5, c1: 1, c2: 5 },
      { r: 5, c1: 7, c2: 11, preferBent: true },
      { r: 7, c1: 5, c2: 9 },
      { r: 9, c1: 7, c2: 11 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 5 },
      { c: 3, r1: 1, r2: 5, preferBent: true },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 9 },
      { c: 9, r1: 5, r2: 10, preferBent: true },
      { c: 11, r1: 5, r2: 9 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_12x12_c",
    name: "Orta 12×12 — Qala",
    difficulty: "medium",
    rows: 12,
    columns: 12,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 6 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 3, c2: 7 },
      { r: 9, c1: 5, c2: 10, preferBent: true },
      { r: 11, c1: 6, c2: 11 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4 },
      { c: 3, r1: 1, r2: 6, preferBent: true },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 6, r2: 11, preferBent: true },
      { c: 9, r1: 8, r2: 11 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_12x12_d",
    name: "Orta 12×12 — Xətt",
    difficulty: "medium",
    rows: 12,
    columns: 12,
    hWords: [
      { r: 1, c1: 2, c2: 6, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 5, c2: 10 },
      { r: 9, c1: 4, c2: 8, preferBent: true },
      { r: 11, c1: 6, c2: 11 },
    ],
    vWords: [
      { c: 2, r1: 1, r2: 5 },
      { c: 4, r1: 1, r2: 5, preferBent: true },
      { c: 6, r1: 4, r2: 9 },
      { c: 8, r1: 5, r2: 9, preferBent: true },
      { c: 10, r1: 7, r2: 11 },
    ],
  }),

  // === 15x15 Çətin (14 words, 4-5 letters, crisp stepped scanword) ===
  buildScanwordTemplate({
    id: "tpl_15x15_a",
    name: "Çətin 15×15 — Qəzet",
    difficulty: "hard",
    rows: 15,
    columns: 15,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 7 },
      { r: 7, c1: 5, c2: 9, preferBent: true },
      { r: 9, c1: 7, c2: 11 },
      { r: 11, c1: 9, c2: 13 },
      { r: 13, c1: 9, c2: 13, preferBent: true },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 6 },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 13 },
      { c: 11, r1: 9, r2: 14 },
      { c: 13, r1: 10, r2: 14, preferBent: true },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_15x15_b",
    name: "Çətin 15×15 — Dəniz",
    difficulty: "hard",
    rows: 15,
    columns: 15,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 6 },
      { r: 5, c1: 3, c2: 7, preferBent: true },
      { r: 7, c1: 4, c2: 9 },
      { r: 9, c1: 6, c2: 11, preferBent: true },
      { r: 11, c1: 8, c2: 13 },
      { r: 13, c1: 9, c2: 13, preferBent: true },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4 },
      { c: 3, r1: 1, r2: 6, preferBent: true },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 12 },
      { c: 11, r1: 9, r2: 14, preferBent: true },
      { c: 13, r1: 11, r2: 14 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_15x15_c",
    name: "Çətin 15×15 — Körpü",
    difficulty: "hard",
    rows: 15,
    columns: 15,
    hWords: [
      { r: 1, c1: 2, c2: 6, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 5, c2: 9 },
      { r: 9, c1: 7, c2: 12, preferBent: true },
      { r: 11, c1: 9, c2: 14 },
      { r: 13, c1: 10, c2: 14, preferBent: true },
    ],
    vWords: [
      { c: 2, r1: 1, r2: 5 },
      { c: 4, r1: 1, r2: 6, preferBent: true },
      { c: 6, r1: 4, r2: 9 },
      { c: 8, r1: 6, r2: 11, preferBent: true },
      { c: 10, r1: 8, r2: 13 },
      { c: 12, r1: 9, r2: 14, preferBent: true },
      { c: 14, r1: 11, r2: 14 },
    ],
  }),

  // === 17x17 Ekspert (16 words, 4-5 letters, crisp stepped scanword) ===
  buildScanwordTemplate({
    id: "tpl_17x17_a",
    name: "Ekspert 17×17 — Böyük",
    difficulty: "expert",
    rows: 17,
    columns: 17,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 7 },
      { r: 7, c1: 5, c2: 9, preferBent: true },
      { r: 9, c1: 7, c2: 11 },
      { r: 11, c1: 9, c2: 13 },
      { r: 13, c1: 11, c2: 15, preferBent: true },
      { r: 15, c1: 11, c2: 15 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 6 },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 12 },
      { c: 11, r1: 9, r2: 15 },
      { c: 13, r1: 11, r2: 16, preferBent: true },
      { c: 15, r1: 12, r2: 16 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_17x17_b",
    name: "Ekspert 17×17 — Zirvə",
    difficulty: "expert",
    rows: 17,
    columns: 17,
    hWords: [
      { r: 1, c1: 1, c2: 6, preferBent: true },
      { r: 3, c1: 2, c2: 6 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 5, c2: 10 },
      { r: 9, c1: 7, c2: 12, preferBent: true },
      { r: 11, c1: 9, c2: 14 },
      { r: 13, c1: 11, c2: 16, preferBent: true },
      { r: 15, c1: 11, c2: 15 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4 },
      { c: 3, r1: 1, r2: 6, preferBent: true },
      { c: 5, r1: 2, r2: 7 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 12 },
      { c: 11, r1: 9, r2: 14, preferBent: true },
      { c: 13, r1: 11, r2: 16 },
      { c: 15, r1: 12, r2: 16, preferBent: true },
    ],
  }),

  // === 20x20 Usta (18 words, 4-5 letters, crisp dual-branch scanword) ===
  buildScanwordTemplate({
    id: "tpl_20x20_a",
    name: "Usta 20×20 — Nəhəng",
    difficulty: "master",
    rows: 20,
    columns: 20,
    hWords: [
      { r: 1, c1: 1, c2: 5, preferBent: true },
      { r: 3, c1: 1, c2: 5 },
      { r: 5, c1: 3, c2: 7 },
      { r: 7, c1: 5, c2: 9, preferBent: true },
      { r: 9, c1: 7, c2: 11 },
      { r: 11, c1: 9, c2: 13 },
      { r: 13, c1: 11, c2: 15, preferBent: true },
      { r: 15, c1: 13, c2: 17 },
      { r: 17, c1: 15, c2: 19 },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4, preferBent: true },
      { c: 3, r1: 1, r2: 6 },
      { c: 5, r1: 3, r2: 8 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 12 },
      { c: 11, r1: 9, r2: 14 },
      { c: 13, r1: 11, r2: 16, preferBent: true },
      { c: 15, r1: 13, r2: 18 },
      { c: 17, r1: 15, r2: 19 },
    ],
  }),
  buildScanwordTemplate({
    id: "tpl_20x20_b",
    name: "Usta 20×20 — Qalaktika",
    difficulty: "master",
    rows: 20,
    columns: 20,
    hWords: [
      { r: 1, c1: 1, c2: 6, preferBent: true },
      { r: 3, c1: 2, c2: 6 },
      { r: 5, c1: 3, c2: 8, preferBent: true },
      { r: 7, c1: 5, c2: 10 },
      { r: 9, c1: 7, c2: 12, preferBent: true },
      { r: 11, c1: 9, c2: 14 },
      { r: 13, c1: 11, c2: 16, preferBent: true },
      { r: 15, c1: 13, c2: 18 },
      { r: 17, c1: 14, c2: 18, preferBent: true },
    ],
    vWords: [
      { c: 1, r1: 1, r2: 4 },
      { c: 3, r1: 1, r2: 6, preferBent: true },
      { c: 5, r1: 2, r2: 7 },
      { c: 7, r1: 5, r2: 10, preferBent: true },
      { c: 9, r1: 7, r2: 12 },
      { c: 11, r1: 9, r2: 14, preferBent: true },
      { c: 13, r1: 11, r2: 16 },
      { c: 15, r1: 13, r2: 18, preferBent: true },
      { c: 17, r1: 15, r2: 19 },
    ],
  }),
];

export function getTemplatesForDifficulty(difficulty: DifficultyId): PuzzleTemplate[] {
  return PUZZLE_TEMPLATES.filter((t) => t.difficulty === difficulty);
}
