"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import { ArrowLeft, Moon, Monitor, Sun, Trash2 } from "lucide-react";
import { useAppStore } from "@/stores/useAppStore";
import type { ThemePreference } from "@/types/crossword";

function ToggleRow({
  label,
  description,
  checked,
  onToggle,
}: {
  label: string;
  description?: string;
  checked: boolean;
  onToggle: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onToggle}
      role="switch"
      aria-checked={checked}
      className="w-full flex items-center justify-between gap-3 py-3 border-b last:border-b-0 text-left"
      style={{ borderColor: "var(--border-subtle)" }}
    >
      <div>
        <div className="text-sm font-semibold">{label}</div>
        {description && (
          <div className="text-xs mt-0.5" style={{ color: "var(--text-secondary)" }}>
            {description}
          </div>
        )}
      </div>
      <span
        className="w-11 h-6 rounded-full p-0.5 transition-colors shrink-0 flex items-center"
        style={{
          backgroundColor: checked ? "var(--success)" : "var(--clue-cell)",
          justifyContent: checked ? "flex-end" : "flex-start",
        }}
      >
        <span className="w-5 h-5 rounded-full bg-white shadow-sm block" />
      </span>
    </button>
  );
}

export default function SettingsPage() {
  const router = useRouter();
  const settings = useAppStore((s) => s.settings);
  const updateSettings = useAppStore((s) => s.updateSettings);
  const resetAllLocalData = useAppStore((s) => s.resetAllLocalData);
  const [confirmReset, setConfirmReset] = useState(false);

  const themes: Array<{ id: ThemePreference; label: string; icon: typeof Sun }> = [
    { id: "light", label: "Açıq rejim", icon: Sun },
    { id: "dark", label: "Tünd rejim", icon: Moon },
    { id: "system", label: "Sistem", icon: Monitor },
  ];

  return (
    <div className="max-w-lg mx-auto w-full px-4 pt-4 pb-10 safe-top">
      <header className="flex items-center gap-2 mb-5">
        <button
          type="button"
          onClick={() => router.back()}
          aria-label="Geri"
          className="w-9 h-9 -ml-1.5 flex items-center justify-center rounded-lg"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="font-editorial text-2xl font-bold">Parametrlər</h1>
      </header>

      {/* Theme */}
      <section className="editorial-card rounded-2xl p-4 mb-4">
        <h2 className="text-xs font-bold uppercase tracking-wider mb-3" style={{ color: "var(--text-secondary)" }}>
          Görünüş
        </h2>
        <div className="grid grid-cols-3 gap-2">
          {themes.map((t) => {
            const Icon = t.icon;
            const active = settings.theme === t.id;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => updateSettings({ theme: t.id })}
                className="flex flex-col items-center justify-center gap-1.5 py-3 rounded-xl border text-xs font-bold transition-colors"
                style={{
                  backgroundColor: active ? "var(--accent-primary)" : "var(--surface-muted)",
                  borderColor: active ? "#D4A000" : "var(--border-subtle)",
                  color: active ? "#101D32" : "var(--text-primary)",
                }}
              >
                <Icon className="w-4 h-4" />
                {t.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* Gameplay Preferences */}
      <section className="editorial-card rounded-2xl px-4 py-1 mb-4">
        <ToggleRow
          label="Vibrasiya"
          description="Klaviatura basışlarında yüngül titrəmə"
          checked={settings.haptics}
          onToggle={() => updateSettings({ haptics: !settings.haptics })}
        />
        <ToggleRow
          label="Avtomatik növbəti söz"
          description="Söz dolduqda növbəti boş sözə keç"
          checked={settings.autoAdvance}
          onToggle={() => updateSettings({ autoAdvance: !settings.autoAdvance })}
        />
        <ToggleRow
          label="Avtomatik yoxlama"
          description="Hərf yazıldıqda səhvləri dərhal göstər"
          checked={settings.autoCheck}
          onToggle={() => updateSettings({ autoCheck: !settings.autoCheck })}
        />
        <ToggleRow
          label="Səhvləri göstər"
          description="Yoxlama zamanı yanlış xanaları işarələ"
          checked={settings.showMistakes}
          onToggle={() => updateSettings({ showMistakes: !settings.showMistakes })}
        />
        <ToggleRow
          label="Böyük şrift"
          description="Mətnləri daha iri göstər"
          checked={settings.largeFont}
          onToggle={() => updateSettings({ largeFont: !settings.largeFont })}
        />
        <ToggleRow
          label="Animasiya"
          description="İnterfeys keçid animasiyalarını aktiv saxla"
          checked={settings.animations}
          onToggle={() => updateSettings({ animations: !settings.animations })}
        />
      </section>

      {/* Keyboard layout */}
      <section className="editorial-card rounded-2xl p-4 mb-4">
        <h2 className="text-xs font-bold uppercase tracking-wider mb-3" style={{ color: "var(--text-secondary)" }}>
          Klaviatura görünüşü
        </h2>
        <div className="grid grid-cols-2 gap-2">
          {(
            [
              { id: "standard", label: "Standart" },
              { id: "compact", label: "Yığcam" },
            ] as const
          ).map((k) => {
            const active = settings.keyboardLayout === k.id;
            return (
              <button
                key={k.id}
                type="button"
                onClick={() => updateSettings({ keyboardLayout: k.id })}
                className="h-10 rounded-xl border text-sm font-bold"
                style={{
                  backgroundColor: active ? "var(--accent-primary)" : "var(--surface-muted)",
                  borderColor: active ? "#D4A000" : "var(--border-subtle)",
                  color: active ? "#101D32" : "var(--text-primary)",
                }}
              >
                {k.label}
              </button>
            );
          })}
        </div>
      </section>

      {/* Rules & Privacy */}
      <section className="editorial-card rounded-2xl p-4 mb-4 space-y-3 text-xs" style={{ color: "var(--text-secondary)" }}>
        <div>
          <h3 className="text-sm font-bold mb-1" style={{ color: "var(--text-primary)" }}>
            Oyun qaydaları
          </h3>
          <p>
            Skandinav krossvordunda suallar birbaşa boz xanaların içində yazılır. Ox işarəsi sözün başladığı xananı və istiqamətini göstərir. Kəsişmə xanasına iki dəfə toxunduqda istiqamət (üfüqi/şaquli) dəyişir.
          </p>
        </div>
        <div>
          <h3 className="text-sm font-bold mb-1" style={{ color: "var(--text-primary)" }}>
            Məxfilik
          </h3>
          <p>
            Bu versiya tam oflayn işləyir: bütün tərəqqiniz, xallarınız və qızıl balansınız yalnız cihazınızın yerli yaddaşında saxlanılır.
          </p>
        </div>
      </section>

      {/* Reset Local Data */}
      <section className="editorial-card rounded-2xl p-4">
        {!confirmReset ? (
          <button
            type="button"
            onClick={() => setConfirmReset(true)}
            className="w-full h-10 rounded-xl font-bold text-sm flex items-center justify-center gap-2"
            style={{ backgroundColor: "var(--error-bg)", color: "var(--error)" }}
          >
            <Trash2 className="w-4 h-4" />
            Yerli məlumatları sıfırla
          </button>
        ) : (
          <div className="space-y-2 text-center">
            <p className="text-xs font-semibold" style={{ color: "var(--error)" }}>
              Bütün tərəqqi, ulduzlar və yaradılmış krossvordlar silinəcək. Əminsiniz?
            </p>
            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={() => setConfirmReset(false)}
                className="h-9 rounded-lg border text-xs font-bold"
                style={{ borderColor: "var(--border-subtle)" }}
              >
                Ləğv et
              </button>
              <button
                type="button"
                onClick={async () => {
                  await resetAllLocalData();
                  setConfirmReset(false);
                  router.push("/");
                }}
                className="h-9 rounded-lg text-xs font-bold text-white"
                style={{ backgroundColor: "var(--error)" }}
              >
                Bəli, sıfırla
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
