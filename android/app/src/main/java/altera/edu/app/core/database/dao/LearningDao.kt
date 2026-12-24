package altera.edu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import altera.edu.app.core.database.entity.DailyLearningPackageEntity
import altera.edu.app.core.database.entity.DailySubjectContentEntity
import altera.edu.app.core.database.entity.LearningHistoryEntity
import altera.edu.app.core.database.entity.LearningProgressEntity
import altera.edu.app.core.database.entity.LearningQuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LearningDao {
    @Query("SELECT * FROM daily_learning_packages WHERE packageDate = :date LIMIT 1")
    suspend fun getPackageByDate(date: String): DailyLearningPackageEntity?

    @Query("SELECT * FROM daily_learning_packages WHERE packageDate = :date LIMIT 1")
    fun observePackageByDate(date: String): Flow<DailyLearningPackageEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(pkg: DailyLearningPackageEntity)

    @Query("SELECT * FROM daily_subject_contents WHERE packageId = :packageId")
    fun observeContents(packageId: String): Flow<List<DailySubjectContentEntity>>

    @Query("SELECT * FROM daily_subject_contents WHERE packageId = :packageId AND subjectId = :subjectId LIMIT 1")
    suspend fun getContent(packageId: String, subjectId: String): DailySubjectContentEntity?

    @Query("SELECT * FROM daily_subject_contents WHERE packageId = :packageId AND subjectId = :subjectId LIMIT 1")
    fun observeContent(packageId: String, subjectId: String): Flow<DailySubjectContentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContents(items: List<DailySubjectContentEntity>)

    @Query("SELECT * FROM learning_questions WHERE contentId = :contentId ORDER BY number ASC")
    suspend fun getQuestions(contentId: String): List<LearningQuestionEntity>

    @Query("SELECT * FROM learning_questions WHERE contentId = :contentId ORDER BY number ASC")
    fun observeQuestions(contentId: String): Flow<List<LearningQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(items: List<LearningQuestionEntity>)

    @Query("SELECT * FROM learning_progress WHERE progressId = :progressId LIMIT 1")
    suspend fun getProgress(progressId: String): LearningProgressEntity?

    @Query("SELECT * FROM learning_progress WHERE progressId = :progressId LIMIT 1")
    fun observeProgress(progressId: String): Flow<LearningProgressEntity?>

    @Query("SELECT * FROM learning_progress WHERE packageDate = :packageDate")
    fun observeProgressByDate(packageDate: String): Flow<List<LearningProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LearningProgressEntity)

    @Query("SELECT * FROM learning_history ORDER BY completedAt DESC")
    fun observeHistory(): Flow<List<LearningHistoryEntity>>

    @Query("SELECT * FROM learning_history WHERE subjectId = :subjectId ORDER BY completedAt DESC")
    fun observeHistoryBySubject(subjectId: String): Flow<List<LearningHistoryEntity>>

    @Query("SELECT * FROM learning_history WHERE historyId = :id LIMIT 1")
    suspend fun getHistory(id: String): LearningHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: LearningHistoryEntity)

    @Query("DELETE FROM learning_questions WHERE packageDate = :packageDate")
    suspend fun deleteQuestionsByDate(packageDate: String)

    @Query("DELETE FROM daily_subject_contents WHERE packageId = :packageId")
    suspend fun deleteContentsByPackage(packageId: String)

    @Query("DELETE FROM daily_learning_packages WHERE packageDate = :packageDate")
    suspend fun deletePackageByDate(packageDate: String)

    @Query("SELECT packageDate FROM daily_learning_packages WHERE packageDate != :keepDate")
    suspend fun getOldPackageDates(keepDate: String): List<String>

    @Transaction
    suspend fun deletePackageData(packageDate: String) {
        val pkg = getPackageByDate(packageDate) ?: return
        deleteQuestionsByDate(packageDate)
        deleteContentsByPackage(pkg.packageId)
        deletePackageByDate(packageDate)
    }
}
