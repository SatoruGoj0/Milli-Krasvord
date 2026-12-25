import type {
  CompletionRecord,
  CrosswordPuzzle,
  GameState,
  UnlockedAchievement,
  UserProfile,
  UserSettings,
  WalletTransaction,
} from "@/types/crossword";
import { SCORING_CONFIG } from "@/lib/crossword/scoring";
import { idbGet, idbSet } from "@/lib/storage/indexedDb";

export interface StoredWallet {
  balance: number;
  transactions: WalletTransaction[];
}

export interface PersistedAppSnapshot {
  profile: UserProfile;
  settings: UserSettings;
  wallet: StoredWallet;
  sessions: Record<string, GameState>;
  completions: Record<string, CompletionRecord>;
  dailyHistory: Record<string, { puzzleId: string; completedAt: string; score: number; timeSeconds: number }>;
  achievements: Record<string, UnlockedAchievement>;
  customPuzzles: CrosswordPuzzle[];
  lastActivePuzzleId: string | null;
}

export interface GameRepository {
  readonly mode: "local" | "supabase";
  loadSnapshot(): Promise<PersistedAppSnapshot>;
  saveSnapshot(snapshot: PersistedAppSnapshot): Promise<void>;
}

const SNAPSHOT_KEY = "app_snapshot_v1";

export function createDefaultSnapshot(): PersistedAppSnapshot {
  const now = new Date().toISOString();
  return {
    profile: {
      username: "oyuncu",
      displayName: "Qonaq oyunçu",
      avatarColor: "#101D32",
      avatarInitials: "SX",
      createdAt: now,
      currentStreak: 0,
      bestStreak: 0,
      lastDailyCompletedDate: null,
      lastPlayedDate: null,
      totalWordsSolved: 0,
      totalPlayTimeSeconds: 0,
    },
    settings: {
      theme: "light",
      haptics: true,
      autoAdvance: true,
      autoCheck: false,
      showMistakes: true,
      largeFont: false,
      animations: true,
      keyboardLayout: "standard",
    },
    wallet: {
      balance: SCORING_CONFIG.INITIAL_COINS,
      transactions: [
        {
          id: "tx_welcome",
          idempotencyKey: "welcome_bonus_v1",
          amount: SCORING_CONFIG.INITIAL_COINS,
          reason: "Xoş gəlmisiniz bonusu",
          timestamp: now,
        },
      ],
    },
    sessions: {},
    completions: {},
    dailyHistory: {},
    achievements: {},
    customPuzzles: [],
    lastActivePuzzleId: null,
  };
}

export class LocalGameRepository implements GameRepository {
  readonly mode = "local" as const;

  async loadSnapshot(): Promise<PersistedAppSnapshot> {
    const saved = await idbGet<Partial<PersistedAppSnapshot>>(SNAPSHOT_KEY);
    const defaults = createDefaultSnapshot();
    if (!saved) return defaults;
    return {
      profile: { ...defaults.profile, ...(saved.profile ?? {}) },
      settings: { ...defaults.settings, ...(saved.settings ?? {}) },
      wallet: {
        balance: typeof saved.wallet?.balance === "number" ? saved.wallet.balance : defaults.wallet.balance,
        transactions: Array.isArray(saved.wallet?.transactions)
          ? saved.wallet.transactions
          : defaults.wallet.transactions,
      },
      sessions: saved.sessions ?? {},
      completions: saved.completions ?? {},
      dailyHistory: saved.dailyHistory ?? {},
      achievements: saved.achievements ?? {},
      customPuzzles: Array.isArray(saved.customPuzzles) ? saved.customPuzzles : [],
      lastActivePuzzleId: saved.lastActivePuzzleId ?? null,
    };
  }

  async saveSnapshot(snapshot: PersistedAppSnapshot): Promise<void> {
    await idbSet(SNAPSHOT_KEY, snapshot);
  }
}

export const defaultRepository: GameRepository = new LocalGameRepository();
