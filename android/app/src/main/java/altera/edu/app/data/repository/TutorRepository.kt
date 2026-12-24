package altera.edu.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import altera.edu.app.core.database.AlteraDatabase
import altera.edu.app.core.database.dao.ChatMessageDao
import altera.edu.app.core.database.dao.ChatSessionDao
import altera.edu.app.core.database.entity.ChatMessageEntity
import altera.edu.app.core.database.entity.ChatSessionEntity
import altera.edu.app.core.database.entity.ChatSessionSummary
import altera.edu.app.core.network.ChatTurnDto
import altera.edu.app.core.network.ContentChunkDto
import altera.edu.app.core.network.SourceRefDto
import altera.edu.app.data.attachments.ImageAttachmentStore
import altera.edu.app.data.ai.AiSettingsStore
import altera.edu.app.data.ai.prompt.DeveloperIdentity
import altera.edu.app.data.ai.prompt.PromptBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

class TutorException(
    val code: String,
    message: String,
    val retryable: Boolean = false,
    val sessionId: String? = null,
) : Exception(message)

data class TutorSendOutcome(
    val sessionId: String,
    val sourceMode: String,
    val warnings: List<String>,
)

@Serializable
data class ChatAttachment(
    val localPath: String = "",
    val mimeType: String = "",
    val displayName: String = "",
    val kind: String = "image", // image | document
    val extractedTextPath: String? = null,
    val sizeBytes: Long = 0L,
)

@Serializable
data class ImagePartPayload(val localPath: String, val mimeType: String, val base64: String)
@Serializable
data class DocPartPayload(val displayName: String, val mimeType: String, val localPath: String, val extractedText: String, val pageCount: Int? = null)

