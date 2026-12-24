package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "summaries",
    indices = [Index("documentId")]
)
data class SummaryEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val mode: String,
    val contentJson: String,
    val providerUsed: String? = null,
    val model: String? = null,
    val warnings: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
