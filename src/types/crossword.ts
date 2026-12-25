export type Direction = "RIGHT" | "LEFT" | "DOWN" | "UP";

export type ArrowType =
  | "RIGHT"
  | "LEFT"
  | "UP"
  | "DOWN"
  | "DOWN_RIGHT"
  | "DOWN_LEFT"
  | "UP_RIGHT"
  | "UP_LEFT"
  | "RIGHT_DOWN"
  | "RIGHT_UP"
  | "LEFT_DOWN"
  | "LEFT_UP";

export interface Position {
  row: number;
  col: number;
}

export type DifficultyId =
  | "beginner"
  | "easy"
  | "medium"
  | "hard"
  | "expert"
  | "master";

export type GameMode = "classic" | "daily" | "category" | "time-attack";

export interface CrosswordWord {
  id: string;
  clueId: string;
  clue: string;
  shortClue: string;
  answer: string;
  displayAnswer?: string;
  cluePosition: Position;
  startPosition: Position;
  direction: Direction;
  arrowType: ArrowType;
  clueSlot: number; // 0 = single or upper slot, 1 = lower slot
  cells: Position[];
  difficulty: number; // 1..5
  categoryId: string;
  additionalHint?: string;
}

export interface CrosswordPuzzle {
  id: string;
  version: number;
  levelNumber?: number;
  title: string;
  rows: number;
  columns: number;
  difficulty: DifficultyId;
  categoryIds?: string[];
  words: CrosswordWord[];
  blockedCells: Position[];
  isCustom?: boolean;
  createdAt?: string;
  seed?: number;
}

export type GridCellKind = "empty" | "answer" | "clue" | "double_clue" | "blocked";

export interface ClueRef {
  wordId: string;
  clueId: string;
  shortClue: string;
  clue: string;
  direction: Direction;
  arrowType: ArrowType;
  slot: number;
  startPosition: Position;
}

export interface GridCell {
  row: number;
  col: number;
  key: string;
  kind: GridCellKind;
  solution?: string;
  wordIds: string[];
  clues: ClueRef[];
}

export interface GameState {
  puzzleId: string;
  puzzleVersion: number;
  sessionId: string;
  mode: GameMode;
  selectedCell: Position | null;
  selectedWordId: string | null;
  activeDirection: Direction;
  userLetters: Record<string, string>;
  revealedCells: string[];
  verifiedCells: string[];
  wrongCells: string[];
  scoredWordIds: string[];
  extraHintWordIds: string[];
  elapsedSeconds: number;
  timeLimitSeconds?: number;
  mistakes: number;
  hintsUsed: number;
  score: number;
  isCompleted: boolean;
  isTimedOut?: boolean;
  startedAt: string;
  updatedAt: string;
}

export interface ProgressStats {
  totalUniqueCells: number;
  filledCells: number;
  correctCells: number;
  fillPercent: number;
  solvePercent: number;
  isAllFilled: boolean;
  isSolved: boolean;
  completedWordIds: string[];
}

export interface QuestionItem {
  id: string;
  fullClue: string;
  shortClue: string;
  answer: string;
  normalizedAnswer: string;
  length: number;
  categoryId: string;
  difficulty: number;
  additionalHint?: string;
  status?: "approved" | "review" | "archived";
}

export interface CategoryItem {
  id: string;
  name: string;
  description: string;
  icon: string;
}

export type ValidationSeverity = "error" | "warning";

export interface ValidationIssue {
  type:
    | "INVALID_DIMENSIONS"
    | "EMPTY_WORDS"
    | "DUPLICATE_WORD_ID"
    | "DUPLICATE_ANSWER"
    | "MISSING_CLUE"
    | "EMPTY_ANSWER"
    | "INVALID_CHAR"
    | "OUT_OF_BOUNDS"
    | "LENGTH_MISMATCH"
    | "CELL_PATH_MISMATCH"
    | "CLUE_OVERLAP"
    | "CLUE_SLOT_INVALID"
    | "ARROW_MISMATCH"
    | "INTERSECTION_MISMATCH"
    | "SAME_AXIS_OVERLAP"
    | "UNINTENDED_RUN"
    | "DISCONNECTED_PUZZLE"
    | "ORPHAN_CELL"
    | "INVALID_DIFFICULTY"
    | "CLUE_TOO_LONG";
  message: string;
  wordId?: string;
  position?: Position;
  severity: ValidationSeverity;
  suggestion?: string;
}

