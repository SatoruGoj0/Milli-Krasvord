import { QUESTIONS } from "@/data/questions";
import { GENERATED_PUZZLES } from "@/data/puzzles.generated";
import { validatePuzzle } from "@/lib/crossword/validator";
import { isValidAzWord } from "@/lib/localization/azerbaijani";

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
  const seenIds = new Set<string>();
  const seenSigs = new Set<string>();

  let totalWarnings = 0;
  for (const puzzle of GENERATED_PUZZLES) {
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

    const result = validatePuzzle(puzzle);
    totalWarnings += result.warnings.length;
    if (!result.isValid) {
      console.error(`[PUZZLE INVALID] ${puzzle.id} (${puzzle.title}):`);
      for (const err of result.errors) {
        console.error(`  - [${err.type}] ${err.message}`);
      }
      hasError = true;
    } else {
      console.log(
        `  [PASS] ${puzzle.id} | ${puzzle.rows}×${puzzle.columns} | ${puzzle.difficulty} | ${puzzle.words.length} söz | ${result.warnings.length} xəbərdarlıq`
      );
    }
  }

  console.log(`\nSummary: ${GENERATED_PUZZLES.length} puzzles, ${totalWarnings} warnings.`);
  if (hasError) {
    console.error("Validation FAILED.");
    process.exit(1);
  }
  console.log("All questions and puzzles passed validation.");
}

main();
