package altera.edu.app.feature.dailylearning.data

import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyLearningRepository @Inject constructor(
    private val materialDao: DailyMaterialDao,
    private val additionalDao: DailyAdditionalMaterialDao,
    private val topicDao: DailyTopicHistoryDao,
    private val stateDao: DailyGenerationStateDao,
    private val json: Json,
    private val generator: DailyMaterialGenerator
) {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val labelFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))

    fun todayDate(): String = ZonedDateTime.now(zone).format(dateFmt)
    fun todayLabel(): String = ZonedDateTime.now(zone).format(labelFmt)

    suspend fun getReadyMaterials(date: String, subtestIds: List<String>): List<DailyMaterialEntity> =
        materialDao.getReadyByDateAndSubtests(date, subtestIds)

    fun observeLibrary(date: String): Flow<DailyLibraryUiState> =
        combine(
            materialDao.observeByDate(date),
            stateDao.observeForDate(date),
        ) { list, states ->
            val bySubtest = list.associateBy { DailySubtestId.fromCode(it.subtestId) }
            val stateBySubtest = states.associateBy { it.subtestId }
            val items = DailySubtestId.ordered.map { st ->
                val e = bySubtest[st]
                val gen = stateBySubtest[st.code]
                // A previously valid material always wins so a failed re-generation
                // never removes content the user can still read.
                val status = when {
                    e?.generationStatus == "SIAP" -> DailyMaterialStatus.SIAP
                    gen?.generationStatus == "GAGAL" -> DailyMaterialStatus.GAGAL
                    gen?.generationStatus == "SEDANG_DISIAPKAN" -> DailyMaterialStatus.SEDANG_DISIAPKAN
                    gen?.generationStatus == "MENUNGGU" -> DailyMaterialStatus.MENUNGGU
                    e != null -> statusFromMaterial(e.generationStatus)
                    else -> DailyMaterialStatus.BELUM_ADA
                }
                if (e == null) {
                    DailyMaterialUi(
                        subtestId = st,
                        title = "Belum tersedia",
                        topic = "",
                        contentMarkdown = "",
                        summary = "",
                        learningObjectives = emptyList(),
                        createdAtEpochMs = 0L,
                        materialDate = date,
                        status = status,
                        modelUsed = null,
                        estimatedReadingMinutes = 0
                    )
                } else {
                    DailyMaterialUi(
                        id = e.id,
                        subtestId = st,
                        title = e.title,
                        topic = e.topic,
                        contentMarkdown = e.contentMarkdown,
                        summary = e.summary,
                        learningObjectives = runCatching { json.decodeFromString<List<String>>(e.learningObjectivesJson) }.getOrDefault(emptyList()),
                        createdAtEpochMs = e.createdAtEpochMs,
                        materialDate = e.materialDate,
                        status = status,
                        modelUsed = e.modelUsed,
                        estimatedReadingMinutes = e.estimatedReadingMinutes
                    )
                }
            }
            DailyLibraryUiState(
                dateLabel = todayLabel(),
                materialDate = date,
                items = items,
                isLoading = false,
                generatingCount = items.count { it.status == DailyMaterialStatus.MENUNGGU || it.status == DailyMaterialStatus.SEDANG_DISIAPKAN }
            )
        }

    private fun statusFromMaterial(raw: String): DailyMaterialStatus = when (raw) {
        "SIAP" -> DailyMaterialStatus.SIAP
        "SEDANG_DISIAPKAN" -> DailyMaterialStatus.SEDANG_DISIAPKAN
        "MENUNGGU" -> DailyMaterialStatus.MENUNGGU
        "GAGAL" -> DailyMaterialStatus.GAGAL
        else -> DailyMaterialStatus.BELUM_ADA
    }

    private val subtestLocks = mutableMapOf<String, Mutex>()

    private fun lockFor(key: String): Mutex = synchronized(subtestLocks) {
        subtestLocks.getOrPut(key) { Mutex() }
    }

    suspend fun ensureTodayGenerated() {
        val date = todayDate()
        for (st in DailySubtestId.ordered) {
            generateSubtestIfNeeded(date, st)
        }
    }

    /**
     * Used by the Learning detail screens so retry only touches the subtest
     * currently open instead of regenerating the whole day.
     */
    suspend fun ensureGeneratedForSubtest(subtestCode: String) {
        val date = todayDate()
        generateSubtestIfNeeded(date, DailySubtestId.fromCode(subtestCode))
    }

    private suspend fun generateSubtestIfNeeded(date: String, st: DailySubtestId) {
        val key = "$date|${st.code}"
        // Per-subtest mutex prevents duplicate requests for the same material
        // while still allowing different subtests to be generated concurrently.
        lockFor(key).withLock {
            val existing = try {
                materialDao.getByDateAndSubtest(date, st.code)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (existing?.generationStatus == "SIAP") return

            stateDao.upsert(
                DailyGenerationStateEntity(
                    materialDate = date,
                    subtestId = st.code,
                    generationStatus = "SEDANG_DISIAPKAN",
                    retryCount = 0,
                    lastError = null,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )

            val usedTopics = try {
                topicDao.getTopicsForSubtest(st.code)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }

            var attempt = 0
            var success = false
            var lastErr: String? = null
            while (attempt < 2 && !success) {
                val result: Result<DailyGeneratedMaterial> = try {
                    generator.generateForSubtest(st, date, usedTopics)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
                if (result.isSuccess) {
                    val m = result.getOrThrow()
                    val entity = DailyMaterialEntity(
                        subtestId = st.code,
                        title = m.title,
                        topic = m.topic,
                        contentMarkdown = m.contentMarkdown,
                        summary = m.summary,
                        learningObjectivesJson = json.encodeToString(m.learningObjectives),
                        createdAtEpochMs = System.currentTimeMillis(),
                        materialDate = date,
                        generationStatus = "SIAP",
                        modelUsed = m.modelUsed,
                        estimatedReadingMinutes = m.estimatedReadingMinutes
                    )
                    val id = materialDao.insert(entity)
                    try {
                        topicDao.insert(DailyTopicHistoryEntity(subtestId = st.code, topic = m.topic, materialDate = date, materialId = id))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // Topic history is best-effort only.
                    }
                    stateDao.upsert(
                        DailyGenerationStateEntity(
                            materialDate = date,
                            subtestId = st.code,
                            generationStatus = "SIAP",
                            retryCount = attempt,
                            lastError = null,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    success = true
                } else {
                    lastErr = result.exceptionOrNull()?.message?.take(240)
                    attempt++
                    if (attempt < 2) delay(1200L * attempt)
                }
            }
            if (!success) {
                stateDao.upsert(
                    DailyGenerationStateEntity(
                        materialDate = date,
                        subtestId = st.code,
                        generationStatus = "GAGAL",
                        retryCount = attempt,
                        lastError = lastErr ?: "Gagal menghasilkan materi. Cek API key/internet.",
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    // Keep for compatibility if referenced; prefer ensureTodayGenerated()
    suspend fun ensureTodayGeneratedMock() = ensureTodayGenerated()

    private fun buildMockMaterial(st: DailySubtestId, date: String): DailyMaterialEntity {
        val topics = when (st) {
            DailySubtestId.PU -> listOf("Penalaran deduktif dasar", "Menilai argumen dan asumsi", "Pola hubungan antar pernyataan")
            DailySubtestId.PPU -> listOf("Makna kata dalam konteks", "Hubungan gagasan antar kalimat", "Pemahaman istilah umum")
            DailySubtestId.PBM -> listOf("Kalimat efektif dan kepaduan", "Struktur paragraf dan gagasan utama", "Konjungsi dan kohesi wacana")
            DailySubtestId.PK -> listOf("Operasi hitung dan pecahan", "Perbandingan dan persentase", "Pola bilangan dan aljabar dasar")
            DailySubtestId.LBI -> listOf("Gagasan utama teks", "Inferensi dan simpulan", "Menganalisis tujuan penulis")
            DailySubtestId.LBE -> listOf("Main idea and details", "Vocabulary in context", "Author's purpose")
            DailySubtestId.PM -> listOf("Pemodelan matematika kontekstual", "Interpretasi grafik dan data", "Penalaran kuantitatif dalam soal cerita")
        }
        val topic = topics.random()
        val objectives = listOf(
            "Memahami konsep inti ${st.title.lowercase()} terkait topik: $topic.",
            "Mengidentifikasi pola/kaidah penting yang sering muncul di UTBK.",
            "Menerapkan konsep pada contoh sederhana dan menghindari miskonsepsi umum."
        )
        val content = """
# ${st.title} — $topic

## Pengantar
Materi ini disusun sebagai bahan belajar harian (mock) untuk **${st.title}** pada tanggal **$date**. Topik: **$topic**.

Tujuan pembelajaran:
- ${objectives.joinToString("\n- ")}

## Konsep Dasar
Jelaskan fondasi topik secara bertahap. Pada tahap awal, pahami istilah kunci dan hubungan antar konsep sebelum masuk ke contoh.

## Pembahasan Mendalam
Bagian ini membahas alur berpikir, langkah analisis, dan kaitan konsep. Gunakan contoh sederhana lalu tingkatkan kompleksitas secara perlahan.

## Contoh Penerapan
**Konteks:** contoh ringkas terkait $topic.
- Langkah 1: identifikasi informasi penting.
- Langkah 2: terapkan kaidah/rumus/prinsip yang sesuai.
- Langkah 3: verifikasi hasil dan simpulkan.

## Strategi Memahami Materi UTBK
- Baca instruksi/teks dengan saksama.
- Cari kata kunci dan hubungan logis.
- Hindari asumsi di luar informasi yang diberikan.

## Kesalahan Umum dan Miskonsepsi
- Terburu-buru menarik kesimpulan tanpa bukti.
- Mengabaikan definisi/istilah kunci.
- Mencampur konsep yang mirip tapi berbeda.

## Rangkuman
- Topik: $topic.
- Fokus pada pemahaman konsep dan penerapan bertahap.
- Latih dengan contoh dan cek kesalahan umum.

## Istilah Penting
- **Konsep inti:** ide dasar yang menjadi landasan pembahasan.
- **Penerapan:** menggunakan konsep pada konteks/soal.
        """.trimIndent()
        val summary = "Ringkasan mock: $topic untuk ${st.title}. Fokus pada konsep dasar, contoh penerapan, dan kesalahan umum."
        return DailyMaterialEntity(
            subtestId = st.code,
            title = "$topic — ${st.title}",
            topic = topic,
            contentMarkdown = content,
            summary = summary,
            learningObjectivesJson = json.encodeToString(objectives),
            createdAtEpochMs = System.currentTimeMillis(),
            materialDate = date,
            generationStatus = "SIAP",
            modelUsed = "MOCK_GENERATOR",
            estimatedReadingMinutes = 12
        )
    }

    fun observeAdditionalApproved(parentId: Long): Flow<List<AdditionalMaterialUi>> =
        additionalDao.observeApprovedByParent(parentId).map { list ->
            list.map {
                AdditionalMaterialUi(
                    id = it.id,
                    parentMaterialId = it.parentMaterialId,
                    subtestId = DailySubtestId.fromCode(it.subtestId),
                    title = it.title,
                    contentMarkdown = it.contentMarkdown,
                    createdAtEpochMs = it.createdAtEpochMs,
                    status = AdditionalMaterialStatus.APPROVED
                )
            }
        }

    suspend fun getAdditionalById(id: Long): AdditionalMaterialUi? {
        val e = additionalDao.getById(id) ?: return null
        return AdditionalMaterialUi(
            id = e.id,
            parentMaterialId = e.parentMaterialId,
            subtestId = DailySubtestId.fromCode(e.subtestId),
            title = e.title,
            contentMarkdown = e.contentMarkdown,
            createdAtEpochMs = e.createdAtEpochMs,
            status = AdditionalMaterialStatus.APPROVED
        )
    }

    suspend fun getMaterialById(id: Long): DailyMaterialUi? {
        val e = materialDao.getById(id) ?: return null
        return DailyMaterialUi(
            id = e.id,
            subtestId = DailySubtestId.fromCode(e.subtestId),
            title = e.title,
            topic = e.topic,
            contentMarkdown = e.contentMarkdown,
            summary = e.summary,
            learningObjectives = runCatching { json.decodeFromString<List<String>>(e.learningObjectivesJson) }.getOrDefault(emptyList()),
            createdAtEpochMs = e.createdAtEpochMs,
            materialDate = e.materialDate,
            status = when (e.generationStatus) {
                "SIAP" -> DailyMaterialStatus.SIAP
                "SEDANG_DISIAPKAN" -> DailyMaterialStatus.SEDANG_DISIAPKAN
                "MENUNGGU" -> DailyMaterialStatus.MENUNGGU
                "GAGAL" -> DailyMaterialStatus.GAGAL
                else -> DailyMaterialStatus.BELUM_ADA
            },
            modelUsed = e.modelUsed,
            estimatedReadingMinutes = e.estimatedReadingMinutes
        )
    }

    suspend fun deleteAdditional(id: Long) {
        val e = additionalDao.getById(id) ?: return
        additionalDao.delete(e)
    }

    suspend fun saveApprovedAdditional(parent: DailyMaterialUi, title: String, contentMd: String) {
        val entity = DailyAdditionalMaterialEntity(
            parentMaterialId = parent.id,
            subtestId = parent.subtestId.code,
            title = title.ifBlank { "Pendalaman Materi" },
            contentMarkdown = contentMd,
            createdAtEpochMs = System.currentTimeMillis(),
            approvalStatus = "APPROVED"
        )
        additionalDao.insert(entity)
    }
}
