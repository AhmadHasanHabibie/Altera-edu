package altera.edu.app.feature.tutor

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.dao.DocumentDao
import altera.edu.app.core.database.entity.ChatMessageEntity
import altera.edu.app.core.database.entity.ChatSessionSummary
import altera.edu.app.core.network.NetworkMonitor
import altera.edu.app.data.attachments.ImageAttachmentStore
import altera.edu.app.data.files.FileImportProcessor
import altera.edu.app.data.files.ImportedFileMeta
import altera.edu.app.data.repository.DocPartPayload
import altera.edu.app.data.repository.ImagePartPayload
import altera.edu.app.data.repository.TutorException
import altera.edu.app.data.repository.TutorRepository
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class PendingImage(
    val uri: Uri,
    val localPreviewPath: String,
    val mimeType: String,
    val base64: String,
)

data class PendingDoc(
    val uri: Uri,
    val meta: ImportedFileMeta,
)

data class TutorUiState(
    val loading: Boolean = true,
    val sessionId: String? = null,
    val title: String = "Tutor AI",
    val documentTitle: String? = null,
    val messages: List<ChatMessageEntity> = emptyList(),
    val citationPages: Map<String, List<Int>> = emptyMap(),
    val input: String = "",
    val sending: Boolean = false,
    val online: Boolean = true,
    val message: String? = null,
    val pendingImages: List<PendingImage> = emptyList(),
    val pendingDocs: List<PendingDoc> = emptyList(),
    val sessions: List<ChatSessionSummary> = emptyList(),
    val sessionsHasMore: Boolean = false,
)

