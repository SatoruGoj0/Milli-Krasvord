import { QUESTIONS } from "@/data/questions";
import { GENERATED_PUZZLES } from "@/data/puzzles.generated";
import { validatePuzzle } from "@/lib/crossword/validator";
import { isValidAzWord } from "@/lib/localization/azerbaijani";

const EXPECTED_LEVELS = 200;

function countOverlap(a: Set<string>, b: Set<string>): number {
  let n = 0;
  for (const w of a) if (b.has(w)) n++;
  return n;
}

function main() {
  let hasError = false;

  console.log(`=== Question Database Validation (${QUESTIONS.length} entries) ===`);
  const seen = new Set<string>();
  for (const q of QUESTIONS) {
    if (!isValidAzWord(q.normalizedAnswer)) {
      console.error(`[Q ERROR] Invalid Azerbaijani chars in "${q.normalizedAnswer}" (${q.id})`);
      hasError = true;
    }
    if (seen.has(q.normalizedAnswer)) {
      console.error(`[Q ERROR] Duplicate normalized answer "${q.normalizedAnswer}" (${q.id})`);
      hasError = true;
    }
    seen.add(q.normalizedAnswer);
    if (!q.shortClue.trim() || !q.fullClue.trim()) {
      console.error(`[Q ERROR] Empty clue for "${q.normalizedAnswer}" (${q.id})`);
      hasError = true;
    }
  }
  console.log(`Questions checked: ${QUESTIONS.length}`);

  console.log(`\n=== Bundled Puzzle Validation (${GENERATED_PUZZLES.length} levels) ===`);
  if (GENERATED_PUZZLES.length !== EXPECTED_LEVELS) {
    console.error(`[PUZZLE ERROR] Expected ${EXPECTED_LEVELS} levels, found ${GENERATED_PUZZLES.length}`);
    hasError = true;
  }

  const seenIds = new Set<string>();
  const seenSigs = new Set<string>();
  const wordSets: Array<Set<string>> = [];
  const usageCounts = new Map<string, number>();

  let totalWarnings = 0;
  let consecutiveOverlaps = 0;
  let maxPairwiseOverlap = 0;

  for (let idx = 0; idx < GENERATED_PUZZLES.length; idx++) {
    const puzzle = GENERATED_PUZZLES[idx]!;
    const expectedLevel = idx + 1;
    const expectedId = `lvl_${String(expectedLevel).padStart(3, "0")}`;

    if (puzzle.levelNumber !== expectedLevel || puzzle.id !== expectedId) {
      console.error(
        `[PUZZLE ERROR] Expected id=${expectedId} levelNumber=${expectedLevel}, got id=${puzzle.id} levelNumber=${puzzle.levelNumber}`
      );
      hasError = true;
    }

    if (seenIds.has(puzzle.id)) {
      console.error(`[PUZZLE ERROR] Duplicate puzzle ID: ${puzzle.id}`);
      hasError = true;
    }
    seenIds.add(puzzle.id);

    const sig = puzzle.words.map((w) => w.answer).sort().join("|");
    if (seenSigs.has(sig)) {
      console.error(`[PUZZLE ERROR] Duplicate puzzle content signature: ${puzzle.id}`);
      hasError = true;
    }
    seenSigs.add(sig);

    const wordSet = new Set(puzzle.words.map((w) => w.answer));
    for (const w of wordSet) usageCounts.set(w, (usageCounts.get(w) ?? 0) + 1);

    if (idx > 0) {
      const ovPrev = countOverlap(wordSet, wordSets[idx - 1]!);
      if (ovPrev > 0) {
        console.error(`[PUZZLE ERROR] Consecutive word overlap (${ovPrev}) between ${GENERATED_PUZZLES[idx - 1]!.id} and ${puzzle.id}`);
        consecutiveOverlaps++;
        hasError = true;
      }
    }
    for (let j = 0; j < wordSets.length; j++) {
      const ov = countOverlap(wordSet, wordSets[j]!);
      if (ov > maxPairwiseOverlap) maxPairwiseOverlap = ov;
    }
    wordSets.push(wordSet);

    const result = validatePuzzle(puzzle);
    totalWarnings += result.warnings.length;
    if (!result.isValid) {
      console.error(`[PUZZLE INVALID] ${puzzle.id} (${puzzle.title}):`);
      for (const err of result.errors) {
        console.error(`  - [${err.type}] ${err.message}`);
      }
      hasError = true;
    } else if (result.warnings.length > 0) {
      console.error(`[PUZZLE WARNING] ${puzzle.id}: ${result.warnings.map((w) => w.message).join("; ")}`);
      hasError = true;
    }
  }

  const maxReuse = Math.max(0, ...Array.from(usageCounts.values()));
  console.log(`\n=== Summary ===`);
  console.log(`Total questions: ${QUESTIONS.length}`);
  console.log(`Total levels: ${GENERATED_PUZZLES.length} (expected ${EXPECTED_LEVELS})`);
  console.log(`Unique words used across levels: ${usageCounts.size}`);
  console.log(`Max word reuse count: ${maxReuse}`);
  console.log(`Consecutive level overlaps: ${consecutiveOverlaps}`);
  console.log(`Max pairwise overlap: ${maxPairwiseOverlap}`);
  console.log(`Total warnings: ${totalWarnings}`);

  if (hasError) {
    console.error("Validation FAILED.");
    process.exit(1);
  }
  console.log("All questions and 200 puzzles passed strict validation.");
}

main();
