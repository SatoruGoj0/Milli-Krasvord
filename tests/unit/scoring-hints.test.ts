import { describe, expect, it } from "vitest";
import {
  calculateCompletionCoins,
  calculateFinalScore,
  calculateStars,
  calculateWordScoreDelta,
  HINT_PRICES,
} from "@/lib/crossword/scoring";

describe("Scoring & rewards", () => {
  it("prevents duplicate scoring for already scored words", () => {
    const first = calculateWordScoreDelta(["w1", "w2"], []);
    expect(first.addedScore).toBe(20);
    const second = calculateWordScoreDelta(["w1", "w2"], first.nextScoredWordIds);
    expect(second.addedScore).toBe(0);
    const third = calculateWordScoreDelta(["w1", "w2", "w3"], second.nextScoredWordIds);
    expect(third.addedScore).toBe(10);
  });

  it("computes final score with no-hint and no-mistake bonuses", () => {
    expect(
      calculateFinalScore({ baseWordScore: 60, hintsUsed: 0, mistakes: 0, mode: "classic" })
    ).toBe(310);
    expect(
      calculateFinalScore({ baseWordScore: 60, hintsUsed: 1, mistakes: 2, mode: "classic" })
    ).toBe(60);
  });

  it("computes deterministic stars and prevents duplicate completion rewards", () => {
    expect(calculateStars(0, 0)).toBe(3);
    expect(calculateStars(1, 2)).toBe(2);
    expect(calculateStars(4, 6)).toBe(1);
    expect(calculateCompletionCoins("classic", false)).toBe(25);
    expect(calculateCompletionCoins("daily", false)).toBe(50);
    expect(calculateCompletionCoins("classic", true)).toBe(0);
    expect(HINT_PRICES.reveal_letter).toBe(10);
    expect(HINT_PRICES.show_mistakes).toBe(15);
    expect(HINT_PRICES.extra_hint).toBe(20);
    expect(HINT_PRICES.reveal_word).toBe(50);
  });
});
