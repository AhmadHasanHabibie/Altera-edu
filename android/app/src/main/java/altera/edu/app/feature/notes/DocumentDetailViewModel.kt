package altera.edu.app.feature.notes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.database.entity.SummaryEntity
import altera.edu.app.core.network.NetworkMonitor
import altera.edu.app.data.repository.FlashcardRepository
import altera.edu.app.data.repository.NotesRepository
import altera.edu.app.data.repository.QuizRepository
import altera.edu.app.data.repository.SummaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DocumentDetailState(
    val document: DocumentEntity? = null,
    val summaries: List<SummaryEntity> = emptyList(),
    val quizSets: List<QuestionSetEntity> = emptyList(),
    val decks: List<FlashcardDeckEntity> = emptyList(),
    val online: Boolean = false,
    val isBusy: Boolean = false,
    val message: String? = null,
)

private data class DetailContent(
    val document: DocumentEntity?,
    val summaries: List<SummaryEntity>,
    val quizSets: List<QuestionSetEntity>,
    val decks: List<FlashcardDeckEntity>,
)

@HiltViewModel
class DocumentDetailViewModel @Inject constructor(
    private val repo: NotesRepository,
    private val summaryRepo: SummaryRepository,
    private val quizRepo: QuizRepository,
    private val flashcardRepo: FlashcardRepository,
    networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val docId: String = savedStateHandle.get<String>("docId").orEmpty()
    private val busy = MutableStateFlow(false)
    private val msg = MutableStateFlow<String?>(null)
    private val _generatedSummaryId = MutableStateFlow<String?>(null)
    private val _generatedQuizId = MutableStateFlow<String?>(null)
    private val _generatedDeckId = MutableStateFlow<String?>(null)
    val generatedSummaryId: StateFlow<String?> = _generatedSummaryId.asStateFlow()
    val generatedQuizId: StateFlow<String?> = _generatedQuizId.asStateFlow()
    val generatedDeckId: StateFlow<String?> = _generatedDeckId.asStateFlow()

    private val content = combine(
        repo.observeDocument(docId),
        summaryRepo.observeSummaries(docId),
        quizRepo.observeSets(docId),
        flashcardRepo.observeDecks(docId),
    ) { document, summaries, quizSets, decks ->
        DetailContent(document, summaries, quizSets, decks)
    }

    val state: StateFlow<DocumentDetailState> = combine(
        content,
        busy,
        msg,
        networkMonitor.observe(),
    ) { data, isBusy, message, online ->
        DocumentDetailState(
            document = data.document,
            summaries = data.summaries,
            quizSets = data.quizSets,
            decks = data.decks,
            online = online,
            isBusy = isBusy,
            message = message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DocumentDetailState())

    fun retry() {
        viewModelScope.launch {
            busy.value = true; msg.value = null
            val r = repo.retryExtraction(docId)
            busy.value = false
            msg.value = r.fold(onSuccess = { "Ekstraksi selesai." }, onFailure = { it.message ?: "Gagal memproses ulang." })
        }
    }

    fun generateSummary(mode: String) = runGeneration(
        success = { "Ringkasan tersimpan." },
        action = { summaryRepo.generate(docId, mode) },
        onGenerated = { _generatedSummaryId.value = it },
    )

    fun generateQuiz(types: List<String>, count: Int, difficulty: String) = runGeneration(
        success = { "Set soal tersimpan." },
        action = { quizRepo.generate(docId, types, count, difficulty) },
        onGenerated = { _generatedQuizId.value = it },
    )

    fun generateFlashcards(maxCards: Int) = runGeneration(
        success = { "Deck flashcard tersimpan." },
        action = { flashcardRepo.generate(docId, maxCards) },
        onGenerated = { _generatedDeckId.value = it },
    )

    private fun runGeneration(
        success: () -> String,
        action: suspend () -> Result<String>,
        onGenerated: (String) -> Unit,
    ) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true; msg.value = null
            val result = action()
            busy.value = false
            result.fold(
                onSuccess = {
                    msg.value = success()
                    onGenerated(it)
                },
                onFailure = { msg.value = it.message ?: "Permintaan AI gagal. Coba lagi." },
            )
        }
    }

    fun consumeGeneratedSummary() { _generatedSummaryId.value = null }
    fun consumeGeneratedQuiz() { _generatedQuizId.value = null }
    fun consumeGeneratedDeck() { _generatedDeckId.value = null }

    fun deleteSummary(id: String) {
        viewModelScope.launch {
            summaryRepo.delete(id)
            msg.value = "Ringkasan dihapus."
        }
    }

    fun deleteQuizSet(id: String) {
        viewModelScope.launch {
            quizRepo.delete(id)
            msg.value = "Set soal dihapus."
        }
    }

    fun deleteDeck(id: String) {
        viewModelScope.launch {
            flashcardRepo.delete(id)
            msg.value = "Deck flashcard dihapus."
        }
    }
}