@Singleton
class TutorRepository @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val db: AlteraDatabase,
    private val sessionDao: ChatSessionDao,
    private val messageDao: ChatMessageDao,
    private val contextLoader: DocumentContext,
    private val ai: AiGatewayRepository,
    private val imageStore: ImageAttachmentStore,
    private val settings: AiSettingsStore,
    private val json: Json,
) {
    fun observeSessions(): Flow<List<ChatSessionEntity>> = sessionDao.observeAll()
    fun observeRecentSessionSummaries(limit: Int): Flow<List<ChatSessionSummary>> = sessionDao.observeRecentSummaries(limit)
    fun observeSession(id: String): Flow<ChatSessionEntity?> = sessionDao.observeById(id)
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> = messageDao.observeBySession(sessionId)
    suspend fun getSession(id: String): ChatSessionEntity? = sessionDao.getById(id)
    suspend fun latestSessionForDocument(documentId: String): ChatSessionEntity? = sessionDao.getLatestByDocument(documentId)
    fun parseCitations(message: ChatMessageEntity): List<SourceRefDto> = runCatching { json.decodeFromString<List<SourceRefDto>>(message.citationsJson) }.getOrDefault(emptyList())
    fun parseAttachments(message: ChatMessageEntity): List<ChatAttachment> = runCatching { json.decodeFromString<List<ChatAttachment>>(message.attachmentsJson) }.getOrDefault(emptyList())

    suspend fun sendMessage(
        documentId: String?,
        sessionId: String?,
        text: String,
        images: List<ImagePartPayload> = emptyList(),
        docs: List<DocPartPayload> = emptyList(),
    ): Result<TutorSendOutcome> = sendInternal(documentId, sessionId, text, images, docs, systemContextOverride = null)

    suspend fun sendMessageWithSystemContext(
        documentId: String?,
        sessionId: String?,
        text: String,
        images: List<ImagePartPayload> = emptyList(),
        docs: List<DocPartPayload> = emptyList(),
        systemContext: String,
    ): Result<TutorSendOutcome> = sendInternal(documentId, sessionId, text, images, docs, systemContextOverride = systemContext)

    private suspend fun sendInternal(
        documentId: String?,
        sessionId: String?,
        text: String,
        images: List<ImagePartPayload>,
        docs: List<DocPartPayload>,
        systemContextOverride: String?,
    ): Result<TutorSendOutcome> {
        val message = text.trim()
        if (message.isEmpty() && images.isEmpty() && docs.isEmpty()) return Result.failure(TutorException("BAD_REQUEST", "Tulis pesan atau lampirkan file dulu."))
        if (message.length > 4000) return Result.failure(TutorException("BAD_REQUEST", "Pesan terlalu panjang (maks 4000 karakter)."))

        val now = System.currentTimeMillis()
        val existing = sessionId?.let { sessionDao.getById(it) }
        val sid = existing?.id ?: UUID.randomUUID().toString()
        val history = if (existing != null) {
            messageDao.getBySession(sid).takeLast(8).map { ChatTurnDto(role = it.role, content = it.content) }
        } else emptyList()

        val toneUpdate = resolveToneUpdate(message, existing?.toneInstruction)
        if (existing == null) {
            sessionDao.upsert(ChatSessionEntity(id = sid, documentId = documentId, title = (message.ifBlank { docs.firstOrNull()?.displayName ?: "Pertanyaan file" }).take(60), toneInstruction = toneUpdate.sessionTone, createdAt = now, updatedAt = now))
        } else if (toneUpdate.sessionToneChanged) {
            sessionDao.updateTone(sid, toneUpdate.sessionTone, now)
        }

        val attachmentMetas = images.map { ChatAttachment(localPath = it.localPath, mimeType = it.mimeType, displayName = it.localPath.substringAfterLast('/'), kind = "image") } +
            docs.map { ChatAttachment(localPath = it.localPath, mimeType = it.mimeType, displayName = it.displayName, kind = "document", extractedTextPath = it.localPath + ".txt", sizeBytes = it.extractedText.length.toLong()) }
        docs.forEach { d -> runCatching { java.io.File(d.localPath + ".txt").writeText(d.extractedText) } }
        messageDao.insert(ChatMessageEntity(id = UUID.randomUUID().toString(), sessionId = sid, role = "user", content = message, attachmentsJson = json.encodeToString(attachmentMetas), createdAt = now))

        if (DeveloperIdentity.isDeveloperIdentityQuestion(message)) {
            messageDao.insert(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = sid,
                    role = "assistant",
                    content = DeveloperIdentity.answer,
                    citationsJson = "[]",
                    sourceMode = "general_knowledge",
                    providerUsed = "altera_identity",
                    model = null,
                    createdAt = System.currentTimeMillis(),
                )
            )
            sessionDao.touch(sid, System.currentTimeMillis())
            return Result.success(
                TutorSendOutcome(
                    sessionId = sid,
                    sourceMode = "general_knowledge",
                    warnings = emptyList(),
                )
            )
        }

        val docData = documentId?.let { contextLoader.load(it, maxBatches = 1) }
        val baseChunks = docData?.plan?.batches?.firstOrNull()?.chunks.orEmpty()
        val docChunks = buildDocChunks(docs, message)
        val priorDocChunks = loadPriorDocChunks(sid, message)
        val chunks = (baseChunks + priorDocChunks + docChunks).distinctBy { it.chunkId + it.text.take(80) }.take(12)
        val warnings = docData?.let { contextLoader.truncationWarnings(it.plan) }?.toMutableList() ?: mutableListOf()
        if (documentId != null && baseChunks.isEmpty() && images.isEmpty() && docs.isEmpty()) warnings += "Materi dokumen ini belum punya teks yang bisa dipakai sebagai konteks."
        if (docs.any { it.extractedText.isBlank() }) warnings += "Sebagian file tidak punya teks yang bisa diekstrak. Coba kirim sebagai gambar bila perlu."

        val sessionTone = toneUpdate.sessionTone ?: existing?.toneInstruction
        val systemInstruction = PromptBuilder.buildSystem(
            context = altera.edu.app.data.ai.prompt.PromptContext(
                userMessage = message,
                hasDocumentContext = chunks.isNotEmpty() || !systemContextOverride.isNullOrBlank(),
                hasImage = images.isNotEmpty(),
                sessionTone = sessionTone,
                globalTone = settings.getGlobalToneInstruction(),
            ),
            additionalContext = systemContextOverride,
        )

        val result = ai.tutorChat(
            message = message.ifBlank { if (images.isNotEmpty()) "Tolong jelaskan gambar ini." else "Tolong jelaskan isi file ini." },
            history = history,
            chunks = chunks,
            images = images.map { ImagePart(it.mimeType, it.base64) },
            systemInstruction = systemInstruction,
        )
        val response = when (result) {
            is AiResult.Success -> result.data
            is AiResult.Failure -> { sessionDao.touch(sid, System.currentTimeMillis()); return Result.failure(TutorException(result.code, result.message, result.retryable, sessionId = sid)) }
        }
        if (response.reply.isBlank()) { sessionDao.touch(sid, System.currentTimeMillis()); return Result.failure(TutorException("AI_INVALID_OUTPUT", "AI tidak memberi jawaban. Coba lagi.", sessionId = sid)) }

        messageDao.insert(ChatMessageEntity(id = UUID.randomUUID().toString(), sessionId = sid, role = "assistant", content = response.reply, citationsJson = json.encodeToString(response.citations), sourceMode = response.sourceMode.ifBlank { null }, providerUsed = response.providerUsed.ifBlank { null }, model = response.model.ifBlank { null }, createdAt = System.currentTimeMillis()))
        sessionDao.touch(sid, System.currentTimeMillis())
        return Result.success(TutorSendOutcome(sessionId = sid, sourceMode = response.sourceMode, warnings = (response.warnings + warnings).filter { it.isNotBlank() }))
    }

    private data class ToneUpdate(val sessionTone: String?, val sessionToneChanged: Boolean)

    private fun resolveToneUpdate(message: String, currentSessionTone: String?): ToneUpdate {
        if (PromptBuilder.isResetTone(message)) {
            settings.clearGlobalToneInstruction()
            return ToneUpdate(sessionTone = null, sessionToneChanged = currentSessionTone != null)
        }
        val persistent = PromptBuilder.detectPersistentTone(message)
        if (persistent != null) {
            settings.setGlobalToneInstruction(persistent)
            return ToneUpdate(sessionTone = persistent, sessionToneChanged = persistent != currentSessionTone)
        }
        val session = PromptBuilder.detectSessionTone(message)
        if (session != null) return ToneUpdate(sessionTone = session, sessionToneChanged = session != currentSessionTone)
        return ToneUpdate(sessionTone = currentSessionTone, sessionToneChanged = false)
    }

    private fun buildDocChunks(docs: List<DocPartPayload>, question: String): List<ContentChunkDto> {
        val out = mutableListOf<ContentChunkDto>()
        docs.forEachIndexed { di, d ->
            val sections = splitText(d.extractedText, 1800)
            val ranked = rankSections(sections, question).take(4)
            ranked.forEachIndexed { si, sec -> out += ContentChunkDto(chunkId = "file-${di + 1}-p${si + 1}", page = si + 1, text = "[File: ${d.displayName}]\n$sec") }
        }
        return out
    }

    private suspend fun loadPriorDocChunks(sessionId: String, question: String): List<ContentChunkDto> {
        val msgs = try {
            messageDao.getBySession(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val metas = msgs.flatMap { parseAttachments(it) }.filter { it.kind == "document" }.takeLast(2)
        val out = mutableListOf<ContentChunkDto>()
        metas.forEachIndexed { di, m ->
            val txtPath = m.extractedTextPath ?: (m.localPath + ".txt")
            val txt = runCatching { java.io.File(txtPath).takeIf { it.exists() }?.readText().orEmpty() }.getOrDefault("")
            if (txt.isBlank()) return@forEachIndexed
            val sections = rankSections(splitText(txt, 1800), question).take(2)
            sections.forEachIndexed { si, sec -> out += ContentChunkDto(chunkId = "prior-${di + 1}-p${si + 1}", page = si + 1, text = "[File: ${m.displayName.ifBlank { "dokumen" }}]\n$sec") }
        }
        return out
    }

    private fun splitText(text: String, maxChars: Int): List<String> {
        val clean = text.trim()
        if (clean.isBlank()) return emptyList()
        val paras = clean.split(Regex("\n{2,}"))
        val out = mutableListOf<String>()
        var buf = StringBuilder()
        fun flush() { if (buf.isNotBlank()) { out += buf.toString().trim(); buf = StringBuilder() } }
        for (p in paras) {
            val t = p.trim(); if (t.isBlank()) continue
            if (buf.length + t.length + 2 > maxChars) { flush() }
            if (t.length > maxChars) { t.chunked(maxChars).forEach { out += it }; continue }
            if (buf.isNotEmpty()) buf.append("\n\n")
            buf.append(t)
        }
        flush()
        return out.ifEmpty { listOf(clean.take(maxChars)) }
    }

    private fun rankSections(sections: List<String>, question: String): List<String> {
        if (sections.isEmpty()) return emptyList()
        val q = question.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }.toSet()
        if (q.isEmpty()) return sections.take(4)
        return sections.map { s -> val l = s.lowercase(); val score = q.count { l.contains(it) }; s to score }.sortedByDescending { it.second }.map { it.first }
    }

    suspend fun deleteSession(id: String) {
        val messages = messageDao.getBySession(id)
        val paths = messages.flatMap { parseAttachments(it) }.flatMap { listOf(it.localPath, (it.extractedTextPath ?: (it.localPath + ".txt"))) }
        db.withTransaction { messageDao.deleteBySession(id); sessionDao.deleteById(id) }
        imageStore.deleteByPaths(paths)
        paths.forEach { p -> runCatching { java.io.File(p).takeIf { it.exists() && it.absolutePath.contains("imports") }?.delete() } }
    }

    suspend fun deleteAllSessions() {
        val sessions = sessionDao.getAll()
        sessions.forEach { deleteSession(it.id) }
    }
}
