"use client";

import React, { useMemo } from "react";
import type { GridCell } from "@/types/crossword";
import { buildArrowSvgGeometry } from "@/lib/crossword/directions";

interface ArrowOverlayProps {
  grid: GridCell[][];
  rows: number;
  columns: number;
  selectedWordId: string | null;
}

export const ArrowOverlay = React.memo(function ArrowOverlay({
  grid,
  rows,
  columns,
  selectedWordId,
}: ArrowOverlayProps) {
  const arrows = useMemo(() => {
    const list: Array<{
      key: string;
      wordId: string;
      pathD: string;
      headPoints: string;
      isActive: boolean;
    }> = [];

    for (const row of grid) {
      for (const cell of row) {
        if (cell.clues.length === 0) continue;
        const isDouble = cell.clues.length >= 2;
        for (const clue of cell.clues) {
          const geom = buildArrowSvgGeometry(
            { row: cell.row, col: cell.col },
            clue.arrowType,
            clue.slot,
            isDouble
          );
          list.push({
            key: `${cell.key}_${clue.wordId}_${clue.slot}`,
            wordId: clue.wordId,
            pathD: geom.pathD,
            headPoints: geom.headPoints,
            isActive: clue.wordId === selectedWordId,
          });
        }
      }
    }
    return list;
  }, [grid, selectedWordId]);

  const width = columns * 100;
  const height = rows * 100;

  return (
    <svg
      viewBox={`0 0 ${width} ${height}`}
      className="pointer-events-none absolute inset-0 w-full h-full overflow-visible"
      aria-hidden="true"
    >
      {/* Render inactive arrows first, active arrows on top */}
      {arrows
        .slice()
        .sort((a, b) => Number(a.isActive) - Number(b.isActive))
        .map((a) => {
          const stroke = a.isActive ? "#101D32" : "var(--grid-border)";
          const widthPx = a.isActive ? 7.5 : 5.5;
          return (
            <g key={a.key}>
              <path
                d={a.pathD}
                fill="none"
                stroke={stroke}
                strokeWidth={widthPx}
                strokeLinecap="round"
                strokeLinejoin="round"
                opacity={a.isActive ? 1 : 0.88}
              />
              <polygon
                points={a.headPoints}
                fill={stroke}
                opacity={a.isActive ? 1 : 0.9}
              />
            </g>
          );
        })}
    </svg>
  );
});
