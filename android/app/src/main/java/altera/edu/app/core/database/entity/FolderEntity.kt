package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "folders",
    indices = [Index("subjectId")]
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val subjectId: String? = null,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)
