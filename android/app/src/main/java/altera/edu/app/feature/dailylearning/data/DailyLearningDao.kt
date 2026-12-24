package altera.edu.app.feature.dailylearning.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyMaterialDao {
    @Query("SELECT * FROM daily_materials WHERE materialDate = :date ORDER BY id ASC")
    fun observeByDate(date: String): Flow<List<DailyMaterialEntity>>

    @Query("SELECT * FROM daily_materials WHERE materialDate = :date AND subtestId = :subtestId LIMIT 1")
    suspend fun getByDateAndSubtest(date: String, subtestId: String): DailyMaterialEntity?

    @Query("SELECT * FROM daily_materials WHERE materialDate = :date AND subtestId IN (:subtestIds) AND generationStatus = 'SIAP'")
    suspend fun getReadyByDateAndSubtests(date: String, subtestIds: List<String>): List<DailyMaterialEntity>

    @Query("SELECT * FROM daily_materials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DailyMaterialEntity?

    @Query("SELECT * FROM daily_materials WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<DailyMaterialEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DailyMaterialEntity): Long

    @Update
    suspend fun update(entity: DailyMaterialEntity)
}

@Dao
interface DailyAdditionalMaterialDao {
    @Query("SELECT * FROM daily_additional_materials WHERE parentMaterialId = :parentId AND approvalStatus = 'APPROVED' ORDER BY createdAtEpochMs DESC")
    fun observeApprovedByParent(parentId: Long): Flow<List<DailyAdditionalMaterialEntity>>

    @Query("SELECT * FROM daily_additional_materials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DailyAdditionalMaterialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DailyAdditionalMaterialEntity): Long

    @Update
    suspend fun update(entity: DailyAdditionalMaterialEntity)

    @Delete
    suspend fun delete(entity: DailyAdditionalMaterialEntity)
}

@Dao
interface DailyTopicHistoryDao {
    @Query("SELECT topic FROM daily_topic_history WHERE subtestId = :subtestId ORDER BY id DESC")
    suspend fun getTopicsForSubtest(subtestId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: DailyTopicHistoryEntity)

    @Query("DELETE FROM daily_topic_history WHERE materialId NOT IN (SELECT id FROM daily_materials)")
    suspend fun cleanupOrphans()
}

@Dao
interface DailyGenerationStateDao {
    @Query("SELECT * FROM daily_generation_state WHERE materialDate = :date AND subtestId = :subtestId LIMIT 1")
    suspend fun get(date: String, subtestId: String): DailyGenerationStateEntity?

    @Query("SELECT * FROM daily_generation_state WHERE materialDate = :date")
    suspend fun getForDate(date: String): List<DailyGenerationStateEntity>

    @Query("SELECT * FROM daily_generation_state WHERE materialDate = :date")
    fun observeForDate(date: String): Flow<List<DailyGenerationStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyGenerationStateEntity)
}