export interface ValidationResult {
  isValid: boolean;
  errors: ValidationIssue[];
  warnings: ValidationIssue[];
}

export type HintType =
  | "reveal_letter"
  | "show_mistakes"
  | "extra_hint"
  | "reveal_word";

export interface WalletTransaction {
  id: string;
  idempotencyKey: string;
  amount: number; // positive = credit, negative = debit
  reason: string;
  timestamp: string;
}

export interface CompletionRecord {
  puzzleId: string;
  puzzleTitle: string;
  mode: GameMode;
  difficulty: DifficultyId;
  bestScore: number;
  bestTimeSeconds: number;
  stars: number;
  mistakes: number;
  hintsUsed: number;
  totalWords: number;
  rewardClaimed: boolean;
  completedAt: string;
  dailyDate?: string;
}

export interface AchievementDef {
  id: string;
  title: string;
  description: string;
  rewardCoins: number;
  icon: "footprints" | "crown" | "zap" | "eye" | "shield" | "flame" | "book" | "star";
  target: number;
}

export interface UnlockedAchievement {
  id: string;
  unlockedAt: string;
  rewardClaimed: boolean;
}

export type ThemePreference = "light" | "dark" | "system";
export type KeyboardLayoutStyle = "standard" | "compact";

export interface UserSettings {
  theme: ThemePreference;
  haptics: boolean;
  autoAdvance: boolean;
  autoCheck: boolean;
  showMistakes: boolean;
  largeFont: boolean;
  animations: boolean;
  keyboardLayout: KeyboardLayoutStyle;
}

export interface UserProfile {
  username: string;
  displayName: string;
  avatarColor: string;
  avatarInitials: string;
  createdAt: string;
  currentStreak: number;
  bestStreak: number;
  lastDailyCompletedDate: string | null;
  lastPlayedDate: string | null;
  totalWordsSolved: number;
  totalPlayTimeSeconds: number;
}

export interface DifficultyConfig {
  id: DifficultyId;
  label: string;
  rows: number;
  columns: number;
  timeAttackSeconds: number;
  minAnswerLen: number;
  maxAnswerLen: number;
  description: string;
}

export const DIFFICULTY_CONFIGS: Record<DifficultyId, DifficultyConfig> = {
  beginner: {
    id: "beginner",
    label: "Başlanğıc",
    rows: 7,
    columns: 7,
    timeAttackSeconds: 180,
    minAnswerLen: 3,
    maxAnswerLen: 6,
    description: "7×7 — Qısa və rahat krossvord",
  },
  easy: {
    id: "easy",
    label: "Asan",
    rows: 9,
    columns: 9,
    timeAttackSeconds: 300,
    minAnswerLen: 3,
    maxAnswerLen: 7,
    description: "9×9 — Klassik mobil ölçü",
  },
  medium: {
    id: "medium",
    label: "Orta",
    rows: 12,
    columns: 12,
    timeAttackSeconds: 480,
    minAnswerLen: 3,
    maxAnswerLen: 8,
    description: "12×12 — Daha çox kəsişmə",
  },
  hard: {
    id: "hard",
    label: "Çətin",
    rows: 15,
    columns: 15,
    timeAttackSeconds: 720,
    minAnswerLen: 3,
    maxAnswerLen: 9,
    description: "15×15 — Geniş qəzet üslubu",
  },
  expert: {
    id: "expert",
    label: "Ekspert",
    rows: 17,
    columns: 17,
    timeAttackSeconds: 900,
    minAnswerLen: 3,
    maxAnswerLen: 10,
    description: "17×17 — Təcrübəli oyunçular üçün",
  },
  master: {
    id: "master",
    label: "Usta",
    rows: 20,
    columns: 20,
    timeAttackSeconds: 1200,
    minAnswerLen: 3,
    maxAnswerLen: 11,
    description: "20×20 — Böyük usta krossvordu",
  },
};

export const DIFFICULTY_ORDER: DifficultyId[] = [
  "beginner",
  "easy",
  "medium",
  "hard",
  "expert",
  "master",
];
