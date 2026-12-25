import type { ArrowType, Direction, Position } from "@/types/crossword";

export interface Vector {
  dr: number;
  dc: number;
}

export const DIRECTION_VECTORS: Record<Direction, Vector> = {
  RIGHT: { dr: 0, dc: 1 },
  LEFT: { dr: 0, dc: -1 },
  DOWN: { dr: 1, dc: 0 },
  UP: { dr: -1, dc: 0 },
};

export const ALL_DIRECTIONS: ReadonlyArray<Direction> = ["RIGHT", "LEFT", "DOWN", "UP"];

export const ALL_ARROW_TYPES: ReadonlyArray<ArrowType> = [
  "RIGHT",
  "LEFT",
  "UP",
  "DOWN",
  "DOWN_RIGHT",
  "DOWN_LEFT",
  "UP_RIGHT",
  "UP_LEFT",
  "RIGHT_DOWN",
  "RIGHT_UP",
  "LEFT_DOWN",
  "LEFT_UP",
];

/**
 * Arrow semantics for Scandinavian crosswords (arrowwords):
 * - Straight arrow (e.g. "RIGHT"): step 1 cell RIGHT from cluePosition to startPosition; word runs RIGHT.
 * - Bent arrow "STEP_RUN" (e.g. "DOWN_RIGHT"): step 1 cell DOWN from cluePosition to startPosition; word runs RIGHT.
 */
export function parseArrowType(arrowType: ArrowType): {
  stepDirection: Direction;
  answerDirection: Direction;
  isBent: boolean;
} {
  switch (arrowType) {
    case "RIGHT":
      return { stepDirection: "RIGHT", answerDirection: "RIGHT", isBent: false };
    case "LEFT":
      return { stepDirection: "LEFT", answerDirection: "LEFT", isBent: false };
    case "DOWN":
      return { stepDirection: "DOWN", answerDirection: "DOWN", isBent: false };
    case "UP":
      return { stepDirection: "UP", answerDirection: "UP", isBent: false };
    case "DOWN_RIGHT":
      return { stepDirection: "DOWN", answerDirection: "RIGHT", isBent: true };
    case "DOWN_LEFT":
      return { stepDirection: "DOWN", answerDirection: "LEFT", isBent: true };
    case "UP_RIGHT":
      return { stepDirection: "UP", answerDirection: "RIGHT", isBent: true };
    case "UP_LEFT":
      return { stepDirection: "UP", answerDirection: "LEFT", isBent: true };
    case "RIGHT_DOWN":
      return { stepDirection: "RIGHT", answerDirection: "DOWN", isBent: true };
    case "RIGHT_UP":
      return { stepDirection: "RIGHT", answerDirection: "UP", isBent: true };
    case "LEFT_DOWN":
      return { stepDirection: "LEFT", answerDirection: "DOWN", isBent: true };
    case "LEFT_UP":
      return { stepDirection: "LEFT", answerDirection: "UP", isBent: true };
  }
}

export function getAnswerDirectionFromArrow(arrowType: ArrowType): Direction {
  return parseArrowType(arrowType).answerDirection;
}

export function getStepDirectionFromArrow(arrowType: ArrowType): Direction {
  return parseArrowType(arrowType).stepDirection;
}

export function isBentArrow(arrowType: ArrowType): boolean {
  return parseArrowType(arrowType).isBent;
}

export function isHorizontalDirection(direction: Direction): boolean {
  return direction === "RIGHT" || direction === "LEFT";
}

export function isVerticalDirection(direction: Direction): boolean {
  return direction === "DOWN" || direction === "UP";
}

export function computeStartFromClue(cluePosition: Position, arrowType: ArrowType): Position {
  const { stepDirection } = parseArrowType(arrowType);
  const vec = DIRECTION_VECTORS[stepDirection];
  return {
    row: cluePosition.row + vec.dr,
    col: cluePosition.col + vec.dc,
  };
}

export function computeWordCells(
  startPosition: Position,
  direction: Direction,
  length: number
): Position[] {
  const vec = DIRECTION_VECTORS[direction];
  const cells: Position[] = [];
  for (let i = 0; i < length; i++) {
    cells.push({
      row: startPosition.row + vec.dr * i,
      col: startPosition.col + vec.dc * i,
    });
  }
  return cells;
}

export function deriveArrowType(
  cluePosition: Position,
  startPosition: Position,
  direction: Direction
): ArrowType | null {
  const dr = startPosition.row - cluePosition.row;
  const dc = startPosition.col - cluePosition.col;
  let step: Direction | null = null;
  if (dr === 0 && dc === 1) step = "RIGHT";
  else if (dr === 0 && dc === -1) step = "LEFT";
  else if (dr === 1 && dc === 0) step = "DOWN";
  else if (dr === -1 && dc === 0) step = "UP";
  if (!step) return null;

  if (step === direction) return step;
  const candidate = `${step}_${direction}` as ArrowType;
  return ALL_ARROW_TYPES.includes(candidate) ? candidate : null;
}

export interface ArrowSvgGeometry {
  /** SVG path `d` attribute in grid-unit coordinates (1 unit = 1 cell) */
  pathD: string;
  /** SVG polygon points string for arrowhead */
  headPoints: string;
}

/**
 * Generates crisp SVG geometry in grid coordinate space (1 cell = 100 units)
 * linking the edge of the clue cell cleanly to the start of the answer cell.
 * Positioned neatly near the cell corner/edge so neither clue text nor answer letter is obscured.
 */
