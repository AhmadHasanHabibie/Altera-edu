package altera.edu.app.data.repository

import altera.edu.app.core.database.dao.DocumentContentDao
import altera.edu.app.core.database.dao.DocumentDao
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.core.network.ContentChunkDto
import altera.edu.app.data.ai.SummaryPlan
import altera.edu.app.data.ai.SummaryPlanner
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentContext @Inject constructor(
    private val documentDao: DocumentDao,
    private val documentContentDao: DocumentContentDao,
) {
    data class Data(
        val document: DocumentEntity,
        val chunks: List<ContentChunkDto>,
        val plan: SummaryPlan,
    )

    suspend fun load(documentId: String, maxBatches: Int = 1): Data? {
        val document = documentDao.getById(documentId) ?: return null
        val stored = documentContentDao.getByDocument(documentId)
            .map { ContentChunkDto(chunkId = it.id, page = it.pageIndex, text = it.text) }
        val chunks = stored.ifEmpty {
            SummaryPlanner.chunksFromText(document.contentText.orEmpty(), chunkIdPrefix = "doc")
        }
        return Data(document = document, chunks = chunks, plan = SummaryPlanner.plan(chunks, maxBatches = maxBatches))
    }

    fun truncationWarnings(plan: SummaryPlan): List<String> {
        val warnings = mutableListOf<String>()
        if (plan.truncated) {
            warnings += "Materi sangat panjang: hanya bagian awal yang dipakai (${plan.includedChars} dari ${plan.totalChars} karakter)."
        }
        return warnings
    }
}
