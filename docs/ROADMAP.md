# Roadmap ALTERA

Eksekusi bertahap per milestone. Jangan loncat semua sekaligus.

## M0 - Fondasi (selesai)
- Struktur repo (`android/`, `backend/`, `docs/`)
- Android skeleton: Compose + Material3, minSdk 29, targetSdk 34 (compileSdk 35 untuk kompatibilitas dependency), Hilt, Retrofit+OkHttp+Kotlinx Serialization, bottom nav 5 tab placeholder, paket layer.
- Backend Go skeleton: `/health`, config env, auth token barengan (middleware dasar), layout `internal/*`.
- Docs: arsitektur, API, database, roadmap, AI providers.

## M1 - UI & DB Lokal (selesai dasar)
- Bottom nav fungsional + layer Room + repo + ViewModel.
- CRUD lokal offline: catatan manual, mapel, folder, cari, hapus.
- Data di internal storage app.

## M2 - Import & Ekstraksi (selesai)
- SAF PDF/DOCX/gambar + kamera, file disalin ke internal storage.
- Ekstraksi on-device: PDF (render+OCR), DOCX (XML), gambar/foto (ML Kit OCR).
- Chunking + status EXTRACTING/READY/FAILED + retry + layar detail.
- Catatan: kamera memakai preview bitmap; migrasi Room masih destructive (dev/beta).

## M3 - Backend & AI Gateway (selesai)
- Endpoint `/api/v1/ai/summarize`, `/questions/generate`, `/flashcards/generate`, `/tutor/chat`, `/ai/status`.
- Adapter Gemini + Groq, router capability + fallback + perbaikan output sekali.
- Validasi JSON output (range/tipografi/kunci jawaban), kuota harian per user, error mapping.
- Android: DTO + repository AI gateway, deteksi offline, status AI di Profile.
- Diuji: unit test backend (router, validator, quota, auth, handler) + build Android.
- Belum diuji: konektivitas provider nyata (butuh API key) dan uji perangkat.

## M4 - AI Summary (P0) (selesai)
- UI ringkasan end-to-end di Detail Dokumen: pilih mode, panggil summarize, buka/edit/hapus.
- Simpan `Summary` (Room v3) terikat dokumen, provider/model, warnings.
- Materi panjang dipecah per batch (~24k char, maks 4 batch) lalu digabung (map-reduce), bukan dikirim utuh.
- Manual note tanpa chunk otomatis dipecah dari teks; offline diblok dengan pesan jelas.
- Unit test planner chunking; build + test lolos. Belum diuji di device dan belum ada key provider nyata.

## M5 - AI Study Engine (P0) (selesai)
- Generator soal AI (tipe/jumlah/kesulitan) + simpan ke Room + layar kuis (auto-grade MC/TF, self-grade isian/uraian, skor/ulang).
- Generator flashcard + deck + review dasar SRS (Lupa/Cukup/Mudah, due/interval/ease).
- Tutor chat per dokumen/sesi: konteks materi (chunk terpotong aman), riwayat, sourceMode + sitasi halaman, pesan disimpan di Room.
- Study hub: daftar set soal, deck, sesi tutor + hapus.
- Room v4 (`question_sets/questions`, `flashcard_decks/flashcards`, `chat_sessions/chat_messages`) + migrasi 3→4.
- Unit test planner + build/test lolos. Belum diuji di device dan belum ada key provider nyata.

## M6 - Integrasi & QA (selesai dasar)
- Tombol generate AI hanya aktif saat dokumen `READY` + online (cegah gagal prematur); riwayat/tutor tetap bisa dibuka.
- Tambah unit test study: `SrsSchedulerTest`, `QuizAnswerCheckerTest` (total 13 test Android + suite backend lolos).
- Verifikasi: `go test ./...` lolos; `:app:assembleDebug :app:testDebugUnitTest` BUILD SUCCESSFUL.
- Batas yang tersisa: belum uji perangkat nyata, belum tes provider AI nyata (butuh key), lint AGP/JDK25 masih bermasalah.

## M7 - Private Beta (siap)
- Konfigurasi build beta tanpa ubah kode: `ALTERA_API_BASE_URL` / `ALTERA_SHARED_TOKEN` via Gradle property.
- Artefak rilis: `docs/BETA_CHECKLIST.md`, `android/local.properties.example`, `.env.example`.
- Build + test lolos: backend `go test ./...`; Android `:app:assembleDebug :app:testDebugUnitTest` (v0.8.0-beta.1).
- Batas nyata: butuh API key provider + uji 2–3 device fisik/Wi-Fi; token barengan hanya untuk beta kecil.

## Prioritas
P0 dulu stabil sebelum P1/P2.

