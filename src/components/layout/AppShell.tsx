"use client";

import React, { useEffect } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { Home, LayoutGrid, Trophy, User } from "lucide-react";
import { Capacitor } from "@capacitor/core";
import { App as CapApp } from "@capacitor/app";
import { StatusBar, Style } from "@capacitor/status-bar";
import { SplashScreen } from "@capacitor/splash-screen";
import { useAppStore } from "@/stores/useAppStore";

const NAV_ITEMS = [
  { href: "/", label: "Ana səhifə", icon: Home },
  { href: "/levels/", label: "Səviyyələr", icon: LayoutGrid },
  { href: "/leaderboard/", label: "Reytinq", icon: Trophy },
  { href: "/profile/", label: "Profil", icon: User },
];

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const hydrate = useAppStore((s) => s.hydrate);
  const persistNow = useAppStore((s) => s.persistNow);
  const settings = useAppStore((s) => s.settings);

  const normalizedPath = pathname?.endsWith("/") ? pathname : `${pathname}/`;
  const isPlayRoute = normalizedPath === "/play/";
  const isAdminRoute = normalizedPath === "/admin/";

  useEffect(() => {
    void hydrate().then(() => {
      if (Capacitor.isNativePlatform()) {
        void SplashScreen.hide().catch(() => undefined);
      }
    });
  }, [hydrate]);

  // Apply theme, large font, and reduced motion attributes
  useEffect(() => {
    const root = document.documentElement;
    const applyTheme = (isDark: boolean) => {
      root.setAttribute("data-theme", isDark ? "dark" : "light");
      if (Capacitor.isNativePlatform()) {
        void StatusBar.setStyle({ style: isDark ? Style.Dark : Style.Light }).catch(() => undefined);
        void StatusBar.setBackgroundColor({
          color: isDark ? "#10141C" : "#FAF8F3",
        }).catch(() => undefined);
      }
    };

    if (settings.theme === "system") {
      const mq = window.matchMedia("(prefers-color-scheme: dark)");
      applyTheme(mq.matches);
      const handler = (e: MediaQueryListEvent) => applyTheme(e.matches);
      mq.addEventListener("change", handler);
      return () => mq.removeEventListener("change", handler);
    } else {
      applyTheme(settings.theme === "dark");
    }
  }, [settings.theme]);

  useEffect(() => {
    const root = document.documentElement;
    root.setAttribute("data-large-font", settings.largeFont ? "true" : "false");
    root.setAttribute("data-reduced-motion", settings.animations ? "false" : "true");
  }, [settings.largeFont, settings.animations]);

  // Save on background / pagehide + Android hardware back button
  useEffect(() => {
    const onHide = () => {
      void persistNow();
    };
    window.addEventListener("pagehide", onHide);
    const onVis = () => {
      if (document.visibilityState === "hidden") void persistNow();
    };
    document.addEventListener("visibilitychange", onVis);

    let stateHandle: { remove: () => Promise<void> } | null = null;
    let backHandle: { remove: () => Promise<void> } | null = null;

    if (Capacitor.isNativePlatform()) {
      void CapApp.addListener("appStateChange", ({ isActive }) => {
        if (!isActive) void persistNow();
      }).then((h) => {
        stateHandle = h;
      });

      void CapApp.addListener("backButton", () => {
        if (window.location.pathname === "/" || window.location.pathname === "") {
          void CapApp.exitApp();
        } else {
          router.back();
        }
      }).then((h) => {
        backHandle = h;
      });
    }

    return () => {
      window.removeEventListener("pagehide", onHide);
      document.removeEventListener("visibilitychange", onVis);
      void stateHandle?.remove();
      void backHandle?.remove();
    };
  }, [persistNow, router]);

  return (
    <div
      className={`min-h-[100dvh] flex flex-col ${isPlayRoute ? "h-[100dvh] overflow-hidden" : ""}`}
      style={{ backgroundColor: "var(--bg)", color: "var(--text-primary)" }}
    >
      <main className={`flex-1 flex flex-col min-h-0 ${!isPlayRoute && !isAdminRoute ? "pb-20" : ""}`}>
        {children}
      </main>

      {!isPlayRoute && !isAdminRoute && (
        <nav
          aria-label="Əsas naviqasiya"
          className="fixed bottom-0 left-0 right-0 z-40 safe-bottom border-t"
          style={{
            backgroundColor: "var(--surface)",
            borderColor: "var(--border-subtle)",
          }}
        >
          <div className="max-w-lg mx-auto grid grid-cols-4 h-16">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon;
              const active = normalizedPath === item.href;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className="flex flex-col items-center justify-center gap-1 transition-colors"
                  style={{
                    color: active ? "var(--text-primary)" : "var(--text-secondary)",
                  }}
                >
                  <div
                    className="flex items-center justify-center w-10 h-7 rounded-lg transition-colors"
                    style={{
                      backgroundColor: active ? "var(--accent-primary)" : "transparent",
                      color: active ? "#101D32" : "inherit",
                    }}
                  >
                    <Icon className="w-[18px] h-[18px]" strokeWidth={active ? 2.4 : 1.9} />
                  </div>
                  <span className={`text-[11px] leading-none ${active ? "font-semibold" : "font-medium"}`}>
                    {item.label}
                  </span>
                </Link>
              );
            })}
          </div>
        </nav>
      )}
    </div>
  );
}
