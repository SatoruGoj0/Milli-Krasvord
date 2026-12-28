import type {
  CrosswordPuzzle,
  CrosswordWord,
  DifficultyId,
  QuestionItem,
} from "@/types/crossword";
import { splitAzLetters } from "@/lib/localization/azerbaijani";
import { cellKey } from "@/lib/crossword/engine";
import { validatePuzzle } from "@/lib/crossword/validator";
import { createPrng, shuffleWithRng } from "./prng";
import {
  getTemplatesForDifficulty,
  resolveTemplateSlots,
  type PuzzleTemplate,
  type ResolvedSlot,
} from "./templates";

export interface GeneratorOptions {
  puzzleId?: string;
  levelNumber?: number;
  title?: string;
  difficulty: DifficultyId;
  seed: number;
  questions: QuestionItem[];
  preferredCategoryIds?: string[];
  template?: PuzzleTemplate;
  maxBacktracks?: number;
  timeBudgetMs?: number;
  wordUsageCounts?: ReadonlyMap<string, number>;
  excludedAnswers?: ReadonlySet<string>;
}

export interface GeneratorResult {
  success: boolean;
  puzzle?: CrosswordPuzzle;
  error?: string;
  qualityScore?: number;
  backtracks?: number;
}

interface SlotCrossing {
  selfIndex: number;
  otherSlotIdx: number;
  otherIndex: number;
}

/**
 * Constraint-based Scandinavian crossword solver:
 * - Vocabulary indexing by length and (length, position, letter)
 * - Minimum Remaining Values (MRV) slot ordering
 * - Forward checking across all intersecting slots
 * - Seeded deterministic backtracking with time & step budget
 * - Mandatory validatePuzzle() verification before returning
 */
