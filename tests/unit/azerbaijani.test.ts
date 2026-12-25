import { describe, expect, it } from "vitest";
import {
  AZ_ALPHABET_LOWER,
  AZ_ALPHABET_UPPER,
  AZ_KEYBOARD_ROWS,
  isAzLetter,
  isValidAzWord,
  normalizeAnswer,
  toAzLower,
  toAzUpper,
} from "@/lib/localization/azerbaijani";

describe("Azerbaijani locale & keyboard", () => {
  it("contains exactly 32 uppercase and 32 lowercase letters without W", () => {
    expect(AZ_ALPHABET_UPPER).toHaveLength(32);
    expect(AZ_ALPHABET_LOWER).toHaveLength(32);
    expect(AZ_ALPHABET_UPPER).not.toContain("W");
    expect(AZ_ALPHABET_LOWER).not.toContain("w");
  });

  it("keyboard rows contain all 32 Azerbaijani letters exactly once without W", () => {
    const flat = AZ_KEYBOARD_ROWS.flat();
    expect(flat).toHaveLength(32);
    expect(new Set(flat).size).toBe(32);
    expect(flat).not.toContain("W");
    for (const letter of AZ_ALPHABET_UPPER) {
      expect(flat).toContain(letter);
    }
  });

  it("handles dotted/dotless I accurately in az-AZ", () => {
    expect(toAzUpper("i")).toBe("İ");
    expect(toAzUpper("ı")).toBe("I");
    expect(toAzLower("İ")).toBe("i");
    expect(toAzLower("I")).toBe("ı");
    expect(toAzUpper("bakı")).toBe("BAKI");
    expect(toAzUpper("şəki")).toBe("ŞƏKİ");
    expect(toAzLower("ŞƏKİ")).toBe("şəki");
  });

  it("never folds special Azerbaijani letters", () => {
    expect(toAzUpper("ə")).toBe("Ə");
    expect(toAzUpper("ş")).toBe("Ş");
    expect(toAzUpper("ç")).toBe("Ç");
    expect(toAzUpper("ğ")).toBe("Ğ");
    expect(toAzUpper("ü")).toBe("Ü");
    expect(toAzUpper("ö")).toBe("Ö");
    expect(normalizeAnswer("Gəncə-Şəki")).toBe("GƏNCƏŞƏKİ");
  });

  it("validates all 32 letters and rejects W", () => {
    for (const ch of AZ_ALPHABET_UPPER) {
      expect(isAzLetter(ch)).toBe(true);
    }
    expect(isAzLetter("W")).toBe(false);
    expect(isValidAzWord("BAZARDÜZÜ")).toBe(true);
    expect(isValidAzWord("WATER")).toBe(false);
  });
});
