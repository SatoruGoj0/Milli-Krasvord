"use client";

import React, { useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowLeft,
  CheckCircle2,
  Download,
  Play,
  Plus,
  Search,
  Sparkles,
  Trash2,
} from "lucide-react";
import { QUESTIONS, searchQuestionsByPattern } from "@/data/questions";
import { CATEGORIES } from "@/data/categories";
import { generateCrossword } from "@/lib/crossword/generator/solver";
import { validatePuzzle } from "@/lib/crossword/validator";
import {
  DIFFICULTY_CONFIGS,
  type CrosswordPuzzle,
  type DifficultyId,
} from "@/types/crossword";
import { useAppStore } from "@/stores/useAppStore";

export default function AdminConstructorPage() {
  const router = useRouter();
  const saveCustomPuzzle = useAppStore((s) => s.saveCustomPuzzle);
  const customPuzzles = useAppStore((s) => s.customPuzzles);

  const [tab, setTab] = useState<"generator" | "questions">("generator");
  const [title, setTitle] = useState("Yeni Xüsusi Krossvord");
  const [difficulty, setDifficulty] = useState<DifficultyId>("easy");
  const [categoryId, setCategoryId] = useState<string>("all");
  const [draft, setDraft] = useState<CrosswordPuzzle | null>(null);
  const [genError, setGenError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Question DB search state
  const [pattern, setPattern] = useState("");
  const [query, setQuery] = useState("");
  const [qCategory, setQCategory] = useState("all");

  const validation = useMemo(() => (draft ? validatePuzzle(draft) : null), [draft]);

  const filteredQuestions = useMemo(() => {
    return searchQuestionsByPattern(pattern, {
      categoryId: qCategory,
      query,
    }).slice(0, 60);
  }, [pattern, qCategory, query]);

  const handleGenerate = () => {
    setGenError(null);
    setBusy(true);
    setTimeout(() => {
      const seed = Math.floor(Date.now() % 1000000);
      const res = generateCrossword({
        puzzleId: `custom_${seed}`,
        title: title.trim() || "Xüsusi Krossvord",
        difficulty,
        seed,
        questions: QUESTIONS,
        preferredCategoryIds: categoryId !== "all" ? [categoryId] : undefined,
        maxBacktracks: 25000,
        timeBudgetMs: 4000,
      });
      setBusy(false);
      if (res.success && res.puzzle) {
        setDraft(res.puzzle);
      } else {
        setGenError(res.error ?? "Krossvord yaradıla bilmədi.");
      }
    }, 30);
  };

  const handlePublish = () => {
    if (!draft || !validation?.isValid) return;
    saveCustomPuzzle({ ...draft, title: title.trim() || draft.title, isCustom: true });
    router.push(`/play/?id=${encodeURIComponent(draft.id)}&mode=classic`);
  };

  const handleExportJson = () => {
    if (!draft) return;
    const blob = new Blob([JSON.stringify(draft, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `${draft.id}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImportJson = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text) as CrosswordPuzzle;
      setDraft(parsed);
      setTitle(parsed.title);
      setGenError(null);
    } catch {
      setGenError("JSON faylı oxunmadı.");
    }
  };

  const handleRemoveWord = (wordId: string) => {
    if (!draft) return;
    setDraft({
      ...draft,
      words: draft.words.filter((w) => w.id !== wordId),
    });
  };

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-10 safe-top">
      <header className="flex items-center justify-between mb-4">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => router.push("/")}
            aria-label="Ana səhifə"
            className="w-9 h-9 -ml-1.5 flex items-center justify-center rounded-lg"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-editorial text-xl font-bold">Konstruktor</h1>
        </div>
        <span className="text-[11px] font-bold px-2 py-0.5 rounded-full" style={{ backgroundColor: "var(--surface-muted)", color: "var(--text-secondary)" }}>
          Yerli rejim
        </span>
      </header>

      {/* Tabs */}
      <div className="grid grid-cols-2 gap-1.5 p-1 rounded-xl border mb-4" style={{ backgroundColor: "var(--surface-muted)", borderColor: "var(--border-subtle)" }}>
        <button
          type="button"
          onClick={() => setTab("generator")}
          className="h-9 rounded-lg text-xs font-bold"
          style={{
            backgroundColor: tab === "generator" ? "var(--surface)" : "transparent",
          }}
        >
          Krossvord yarat
        </button>
        <button
          type="button"
          onClick={() => setTab("questions")}
          className="h-9 rounded-lg text-xs font-bold"
          style={{
            backgroundColor: tab === "questions" ? "var(--surface)" : "transparent",
          }}
        >
          Sual bazası ({QUESTIONS.length})
        </button>
      </div>

      {tab === "generator" ? (
        <div className="space-y-4">
          <div className="editorial-card rounded-2xl p-4 space-y-3">
            <div>
              <label className="text-xs font-bold block mb-1" style={{ color: "var(--text-secondary)" }}>
                Krossvordun adı
              </label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="w-full h-10 px-3 rounded-xl border text-sm"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <label className="text-xs font-bold block mb-1" style={{ color: "var(--text-secondary)" }}>
                  Ölçü / çətinlik
                </label>
                <select
                  value={difficulty}
                  onChange={(e) => setDifficulty(e.target.value as DifficultyId)}
                  className="w-full h-10 px-2.5 rounded-xl border text-sm"
                  style={{
                    backgroundColor: "var(--surface-muted)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                >
                  {(["beginner", "easy", "medium", "hard", "expert", "master"] as DifficultyId[]).map((d) => (
                    <option key={d} value={d}>
                      {DIFFICULTY_CONFIGS[d].label} ({DIFFICULTY_CONFIGS[d].rows}×{DIFFICULTY_CONFIGS[d].columns})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-xs font-bold block mb-1" style={{ color: "var(--text-secondary)" }}>
                  Mövzu
                </label>
                <select
                  value={categoryId}
                  onChange={(e) => setCategoryId(e.target.value)}
                  className="w-full h-10 px-2.5 rounded-xl border text-sm"
                  style={{
                    backgroundColor: "var(--surface-muted)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                >
                  <option value="all">Qarışıq (hamısı)</option>
                  {CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <button
              type="button"
              disabled={busy}
              onClick={handleGenerate}
              className="w-full h-11 rounded-xl font-bold text-sm flex items-center justify-center gap-2 text-[#101D32]"
              style={{ backgroundColor: "var(--accent-primary)" }}
            >
              <Sparkles className={`w-4 h-4 ${busy ? "animate-spin" : ""}`} />
              {busy ? "Generasiya olunur..." : "Avtomatik generasiya et"}
            </button>

            <label className="block text-center text-xs font-semibold cursor-pointer py-1" style={{ color: "var(--text-secondary)" }}>
              <input type="file" accept=".json" onChange={handleImportJson} className="hidden" />
              və ya JSON fayldan idxal et
            </label>
          </div>

          {genError && (
            <div className="p-3 rounded-xl text-xs font-semibold border" style={{ backgroundColor: "var(--error-bg)", color: "var(--error)", borderColor: "var(--error)" }}>
              {genError}
            </div>
          )}

          {draft && validation && (
            <div className="editorial-card rounded-2xl p-4 space-y-3">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-bold text-sm">{draft.title}</div>
                  <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
                    {draft.rows}×{draft.columns} • {draft.words.length} söz
                  </div>
                </div>
                <span
                  className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-bold"
                  style={{
                    backgroundColor: validation.isValid ? "var(--success-bg)" : "var(--error-bg)",
                    color: validation.isValid ? "var(--success)" : "var(--error)",
                  }}
                >
                  <CheckCircle2 className="w-3.5 h-3.5" />
                  {validation.isValid ? "Etibarlıdır" : `${validation.errors.length} xəta`}
                </span>
              </div>

              {!validation.isValid && (
                <div className="text-xs space-y-1 p-2.5 rounded-lg" style={{ backgroundColor: "var(--error-bg)", color: "var(--error)" }}>
                  {validation.errors.slice(0, 5).map((err, i) => (
                    <div key={i}>• {err.message}</div>
                  ))}
                </div>
              )}

              <div className="max-h-52 overflow-y-auto space-y-1.5 pr-1">
                {draft.words.map((w) => (
                  <div
                    key={w.id}
                    className="flex items-center justify-between gap-2 px-2.5 py-2 rounded-lg text-xs"
                    style={{ backgroundColor: "var(--surface-muted)" }}
                  >
                    <div className="min-w-0">
                      <span className="font-editorial font-bold">{w.answer}</span>
                      <span className="ml-2" style={{ color: "var(--text-secondary)" }}>
                        ({w.arrowType}) — {w.shortClue}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleRemoveWord(w.id)}
                      aria-label="Sözü sil"
                      className="text-red-500 shrink-0"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>

              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={handleExportJson}
                  className="h-10 rounded-xl border text-xs font-bold flex items-center justify-center gap-1.5"
                  style={{ borderColor: "var(--border-subtle)" }}
                >
                  <Download className="w-4 h-4" />
                  JSON yüklə
                </button>
                <button
                  type="button"
                  disabled={!validation.isValid}
                  onClick={handlePublish}
                  className="h-10 rounded-xl text-xs font-bold flex items-center justify-center gap-1.5 text-[#101D32] disabled:opacity-50"
                  style={{ backgroundColor: "var(--accent-primary)" }}
                >
                  <Play className="w-3.5 h-3.5 fill-[#101D32]" />
                  Yayınla və oyna
                </button>
              </div>
            </div>
          )}

          {customPuzzles.length > 0 && (
            <div className="editorial-card rounded-2xl p-4">
              <div className="text-xs font-bold uppercase tracking-wider mb-2" style={{ color: "var(--text-secondary)" }}>
                Saxlanılmış krossvordlar ({customPuzzles.length})
              </div>
              <div className="space-y-1.5">
                {customPuzzles.slice(0, 5).map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => router.push(`/play/?id=${encodeURIComponent(p.id)}&mode=classic`)}
                    className="w-full text-left px-3 py-2 rounded-lg text-xs font-semibold flex items-center justify-between"
                    style={{ backgroundColor: "var(--surface-muted)" }}
                  >
                    <span className="truncate">{p.title}</span>
                    <Plus className="w-3.5 h-3.5 rotate-45 opacity-40" />
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      ) : (
        <div className="space-y-3">
          <div className="editorial-card rounded-2xl p-3.5 space-y-2.5">
            <div className="grid grid-cols-2 gap-2">
              <input
                type="text"
                placeholder="Şablon: B_K_"
                value={pattern}
                onChange={(e) => setPattern(e.target.value)}
                className="h-9 px-2.5 rounded-lg border text-sm font-editorial uppercase"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
              <select
                value={qCategory}
                onChange={(e) => setQCategory(e.target.value)}
                className="h-9 px-2 rounded-lg border text-xs"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              >
                <option value="all">Bütün mövzular</option>
                {CATEGORIES.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="relative">
              <Search className="w-4 h-4 absolute left-2.5 top-2.5 opacity-50" />
              <input
                type="text"
                placeholder="Sual və ya cavab axtar..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                className="w-full h-9 pl-8 pr-3 rounded-lg border text-sm"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </div>
          </div>

          <div className="space-y-1.5">
            {filteredQuestions.map((q) => (
              <div key={q.id} className="editorial-card rounded-xl px-3.5 py-2.5 flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="font-editorial font-bold text-sm">{q.normalizedAnswer}</div>
                  <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
                    {q.fullClue}
                  </div>
                </div>
                <span className="shrink-0 text-[10px] font-bold px-2 py-0.5 rounded-full" style={{ backgroundColor: "var(--surface-muted)", color: "var(--text-secondary)" }}>
                  {q.length} hərf
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
