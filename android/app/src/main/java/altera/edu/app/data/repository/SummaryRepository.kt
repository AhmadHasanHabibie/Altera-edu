package altera.edu.app.data.repository

import altera.edu.app.core.database.dao.SummaryDao
import altera.edu.app.core.database.entity.SummaryEntity
import altera.edu.app.core.network.ContentChunkDto
import altera.edu.app.core.network.SummarySectionDto
import altera.edu.app.data.ai.SummaryPlanner
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

class SummaryException(val code: String, message: String, val retryable: Boolean = false) : Exception(message)

@Singleton
class SummaryRepository @Inject constructor(
    private val summaryDao: SummaryDao,
    private val context: DocumentContext,
    private val ai: AiGatewayRepository,
    private val json: Json,
) {
    fun observeSummaries(documentId: String): Flow<List<SummaryEntity>> = summaryDao.observeByDocument(documentId)
    fun observeSummary(id: String): Flow<SummaryEntity?> = summaryDao.observeById(id)
    suspend fun getSummary(id: String): SummaryEntity? = summaryDao.getById(id)

    fun parseSections(summary: SummaryEntity): List<SummarySectionDto> =
        runCatching { json.decodeFromString<List<SummarySectionDto>>(summary.contentJson) }
            .getOrDefault(emptyList())

    suspend fun generate(documentId: String, mode: String): Result<String> {
        val data = context.load(documentId, maxBatches = SummaryPlanner.MAX_BATCHES)
            ?: return Result.failure(SummaryException("NOT_FOUND", "Dokumen tidak ditemukan."))
        val plan = data.plan
        if (data.chunks.isEmpty() || plan.batches.isEmpty()) {
            return Result.failure(
                SummaryException("EMPTY_CONTENT", "Dokumen belum punya teks. Impor atau proses ulang dulu, ya.")
            )
        }
        val warnings = mutableListOf<String>()
        if (plan.requiresMerge) {
            warnings += "Materi panjang: ringkasan disusun bertahap dari ${plan.batches.size} bagian."
        }
        warnings += context.truncationWarnings(plan)

        val response = if (!plan.requiresMerge) {
            val result = ai.summarize(mode = mode, chunks = plan.batches.first().chunks)
            when (result) {
                is AiResult.Success -> result.data
                is AiResult.Failure -> return Result.failure(SummaryException(result.code, result.message, result.retryable))
            }
        } else {
            val partials = mutableListOf<List<SummarySectionDto>>()
            for (batch in plan.batches) {
                val result = ai.summarize(mode = "key_points", chunks = batch.chunks)
                when (result) {
                    is AiResult.Success -> partials += result.data.summary?.sections.orEmpty()
                    is AiResult.Failure -> return Result.failure(SummaryException(result.code, result.message, result.retryable))
                }
            }
            val mergedChunks = partials.mapIndexed { index, sections ->
                val body = buildString {
                    append("Bagian ${index + 1}:\n")
                    sections.forEach { section ->
                        if (section.title.isNotBlank()) append("${section.title}\n")
                        section.bullets.filter { it.isNotBlank() }.forEach { append("- $it\n") }
                    }
                }
                ContentChunkDto(chunkId = "partial-${index + 1}", text = body.trim())
            }
            if (mergedChunks.isEmpty()) {
                return Result.failure(SummaryException("AI_INVALID_OUTPUT", "AI tidak menghasilkan ringkasan bertahap."))
            }
            val mergeChunks = SummaryPlanner.plan(mergedChunks, maxBatches = 1).batches.firstOrNull()?.chunks.orEmpty()
            if (mergeChunks.isEmpty()) {
                return Result.failure(SummaryException("AI_INVALID_OUTPUT", "Ringkasan bertahap kosong."))
            }
            val result = ai.summarize(mode = mode, chunks = mergeChunks)
            when (result) {
                is AiResult.Success -> result.data
                is AiResult.Failure -> return Result.failure(SummaryException(result.code, result.message, result.retryable))
            }
        }

        val sections = sanitize(response.summary?.sections.orEmpty())
        if (sections.isEmpty()) {
            return Result.failure(SummaryException("AI_INVALID_OUTPUT", "AI tidak mengembalikan ringkasan yang bisa dibaca. Coba lagi."))
        }
        val now = System.currentTimeMillis()
        val entity = SummaryEntity(
            id = UUID.randomUUID().toString(),
            documentId = documentId,
            mode = mode,
            contentJson = json.encodeToString(sections),
            providerUsed = response.providerUsed.ifBlank { null },
            model = response.model.ifBlank { null },
            warnings = (response.warnings + warnings).filter { it.isNotBlank() }.joinToString("\n").ifBlank { null },
            createdAt = now,
            updatedAt = now,
        )
        summaryDao.upsert(entity)
        return Result.success(entity.id)
    }

    suspend fun saveEdited(id: String, sections: List<SummarySectionDto>): Result<Unit> {
        val clean = sanitize(sections)
        if (clean.isEmpty()) {
            return Result.failure(SummaryException("EMPTY_SUMMARY", "Ringkasan tidak boleh kosong. Isi minimal satu poin."))
        }
        if (summaryDao.getById(id) == null) {
            return Result.failure(SummaryException("NOT_FOUND", "Ringkasan tidak ditemukan."))
        }
        summaryDao.updateContent(
            id = id,
            contentJson = json.encodeToString(clean),
            updatedAt = System.currentTimeMillis(),
        )
        return Result.success(Unit)
    }

    suspend fun delete(id: String) = summaryDao.deleteById(id)

    private fun sanitize(sections: List<SummarySectionDto>): List<SummarySectionDto> =
        sections.mapNotNull { section ->
            val bullets = section.bullets.map { it.trim() }.filter { it.isNotEmpty() }
            val title = section.title.trim()
            if (title.isEmpty() && bullets.isEmpty()) null
            else SummarySectionDto(title = title.ifEmpty { "Poin penting" }, bullets = bullets)
        }
}
