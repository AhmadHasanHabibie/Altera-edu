# ALTERA

ALTERA adalah asisten belajar berbasis Android untuk siswa SMA/SMK.

## Developer
- **Application Name:** ALTERA
- **Main Developer:** Ahmad Hasan Habibie
- **Developer Role:** Lead Developer & Creator
- © 2026 Ahmad Hasan Habibie. All rights reserved.

## Ringkasan
- Android: Kotlin + Jetpack Compose + Material 3, MVVM, Room, Hilt.
- Penyimpanan utama di **internal storage aplikasi** (catatan dan data belajar tetap bisa dibaca offline; fitur AI membutuhkan internet).
- AI diakses dari aplikasi melalui Gemini API.

## Struktur repo
- `android/` — proyek Android (seluruh kode aplikasi).
- `docs/` — dokumen arsitektur, API, database, roadmap, dan checklist beta.

## Build
```powershell
cd android
.\gradlew.bat :app:assembleDebug
```
Untuk konfigurasi AI lokal, isi `GEMINI_API_KEY` di `android/local.properties` (file ini tidak di-commit) atau lewat Gradle property.

## Keamanan API key
- API key dibaca dari `local.properties`/Gradle property dan dimasukkan ke `BuildConfig` saat build.
- Jangan commit, tampilkan di UI, masukkan ke README, atau bagikan API key.
- Karena ALTERA masih memakai arsitektur **client-side**, API key yang tertanam di APK tetap berpotensi diekstrak. Ini bukan proteksi setara backend.
- Signing key rilis juga tidak boleh di-commit.

## Dokumen penting
- `docs/ARCHITECTURE.md`
- `docs/API.md`
- `docs/DATABASE.md`
- `docs/ROADMAP.md`
- `docs/AI_PROVIDERS.md`
- `docs/BETA_CHECKLIST.md`
