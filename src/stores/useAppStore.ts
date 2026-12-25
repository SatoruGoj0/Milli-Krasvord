import { create } from "zustand";
import type {
  CompletionRecord,
  CrosswordPuzzle,
  GameMode,
  GameState,
  UnlockedAchievement,
  UserProfile,
  UserSettings,
  WalletTransaction,
} from "@/types/crossword";
import { GENERATED_PUZZLES } from "@/data/puzzles.generated";
import { ACHIEVEMENTS } from "@/data/achievements";
import {
  createDefaultSnapshot,
  defaultRepository,
  type PersistedAppSnapshot,
} from "@/lib/repositories/gameRepository";
import { calculateCompletionCoins, SCORING_CONFIG } from "@/lib/crossword/scoring";
import { formatBakuDate, previousDateKey } from "@/lib/localization/azerbaijani";
import { hashString } from "@/lib/crossword/generator/prng";

export interface CompletionOutcome {
  coinsEarned: number;
  isNewPersonalBest: boolean;
  newlyUnlockedAchievements: string[];
  alreadyClaimed: boolean;
}

interface AppStoreState extends PersistedAppSnapshot {
  hydrated: boolean;
  hydrate: () => Promise<void>;
  persistNow: () => Promise<void>;
  updateSettings: (patch: Partial<UserSettings>) => void;
  updateProfile: (patch: Partial<Pick<UserProfile, "displayName" | "username" | "avatarColor" | "avatarInitials">>) => void;
  saveSession: (state: GameState) => void;
  clearSession: (puzzleId: string) => void;
  spendCoins: (amount: number, reason: string, idempotencyKey: string) => boolean;
  creditCoins: (amount: number, reason: string, idempotencyKey: string) => boolean;
  recordCompletion: (params: {
    puzzle: CrosswordPuzzle;
    mode: GameMode;
    score: number;
    timeSeconds: number;
    stars: number;
    mistakes: number;
    hintsUsed: number;
    dailyDate?: string;
  }) => CompletionOutcome;
  saveCustomPuzzle: (puzzle: CrosswordPuzzle) => void;
  deleteCustomPuzzle: (puzzleId: string) => void;
  getAllPuzzles: () => CrosswordPuzzle[];
  getPuzzleById: (id: string) => CrosswordPuzzle | null;
  getDailyPuzzle: (bakuDate?: string) => CrosswordPuzzle;
  resetAllLocalData: () => Promise<void>;
}

let saveTimer: ReturnType<typeof setTimeout> | null = null;

function pickSnapshot(s: AppStoreState): PersistedAppSnapshot {
  return {
    profile: s.profile,
    settings: s.settings,
    wallet: s.wallet,
    sessions: s.sessions,
    completions: s.completions,
    dailyHistory: s.dailyHistory,
    achievements: s.achievements,
    customPuzzles: s.customPuzzles,
    lastActivePuzzleId: s.lastActivePuzzleId,
  };
}

function scheduleSave(get: () => AppStoreState) {
  if (saveTimer) clearTimeout(saveTimer);
  saveTimer = setTimeout(() => {
    void defaultRepository.saveSnapshot(pickSnapshot(get()));
  }, 220);
}

const initial = createDefaultSnapshot();

