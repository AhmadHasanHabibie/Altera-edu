package altera.edu.app.feature.dailylearning.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_materials",
    indices = [
        Index(value = ["materialDate", "subtestId"], unique = true),
        Index(value = ["subtestId"]),
        Index(value = ["materialDate"])
    ]
)
data class DailyMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subtestId: String,
    val title: String,
    val topic: String,
    val contentMarkdown: String,
    val summary: String,
    val learningObjectivesJson: String,
    val createdAtEpochMs: Long,
    val materialDate: String,
    val generationStatus: String,
    val modelUsed: String?,
    val estimatedReadingMinutes: Int
)

@Entity(
    tableName = "daily_additional_materials",
    indices = [
        Index(value = ["parentMaterialId"]),
        Index(value = ["subtestId"]),
        Index(value = ["approvalStatus"])
    ]
)
data class DailyAdditionalMaterialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val parentMaterialId: Long,
    val subtestId: String,
    val title: String,
    val contentMarkdown: String,
    val createdAtEpochMs: Long,
    val approvalStatus: String
)

@Entity(
    tableName = "daily_topic_history",
    indices = [
        Index(value = ["subtestId", "topic"], unique = true),
        Index(value = ["subtestId"]),
        Index(value = ["materialDate"])
    ]
)
data class DailyTopicHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val subtestId: String,
    val topic: String,
    val materialDate: String,
    val materialId: Long
)

@Entity(
    tableName = "daily_generation_state",
    indices = [
        Index(value = ["materialDate", "subtestId"], unique = true)
    ]
)
data class DailyGenerationStateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val materialDate: String,
    val subtestId: String,
    val generationStatus: String,
    val retryCount: Int,
    val lastError: String?,
    val updatedAtEpochMs: Long
)