export function buildArrowSvgGeometry(
  cluePosition: Position,
  arrowType: ArrowType,
  slot: number,
  isDoubleClue: boolean
): ArrowSvgGeometry {
  const { stepDirection, answerDirection, isBent } = parseArrowType(arrowType);
  const S = 100;
  const cx = cluePosition.col * S;
  const cy = cluePosition.row * S;

  // Vertical anchor offset when double clue splits the cell horizontally
  const slotCenterY = isDoubleClue ? (slot === 0 ? cy + 25 : cy + 75) : cy + 50;

  let startX = cx + 50;
  let startY = slotCenterY;
  let endX = cx + 50;
  let endY = slotCenterY;
  let midX: number | null = null;
  let midY: number | null = null;
  let headDir: Direction = answerDirection;

  if (!isBent) {
    switch (stepDirection) {
      case "RIGHT":
        startX = cx + 92;
        startY = slotCenterY;
        endX = cx + 114;
        endY = slotCenterY;
        headDir = "RIGHT";
        break;
      case "LEFT":
        startX = cx + 8;
        startY = slotCenterY;
        endX = cx - 14;
        endY = slotCenterY;
        headDir = "LEFT";
        break;
      case "DOWN":
        startX = cx + 50;
        startY = cy + 92;
        endX = cx + 50;
        endY = cy + 114;
        headDir = "DOWN";
        break;
      case "UP":
        startX = cx + 50;
        startY = cy + 8;
        endX = cx + 50;
        endY = cy - 14;
        headDir = "UP";
        break;
    }
  } else {
    // Bent arrow starts at the clue cell edge closest to the start cell,
    // drops slightly into the start cell margin, then turns in answerDirection.
    const margin = 15;
    switch (arrowType) {
      case "DOWN_RIGHT":
        startX = cx + margin;
        startY = cy + 92;
        midX = cx + margin;
        midY = cy + 117;
        endX = cx + 38;
        endY = cy + 117;
        headDir = "RIGHT";
        break;
      case "DOWN_LEFT":
        startX = cx + S - margin;
        startY = cy + 92;
        midX = cx + S - margin;
        midY = cy + 117;
        endX = cx + S - 38;
        endY = cy + 117;
        headDir = "LEFT";
        break;
      case "UP_RIGHT":
        startX = cx + margin;
        startY = cy + 8;
        midX = cx + margin;
        midY = cy - 17;
        endX = cx + 38;
        endY = cy - 17;
        headDir = "RIGHT";
        break;
      case "UP_LEFT":
        startX = cx + S - margin;
        startY = cy + 8;
        midX = cx + S - margin;
        midY = cy - 17;
        endX = cx + S - 38;
        endY = cy - 17;
        headDir = "LEFT";
        break;
      case "RIGHT_DOWN":
        startX = cx + 92;
        startY = isDoubleClue ? slotCenterY : cy + margin;
        midX = cx + 116;
        midY = startY;
        endX = cx + 116;
        endY = isDoubleClue ? Math.min(cy + 136, startY + 28) : cy + 38;
        headDir = "DOWN";
        break;
      case "RIGHT_UP":
        startX = cx + 92;
        startY = isDoubleClue ? slotCenterY : cy + S - margin;
        midX = cx + 116;
        midY = startY;
        endX = cx + 116;
        endY = isDoubleClue ? Math.max(cy - 36, startY - 28) : cy + S - 38;
        headDir = "UP";
        break;
      case "LEFT_DOWN":
        startX = cx + 8;
        startY = isDoubleClue ? slotCenterY : cy + margin;
        midX = cx - 16;
        midY = startY;
        endX = cx - 16;
        endY = isDoubleClue ? Math.min(cy + 136, startY + 28) : cy + 38;
        headDir = "DOWN";
        break;
      case "LEFT_UP":
        startX = cx + 8;
        startY = isDoubleClue ? slotCenterY : cy + S - margin;
        midX = cx - 16;
        midY = startY;
        endX = cx - 16;
        endY = isDoubleClue ? Math.max(cy - 36, startY - 28) : cy + S - 38;
        headDir = "UP";
        break;
      default:
        break;
    }
  }

  const pathD =
    midX !== null && midY !== null
      ? `M ${startX} ${startY} L ${midX} ${midY} L ${endX} ${endY}`
      : `M ${startX} ${startY} L ${endX} ${endY}`;

  // Build crisp triangular arrowhead aligned with headDir
  const hw = 7.5; // half-width
  const hl = 11; // tip length
  let headPoints = "";
  switch (headDir) {
    case "RIGHT":
      headPoints = `${endX + hl * 0.55},${endY} ${endX - hl * 0.45},${endY - hw} ${endX - hl * 0.45},${endY + hw}`;
      break;
    case "LEFT":
      headPoints = `${endX - hl * 0.55},${endY} ${endX + hl * 0.45},${endY - hw} ${endX + hl * 0.45},${endY + hw}`;
      break;
    case "DOWN":
      headPoints = `${endX},${endY + hl * 0.55} ${endX - hw},${endY - hl * 0.45} ${endX + hw},${endY - hl * 0.45}`;
      break;
    case "UP":
      headPoints = `${endX},${endY - hl * 0.55} ${endX - hw},${endY + hl * 0.45} ${endX + hw},${endY + hl * 0.45}`;
      break;
  }

  return { pathD, headPoints };
}
