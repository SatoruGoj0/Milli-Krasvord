import fs from "node:fs";
import path from "node:path";
import type { CrosswordPuzzle, DifficultyId } from "@/types/crossword";
import { DIFFICULTY_CONFIGS } from "@/types/crossword";
import { QUESTIONS } from "@/data/questions";
import { generateCrossword } from "@/lib/crossword/generator/solver";
import { getTemplatesForDifficulty } from "@/lib/crossword/generator/templates";
import { validatePuzzle } from "@/lib/crossword/validator";

const TARGETS: Array<{ difficulty: DifficultyId; count: number; titlePrefix: string }> = [
  { difficulty: "beginner", count: 40, titlePrefix: "Başlanğıc" },
  { difficulty: "easy", count: 45, titlePrefix: "Asan" },
  { difficulty: "medium", count: 45, titlePrefix: "Orta" },
  { difficulty: "hard", count: 30, titlePrefix: "Çətin" },
  { difficulty: "expert", count: 22, titlePrefix: "Ekspert" },
  { difficulty: "master", count: 18, titlePrefix: "Usta" },
];

const EXPECTED_TOTAL = TARGETS.reduce((sum, t) => sum + t.count, 0);

function signature(p: CrosswordPuzzle): string {
  return p.words.map((w) => w.answer).sort().join("|");
}

function countOverlap(a: Set<string>, b: Set<string>): number {
  let n = 0;
  for (const w of a) {
    if (b.has(w)) n++;
  }
  return n;
}

function buildExcludedWindow(history: Array<Set<string>>, windowSize: number): Set<string> {
  const excluded = new Set<string>();
  const start = Math.max(0, history.length - windowSize);
  for (let i = start; i < history.length; i++) {
    for (const w of history[i]!) excluded.add(w);
  }
  return excluded;
}

function main() {
  console.log(`Loaded ${QUESTIONS.length} unique validated Azerbaijani questions.`);
  const lenCounts = new Map<number, number>();
  for (const q of QUESTIONS) {
    lenCounts.set(q.length, (lenCounts.get(q.length) ?? 0) + 1);
  }
  console.log(
    "Word length distribution:",
    Array.from(lenCounts.entries())
      .sort((a, b) => a[0] - b[0])
      .map(([l, c]) => `${l}:${c}`)
      .join(", ")
  );

  const generated: CrosswordPuzzle[] = [];
  const usedSignatures = new Set<string>();
  const generatedWordSets: Array<Set<string>> = [];
  const globalUsage = new Map<string, number>();
  let levelNum = 1;

  for (const target of TARGETS) {
    const templates = getTemplatesForDifficulty(target.difficulty);
    let produced = 0;
    let seed = 2027 + levelNum * 41;

    while (produced < target.count) {
      let accepted = false;
      let attempts = 0;
      const maxAttempts = 60;

      while (!accepted && attempts < maxAttempts) {
        attempts++;
        seed += 29;
        const attemptTier = Math.floor((attempts - 1) / 8);
        const tpl = templates[(produced + attemptTier) % templates.length]!;

        // Tiered sliding-window cooldown: guarantees consecutive levels NEVER share a word
        const cooldown =
          attempts <= 8 ? 20 : attempts <= 16 ? 12 : attempts <= 24 ? 6 : attempts <= 34 ? 2 : 1;
        const excludedAnswers = buildExcludedWindow(generatedWordSets, cooldown);

        const res = generateCrossword({
          puzzleId: `lvl_${String(levelNum).padStart(3, "0")}`,
          levelNumber: levelNum,
          title: `Səviyyə ${levelNum} — ${DIFFICULTY_CONFIGS[target.difficulty].label}`,
          difficulty: target.difficulty,
          seed,
          questions: QUESTIONS,
          template: tpl,
          maxBacktracks: 18000,
          timeBudgetMs: 1800,
          wordUsageCounts: globalUsage,
          excludedAnswers,
        });

        if (!res.success || !res.puzzle) continue;

        const sig = signature(res.puzzle);
        if (usedSignatures.has(sig)) continue;

        const wordSet = new Set(res.puzzle.words.map((w) => w.answer));

        // Strict consecutive anti-repetition
        const prevSet = generatedWordSets[generatedWordSets.length - 1];
        if (prevSet && countOverlap(wordSet, prevSet) > 0) continue;

        // Pairwise overlap limit across all previously generated levels
        const baseMaxOverlap =
          res.puzzle.words.length <= 6 ? 1 : res.puzzle.words.length <= 12 ? 2 : 3;
        const maxOverlap = attempts > 30 ? baseMaxOverlap + 1 : baseMaxOverlap;

        let tooSimilar = false;
        for (let i = 0; i < generatedWordSets.length; i++) {
          if (countOverlap(wordSet, generatedWordSets[i]!) > maxOverlap) {
            tooSimilar = true;
            break;
          }
        }
        if (tooSimilar) continue;

        const check = validatePuzzle(res.puzzle);
        if (!check.isValid || check.warnings.length > 0) {
          continue;
        }

        usedSignatures.add(sig);
        generatedWordSets.push(wordSet);
        for (const w of wordSet) {
          globalUsage.set(w, (globalUsage.get(w) ?? 0) + 1);
        }
        generated.push(res.puzzle);
        accepted = true;

        if (levelNum % 10 === 0 || levelNum <= 5 || levelNum === EXPECTED_TOTAL) {
          console.log(
            `  [OK] Səviyyə ${levelNum}/${EXPECTED_TOTAL} (${res.puzzle.rows}×${res.puzzle.columns}, ${res.puzzle.words.length} söz, tpl=${tpl.id}, att=${attempts}, uniqUsed=${globalUsage.size})`
          );
        }
        levelNum++;
        produced++;
      }

      if (!accepted) {
        console.error(
          `  [FAIL] Could not generate Səviyyə ${levelNum} (${target.difficulty}) after ${maxAttempts} attempts.`
        );
        process.exit(1);
      }
    }
  }

  if (generated.length !== EXPECTED_TOTAL) {
    console.error(`Expected ${EXPECTED_TOTAL} levels, got ${generated.length}`);
    process.exit(1);
  }

  const maxReuse = Math.max(0, ...Array.from(globalUsage.values()));
  const outPath = path.join(process.cwd(), "src/data/puzzles.generated.ts");
  const content = `// Auto-generated by scripts/generate-levels.ts — do not edit manually.
// Total unique validated levels: ${generated.length}
import type { CrosswordPuzzle } from "@/types/crossword";

export const GENERATED_PUZZLES: CrosswordPuzzle[] = ${JSON.stringify(generated, null, 2)};
`;
  fs.writeFileSync(outPath, content, "utf8");
  console.log(
    `\nWrote ${generated.length} unique validated puzzles (unique words used: ${globalUsage.size}/${QUESTIONS.length}, max word reuse: ${maxReuse}) -> src/data/puzzles.generated.ts`
  );
}

main();
