# ALTERA

**Asisten belajar Android _offline-first_ untuk siswa SMA/SMK dan persiapan UTBK/SNBT.**  
Catatan, impor materi, ringkasan AI, kuis, flashcard SRS, belajar harian, Habits, Tryout, dan Tutor AI dalam satu aplikasi lokal.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09.00-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Compose-3DDC84?logo=android&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-29%20(Android%2010%2B)-3DDC84?logo=android&logoColor=white)
![targetSdk](https://img.shields.io/badge/targetSdk-34-3DDC84?logo=android&logoColor=white)
![compileSdk](https://img.shields.io/badge/compileSdk-35-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room%20DB-v12-4285F4)
![AGP](https://img.shields.io/badge/AGP-8.7.3-3DDC84?logo=androidstudio&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.2.1-02303A?logo=gradle&logoColor=white)
![Version](https://img.shields.io/badge/version-0.8.0--beta.1-orange)
![Status](https://img.shields.io/badge/status-Private%20Beta-yellow)
![Copyright](https://img.shields.io/badge/%C2%A9%202026-Ahmad%20Hasan%20Habibie-blue)

[Download APK](https://github.com/AhmadHasanHabibie/Altera-edu/releases) · [Fitur Utama](#fitur-utama) · [Arsitektur](#arsitektur-sistem-dan-alur-data) · [Build dari Source](#cara-build-dan-menjalankan-dari-source-code) · [Dokumentasi](#indeks-dokumentasi)

---

## Daftar Isi

- [Tentang Proyek dan Latar Belakang](#tentang-proyek-dan-latar-belakang)
- [Fitur Utama](#fitur-utama)
- [Tampilan Aplikasi](#tampilan-aplikasi)
- [Arsitektur Sistem dan Alur Data](#arsitektur-sistem-dan-alur-data)
- [Tech Stack dan Versi](#tech-stack-dan-versi)
- [Basis Data Lokal dan Migrasi Skema](#basis-data-lokal-dan-migrasi-skema)
- [Integrasi AI dan Pemrosesan Respons](#integrasi-ai-dan-pemrosesan-respons)
- [Struktur Repositori](#struktur-repositori)
- [Cara Download dan Install APK](#cara-download-dan-install-apk)
- [Cara Build dan Menjalankan dari Source Code](#cara-build-dan-menjalankan-dari-source-code)
- [Pengujian Unit Tests](#pengujian-unit-tests)
- [Keamanan, Privasi, dan Batasan yang Diketahui](#keamanan-privasi-dan-batasan-yang-diketahui)
- [Status Proyek dan Roadmap](#status-proyek-dan-roadmap)
- [Indeks Dokumentasi](#indeks-dokumentasi)
- [Pengembang, Portofolio, dan Lisensi](#pengembang-portofolio-dan-lisensi)

---

## Tentang Proyek dan Latar Belakang

Belajar mandiri untuk UTBK sering terhambat karena materi tersebar di banyak tempat: catatan manual, file PDF/DOCX, foto materi, latihan soal, dan kartu hafalan tidak berada dalam satu alur. ALTERA mencoba menyatukan semuanya menjadi ruang belajar pribadi di perangkat Android.

Pendekatan utama ALTERA adalah **_offline-first_**:

- Catatan, dokumen impor, hasil ekstraksi, ringkasan, set soal, flashcard, riwayat chat, data belajar harian, Habits, dan Tryout disimpan di **penyimpanan internal aplikasi** memakai Room (`altera.db`), DataStore, dan file internal aplikasi.
- Data yang sudah tersimpan tetap dapat dibuka tanpa internet.
- Fitur AI (ringkasan, soal, flashcard, tutor, materi belajar harian, Habits, Tryout) **membutuhkan internet** karena memanggil Gemini API secara langsung dari aplikasi.
- Saat ini arsitektur bersifat **_client-side_ tanpa backend perantara** dan tanpa server berbayar. Aplikasi berbicara langsung ke endpoint Gemini REST dengan API key yang diisi pengguna dari layar Pengaturan AI atau diinjeksikan saat build melalui `local.properties`.

> **Status kejujuran proyek:** ALTERA berada pada tahap **private beta** (`versionName 0.8.0-beta.1`, `versionCode 8`). Sebagian besar modul inti sudah terhubung ke Room dan/atau Gemini, tetapi belum ada bukti pengujian di perangkat fisik nyata di repositori ini, belum ada workflow CI, belum ada folder `LICENSE`, dan belum ada screenshot resmi. Beberapa layar serta fungsi lama masih berupa kode eksperimental atau fallback dummy (lihat [Status Proyek dan Roadmap](#status-proyek-dan-roadmap)).

---

## Fitur Utama

### 1. Catatan dan Dokumen Lokal

Modul: `feature/notes`, `data/repository/NotesRepository.kt`, `core/database/`

- Membuat, mengedit, mencari, dan menghapus catatan manual.
- Mengelola mapel (`subjects`) dan folder (`folders`).
- Menampilkan detail dokumen beserta status ekstraksi (`IMPORTED`, `EXTRACTING`, `READY`, `FAILED`), pesan error, jumlah halaman, dan isi hasil ekstraksi.
- Menghapus dokumen sekaligus membersihkan data turunan yang terkait (chunk, ringkasan, set soal, deck flashcard, dan sesi chat).
- Semua operasi baca/tulis utama berjalan lokal tanpa internet.

### 2. Impor File, OCR, dan Ekstraksi Teks

Modul: `feature/importer`, `data/importer/DocumentImportManager.kt`, `data/files/FileImportProcessor.kt`

- Memilih file lewat SAF (*Storage Access Framework*) untuk **PDF, DOCX, dan gambar** (`image/*`), serta mengambil foto langsung dari kamera.
- File disalin ke penyimpanan internal aplikasi (`filesDir/imports/...`) agar tidak bergantung pada URI eksternal.
- Ekstraksi berjalan di perangkat:
  - **PDF:** render halaman dengan `PdfRenderer` lalu OCR menggunakan ML Kit Text Recognition.
  - **DOCX:** membaca XML dokumen dan mengekstrak teks.
  - **Gambar/foto:** OCR ML Kit.
- Teks dipecah menjadi chunk berukuran sekitar 1.800 karakter untuk kebutuhan konteks AI.
- Di layar Tutor, `FileImportProcessor` juga mendukung lampiran PDF, TXT, DOCX, JPG, PNG, dan WebP.

### 3. Markdown dan Renderer Matematika

Modul: `core/ui/richtext/RichMarkdown.kt`, `core/ui/richtext/MathRenderer.kt`, `core/ui/`

- Renderer Markdown lokal untuk heading, paragraf, daftar, blockquote/callout, code block, tabel, dan divider.
- Renderer rumus matematika berbasis parser Compose native untuk notasi LaTeX umum seperti pecahan, akar, pangkat, indeks, dan operator besar.
- Komponen UI pendukung lain: `FloatingAiMascot`, `AlteraBackground`, `Skeletons`, `Tactile`, `AlteraIcons`, `AlteraBackButton`, dan notifikasi aplikasi.

### 4. Ringkasan Materi AI

Modul: `feature/summary`, `data/repository/SummaryRepository.kt`, `data/ai/SummaryPlanner.kt`

- Tujuh mode ringkasan: `quick`, `detailed`, `key_points`, `definitions`, `formulas`, `conclusions`, dan `difficult_concepts`.
- Ringkasan disimpan di tabel `summaries` dan terikat ke `documentId`.
- Pengguna dapat membuka, mengedit bagian/bullet, dan menghapus ringkasan.
- Materi panjang direncanakan per batch oleh `SummaryPlanner` (maksimal 24.000 karakter per batch, maksimal 4 batch) agar tidak dikirim utuh ke model.
- Tombol pembuatan ringkasan hanya aktif saat dokumen `READY` dan perangkat online; ringkasan yang sudah tersimpan tetap dapat dibaca saat offline.

### 5. Kuis Latihan AI

Modul: `feature/quiz`, `data/repository/QuizRepository.kt`, `data/study/QuizAnswerChecker.kt`

- Membuat set soal dari dokumen dengan pilihan jumlah soal, tingkat kesulitan, dan tipe soal (`multiple_choice`, `true_false`, `short_answer`, `essay`).
- Pilihan ganda dan benar/salah dinilai otomatis; isian singkat dan uraian dinilai sendiri oleh pengguna setelah jawaban ditampilkan.
- Menampilkan skor, pembahasan, referensi halaman sumber, serta opsi mengulang.
- Set soal dan pertanyaan disimpan di Room (`question_sets`, `questions`).

### 6. Flashcards dan SRS

Modul: `feature/flashcards`, `data/repository/FlashcardRepository.kt`, `data/study/SrsScheduler.kt`

- Membuat deck flashcard dari dokumen.
- Mode review dengan penilaian **Lupa / Cukup / Mudah**.
- Penjadwalan SRS memperbarui `intervalDays`, `ease`, `repetitions`, `dueAt`, dan `lastGrade` di Room.
- **Catatan status:** komponen `StudyScreen`/`StudyViewModel` untuk daftar set soal, deck, dan sesi tutor sudah ada di kode, tetapi saat ini belum terpasang sebagai tujuan navigasi di `AlteraNav.kt`; akses fitur utama dilakukan dari Detail Dokumen.

### 7. Belajar Harian dan Literasi

Modul: `feature/dailylearning`, `data/repository/AiGatewayRepository.kt`

- Tujuh subtes: `PU`, `PPU`, `PBM`, `PK`, `LBI`, `LBE`, dan `PM`.
- Menyusun materi inti harian per subtes melalui Gemini, dengan status generasi (`MENUNGGU`, `SEDANG_DISIAPKAN`, `SIAP`, `GAGAL`), percobaan ulang, dan riwayat topik agar tidak terlalu berulang.
- Menyimpan materi di `daily_materials`, state generasi di `daily_generation_state`, dan riwayat topik di `daily_topic_history`.
- Mendukung permintaan **materi pendalaman** yang disimpan di `daily_additional_materials` setelah disetujui pengguna.
- Menyediakan halaman Literasi untuk `LBI` dan `LBE`, serta tombol diskusi dengan Tutor AI memakai konteks materi.
- **Catatan status:** fungsi `buildMockMaterial` di `DailyLearningRepository.kt` masih ada di kode tetapi tidak dipanggil; materi harian saat ini bergantung pada internet dan API key yang valid. Jika gagal, status menjadi `GAGAL` dengan pesan error.

### 8. Habits Tracker dan Streak

Modul: `feature/habits`, `core/database/entity/LearningEntities.kt`, `StudyEntities.kt`

- Tiga kategori: **Bahasa Indonesia**, **Bahasa Inggris**, dan **Matematika**.
- Setiap kategori berisi paket 5 soal pilihan ganda A–E yang dibuat AI dari materi Learning, dengan timer per paket (UI menyebut 10 menit).
- Jawaban disimpan otomatis; hasil dan riwayat disimpan di Room.
- Streak harian dihitung dari penyelesaian ketiga kategori pada tanggal yang sama (zona waktu `Asia/Jakarta`), dengan perhitungan current streak dan best streak.
- Data tersimpan di `habit_packages`, `habit_questions`, `habit_answers`, `habit_daily_completions`, dan `habit_streak_stats`.

### 9. Simulasi Tryout UTBK-SNBT

Modul: `feature/tryout`, `data/repository/TryoutRepository.kt`

- Target simulasi **UTBK-SNBT 2027**, 7 subtes, total **160 soal**, durasi total **195 menit** (batas waktu absolut tersimpan).
- Soal dibuat AI per batch (default 10 soal) dari materi Learning, dengan validasi ketat: tipe pilihan ganda tunggal, opsi A–E, kunci valid, penjelasan terisi, tanpa duplikat, variasi kesulitan, dan aturan bahasa (LBE wajib Bahasa Inggris).
- Sesi memiliki timer, jawaban tersimpan, pelacakan pelanggaran (`tryout_violations`), serta layar hasil.
- Skor memakai estimasi internal berbasis model IRT sederhana dengan rentang 200–1000; ini **estimasi internal aplikasi**, bukan skor resmi SNPMB.
- Data tersimpan di `tryout_packages`, `tryout_questions`, `tryout_sessions`, `tryout_answers`, dan `tryout_violations`.

### 10. Tutor AI

Modul: `feature/tutor`, `data/repository/TutorRepository.kt`, `data/repository/AiGatewayRepository.kt`

- Chat tutor per dokumen atau dengan konteks materi belajar, lengkap dengan riwayat sesi yang disimpan di Room.
- Mendukung lampiran gambar (dikirim sebagai inline data base64 ke Gemini untuk analisis vision) dan lampiran dokumen teks.
- Jawaban dirender sebagai Markdown dan rumus matematika.
- Respons dibersihkan oleh `AssistantResponseSanitizer` agar metadata internal, JSON router, dan tag seperti `[AI_ROUTER]`, `[doc-0]`, atau `[source]` tidak tampil ke pengguna.
- Pertanyaan identitas pengembang dijawab langsung oleh `DeveloperIdentity` dengan nama **Ahmad Hasan Habibie**.
- Gaya jawaban global dapat diatur di Pengaturan AI; riwayat chat dapat dihapus dari profil.

### 11. Profil dan Pengaturan AI

Modul: `feature/profile`, `data/profile/ProfileStore.kt`, `data/ai/AiSettingsStore.kt`

- Profil lokal (DataStore): nama, kampus impian, target nilai, motivasi, dan foto profil yang disalin ke penyimpanan internal.
- Pengaturan AI:
  - API key Gemini opsional (disimpan lokal di DataStore; jika kosong memakai `GEMINI_API_KEY` dari build).
  - Status koneksi jaringan dan sumber API key yang digunakan.
  - Preferensi model dan opsi auto-route.
  - Toggle model AI pada `ModelRegistry` beserta status estimasi kuota lokal.
  - Gaya jawaban AI global.
  - Hapus semua percakapan lokal.
- Layar Tentang menampilkan versi aplikasi dan identitas pengembang.

### 12. Modul Learning Lama/Eksperimental

Modul: `feature/learning`, `data/learning/LearningRepository.kt`, `feature/learning/LearningDummyData.kt`

- Berisi alur materi `FUNDAMENTAL` dan `AKSELERASI`, kuis, serta riwayat hasil belajar.
- Repository mencoba memanggil AI (`generateLearningContent`), tetapi **jatuh kembali ke `LearningDummyData`** saat AI gagal atau offline.
- Layar modul ini terdaftar sebagian di `NavHost` (`learning/{subjectId}`, material, kuis, hasil), tetapi belum ditemukan tombol navigasi dari alur utama Beranda/Belajar menuju rute tersebut, dan `LearningHomeScreen` belum direferensikan di navigasi.
- Karena itu modul ini ditandai sebagai **lama/eksperimental**, bukan fitur utama yang siap dinilai selesai.

---

## Tampilan Aplikasi

Bagian ini sengaja disiapkan sebagai slot kosong. Repositori belum memiliki folder `docs/screenshots/` maupun file screenshot resmi, jadi tidak ada gambar yang ditautkan di sini.

<!--
Panduan menambahkan screenshot:
1. Buat folder `docs/screenshots/` di repositori.
2. Simpan file screenshot dengan nama yang jelas, misalnya:
   - `01-beranda.png`
   - `02-catatan-detail.png`
   - `03-ringkasan-ai.png`
   - `04-kuis.png`
   - `05-flashcard.png`
   - `06-belajar-harian.png`
   - `07-habits.png`
   - `08-tryout.png`
   - `09-tutor-ai.png`
   - `10-profil.png`
3. Hapus komentar HTML ini dan aktifkan tabel Markdown di bawah (ganti nama file jika berbeda).

| Layar | File | Keterangan |
|---|---|---|
| Beranda | `docs/screenshots/01-beranda.png` | Ringkasan profil, fitur utama, dan kartu Literasi |
| Detail Dokumen | `docs/screenshots/02-catatan-detail.png` | Status ekstraksi, ringkasan, kuis, flashcard, tutor |
| Ringkasan AI | `docs/screenshots/03-ringkasan-ai.png` | Hasil ringkasan per mode |
| Kuis | `docs/screenshots/04-kuis.png` | Soal, pembahasan, dan skor |
| Flashcard | `docs/screenshots/05-flashcard.png` | Review kartu dengan penilaian SRS |
| Belajar Harian | `docs/screenshots/06-belajar-harian.png` | Materi harian tujuh subtes |
| Habits | `docs/screenshots/07-habits.png` | Streak dan paket latihan harian |
| Tryout | `docs/screenshots/08-tryout.png` | Ringkasan simulasi dan sesi ujian |
| Tutor AI | `docs/screenshots/09-tutor-ai.png` | Percakapan dengan konteks materi |
| Profil | `docs/screenshots/10-profil.png` | Profil, pengaturan AI, Tentang |
-->

---

## Arsitektur Sistem dan Alur Data

ALTERA memakai pola **MVVM** dengan pemisahan layer yang pragmatis dalam satu modul Gradle (`:app`):

- **UI layer (`feature/*`, `core/ui`, `core/designsystem`)** — Jetpack Compose + Material 3. Layar mengamati `StateFlow` dari ViewModel.
- **Presentation layer (`*ViewModel.kt`)** — Hilt ViewModel menjalankan aksi pengguna dan memanggil repository.
- **Domain/data layer (`data/*`, `core/database`, `core/network`)** — Repository mengelola akses Room, DataStore, file internal, dan layanan AI.
- **Dependency Injection** — Hilt (`@HiltAndroidApp`, `@HiltViewModel`, `@Module`, `@Singleton`), dengan KSP untuk kompilasi anotasi.
- **Async** — Kotlin Coroutines + Flow untuk operasi database, I/O, dan panggilan jaringan.
- **Jaringan** — Retrofit + OkHttp + Kotlinx Serialization. `NetworkMonitor` memeriksa konektivitas tervalidasi sebelum fitur AI dijalankan.
- **AI** — `AiGatewayRepository` menjadi pintu tunggal ke Gemini API, mengelola pemilihan model dari `ModelRegistry`, status kuota/cooldown lokal, penanganan error HTTP, validasi output JSON, dan sanitasi respons.
- **Penyimpanan lokal** — Room (`altera.db`, skema v12), DataStore (`altera_ai_settings`, `altera_profile`), dan direktori internal aplikasi untuk file impor/lampiran/foto profil.

```mermaid
flowchart TB
    UI["UI Jetpack Compose + Material 3"] --> VM["ViewModel (Hilt + StateFlow)"]
    VM --> REPO["Repository Layer"]
    REPO --> ROOM[("Room Database altera.db v12")]
    REPO --> DS["DataStore: profil & pengaturan AI"]
    REPO --> FILES["Penyimpanan internal: file impor, lampiran, foto"]
    REPO --> AI["AiGatewayRepository"]
    AI --> REG["ModelRegistry + AiSettingsStore"]
    REG --> GEMINI["Gemini API REST generativelanguage.googleapis.com"]
    GEMINI -.->|"respons / error"| AI
    AI -.->|"butuh internet + API key"| REPO
    NOTES["Catatan, data tersimpan, riwayat"] --> ROOM
    ROOM --> REPO
```

Alur tipikal:

1. **Catatan/offline:** UI → ViewModel → `NotesRepository` → Room/file internal → Flow kembali ke UI.
2. **Impor file:** UI memilih file → `DocumentImportManager` menyalin file ke internal storage → ekstraksi teks/OCR → chunking → simpan `documents` + `document_contents` → status `READY`.
3. **Fitur AI:** UI → ViewModel → repository → `AiGatewayRepository` → cek `NetworkMonitor` dan API key → pilih model dari `ModelRegistry` → panggil Gemini → validasi/sanitasi → simpan hasil ke Room → tampilkan.
4. **Offline:** data Room tetap dapat dibaca; permintaan AI mengembalikan error ramah `OFFLINE` dan UI menampilkan pesan bahwa fitur AI membutuhkan internet.

---

## Tech Stack dan Versi

Seluruh versi di bawah diambil dari `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts`, `android/gradle/wrapper/gradle-wrapper.properties`, dan `android/gradle/gradle-daemon-jvm.properties`.

| Kategori | Teknologi / Library | Versi | Peran di ALTERA |
|---|---|---|---|
| Bahasa | Kotlin | `2.0.21` | Bahasa utama Android |
| Build | Android Gradle Plugin | `8.7.3` | Plugin aplikasi Android |
| Build | Gradle Wrapper | `9.2.1` | Menjalankan build |
| Java/JVM | Java source/target & Kotlin `jvmTarget` | `17` | Kompilasi aplikasi |
| Toolchain | Gradle Daemon JVM Toolchain | `21` | Toolchain Gradle yang diminta wrapper |
| Android SDK | `compileSdk` | `35` | Kompilasi terhadap Android API 35 |
| Android SDK | `minSdk` | `29` | Minimum Android 10 |
| Android SDK | `targetSdk` | `34` | Target perilaku Android 14 |
| UI | Jetpack Compose BOM | `2024.09.00` | Versi terpadu library Compose |
| UI | Material 3 | via Compose BOM | Design system aplikasi |
| UI | Material Icons Extended | via Compose BOM | Ikon aplikasi |
| UI | Navigation Compose | `2.8.9` | Navigasi layar |
| UI | Activity Compose | `1.10.1` | Entry point Compose |
| UI | Lifecycle Runtime KTX / ViewModel Compose | `2.8.7` | Lifecycle dan ViewModel |
| Core | AndroidX Core KTX | `1.15.0` | Utilitas Android |
| DI | Hilt Android / Hilt Compiler | `2.52` | Dependency injection |
| DI | Hilt Navigation Compose | `1.2.0` | Integrasi Hilt + Navigation |
| DI | KSP | `2.0.21-1.0.28` | Pemrosesan anotasi Hilt & Room |
| Database | Room Runtime / KTX / Compiler | `2.6.1` | Database lokal SQLite |
| Preferences | DataStore Preferences | `1.1.1` | Profil dan pengaturan AI |
| Networking | Retrofit | `2.11.0` | Klien HTTP Gemini API |
| Networking | Retrofit Kotlinx Serialization Converter | `1.0.0` | Konversi JSON |
| Networking | OkHttp / Logging Interceptor | `4.12.0` | HTTP client dan log debug |
| Serialization | Kotlinx Serialization JSON | `1.7.3` | Serialisasi/deserialisasi JSON |
| Async | Kotlinx Coroutines Android | `1.9.0` | Coroutines dan Flow |
| Background | WorkManager Runtime KTX | `2.10.0` | Dideklarasikan di dependensi; belum ditemukan implementasi `Worker` di kode |
| OCR | ML Kit Text Recognition | `16.0.1` | OCR gambar, foto, dan halaman PDF |
| Testing | JUnit | `4.13.2` | Unit test JVM |
| Testing | AndroidX Test Ext JUnit | `1.2.1` | Dependensi instrumentasi |
| Testing | Espresso Core | `3.6.1` | Dependensi UI test |
| Testing | Compose UI Test JUnit4 | via Compose BOM | Dependensi UI test |
| Konfigurasi | `BuildConfig` | `true` | Menyisipkan `GEMINI_API_KEY` dan `GEMINI_MODEL_DEFAULT` saat build |
| Release | R8 minify + resource shrink | `true` pada `release` | Optimasi build rilis |

Catatan build:

- `versionCode = 8`, `versionName = "0.8.0-beta.1"`.
- `namespace` dan `applicationId`: `altera.edu.app`.
- Build `release` memakai `signingConfigs.release` hanya jika file `android/keystore.properties` ada.
- Dependensi `androidTest` dideklarasikan, tetapi direktori `android/app/src/androidTest/` tidak ada di repositori.

---

## Basis Data Lokal dan Migrasi Skema

Database aplikasi: **Room `altera.db`**, versi skema saat ini **12**, `exportSchema = false`. Total ada **31 entitas** pada `AlteraDatabase`.

### Kelompok tabel utama

| Kelompok | Tabel |
|---|---|
| Perpustakaan & catatan | `subjects`, `folders`, `documents`, `document_contents` |
| Ringkasan & belajar AI | `summaries`, `question_sets`, `questions`, `flashcard_decks`, `flashcards`, `chat_sessions`, `chat_messages`, `study_tasks` |
| Learning lama | `daily_learning_packages`, `daily_subject_contents`, `learning_questions`, `learning_progress`, `learning_history` |
| Belajar harian | `daily_materials`, `daily_additional_materials`, `daily_topic_history`, `daily_generation_state` |
| Habits | `habit_packages`, `habit_questions`, `habit_answers`, `habit_daily_completions`, `habit_streak_stats` |
| Tryout | `tryout_packages`, `tryout_questions`, `tryout_sessions`, `tryout_answers`, `tryout_violations` |

### Rantai migrasi yang terdaftar di `DatabaseModule`

| Migrasi | Perubahan utama |
|---|---|
| `2 → 3` (`MIGRATION_2_3`) | Menambah tabel `summaries` dan index `documentId` |
| `3 → 4` (`MIGRATION_3_4`) | Menambah `question_sets`, `questions`, `flashcard_decks`, `flashcards`, `chat_sessions`, `chat_messages` |
| `4 → 5` (`MIGRATION_4_5`) | Menambah kolom `chat_messages.attachmentsJson` |
| `5 → 6` (`MIGRATION_5_6`) | Menambah kolom `chat_sessions.toneInstruction` |
| `6 → 7` (`MIGRATION_6_7`) | Menambah tabel `study_tasks` dan index |
| `7 → 8` (`MIGRATION_7_8`) | Menambah tabel Learning: `daily_learning_packages`, `daily_subject_contents`, `learning_questions`, `learning_progress`, `learning_history` |
| `8 → 9` (`MIGRATION_8_9`) | Menambah tabel belajar harian: `daily_materials`, `daily_additional_materials`, `daily_topic_history`, `daily_generation_state` |
| `9 → 10` (`MIGRATION_9_10`) | Menambah tabel Habits: `habit_packages`, `habit_questions`, `habit_answers`, `habit_daily_completions`, `habit_streak_stats` |
| `10 → 11` (`MIGRATION_10_11`) | Menambah tabel Tryout: `tryout_packages`, `tryout_questions`, `tryout_sessions`, `tryout_answers`, `tryout_violations` |
| `11 → 12` (`MIGRATION_11_12`) | Menambah `tryout_questions.parameterSource` dan menormalkan kode subtes lama `LIP` menjadi `LBI` |

Catatan teknis yang perlu diketahui:

- Di repositori tidak ditemukan `MIGRATION_1_2`; rantai migrasi yang didaftarkan dimulai dari `2 → 3`.
- `DatabaseModule` hanya memanggil `addMigrations(...)`; tidak ada `fallbackToDestructiveMigration()` di kode saat ini.
- Dokumen [docs/DATABASE.md](docs/DATABASE.md) masih menjelaskan skema sampai versi 4 dan perlu diperbarui agar sesuai implementasi v12.

Detail tabel lama dapat dilihat di [docs/DATABASE.md](docs/DATABASE.md).

---

## Integrasi AI dan Pemrosesan Respons

### Penyedia yang benar-benar diimplementasikan

Kode Android saat ini **hanya memanggil Gemini API REST** melalui:

- Base URL: `https://generativelanguage.googleapis.com/`
- Endpoint: `POST v1beta/models/{model}:generateContent`
- Header API key: `x-goog-api-key`

Tidak ada folder `backend/` di repositori, dan tidak ditemukan implementasi klien Groq atau backend Go di kode Android. Penyebutan Groq/backend di `docs/AI_PROVIDERS.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, `docs/BETA_CHECKLIST.md`, dan `docs/ROADMAP.md` merupakan **desain historis/rencana** yang belum tercermin di kode aplikasi saat ini.

### Sumber API key

`AiSettingsStore` membaca API key dengan urutan:

1. API key yang diisi pengguna di layar **Profil → Pengaturan AI (Gemini)** dan disimpan di DataStore lokal (`gemini_api_key`).
2. Jika kosong, memakai `BuildConfig.GEMINI_API_KEY` yang diambil saat build dari Gradle property `GEMINI_API_KEY` atau `android/local.properties`.

Nama properti di `android/local.properties.example`:

- `GEMINI_API_KEY` — API key Gemini dari Google AI Studio.
- `GEMINI_MODEL` — model default opsional (dibaca sebagai `BuildConfig.GEMINI_MODEL_DEFAULT`).

Catatan: `docs/BETA_CHECKLIST.md` menyebut `ALTERA_API_BASE_URL` dan `ALTERA_SHARED_TOKEN`, tetapi saat ini `android/app/build.gradle.kts` tidak membaca kedua properti tersebut dan kode tidak memiliki klien backend.

### `ModelRegistry`

Model yang terdaftar di `data/ai/router/ModelRegistry.kt`:

| Model ID | Kapabilitas | Enabled default | Verified | Catatan |
|---|---|---:|---:|---|
| `gemini-3.5-flash-lite` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Ya | Ya | Prioritas 1; estimasi kuota lokal 15 RPM / 250k TPM / 500 RPD |
| `gemini-3.1-flash-lite` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Ya | Ya | Prioritas 2; estimasi kuota lokal 15 RPM / 250k TPM / 500 RPD |
| `gemma-4-26b-a4b-it` | `TEXT` | Tidak | Tidak | Prioritas 3; dinonaktifkan sampai terverifikasi |
| `gemma-4-31b-it` | `TEXT` | Tidak | Tidak | Prioritas 4; dinonaktifkan sampai terverifikasi |
| `gemini-3.8-flash` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Ya | Ya | Prioritas 5; estimasi kuota lokal 5 RPM / 250k TPM / 20 RPD |
| `gemini-4-hydrogen` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Tidak | Tidak | Prioritas 6; ID belum terverifikasi |
| `gemini-3.6-flash` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Tidak | Tidak | Prioritas 7; dinonaktifkan sampai terverifikasi |
| `gemini-3-flash` | `TEXT`, `IMAGE`, `DOCUMENT_TEXT` | Tidak | Tidak | Prioritas 8; ID belum terverifikasi |

Pengaturan profil menyimpan `preferredModel` dan `autoRoute`, tetapi pada implementasi router saat ini pemilihan model efektif ditentukan oleh `ModelRegistry`, daftar model yang diaktifkan pengguna, urutan prioritas, dan status runtime lokal (cooldown, ketersediaan, estimasi kuota harian). Estimasi kuota tersebut bersifat lokal dan bukan data resmi Google.

### Alur pemrosesan AI

1. `AiGatewayRepository` memeriksa `NetworkMonitor.isOnline()` dan ketersediaan API key.
2. Model dipilih dari model `verified` + `enabled` sesuai kapabilitas (`TEXT`, `IMAGE`, atau `DOCUMENT_TEXT`).
3. Request dikirim ke Gemini dengan `systemInstruction`, konteks chunk, riwayat chat (maksimal 8 giliran terakhir untuk tutor), dan `generationConfig`.
4. Respons JSON untuk ringkasan/soal/flashcard/tugas diparse secara defensif (menghapus code fence, mencari objek JSON valid) dan divalidasi.
5. Error HTTP dipetakan menjadi pesan ramah pengguna (`401/403` key tidak valid, `404` model tidak tersedia, `429` kuota/rate limit, `5xx` layanan sibuk, timeout, error jaringan).
6. Status cooldown/kuota diperbarui di `AiSettingsStore`.
7. `AssistantResponseSanitizer` membersihkan respons chat dari JSON internal, metadata (`providerUsed`, `sourceMode`, `citations`, `warnings`, `model`, dll.), baris `[AI_ROUTER]`, dan tag internal, tanpa merusak code block yang memang diminta pengguna.

### `PromptBuilder` dan identitas pengembang

- `PromptBuilder` menyusun instruksi sistem: identitas inti ALTERA, gaya percakapan, perilaku belajar, aturan konteks, format respons Markdown/LaTeX, aturan akurasi, dan aturan identitas pengembang.
- `DeveloperIdentity` mendeteksi pertanyaan tentang pembuat aplikasi (Indonesia/Inggris) dan menjawab langsung dengan nama **Ahmad Hasan Habibie** tanpa memanggil API.

### `SummaryPlanner`

- Mengubah teks manual menjadi chunk sekitar 1.800 karakter bila dokumen belum memiliki chunk tersimpan.
- Menyusun batch maksimal 24.000 karakter per batch dan maksimal 4 batch.
- Menandai `truncated` jika materi melebihi batas; peringatan ditampilkan ke pengguna.

### Privasi pengiriman data ke AI

Saat fitur AI digunakan, potongan teks materi, pertanyaan pengguna, riwayat chat terbatas, dan gambar lampiran dikirim ke Gemini API. Data lokal tetap berada di perangkat, tetapi permintaan AI keluar dari perangkat melalui internet. Jangan mengirim data pribadi/sensitif ke fitur AI.

---

## Struktur Repositori

Struktur berikut hanya menampilkan file/direktori relevan yang terlacak di Git; folder build lokal, file rahasia, dan skrip sementara tidak ditampilkan.

```text
ALTERA/
├── README.md
├── docs/
│   ├── AI_PROVIDERS.md
│   ├── API.md
│   ├── ARCHITECTURE.md
│   ├── BETA_CHECKLIST.md
│   ├── DATABASE.md
│   └── ROADMAP.md
└── android/
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradle.properties
    ├── gradlew
    ├── gradlew.bat
    ├── local.properties.example
    ├── gradle/
    │   ├── libs.versions.toml
    │   ├── gradle-daemon-jvm.properties
    │   └── wrapper/
    │       ├── gradle-wrapper.jar
    │       └── gradle-wrapper.properties
    └── app/
        ├── build.gradle.kts
        ├── proguard-rules.pro
        └── src/
            ├── main/
            │   ├── AndroidManifest.xml
            │   ├── java/altera/edu/app/
            │   │   ├── AlteraApp.kt
            │   │   ├── MainActivity.kt
            │   │   ├── core/
            │   │   │   ├── database/
            │   │   │   │   ├── AlteraDatabase.kt
            │   │   │   │   ├── DatabaseModule.kt
            │   │   │   │   ├── dao/
            │   │   │   │   ├── entity/
            │   │   │   │   └── migrations/
            │   │   │   ├── designsystem/
            │   │   │   ├── navigation/
            │   │   │   ├── network/
            │   │   │   └── ui/
            │   │   │       └── richtext/
            │   │   ├── data/
            │   │   │   ├── ai/
            │   │   │   │   ├── prompt/
            │   │   │   │   └── router/
            │   │   │   ├── attachments/
            │   │   │   ├── files/
            │   │   │   ├── importer/
            │   │   │   ├── learning/
            │   │   │   ├── profile/
            │   │   │   ├── repository/
            │   │   │   └── study/
            │   │   └── feature/
            │   │       ├── dailylearning/
            │   │       ├── flashcards/
            │   │       ├── habits/
            │   │       ├── home/
            │   │       ├── importer/
            │   │       ├── learning/
            │   │       ├── notes/
            │   │       ├── profile/
            │   │       ├── quiz/
            │   │       ├── summary/
            │   │       ├── tryout/
            │   │       └── tutor/
            │   └── res/
            │       ├── drawable*/
            │       ├── font/
            │       ├── mipmap*/
            │       ├── values/
            │       ├── values-v31/
            │       └── xml/file_paths.xml
            └── test/java/altera/edu/app/
                ├── core/navigation/AlteraNavigationMappingTest.kt
                ├── data/ai/AssistantResponseSanitizerTest.kt
                ├── data/ai/SummaryPlannerTest.kt
                ├── data/ai/prompt/DeveloperIdentityTest.kt
                ├── data/study/QuizAnswerCheckerTest.kt
                ├── data/study/SrsSchedulerTest.kt
                ├── feature/habits/data/HabitQuizValidatorTest.kt
                ├── feature/habits/data/HabitScoringTest.kt
                ├── feature/habits/data/HabitStreakCalculatorTest.kt
                ├── feature/habits/data/HabitTimeTest.kt
                ├── feature/tryout/data/TryoutModelsTest.kt
                └── feature/tryout/data/TryoutQuizValidatorTest.kt
```

---

## Cara Download dan Install APK

Bagian ini ditujukan untuk pengguna Android yang hanya ingin memasang aplikasi tanpa membangun dari source code.

### Spesifikasi perangkat

| Kebutuhan | Keterangan |
|---|---|
| Versi Android | **Android 10 atau lebih baru** (`minSdk 29`) |
| Target perilaku | Android 14 (`targetSdk 34`) |
| Koneksi internet | Wajib untuk fitur AI: ringkasan, kuis, flashcard, tutor, belajar harian, Habits, Tryout |
| Mode offline | Catatan, dokumen yang sudah diimpor, ringkasan tersimpan, kuis tersimpan, flashcard, dan riwayat tetap bisa dibuka |
| Ruang penyimpanan | Sediakan ruang kosong yang memadai. Ukuran APK belum diukur di repositori ini; data lokal bertambah sesuai file impor, lampiran, dan foto |
| Izin aplikasi | `INTERNET` dan `ACCESS_NETWORK_STATE`; file dipilih lewat SAF dan kamera lewat intent sistem |

### Instalasi lewat GitHub Releases

1. Buka halaman rilis repositori:  
   **https://github.com/AhmadHasanHabibie/Altera-edu/releases**
2. Pilih rilis terbaru. Jika halaman Releases belum berisi file APK (misalnya proyek masih private beta dan belum dipublikasikan rilisnya), gunakan opsi [build dari source code](#cara-build-dan-menjalankan-dari-source-code).
3. Pada bagian **Assets**, unduh file dengan ekstensi `.apk`.
4. Buka file APK yang sudah diunduh dari aplikasi File/Files.
5. Jika muncul peringatan **Install unknown apps** / **Izinkan dari sumber ini**, aktifkan izin untuk aplikasi File atau browser yang digunakan, lalu kembali ke layar instalasi.
6. Ketuk **Install**, tunggu proses selesai, lalu buka **ALTERA**.

### Tentang peringatan Google Play Protect

Karena APK diunduh di luar Google Play Store, Android dapat menampilkan peringatan **Google Play Protect** atau peringatan keamanan lainnya. Ini hal umum untuk aplikasi sideload, bukan berarti otomatis berbahaya. Pastikan Anda hanya mengunduh APK dari halaman **Releases resmi** repositori ini, bukan dari tautan pihak ketiga. Jika ragu, periksa file sumber yang diunggah dan pertimbangkan membangun sendiri dari source code.

### Instal lewat ADB (opsional untuk developer/PC)

Syarat:

- Android SDK Platform Tools (`adb`) terpasang di PC.
- Mode **Developer options** aktif di perangkat.
- **USB debugging** aktif.
- Perangkat terhubung dan diizinkan saat muncul dialog RSA fingerprint.

Perintah:

```bash
adb install -r nama-file.apk
```

Gunakan `-r` untuk memperbarui aplikasi yang sudah terpasang dengan versi baru.

### Update ke versi baru

- Pasang APK versi baru dengan cara **install timpa** (bukan uninstall lalu install ulang). Selama APK ditandatangani dengan _signing key_ yang sama, pembaruan akan mempertahankan data lokal seperti catatan, riwayat, dan pengaturan.
- **Peringatan:** melakukan **uninstall** akan menghapus seluruh data lokal aplikasi karena ALTERA menyimpan data secara _offline-first_ di penyimpanan internal dan belum memiliki fitur backup/sinkronisasi cloud otomatis.
- Jika APK rilis dibuat dengan keystore berbeda dari versi sebelumnya, Android dapat menolak pemasangan dengan pesan konflik signature.

### Troubleshooting instalasi

| Masalah | Penyebab umum | Solusi |
|---|---|---|
| **App not installed** / konflik signature | APK debug dan release memakai signing key berbeda, atau versi lama dipasang dengan key lain | Uninstall versi lama (data lokal akan hilang) atau pasang APK dengan signing key yang sama |
| **File not found / parsing error** | Unduhan tidak selesai atau file korup | Unduh ulang dari Releases, pastikan ekstensi `.apk` dan ukuran file wajar |
| Penyimpanan tidak cukup | Ruang kosong perangkat kecil | Kosongkan ruang penyimpanan lalu coba install ulang |
| Aplikasi tidak bisa terhubung ke AI | Offline, API key belum diisi/tidak valid, model tidak tersedia, atau kuota/limit tercapai | Cek internet, buka **Profil → Pengaturan AI (Gemini)** untuk mengisi API key dan memilih model, lalu coba lagi |
| Fitur AI menolak saat offline | Semua fitur AI membutuhkan internet | Gunakan mode offline untuk membaca data tersimpan, atau sambungkan internet untuk meminta AI |
| Ringkasan/kuis/flashcard gagal dibuat | Dokumen belum berstatus `READY` atau output AI tidak valid | Tunggu ekstraksi selesai, buka detail dokumen, lalu coba lagi |

---

## Cara Build dan Menjalankan dari Source Code

### Prasyarat

- **Android Studio** versi yang mendukung AGP `8.7.3` dan Gradle `9.2.1`.
- **JDK 21** untuk toolchain Gradle daemon (sesuai `android/gradle/gradle-daemon-jvm.properties`), sementara kompilasi kode memakai target Java 17.
- **Android SDK Platform 35** (`compileSdk 35`) dan build tools yang sesuai.
- Koneksi internet untuk mengunduh dependensi Gradle.
- (Opsional, untuk fitur AI) API key Gemini dari Google AI Studio: `https://aistudio.google.com/apikey`.

### Clone repositori

```bash
git clone https://github.com/AhmadHasanHabibie/Altera-edu.git
cd Altera-edu/android
```

### Siapkan `local.properties`

File `android/local.properties` tidak di-commit. Salin dari contoh:

**Windows PowerShell**

```powershell
Copy-Item .\local.properties.example .\local.properties
```

**macOS/Linux**

```bash
cp local.properties.example local.properties
```

Properti yang benar-benar dibaca dari `local.properties` pada `android/app/build.gradle.kts`:

| Properti | Wajib? | Keterangan |
|---|---|---|
| `GEMINI_API_KEY` | Tidak | API key Gemini yang dimasukkan ke `BuildConfig.GEMINI_API_KEY` saat build |
| `GEMINI_MODEL` | Tidak | Model default yang dimasukkan ke `BuildConfig.GEMINI_MODEL_DEFAULT` saat build |

Anda juga dapat mengisi API key langsung dari dalam aplikasi melalui **Profil → Pengaturan AI (Gemini)** setelah aplikasi terpasang, sehingga tidak perlu menanamkannya di APK.

### Build APK debug

**Windows PowerShell**

```powershell
.\gradlew.bat :app:assembleDebug
```

**macOS/Linux**

```bash
./gradlew :app:assembleDebug
```

Output default:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

### Build APK release

```powershell
.\gradlew.bat :app:assembleRelease
```

atau:

```bash
./gradlew :app:assembleRelease
```

Catatan signing release:

- Konfigurasi release di `android/app/build.gradle.kts` membaca `android/keystore.properties` jika file tersebut ada.
- Properti yang dibaca: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.
- Jangan pernah meng-commit `keystore.properties`, file `.jks`/`.keystore`, atau password ke Git.
- Jika `keystore.properties` tidak ada, build release tetap dapat menghasilkan APK tanpa konfigurasi signing release; untuk distribusi gunakan keystore resmi Anda sendiri.

### Install dan jalankan

Dengan perangkat/emulator terhubung:

```powershell
.\gradlew.bat :app:installDebug
```

atau install manual:

```bash
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Untuk pengembangan di Android Studio, buka folder `android/`, sinkronkan Gradle, pilih konfigurasi `app`, lalu jalankan di emulator atau perangkat fisik.

---

## Pengujian Unit Tests

Repositori memiliki **12 file unit test** dengan total **83 test method** di `android/app/src/test/java/altera/edu/app/`. Tidak ada test instrumentasi di `android/app/src/androidTest/`.

### Menjalankan test

**Windows PowerShell**

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

**macOS/Linux**

```bash
./gradlew :app:testDebugUnitTest
```

### Cakupan test

| File test | Modul | Jumlah | Cakupan utama |
|---|---|---:|---|
| `core/navigation/AlteraNavigationMappingTest.kt` | Navigasi | 3 | Rute bottom tab unik, tab berpindah ke tujuan sendiri, pemetaan tab ke destinasi yang diharapkan |
| `data/ai/AssistantResponseSanitizerTest.kt` | Sanitasi AI | 8 | Jawaban biasa dipertahankan, ekstraksi JSON internal, format section, unwrap fence JSON/Markdown, code/JSON sengaja tetap utuh, hapus artefak di luar code block, JSON rusak tidak crash |
| `data/ai/SummaryPlannerTest.kt` | Perencanaan ringkasan | 6 | Materi kecil satu batch, materi besar dipecah, truncation melebihi batas batch, chunk raksasa dipotong, `chunksFromText` mempertahankan id/paragraf, teks kosong diabaikan |
| `data/ai/prompt/DeveloperIdentityTest.kt` | Prompt/identitas | 3 | Deteksi pertanyaan identitas Indonesia & Inggris, pertanyaan umum tidak salah terdeteksi, jawaban nama tepat dan aturan identitas ditempatkan terakhir |
| `data/study/QuizAnswerCheckerTest.kt` | Penilaian kuis | 4 | Pilihan ganda menerima huruf/teks opsi, pemetaan benar-salah, isian/uraian dinilai sendiri |
| `data/study/SrsSchedulerTest.kt` | SRS flashcard | 3 | Grade Lupa mereset repetisi dan due sekarang, Cukup menumbuhkan interval, Mudah memberi interval lebih panjang dari Cukup |
| `feature/habits/data/HabitQuizValidatorTest.kt` | Validasi Habits | 12 | Payload valid dinormalisasi jadi 5 soal, JSON fence/prosa diterima, jumlah soal harus 5, kategori tidak cocok ditolak, opsi tidak lengkap/kosong/duplikat ditolak, kunci/penjelasan tidak valid ditolak, soal duplikat ditolak, variasi kesulitan wajib, label kesulitan Inggris dinormalkan, output rusak ditolak, kategori kosong diterima |
| `feature/habits/data/HabitScoringTest.kt` | Skor Habits | 5 | Semua benar skor penuh, campuran benar/salah/kosong, trim & normalisasi jawaban, jawaban kosong dianggap belum dijawab, set kosong aman |
| `feature/habits/data/HabitStreakCalculatorTest.kt` | Streak Habits | 6 | Riwayat kosong, satu hari memulai streak, hari berurutan membentuk current & best streak, hari terlewat mereset current tanpa menghapus best, duplikat/tidak urut dinormalkan, tanggal invalid diabaikan |
| `feature/habits/data/HabitTimeTest.kt` | Waktu Habits | 5 | Format clock menit/detik, pembulatan sisa detik, tanggal mengikuti `Asia/Jakarta`, label tanggal Indonesia, penantian pergantian hari Jakarta |
| `feature/tryout/data/TryoutModelsTest.kt` | Model Tryout | 12 | Codec jawaban kompleks & benar-salah, normalisasi isian singkat, evaluator pilihan tunggal/kompleks/benar-salah/isian, helper waktu & tanggal Jakarta, estimasi IRT, skor total gabungan subtes, kompatibilitas snapshot lama, ringkasan skor membatasi durasi |
| `feature/tryout/data/TryoutQuizValidatorTest.kt` | Validasi Tryout | 16 | Batch valid & parameter, JSON fence/prosa diterima, kode/jumlah/JSON salah ditolak, duplikat internal/eksternal ditolak, tipe non pilihan tunggal ditolak, bentuk jawaban/opsi/penjelasan rusak ditolak, prefix opsi dibersihkan, opsi shortcut terlarang ditolak, variasi kesulitan & stimulus LBI wajib, konten Inggris di subtes Indonesia ditolak, batch LBE full English diterima, validator soal tersimpan, prompt builder memakai materi & target subtes, prompt PU memetakan tipe jawaban, prompt LBE wajib Inggris |

---

## Keamanan, Privasi, dan Batasan yang Diketahui

### Keamanan API key dan rahasia

- **Arsitektur saat ini _client-side_:** aplikasi memanggil Gemini API langsung dari perangkat. Tidak ada backend perantara yang melindungi API key.
- API key yang diisi pengguna disimpan di DataStore lokal aplikasi, bukan di server.
- API key yang dimasukkan saat build melalui `GEMINI_API_KEY` akan tertanam di `BuildConfig` dan **berpotensi diekstrak dari APK**. Jangan gunakan API key pribadi/berbayar untuk distribusi publik.
- Jangan pernah meng-commit `android/local.properties`, `android/keystore.properties`, file `.jks`/`.keystore`, atau file `.env` apa pun.
- Logging HTTP hanya aktif pada build debug dengan level `BASIC`, dan header `x-goog-api-key` di-redact oleh `HttpLoggingInterceptor`.
- `AndroidManifest.xml` menetapkan `android:allowBackup="false"` untuk mengurangi risiko backup otomatis data lokal.

### Privasi data pengguna

- Data catatan, dokumen, hasil ekstraksi, ringkasan, kuis, flashcard, chat, profil, dan pengaturan disimpan di penyimpanan internal aplikasi.
- Tidak ditemukan fitur sinkronisasi cloud atau backup otomatis di kode saat ini.
- Menghapus aplikasi (uninstall) atau menghapus data aplikasi akan menghapus seluruh data lokal.
- Materi yang dikirim ke fitur AI (potongan teks, pertanyaan, riwayat chat terbatas, gambar) diproses oleh Gemini API eksternal.
- Fitur AI hanya mengirim konteks yang diperlukan; riwayat tutor yang dikirim dibatasi 8 giliran terakhir dan konteks chunk dibatasi 30.000 karakter.

### Batasan yang diketahui saat ini

- Belum ada rilis resmi di Google Play Store; saat ini berstatus **private beta**.
- Belum ada workflow CI/CD di repositori (`.github/` tidak ada).
- Belum ada folder `docs/screenshots/` dan belum ada screenshot resmi di repositori.
- Beberapa dokumen di `docs/` belum sinkron dengan kode terbaru (lihat [Indeks Dokumentasi](#indeks-dokumentasi)).
- Modul Learning lama masih memakai fallback data dummy dan belum terhubung penuh ke navigasi utama.
- Build release memerlukan keystore sendiri; jangan bagikan keystore atau API key.
- Pengujian pada perangkat fisik nyata dan pengujian dengan API key provider nyata belum tercatat sebagai artefak di repositori.
- `StudyScreen` untuk daftar belajar terpusat belum terhubung ke navigasi; akses fitur dilakukan dari Detail Dokumen dan Beranda.

---

## Status Proyek dan Roadmap

### Ringkasan status saat ini

| Area | Status di repositori |
|---|---|
| Versi aplikasi | `0.8.0-beta.1` (`versionCode 8`) |
| Tahap rilis | Private beta, bukan Play Store |
| Catatan & impor lokal | Tersedia di kode |
| Ekstraksi PDF/DOCX/gambar + OCR | Tersedia di kode |
| Ringkasan, kuis, flashcard, tutor AI | Tersedia di kode dan terhubung ke Gemini |
| Belajar harian & Literasi | Tersedia di kode, membutuhkan AI untuk membuat materi |
| Habits & streak | Tersedia di kode |
| Tryout UTBK-SNBT 2027 | Tersedia di kode, skor berupa estimasi internal |
| Modul Learning lama | Eksperimental, ada fallback dummy, belum punya pintu masuk navigasi utama |
| Unit test | 12 file, 83 test |
| Instrumentation test | Dependensi ada, belum ada file test |
| CI/CD & screenshot | Belum ada di repositori |
| Dokumentasi `docs/` | Ada, tetapi sebagian historis/belum sinkron dengan kode v12 dan arsitektur client-side |

### Roadmap dari dokumen lama dan kondisi aktual

Dokumen [docs/ROADMAP.md](docs/ROADMAP.md) mencatat milestone M0–M7: fondasi, UI & DB lokal, impor/ekstraksi, AI gateway, ringkasan AI, AI study engine, integrasi & QA, dan private beta. Setelah itu, kode di repositori berkembang lebih jauh dengan modul **Belajar Harian**, **Habits**, **Tryout**, serta pemisahan Learning lama.

Hal yang belum diselesaikan atau perlu ditindaklanjuti:

- Uji end-to-end di 2–3 perangkat fisik dengan koneksi nyata.
- Uji fitur AI dengan API key Gemini nyata dan verifikasi perilaku kuota/model.
- Menyelaraskan `docs/` dengan implementasi client-side terbaru (hapus/arsipkan klaim backend Go dan Groq bila tidak dipakai).
- Memutuskan apakah modul Learning lama akan dihapus, digabung ke Belajar Harian, atau dilanjutkan.
- Menghubungkan `StudyScreen` atau menghapus kode yang tidak terpakai dari navigasi.
- Menambahkan backup/ekspor data lokal bila diperlukan, serta mekanisme distribusi rilis yang aman.
- Menambahkan screenshot dan dokumentasi penggunaan.

---

## Indeks Dokumentasi

| Dokumen | Isi | Catatan status |
|---|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Prinsip arsitektur, layer, offline/online, alur dokumen, dan keamanan | Sebagian historis: masih menyebut backend Go dan `domain/` terpisah yang tidak ada di kode saat ini |
| [docs/API.md](docs/API.md) | Kontrak API backend `/api/v1/*`, auth token, format error, kuota | Dokumen desain backend; folder backend tidak ada di repositori saat ini |
| [docs/DATABASE.md](docs/DATABASE.md) | Skema Room dan migrasi | Masih menjelaskan skema sampai versi 4; kode sudah mencapai versi 12 |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Milestone M0–M7 dan prioritas | Catatan historis pengembangan; modul setelah M7 tercermin di kode |
| [docs/AI_PROVIDERS.md](docs/AI_PROVIDERS.md) | Strategi provider, routing, chunking, validasi output, biaya/kuota | Masih membahas Gemini + Groq via backend; kode Android saat ini hanya Gemini API langsung |
| [docs/BETA_CHECKLIST.md](docs/BETA_CHECKLIST.md) | Checklist private beta | Masih menyebut backend, `ALTERA_API_BASE_URL`, dan `ALTERA_SHARED_TOKEN` yang tidak dibaca kode saat ini |

---

## Pengembang, Portofolio, dan Lisensi

- **Aplikasi:** ALTERA
- **Package name:** `altera.edu.app`
- **Versi:** `0.8.0-beta.1` (`versionCode 8`)
- **Pengembang Utama:** **Ahmad Hasan Habibie** (_Lead Developer & Creator_)
- **Latar:** Siswa RPL, SMK Negeri 17 Jakarta
- **Portofolio:** https://ahmadhasanhabibie.github.io/Portofolio-AhmadHasanHabibie/
- **GitHub:** https://github.com/AhmadHasanHabibie
- **Repositori:** https://github.com/AhmadHasanHabibie/Altera-edu

**Hak Cipta:**

> © 2026 Ahmad Hasan Habibie. All rights reserved.

Repositori ini tidak menyertakan file `LICENSE` open source. Karena itu tidak ada lisensi MIT, Apache, atau lisensi terbuka lain yang diberikan; seluruh hak cipta dipertahankan oleh pemilik.
