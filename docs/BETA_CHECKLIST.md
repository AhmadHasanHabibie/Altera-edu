# Private Beta Checklist (M7)

## Persiapan backend
- [ ] Salin `backend/.env.example` ke env server/PC, isi `ALTERA_SHARED_TOKEN`.
- [ ] Isi minimal satu provider: `GEMINI_API_KEY` atau `GROQ_API_KEY` (hanya di backend).
- [ ] Jalankan: `cd backend && go run ./cmd/server`.
- [ ] Cek `GET http://localhost:8080/health` => `status: ok`.

## Persiapan Android
- [ ] Set `ALTERA_API_BASE_URL` dan `ALTERA_SHARED_TOKEN` (lihat `android/local.properties.example`).
- [ ] Emulator pakai `http://10.0.2.2:8080/`; device fisik pakai `http://<IP-PC>:8080/` (satu Wi-Fi).
- [ ] Build: `cd android && .\gradlew.bat :app:assembleDebug`.
- [ ] Pasang APK debug ke 2-3 device beta.

## Smoke test wajib (per device)
- [ ] Profile: "Cek koneksi AI" menampilkan server terhubung + provider aktif + kuota.
- [ ] Buat catatan manual, edit, hapus (offline).
- [ ] Impor PDF/DOCX/gambar dan proses OCR/ekstraksi sampai status READY.
- [ ] Generate ringkasan (mode cepat) dari dokumen READY.
- [ ] Generate soal lalu kerjakan kuis sampai skor tampil.
- [ ] Generate flashcard lalu review (Lupa/Cukup/Mudah).
- [ ] Chat tutor: jawab dari materi menampilkan label sumber/sitasi.
- [ ] Mode offline: AI menolak dengan pesan jelas; data lokal tetap bisa dibuka.

## Keamanan & batasan beta
- [ ] Jangan commit `.env`, API key, atau token nyata.
- [ ] Token barengan hanya untuk 2-3 user terpercaya.
- [ ] Kuota harian dipantau (`AI_DAILY_QUOTA`), biaya tetap Rp0 (free tier).
- [ ] Jika provider habis kuota, pastikan pesan error terbaca user.
