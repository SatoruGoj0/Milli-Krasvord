import type { GameMode, HintType } from "@/types/crossword";

export const SCORING_CONFIG = {
  INITIAL_COINS: 100,
  WORD_CORRECT_POINTS: 10,
  NO_HINTS_BONUS: 100,
  NO_MISTAKES_BONUS: 150,
  TIME_ATTACK_BONUS_PER_SEC: 1,
  LEVEL_COMPLETE_COINS: 25,
  DAILY_COMPLETE_COINS: 50,
  STREAK_7_COINS: 200,
} as const;

export const HINT_PRICES: Record<HintType, number> = {
  reveal_letter: 10,
  show_mistakes: 15,
  extra_hint: 20,
  reveal_word: 50,
};

export const HINT_META: Record<HintType, { label: string; description: string; price: number }> = {
  reveal_letter: {
    label: "Bir hərfi aç",
    description: "Seçilmiş xanadakı düzgün hərfi göstərir",
    price: HINT_PRICES.reveal_letter,
  },
  show_mistakes: {
    label: "Səhv hərfləri göstər",
    description: "Bütün yanlış yazılmış hərfləri işarələyir",
    price: HINT_PRICES.show_mistakes,
  },
  extra_hint: {
    label: "Əlavə ipucu",
    description: "Aktiv söz üçün əlavə açıqlama göstərir",
    price: HINT_PRICES.extra_hint,
  },
  reveal_word: {
    label: "Sözü tam aç",
    description: "Aktiv sözün bütün hərflərini açır",
    price: HINT_PRICES.reveal_word,
  },
};

export function calculateWordScoreDelta(
  completedWordIds: string[],
  alreadyScoredWordIds: string[]
): { addedScore: number; nextScoredWordIds: string[] } {
  const scoredSet = new Set(alreadyScoredWordIds);
  let newlyScored = 0;

  for (const id of completedWordIds) {
    if (!scoredSet.has(id)) {
      scoredSet.add(id);
      newlyScored++;
    }
  }

  return {
    addedScore: newlyScored * SCORING_CONFIG.WORD_CORRECT_POINTS,
    nextScoredWordIds: Array.from(scoredSet),
  };
}

export function calculateFinalScore(params: {
  baseWordScore: number;
  hintsUsed: number;
  mistakes: number;
  mode: GameMode;
  remainingSeconds?: number;
}): number {
  let total = params.baseWordScore;
  if (params.hintsUsed === 0) total += SCORING_CONFIG.NO_HINTS_BONUS;
  if (params.mistakes === 0) total += SCORING_CONFIG.NO_MISTAKES_BONUS;
  if (params.mode === "time-attack" && (params.remainingSeconds ?? 0) > 0) {
    total += Math.floor(params.remainingSeconds ?? 0) * SCORING_CONFIG.TIME_ATTACK_BONUS_PER_SEC;
  }
  return total;
}

export function calculateStars(hintsUsed: number, mistakes: number): number {
  if (hintsUsed === 0 && mistakes <= 1) return 3;
  if (hintsUsed <= 2 && mistakes <= 4) return 2;
  return 1;
}

export function calculateCompletionCoins(mode: GameMode, rewardAlreadyClaimed: boolean): number {
  if (rewardAlreadyClaimed) return 0;
  return mode === "daily"
    ? SCORING_CONFIG.DAILY_COMPLETE_COINS
    : SCORING_CONFIG.LEVEL_COMPLETE_COINS;
}
