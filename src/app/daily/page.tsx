"use client";

import React, { useMemo } from "react";
import Link from "next/link";
import { Calendar, CheckCircle2, Coins, Flame, Play } from "lucide-react";
import { useAppStore } from "@/stores/useAppStore";
import {
  formatBakuDate,
  formatBakuReadableDate,
  formatTimer,
} from "@/lib/localization/azerbaijani";

export default function DailyPage() {
  const profile = useAppStore((s) => s.profile);
  const dailyHistory = useAppStore((s) => s.dailyHistory);
  const getDailyPuzzle = useAppStore((s) => s.getDailyPuzzle);

  const today = formatBakuDate();
  const readable = formatBakuReadableDate();
  const puzzle = useMemo(() => getDailyPuzzle(today), [getDailyPuzzle, today]);
  const todayDone = dailyHistory[today];

  const historyList = Object.entries(dailyHistory)
    .sort((a, b) => b[0].localeCompare(a[0]))
    .slice(0, 14);

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-1">Günün krossvordu</h1>
      <p className="text-sm mb-5" style={{ color: "var(--text-secondary)" }}>
        {readable} • Bakı vaxtı (Asia/Baku)
      </p>

      <section
        className="rounded-2xl border p-5 mb-5"
        style={{
          backgroundColor: "var(--surface)",
          borderColor: todayDone ? "var(--success)" : "var(--border-subtle)",
        }}
      >
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            <div
              className="w-12 h-12 rounded-xl flex items-center justify-center"
              style={{
                backgroundColor: todayDone ? "var(--success-bg)" : "var(--active-word)",
                color: todayDone ? "var(--success)" : "#101D32",
              }}
            >
              {todayDone ? <CheckCircle2 className="w-6 h-6" /> : <Calendar className="w-6 h-6" />}
            </div>
            <div>
              <h2 className="font-editorial text-xl font-bold">
                {puzzle.rows}×{puzzle.columns} Krossvord
              </h2>
              <p className="text-xs" style={{ color: "var(--text-secondary)" }}>
                {puzzle.words.length} söz • {todayDone ? "Bu gün tamamlanıb" : "Mükafat: +50 qızıl"}
              </p>
            </div>
          </div>
          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-bold text-[#101D32]" style={{ backgroundColor: "var(--accent-primary)" }}>
            <Coins className="w-3.5 h-3.5" />
            50
          </span>
        </div>

        <Link
          href={`/play/?id=${encodeURIComponent(puzzle.id)}&mode=daily`}
          className="w-full h-12 rounded-xl font-bold flex items-center justify-center gap-2 text-[#101D32]"
          style={{ backgroundColor: "var(--accent-primary)" }}
        >
          <Play className="w-4 h-4 fill-[#101D32]" />
          {todayDone ? "Yenidən oyna" : "Bu günkü oyunu başlat"}
        </Link>
      </section>

      <div className="grid grid-cols-2 gap-3 mb-5">
        <div className="editorial-card rounded-xl p-4 text-center">
          <Flame className="w-5 h-5 mx-auto text-[#E67E00] mb-1" />
          <div className="text-2xl font-bold tabular-nums">{profile.currentStreak}</div>
          <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
            Cari seriya
          </div>
        </div>
        <div className="editorial-card rounded-xl p-4 text-center">
          <Coins className="w-5 h-5 mx-auto text-[#D4A000] mb-1" />
          <div className="text-2xl font-bold tabular-nums">{profile.bestStreak}</div>
          <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
            Ən uzun seriya
          </div>
        </div>
      </div>

      <h3 className="font-bold text-base mb-2.5">Tamamlanma tarixçəsi</h3>
      {historyList.length === 0 ? (
        <div className="editorial-card rounded-xl p-5 text-center text-sm" style={{ color: "var(--text-secondary)" }}>
          Hələlik gündəlik krossvord tamamlanmayıb. İlk seriyanı bu gün başla!
        </div>
      ) : (
        <div className="space-y-2">
          {historyList.map(([dateKey, item]) => (
            <div key={dateKey} className="editorial-card rounded-xl px-4 py-3 flex items-center justify-between">
              <div>
                <div className="text-sm font-bold">{dateKey}</div>
                <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
                  Vaxt: {formatTimer(item.timeSeconds)}
                </div>
              </div>
              <span className="text-sm font-bold tabular-nums" style={{ color: "var(--success)" }}>
                {item.score} xal
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