export const useAppStore = create<AppStoreState>((set, get) => ({
  ...initial,
  hydrated: false,

  hydrate: async () => {
    const snap = await defaultRepository.loadSnapshot();
    set({ ...snap, hydrated: true });
  },

  persistNow: async () => {
    if (saveTimer) {
      clearTimeout(saveTimer);
      saveTimer = null;
    }
    await defaultRepository.saveSnapshot(pickSnapshot(get()));
  },

  updateSettings: (patch) => {
    set((s) => ({ settings: { ...s.settings, ...patch } }));
    scheduleSave(get);
  },

  updateProfile: (patch) => {
    set((s) => ({ profile: { ...s.profile, ...patch } }));
    scheduleSave(get);
  },

  saveSession: (gameState) => {
    set((s) => ({
      sessions: { ...s.sessions, [gameState.puzzleId]: gameState },
      lastActivePuzzleId: gameState.isCompleted ? s.lastActivePuzzleId : gameState.puzzleId,
    }));
    scheduleSave(get);
  },

  clearSession: (puzzleId) => {
    set((s) => {
      const next = { ...s.sessions };
      delete next[puzzleId];
      return {
        sessions: next,
        lastActivePuzzleId: s.lastActivePuzzleId === puzzleId ? null : s.lastActivePuzzleId,
      };
    });
    scheduleSave(get);
  },

  spendCoins: (amount, reason, idempotencyKey) => {
    if (amount <= 0) return true;
    const state = get();
    // Prevent duplicate charges for same idempotencyKey
    if (state.wallet.transactions.some((t) => t.idempotencyKey === idempotencyKey)) {
      return true;
    }
    if (state.wallet.balance < amount) {
      return false;
    }
    const tx: WalletTransaction = {
      id: `tx_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      idempotencyKey,
      amount: -amount,
      reason,
      timestamp: new Date().toISOString(),
    };
    set((s) => ({
      wallet: {
        balance: s.wallet.balance - amount,
        transactions: [tx, ...s.wallet.transactions].slice(0, 120),
      },
    }));
    scheduleSave(get);
    return true;
  },

  creditCoins: (amount, reason, idempotencyKey) => {
    if (amount <= 0) return false;
    const state = get();
    if (state.wallet.transactions.some((t) => t.idempotencyKey === idempotencyKey)) {
      return false;
    }
    const tx: WalletTransaction = {
      id: `tx_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      idempotencyKey,
      amount,
      reason,
      timestamp: new Date().toISOString(),
    };
    set((s) => ({
      wallet: {
        balance: s.wallet.balance + amount,
        transactions: [tx, ...s.wallet.transactions].slice(0, 120),
      },
    }));
    scheduleSave(get);
    return true;
  },

  recordCompletion: ({ puzzle, mode, score, timeSeconds, stars, mistakes, hintsUsed, dailyDate }) => {
    const state = get();
    const prev = state.completions[puzzle.id];
    const now = new Date().toISOString();
    const todayBaku = dailyDate ?? formatBakuDate();
    const rewardKey = mode === "daily" ? `reward_daily_${todayBaku}` : `reward_level_${puzzle.id}`;
    const alreadyClaimed =
      Boolean(prev?.rewardClaimed && mode !== "daily") ||
      state.wallet.transactions.some((t) => t.idempotencyKey === rewardKey);

    const coinsEarned = calculateCompletionCoins(mode, alreadyClaimed);
    const isNewPersonalBest = !prev || score > prev.bestScore;

    const updatedRecord: CompletionRecord = {
      puzzleId: puzzle.id,
      puzzleTitle: puzzle.title,
      mode,
      difficulty: puzzle.difficulty,
      bestScore: prev ? Math.max(prev.bestScore, score) : score,
      bestTimeSeconds: prev ? Math.min(prev.bestTimeSeconds, timeSeconds) : timeSeconds,
      stars: prev ? Math.max(prev.stars, stars) : stars,
      mistakes: prev ? Math.min(prev.mistakes, mistakes) : mistakes,
      hintsUsed: prev ? Math.min(prev.hintsUsed, hintsUsed) : hintsUsed,
      totalWords: puzzle.words.length,
      rewardClaimed: alreadyClaimed || coinsEarned > 0,
      completedAt: now,
      dailyDate: mode === "daily" ? todayBaku : prev?.dailyDate,
    };

    // Update streak for daily challenge
    let nextStreak = state.profile.currentStreak;
    let nextBestStreak = state.profile.bestStreak;
    let nextLastDaily = state.profile.lastDailyCompletedDate;
    const nextDailyHistory = { ...state.dailyHistory };
    let bonusStreakCoins = 0;

    if (mode === "daily" && state.profile.lastDailyCompletedDate !== todayBaku) {
      const yesterday = previousDateKey(todayBaku);
      nextStreak = state.profile.lastDailyCompletedDate === yesterday ? nextStreak + 1 : 1;
      nextBestStreak = Math.max(nextBestStreak, nextStreak);
      nextLastDaily = todayBaku;
      nextDailyHistory[todayBaku] = {
        puzzleId: puzzle.id,
        completedAt: now,
        score,
        timeSeconds,
      };
      if (nextStreak === 7) {
        bonusStreakCoins = SCORING_CONFIG.STREAK_7_COINS;
      }
    }

    const nextCompletions = { ...state.completions, [puzzle.id]: updatedRecord };
    const totalCompletedCount = Object.keys(nextCompletions).length;
    const nextTotalWords = state.profile.totalWordsSolved + puzzle.words.length;
    const nextTotalTime = state.profile.totalPlayTimeSeconds + timeSeconds;

    // Evaluate achievements (strictly granted once)
    const nextAchievements: Record<string, UnlockedAchievement> = { ...state.achievements };
    const newlyUnlocked: string[] = [];
    let achievementCoins = 0;

    const tryUnlock = (id: string) => {
      if (nextAchievements[id]) return;
      const def = ACHIEVEMENTS.find((a) => a.id === id);
      if (!def) return;
      nextAchievements[id] = { id, unlockedAt: now, rewardClaimed: true };
      newlyUnlocked.push(def.title);
      achievementCoins += def.rewardCoins;
    };

    if (totalCompletedCount >= 1) tryUnlock("first_step");
    if (hintsUsed === 0) tryUnlock("no_hints");
    if (mistakes === 0) tryUnlock("perfect_result");
    if (timeSeconds > 0 && timeSeconds <= 120) tryUnlock("speed_mind");
    if (totalCompletedCount >= 10) tryUnlock("ten_levels");
    if (nextStreak >= 7) tryUnlock("streak_7");
    if (totalCompletedCount >= 100) tryUnlock("word_master");
    if (nextTotalWords >= 1000) tryUnlock("knowledge_treasure");

    const nextTransactions = [...state.wallet.transactions];
    let totalAddedCoins = 0;

    if (coinsEarned > 0) {
      totalAddedCoins += coinsEarned;
      nextTransactions.unshift({
        id: `tx_${Date.now()}_cmp`,
        idempotencyKey: rewardKey,
        amount: coinsEarned,
        reason: mode === "daily" ? "Günün krossvordu mükafatı" : `${puzzle.title} mükafatı`,
        timestamp: now,
      });
    }
    if (bonusStreakCoins > 0) {
      const sk = `streak_7_${todayBaku}`;
      if (!nextTransactions.some((t) => t.idempotencyKey === sk)) {
        totalAddedCoins += bonusStreakCoins;
        nextTransactions.unshift({
          id: `tx_${Date.now()}_stk`,
          idempotencyKey: sk,
          amount: bonusStreakCoins,
          reason: "7 günlük seriya bonusu",
          timestamp: now,
        });
      }
    }
    if (achievementCoins > 0) {
      const ak = `ach_unlock_${newlyUnlocked.join("_")}_${Date.now()}`;
      totalAddedCoins += achievementCoins;
      nextTransactions.unshift({
        id: `tx_${Date.now()}_ach`,
        idempotencyKey: ak,
        amount: achievementCoins,
        reason: `Nailiyyət bonusu: ${newlyUnlocked.join(", ")}`,
        timestamp: now,
      });
    }

    // Clear active session for completed puzzle
    const nextSessions = { ...state.sessions };
    delete nextSessions[puzzle.id];

    set({
      completions: nextCompletions,
      sessions: nextSessions,
      dailyHistory: nextDailyHistory,
      achievements: nextAchievements,
      lastActivePuzzleId: state.lastActivePuzzleId === puzzle.id ? null : state.lastActivePuzzleId,
      profile: {
        ...state.profile,
        currentStreak: nextStreak,
        bestStreak: nextBestStreak,
        lastDailyCompletedDate: nextLastDaily,
        lastPlayedDate: todayBaku,
        totalWordsSolved: nextTotalWords,
        totalPlayTimeSeconds: nextTotalTime,
      },
      wallet: {
        balance: state.wallet.balance + totalAddedCoins,
        transactions: nextTransactions.slice(0, 120),
      },
    });

    scheduleSave(get);

    return {
      coinsEarned: totalAddedCoins,
      isNewPersonalBest,
      newlyUnlockedAchievements: newlyUnlocked,
      alreadyClaimed,
    };
  },

  saveCustomPuzzle: (puzzle) => {
    set((s) => {
      const exists = s.customPuzzles.findIndex((p) => p.id === puzzle.id);
      const next = [...s.customPuzzles];
      if (exists >= 0) next[exists] = { ...puzzle, isCustom: true };
      else next.unshift({ ...puzzle, isCustom: true });
      return { customPuzzles: next };
    });
    scheduleSave(get);
  },

  deleteCustomPuzzle: (puzzleId) => {
    set((s) => ({
      customPuzzles: s.customPuzzles.filter((p) => p.id !== puzzleId),
    }));
    scheduleSave(get);
  },

  getAllPuzzles: () => {
    return [...GENERATED_PUZZLES, ...get().customPuzzles];
  },

  getPuzzleById: (id) => {
    return (
      GENERATED_PUZZLES.find((p) => p.id === id) ??
      get().customPuzzles.find((p) => p.id === id) ??
      null
    );
  },

  getDailyPuzzle: (bakuDate = formatBakuDate()) => {
    const idx = hashString(`sozxana_daily_${bakuDate}`) % GENERATED_PUZZLES.length;
    const base = GENERATED_PUZZLES[idx] ?? GENERATED_PUZZLES[0]!;
    return {
      ...base,
      title: `Günün krossvordu (${bakuDate})`,
    };
  },

  resetAllLocalData: async () => {
    const fresh = createDefaultSnapshot();
    set({ ...fresh, hydrated: true });
    await defaultRepository.saveSnapshot(fresh);
  },
}));
