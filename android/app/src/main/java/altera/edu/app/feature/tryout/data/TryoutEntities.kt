package altera.edu.app.feature.tryout.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tryout_packages",
    indices = [
        Index(value = ["subtestCode", "packageDate"], unique = true),
        Index(value = ["packageDate"]),
        Index(value = ["status"]),
    ],
)
data class TryoutPackageEntity(
    @PrimaryKey val packageId: String,
    val subtestCode: String,
    val packageDate: String,
    val status: String,
    val targetQuestionCount: Int,
    val generatedQuestionCount: Int = 0,
    val batchSize: Int,
    val batchCount: Int,
    val sourceMaterialIdsJson: String = "[]",
    val lastError: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
)

@Entity(
    tableName = "tryout_questions",
    indices = [
        Index(value = ["packageId"]),
        Index(value = ["packageId", "numberInSubtest"], unique = true),
        Index(value = ["packageId", "examOrder"], unique = true),
        Index(value = ["subtestCode"]),
    ],
)
data class TryoutQuestionEntity(
    @PrimaryKey val questionId: String,
    val packageId: String,
    val subtestCode: String,
    val batchIndex: Int,
    val numberInSubtest: Int,
    val examOrder: Int,
    val questionType: String,
    val stimulus: String,
    val questionText: String,
    val optionsJson: String,
    val statementsJson: String,
    val correctAnswersJson: String,
    val explanation: String,
    val difficultyLabel: String,
    val difficultyB: Double,
    val discriminationA: Double,
    @ColumnInfo(defaultValue = "SIMULATED_PROVISIONAL")
    val parameterSource: String = "SIMULATED_PROVISIONAL",
    val sourceMaterialIdsJson: String,
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "tryout_sessions",
    indices = [
        Index(value = ["sessionDate"], unique = true),
        Index(value = ["status"]),
    ],
)
data class TryoutSessionEntity(
    @PrimaryKey val sessionId: String,
    val sessionDate: String,
    val status: String,
    val startedAtEpochMs: Long,
    val deadlineAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
    val durationSeconds: Long = 0L,
    val currentQuestionIndex: Int = 0,
    val violationCount: Int = 0,
    val completionReason: String? = null,
    val resultJson: String? = null,
    val totalEstimatedScore: Int? = null,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "tryout_answers",
    primaryKeys = ["sessionId", "questionId"],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["questionId"]),
    ],
)
data class TryoutAnswerEntity(
    val sessionId: String,
    val questionId: String,
    val selectedAnswer: String,
    val answeredAtEpochMs: Long,
)

@Entity(
    tableName = "tryout_violations",
    indices = [Index(value = ["sessionId"])],
)
data class TryoutViolationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val violationType: String,
    val detail: String,
    val occurredAtEpochMs: Long,
)
