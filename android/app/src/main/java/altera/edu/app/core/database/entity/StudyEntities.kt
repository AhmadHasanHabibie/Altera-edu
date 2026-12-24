package altera.edu.app.core.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "question_sets", indices = [Index("documentId")])
data class QuestionSetEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val difficulty: String,
    val configJson: String,
    val providerUsed: String? = null,
    val model: String? = null,
    val warnings: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "questions", indices = [Index("questionSetId")])
data class QuestionEntity(
    @PrimaryKey val id: String,
    val questionSetId: String,
    val type: String,
    val questionText: String,
    val optionsJson: String,
    val answer: String,
    val explanation: String,
    val sourceRefsJson: String,
    val orderIndex: Int,
)

@Entity(tableName = "flashcard_decks", indices = [Index("documentId")])
data class FlashcardDeckEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val title: String,
    val providerUsed: String? = null,
    val model: String? = null,
    val warnings: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "flashcards", indices = [Index("deckId")])
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val front: String,
    val back: String,
    val sourceRefsJson: String,
    val orderIndex: Int,
    val intervalDays: Double = 0.0,
    val ease: Double = 2.5,
    val repetitions: Int = 0,
    val dueAt: Long = 0L,
    val lastGrade: String? = null,
)

@Entity(tableName = "chat_sessions", indices = [Index("documentId")])
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val documentId: String? = null,
    val title: String,
    val toneInstruction: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ChatSessionSummary(
    @Embedded val session: ChatSessionEntity,
    val lastMessagePreview: String? = null,
)

@Entity(tableName = "chat_messages", indices = [Index("sessionId")])
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val citationsJson: String = "[]",
    val sourceMode: String? = null,
    val providerUsed: String? = null,
    val model: String? = null,
    val attachmentsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
)
