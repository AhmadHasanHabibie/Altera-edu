# Arsitektur ALTERA (M0)

## Prinsip
- Fungsional, akurat, mudah dipelihara, biaya Rp0 (free-tier).
- Offline-first untuk catatan & data tersimpan; **AI hanya saat online**.
- Semua data user (catatan, metadata dokumen, hasil ekstraksi, output AI) disimpan di **internal storage aplikasi** (Room + direktori internal app).
- Jangan pernah simpan API key provider di APK. Semua pemanggilan AI lewat backend Go.

## Android (`android/`)
- Kotlin, Jetpack Compose, Material 3.
- Pola: MVVM + Clean Architecture (pragmatis). Awal M0: 1 module `app`, paket dipisah sesuai layer.
- DI: Hilt.
- DB lokal: Room (+ migration).
- Async: Kotlin Coroutines + Flow. Tugas berat via Coroutine dispatcher; WorkManager untuk job panjang jika diperlukan.
- Network: Retrofit + OkHttp + Kotlinx Serialization; interceptor menambah token barengan.
- minSdk 29 (Android 10+), targetSdk 34.

### Paket (dalam `com.altera.edu`)
- `core/` (common, database, network, navigation, designsystem)
- `domain/` (model, repository, usecase)
- `data/` (local, remote, repository)
- `feature/` (home, notes, importer, summary, questions, flashcards, tutor, profile)

### Offline/Online
- Offline: CRUD catatan, lihat/edit/hapus data tersimpan, lihat hasil yang sudah ada tetap jalan.
- Online: panggil backend untuk ringkasan, soal, flashcard, tutor. Jika offline/kuota habis → pesan jelas.

## Backend (`backend/`) — Go AI Gateway
- Satu service (bukan microservice).
- Endpoint versioned: `/api/v1/*`.
- Auth private beta: **token barengan** (divalidasi di server; rahasia dari env).
- Tugas: terima request, validasi, routing provider (Gemini/Groq) dengan cek capability, panggil provider, normalisasi + validasi JSON output, retry wajar, error/kuota jelas, (opsional) cache ringan.
- API key provider dari environment variable, tidak di-hardcode.

## Alur dokumen (target)
Import → validasi → ekstraksi (PDF/DOCX/gambar/OCR/manual) → normalisasi → simpan (ID dokumen tetap) → analisis AI → validasi output → simpan Room → tampil UI.
- Dokumen panjang: chunking + referensi halaman/chunk.

## Keamanan & privasi (awal)
- Jangan log secrets.
- Validasi tipe/ukuran file.
- Sampaikan ke user saat materi dikirim ke provider AI eksternal.
- Data tetap di device (internal storage) kecuali teks/chunk yang perlu dikirim saat minta AI.
