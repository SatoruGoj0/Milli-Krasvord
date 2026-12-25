# PROJECT_STATUS.md — SözXana

## Cari mərhələ
- **100% Nativ Android (Kotlin + Jetpack Compose)** `v2.1.0-neon-native` hazır, yığılıb və GitHub-a (`SatoruGoj0/Milli-Krasvord`) göndərilib.

## Tamamlanmış mərhələlər
- GitHub repozitoriyası: `https://github.com/SatoruGoj0/Milli-Krasvord` (`main` budağı)
- **Aurora Light & Neon Glass Dark** tam dizayn yenilənməsi (bütün ekranlarda):
  - Ambient radial glow `AuroraBackdrop`, `GlassPanel`, `NeonGradientButton`, `NeonProgressBar`
  - Canlı `NeonOrbitalMedallion` (fırlanan neon halqalar + almaz kompas emblemi)
  - Neon Diamond Crest loqosu və yeni Android launcher ikonları (`scripts/generate-neon-icons.ps1`)
  - 1 toxunuşla **Neon Glass Dark ↔ Aurora Light** tema keçidi (Ana səhifə və Oyun başlığında)
  - Yenilənmiş `CrosswordBoard` (yumru parlaq xanalar, parlayan mavi aktiv xana çərçivəsi, düz/əyilmiş 12 ox növü, qoşa sual xanaları, zoom/pan/double-tap)
  - `Suallar` (`↔ Üfüqi` / `↕ Şaquli`) interaktiv alt vərəqi (`ModalBottomSheet`)
  - Yenilənmiş 32-hərfli Azərbaycan klaviaturası (`W` yoxdur, üzən önizləmə balonu, hardware vibrasiya, sürətlənən uzunbasışla silmə)
- Tam nativ Kotlin domen qatı (1,171 təsdiqlənmiş sual, 35 təsdiqlənmiş səviyyə, CSP generator, validator, atomik lokal yaddaş, pulqabı, 8 nailiyyət)

## Nəticələr və fayllar
- Nativ Kotlin APK: `android-native\app\build\outputs\apk\debug\app-debug.apk` (`19,335,522` bayt ≈ **18.4 MB**)
- `versionCode = 3`, `versionName = "2.1.0-neon-native"`, `applicationId = "az.sozxana.app"`
- `gradlew.bat testDebugUnitTest assembleDebug` (native ARM64 OpenJDK 21.0.13.1): **BUILD SUCCESSFUL in 1m 39s**
- Sual bazası: **1,171** unikal Azərbaycan sual-cavab cütü (20 kateqoriya)
- Səviyyələr: **35** unikal təsdiqlənmiş krossvord (7×7..20×20)
