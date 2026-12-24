package altera.edu.app.data.repository

import android.net.Uri
import altera.edu.app.core.database.dao.ChatMessageDao
import altera.edu.app.core.database.dao.ChatSessionDao
import altera.edu.app.core.database.dao.DocumentContentDao
import altera.edu.app.core.database.dao.FlashcardDao
import altera.edu.app.core.database.dao.FlashcardDeckDao
import altera.edu.app.core.database.dao.QuestionDao
import altera.edu.app.core.database.dao.QuestionSetDao
import altera.edu.app.core.database.dao.DocumentDao
import altera.edu.app.core.database.dao.FolderDao
import altera.edu.app.core.database.dao.SubjectDao
import altera.edu.app.core.database.dao.SummaryDao
import altera.edu.app.core.database.entity.DocumentContentEntity
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.core.database.entity.FolderEntity
import altera.edu.app.core.database.entity.SubjectEntity
import altera.edu.app.data.importer.DocumentImportManager
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotesRepository @Inject constructor(
    private val subjectDao: SubjectDao,
    private val folderDao: FolderDao,
    private val documentDao: DocumentDao,
    private val documentContentDao: DocumentContentDao,
    private val summaryDao: SummaryDao,
    private val questionSetDao: QuestionSetDao,
    private val questionDao: QuestionDao,
    private val flashcardDeckDao: FlashcardDeckDao,
    private val flashcardDao: FlashcardDao,
    private val chatSessionDao: ChatSessionDao,
    private val chatMessageDao: ChatMessageDao,
    private val importManager: DocumentImportManager,
) {
    fun observeSubjects(): Flow<List<SubjectEntity>> = subjectDao.observeAll()
    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAll()
    fun observeDocuments(): Flow<List<DocumentEntity>> = documentDao.observeAll()
    fun observeDocument(id: String): Flow<DocumentEntity?> = documentDao.observeById(id)
    fun observeDocumentContents(id: String): Flow<List<DocumentContentEntity>> = documentContentDao.observeByDocument(id)
    fun searchDocuments(q: String): Flow<List<DocumentEntity>> = documentDao.search(q)
    fun observeDocumentCount(): Flow<Int> = documentDao.observeCount()

    suspend fun addSubject(name: String) {
        val n = name.trim(); if (n.isEmpty()) return
        subjectDao.upsert(SubjectEntity(id = UUID.randomUUID().toString(), name = n))
    }

    suspend fun addFolder(name: String, subjectId: String?) {
        val n = name.trim(); if (n.isEmpty()) return
        folderDao.upsert(FolderEntity(id = UUID.randomUUID().toString(), name = n, subjectId = subjectId))
    }

    suspend fun saveManualNote(id: String?, title: String, content: String, subjectId: String?, folderId: String?): String {
        val now = System.currentTimeMillis()
        val docId = id ?: UUID.randomUUID().toString()
        val existing = id?.let { documentDao.getById(it) }
        val safeTitle = title.trim().ifEmpty { "Catatan tanpa judul" }
        documentDao.upsert(
            DocumentEntity(
                id = docId,
                title = safeTitle,
                sourceType = "MANUAL",
                contentText = content,
                subjectId = subjectId,
                folderId = folderId,
                status = "READY",
                errorMessage = null,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
        )
        return docId
    }

    suspend fun importDocument(uri: Uri): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val docId = UUID.randomUUID().toString()
        documentDao.upsert(
            DocumentEntity(
                id = docId,
                title = "Mengimpor...",
                sourceType = "UNKNOWN",
                status = "EXTRACTING",
                createdAt = now,
                updatedAt = now,
            )
        )
        try {
            val result = importManager.importFromUri(uri)
            documentDao.upsert(
                DocumentEntity(
                    id = docId,
                    title = result.title,
                    sourceType = result.sourceType,
                    internalPath = result.internalPath,
                    mimeType = result.mimeType,
                    status = "READY",
                    contentText = result.contentText,
                    errorMessage = null,
                    pageCount = result.pageCount,
                    createdAt = now,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            saveChunks(docId, result.chunks)
            docId
        } catch (e: Exception) {
            documentDao.upsert(
                DocumentEntity(
                    id = docId,
                    title = "Gagal impor",
                    sourceType = "UNKNOWN",
                    status = "FAILED",
                    errorMessage = e.message ?: "Gagal memproses dokumen.",
                    createdAt = now,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            throw e
        }
    }

    suspend fun importCameraBitmap(bitmap: android.graphics.Bitmap): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val docId = UUID.randomUUID().toString()
        documentDao.upsert(DocumentEntity(id = docId, title = "Memproses foto...", sourceType = "IMAGE", status = "EXTRACTING", createdAt = now, updatedAt = now))
        try {
            val result = importManager.importFromBitmap(bitmap)
            documentDao.upsert(
                DocumentEntity(
                    id = docId,
                    title = result.title,
                    sourceType = result.sourceType,
                    internalPath = result.internalPath,
                    mimeType = result.mimeType,
                    status = "READY",
                    contentText = result.contentText,
                    errorMessage = null,
                    pageCount = result.pageCount,
                    createdAt = now,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            saveChunks(docId, result.chunks)
            docId
        } catch (e: Exception) {
            documentDao.upsert(DocumentEntity(id = docId, title = "Gagal OCR foto", sourceType = "IMAGE", status = "FAILED", errorMessage = e.message ?: "Gagal OCR.", createdAt = now, updatedAt = System.currentTimeMillis()))
            throw e
        }
    }

    suspend fun retryExtraction(id: String): Result<Unit> = runCatching {
        val doc = documentDao.getById(id) ?: error("Dokumen tidak ditemukan")
        val path = doc.internalPath ?: error("File sumber tidak tersedia")
        val file = File(path)
        if (!file.exists()) error("File sumber tidak ditemukan di penyimpanan internal")
        val uri = Uri.fromFile(file)
        val now = System.currentTimeMillis()
        documentDao.upsert(doc.copy(status = "EXTRACTING", errorMessage = null, updatedAt = now))
        val result = importManager.importFromUri(uri)
        documentDao.upsert(doc.copy(title = result.title, sourceType = result.sourceType, mimeType = result.mimeType ?: doc.mimeType, status = "READY", contentText = result.contentText, errorMessage = null, pageCount = result.pageCount, updatedAt = System.currentTimeMillis()))
        documentContentDao.deleteByDocument(id)
        saveChunks(id, result.chunks)
    }

    private suspend fun saveChunks(documentId: String, chunks: List<String>) {
        documentContentDao.deleteByDocument(documentId)
        val entities = chunks.mapIndexed { index, text ->
            DocumentContentEntity(
                id = UUID.randomUUID().toString(),
                documentId = documentId,
                chunkIndex = index,
                pageIndex = null,
                text = text,
            )
        }
        documentContentDao.insertAll(entities)
    }

    suspend fun deleteDocument(id: String) {
        val doc = documentDao.getById(id)
        doc?.internalPath?.let { path -> runCatching { File(path).takeIf { it.exists() && it.absolutePath.contains("/imports/") }?.delete() } }
        documentContentDao.deleteByDocument(id)
        summaryDao.deleteByDocument(id)
        questionDao.deleteByDocument(id)
        questionSetDao.deleteByDocument(id)
        flashcardDao.deleteByDocument(id)
        flashcardDeckDao.deleteByDocument(id)
        chatMessageDao.deleteByDocument(id)
        chatSessionDao.deleteByDocument(id)
        documentDao.deleteById(id)
    }

    suspend fun deleteSubject(subject: SubjectEntity) = subjectDao.delete(subject)
    suspend fun deleteFolder(folder: FolderEntity) = folderDao.delete(folder)
}


