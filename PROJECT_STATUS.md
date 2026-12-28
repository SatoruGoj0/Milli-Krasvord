# PROJECT_STATUS.md — SözXana

## Cari mərhələ
- **100% Nativ Android (Kotlin + Jetpack Compose)** `v2.3.0-neon-native` (`versionCode = 5`) — yeni peşəkar **SX 2×2 Krossvord Monoqram** loqosu, gücləndirilmiş HyperOS/Android vibrasiya mühərriki və təmizlənmiş UX.

## Tamamlanmış mərhələlər (`v2.3.0`)
- **Yeni peşəkar loqo və launcher ikonları**: 2×2 krossvord kafel monoqramı (`S` + `X`) — [SoxzanaLogo.kt](android-native/app/src/main/java/az/sozxana/app/ui/components/SoxzanaLogo.kt) + ikili serif/sans wordmark (`Söz` + `Xana`) + şəffaf adaptive foreground PNG ikonları (`scripts/generate-neon-icons.ps1`).
- **Etibarlı vibrasiya mühərriki (`HapticManager`)**: Android 8–15 və Xiaomi/POCO HyperOS/MIUI üçün `VibrationAttributes.USAGE_MEDIA` (API 33+) və `AudioAttributes.USAGE_GAME` (API 26–32), `rememberUpdatedState` ilə `AzerbaijaniKeyboard`, `PlayScreen`, `LevelsScreen` və `SettingsScreen`-ə qoşuldu.
- **Gizlilik və təmiz interfeys**:
  - Ümumi səviyyə sayı bütün ekranlardan gizlədildi.
  - `LevelsScreen` maksimum **50** səviyyə göstərir və aşağıda **"Davamı var..."** bölməsi ilə davamlı olduğunu bildirir.
  - `ProfileScreen`-dən **Qızıl tarixçəsi** silindi.
  - `ConstructorScreen`-dən **Sual bazası** tabı, sual axtarışı və qaralama cavab siyahısı silindi; `CategoriesScreen`-dən sual sayı gizlədildi.
  - Əsas ekrandan **Skandinav** sözü yığışdırıldı (`AZƏRBAYCAN KROSSVORDU`).

## Versiya
- `versionCode = 5`, `versionName = "2.3.0-neon-native"`, `applicationId = "az.sozxana.app"`
- GitHub Actions CI/CD (`.github/workflows/android-release.yml`) -> imzalanmış Release APK avtomatik GitHub Releases-ə dərc olunur.
