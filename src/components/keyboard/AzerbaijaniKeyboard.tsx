"use client";

import React, { useRef } from "react";
import { Delete } from "lucide-react";
import { AZ_KEYBOARD_ROWS } from "@/lib/localization/azerbaijani";
import { triggerKeyHaptic } from "@/lib/platform/haptics";

interface AzerbaijaniKeyboardProps {
  onKey: (letter: string) => void;
  onBackspace: () => void;
  hapticsEnabled: boolean;
  compact?: boolean;
  disabled?: boolean;
}

export const AzerbaijaniKeyboard = React.memo(function AzerbaijaniKeyboard({
  onKey,
  onBackspace,
  hapticsEnabled,
  compact = false,
  disabled = false,
}: AzerbaijaniKeyboardProps) {
  const holdTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const repeatTimerRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const stopHoldDelete = () => {
    if (holdTimerRef.current) {
      clearTimeout(holdTimerRef.current);
      holdTimerRef.current = null;
    }
    if (repeatTimerRef.current) {
      clearInterval(repeatTimerRef.current);
      repeatTimerRef.current = null;
    }
  };

  const handleBackspaceDown = (e: React.PointerEvent) => {
    e.preventDefault();
    if (disabled) return;
    void triggerKeyHaptic(hapticsEnabled);
    onBackspace();
    stopHoldDelete();
    holdTimerRef.current = setTimeout(() => {
      repeatTimerRef.current = setInterval(() => {
        onBackspace();
      }, 75);
    }, 360);
  };

  const keyHeightClass = compact ? "h-[38px]" : "h-[43px]";
  const fontClass = compact ? "text-[14px]" : "text-[15.5px]";

  return (
    <div
      role="group"
      aria-label="Azərbaycan klaviaturası"
      className="w-full kb-no-select safe-bottom px-1 pt-1.5 pb-1.5"
      style={{
        backgroundColor: "var(--kb-bg)",
        borderTop: "1px solid var(--border-subtle)",
      }}
    >
      <div className="max-w-xl mx-auto flex flex-col gap-[5px]">
        {/* Row 1: 12 keys (Q Ü E R T Y U İ O P Ö Ğ) */}
        <div className="grid grid-cols-12 gap-[3px]">
          {AZ_KEYBOARD_ROWS[0]!.map((letter) => (
            <button
              key={letter}
              type="button"
              disabled={disabled}
              aria-label={`Hərf ${letter}`}
              onPointerDown={(e) => {
                e.preventDefault();
                if (disabled) return;
                void triggerKeyHaptic(hapticsEnabled);
                onKey(letter);
              }}
              className={`${keyHeightClass} ${fontClass} rounded-[6px] font-semibold flex items-center justify-center border active:scale-95 active:bg-[#FFD000] active:text-[#101D32] transition-transform duration-75 shadow-[0_1px_0_rgba(16,29,50,0.16)]`}
              style={{
                backgroundColor: "var(--kb-key)",
                borderColor: "var(--kb-key-border)",
                color: "var(--kb-key-text)",
              }}
            >
              {letter}
            </button>
          ))}
        </div>

        {/* Row 2: 11 keys (A S D F G H J K L I Ə) */}
        <div className="grid grid-cols-11 gap-[3.5px] px-[2%]">
          {AZ_KEYBOARD_ROWS[1]!.map((letter) => (
            <button
              key={letter}
              type="button"
              disabled={disabled}
              aria-label={`Hərf ${letter}`}
              onPointerDown={(e) => {
                e.preventDefault();
                if (disabled) return;
                void triggerKeyHaptic(hapticsEnabled);
                onKey(letter);
              }}
              className={`${keyHeightClass} ${fontClass} rounded-[6px] font-semibold flex items-center justify-center border active:scale-95 active:bg-[#FFD000] active:text-[#101D32] transition-transform duration-75 shadow-[0_1px_0_rgba(16,29,50,0.16)]`}
              style={{
                backgroundColor: "var(--kb-key)",
                borderColor: "var(--kb-key-border)",
                color: "var(--kb-key-text)",
              }}
            >
              {letter}
            </button>
          ))}
        </div>

        {/* Row 3: 9 keys + Backspace (Z X C V B N M Ç Ş ⌫) */}
        <div className="flex gap-[3.5px] px-[1.5%]">
          {AZ_KEYBOARD_ROWS[2]!.map((letter) => (
            <button
              key={letter}
              type="button"
              disabled={disabled}
              aria-label={`Hərf ${letter}`}
              onPointerDown={(e) => {
                e.preventDefault();
                if (disabled) return;
                void triggerKeyHaptic(hapticsEnabled);
                onKey(letter);
              }}
              className={`flex-1 ${keyHeightClass} ${fontClass} rounded-[6px] font-semibold flex items-center justify-center border active:scale-95 active:bg-[#FFD000] active:text-[#101D32] transition-transform duration-75 shadow-[0_1px_0_rgba(16,29,50,0.16)]`}
              style={{
                backgroundColor: "var(--kb-key)",
                borderColor: "var(--kb-key-border)",
                color: "var(--kb-key-text)",
              }}
            >
              {letter}
            </button>
          ))}
          <button
            type="button"
            disabled={disabled}
            aria-label="Sil"
            onPointerDown={handleBackspaceDown}
            onPointerUp={stopHoldDelete}
            onPointerLeave={stopHoldDelete}
            onPointerCancel={stopHoldDelete}
            className={`w-[54px] shrink-0 ${keyHeightClass} rounded-[6px] font-semibold flex items-center justify-center border active:scale-95 active:bg-[#FFD000] active:text-[#101D32] transition-transform duration-75 shadow-[0_1px_0_rgba(16,29,50,0.16)]`}
            style={{
              backgroundColor: "var(--clue-cell)",
              borderColor: "var(--kb-key-border)",
              color: "var(--text-primary)",
            }}
          >
            <Delete className="w-[18px] h-[18px]" strokeWidth={2.2} />
          </button>
        </div>
      </div>
    </div>
  );
});
