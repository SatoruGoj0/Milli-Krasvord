import type { QuestionItem } from "@/types/crossword";
import { isValidAzWord } from "@/lib/localization/azerbaijani";
import { buildQuestionItems, type RawQuestion } from "./questionHelper";
import { RAW_QUESTIONS_AZ } from "./questionsAz";
import { RAW_QUESTIONS_WORLD } from "./questionsWorld";
import { RAW_QUESTIONS_NATURE } from "./questionsNature";
import { RAW_QUESTIONS_LANGUAGE } from "./questionsLanguage";
import { RAW_QUESTIONS_EXTRA } from "./questionsExtra";
import { RAW_QUESTIONS_EXPANSION } from "./questionsExpansion";

function deduplicateAndFilter(all: QuestionItem[]): QuestionItem[] {
  const seen = new Set<string>();
  const clean: QuestionItem[] = [];
  for (const item of all) {
    if (item.fullClue === "remove" || item.shortClue === "remove") continue;
    if (item.normalizedAnswer.length < 2 || item.normalizedAnswer.length > 14) continue;
    if (!isValidAzWord(item.normalizedAnswer)) continue;
    if (seen.has(item.normalizedAnswer)) continue;
    seen.add(item.normalizedAnswer);
    clean.push(item);
  }
  return clean;
}

const rawAll: RawQuestion[] = [
  ...RAW_QUESTIONS_AZ,
  ...RAW_QUESTIONS_WORLD,
  ...RAW_QUESTIONS_NATURE,
  ...RAW_QUESTIONS_LANGUAGE,
  ...RAW_QUESTIONS_EXTRA,
  ...RAW_QUESTIONS_EXPANSION,
];

// Clean up any placeholder "remove" rows before exporting
export const QUESTIONS: QuestionItem[] = deduplicateAndFilter(
  buildQuestionItems(rawAll, "q")
);

export const QUESTION_BY_ANSWER: ReadonlyMap<string, QuestionItem> = new Map(
  QUESTIONS.map((q) => [q.normalizedAnswer, q])
);

/**
 * Filter questions by Azerbaijani letter pattern (e.g. "B_K_") for visual constructor.
 */
export function searchQuestionsByPattern(
  pattern: string,
  options?: { categoryId?: string; difficulty?: number; query?: string }
): QuestionItem[] {
  const cleanPattern = pattern.trim().toLocaleUpperCase("az-AZ").replace(/\s+/g, "");
  const textQuery = options?.query?.trim().toLocaleLowerCase("az-AZ") ?? "";

  return QUESTIONS.filter((q) => {
    if (options?.categoryId && options.categoryId !== "all" && q.categoryId !== options.categoryId) {
      return false;
    }
    if (options?.difficulty && options.difficulty > 0 && q.difficulty !== options.difficulty) {
      return false;
    }
    if (cleanPattern) {
      if (q.length !== cleanPattern.length) return false;
      for (let i = 0; i < cleanPattern.length; i++) {
        const p = cleanPattern[i];
        if (p && p !== "_" && p !== "*" && q.normalizedAnswer[i] !== p) {
          return false;
        }
      }
    }
    if (textQuery) {
      const hay = `${q.normalizedAnswer} ${q.shortClue} ${q.fullClue}`.toLocaleLowerCase("az-AZ");
      if (!hay.includes(textQuery)) return false;
    }
    return true;
  });
}