@HiltViewModel
class TutorViewModel @Inject constructor(
    private val repo: TutorRepository,
    private val documentDao: DocumentDao,
    private val imageStore: ImageAttachmentStore,
    private val fileImportProcessor: FileImportProcessor,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val docId: String? = savedStateHandle.get<String>("docId")?.takeIf { it.isNotBlank() }
    private val initialSessionId: String? = savedStateHandle.get<String>("sessionId")?.takeIf { it.isNotBlank() }
    private val learningSubtestId: String? = savedStateHandle.get<String>("subtestId")?.takeIf { it.isNotBlank() }
    private val learningSubtestName: String? = learningSubtestId?.let { DailySubtestId.fromCode(it).title }
    private val learningTitle: String? = savedStateHandle.get<String>("title")?.takeIf { it.isNotBlank() }
    private val learningContext: String? = savedStateHandle.get<String>("context")?.takeIf { it.isNotBlank() }
    private val _state = MutableStateFlow(TutorUiState())
    val state: StateFlow<TutorUiState> = _state.asStateFlow()
    private var messagesJob: Job? = null
    private var sessionsJob: Job? = null
    private var sendJob: Job? = null
    private var sessionGeneration: Int = 0
    private var sessionPageSize: Int = 20

    init {
        viewModelScope.launch { networkMonitor.observe().collect { online -> _state.update { it.copy(online = online) } } }
        observeSessions()
        viewModelScope.launch {
            val docTitle = docId?.let { documentDao.getById(it)?.title }
            val effectiveTitle = learningTitle ?: docTitle
            _state.update { it.copy(documentTitle = effectiveTitle) }
            val sessionId = initialSessionId ?: docId?.let { repo.latestSessionForDocument(it)?.id }
            if (sessionId != null) {
                val session = repo.getSession(sessionId)
                if (session == null) { _state.update { it.copy(loading = false, message = "Sesi tutor tidak ditemukan.") }; return@launch }
                _state.update { it.copy(sessionId = sessionId, title = session.title, loading = false) }
                bindMessages(sessionId)
            } else {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    private fun observeSessions() {
        sessionsJob?.cancel()
        sessionsJob = viewModelScope.launch {
            repo.observeRecentSessionSummaries(sessionPageSize).collect { sessions ->
                _state.update { it.copy(sessions = sessions, sessionsHasMore = sessions.size >= sessionPageSize) }
            }
        }
    }

    fun loadMoreSessions() {
        if (!_state.value.sessionsHasMore) return
        sessionPageSize += 20
        observeSessions()
    }

    private fun bindMessages(sessionId: String) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repo.observeMessages(sessionId).collect { messages ->
                val pages = messages.filter { it.role == "assistant" }.associate { message -> message.id to repo.parseCitations(message).mapNotNull { it.page }.distinct() }
                _state.update { it.copy(messages = messages, citationPages = pages, loading = false) }
            }
        }
    }

    fun openSession(id: String) {
        if (id.isBlank()) return
        sessionGeneration++
        sendJob?.cancel()
        messagesJob?.cancel()
        clearPendingAttachments()
        _state.update {
            it.copy(
                sessionId = id,
                loading = true,
                messages = emptyList(),
                citationPages = emptyMap(),
                input = "",
                sending = false,
                message = null,
                pendingImages = emptyList(),
                pendingDocs = emptyList(),
            )
        }
        viewModelScope.launch {
            val session = repo.getSession(id)
            if (session == null) {
                _state.update { it.copy(loading = false, sessionId = null, title = "Tutor AI", message = "Sesi tutor tidak ditemukan.") }
                return@launch
            }
            _state.update { it.copy(sessionId = session.id, title = session.title) }
            bindMessages(session.id)
        }
    }

    fun deleteSession(id: String) {
        if (id.isBlank()) return
        viewModelScope.launch {
            repo.deleteSession(id)
            if (_state.value.sessionId == id) {
                startNewSession()
                _state.update { it.copy(message = "Sesi percakapan dihapus.") }
            }
        }
    }

    private fun clearPendingAttachments() {
        val snapshot = _state.value
        imageStore.deleteByPaths(snapshot.pendingImages.map { it.localPreviewPath })
        snapshot.pendingDocs.forEach { fileImportProcessor.delete(it.meta.localPath) }
    }

    fun updateInput(text: String) { _state.update { it.copy(input = text) } }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = mutableListOf<PendingImage>()
            for (uri in uris.take(4)) {
                val prepared = withContext(Dispatchers.IO) { imageStore.prepare(uri) }
                prepared.onSuccess { p -> added += PendingImage(uri = uri, localPreviewPath = p.localPath, mimeType = p.mimeType, base64 = p.base64) }
                    .onFailure { e -> _state.update { it.copy(message = e.message ?: "Gambar tidak bisa dipakai.") } }
            }
            if (added.isNotEmpty()) _state.update { it.copy(pendingImages = (it.pendingImages + added).take(4)) }
        }
    }

    fun addFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = mutableListOf<PendingDoc>()
            for (uri in uris.take(3)) {
                val res = withContext(Dispatchers.IO) { fileImportProcessor.process(uri) }
                res.onSuccess { meta ->
                    if (meta.isImage && meta.imageBase64 != null) {
                        // treat as image attachment for vision path
                        _state.update { s -> s.copy(pendingImages = (s.pendingImages + PendingImage(uri = uri, localPreviewPath = meta.localPath, mimeType = meta.mimeType, base64 = meta.imageBase64)).take(4)) }
                    } else {
                        added += PendingDoc(uri = uri, meta = meta)
                        if (!meta.warning.isNullOrBlank()) _state.update { it.copy(message = meta.warning) }
                    }
                }.onFailure { e -> _state.update { it.copy(message = e.message ?: "File tidak bisa dipakai.") } }
            }
            if (added.isNotEmpty()) _state.update { it.copy(pendingDocs = (it.pendingDocs + added).take(3)) }
        }
    }

    fun removePendingImage(path: String) {
        _state.update { it.copy(pendingImages = it.pendingImages.filterNot { p -> p.localPreviewPath == path }) }
        imageStore.deleteByPaths(listOf(path))
    }

    fun removePendingDoc(path: String) {
        _state.update { it.copy(pendingDocs = it.pendingDocs.filterNot { d -> d.meta.localPath == path }) }
        fileImportProcessor.delete(path)
        runCatching { java.io.File(path + ".txt").delete() }
    }

    fun startNewSession() {
        sessionGeneration++
        sendJob?.cancel()
        messagesJob?.cancel()
        clearPendingAttachments()
        _state.update { it.copy(sessionId = null, title = "Tutor AI", loading = false, messages = emptyList(), citationPages = emptyMap(), input = "", sending = false, message = null, pendingImages = emptyList(), pendingDocs = emptyList()) }
    }

    fun send() {
        val snapshot = _state.value
        val text = snapshot.input.trim()
        val imgs = snapshot.pendingImages
        val docs = snapshot.pendingDocs
        if ((text.isEmpty() && imgs.isEmpty() && docs.isEmpty()) || snapshot.sending) return
        val generation = sessionGeneration
        val activeSessionId = snapshot.sessionId
        _state.update { it.copy(sending = true, input = "", message = null) }
        sendJob = viewModelScope.launch {
            try {
                val payloads = imgs.map { ImagePartPayload(localPath = it.localPreviewPath, mimeType = it.mimeType, base64 = it.base64) }
                val docPayloads = docs.map { DocPartPayload(displayName = it.meta.displayName, mimeType = it.meta.mimeType, localPath = it.meta.localPath, extractedText = it.meta.extractedText.orEmpty(), pageCount = it.meta.pageCount) }
                val result = if (!learningSubtestId.isNullOrBlank()) {
                    val contextBlock = learningContext?.takeIf { it.isNotBlank() } ?: buildString {
                        append("Konteks aplikasi ALTERA (Learning Harian UTBK).\n")
                        append("currentScreen: LEARNING\n")
                        append("currentSubtestId: ").append(learningSubtestId).append('\n')
                        append("currentSubtestName: ").append(learningSubtestName ?: learningSubtestId).append('\n')
                        if (!learningTitle.isNullOrBlank()) append("currentMaterialTitle: ").append(learningTitle).append('\n')
                        append("\nInstruksi: Bantu pengguna memahami materi subtes ini secara mendalam. Prioritaskan konteks materi aktif. Jawab pertanyaan langsung dan jelas dalam Bahasa Indonesia.")
                    }
                    repo.sendMessageWithSystemContext(
                        documentId = null,
                        sessionId = activeSessionId,
                        text = text,
                        images = payloads,
                        docs = docPayloads,
                        systemContext = contextBlock
                    )
                } else {
                    repo.sendMessage(docId, activeSessionId, text, payloads, docPayloads)
                }
                if (generation != sessionGeneration) return@launch
                result.fold(
                    onSuccess = { outcome ->
                        if (_state.value.sessionId != outcome.sessionId) { _state.update { it.copy(sessionId = outcome.sessionId) }; bindMessages(outcome.sessionId) }
                        _state.update { it.copy(pendingImages = emptyList(), pendingDocs = emptyList()) }
                        if (outcome.warnings.isNotEmpty()) _state.update { it.copy(message = outcome.warnings.joinToString(" ")) }
                    },
                    onFailure = { error ->
                        val failedSessionId = (error as? TutorException)?.sessionId
                        if (failedSessionId != null && _state.value.sessionId != failedSessionId) {
                            val session = repo.getSession(failedSessionId)
                            _state.update { it.copy(sessionId = failedSessionId, title = session?.title ?: it.title) }
                            bindMessages(failedSessionId)
                        }
                        _state.update { it.copy(input = text, message = error.message ?: "Gagal mengirim pesan. Coba lagi.") }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(input = text, message = "Gagal mengirim pesan. Coba lagi.") }
                }
            } finally {
                if (generation == sessionGeneration) {
                    _state.update { it.copy(sending = false) }
                }
            }
        }
    }
}
