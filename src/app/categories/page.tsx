"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import { Sparkles } from "lucide-react";
import { CATEGORIES } from "@/data/categories";
import { QUESTIONS } from "@/data/questions";
import { DIFFICULTY_CONFIGS, type DifficultyId } from "@/types/crossword";
import { generateCrossword } from "@/lib/crossword/generator/solver";
import { useAppStore } from "@/stores/useAppStore";

export default function CategoriesPage() {
  const router = useRouter();
  const saveCustomPuzzle = useAppStore((s) => s.saveCustomPuzzle);
  const [selectedDiff, setSelectedDiff] = useState<DifficultyId>("beginner");
  const [generatingId, setGeneratingId] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleStartCategory = (categoryId: string, categoryName: string) => {
    setErrorMsg(null);
    setGeneratingId(categoryId);

    setTimeout(() => {
      const seed = Math.floor(Date.now() % 1000000);
      const res = generateCrossword({
        puzzleId: `cat_${categoryId}_${seed}`,
        title: `${categoryName} — ${DIFFICULTY_CONFIGS[selectedDiff].label}`,
        difficulty: selectedDiff,
        seed,
        questions: QUESTIONS,
        preferredCategoryIds: [categoryId],
        maxBacktracks: 25000,
        timeBudgetMs: 3500,
      });

      setGeneratingId(null);
      if (res.success && res.puzzle) {
        saveCustomPuzzle(res.puzzle);
        router.push(`/play/?id=${encodeURIComponent(res.puzzle.id)}&mode=category`);
      } else {
        setErrorMsg(res.error ?? "Bu mövzu üçün yeni krossvord yaradıla bilmədi.");
      }
    }, 30);
  };

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-1">Kateqoriyalar</h1>
      <p className="text-sm mb-4" style={{ color: "var(--text-secondary)" }}>
        Mövzunu və çətinliyi seçin — krossvord cihazınızda yaradılsın.
      </p>

      {/* Difficulty selector */}
      <div className="flex gap-1.5 overflow-x-auto pb-2 mb-4">
        {(["beginner", "easy", "medium", "hard"] as DifficultyId[]).map((diff) => {
          const active = selectedDiff === diff;
          return (
            <button
              key={diff}
              type="button"
              onClick={() => setSelectedDiff(diff)}
              className="shrink-0 px-3.5 py-1.5 rounded-full text-xs font-bold border transition-colors"
              style={{
                backgroundColor: active ? "var(--accent-primary)" : "var(--surface)",
                borderColor: active ? "#E0B600" : "var(--border-subtle)",
                color: active ? "#101D32" : "var(--text-primary)",
              }}
            >
              {DIFFICULTY_CONFIGS[diff].label} ({DIFFICULTY_CONFIGS[diff].rows}×{DIFFICULTY_CONFIGS[diff].columns})
            </button>
          );
        })}
      </div>

      {errorMsg && (
        <div
          className="mb-4 p-3 rounded-xl text-xs font-semibold border"
          style={{
            backgroundColor: "var(--error-bg)",
            color: "var(--error)",
            borderColor: "var(--error)",
          }}
        >
          {errorMsg}
        </div>
      )}

      <div className="grid grid-cols-2 gap-2.5">
        {CATEGORIES.map((cat) => {
          const qCount = QUESTIONS.filter((q) => q.categoryId === cat.id).length;
          const busy = generatingId === cat.id;
          return (
            <button
              key={cat.id}
              type="button"
              disabled={generatingId !== null}
              onClick={() => handleStartCategory(cat.id, cat.name)}
              className="editorial-card rounded-xl p-3 text-left flex flex-col justify-between min-h-[82px] active:scale-[0.98] transition-transform disabled:opacity-60"
            >
              <div className="flex items-start justify-between gap-1">
                <span className="font-bold text-[13px] leading-snug">{cat.name}</span>
                {busy && <Sparkles className="w-3.5 h-3.5 shrink-0 text-[#D4A000] animate-spin" />}
              </div>
              <span className="text-[11px] mt-1.5" style={{ color: "var(--text-secondary)" }}>
                {busy ? "Yaradılır..." : `${qCount} sual`}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
