"use client";

import React from "react";
import Link from "next/link";
import { Check, Star, Trash2 } from "lucide-react";
import { DIFFICULTY_CONFIGS, DIFFICULTY_ORDER } from "@/types/crossword";
import { useAppStore } from "@/stores/useAppStore";
import { calculateProgress } from "@/lib/crossword/engine";

export default function LevelsPage() {
  const getAllPuzzles = useAppStore((s) => s.getAllPuzzles);
  const completions = useAppStore((s) => s.completions);
  const sessions = useAppStore((s) => s.sessions);
  const customPuzzles = useAppStore((s) => s.customPuzzles);
  const deleteCustomPuzzle = useAppStore((s) => s.deleteCustomPuzzle);

  const allPuzzles = getAllPuzzles();
  const builtIn = allPuzzles.filter((p) => !p.isCustom);

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-1">Səviyyələr</h1>
      <p className="text-sm mb-5" style={{ color: "var(--text-secondary)" }}>
        {allPuzzles.length} təsdiqlənmiş skandinav krossvordu
      </p>

      {DIFFICULTY_ORDER.map((diffId) => {
        const items = builtIn.filter((p) => p.difficulty === diffId);
        if (items.length === 0) return null;
        const cfg = DIFFICULTY_CONFIGS[diffId];

        return (
          <section key={diffId} className="mb-6">
            <div className="flex items-baseline justify-between mb-2.5">
              <h2 className="font-bold text-base">{cfg.label}</h2>
              <span className="text-xs font-medium" style={{ color: "var(--text-secondary)" }}>
                {cfg.rows}×{cfg.columns} • {items.length} səviyyə
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              {items.map((p) => {
                const done = completions[p.id];
                const session = sessions[p.id];
                const pct =
                  session && !session.isCompleted
                    ? calculateProgress(p, session).fillPercent
                    : 0;

                return (
                  <Link
                    key={p.id}
                    href={`/play/?id=${encodeURIComponent(p.id)}&mode=classic`}
                    className="editorial-card rounded-xl p-3 flex flex-col justify-between min-h-[88px] active:scale-[0.98] transition-transform"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <span className="font-editorial font-bold text-base leading-tight">
                        {p.levelNumber ? `Səviyyə ${p.levelNumber}` : p.title}
                      </span>
                      {done && (
                        <span
                          className="w-5 h-5 rounded-full flex items-center justify-center shrink-0"
                          style={{ backgroundColor: "var(--success)", color: "#fff" }}
                        >
                          <Check className="w-3 h-3" strokeWidth={3} />
                        </span>
                      )}
                    </div>

                    <div className="mt-2">
                      {done ? (
                        <div className="flex items-center gap-0.5">
                          {[1, 2, 3].map((n) => (
                            <Star
                              key={n}
                              className={`w-3.5 h-3.5 ${n <= done.stars ? "fill-[#FFD000] text-[#D4A000]" : "text-gray-300"}`}
                            />
                          ))}
                          <span className="ml-auto text-[11px] font-semibold tabular-nums" style={{ color: "var(--text-secondary)" }}>
                            {done.bestScore} xal
                          </span>
                        </div>
                      ) : pct > 0 ? (
                        <div>
                          <div className="text-[11px] font-semibold mb-1" style={{ color: "var(--text-secondary)" }}>
                            Davam: {pct}%
                          </div>
                          <div className="h-1.5 rounded-full overflow-hidden" style={{ backgroundColor: "var(--surface-muted)" }}>
                            <div
                              className="h-full rounded-full"
                              style={{ width: `${pct}%`, backgroundColor: "var(--accent-primary)" }}
                            />
                          </div>
                        </div>
                      ) : (
                        <span className="text-[11px] font-medium" style={{ color: "var(--text-secondary)" }}>
                          {p.words.length} söz
                        </span>
                      )}
                    </div>
                  </Link>
                );
              })}
            </div>
          </section>
        );
      })}

      {customPuzzles.length > 0 && (
        <section className="mb-6">
          <h2 className="font-bold text-base mb-2.5">Yaradılmış krossvordlar</h2>
          <div className="space-y-2">
            {customPuzzles.map((p) => (
              <div key={p.id} className="editorial-card rounded-xl p-3 flex items-center justify-between gap-2">
                <Link
                  href={`/play/?id=${encodeURIComponent(p.id)}&mode=classic`}
                  className="flex-1 min-w-0"
                >
                  <div className="font-bold text-sm truncate">{p.title}</div>
                  <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
                    {p.rows}×{p.columns} • {p.words.length} söz
                  </div>
                </Link>
                <button
                  type="button"
                  onClick={() => deleteCustomPuzzle(p.id)}
                  aria-label="Sil"
                  className="w-8 h-8 rounded-lg flex items-center justify-center"
                  style={{ backgroundColor: "var(--error-bg)", color: "var(--error)" }}
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
