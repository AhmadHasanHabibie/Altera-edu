package altera.edu.app.feature.flashcards

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.FlashcardEntity
import altera.edu.app.core.network.SourceRefDto
import altera.edu.app.data.repository.FlashcardRepository
import altera.edu.app.data.study.SrsGrade
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class FlashcardUiState(
    val loading: Boolean = true,
    val deck: FlashcardDeckInfo? = null,
    val queue: List<FlashcardEntity> = emptyList(),
    val index: Int = 0,
    val revealed: Boolean = false,
    val started: Boolean = false,
    val finished: Boolean = false,
    val reviewed: Int = 0,
    val againCount: Int = 0,
    val goodCount: Int = 0,
    val easyCount: Int = 0,
    val error: String? = null,
) {
    val current: FlashcardEntity? get() = queue.getOrNull(index)
}

data class FlashcardDeckInfo(
    val deck: FlashcardDeckEntity,
    val total: Int,
    val due: Int,
)

@HiltViewModel
class FlashcardViewModel @Inject constructor(
    private val repo: FlashcardRepository,
    private val json: Json,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val deckId: String = savedStateHandle.get<String>("deckId").orEmpty()
    private val _state = MutableStateFlow(FlashcardUiState())
    val state: StateFlow<FlashcardUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val deck = repo.getDeck(deckId)
            if (deck == null) {
                _state.update { it.copy(loading = false, error = "Deck flashcard tidak ditemukan.") }
                return@launch
            }
            val total = repo.countCards(deckId)
            val due = repo.countDue(deckId)
            if (total == 0) {
                _state.update { it.copy(loading = false, error = "Deck ini belum punya kartu.") }
                return@launch
            }
            _state.update {
                it.copy(loading = false, deck = FlashcardDeckInfo(deck, total, due))
            }
        }
    }

    fun start(reviewAll: Boolean = false) {
        viewModelScope.launch {
            val dueCards = repo.getDueCards(deckId)
            val cards = if (reviewAll || dueCards.isEmpty()) repo.getCards(deckId) else dueCards
            if (cards.isEmpty()) {
                _state.update { it.copy(error = "Tidak ada kartu untuk direview.") }
                return@launch
            }
            _state.update {
                it.copy(
                    queue = cards,
                    index = 0,
                    revealed = false,
                    started = true,
                    finished = false,
                    reviewed = 0,
                    againCount = 0,
                    goodCount = 0,
                    easyCount = 0,
                    error = null,
                )
            }
        }
    }

    fun reveal() {
        _state.update { it.copy(revealed = true) }
    }

    fun grade(grade: SrsGrade) {
        val s = _state.value
        val card = s.current ?: return
        if (!s.revealed) return
        viewModelScope.launch {
            repo.review(card.id, grade)
            val nextIndex = s.index + 1
            val finished = nextIndex >= s.queue.size
            _state.update {
                it.copy(
                    index = if (finished) it.index else nextIndex,
                    revealed = false,
                    finished = finished,
                    reviewed = it.reviewed + 1,
                    againCount = it.againCount + if (grade == SrsGrade.AGAIN) 1 else 0,
                    goodCount = it.goodCount + if (grade == SrsGrade.GOOD) 1 else 0,
                    easyCount = it.easyCount + if (grade == SrsGrade.EASY) 1 else 0,
                )
            }
        }
    }

    fun sourcePages(card: FlashcardEntity): List<Int> =
        runCatching { json.decodeFromString<List<SourceRefDto>>(card.sourceRefsJson) }
            .getOrDefault(emptyList())
            .mapNotNull { it.page }
            .distinct()
}

