package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document_contents",
    indices = [Index("documentId")]
)
data class DocumentContentEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val chunkIndex: Int,
    val pageIndex: Int? = null,
    val text: String,
)
