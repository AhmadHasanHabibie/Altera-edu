package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "daily_learning_packages")
data class DailyLearningPackageEntity(
    @PrimaryKey val packageId: String,
    val packageDate: String, // yyyy-MM-dd Asia/Jakarta
    val generatedAt: Long = System.currentTimeMillis(),
    val modelId: String? = null,
    val promptVersion: String = "v1",
    val status: String = "SELESAI",
)

@Entity(
    tableName = "daily_subject_contents",
    indices = [Index("packageId"), Index("subjectId"), Index(value = ["packageId", "subjectId"], unique = true)]
)
data class DailySubjectContentEntity(
    @PrimaryKey val contentId: String,
    val packageId: String,
    val subjectId: String,
    val subjectName: String,
    val fundamentalJson: String,
    val accelerationJson: String,
    val generationStatus: String = "SELESAI",
    val generatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "learning_questions",
    indices = [Index("contentId"), Index("subjectId"), Index("packageDate")]
)
data class LearningQuestionEntity(
    @PrimaryKey val questionId: String,
    val contentId: String,
    val subjectId: String,
    val packageDate: String,
    val number: Int,
    val text: String,
    val optionsJson: String,
    val correctIndex: Int,
    val explanation: String,
    val difficulty: String = "sedang",
)

@Entity(
    tableName = "learning_progress",
    indices = [Index("subjectId"), Index("packageDate")]
)
data class LearningProgressEntity(
    @PrimaryKey val progressId: String, // subjectId_packageDate
    val subjectId: String,
    val packageDate: String,
    val selectedMode: String? = null,
    val materialReadFundamental: Boolean = false,
    val materialReadAcceleration: Boolean = false,
    val answersJson: String = "{}", // questionId -> selectedIndex
    val startedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "learning_history",
    indices = [Index("subjectId"), Index("packageDate"), Index("completedAt")]
)
data class LearningHistoryEntity(
    @PrimaryKey val historyId: String,
    val subjectId: String,
    val subjectName: String,
    val packageDate: String,
    val selectedMode: String,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val score: Int,
    val durationSeconds: Long,
    val completedAt: Long = System.currentTimeMillis(),
    val answersJson: String = "[]",
)
