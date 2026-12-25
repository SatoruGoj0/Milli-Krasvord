"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Maximize2, Minus, Plus } from "lucide-react";
import type { CrosswordPuzzle, GridCell, Position } from "@/types/crossword";
import { createGrid, getWordById } from "@/lib/crossword/engine";
import { ArrowOverlay } from "./ArrowOverlay";

interface GridCellItemProps {
  cell: GridCell;
  cellSize: number;
  letter: string;
  isSelected: boolean;
  isInActiveWord: boolean;
  isRevealed: boolean;
  isWrong: boolean;
  isVerified: boolean;
  selectedWordId: string | null;
  onSelectAnswerCell: (pos: Position) => void;
  onSelectClue: (wordId: string) => void;
}

const GridCellItem = React.memo(function GridCellItem({
  cell,
  cellSize,
  letter,
  isSelected,
  isInActiveWord,
  isRevealed,
  isWrong,
  isVerified,
  selectedWordId,
  onSelectAnswerCell,
  onSelectClue,
}: GridCellItemProps) {
  if (cell.kind === "blocked" || cell.kind === "empty") {
    return (
      <div
        className="w-full h-full"
        style={{
          backgroundColor: "var(--blocked-cell)",
          borderRight: "1px solid var(--grid-border)",
          borderBottom: "1px solid var(--grid-border)",
        }}
        aria-hidden="true"
      />
    );
  }

  if (cell.kind === "clue" || cell.kind === "double_clue") {
    const isDouble = cell.clues.length >= 2;
    const clueFontPx = Math.max(6, Math.min(10.5, cellSize * (isDouble ? 0.165 : 0.2)));

    return (
      <div
        className="relative w-full h-full flex flex-col overflow-hidden"
        style={{
          backgroundColor: "var(--clue-cell)",
          borderRight: "1px solid var(--grid-border)",
          borderBottom: "1px solid var(--grid-border)",
        }}
      >
        {cell.clues.map((clue, idx) => {
          const isClueActive = clue.wordId === selectedWordId;
          return (
            <button
              key={`${clue.wordId}_${clue.slot}`}
              type="button"
              onClick={() => onSelectClue(clue.wordId)}
              aria-label={`Sual: ${clue.clue}`}
              className="flex-1 w-full px-0.5 flex items-center justify-center text-center leading-[1.06] font-semibold transition-colors overflow-hidden"
              style={{
                backgroundColor: isClueActive ? "var(--active-word)" : "transparent",
                color: isClueActive ? "#101D32" : "var(--clue-text)",
                fontSize: `${clueFontPx}px`,
                borderTop: isDouble && idx > 0 ? "1px solid var(--grid-border)" : "none",
                wordBreak: "break-word",
              }}
            >
              <span className="line-clamp-2 px-[1px]">{clue.shortClue}</span>
            </button>
          );
        })}
      </div>
    );
  }

  // Answer cell
  let bg = "var(--answer-cell)";
  let textColor = "var(--text-primary)";

  if (isSelected) {
    bg = "var(--active-cell)";
    textColor = "var(--active-cell-text)";
  } else if (isInActiveWord) {
    bg = "var(--active-word)";
    textColor = "#101D32";
  } else if (isRevealed) {
    bg = "var(--revealed-bg)";
    textColor = "var(--revealed-text)";
  } else if (isWrong) {
    bg = "var(--error-bg)";
    textColor = "var(--error)";
  }

  if (isSelected && isWrong) {
    textColor = "var(--error)";
  } else if (isInActiveWord && isRevealed && !isSelected) {
    textColor = "var(--revealed-text)";
  } else if (isInActiveWord && isWrong && !isSelected) {
    textColor = "var(--error)";
  }

  const letterFontPx = Math.max(12, Math.min(26, cellSize * 0.54));

  return (
    <button
      type="button"
      onClick={() => onSelectAnswerCell({ row: cell.row, col: cell.col })}
      aria-label={`Sətir ${cell.row + 1}, sütun ${cell.col + 1}${letter ? `, hərf ${letter}` : ", boş"}${isWrong ? ", səhv" : ""}${isRevealed ? ", ipucu ilə açılıb" : ""}`}
      aria-pressed={isSelected}
      className="relative w-full h-full flex items-center justify-center font-editorial font-bold select-none transition-colors duration-100 focus:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-[#101D32]"
      style={{
        backgroundColor: bg,
        color: textColor,
        fontSize: `${letterFontPx}px`,
        lineHeight: 1,
        borderRight: "1px solid var(--grid-border)",
        borderBottom: "1px solid var(--grid-border)",
      }}
    >
      {letter}
      {/* Non-color error indicator dot/bar for accessibility */}
      {isWrong && (
        <span
          aria-hidden="true"
          className="absolute bottom-[2px] left-1/2 -translate-x-1/2 w-[55%] h-[2.5px] rounded-full"
          style={{ backgroundColor: "var(--error)" }}
        />
      )}
      {isRevealed && !isWrong && (
        <span
          aria-hidden="true"
          className="absolute top-[2px] right-[2px] w-[5px] h-[5px] rounded-full"
          style={{ backgroundColor: "var(--revealed-text)" }}
        />
      )}
      {isVerified && !isRevealed && !isWrong && !isSelected && (
        <span
          aria-hidden="true"
          className="absolute bottom-[2px] right-[2px] w-[4px] h-[4px] rounded-full opacity-75"
          style={{ backgroundColor: "var(--success)" }}
        />
      )}
    </button>
  );
});

