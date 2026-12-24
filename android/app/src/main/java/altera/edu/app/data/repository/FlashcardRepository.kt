package altera.edu.app.data.repository

import androidx.room.withTransaction
import altera.edu.app.core.database.AlteraDatabase
import altera.edu.app.core.database.dao.FlashcardDao
import altera.edu.app.core.database.dao.FlashcardDeckDao
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.FlashcardEntity
import altera.edu.app.data.study.SrsGrade
import altera.edu.app.data.study.SrsScheduler
import altera.edu.app.data.study.SrsState
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FlashcardRepository @Inject constructor(
    private val db: AlteraDatabase,
    private val deckDao: FlashcardDeckDao,
    private val cardDao: FlashcardDao,
    private val context: DocumentContext,
    private val ai: AiGatewayRepository,
    private val json: Json,
) {
    fun observeDecks(documentId: String): Flow<List<FlashcardDeckEntity>> = deckDao.observeByDocument(documentId)
    fun observeAllDecks(): Flow<List<FlashcardDeckEntity>> = deckDao.observeAll()
    fun observeDeck(id: String): Flow<FlashcardDeckEntity?> = deckDao.observeById(id)
    suspend fun getDeck(id: String): FlashcardDeckEntity? = deckDao.getById(id)
    suspend fun getCards(id: String): List<FlashcardEntity> = cardDao.getByDeck(id)
    suspend fun getDueCards(id: String, now: Long = System.currentTimeMillis()): List<FlashcardEntity> =
        cardDao.getDue(id, now)
    suspend fun countCards(id: String): Int = cardDao.countByDeck(id)
    suspend fun countDue(id: String, now: Long = System.currentTimeMillis()): Int = cardDao.countDue(id, now)

    suspend fun generate(documentId: String, maxCards: Int): Result<String> {
        val safeMax = maxCards.coerceIn(1, 40)
        val data = context.load(documentId, maxBatches = 1)
            ?: return Result.failure(SummaryException("NOT_FOUND", "Dokumen tidak ditemukan."))
        val chunks = data.plan.batches.firstOrNull()?.chunks.orEmpty()
        if (chunks.isEmpty()) {
            return Result.failure(SummaryException("EMPTY_CONTENT", "Dokumen belum punya teks untuk dibuat kartu."))
        }

        val result = ai.generateFlashcards(chunks = chunks, maxCards = safeMax)
        val response = when (result) {
            is AiResult.Success -> result.data
            is AiResult.Failure -> return Result.failure(SummaryException(result.code, result.message, result.retryable))
        }
        val cards = response.flashcards.filter { it.front.isNotBlank() && it.back.isNotBlank() }
        if (cards.isEmpty()) {
            return Result.failure(SummaryException("AI_INVALID_OUTPUT", "AI tidak menghasilkan kartu yang valid. Coba lagi."))
        }

        val deckId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val warnings = (response.warnings + context.truncationWarnings(data.plan))
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .ifBlank { null }
        val deck = FlashcardDeckEntity(
            id = deckId,
            documentId = documentId,
            title = data.document.title.take(80),
            providerUsed = response.providerUsed.ifBlank { null },
            model = response.model.ifBlank { null },
            warnings = warnings,
            createdAt = now,
            updatedAt = now,
        )
        val entities = cards.mapIndexed { index, card ->
            FlashcardEntity(
                id = UUID.randomUUID().toString(),
                deckId = deckId,
                front = card.front,
                back = card.back,
                sourceRefsJson = json.encodeToString(card.sourceRefs),
                orderIndex = index,
                dueAt = now,
            )
        }
        db.withTransaction {
            deckDao.upsert(deck)
            cardDao.insertAll(entities)
        }
        return Result.success(deckId)
    }

    suspend fun review(cardId: String, grade: SrsGrade, now: Long = System.currentTimeMillis()): Boolean {
        val card = cardDao.getById(cardId) ?: return false
        val next = SrsScheduler.schedule(
            previous = SrsState(
                intervalDays = card.intervalDays,
                ease = card.ease,
                repetitions = card.repetitions,
                dueAt = card.dueAt,
            ),
            grade = grade,
            now = now,
        )
        cardDao.updateReview(
            id = cardId,
            intervalDays = next.intervalDays,
            ease = next.ease,
            repetitions = next.repetitions,
            dueAt = next.dueAt,
            lastGrade = grade.name,
        )
        deckDao.touch(card.deckId, now)
        return true
    }

    suspend fun delete(id: String) {
        db.withTransaction {
            cardDao.deleteByDeck(id)
            deckDao.deleteById(id)
        }
    }
}
