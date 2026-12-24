package altera.edu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import altera.edu.app.core.database.entity.DocumentContentEntity
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.core.database.entity.FolderEntity
import altera.edu.app.core.database.entity.ChatMessageEntity
import altera.edu.app.core.database.entity.ChatSessionEntity
import altera.edu.app.core.database.entity.ChatSessionSummary
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.FlashcardEntity
import altera.edu.app.core.database.entity.QuestionEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.database.entity.SubjectEntity
import altera.edu.app.core.database.entity.SummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE subjectId = :subjectId ORDER BY createdAt DESC")
    fun observeBySubject(subjectId: String): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE title LIKE '%' || :q || '%' OR contentText LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    fun search(q: String): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: DocumentEntity)

    @Update
    suspend fun update(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM documents")
    fun observeCount(): Flow<Int>
}

@Dao
interface DocumentContentDao {
    @Query("SELECT * FROM document_contents WHERE documentId = :documentId ORDER BY chunkIndex ASC")
    fun observeByDocument(documentId: String): Flow<List<DocumentContentEntity>>

    @Query("SELECT * FROM document_contents WHERE documentId = :documentId ORDER BY chunkIndex ASC")
    suspend fun getByDocument(documentId: String): List<DocumentContentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DocumentContentEntity>)

    @Query("DELETE FROM document_contents WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface SummaryDao {
    @Query("SELECT * FROM summaries WHERE documentId = :documentId ORDER BY createdAt DESC")
    fun observeByDocument(documentId: String): Flow<List<SummaryEntity>>

    @Query("SELECT * FROM summaries WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SummaryEntity?>

    @Query("SELECT * FROM summaries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: SummaryEntity)

    @Query("UPDATE summaries SET contentJson = :contentJson, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: String, contentJson: String, updatedAt: Long)

    @Query("DELETE FROM summaries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM summaries WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: String)
}


@Dao
interface QuestionSetDao {
    @Query("SELECT * FROM question_sets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QuestionSetEntity>>

    @Query("SELECT * FROM question_sets WHERE documentId = :documentId ORDER BY createdAt DESC")
    fun observeByDocument(documentId: String): Flow<List<QuestionSetEntity>>

    @Query("SELECT * FROM question_sets WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<QuestionSetEntity?>

    @Query("SELECT * FROM question_sets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): QuestionSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(set: QuestionSetEntity)

    @Query("DELETE FROM question_sets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM question_sets WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE questionSetId = :setId ORDER BY orderIndex ASC")
    suspend fun getBySet(setId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE questionSetId = :setId ORDER BY orderIndex ASC")
    fun observeBySet(setId: String): Flow<List<QuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE questionSetId = :setId")
    suspend fun deleteBySet(setId: String)

    @Query("DELETE FROM questions WHERE questionSetId IN (SELECT id FROM question_sets WHERE documentId = :documentId)")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface FlashcardDeckDao {
    @Query("SELECT * FROM flashcard_decks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FlashcardDeckEntity>>

    @Query("SELECT * FROM flashcard_decks WHERE documentId = :documentId ORDER BY createdAt DESC")
    fun observeByDocument(documentId: String): Flow<List<FlashcardDeckEntity>>

    @Query("SELECT * FROM flashcard_decks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<FlashcardDeckEntity?>

    @Query("SELECT * FROM flashcard_decks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FlashcardDeckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(deck: FlashcardDeckEntity)

    @Query("UPDATE flashcard_decks SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: String, updatedAt: Long)

    @Query("DELETE FROM flashcard_decks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM flashcard_decks WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FlashcardEntity?

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY orderIndex ASC")
    suspend fun getByDeck(deckId: String): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY orderIndex ASC")
    fun observeByDeck(deckId: String): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId AND dueAt <= :now ORDER BY dueAt ASC")
    suspend fun getDue(deckId: String, now: Long): List<FlashcardEntity>

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId")
    suspend fun countByDeck(deckId: String): Int

    @Query("SELECT COUNT(*) FROM flashcards WHERE deckId = :deckId AND dueAt <= :now")
    suspend fun countDue(deckId: String, now: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FlashcardEntity>)

    @Query("UPDATE flashcards SET intervalDays = :intervalDays, ease = :ease, repetitions = :repetitions, dueAt = :dueAt, lastGrade = :lastGrade WHERE id = :id")
    suspend fun updateReview(
        id: String,
        intervalDays: Double,
        ease: Double,
        repetitions: Int,
        dueAt: Long,
        lastGrade: String,
    )

    @Query("DELETE FROM flashcards WHERE deckId = :deckId")
    suspend fun deleteByDeck(deckId: String)

    @Query("DELETE FROM flashcards WHERE deckId IN (SELECT id FROM flashcard_decks WHERE documentId = :documentId)")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface ChatSessionDao {
        @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    suspend fun getAll(): List<ChatSessionEntity>

@Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE documentId = :documentId ORDER BY updatedAt DESC")
    fun observeByDocument(documentId: String): Flow<List<ChatSessionEntity>>

    @Query(
        "SELECT s.*, (SELECT content FROM chat_messages WHERE sessionId = s.id ORDER BY createdAt DESC LIMIT 1) AS lastMessagePreview " +
            "FROM chat_sessions s ORDER BY s.updatedAt DESC LIMIT :limit"
    )
    fun observeRecentSummaries(limit: Int): Flow<List<ChatSessionSummary>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ChatSessionEntity?>

    @Query("SELECT * FROM chat_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChatSessionEntity?

    @Query("SELECT * FROM chat_sessions WHERE documentId = :documentId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestByDocument(documentId: String): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ChatSessionEntity)

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, updatedAt: Long)

    @Query("UPDATE chat_sessions SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: String, updatedAt: Long)
    @Query("UPDATE chat_sessions SET toneInstruction = :toneInstruction, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTone(id: String, toneInstruction: String?, updatedAt: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM chat_sessions WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    fun observeBySession(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getBySession(sessionId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteBySession(sessionId: String)

    @Query("DELETE FROM chat_messages WHERE sessionId IN (SELECT id FROM chat_sessions WHERE documentId = :documentId)")
    suspend fun deleteByDocument(documentId: String)
}