export function generateCrossword(options: GeneratorOptions): GeneratorResult {
  const templates = options.template
    ? [options.template]
    : getTemplatesForDifficulty(options.difficulty);

  if (templates.length === 0) {
    return { success: false, error: `Bu çətinlik üçün şablon tapılmadı: ${options.difficulty}` };
  }

  const rng = createPrng(options.seed);
  const template = templates[Math.floor(rng() * templates.length)]!;
  const slots = resolveTemplateSlots(template);

  // Build vocabulary index by length
  const byLength = new Map<number, QuestionItem[]>();
  const preferredSet = new Set(options.preferredCategoryIds ?? []);
  const excludedSet = options.excludedAnswers;
  const usageCounts = options.wordUsageCounts;

  for (const q of options.questions) {
    if (excludedSet?.has(q.normalizedAnswer)) continue;
    const list = byLength.get(q.length) ?? [];
    list.push(q);
    byLength.set(q.length, list);
  }

  // Build (length -> pos -> letter -> Set<wordIndex>) inverted index
  const posIndex = new Map<number, Array<Map<string, Set<number>>>>();
  const orderedByLength = new Map<number, QuestionItem[]>();

  for (const [len, items] of byLength.entries()) {
    // Sort deterministically: shuffle first, then prioritize preferred categories and least-used words
    const shuffled = shuffleWithRng(items, rng);
    if (preferredSet.size > 0) {
      shuffled.sort((a, b) => {
        const pa = preferredSet.has(a.categoryId) ? 0 : 1;
        const pb = preferredSet.has(b.categoryId) ? 0 : 1;
        if (pa !== pb) return pa - pb;
        if (usageCounts) {
          return (usageCounts.get(a.normalizedAnswer) ?? 0) - (usageCounts.get(b.normalizedAnswer) ?? 0);
        }
        return 0;
      });
    } else if (usageCounts) {
      shuffled.sort(
        (a, b) =>
          (usageCounts.get(a.normalizedAnswer) ?? 0) - (usageCounts.get(b.normalizedAnswer) ?? 0)
      );
    }
    orderedByLength.set(len, shuffled);

    const posMaps: Array<Map<string, Set<number>>> = [];
    for (let p = 0; p < len; p++) posMaps.push(new Map());
    for (let wi = 0; wi < shuffled.length; wi++) {
      const letters = splitAzLetters(shuffled[wi]!.normalizedAnswer);
      for (let p = 0; p < len; p++) {
        const ch = letters[p]!;
        const bucket = posMaps[p]!.get(ch) ?? new Set<number>();
        bucket.add(wi);
        posMaps[p]!.set(ch, bucket);
      }
    }
    posIndex.set(len, posMaps);
  }

  // Build crossing graph between template slots
  const cellMap = new Map<string, Array<{ slotIdx: number; letterIdx: number }>>();
  slots.forEach((slot, sIdx) => {
    slot.cells.forEach((pos, lIdx) => {
      const k = cellKey(pos.row, pos.col);
      const arr = cellMap.get(k) ?? [];
      arr.push({ slotIdx: sIdx, letterIdx: lIdx });
      cellMap.set(k, arr);
    });
  });

  const crossings: SlotCrossing[][] = slots.map(() => []);
  for (const entries of cellMap.values()) {
    if (entries.length < 2) continue;
    for (let i = 0; i < entries.length; i++) {
      for (let j = i + 1; j < entries.length; j++) {
        const a = entries[i]!;
        const b = entries[j]!;
        crossings[a.slotIdx]!.push({
          selfIndex: a.letterIdx,
          otherSlotIdx: b.slotIdx,
          otherIndex: b.letterIdx,
        });
        crossings[b.slotIdx]!.push({
          selfIndex: b.letterIdx,
          otherSlotIdx: a.slotIdx,
          otherIndex: a.letterIdx,
        });
      }
    }
  }

  // Check every slot length has candidates
  for (const slot of slots) {
    const pool = orderedByLength.get(slot.length);
    if (!pool || pool.length === 0) {
      return {
        success: false,
        error: `${slot.length} hərfli söz bazada tapılmadı.`,
      };
    }
  }

  const assigned: Array<QuestionItem | null> = slots.map(() => null);
  const usedAnswers = new Set<string>();
  const maxBacktracks = options.maxBacktracks ?? 15000;
  const timeBudgetMs = options.timeBudgetMs ?? 3000;
  const startTime = Date.now();
  let backtracks = 0;

  function getCandidates(slotIdx: number): number[] {
    const slot = slots[slotIdx]!;
    const pool = orderedByLength.get(slot.length) ?? [];
    const posMaps = posIndex.get(slot.length);
    if (!posMaps) return [];

    // Collect letter constraints from already-assigned crossing slots
    let intersected: Set<number> | null = null;
    for (const cr of crossings[slotIdx]!) {
      const otherQ = assigned[cr.otherSlotIdx];
      if (!otherQ) continue;
      const requiredChar = splitAzLetters(otherQ.normalizedAnswer)[cr.otherIndex]!;
      const bucket = posMaps[cr.selfIndex]?.get(requiredChar);
      if (!bucket || bucket.size === 0) return [];
      if (intersected === null) {
        intersected = new Set(bucket);
      } else {
        for (const id of intersected) {
          if (!bucket.has(id)) intersected.delete(id);
        }
        if (intersected.size === 0) return [];
      }
    }

    const result: number[] = [];
    if (intersected === null) {
      for (let i = 0; i < pool.length; i++) {
        if (!usedAnswers.has(pool[i]!.normalizedAnswer)) result.push(i);
      }
    } else {
      for (const i of intersected) {
        if (!usedAnswers.has(pool[i]!.normalizedAnswer)) result.push(i);
      }
    }
    return result;
  }

  function hasAnyCandidate(slotIdx: number): boolean {
    return getCandidates(slotIdx).length > 0;
  }

  function solve(depth: number): boolean {
    if (depth === slots.length) return true;
    if (backtracks > maxBacktracks || Date.now() - startTime > timeBudgetMs) {
      return false;
    }

    // MRV: pick unassigned slot with fewest candidates (tie-break: most crossings)
    let bestSlot = -1;
    let bestCandidates: number[] = [];
    let bestDegree = -1;

    for (let i = 0; i < slots.length; i++) {
      if (assigned[i] !== null) continue;
      const cands = getCandidates(i);
      if (cands.length === 0) return false;
      const deg = crossings[i]!.length;
      if (
        bestSlot === -1 ||
        cands.length < bestCandidates.length ||
        (cands.length === bestCandidates.length && deg > bestDegree)
      ) {
        bestSlot = i;
        bestCandidates = cands;
        bestDegree = deg;
        if (cands.length === 1) break;
      }
    }

    if (bestSlot === -1) return false;

    const pool = orderedByLength.get(slots[bestSlot]!.length)!;
    const limit = Math.min(bestCandidates.length, 96);

    for (let k = 0; k < limit; k++) {
      const candIdx = bestCandidates[k]!;
      const q = pool[candIdx]!;
      assigned[bestSlot] = q;
      usedAnswers.add(q.normalizedAnswer);

      // Forward check unassigned neighbors
      let ok = true;
      for (const cr of crossings[bestSlot]!) {
        if (assigned[cr.otherSlotIdx] === null && !hasAnyCandidate(cr.otherSlotIdx)) {
          ok = false;
          break;
        }
      }

      if (ok && solve(depth + 1)) {
        return true;
      }

      assigned[bestSlot] = null;
      usedAnswers.delete(q.normalizedAnswer);
      backtracks++;
      if (backtracks > maxBacktracks || Date.now() - startTime > timeBudgetMs) {
        return false;
      }
    }

    return false;
  }

  const solved = solve(0);
  if (!solved) {
    return {
      success: false,
      error: "Bu parametrlər və toxum (seed) ilə uyğun krossvord tapılmadı.",
      backtracks,
    };
  }

  const words: CrosswordWord[] = slots.map((slot: ResolvedSlot, i: number) => {
    const q = assigned[i]!;
    return {
      id: `${options.puzzleId ?? template.id}_${slot.id}`,
      clueId: q.id,
      clue: q.fullClue,
      shortClue: q.shortClue,
      answer: q.normalizedAnswer,
      displayAnswer: q.answer,
      cluePosition: slot.cluePosition,
      startPosition: slot.startPosition,
      direction: slot.direction,
      arrowType: slot.arrowType,
      clueSlot: slot.clueSlot,
      cells: slot.cells,
      difficulty: q.difficulty,
      categoryId: q.categoryId,
      additionalHint: q.additionalHint,
    };
  });

  const usedCategoryIds = Array.from(new Set(words.map((w) => w.categoryId)));

  const puzzle: CrosswordPuzzle = {
    id: options.puzzleId ?? `gen_${options.difficulty}_${options.seed}`,
    version: 1,
    levelNumber: options.levelNumber,
    title: options.title ?? template.name,
    rows: template.rows,
    columns: template.columns,
    difficulty: options.difficulty,
    categoryIds: usedCategoryIds,
    words,
    blockedCells: template.blockedCells ?? [],
    seed: options.seed,
  };

  // Mandatory validation gate
  const validation = validatePuzzle(puzzle);
  if (!validation.isValid) {
    return {
      success: false,
      error: `Validasiya xətası: ${validation.errors[0]?.message ?? "naməlum xəta"}`,
      backtracks,
    };
  }

  const doubleClueCount = new Set(
    words.filter((w) => w.clueSlot === 1).map((w) => cellKey(w.cluePosition.row, w.cluePosition.col))
  ).size;
  const preferredMatches = words.filter((w) => preferredSet.has(w.categoryId)).length;
  const qualityScore = Math.min(
    100,
    60 + words.length * 2 + doubleClueCount * 3 + preferredMatches * 4
  );

  return {
    success: true,
    puzzle,
    qualityScore,
    backtracks,
  };
}
