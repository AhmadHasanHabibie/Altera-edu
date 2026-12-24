package altera.edu.app.feature.habits.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitPackageDao {
    @Query("SELECT * FROM habit_packages WHERE packageDate = :date ORDER BY category ASC")
    fun observeByDate(date: String): Flow<List<HabitPackageEntity>>

    @Query("SELECT * FROM habit_packages WHERE packageId = :packageId LIMIT 1")
    suspend fun getById(packageId: String): HabitPackageEntity?

    @Query("SELECT * FROM habit_packages WHERE packageId = :packageId LIMIT 1")
    fun observeById(packageId: String): Flow<HabitPackageEntity?>

    @Query("SELECT * FROM habit_packages WHERE category = :category AND packageDate = :date LIMIT 1")
    suspend fun getByCategoryAndDate(category: String, date: String): HabitPackageEntity?

    @Query("SELECT * FROM habit_packages WHERE status = 'IN_PROGRESS' AND deadlineAtEpochMs IS NOT NULL AND deadlineAtEpochMs <= :nowMs")
    suspend fun getExpiredInProgress(nowMs: Long): List<HabitPackageEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: HabitPackageEntity)

    @Query("UPDATE habit_packages SET status = 'IN_PROGRESS', startedAtEpochMs = :startedAt, deadlineAtEpochMs = :deadlineAt WHERE packageId = :packageId AND status = 'READY'")
    suspend fun markInProgress(packageId: String, startedAt: Long, deadlineAt: Long): Int

    @Query("UPDATE habit_packages SET status = 'COMPLETED', finalScore = :score, correctCount = :correct, wrongCount = :wrong, unansweredCount = :unanswered, completedAtEpochMs = :completedAt, durationSeconds = :durationSeconds WHERE packageId = :packageId AND status = 'IN_PROGRESS'")
    suspend fun markCompleted(
        packageId: String,
        score: Int,
        correct: Int,
        wrong: Int,
        unanswered: Int,
        completedAt: Long,
        durationSeconds: Long,
    ): Int

    @Query("SELECT COUNT(*) FROM habit_packages WHERE packageDate = :date AND status = 'COMPLETED'")
    suspend fun countCompletedByDate(date: String): Int

    @Query("SELECT * FROM habit_packages WHERE status = 'COMPLETED' ORDER BY completedAtEpochMs DESC")
    fun observeCompleted(): Flow<List<HabitPackageEntity>>
}

@Dao
interface HabitQuestionDao {
    @Query("SELECT * FROM habit_questions WHERE packageId = :packageId ORDER BY number ASC")
    suspend fun getByPackage(packageId: String): List<HabitQuestionEntity>

    @Query("SELECT * FROM habit_questions WHERE packageId = :packageId ORDER BY number ASC")
    fun observeByPackage(packageId: String): Flow<List<HabitQuestionEntity>>

    @Query("SELECT * FROM habit_questions WHERE questionId = :questionId LIMIT 1")
    suspend fun getById(questionId: String): HabitQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<HabitQuestionEntity>)
}

@Dao
interface HabitAnswerDao {
    @Query("SELECT * FROM habit_answers WHERE packageId = :packageId")
    suspend fun getByPackage(packageId: String): List<HabitAnswerEntity>

    @Query("SELECT * FROM habit_answers WHERE packageId = :packageId")
    fun observeByPackage(packageId: String): Flow<List<HabitAnswerEntity>>

    @Query("SELECT * FROM habit_answers WHERE packageId = :packageId AND questionId = :questionId LIMIT 1")
    suspend fun get(packageId: String, questionId: String): HabitAnswerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(answer: HabitAnswerEntity)
}

@Dao
interface HabitDailyCompletionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: HabitDailyCompletionEntity): Long

    @Query("SELECT completionDate FROM habit_daily_completions")
    suspend fun getAllDates(): List<String>
}

@Dao
interface HabitStreakDao {
    @Query("SELECT * FROM habit_streak_stats WHERE id = 1 LIMIT 1")
    suspend fun get(): HabitStreakStatsEntity?

    @Query("SELECT * FROM habit_streak_stats WHERE id = 1 LIMIT 1")
    fun observe(): Flow<HabitStreakStatsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: HabitStreakStatsEntity)
}
