"use client";

import React, { useMemo } from "react";
import Link from "next/link";
import {
  Award,
  BookOpen,
  Calendar,
  Coins,
  Flame,
  LayoutGrid,
  Play,
  Settings,
  Star,
  Timer,
  Wrench,
} from "lucide-react";
import { SoxzanaLogo } from "@/components/brand/SoxzanaLogo";
import { useAppStore } from "@/stores/useAppStore";
import { calculateProgress } from "@/lib/crossword/engine";
import { formatBakuDate } from "@/lib/localization/azerbaijani";

export default function HomePage() {
  const hydrated = useAppStore((s) => s.hydrated);
  const profile = useAppStore((s) => s.profile);
  const coins = useAppStore((s) => s.wallet.balance);
  const sessions = useAppStore((s) => s.sessions);
  const completions = useAppStore((s) => s.completions);
  const dailyHistory = useAppStore((s) => s.dailyHistory);
  const lastActivePuzzleId = useAppStore((s) => s.lastActivePuzzleId);
  const getAllPuzzles = useAppStore((s) => s.getAllPuzzles);
  const getPuzzleById = useAppStore((s) => s.getPuzzleById);
  const getDailyPuzzle = useAppStore((s) => s.getDailyPuzzle);

  const allPuzzles = getAllPuzzles();
  const todayBaku = formatBakuDate();
  const isDailyDone = Boolean(dailyHistory[todayBaku]);
  const dailyPuzzle = useMemo(() => getDailyPuzzle(todayBaku), [getDailyPuzzle, todayBaku]);

  // Determine resume target or next unsolved level
  const unfinishedSession = useMemo(() => {
    if (lastActivePuzzleId && sessions[lastActivePuzzleId] && !sessions[lastActivePuzzleId]!.isCompleted) {
      return sessions[lastActivePuzzleId]!;
    }
    return Object.values(sessions).find((s) => !s.isCompleted) ?? null;
  }, [lastActivePuzzleId, sessions]);

  const activePuzzle = unfinishedSession ? getPuzzleById(unfinishedSession.puzzleId) : null;
  const activeProgress =
    activePuzzle && unfinishedSession
      ? calculateProgress(activePuzzle, unfinishedSession)
      : null;

  const nextUnsolved = useMemo(() => {
    return allPuzzles.find((p) => !completions[p.id]) ?? allPuzzles[0];
  }, [allPuzzles, completions]);

  const totalStars = useMemo(
    () => Object.values(completions).reduce((acc, r) => acc + r.stars, 0),
    [completions]
  );
  const completedCount = Object.keys(completions).length;

  const primaryHref = unfinishedSession && activePuzzle
    ? `/play/?id=${encodeURIComponent(activePuzzle.id)}&mode=${unfinishedSession.mode}`
    : nextUnsolved
      ? `/play/?id=${encodeURIComponent(nextUnsolved.id)}&mode=classic`
      : "/levels/";

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-3 pb-6 safe-top">
      {/* Header */}
      <header className="flex items-center justify-between mb-5">
        <SoxzanaLogo size="md" />
        <div className="flex items-center gap-2">
          <Link
            href="/profile/"
            className="inline-flex items-center gap-1.5 px-2.5 h-9 rounded-full border text-sm font-bold tabular-nums"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <Coins className="w-4 h-4 text-[#D4A000]" />
            {coins}
          </Link>
          <Link
            href="/settings/"
            aria-label="Parametrlər"
            className="w-9 h-9 rounded-full border flex items-center justify-center"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <Settings className="w-[18px] h-[18px]" />
          </Link>
        </div>
      </header>

      {/* Hero Primary Card */}
      <section
        className="rounded-2xl border p-5 mb-4"
        style={{
          backgroundColor: "var(--surface)",
          borderColor: "var(--border-subtle)",
        }}
      >
        <div className="flex items-center justify-between mb-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider" style={{ color: "var(--text-secondary)" }}>
              {unfinishedSession ? "Yarımçıq oyun var" : "Hazırsınız?"}
            </p>
            <h1 className="font-editorial text-2xl font-bold mt-0.5">
              {unfinishedSession && activePuzzle
                ? activePuzzle.title
                : nextUnsolved?.title ?? "SözXana"}
            </h1>
          </div>
          <div
            className="w-12 h-12 rounded-xl flex items-center justify-center font-editorial font-bold text-2xl text-[#101D32] shrink-0"
            style={{ backgroundColor: "var(--accent-primary)" }}
          >
            Ə
          </div>
        </div>

        {activeProgress && (
          <div className="mb-4">
            <div className="flex items-center justify-between text-xs font-semibold mb-1" style={{ color: "var(--text-secondary)" }}>
              <span>Tamamlanma</span>
              <span className="tabular-nums">{activeProgress.fillPercent}%</span>
            </div>
            <div
              className="h-2 rounded-full overflow-hidden"
              style={{ backgroundColor: "var(--surface-muted)" }}
            >
              <div
                className="h-full rounded-full"
                style={{
                  width: `${activeProgress.fillPercent}%`,
                  backgroundColor: "var(--accent-primary)",
                }}
              />
            </div>
          </div>
        )}

        <Link
          href={primaryHref}
          className="w-full h-12 rounded-xl font-bold text-[15px] flex items-center justify-center gap-2 text-[#101D32] active:scale-[0.99] transition-transform"
          style={{ backgroundColor: "var(--accent-primary)" }}
        >
          <Play className="w-4 h-4 fill-[#101D32]" />
          {hydrated && unfinishedSession ? "Davam et" : "Oyuna başla"}
        </Link>
      </section>

      {/* Compact Stats Strip */}
      <section className="grid grid-cols-3 gap-2.5 mb-4">
        <div className="editorial-card rounded-xl p-3 text-center">
          <div className="flex items-center justify-center gap-1 text-lg font-bold tabular-nums">
            <Flame className="w-4 h-4 text-[#E67E00]" />
            {profile.currentStreak}
          </div>
          <div className="text-[11px] font-medium" style={{ color: "var(--text-secondary)" }}>
            Günlük seriya
          </div>
        </div>
        <div className="editorial-card rounded-xl p-3 text-center">
          <div className="flex items-center justify-center gap-1 text-lg font-bold tabular-nums">
            <Star className="w-4 h-4 fill-[#FFD000] text-[#D4A000]" />
            {totalStars}
          </div>
          <div className="text-[11px] font-medium" style={{ color: "var(--text-secondary)" }}>
            Ulduzlar
          </div>
        </div>
        <div className="editorial-card rounded-xl p-3 text-center">
          <div className="text-lg font-bold tabular-nums">
            {completedCount}/{allPuzzles.length}
          </div>
          <div className="text-[11px] font-medium" style={{ color: "var(--text-secondary)" }}>
            Bitmiş səviyyə
          </div>
        </div>
      </section>

      {/* Daily Crossword Banner */}
      <Link
        href={`/daily/`}
        className="flex items-center justify-between p-4 rounded-2xl border mb-4 active:scale-[0.99] transition-transform"
        style={{
          backgroundColor: isDailyDone ? "var(--success-bg)" : "var(--surface)",
          borderColor: isDailyDone ? "var(--success)" : "var(--border-subtle)",
        }}
      >
        <div className="flex items-center gap-3">
          <div
            className="w-11 h-11 rounded-xl flex items-center justify-center shrink-0"
            style={{
              backgroundColor: isDailyDone ? "var(--success)" : "var(--active-word)",
              color: isDailyDone ? "#FFFFFF" : "#101D32",
            }}
          >
            <Calendar className="w-5 h-5" />
          </div>
          <div>
            <div className="font-bold text-[15px]">Günün krossvordu</div>
            <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
              {isDailyDone
                ? "Bu gün tamamlanıb ✓"
                : `${dailyPuzzle.rows}×${dailyPuzzle.columns} • +50 qızıl mükafat`}
            </div>
          </div>
        </div>
        <span
          className="text-xs font-bold px-2.5 py-1 rounded-full shrink-0"
          style={{
            backgroundColor: isDailyDone ? "transparent" : "var(--accent-primary)",
            color: isDailyDone ? "var(--success)" : "#101D32",
          }}
        >
          {isDailyDone ? "Hazır" : "Oyna"}
        </span>
      </Link>

      {/* Mode Grid */}
      <section className="grid grid-cols-2 gap-2.5">
        <Link
          href="/levels/"
          className="editorial-card rounded-2xl p-4 flex flex-col gap-2 active:scale-[0.99] transition-transform"
        >
          <LayoutGrid className="w-5 h-5" style={{ color: "var(--text-primary)" }} />
          <div>
            <div className="font-bold text-sm">Səviyyələr</div>
            <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              {allPuzzles.length} krossvord
            </div>
          </div>
        </Link>

        <Link
          href="/categories/"
          className="editorial-card rounded-2xl p-4 flex flex-col gap-2 active:scale-[0.99] transition-transform"
        >
          <BookOpen className="w-5 h-5" style={{ color: "var(--text-primary)" }} />
          <div>
            <div className="font-bold text-sm">Kateqoriyalar</div>
            <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              20 mövzu, yeni generator
            </div>
          </div>
        </Link>

        <Link
          href={`/play/?id=${encodeURIComponent(nextUnsolved?.id ?? "lvl_001")}&mode=time-attack`}
          className="editorial-card rounded-2xl p-4 flex flex-col gap-2 active:scale-[0.99] transition-transform"
        >
          <Timer className="w-5 h-5" style={{ color: "var(--text-primary)" }} />
          <div>
            <div className="font-bold text-sm">Vaxtla yarış</div>
            <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              Gerisayım rejimi
            </div>
          </div>
        </Link>

        <Link
          href="/achievements/"
          className="editorial-card rounded-2xl p-4 flex flex-col gap-2 active:scale-[0.99] transition-transform"
        >
          <Award className="w-5 h-5" style={{ color: "var(--text-primary)" }} />
          <div>
            <div className="font-bold text-sm">Nailiyyətlər</div>
            <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              Nişanlar və bonuslar
            </div>
          </div>
        </Link>
      </section>

      {/* Visual Constructor entry */}
      <Link
        href="/admin/"
        className="mt-3 editorial-card rounded-xl px-4 py-3 flex items-center justify-between active:scale-[0.99]"
      >
        <div className="flex items-center gap-2.5">
          <Wrench className="w-4 h-4" style={{ color: "var(--text-secondary)" }} />
          <span className="text-sm font-semibold">Konstruktor və Sual bazası</span>
        </div>
        <span className="text-xs font-semibold" style={{ color: "var(--text-secondary)" }}>
          Aç →
        </span>
      </Link>
    </div>
  );
}
