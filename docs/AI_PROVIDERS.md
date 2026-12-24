# Strategi Provider AI (M3)

## Provider (free-tier)
- **Gemini** (`GEMINI_MODEL` default `gemini-3.5-flash-lite`): kemampuan teks + vision.
- **Groq** (`GROQ_MODEL` default `llama-3.3-70b-versatile`): teks saja.
- Urutan provider mengikuti urutan env yang terisi: Gemini lebih dulu, lalu Groq.

## Routing
1. Router memfilter provider sesuai **capability** (teks vs vision).
2. Mencoba provider pertama. Bila gagal karena masalah **retryable** (kuota, 5xx, jaringan, output terpotong), fallback ke provider berikutnya.
3. Bila kunci provider salah/`KindAuth`, router tetap mencoba provider lain yang punya kunci valid.
4. Bila output tidak valid: router meminta **perbaikan sekali** ke provider yang sama, lalu fallback.
5. Jika semua gagal: klien menerima error jelas (`PROVIDER_UNAVAILABLE`, `QUOTA_EXCEEDED`, `AI_INVALID_OUTPUT`, dll).

Catatan M3: Android sudah mengekstrak teks/OCR di perangkat, jadi request yang dikirim berisi teks. Capability vision disiapkan untuk pengembangan berikutnya (mis. kirim gambar ke Gemini).

## Chunking di aplikasi (M4)
- Materi > ~24k karakter dipecah menjadi batch (maks 4). Tiap batch diringkas (`key_points`), lalu hasilnya digabung dan diringkas sekali lagi dengan mode pilihan user.
- Jika materi melebihi kapasitas 4 batch, bagian akhir tidak dikirim dan user diberi warning di ringkasan.
- Request per batch selalu di bawah batas backend (`AI_MAX_INPUT_CHARS`).

## Validasi output
- Ringkasan: minimal 1 section, tiap section punya title + minimal 1 bullet; mode disesuaikan permintaan.
- Soal: tipe valid, soal/penjelasan/kunci terisi, jawaban pilihan ganda cocok dengan opsi, benar/salah valid, tanpa duplikat.
- Flashcard: front & back terisi.
- Tutor: reply terisi dan `sourceMode` wajib salah satu (`from_source`, `general_knowledge`, `mixed`, `insufficient_source`).
- Output non-JSON / terpotong ditolak (bukan disimpan).

## Keamanan
- API key hanya di environment backend (`GEMINI_API_KEY`, `GROQ_API_KEY`).
- Tidak pernah dikirim ke Android/APK.
- Pesan error provider di-truncate ke log; respons ke klien memakai pesan ramah tanpa detail sensitif.

## Biaya & kuota
- Hanya model free-tier.
- Request dibatasi kuota harian server (`AI_DAILY_QUOTA`, default 200/user) + batas ukuran materi (`AI_MAX_INPUT_CHARS`).
- Kuota provider habis â†’ pesan `QUOTA_EXCEEDED` yang jelas dan bisa dicoba lagi nanti.
- Tidak ada cache server di M3 (privasi + menghindari penyimpanan materi di server).

