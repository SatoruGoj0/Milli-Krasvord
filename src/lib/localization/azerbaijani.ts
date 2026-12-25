/**
 * Azerbaijani (az-AZ) alphabet, locale-safe casing, and keyboard layout helpers.
 * Pure TypeScript — deterministic across Node, desktop browsers, and Android WebView.
 */

export const AZ_ALPHABET_UPPER = [
  "A", "B", "C", "Ç", "D", "E", "Ə", "F",
  "G", "Ğ", "H", "X", "I", "İ", "J", "K",
  "Q", "L", "M", "N", "O", "Ö", "P", "R",
  "S", "Ş", "T", "U", "Ü", "V", "Y", "Z",
] as const;

export const AZ_ALPHABET_LOWER = [
  "a", "b", "c", "ç", "d", "e", "ə", "f",
  "g", "ğ", "h", "x", "ı", "i", "j", "k",
  "q", "l", "m", "n", "o", "ö", "p", "r",
  "s", "ş", "t", "u", "ü", "v", "y", "z",
] as const;

export const AZ_LETTER_SET: ReadonlySet<string> = new Set(AZ_ALPHABET_UPPER);

/**
 * Keyboard layout per specification Section 15 (strictly no W, exactly 32 letters).
 */
export const AZ_KEYBOARD_ROWS: ReadonlyArray<ReadonlyArray<string>> = [
  ["Q", "Ü", "E", "R", "T", "Y", "U", "İ", "O", "P", "Ö", "Ğ"],
  ["A", "S", "D", "F", "G", "H", "J", "K", "L", "I", "Ə"],
  ["Z", "X", "C", "V", "B", "N", "M", "Ç", "Ş"],
];

/**
 * Convert text to Azerbaijani uppercase with Unicode NFC normalization.
 * Explicitly handles dotted/dotless I so behavior never depends on host ICU locale.
 * Never folds Ə->E, Ş->S, Ç->C, Ğ->G, Ü->U, Ö->O, İ->I.
 */
export function toAzUpper(input: string): string {
  const nfc = input.normalize("NFC");
  let out = "";
  for (const ch of nfc) {
    if (ch === "i") out += "İ";
    else if (ch === "ı") out += "I";
    else if (ch === "ə") out += "Ə";
    else if (ch === "ğ") out += "Ğ";
    else if (ch === "ş") out += "Ş";
    else if (ch === "ç") out += "Ç";
    else if (ch === "ö") out += "Ö";
    else if (ch === "ü") out += "Ü";
    else out += ch.toLocaleUpperCase("az-AZ");
  }
  return out.normalize("NFC");
}

/**
 * Convert text to Azerbaijani lowercase with Unicode NFC normalization.
 * Explicitly handles İ->i and I->ı.
 */
export function toAzLower(input: string): string {
  const nfc = input.normalize("NFC");
  let out = "";
  for (const ch of nfc) {
    if (ch === "İ") out += "i";
    else if (ch === "I") out += "ı";
    else if (ch === "Ə") out += "ə";
    else if (ch === "Ğ") out += "ğ";
    else if (ch === "Ş") out += "ş";
    else if (ch === "Ç") out += "ç";
    else if (ch === "Ö") out += "ö";
    else if (ch === "Ü") out += "ü";
    else out += ch.toLocaleLowerCase("az-AZ");
  }
  return out.normalize("NFC");
}

/**
 * Check whether a single character is one of the 32 valid Azerbaijani uppercase letters.
 */
export function isAzLetter(ch: string): boolean {
  if (!ch) return false;
  const upper = toAzUpper(ch);
  return upper.length === 1 && AZ_LETTER_SET.has(upper);
}

/**
 * Check whether an entire normalized word contains only valid Azerbaijani letters.
 */
export function isValidAzWord(word: string): boolean {
  if (!word || word.length === 0) return false;
  const nfc = toAzUpper(word);
  for (const ch of nfc) {
    if (!AZ_LETTER_SET.has(ch)) return false;
  }
  return true;
}

/**
 * Normalize an answer for grid storage: Azerbaijani uppercase, NFC, strip spaces/punctuation.
 */
export function normalizeAnswer(raw: string): string {
  const upper = toAzUpper(raw);
  let out = "";
  for (const ch of upper) {
    if (AZ_LETTER_SET.has(ch)) {
      out += ch;
    }
  }
  return out;
}

/**
 * Split a string safely into grapheme/codepoint letters in NFC.
 */
export function splitAzLetters(word: string): string[] {
  return Array.from(toAzUpper(word));
}

/**
 * Format a date string in YYYY-MM-DD for Asia/Baku timezone (Daily Crossword).
 */
export function formatBakuDate(date: Date = new Date()): string {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Baku",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);
  const y = parts.find((p) => p.type === "year")?.value ?? "2026";
  const m = parts.find((p) => p.type === "month")?.value ?? "01";
  const d = parts.find((p) => p.type === "day")?.value ?? "01";
  return `${y}-${m}-${d}`;
}

/**
 * Format Baku date in readable Azerbaijani (e.g., "24 dekabr 2026").
 */
export function formatBakuReadableDate(date: Date = new Date()): string {
  const months = [
    "yanvar", "fevral", "mart", "aprel", "may", "iyun",
    "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr",
  ];
  const ymd = formatBakuDate(date);
  const [y, m, d] = ymd.split("-").map(Number);
  const monthName = months[(m ?? 1) - 1] ?? "";
  return `${d ?? 1} ${monthName} ${y ?? 2026}`;
}

/**
 * Get the previous calendar day in YYYY-MM-DD given a YYYY-MM-DD string.
 */
export function previousDateKey(ymd: string): string {
  const [y, m, d] = ymd.split("-").map(Number);
  const dt = new Date(Date.UTC(y ?? 2026, (m ?? 1) - 1, d ?? 1));
  dt.setUTCDate(dt.getUTCDate() - 1);
  return dt.toISOString().slice(0, 10);
}

/**
 * Format elapsed seconds as MM:SS or HH:MM:SS.
 */
export function formatTimer(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const hrs = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;
  const mm = String(mins).padStart(2, "0");
  const ss = String(secs).padStart(2, "0");
  if (hrs > 0) {
    return `${String(hrs).padStart(2, "0")}:${mm}:${ss}`;
  }
  return `${mm}:${ss}`;
}

export const DIRECTION_LABELS_AZ: Record<string, string> = {
  RIGHT: "Sağa",
  LEFT: "Sola",
  DOWN: "Aşağı",
  UP: "Yuxarı",
};
