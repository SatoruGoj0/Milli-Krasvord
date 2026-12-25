"use client";

import React, { useMemo, useState } from "react";
import { CloudOff, Star, Trophy } from "lucide-react";
import { useAppStore } from "@/stores/useAppStore";
import { formatTimer } from "@/lib/localization/azerbaijani";
import { DIFFICULTY_CONFIGS } from "@/types/crossword";

type TabKey = "all" | "daily" | "time-attack";

export default function LeaderboardPage() {
  const completions = useAppStore((s) => s.completions);
  const [tab, setTab] = useState<TabKey>("all");

  const records = useMemo(() => {
    const list = Object.values(completions);
    const filtered =
      tab === "all" ? list : list.filter((r) => r.mode === tab);
    return filtered.sort((a, b) => b.bestScore - a.bestScore || a.bestTimeSeconds - b.bestTimeSeconds);
  }, [completions, tab]);

  const totalScore = useMemo(
    () => records.reduce((acc, r) => acc + r.bestScore, 0),
    [records]
  );

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-1">Reytinq və Rekordlar</h1>
      <div
        className="flex items-center gap-2 text-xs px-3 py-2 rounded-xl border mb-4"
        style={{
          backgroundColor: "var(--surface-muted)",
          borderColor: "var(--border-subtle)",
          color: "var(--text-secondary)",
        }}
      >
        <CloudOff className="w-4 h-4 shrink-0" />
        <span>
          Hazırda <strong>oflayn Android rejimindəsiniz</strong>. Qlobal reytinq Supabase qoşulduqda aktivləşəcək; aşağıda sizin real şəxsi rekordlarınız göstərilir.
        </span>
      </div>

      {/* Period/mode tabs */}
      <div className="grid grid-cols-3 gap-1.5 p-1 rounded-xl border mb-4" style={{ backgroundColor: "var(--surface-muted)", borderColor: "var(--border-subtle)" }}>
        {(
          [
            { id: "all", label: "Ümumi" },
            { id: "daily", label: "Günlük" },
            { id: "time-attack", label: "Vaxtla yarış" },
          ] as Array<{ id: TabKey; label: string }>
        ).map((t) => {
          const active = tab === t.id;
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => setTab(t.id)}
              className="h-9 rounded-lg text-xs font-bold transition-colors"
              style={{
                backgroundColor: active ? "var(--surface)" : "transparent",
                color: active ? "var(--text-primary)" : "var(--text-secondary)",
              }}
            >
              {t.label}
            </button>
          );
        })}
      </div>

      <div className="editorial-card rounded-xl p-4 mb-4 flex items-center justify-between">
        <div className="flex items-center gap-2.5">
          <Trophy className="w-6 h-6 text-[#D4A000]" />
          <div>
            <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
              Cəmi xal
            </div>
            <div className="text-xl font-bold tabular-nums">{totalScore}</div>
          </div>
        </div>
        <div className="text-right">
          <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
            Tamamlanmış
          </div>
          <div className="text-xl font-bold tabular-nums">{records.length}</div>
        </div>
      </div>

      {records.length === 0 ? (
        <div className="editorial-card rounded-xl p-6 text-center text-sm" style={{ color: "var(--text-secondary)" }}>
          Bu kateqoriyada hələ tamamlanmış krossvord yoxdur.
        </div>
      ) : (
        <div className="space-y-2">
          {records.map((r, idx) => (
            <div
              key={r.puzzleId}
              className="editorial-card rounded-xl px-3.5 py-3 flex items-center gap-3"
            >
              <span
                className="w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold shrink-0"
                style={{
                  backgroundColor: idx === 0 ? "var(--accent-primary)" : "var(--surface-muted)",
                  color: idx === 0 ? "#101D32" : "var(--text-primary)",
                }}
              >
                {idx + 1}
              </span>
              <div className="flex-1 min-w-0">
                <div className="text-sm font-bold truncate">{r.puzzleTitle}</div>
                <div className="text-[11px] flex items-center gap-2" style={{ color: "var(--text-secondary)" }}>
                  <span>{DIFFICULTY_CONFIGS[r.difficulty].label}</span>
                  <span>•</span>
                  <span>{formatTimer(r.bestTimeSeconds)}</span>
                </div>
              </div>
              <div className="text-right shrink-0">
                <div className="text-sm font-bold tabular-nums">{r.bestScore}</div>
                <div className="flex items-center justify-end gap-0.5 mt-0.5">
                  {[1, 2, 3].map((n) => (
                    <Star
                      key={n}
                      className={`w-3 h-3 ${n <= r.stars ? "fill-[#FFD000] text-[#D4A000]" : "text-gray-300"}`}
                    />
                  ))}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
