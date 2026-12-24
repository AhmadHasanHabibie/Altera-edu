package altera.edu.app.data.repository

import androidx.room.withTransaction
import altera.edu.app.core.database.AlteraDatabase
import altera.edu.app.core.database.dao.QuestionDao
import altera.edu.app.core.database.dao.QuestionSetDao
import altera.edu.app.core.database.entity.QuestionEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.network.QuestionDto
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class QuizConfigDto(
    val questionTypes: List<String> = emptyList(),
    val count: Int = 0,
    val difficulty: String = "medium",
)

@Singleton
class QuizRepository @Inject constructor(
    private val db: AlteraDatabase,
    private val setDao: QuestionSetDao,
    private val questionDao: QuestionDao,
    private val context: DocumentContext,
    private val ai: AiGatewayRepository,
    private val json: Json,
) {
    fun observeSets(documentId: String): Flow<List<QuestionSetEntity>> = setDao.observeByDocument(documentId)
    fun observeAllSets(): Flow<List<QuestionSetEntity>> = setDao.observeAll()
    fun observeSet(id: String): Flow<QuestionSetEntity?> = setDao.observeById(id)
    suspend fun getSet(id: String): QuestionSetEntity? = setDao.getById(id)
    suspend fun getQuestions(setId: String): List<QuestionEntity> = questionDao.getBySet(setId)
    fun parseOptions(question: QuestionEntity): List<String> =
        runCatching { json.decodeFromString<List<String>>(question.optionsJson) }.getOrDefault(emptyList())
    fun parseConfig(set: QuestionSetEntity): QuizConfigDto =
        runCatching { json.decodeFromString<QuizConfigDto>(set.configJson) }.getOrDefault(QuizConfigDto())

    suspend fun generate(
        documentId: String,
        questionTypes: List<String>,
        count: Int,
        difficulty: String,
    ): Result<String> {
        val safeCount = count.coerceIn(1, 20)
        val types = questionTypes.filter { it in setOf("multiple_choice", "true_false", "short_answer", "essay") }
            .ifEmpty { listOf("multiple_choice") }
        val safeDifficulty = difficulty.takeIf { it in setOf("easy", "medium", "hard") } ?: "medium"

        val data = context.load(documentId, maxBatches = 1)
            ?: return Result.failure(SummaryException("NOT_FOUND", "Dokumen tidak ditemukan."))
        val chunks = data.plan.batches.firstOrNull()?.chunks.orEmpty()
        if (chunks.isEmpty()) {
            return Result.failure(SummaryException("EMPTY_CONTENT", "Dokumen belum punya teks untuk dibuat soal."))
        }

        val result = ai.generateQuestions(
            chunks = chunks,
            questionTypes = types,
            count = safeCount,
            difficulty = safeDifficulty,
        )
        val response = when (result) {
            is AiResult.Success -> result.data
            is AiResult.Failure -> return Result.failure(SummaryException(result.code, result.message, result.retryable))
        }
        val questions = response.questions.filter { it.question.isNotBlank() && it.answer.isNotBlank() }
        if (questions.isEmpty()) {
            return Result.failure(SummaryException("AI_INVALID_OUTPUT", "AI tidak menghasilkan soal yang valid. Coba lagi."))
        }

        val setId = UUID.randomUUID().toString()
        val warnings = (response.warnings + context.truncationWarnings(data.plan))
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .ifBlank { null }
        val set = QuestionSetEntity(
            id = setId,
            documentId = documentId,
            difficulty = safeDifficulty,
            configJson = json.encodeToString(QuizConfigDto(types, safeCount, safeDifficulty)),
            providerUsed = response.providerUsed.ifBlank { null },
            model = response.model.ifBlank { null },
            warnings = warnings,
        )
        val entities = questions.mapIndexed { index, q -> q.toEntity(setId, index) }
        db.withTransaction {
            setDao.upsert(set)
            questionDao.insertAll(entities)
        }
        return Result.success(setId)
    }

    suspend fun delete(id: String) {
        db.withTransaction {
            questionDao.deleteBySet(id)
            setDao.deleteById(id)
        }
    }

    private fun QuestionDto.toEntity(setId: String, index: Int) = QuestionEntity(
        id = UUID.randomUUID().toString(),
        questionSetId = setId,
        type = type,
        questionText = question,
        optionsJson = json.encodeToString(options),
        answer = answer,
        explanation = explanation,
        sourceRefsJson = json.encodeToString(sourceRefs),
        orderIndex = index,
    )
}
