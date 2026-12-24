package altera.edu.app.feature.tryout.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TryoutPackageDao {
    @Query("SELECT * FROM tryout_packages WHERE packageDate = :date ORDER BY subtestCode ASC")
    fun observeByDate(date: String): Flow<List<TryoutPackageEntity>>

    @Query("SELECT * FROM tryout_packages WHERE packageDate = :date")
    suspend fun getByDate(date: String): List<TryoutPackageEntity>

    @Query("SELECT * FROM tryout_packages WHERE subtestCode = :subtestCode AND packageDate = :date LIMIT 1")
    suspend fun getBySubtestAndDate(subtestCode: String, date: String): TryoutPackageEntity?

    @Query("SELECT * FROM tryout_packages WHERE packageId = :packageId LIMIT 1")
    suspend fun getById(packageId: String): TryoutPackageEntity?

    @Query("SELECT * FROM tryout_packages WHERE status = 'GENERATING'")
    suspend fun getGenerating(): List<TryoutPackageEntity>

    @Query("SELECT * FROM tryout_packages WHERE status = :status")
    suspend fun getByStatus(status: String): List<TryoutPackageEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TryoutPackageEntity)

    @Update
    suspend fun update(entity: TryoutPackageEntity)

    @Update
    suspend fun updateAll(items: List<TryoutPackageEntity>)
}

@Dao
interface TryoutQuestionDao {
    @Query("SELECT * FROM tryout_questions WHERE packageId = :packageId ORDER BY numberInSubtest ASC")
    suspend fun getByPackage(packageId: String): List<TryoutQuestionEntity>

    @Query("SELECT COUNT(*) FROM tryout_questions WHERE packageId = :packageId")
    suspend fun countByPackage(packageId: String): Int

    @Query("SELECT COUNT(*) FROM tryout_questions WHERE packageId = :packageId AND batchIndex = :batchIndex")
    suspend fun countByPackageAndBatch(packageId: String, batchIndex: Int): Int

    @Query("DELETE FROM tryout_questions WHERE packageId = :packageId AND batchIndex = :batchIndex")
    suspend fun deleteByPackageAndBatch(packageId: String, batchIndex: Int)

    @Query("DELETE FROM tryout_questions WHERE packageId = :packageId")
    suspend fun deleteByPackage(packageId: String)

    @Query(
        """
        SELECT q.* FROM tryout_questions q
        INNER JOIN tryout_packages p ON q.packageId = p.packageId
        WHERE p.packageDate = :date
        ORDER BY q.examOrder ASC
        """
    )
    suspend fun getForDate(date: String): List<TryoutQuestionEntity>

    @Query(
        """
        SELECT q.* FROM tryout_questions q
        INNER JOIN tryout_packages p ON q.packageId = p.packageId
        WHERE p.packageDate = :date
        ORDER BY q.examOrder ASC
        """
    )
    fun observeForDate(date: String): Flow<List<TryoutQuestionEntity>>

    @Query(
        """
        SELECT q.* FROM tryout_questions q
        INNER JOIN tryout_packages p ON q.packageId = p.packageId
        WHERE q.questionId = :questionId AND p.packageDate = :date
        LIMIT 1
        """
    )
    suspend fun getQuestionForDate(questionId: String, date: String): TryoutQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<TryoutQuestionEntity>)
}

@Dao
interface TryoutSessionDao {
    @Query("SELECT * FROM tryout_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getById(sessionId: String): TryoutSessionEntity?

    @Query("SELECT * FROM tryout_sessions WHERE sessionId = :sessionId LIMIT 1")
    fun observeById(sessionId: String): Flow<TryoutSessionEntity?>

    @Query("SELECT * FROM tryout_sessions WHERE sessionDate = :date LIMIT 1")
    suspend fun getByDate(date: String): TryoutSessionEntity?

    @Query("SELECT * FROM tryout_sessions WHERE sessionDate = :date LIMIT 1")
    fun observeByDate(date: String): Flow<TryoutSessionEntity?>

    @Query("SELECT * FROM tryout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMs ASC")
    suspend fun getInProgress(): List<TryoutSessionEntity>

    @Query("SELECT * FROM tryout_sessions WHERE status = 'IN_PROGRESS' ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeInProgress(): Flow<TryoutSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: TryoutSessionEntity)

    @Update
    suspend fun update(entity: TryoutSessionEntity)

    @Query("UPDATE tryout_sessions SET currentQuestionIndex = :index, updatedAtEpochMs = :updatedAt WHERE sessionId = :sessionId AND status = 'IN_PROGRESS'")
    suspend fun updateCurrentQuestionIndex(sessionId: String, index: Int, updatedAt: Long): Int
}

@Dao
interface TryoutAnswerDao {
    @Query("SELECT * FROM tryout_answers WHERE sessionId = :sessionId")
    suspend fun getBySession(sessionId: String): List<TryoutAnswerEntity>

    @Query("SELECT * FROM tryout_answers WHERE sessionId = :sessionId")
    fun observeBySession(sessionId: String): Flow<List<TryoutAnswerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(answer: TryoutAnswerEntity)

    @Query("DELETE FROM tryout_answers WHERE sessionId = :sessionId AND questionId = :questionId")
    suspend fun delete(sessionId: String, questionId: String)
}

@Dao
interface TryoutViolationDao {
    @Insert
    suspend fun insert(entity: TryoutViolationEntity): Long

    @Query("SELECT * FROM tryout_violations WHERE sessionId = :sessionId ORDER BY occurredAtEpochMs ASC")
    suspend fun getBySession(sessionId: String): List<TryoutViolationEntity>

    @Query("SELECT * FROM tryout_violations WHERE sessionId = :sessionId ORDER BY occurredAtEpochMs ASC")
    fun observeBySession(sessionId: String): Flow<List<TryoutViolationEntity>>

    @Query("SELECT COUNT(*) FROM tryout_violations WHERE sessionId = :sessionId")
    suspend fun countBySession(sessionId: String): Int
}