interface CrosswordGridProps {
  puzzle: CrosswordPuzzle;
  userLetters: Record<string, string>;
  revealedCells: string[];
  verifiedCells: string[];
  wrongCells: string[];
  selectedCell: Position | null;
  selectedWordId: string | null;
  onSelectAnswerCell: (pos: Position) => void;
  onSelectClue: (wordId: string) => void;
}

export function CrosswordGrid({
  puzzle,
  userLetters,
  revealedCells,
  verifiedCells,
  wrongCells,
  selectedCell,
  selectedWordId,
  onSelectAnswerCell,
  onSelectClue,
}: CrosswordGridProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const [viewport, setViewport] = useState({ width: 360, height: 320 });
  const [zoom, setZoom] = useState(1);
  const [pan, setPan] = useState({ x: 0, y: 0 });
  const isLargeGrid = puzzle.rows >= 12 || puzzle.columns >= 12;

  // Pointer gesture tracking for smooth pan & pinch-zoom without accidental taps
  const pointersRef = useRef<Map<number, { x: number; y: number }>>(new Map());
  const dragMovedRef = useRef(false);
  const lastTapRef = useRef<number>(0);
  const pinchStartRef = useRef<{ dist: number; zoom: number } | null>(null);
  const panStartRef = useRef<{ x: number; y: number; px: number; py: number } | null>(null);

  const grid = useMemo(() => createGrid(puzzle), [puzzle]);
  const activeWord = useMemo(
    () => getWordById(puzzle, selectedWordId),
    [puzzle, selectedWordId]
  );

  const activeWordCellKeys = useMemo(() => {
    const s = new Set<string>();
    if (activeWord) {
      for (const p of activeWord.cells) s.add(`${p.row},${p.col}`);
    }
    return s;
  }, [activeWord]);

  const revealedSet = useMemo(() => new Set(revealedCells), [revealedCells]);
  const verifiedSet = useMemo(() => new Set(verifiedCells), [verifiedCells]);
  const wrongSet = useMemo(() => new Set(wrongCells), [wrongCells]);

  // Measure available container space dynamically
  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const update = () => {
      setViewport({ width: el.clientWidth, height: el.clientHeight });
    };
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  // Reset zoom/pan when puzzle changes
  useEffect(() => {
    setZoom(isLargeGrid ? 1.35 : 1);
    setPan({ x: 0, y: 0 });
  }, [puzzle.id, isLargeGrid]);

  // Compute ideal fit cell size
  const pad = 10;
  const availW = Math.max(180, viewport.width - pad * 2);
  const availH = Math.max(160, viewport.height - pad * 2);
  const baseCellSize = Math.floor(
    Math.min(availW / puzzle.columns, availH / puzzle.rows)
  );
  const gridW = baseCellSize * puzzle.columns;
  const gridH = baseCellSize * puzzle.rows;

  const clampPan = useCallback(
    (nx: number, ny: number, z: number) => {
      if (z <= 1.02) return { x: 0, y: 0 };
      const maxX = Math.max(0, (gridW * z - viewport.width) / 2 + 28);
      const maxY = Math.max(0, (gridH * z - viewport.height) / 2 + 28);
      return {
        x: Math.max(-maxX, Math.min(maxX, nx)),
        y: Math.max(-maxY, Math.min(maxY, ny)),
      };
    },
    [gridW, gridH, viewport.width, viewport.height]
  );

  // Auto-center active word on large grids when user switches word
  useEffect(() => {
    if (!activeWord || zoom <= 1.15) return;
    const mid = activeWord.cells[Math.floor(activeWord.cells.length / 2)];
    if (!mid) return;
    const cellCenterX = (mid.col + 0.5) * baseCellSize - gridW / 2;
    const cellCenterY = (mid.row + 0.5) * baseCellSize - gridH / 2;
    setPan(clampPan(-cellCenterX * zoom, -cellCenterY * zoom, zoom));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedWordId]);

  const handleResetZoom = () => {
    setZoom(1);
    setPan({ x: 0, y: 0 });
  };

  const handleZoomStep = (delta: number) => {
    setZoom((prev) => {
      const next = Math.max(1, Math.min(2.8, Number((prev + delta).toFixed(2))));
      setPan((p) => clampPan(p.x, p.y, next));
      return next;
    });
  };

  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    dragMovedRef.current = false;

    if (pointersRef.current.size === 2) {
      const pts = Array.from(pointersRef.current.values());
      const dist = Math.hypot(pts[0]!.x - pts[1]!.x, pts[0]!.y - pts[1]!.y);
      pinchStartRef.current = { dist, zoom };
    } else if (pointersRef.current.size === 1) {
      panStartRef.current = { x: e.clientX, y: e.clientY, px: pan.x, py: pan.y };
    }
  };

  const onPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!pointersRef.current.has(e.pointerId)) return;
    pointersRef.current.set(e.pointerId, { x: e.clientX, y: e.clientY });

    if (pointersRef.current.size === 2 && pinchStartRef.current) {
      const pts = Array.from(pointersRef.current.values());
      const dist = Math.hypot(pts[0]!.x - pts[1]!.x, pts[0]!.y - pts[1]!.y);
      const ratio = dist / Math.max(1, pinchStartRef.current.dist);
      const nextZ = Math.max(1, Math.min(2.8, pinchStartRef.current.zoom * ratio));
      dragMovedRef.current = true;
      setZoom(nextZ);
      setPan((p) => clampPan(p.x, p.y, nextZ));
    } else if (pointersRef.current.size === 1 && panStartRef.current && zoom > 1.02) {
      const dx = e.clientX - panStartRef.current.x;
      const dy = e.clientY - panStartRef.current.y;
      if (Math.hypot(dx, dy) > 8) {
        dragMovedRef.current = true;
        setPan(clampPan(panStartRef.current.px + dx, panStartRef.current.py + dy, zoom));
      }
    }
  };

  const onPointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    pointersRef.current.delete(e.pointerId);
    if (pointersRef.current.size < 2) pinchStartRef.current = null;
    if (pointersRef.current.size === 0) panStartRef.current = null;
  };

  const onDoubleClick = () => {
    const now = Date.now();
    if (now - lastTapRef.current < 120) return;
    lastTapRef.current = now;
    if (zoom > 1.2) {
      handleResetZoom();
    } else {
      const nextZ = isLargeGrid ? 2.0 : 1.7;
      setZoom(nextZ);
      setPan((p) => clampPan(p.x, p.y, nextZ));
    }
  };

  const handleCellClickAnswer = useCallback(
    (pos: Position) => {
      if (dragMovedRef.current) return;
      onSelectAnswerCell(pos);
    },
    [onSelectAnswerCell]
  );

  const handleCellClickClue = useCallback(
    (wordId: string) => {
      if (dragMovedRef.current) return;
      onSelectClue(wordId);
    },
    [onSelectClue]
  );

  return (
    <div
      ref={containerRef}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerUp}
      onPointerCancel={onPointerUp}
      onDoubleClick={onDoubleClick}
      className="relative flex-1 w-full min-h-0 flex items-center justify-center overflow-hidden touch-none select-none"
    >
      <div
        className="relative will-change-transform"
        style={{
          transform: `translate3d(${pan.x}px, ${pan.y}px, 0) scale(${zoom})`,
          transformOrigin: "center center",
          transition: pointersRef.current.size > 0 ? "none" : "transform 160ms ease-out",
        }}
      >
        <div
          role="grid"
          aria-label={puzzle.title}
          className="relative grid"
          style={{
            width: `${gridW}px`,
            height: `${gridH}px`,
            gridTemplateColumns: `repeat(${puzzle.columns}, ${baseCellSize}px)`,
            gridTemplateRows: `repeat(${puzzle.rows}, ${baseCellSize}px)`,
            borderTop: "2px solid var(--grid-border)",
            borderLeft: "2px solid var(--grid-border)",
            boxSizing: "content-box",
          }}
        >
          {grid.map((row) =>
            row.map((cell) => {
              const isSelected =
                selectedCell !== null &&
                selectedCell.row === cell.row &&
                selectedCell.col === cell.col;
              return (
                <GridCellItem
                  key={cell.key}
                  cell={cell}
                  cellSize={baseCellSize}
                  letter={userLetters[cell.key] ?? ""}
                  isSelected={isSelected}
                  isInActiveWord={activeWordCellKeys.has(cell.key)}
                  isRevealed={revealedSet.has(cell.key)}
                  isWrong={wrongSet.has(cell.key)}
                  isVerified={verifiedSet.has(cell.key)}
                  selectedWordId={selectedWordId}
                  onSelectAnswerCell={handleCellClickAnswer}
                  onSelectClue={handleCellClickClue}
                />
              );
            })
          )}
          <ArrowOverlay
            grid={grid}
            rows={puzzle.rows}
            columns={puzzle.columns}
            selectedWordId={selectedWordId}
          />
        </div>
      </div>

      {/* Compact zoom pill (always accessible for large grids and desktop) */}
      {(isLargeGrid || zoom > 1.05) && (
        <div
          className="absolute top-1.5 right-2 z-20 flex items-center gap-0.5 rounded-full border px-1 py-0.5 shadow-sm"
          style={{
            backgroundColor: "var(--surface)",
            borderColor: "var(--border-subtle)",
          }}
        >
          <button
            type="button"
            onClick={() => handleZoomStep(-0.3)}
            aria-label="Kiçilt"
            className="w-6 h-6 flex items-center justify-center rounded-full"
            style={{ color: "var(--text-primary)" }}
          >
            <Minus className="w-3.5 h-3.5" />
          </button>
          <span className="text-[10px] font-semibold tabular-nums px-1" style={{ color: "var(--text-secondary)" }}>
            {Math.round(zoom * 100)}%
          </span>
          <button
            type="button"
            onClick={() => handleZoomStep(0.3)}
            aria-label="Böyüt"
            className="w-6 h-6 flex items-center justify-center rounded-full"
            style={{ color: "var(--text-primary)" }}
          >
            <Plus className="w-3.5 h-3.5" />
          </button>
          {zoom > 1.05 && (
            <button
              type="button"
              onClick={handleResetZoom}
              aria-label="Ekrana sığdır"
              className="w-6 h-6 flex items-center justify-center rounded-full"
              style={{ color: "var(--text-primary)" }}
            >
              <Maximize2 className="w-3 h-3" />
            </button>
          )}
        </div>
      )}
    </div>
  );
}
