# Desain Database Lokal (Room)

Semua data di internal storage aplikasi (Room DB `altera.db`). Versi saat ini: **4**.

## Skema terpasang

### `subjects`
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | TEXT PK | UUID |
| `name` | TEXT | |
| `createdAt` | INTEGER | epoch millis |

### `folders`
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | TEXT PK | UUID |
| `name` | TEXT | |
| `subjectId` | TEXT? | index |
| `createdAt` | INTEGER | |

### `documents`
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | TEXT PK | UUID |
| `folderId` | TEXT? | index |
| `subjectId` | TEXT? | index |
| `title` | TEXT | |
| `sourceType` | TEXT | `PDF`, `DOCX`, `IMAGE`, `MANUAL` |
| `internalPath` | TEXT? | salinan file di internal app |
| `mimeType` | TEXT? | |
| `status` | TEXT | `IMPORTED`, `EXTRACTING`, `READY`, `FAILED` |
| `contentText` | TEXT? | teks gabungan hasil ekstraksi / isi catatan |
| `errorMessage` | TEXT? | pesan aman untuk user |
| `pageCount` | INTEGER? | |
| `createdAt` / `updatedAt` | INTEGER | epoch millis |

### `document_contents` (chunk)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | TEXT PK | UUID per chunk |
| `documentId` | TEXT | index |
| `chunkIndex` | INTEGER | urutan |
| `pageIndex` | INTEGER? | halaman sumber bila ada |
| `text` | TEXT | potongan ~1800 karakter |

### `summaries` (M4)
| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | TEXT PK | UUID |
| `documentId` | TEXT | index |
| `mode` | TEXT | `quick`, `detailed`, `key_points`, `definitions`, `formulas`, `conclusions`, `difficult_concepts` |
| `contentJson` | TEXT | `List<SummarySectionDto>` (`title`, `bullets`) |
| `providerUsed` | TEXT? | `gemini` / `groq` |
| `model` | TEXT? | model yang dipakai |
| `warnings` | TEXT? | satu warning per baris |
| `createdAt` / `updatedAt` | INTEGER | |

### `question_sets` / `questions` (M5)
- `question_sets`: `id`, `documentId` (index), `difficulty`, `configJson`, `providerUsed`, `model`, `warnings`, `createdAt`.
- `questions`: `id`, `questionSetId` (index), `type`, `questionText`, `optionsJson`, `answer`, `explanation`, `sourceRefsJson`, `orderIndex`.

### `flashcard_decks` / `flashcards` (M5)
- `flashcard_decks`: `id`, `documentId` (index), `title`, `providerUsed`, `model`, `warnings`, `createdAt`, `updatedAt`.
- `flashcards`: `id`, `deckId` (index), `front`, `back`, `sourceRefsJson`, `orderIndex`, `intervalDays` (REAL), `ease` (REAL), `repetitions`, `dueAt`, `lastGrade`.

### `chat_sessions` / `chat_messages` (M5)
- `chat_sessions`: `id`, `documentId?` (index), `title`, `createdAt`, `updatedAt`.
- `chat_messages`: `id`, `sessionId` (index), `role`, `content`, `citationsJson`, `sourceMode`, `providerUsed`, `model`, `createdAt`.

## Migrasi
- v1: tabel dasar (subjects, folders, documents, document_contents).
- v2: `documents.errorMessage`, `documents.pageCount`.
- v3: tabel `summaries` + index `documentId` (`MIGRATION_2_3`, data lama dipertahankan).
- v4: tabel `question_sets/questions`, `flashcard_decks/flashcards`, `chat_sessions/chat_messages` (`MIGRATION_3_4`, data lama dipertahankan).
- `fallbackToDestructiveMigration()` hanya sebagai jaring pengaman dev/beta, bukan jalur normal.

## Aturan
- Output AI terikat sumber: ringkasan/soal/kartu/chat menyimpan `documentId`/refs; chunk asal di `document_contents`.
- Hapus dokumen membersihkan chunk, ringkasan, set soal+soal, deck+kartu, sesi chat+pesan terkait.
- SRS flashcard: grade Lupa/Cukup/Mudah memperbarui `intervalDays/ease/repetitions/dueAt`.
- File besar tidak diduplikasi: teks di DB, file asli di direktori internal app.

## Rencana (M6+)
- `study_sessions` / `study_progress` (analitik belajar), cache/sync opsional, perbaikan migrasi schema export.
