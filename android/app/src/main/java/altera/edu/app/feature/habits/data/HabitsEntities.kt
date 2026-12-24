package altera.edu.app.feature.habits.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_packages",
    indices = [
        Index(value = ["category", "packageDate"], unique = true),
        Index(value = ["packageDate"]),
        Index(value = ["status"])
    ]
)
data class HabitPackageEntity(
    @PrimaryKey val packageId: String,
    val category: String,
    val packageDate: String,
    val status: String,
    val createdAtEpochMs: Long,
    val sourceMaterialIdsJson: String,
    val startedAtEpochMs: Long? = null,
    val deadlineAtEpochMs: Long? = null,
    val completedAtEpochMs: Long? = null,
    val finalScore: Int? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val unansweredCount: Int = 0,
    val durationSeconds: Long = 0L,
)

@Entity(
    tableName = "habit_questions",
    indices = [Index(value = ["packageId"])]
)
data class HabitQuestionEntity(
    @PrimaryKey val questionId: String,
    val packageId: String,
    val number: Int,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val optionE: String,
    val correctAnswer: String,
    val explanation: String,
    val difficulty: String,
)

@Entity(
    tableName = "habit_answers",
    primaryKeys = ["packageId", "questionId"],
    indices = [Index(value = ["packageId"]), Index(value = ["questionId"])]
)
data class HabitAnswerEntity(
    val packageId: String,
    val questionId: String,
    val selectedAnswer: String,
    val answeredAtEpochMs: Long,
)

@Entity(tableName = "habit_daily_completions")
data class HabitDailyCompletionEntity(
    @PrimaryKey val completionDate: String,
    val completedAtEpochMs: Long,
)

@Entity(tableName = "habit_streak_stats")
data class HabitStreakStatsEntity(
    @PrimaryKey val id: Int = 1,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDate: String? = null,
    val updatedAtEpochMs: Long = 0L,
)
