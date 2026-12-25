"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  ArrowLeft,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Coins,
  Delete,
  Lightbulb,
  Pause,
  Play,
  RotateCcw,
  Settings,
  Share2,
  Star,
  X,
} from "lucide-react";
import { Capacitor } from "@capacitor/core";
import { App as CapApp } from "@capacitor/app";
import { SoxzanaLogo } from "@/components/brand/SoxzanaLogo";
import { CrosswordGrid } from "@/components/crossword/CrosswordGrid";
import { AzerbaijaniKeyboard } from "@/components/keyboard/AzerbaijaniKeyboard";
import type { CrosswordPuzzle, GameMode, GameState, HintType, Position } from "@/types/crossword";
import { DIFFICULTY_CONFIGS } from "@/types/crossword";
import {
  calculateProgress,
  checkPuzzle,
  checkWord,
  createGrid,
  createInitialGameState,
  deleteLetter,
  enterLetter,
  getNextWord,
  getPreviousWord,
  getWordById,
  moveSelectionByArrow,
  revealLetter,
  revealWord,
  selectCell,
  selectWord,
} from "@/lib/crossword/engine";
import {
  calculateFinalScore,
  calculateStars,
  calculateWordScoreDelta,
  HINT_META,
} from "@/lib/crossword/scoring";
import {
  DIRECTION_LABELS_AZ,
  formatBakuDate,
  formatTimer,
  isAzLetter,
} from "@/lib/localization/azerbaijani";
import { triggerErrorHaptic, triggerSuccessHaptic } from "@/lib/platform/haptics";
import { useAppStore, type CompletionOutcome } from "@/stores/useAppStore";

