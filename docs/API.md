# Kontrak API ALTERA

Base URL (dev): dikonfigurasi di app (contoh emulator Android ke backend lokal: `http://10.0.2.2:8080`).
Semua endpoint AI di bawah `/api/v1`; health di `/health`.

## Autentikasi (private beta, token barengan)
- Satu **token barengan** untuk 2–3 user beta.
- Header: `Authorization: Bearer <SHARED_TOKEN>`
- Backend memvalidasi token terhadap env `ALTERA_SHARED_TOKEN`. Jika env kosong (dev), auth dimatikan.
- Header opsional `X-Altera-User: <nama>` memisahkan kuota harian per user beta (default `beta`). Bukan autentikasi tambahan.
- Token/APi key provider **tidak pernah** dikirim ke Android selain token beta bersama.

## Kuota
- Dihitung per user per hari (UTC) di memori server; reset otomatis ganti hari, hilang saat restart.
- Batas: env `AI_DAILY_QUOTA` (default 200, `0` = tak terbatas).
- Habis → `429` `QUOTA_EXCEEDED` (`retryable: true`).
- Kuota/rate limit provider (free tier) juga dipetakan ke `429 QUOTA_EXCEEDED`.

## Format error (standar)
```json
{
  "error": {
    "code": "STRING_CODE",
    "message": "Pesan aman untuk user (Bahasa Indonesia).",
    "retryable": false
  }
}
```
Code yang dipakai: `UNAUTHORIZED`, `BAD_REQUEST`, `PAYLOAD_TOO_LARGE`, `QUOTA_EXCEEDED`, `PROVIDER_UNAVAILABLE`, `PROVIDER_NOT_CONFIGURED`, `PROVIDER_REJECTED`, `PROVIDER_TIMEOUT`, `PROVIDER_ERROR`, `AI_INVALID_OUTPUT`, `INTERNAL_ERROR`.

## Batas input (server)
- Body maks 2 MB.
- `contentChunks`: 1–40 potongan; total teks maks `AI_MAX_INPUT_CHARS` (default 60000 karakter).
- Soal: `count` 1–20, `difficulty` easy/medium/hard.
- Flashcard: `maxCards` 1–40.
- Tutor: `message` maks 4000 karakter.

---

## GET /health
```json
{ "status": "ok", "service": "altera-backend", "version": "0.3.0-m3" }
```

## POST /api/v1/auth/verify
200: `{ "valid": true }`

## GET /api/v1/ai/status
Menampilkan provider yang aktif di server dan sisa kuota user.
```json
{
  "providers": ["gemini", "groq"],
  "models": { "gemini": "gemini-2.0-flash", "groq": "llama-3.3-70b-versatile" },
  "quota": { "day": "2026-12-14", "dailyMax": 200, "used": 3, "remaining": 197 }
}
```
`providers` kosong berarti server hidup tetapi belum ada API key provider.

## POST /api/v1/ai/summarize
Request:
```json
{
  "documentId": "opsional",
  "mode": "quick|detailed|key_points|definitions|formulas|conclusions|difficult_concepts",
  "languageHint": "id",
  "contentChunks": [{ "chunkId": "c1", "page": 1, "text": "..." }]
}
```
Response 200:
```json
{
  "summary": {
    "mode": "quick",
    "sections": [{ "title": "Ringkasan", "bullets": ["...", "..."] }]
  },
  "providerUsed": "gemini",
  "model": "gemini-2.0-flash",
  "warnings": []
}
```

## POST /api/v1/ai/questions/generate
Request:
```json
{
  "contentChunks": [{ "chunkId": "c1", "page": 1, "text": "..." }],
  "questionTypes": ["multiple_choice", "true_false", "short_answer", "essay"],
  "count": 10,
  "difficulty": "easy|medium|hard",
  "languageHint": "id"
}
```
Response 200:
```json
{
  "questions": [
    {
      "type": "multiple_choice",
      "question": "...",
      "options": ["A ...", "B ...", "C ...", "D ..."],
      "answer": "A",
      "explanation": "...",
      "sourceRefs": [{ "chunkId": "c1", "page": 1 }]
    }
  ],
  "providerUsed": "groq",
  "model": "llama-3.3-70b-versatile",
  "warnings": []
}
```
Validasi server: tipe valid, soal/penjelasan tidak kosong, jawaban pilihan ganda harus cocok dengan salah satu opsi, benar/salah harus Benar/Salah, tanpa soal duplikat.

## POST /api/v1/ai/flashcards/generate
Request:
```json
{
  "contentChunks": [{ "chunkId": "c1", "page": 1, "text": "..." }],
  "maxCards": 20,
  "languageHint": "id"
}
```
Response 200:
```json
{
  "flashcards": [
    { "front": "...", "back": "...", "sourceRefs": [{ "chunkId": "c1", "page": 1 }] }
  ],
  "providerUsed": "groq",
  "model": "llama-3.3-70b-versatile",
  "warnings": []
}
```

## POST /api/v1/ai/tutor/chat
Request:
```json
{
  "sessionId": "opsional",
  "message": "Jelaskan ...",
  "history": [{ "role": "user|assistant", "content": "..." }],
  "documentChunks": [{ "chunkId": "c1", "page": 1, "text": "..." }]
}
```
Response 200:
```json
{
  "reply": "...",
  "citations": [{ "chunkId": "c1", "page": 1 }],
  "sourceMode": "from_source|general_knowledge|mixed|insufficient_source",
  "providerUsed": "groq",
  "model": "llama-3.3-70b-versatile",
  "warnings": []
}
```
Jika `documentChunks` kosong, server menginstruksikan model memakai `general_knowledge`/`insufficient_source`.

---

## Env backend
| Env | Default | Keterangan |
|---|---|---|
| `PORT` | `8080` | Port server |
| `ALTERA_SHARED_TOKEN` | kosong | Token beta bersama; kosong = auth dev dimatikan |
| `GEMINI_API_KEY` | kosong | Kunci Gemini (server-only) |
| `GEMINI_MODEL` | `gemini-2.0-flash` | Model Gemini |
| `GROQ_API_KEY` | kosong | Kunci Groq (server-only) |
| `GROQ_MODEL` | `llama-3.3-70b-versatile` | Model Groq |
| `AI_REQUEST_TIMEOUT_SECONDS` | `90` | Timeout per permintaan AI |
| `AI_DAILY_QUOTA` | `200` | Batas request AI per user/hari (0 = tak terbatas) |
| `AI_MAX_INPUT_CHARS` | `60000` | Batas total karakter materi per request |

## Catatan implementasi
- Backend hanya menyimpan API key provider; Android tidak pernah menyimpannya.
- Output AI divalidasi; jika tidak valid, server mencoba perbaikan sekali lalu fallback ke provider lain.
- Semua request AI butuh internet; app menampilkan pesan jelas saat offline.
- Cache tidak diaktifkan di M3 (menghindari data user tersimpan di server).
