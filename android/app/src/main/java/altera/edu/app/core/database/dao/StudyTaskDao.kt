package altera.edu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import altera.edu.app.core.database.entity.StudyTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks ORDER BY CASE status WHEN 'TODO' THEN 0 WHEN 'IN_PROGRESS' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeAll(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StudyTaskEntity?

    @Query("SELECT * FROM study_tasks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<StudyTaskEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE study_tasks SET status = :status, updatedAt = :updatedAt, elapsedMs = :elapsedMs, runningSince = :runningSince WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long, elapsedMs: Long, runningSince: Long?)

    @Query("UPDATE study_tasks SET elapsedMs = :elapsedMs, runningSince = :runningSince, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTimer(id: String, elapsedMs: Long, runningSince: Long?, updatedAt: Long)
}
