# SözXana — Azərbaycan Skandinav Krossvord Oyunu

SözXana — Azərbaycan dilində hazırlanmış müasir skandinav krossvord (oxlu krossvord / scanword) tətbiqidir. Hazırda **Android APK** (Capacitor + Next.js static export) kimi qurulur və oflayn işləyir.

## Texnologiyalar
- Next.js 15 (`output: 'export'`) + React 19 + TypeScript (`strict: true`)
- Tailwind CSS v4 + CSS dəyişənləri (Açıq / Tünd mövzu)
- Zustand (yüngül state management)
- `@fontsource/noto-serif` + `@fontsource/noto-sans` (bütün 32 Azərbaycan hərfi daxil olmaqla)
- Capacitor Android (`@capacitor/core`, `@capacitor/app`, `@capacitor/haptics`, `@capacitor/status-bar`, `@capacitor/splash-screen`)
- Vitest + React Testing Library

## Əmrlər
```bash
npm run dev              # Lokal inkişaf serveri
npm run build            # Statik export (out/)
npm run typecheck        # TypeScript yoxlaması
npm run lint             # ESLint yoxlaması
npm run test             # Unit testlər
npm run validate:puzzles # Sual bazası və krossvordların tam validasiyası
npm run generate:levels  # Səviyyələrin generatorla yaradılması
npm run generate:icons   # PWA və Android ikonlarının yaradılması
npm run cap:sync         # Build + Capacitor Android sinxronizasiyası
```
