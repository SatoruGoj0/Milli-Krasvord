"use client";

import React from "react";
import { BookOpen, Coins, Crown, Eye, Flame, Footprints, Shield, Star, Zap } from "lucide-react";
import { ACHIEVEMENTS } from "@/data/achievements";
import { useAppStore } from "@/stores/useAppStore";

const ICONS = {
  footprints: Footprints,
  crown: Crown,
  zap: Zap,
  eye: Eye,
  shield: Shield,
  flame: Flame,
  book: BookOpen,
  star: Star,
};

export default function AchievementsPage() {
  const unlockedMap = useAppStore((s) => s.achievements);

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-6 safe-top">
      <h1 className="font-editorial text-2xl font-bold mb-1">Nailiyyətlər</h1>
      <p className="text-sm mb-5" style={{ color: "var(--text-secondary)" }}>
        {Object.keys(unlockedMap).length} / {ACHIEVEMENTS.length} nişan qazanılıb
      </p>

      <div className="space-y-2.5">
        {ACHIEVEMENTS.map((ach) => {
          const unlocked = Boolean(unlockedMap[ach.id]);
          const Icon = ICONS[ach.icon];
          return (
            <div
              key={ach.id}
              className={`editorial-card rounded-2xl p-4 flex items-center gap-3.5 ${unlocked ? "" : "opacity-65"}`}
              style={{
                borderColor: unlocked ? "var(--success)" : "var(--border-subtle)",
              }}
            >
              <div
                className="w-12 h-12 rounded-xl flex items-center justify-center shrink-0"
                style={{
                  backgroundColor: unlocked ? "var(--accent-primary)" : "var(--surface-muted)",
                  color: unlocked ? "#101D32" : "var(--text-secondary)",
                }}
              >
                <Icon className="w-6 h-6" />
              </div>
              <div className="flex-1 min-w-0">
                <div className="font-bold text-sm">{ach.title}</div>
                <div className="text-xs mt-0.5" style={{ color: "var(--text-secondary)" }}>
                  {ach.description}
                </div>
              </div>
              <span
                className="shrink-0 inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-bold"
                style={{
                  backgroundColor: unlocked ? "var(--success-bg)" : "var(--surface-muted)",
                  color: unlocked ? "var(--success)" : "var(--text-secondary)",
                }}
              >
                <Coins className="w-3.5 h-3.5" />
                {unlocked ? "Alınıb" : `+${ach.rewardCoins}`}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
}
