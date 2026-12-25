"use client";

import React, { useMemo, useState } from "react";
import Link from "next/link";
import { Award, Coins, Edit3, Flame, Star } from "lucide-react";
import { useAppStore } from "@/stores/useAppStore";
import { formatTimer } from "@/lib/localization/azerbaijani";
import { ACHIEVEMENTS } from "@/data/achievements";

export default function ProfilePage() {
  const profile = useAppStore((s) => s.profile);
  const wallet = useAppStore((s) => s.wallet);
  const completions = useAppStore((s) => s.completions);
  const achievements = useAppStore((s) => s.achievements);
  const updateProfile = useAppStore((s) => s.updateProfile);

  const [editing, setEditing] = useState(false);
  const [nameInput, setNameInput] = useState(profile.displayName);

  const records = useMemo(() => Object.values(completions), [completions]);
  const totalScore = records.reduce((a, r) => a + r.bestScore, 0);
  const totalStars = records.reduce((a, r) => a + r.stars, 0);
  const avgTime =
    records.length > 0
      ? Math.round(records.reduce((a, r) => a + r.bestTimeSeconds, 0) / records.length)
      : 0;
  const fastest =
    records.length > 0 ? Math.min(...records.map((r) => r.bestTimeSeconds)) : 0;
  const totalMistakes = records.reduce((a, r) => a + r.mistakes, 0);
  const totalWords = records.reduce((a, r) => a + r.totalWords, 0);
  const accuracy =
    totalWords > 0
      ? Math.max(0, Math.round((1 - totalMistakes / (totalWords * 4)) * 100))
      : 100;

  const handleSaveName = () => {
    const trimmed = nameInput.trim();
    if (!trimmed) return;
    const initials = trimmed
      .split(/\s+/)
      .slice(0, 2)
      .map((p) => p[0]?.toLocaleUpperCase("az-AZ") ?? "")
      .join("");
    updateProfile({
      displayName: trimmed,
      avatarInitials: initials || "SX",
    });
    setEditing(false);
  };

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-4">Profil və Statistika</h1>

      {/* Profile Header Card */}
      <section className="editorial-card rounded-2xl p-4 mb-4 flex items-center gap-3.5">
        <div
          className="w-14 h-14 rounded-2xl flex items-center justify-center font-editorial font-bold text-xl text-[#FFD000] shrink-0"
          style={{ backgroundColor: profile.avatarColor }}
        >
          {profile.avatarInitials}
        </div>
        <div className="flex-1 min-w-0">
          {editing ? (
            <div className="flex gap-2">
              <input
                type="text"
                value={nameInput}
                onChange={(e) => setNameInput(e.target.value)}
                maxLength={24}
                className="flex-1 min-w-0 h-9 px-2.5 rounded-lg border text-sm"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
              <button
                type="button"
                onClick={handleSaveName}
                className="px-3 h-9 rounded-lg text-xs font-bold text-[#101D32]"
                style={{ backgroundColor: "var(--accent-primary)" }}
              >
                Saxla
              </button>
            </div>
          ) : (
            <div className="flex items-center gap-2">
              <h2 className="font-bold text-lg truncate">{profile.displayName}</h2>
              <button
                type="button"
                onClick={() => {
                  setNameInput(profile.displayName);
                  setEditing(true);
                }}
                aria-label="Adı dəyiş"
                className="p-1 rounded-md opacity-70 hover:opacity-100"
              >
                <Edit3 className="w-4 h-4" />
              </button>
            </div>
          )}
          <div className="text-xs mt-0.5 flex items-center gap-2" style={{ color: "var(--text-secondary)" }}>
            <span className="inline-flex items-center gap-1">
              <Coins className="w-3.5 h-3.5 text-[#D4A000]" />
              {wallet.balance} qızıl
            </span>
            <span>•</span>
            <span className="inline-flex items-center gap-1">
              <Flame className="w-3.5 h-3.5 text-[#E67E00]" />
              {profile.currentStreak} gün
            </span>
          </div>
        </div>
      </section>

      {/* Stats Grid */}
      <section className="grid grid-cols-2 gap-2.5 mb-4">
        {[
          { label: "Ümumi xal", value: totalScore },
          { label: "Bitmiş krossvord", value: records.length },
          { label: "Orta vaxt", value: avgTime > 0 ? formatTimer(avgTime) : "—" },
          { label: "Ən sürətli", value: fastest > 0 ? formatTimer(fastest) : "—" },
          { label: "Dəqiqlik", value: records.length > 0 ? `${accuracy}%` : "—" },
          { label: "Qazanılmış ulduz", value: totalStars, icon: true },
        ].map((st) => (
          <div key={st.label} className="editorial-card rounded-xl p-3">
            <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              {st.label}
            </div>
            <div className="text-lg font-bold tabular-nums mt-0.5 flex items-center gap-1">
              {st.icon && <Star className="w-4 h-4 fill-[#FFD000] text-[#D4A000]" />}
              {st.value}
            </div>
          </div>
        ))}
      </section>

      {/* Achievements shortcut */}
      <Link
        href="/achievements/"
        className="editorial-card rounded-xl p-4 flex items-center justify-between mb-5"
      >
        <div className="flex items-center gap-3">
          <Award className="w-5 h-5 text-[#D4A000]" />
          <div>
            <div className="font-bold text-sm">Nailiyyətlər</div>
            <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
              {Object.keys(achievements).length} / {ACHIEVEMENTS.length} açılıb
            </div>
          </div>
        </div>
        <span className="text-xs font-bold" style={{ color: "var(--text-secondary)" }}>
          Bax →
        </span>
      </Link>

      {/* Wallet History */}
      <h3 className="font-bold text-base mb-2.5">Qızıl tarixçəsi</h3>
      <div className="space-y-2">
        {wallet.transactions.slice(0, 12).map((tx) => (
          <div key={tx.id} className="editorial-card rounded-xl px-3.5 py-2.5 flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className="text-xs font-semibold truncate">{tx.reason}</div>
              <div className="text-[10px]" style={{ color: "var(--text-secondary)" }}>
                {new Date(tx.timestamp).toLocaleString("az-AZ")}
              </div>
            </div>
            <span
              className="text-sm font-bold tabular-nums shrink-0"
              style={{ color: tx.amount >= 0 ? "var(--success)" : "var(--error)" }}
            >
              {tx.amount >= 0 ? `+${tx.amount}` : tx.amount}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}
