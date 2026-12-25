import type { QuestionItem } from "@/types/crossword";
import { normalizeAnswer } from "@/lib/localization/azerbaijani";

export type RawQuestion = [
  answer: string,
  shortClue: string,
  fullClue: string,
  categoryId: string,
  difficulty: number,
  additionalHint?: string,
];

export function buildQuestionItems(raw: RawQuestion[], prefix: string): QuestionItem[] {
  return raw.map(([answer, shortClue, fullClue, categoryId, difficulty, additionalHint], i) => {
    const normalizedAnswer = normalizeAnswer(answer);
    return {
      id: `${prefix}_${String(i + 1).padStart(4, "0")}`,
      fullClue,
      shortClue,
      answer,
      normalizedAnswer,
      length: normalizedAnswer.length,
      categoryId,
      difficulty,
      additionalHint,
      status: "approved",
    };
  });
}
