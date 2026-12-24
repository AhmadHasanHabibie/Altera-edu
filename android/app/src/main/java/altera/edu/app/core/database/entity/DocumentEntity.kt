package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "documents",
    indices = [Index("folderId"), Index("subjectId")]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val folderId: String? = null,
    val subjectId: String? = null,
    val title: String,
    val sourceType: String, // PDF, DOCX, IMAGE, MANUAL
    val internalPath: String? = null,
    val mimeType: String? = null,
    val status: String = "READY", // IMPORTED, EXTRACTING, READY, FAILED
    val contentText: String? = null, // teks gabungan / catatan manual
    val errorMessage: String? = null,
    val pageCount: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