export function PlayGameClient() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const puzzleIdParam = searchParams.get("id");
  const modeParam = (searchParams.get("mode") as GameMode | null) ?? "classic";

  const hydrated = useAppStore((s) => s.hydrated);
  const settings = useAppStore((s) => s.settings);
  const coins = useAppStore((s) => s.wallet.balance);
  const getPuzzleById = useAppStore((s) => s.getPuzzleById);
  const getDailyPuzzle = useAppStore((s) => s.getDailyPuzzle);
  const getAllPuzzles = useAppStore((s) => s.getAllPuzzles);
  const sessions = useAppStore((s) => s.sessions);
  const saveSession = useAppStore((s) => s.saveSession);
  const clearSession = useAppStore((s) => s.clearSession);
  const spendCoins = useAppStore((s) => s.spendCoins);
  const recordCompletion = useAppStore((s) => s.recordCompletion);

  const [puzzle, setPuzzle] = useState<CrosswordPuzzle | null>(null);
  const [gameState, setGameState] = useState<GameState | null>(null);
  const [isPaused, setIsPaused] = useState(false);
  const [timerStarted, setTimerStarted] = useState(false);
  const [showHintModal, setShowHintModal] = useState(false);
  const [toast, setToast] = useState<{ text: string; tone: "info" | "success" | "error" } | null>(null);
  const [completionOutcome, setCompletionOutcome] = useState<CompletionOutcome | null>(null);
  const [showExtraHintText, setShowExtraHintText] = useState<string | null>(null);

  const lastTickRef = useRef<number>(Date.now());
  const toastTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const showToast = useCallback((text: string, tone: "info" | "success" | "error" = "info") => {
    setToast({ text, tone });
    if (toastTimerRef.current) clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), 2600);
  }, []);

  // Load puzzle & restore session once hydrated
  useEffect(() => {
    if (!hydrated) return;

    let resolved: CrosswordPuzzle | null = null;
    if (modeParam === "daily") {
      resolved = getDailyPuzzle(formatBakuDate());
    } else if (puzzleIdParam) {
      resolved = getPuzzleById(puzzleIdParam);
    } else {
      const all = getAllPuzzles();
      resolved = all[0] ?? null;
    }

    if (!resolved) {
      setPuzzle(null);
      setGameState(null);
      return;
    }

    setPuzzle(resolved);
    const saved = sessions[resolved.id];
    if (saved && !saved.isCompleted && saved.mode === modeParam) {
      setGameState(saved);
      setTimerStarted(saved.elapsedSeconds > 0);
    } else {
      const timeLimit =
        modeParam === "time-attack"
          ? DIFFICULTY_CONFIGS[resolved.difficulty].timeAttackSeconds
          : undefined;
      setGameState(createInitialGameState(resolved, modeParam, timeLimit));
      setTimerStarted(false);
    }
    setCompletionOutcome(null);
    setIsPaused(false);
    lastTickRef.current = Date.now();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [hydrated, puzzleIdParam, modeParam]);

  // Drift-free timer (starts on first interaction, pauses when hidden/backgrounded/paused)
  const hasGameState = Boolean(gameState);
  const isGameDone = Boolean(gameState?.isCompleted);
  const isGameTimedOut = Boolean(gameState?.isTimedOut);
  const activeGamePuzzleId = gameState?.puzzleId ?? null;

  useEffect(() => {
    if (!hasGameState || isGameDone || isGameTimedOut || isPaused || !timerStarted) {
      return;
    }
    lastTickRef.current = Date.now();

    const interval = setInterval(() => {
      if (document.visibilityState === "hidden") {
        lastTickRef.current = Date.now();
        return;
      }
      const now = Date.now();
      const deltaSec = Math.floor((now - lastTickRef.current) / 1000);
      if (deltaSec >= 1) {
        lastTickRef.current += deltaSec * 1000;
        setGameState((prev) => {
          if (!prev || prev.isCompleted || prev.isTimedOut) return prev;
          const nextElapsed = prev.elapsedSeconds + deltaSec;
          const timedOut =
            prev.mode === "time-attack" &&
            typeof prev.timeLimitSeconds === "number" &&
            nextElapsed >= prev.timeLimitSeconds;
          return {
            ...prev,
            elapsedSeconds: timedOut ? prev.timeLimitSeconds! : nextElapsed,
            isTimedOut: timedOut,
          };
        });
      }
    }, 350);

    return () => clearInterval(interval);
  }, [hasGameState, isGameDone, isGameTimedOut, isPaused, timerStarted, activeGamePuzzleId]);

  // Pause automatically when app moves to background
  useEffect(() => {
    const onVis = () => {
      if (document.visibilityState === "hidden" && timerStarted) {
        setIsPaused(true);
      }
    };
    document.addEventListener("visibilitychange", onVis);
    let capHandle: { remove: () => Promise<void> } | null = null;
    if (Capacitor.isNativePlatform()) {
      void CapApp.addListener("appStateChange", ({ isActive }) => {
        if (!isActive && timerStarted) setIsPaused(true);
      }).then((h) => {
        capHandle = h;
      });
    }
    return () => {
      document.removeEventListener("visibilitychange", onVis);
      void capHandle?.remove();
    };
  }, [timerStarted]);

  // Persist active game state whenever letters/progress change
  useEffect(() => {
    if (gameState && puzzle && !gameState.isCompleted) {
      saveSession(gameState);
    }
  }, [gameState, puzzle, saveSession]);

  const grid = useMemo(() => (puzzle ? createGrid(puzzle) : null), [puzzle]);
  const activeWord = useMemo(
    () => (puzzle && gameState ? getWordById(puzzle, gameState.selectedWordId) : null),
    [puzzle, gameState]
  );
  const progress = useMemo(
    () => (puzzle && gameState ? calculateProgress(puzzle, gameState) : null),
    [puzzle, gameState]
  );

  // Centralized completion handler
  const finalizeIfSolved = useCallback(
    (p: CrosswordPuzzle, next: GameState) => {
      const stats = calculateProgress(p, next);
      const { addedScore, nextScoredWordIds } = calculateWordScoreDelta(
        stats.completedWordIds,
        next.scoredWordIds
      );
      const withWordScore: GameState = {
        ...next,
        score: next.score + addedScore,
        scoredWordIds: nextScoredWordIds,
      };

      if (stats.isSolved && !withWordScore.isCompleted) {
        const remaining =
          withWordScore.mode === "time-attack" && withWordScore.timeLimitSeconds
            ? Math.max(0, withWordScore.timeLimitSeconds - withWordScore.elapsedSeconds)
            : 0;
        const finalScore = calculateFinalScore({
          baseWordScore: withWordScore.score,
          hintsUsed: withWordScore.hintsUsed,
          mistakes: withWordScore.mistakes,
          mode: withWordScore.mode,
          remainingSeconds: remaining,
        });
        const stars = calculateStars(withWordScore.hintsUsed, withWordScore.mistakes);
        const completedState: GameState = {
          ...withWordScore,
          score: finalScore,
          isCompleted: true,
        };
        const outcome = recordCompletion({
          puzzle: p,
          mode: completedState.mode,
          score: finalScore,
          timeSeconds: completedState.elapsedSeconds,
          stars,
          mistakes: completedState.mistakes,
          hintsUsed: completedState.hintsUsed,
          dailyDate: completedState.mode === "daily" ? formatBakuDate() : undefined,
        });
        setCompletionOutcome(outcome);
        void triggerSuccessHaptic(settings.haptics);
        return completedState;
      }

      return withWordScore;
    },
    [recordCompletion, settings.haptics]
  );

  const handleEnterLetter = useCallback(
    (letter: string) => {
      if (!puzzle || isPaused) return;
      if (!timerStarted) setTimerStarted(true);
      setGameState((prev) => {
        if (!prev || prev.isCompleted || prev.isTimedOut) return prev;
        let next = enterLetter(puzzle, prev, letter, {
          autoAdvance: settings.autoAdvance,
        });
        if (settings.autoCheck) {
          const checked = checkPuzzle(puzzle, next);
          next = {
            ...next,
            verifiedCells: checked.correctKeys,
            wrongCells: checked.wrongKeys,
          };
        }
        return finalizeIfSolved(puzzle, next);
      });
    },
    [puzzle, isPaused, timerStarted, settings.autoAdvance, settings.autoCheck, finalizeIfSolved]
  );

  const handleBackspace = useCallback(() => {
    if (!puzzle || isPaused) return;
    if (!timerStarted) setTimerStarted(true);
    setGameState((prev) => {
      if (!prev || prev.isCompleted || prev.isTimedOut) return prev;
      return deleteLetter(puzzle, prev);
    });
  }, [puzzle, isPaused, timerStarted]);

  const handleSelectAnswerCell = useCallback(
    (pos: Position) => {
      if (!puzzle || isPaused) return;
      if (!timerStarted) setTimerStarted(true);
      setGameState((prev) => (prev ? selectCell(puzzle, prev, pos) : prev));
    },
    [puzzle, isPaused, timerStarted]
  );

  const handleSelectClue = useCallback(
    (wordId: string) => {
      if (!puzzle || isPaused) return;
      if (!timerStarted) setTimerStarted(true);
      setGameState((prev) => (prev ? selectWord(puzzle, prev, wordId) : prev));
    },
    [puzzle, isPaused, timerStarted]
  );

  const handlePrevClue = useCallback(() => {
    if (!puzzle || !gameState) return;
    const prevWord = getPreviousWord(puzzle, gameState.selectedWordId);
    if (prevWord) handleSelectClue(prevWord.id);
  }, [puzzle, gameState, handleSelectClue]);

  const handleNextClue = useCallback(() => {
    if (!puzzle || !gameState) return;
    const nextWord = getNextWord(puzzle, gameState.selectedWordId, false);
    if (nextWord) handleSelectClue(nextWord.id);
  }, [puzzle, gameState, handleSelectClue]);

  const handleCheck = useCallback(() => {
    if (!puzzle || !gameState || gameState.isCompleted) return;
    if (!timerStarted) setTimerStarted(true);

    if (activeWord) {
      const res = checkWord(puzzle, gameState, activeWord.id);
      const next = finalizeIfSolved(puzzle, res.state);
      setGameState(next);
      if (res.wrongKeys.length > 0) {
        void triggerErrorHaptic(settings.haptics);
        showToast(`${res.wrongKeys.length} səhv hərf tapıldı`, "error");
      } else if (res.isCorrect) {
        void triggerSuccessHaptic(settings.haptics);
        showToast("Söz düzgündür!", "success");
      } else {
        showToast("Bu sözdə boş xanalar var", "info");
      }
    }
  }, [puzzle, gameState, activeWord, timerStarted, finalizeIfSolved, settings.haptics, showToast]);

  const handleUseHint = useCallback(
    (hintType: HintType) => {
      if (!puzzle || !gameState || gameState.isCompleted) return;
      const meta = HINT_META[hintType];
      if (coins < meta.price) {
        showToast("Kifayət qədər qızılınız yoxdur.", "error");
        return;
      }

      if (hintType === "reveal_letter") {
        const res = revealLetter(puzzle, gameState);
        if (!res.revealedKey) {
          showToast("Bu xana artıq düzgündür və ya açılıb.", "info");
          return;
        }
        const key = `hint_ltr_${gameState.sessionId}_${res.revealedKey}`;
        if (!spendCoins(meta.price, meta.label, key)) {
          showToast("Kifayət qədər qızılınız yoxdur.", "error");
          return;
        }
        setGameState(finalizeIfSolved(puzzle, res.state));
        setShowHintModal(false);
        showToast("Bir hərf açıldı", "success");
      } else if (hintType === "show_mistakes") {
        const res = checkPuzzle(puzzle, gameState);
        if (res.wrongKeys.length === 0) {
          showToast("Hazırda səhv hərf tapılmadı.", "success");
          setShowHintModal(false);
          return;
        }
        const key = `hint_err_${gameState.sessionId}_${Date.now()}`;
        if (!spendCoins(meta.price, meta.label, key)) {
          showToast("Kifayət qədər qızılınız yoxdur.", "error");
          return;
        }
        setGameState({ ...res.state, hintsUsed: gameState.hintsUsed + 1 });
        setShowHintModal(false);
        showToast(`${res.wrongKeys.length} səhv hərf işarələndi`, "info");
      } else if (hintType === "extra_hint") {
        if (!activeWord) return;
        const hintText =
          activeWord.additionalHint ??
          `Söz "${activeWord.answer[0]}" hərfi ilə başlayır və ${activeWord.answer.length} hərflidir.`;
        if (gameState.extraHintWordIds.includes(activeWord.id)) {
          setShowExtraHintText(hintText);
          setShowHintModal(false);
          return;
        }
        const key = `hint_ext_${gameState.sessionId}_${activeWord.id}`;
        if (!spendCoins(meta.price, meta.label, key)) {
          showToast("Kifayət qədər qızılınız yoxdur.", "error");
          return;
        }
        setGameState({
          ...gameState,
          extraHintWordIds: [...gameState.extraHintWordIds, activeWord.id],
          hintsUsed: gameState.hintsUsed + 1,
        });
        setShowExtraHintText(hintText);
        setShowHintModal(false);
      } else if (hintType === "reveal_word") {
        if (!activeWord) return;
        const res = revealWord(puzzle, gameState);
        if (res.revealedCount === 0) {
          showToast("Bu söz artıq tam düzgündür.", "info");
          return;
        }
        const key = `hint_wrd_${gameState.sessionId}_${activeWord.id}`;
        if (!spendCoins(meta.price, meta.label, key)) {
          showToast("Kifayət qədər qızılınız yoxdur.", "error");
          return;
        }
        setGameState(finalizeIfSolved(puzzle, res.state));
        setShowHintModal(false);
        showToast("Söz tam açıldı", "success");
      }
    },
    [puzzle, gameState, activeWord, coins, spendCoins, finalizeIfSolved, showToast]
  );

  // Physical keyboard support (desktop/tablet/USB keyboard)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (showHintModal || showExtraHintText || isPaused || !puzzle || !gameState || !grid) return;
      if (e.metaKey || e.ctrlKey || e.altKey) return;
      const target = e.target as HTMLElement | null;
      if (target && (target.tagName === "INPUT" || target.tagName === "TEXTAREA")) return;

      if (e.key === "Backspace" || e.key === "Delete") {
        e.preventDefault();
        handleBackspace();
      } else if (e.key === "Tab") {
        e.preventDefault();
        if (e.shiftKey) handlePrevClue();
        else handleNextClue();
      } else if (e.key === "Enter") {
        e.preventDefault();
        handleCheck();
      } else if (e.key === "Escape") {
        setShowHintModal(false);
        setShowExtraHintText(null);
      } else if (e.key === "ArrowRight") {
        e.preventDefault();
        setGameState((prev) => (prev ? moveSelectionByArrow(puzzle, grid, prev, "RIGHT") : prev));
      } else if (e.key === "ArrowLeft") {
        e.preventDefault();
        setGameState((prev) => (prev ? moveSelectionByArrow(puzzle, grid, prev, "LEFT") : prev));
      } else if (e.key === "ArrowDown") {
        e.preventDefault();
        setGameState((prev) => (prev ? moveSelectionByArrow(puzzle, grid, prev, "DOWN") : prev));
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        setGameState((prev) => (prev ? moveSelectionByArrow(puzzle, grid, prev, "UP") : prev));
      } else if (e.key.length === 1 && isAzLetter(e.key)) {
        e.preventDefault();
        handleEnterLetter(e.key);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [
    showHintModal,
    showExtraHintText,
    isPaused,
    puzzle,
    gameState,
    grid,
    handleBackspace,
    handleEnterLetter,
    handleNextClue,
    handlePrevClue,
    handleCheck,
  ]);

  const handleRestart = () => {
    if (!puzzle) return;
    clearSession(puzzle.id);
    const timeLimit =
      modeParam === "time-attack"
        ? DIFFICULTY_CONFIGS[puzzle.difficulty].timeAttackSeconds
        : undefined;
    setGameState(createInitialGameState(puzzle, modeParam, timeLimit));
    setCompletionOutcome(null);
    setTimerStarted(false);
    setIsPaused(false);
  };

  const handleNextLevel = () => {
    if (!puzzle) return;
    const all = getAllPuzzles();
    const idx = all.findIndex((p) => p.id === puzzle.id);
    const next = all[idx + 1] ?? all[0];
    if (next) {
      router.replace(`/play/?id=${encodeURIComponent(next.id)}&mode=classic`);
    }
  };

  const handleShare = async () => {
    if (!puzzle || !gameState) return;
    const stars = calculateStars(gameState.hintsUsed, gameState.mistakes);
    const text = `SözXana — ${puzzle.title}\n${"⭐".repeat(stars)} | Xal: ${gameState.score} | Vaxt: ${formatTimer(gameState.elapsedSeconds)}\nSən də sına!`;
    try {
      if (navigator.share) {
        await navigator.share({ title: "SözXana Nəticəsi", text });
      } else if (navigator.clipboard) {
        await navigator.clipboard.writeText(text);
        showToast("Nəticə buferə kopyalandı", "success");
      }
    } catch {
      // user cancelled share
    }
  };

  if (!hydrated) {
    return (
      <div className="flex-1 flex items-center justify-center">
        <span className="text-sm font-medium" style={{ color: "var(--text-secondary)" }}>
          Yüklənir...
        </span>
      </div>
    );
  }

  if (!puzzle || !gameState || !progress) {
    return (
      <div className="flex-1 flex flex-col items-center justify-center gap-4 px-6 text-center">
        <p className="font-editorial text-xl font-bold">Krossvord yüklənmədi.</p>
        <button
          type="button"
          onClick={() => router.push("/levels/")}
          className="px-5 py-2.5 rounded-xl font-semibold text-[#101D32]"
          style={{ backgroundColor: "var(--accent-primary)" }}
        >
          Səviyyələrə qayıt
        </button>
      </div>
    );
  }

  const displayedTime =
    gameState.mode === "time-attack" && typeof gameState.timeLimitSeconds === "number"
      ? Math.max(0, gameState.timeLimitSeconds - gameState.elapsedSeconds)
      : gameState.elapsedSeconds;

  const isTimeLow =
    gameState.mode === "time-attack" &&
    typeof gameState.timeLimitSeconds === "number" &&
    displayedTime <= 30;

  return (
    <div className="flex flex-col h-[100dvh] w-full overflow-hidden">
      {/* === HEADER === */}
      <header
        className="shrink-0 safe-top border-b px-3 pt-1.5 pb-2"
        style={{
          backgroundColor: "var(--surface)",
          borderColor: "var(--border-subtle)",
        }}
      >
        <div className="max-w-xl mx-auto">
          {/* Row 1: Back | SözXana. | Pause & Settings */}
          <div className="flex items-center justify-between h-9">
            <button
              type="button"
              onClick={() => router.back()}
              aria-label="Geri"
              className="w-9 h-9 -ml-1.5 flex items-center justify-center rounded-lg active:opacity-70"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>

            <SoxzanaLogo size="sm" />

            <div className="flex items-center gap-0.5 -mr-1.5">
              <button
                type="button"
                onClick={() => setIsPaused(true)}
                aria-label="Fasilə"
                className="w-9 h-9 flex items-center justify-center rounded-lg active:opacity-70"
              >
                <Pause className="w-[18px] h-[18px]" />
              </button>
              <button
                type="button"
                onClick={() => router.push("/settings/")}
                aria-label="Parametrlər"
                className="w-9 h-9 flex items-center justify-center rounded-lg active:opacity-70"
              >
                <Settings className="w-[18px] h-[18px]" />
              </button>
            </div>
          </div>

          {/* Row 2: Level label | Timer | Gold coins */}
          <div className="flex items-center justify-between mt-1 text-[13px] font-semibold">
            <span className="truncate max-w-[40%]" style={{ color: "var(--text-primary)" }}>
              {gameState.mode === "daily"
                ? "Günün krossvordu"
                : gameState.mode === "time-attack"
                  ? "Vaxtla yarış"
                  : puzzle.levelNumber
                    ? `Səviyyə ${puzzle.levelNumber}`
                    : puzzle.title}
            </span>

            <span
              className="inline-flex items-center gap-1 tabular-nums px-2 py-0.5 rounded-full"
              style={{
                backgroundColor: isTimeLow ? "var(--error-bg)" : "var(--surface-muted)",
                color: isTimeLow ? "var(--error)" : "var(--text-primary)",
              }}
            >
              <Clock className="w-3.5 h-3.5" />
              {formatTimer(displayedTime)}
            </span>

            <span
              className="inline-flex items-center gap-1 tabular-nums"
              style={{ color: "var(--text-primary)" }}
            >
              <Coins className="w-4 h-4 text-[#D4A000]" />
              {coins}
            </span>
          </div>

          {/* Progress Bar */}
          <div className="flex items-center gap-2 mt-1.5">
            <div
              className="flex-1 h-[6px] rounded-full overflow-hidden"
              style={{ backgroundColor: "var(--surface-muted)" }}
            >
              <div
                className="h-full rounded-full transition-all duration-200"
                style={{
                  width: `${progress.fillPercent}%`,
                  backgroundColor:
                    progress.isSolved ? "var(--success)" : "var(--accent-primary)",
                }}
              />
            </div>
            <span
              className="text-[11px] font-semibold tabular-nums w-8 text-right"
              style={{ color: "var(--text-secondary)" }}
            >
              {progress.fillPercent}%
            </span>
          </div>
        </div>
      </header>

      {/* === TOAST FEEDBACK === */}
      {toast && (
        <div
          role="status"
          className="fixed top-[104px] left-1/2 -translate-x-1/2 z-50 px-4 py-1.5 rounded-full text-xs font-semibold shadow-md border"
          style={{
            backgroundColor:
              toast.tone === "error"
                ? "var(--error)"
                : toast.tone === "success"
                  ? "var(--success)"
                  : "#101D32",
            color: "#FFFFFF",
            borderColor: "transparent",
          }}
        >
          {toast.text}
        </div>
      )}

      {/* === CROSSWORD GRID AREA === */}
      <CrosswordGrid
        puzzle={puzzle}
        userLetters={gameState.userLetters}
        revealedCells={gameState.revealedCells}
        verifiedCells={gameState.verifiedCells}
        wrongCells={gameState.wrongCells}
        selectedCell={gameState.selectedCell}
        selectedWordId={gameState.selectedWordId}
        onSelectAnswerCell={handleSelectAnswerCell}
        onSelectClue={handleSelectClue}
      />

      {/* === ACTIVE CLUE PANEL === */}
      <div
        className="shrink-0 border-t px-2 py-2"
        style={{
          backgroundColor: "var(--surface)",
          borderColor: "var(--border-subtle)",
        }}
      >
        <div className="max-w-xl mx-auto flex items-center gap-1.5">
          <button
            type="button"
            onClick={handlePrevClue}
            aria-label="Əvvəlki sual"
            className="w-9 h-9 shrink-0 flex items-center justify-center rounded-lg border active:opacity-70"
            style={{
              backgroundColor: "var(--surface-muted)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <ChevronLeft className="w-4.5 h-4.5" />
          </button>

          <div className="flex-1 min-w-0 px-1.5 text-center">
            {activeWord ? (
              <>
                <div className="flex items-center justify-center gap-2 text-[11px] font-semibold uppercase tracking-wide" style={{ color: "var(--text-secondary)" }}>
                  <span>{activeWord.answer.length} hərf</span>
                  <span>•</span>
                  <span>{DIRECTION_LABELS_AZ[activeWord.direction] ?? activeWord.direction}</span>
                </div>
                <p
                  className="text-[13.5px] font-semibold leading-snug line-clamp-2 mt-0.5"
                  style={{ color: "var(--text-primary)" }}
                >
                  {activeWord.clue}
                </p>
              </>
            ) : (
              <p className="text-xs" style={{ color: "var(--text-secondary)" }}>
                Başlamaq üçün xana seçin
              </p>
            )}
          </div>

          <button
            type="button"
            onClick={handleNextClue}
            aria-label="Növbəti sual"
            className="w-9 h-9 shrink-0 flex items-center justify-center rounded-lg border active:opacity-70"
            style={{
              backgroundColor: "var(--surface-muted)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <ChevronRight className="w-4.5 h-4.5" />
          </button>
        </div>

        {/* === ACTION BUTTONS: İpucu / Yoxla / Sil === */}
        <div className="max-w-xl mx-auto grid grid-cols-3 gap-2 mt-2">
          <button
            type="button"
            onClick={() => setShowHintModal(true)}
            className="h-9 rounded-lg border flex items-center justify-center gap-1.5 text-[13px] font-semibold active:scale-[0.98]"
            style={{
              backgroundColor: "var(--active-word)",
              borderColor: "#E6BC00",
              color: "#101D32",
            }}
          >
            <Lightbulb className="w-4 h-4" />
            İpucu
          </button>
          <button
            type="button"
            onClick={handleCheck}
            className="h-9 rounded-lg border flex items-center justify-center gap-1.5 text-[13px] font-semibold active:scale-[0.98]"
            style={{
              backgroundColor: "var(--success-bg)",
              borderColor: "var(--success)",
              color: "var(--success)",
            }}
          >
            <CheckCircle2 className="w-4 h-4" />
            Yoxla
          </button>
          <button
            type="button"
            onClick={handleBackspace}
            className="h-9 rounded-lg border flex items-center justify-center gap-1.5 text-[13px] font-semibold active:scale-[0.98]"
            style={{
              backgroundColor: "var(--surface-muted)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          >
            <Delete className="w-4 h-4" />
            Sil
          </button>
        </div>
      </div>

      {/* === CUSTOM 32-LETTER AZERBAIJANI KEYBOARD === */}
      <AzerbaijaniKeyboard
        onKey={handleEnterLetter}
        onBackspace={handleBackspace}
        hapticsEnabled={settings.haptics}
        compact={settings.keyboardLayout === "compact"}
        disabled={gameState.isCompleted || Boolean(gameState.isTimedOut) || isPaused}
      />

      {/* === HINT SHEET MODAL === */}
      {showHintModal && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/45 p-3"
          onClick={() => setShowHintModal(false)}
        >
          <div
            className="w-full max-w-md rounded-2xl border p-4 safe-bottom"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-3">
              <div>
                <h2 className="font-editorial text-xl font-bold">İpucu seçin</h2>
                <p className="text-xs" style={{ color: "var(--text-secondary)" }}>
                  Cari balans: <strong className="text-[#B88B00]">{coins} qızıl</strong>
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowHintModal(false)}
                aria-label="Bağla"
                className="w-8 h-8 rounded-lg flex items-center justify-center"
                style={{ backgroundColor: "var(--surface-muted)" }}
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-2">
              {(["reveal_letter", "show_mistakes", "extra_hint", "reveal_word"] as HintType[]).map(
                (type) => {
                  const meta = HINT_META[type];
                  const affordable = coins >= meta.price;
                  return (
                    <button
                      key={type}
                      type="button"
                      onClick={() => handleUseHint(type)}
                      className={`w-full flex items-center justify-between p-3 rounded-xl border text-left transition-opacity ${affordable ? "active:scale-[0.99]" : "opacity-55"}`}
                      style={{
                        backgroundColor: "var(--surface-muted)",
                        borderColor: "var(--border-subtle)",
                      }}
                    >
                      <div>
                        <div className="text-sm font-bold">{meta.label}</div>
                        <div className="text-xs" style={{ color: "var(--text-secondary)" }}>
                          {meta.description}
                        </div>
                      </div>
                      <span
                        className="shrink-0 ml-3 inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-bold text-[#101D32]"
                        style={{ backgroundColor: "var(--accent-primary)" }}
                      >
                        <Coins className="w-3.5 h-3.5" />
                        {meta.price}
                      </span>
                    </button>
                  );
                }
              )}
            </div>
          </div>
        </div>
      )}

      {/* === EXTRA HINT POPUP === */}
      {showExtraHintText && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-5"
          onClick={() => setShowExtraHintText(null)}
        >
          <div
            className="w-full max-w-sm rounded-2xl border p-5 text-center"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <Lightbulb className="w-8 h-8 mx-auto text-[#D4A000] mb-2" />
            <h3 className="font-editorial text-lg font-bold mb-1">Əlavə ipucu</h3>
            <p className="text-sm mb-4" style={{ color: "var(--text-secondary)" }}>
              {showExtraHintText}
            </p>
            <button
              type="button"
              onClick={() => setShowExtraHintText(null)}
              className="w-full h-10 rounded-xl font-bold text-[#101D32]"
              style={{ backgroundColor: "var(--accent-primary)" }}
            >
              Başa düşdüm
            </button>
          </div>
        </div>
      )}

      {/* === PAUSE MODAL === */}
      {isPaused && !gameState.isCompleted && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-5">
          <div
            className="w-full max-w-xs rounded-2xl border p-5 text-center"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <h2 className="font-editorial text-2xl font-bold mb-1">Fasilə</h2>
            <p className="text-sm mb-5" style={{ color: "var(--text-secondary)" }}>
              Tərəqqiniz avtomatik yadda saxlanılıb.
            </p>
            <div className="space-y-2.5">
              <button
                type="button"
                onClick={() => setIsPaused(false)}
                className="w-full h-11 rounded-xl font-bold flex items-center justify-center gap-2 text-[#101D32]"
                style={{ backgroundColor: "var(--accent-primary)" }}
              >
                <Play className="w-4 h-4" />
                Davam et
              </button>
              <button
                type="button"
                onClick={handleRestart}
                className="w-full h-10 rounded-xl font-semibold border flex items-center justify-center gap-2"
                style={{
                  backgroundColor: "var(--surface-muted)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <RotateCcw className="w-4 h-4" />
                Yenidən başla
              </button>
              <button
                type="button"
                onClick={() => router.push("/")}
                className="w-full h-10 rounded-xl font-semibold text-sm"
                style={{ color: "var(--text-secondary)" }}
              >
                Ana səhifə
              </button>
            </div>
          </div>
        </div>
      )}

      {/* === TIME OUT MODAL === */}
      {gameState.isTimedOut && !gameState.isCompleted && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-5">
          <div
            className="w-full max-w-xs rounded-2xl border p-5 text-center"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <Clock className="w-10 h-10 mx-auto mb-2" style={{ color: "var(--error)" }} />
            <h2 className="font-editorial text-2xl font-bold mb-1">Vaxt bitdi!</h2>
            <p className="text-sm mb-4" style={{ color: "var(--text-secondary)" }}>
              Tamamlanma: {progress.solvePercent}%
            </p>
            <div className="space-y-2">
              <button
                type="button"
                onClick={handleRestart}
                className="w-full h-11 rounded-xl font-bold text-[#101D32]"
                style={{ backgroundColor: "var(--accent-primary)" }}
              >
                Yenidən oyna
              </button>
              <button
                type="button"
                onClick={() => router.push("/")}
                className="w-full h-10 rounded-xl font-semibold text-sm"
                style={{ color: "var(--text-secondary)" }}
              >
                Ana səhifə
              </button>
            </div>
          </div>
        </div>
      )}

      {/* === COMPLETION SCREEN MODAL === */}
      {gameState.isCompleted && completionOutcome && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div
            className="w-full max-w-sm rounded-2xl border p-5 text-center"
            style={{
              backgroundColor: "var(--surface)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <div className="flex items-center justify-center gap-1.5 mb-2">
              {[1, 2, 3].map((n) => {
                const earned = n <= calculateStars(gameState.hintsUsed, gameState.mistakes);
                return (
                  <Star
                    key={n}
                    className={`w-9 h-9 ${earned ? "fill-[#FFD000] text-[#D4A000]" : "text-gray-300"}`}
                  />
                );
              })}
            </div>

            <h2 className="font-editorial text-3xl font-bold">Təbriklər!</h2>
            <p className="text-sm mt-1 mb-4" style={{ color: "var(--text-secondary)" }}>
              Krossvordu uğurla tamamladınız!
            </p>

            {completionOutcome.isNewPersonalBest && (
              <div
                className="inline-block px-3 py-1 rounded-full text-xs font-bold mb-3"
                style={{
                  backgroundColor: "var(--success-bg)",
                  color: "var(--success)",
                }}
              >
                Yeni şəxsi rekord!
              </div>
            )}

            <div className="grid grid-cols-2 gap-2 text-left mb-4">
              {[
                { label: "Yekun xal", value: gameState.score },
                { label: "Vaxt", value: formatTimer(gameState.elapsedSeconds) },
                { label: "Səhvlər", value: gameState.mistakes },
                { label: "İpucları", value: gameState.hintsUsed },
              ].map((stat) => (
                <div
                  key={stat.label}
                  className="p-2.5 rounded-xl border"
                  style={{
                    backgroundColor: "var(--surface-muted)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  <div className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
                    {stat.label}
                  </div>
                  <div className="text-base font-bold tabular-nums">{stat.value}</div>
                </div>
              ))}
            </div>

            {completionOutcome.coinsEarned > 0 && (
              <div
                className="flex items-center justify-center gap-1.5 py-2 rounded-xl text-sm font-bold mb-3 text-[#101D32]"
                style={{ backgroundColor: "var(--active-word)" }}
              >
                <Coins className="w-4 h-4 text-[#D4A000]" />+{completionOutcome.coinsEarned} qızıl qazandınız!
              </div>
            )}

            {completionOutcome.newlyUnlockedAchievements.length > 0 && (
              <div
                className="text-xs font-semibold px-3 py-2 rounded-xl mb-3"
                style={{
                  backgroundColor: "var(--success-bg)",
                  color: "var(--success)",
                }}
              >
                Yeni nailiyyət: {completionOutcome.newlyUnlockedAchievements.join(", ")}
              </div>
            )}

            <div className="space-y-2">
              <button
                type="button"
                onClick={handleNextLevel}
                className="w-full h-11 rounded-xl font-bold text-[#101D32]"
                style={{ backgroundColor: "var(--accent-primary)" }}
              >
                Növbəti səviyyə
              </button>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={handleRestart}
                  className="h-10 rounded-xl border font-semibold text-sm flex items-center justify-center gap-1.5"
                  style={{
                    backgroundColor: "var(--surface-muted)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  Yenidən oyna
                </button>
                <button
                  type="button"
                  onClick={handleShare}
                  className="h-10 rounded-xl border font-semibold text-sm flex items-center justify-center gap-1.5"
                  style={{
                    backgroundColor: "var(--surface-muted)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  <Share2 className="w-3.5 h-3.5" />
                  Nəticəni paylaş
                </button>
              </div>
              <button
                type="button"
                onClick={() => router.push("/")}
                className="w-full h-9 text-sm font-semibold"
                style={{ color: "var(--text-secondary)" }}
              >
                Ana səhifə
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
