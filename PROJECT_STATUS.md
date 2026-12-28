# PROJECT_STATUS.md — SözXana

## Cari mərhələ
- **100% Nativ Android (Kotlin + Jetpack Compose)** `v2.2.0-neon-native` (`versionCode = 4`) — 200 unikal səviyyə, ardıcıl kilidləmə, hamar animasiyalar və böyüdülmüş oxunaqlı açar sözlər hazırdır.

## Tamamlanmış mərhələlər
- GitHub repozitoriyası: `https://github.com/SatoruGoj0/Milli-Krasvord` (`main` budağı)
- **GitHub Actions CI/CD** (`.github/workflows/android-release.yml`): unit testlər + imzalanmış Release APK + avtomatik GitHub Release dərc etmə
- **200 unikal təsdiqlənmiş səviyyə** (`lvl_001`..`lvl_200`):
  - **1,923** unikal təsdiqlənmiş Azərbaycan sual-cavab cütü (20 kateqoriya, `W` yoxdur)
  - 21 fərqli skanvord şablonu (7×7..20×20)
  - Ardıcıl səviyyələrdə **0 təkrarlanan söz**, bütün 200 səviyyə üzrə maksimum cütlük kəsişməsi: **3**, **0 xəbərdarlıq**
  - Səviyyə bölgüsü: Başlanğıc (40), Asan (45), Orta (45), Çətin (30), Ekspert (22), Usta (18)
- **Ardıcıl səviyyə açılması (`LevelProgression`)**:
  - Yalnız Səviyyə 1 açıq başlayır; Səviyyə `N` yalnız Səviyyə `N - 1` tamamlandıqdan sonra açılır
  - Gündəlik (`daily_YYYY-MM-DD`) və konstruktor krossvordları kampaniya kilidini pozmur
  - `LevelsScreen`-də kilidli kartlar, cari səviyyə qısa keçid kartı və kilid xəbərdarlığı
- **Hamar animasiyalar və oxunaqlı açar sözlər (`CrosswordBoard`)**:
  - Spring əsaslı xanalararası kursor sürüşməsi və söz vurğusu keçidi
  - Hərf yazarkən pop-in, silərkən fade-out və söz tamamlandıqda dalğa effekti
  - Sabit piksel limitləri qaldırılıb, yüksək kontrastlı auto-fit açar söz mətni
- **Aurora Light & Neon Glass Dark** tam dizayn yenilənməsi (bütün ekranlarda + 1 toxunuşla tema keçidi)

## Versiya və yığım
- `versionCode = 4`, `versionName = "2.2.0-neon-native"`, `applicationId = "az.sozxana.app"`
- Sual bazası: **1,923** unikal sual (20 kateqoriya)
- Səviyyələr: **200** unikal təsdiqlənmiş krossvord (7×7..20×20)
