# PROJECT_STATUS.md — SözXana

## Cari mərhələ
- **100% Nativ Android (Kotlin + Jetpack Compose)** v2.0.0 hazır və yığılıb (`android-native/`). WebView/Capacitor yoxdur.

## Tamamlanmış mərhələlər
- Nativ Android arxitekturası (`android-native/`, Kotlin 2.1.0, Jetpack Compose BOM 2025.02.00, Material 3, Navigation Compose, `kotlinx.serialization`, Coroutines)
- Rəsmi `Noto Serif` və `Noto Sans` variable TTF şriftləri (`res/font/` — bütün 32 Azərbaycan hərfi, `Ə ə İ i I ı Ğ ğ Ş ş Ç ç Ö ö Ü ü` tam oflayn dəstəklənir)
- Aparat sürətləndirilmiş 120Hz `Canvas` skandinav krossvord lövhəsi (düz/əyilmiş 12 ox növü, qoşa sual xanaları, aktiv söz və xana vurğulanması, rəngdən asılı olmayan səhv göstəricisi, pinch-to-zoom, clamped pan, double-tap zoom, avtomatik aktiv söz mərkəzləmə)
- Nativ 32-hərfli Azərbaycan klaviaturası (`W` yoxdur, sistem klaviaturası heç vaxt açılmır, Gboard üslubunda **üzən düymə önizləmə balonu**, hardware vibrasiya, sürətlənən uzunbasışla silmə)
- Atomik lokal yaddaş (`sozxana_state_v2.json`), pulqabı (idempotent əməliyyatlar), 8 nailiyyət, gündəlik krossvord (`Asia/Baku`), Vaxtla yarış, Kateqoriyalar (cihazda nativ CSP generasiyası), Konstruktor və `B_K_` şablon axtarışı
- Kotlin JUnit testləri (`AzLocaleTest`, `CrosswordEngineTest`, `ValidatorAndGeneratorTest`): PASS
- Əvvəlki Next.js PWA + Capacitor layihəsi və Supabase SQL miqrasiyası (`supabase/migrations/0001_initial_schema.sql`, 27 cədvəl + RLS) kökdə saxlanılıb.

## Nəticələr və fayllar
- Nativ Kotlin APK: `android-native\app\build\outputs\apk\debug\app-debug.apk` (`19,031,850` bayt ≈ **18.1 MB**)
- `versionCode = 2`, `versionName = "2.0.0-native"`, `applicationId = "az.sozxana.app"`
- `gradlew.bat testDebugUnitTest assembleDebug` (native ARM64 OpenJDK 21.0.13.1): **BUILD SUCCESSFUL in 46s**
- Sual bazası: **1,171** unikal Azərbaycan sual-cavab cütü (20 kateqoriya)
- Səviyyələr: **35** unikal təsdiqlənmiş krossvord (7×7..20×20)
- ADB status: `List of devices attached` (telefon hazırda USB ilə görünmür — quraşdırmaq üçün telefonu qoşun və ya APK-nı birbaşa telefona köçürün)
