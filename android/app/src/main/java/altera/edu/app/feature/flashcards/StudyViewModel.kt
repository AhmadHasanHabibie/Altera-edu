package altera.edu.app.feature.flashcards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.ChatSessionEntity
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.data.repository.FlashcardRepository
import altera.edu.app.data.repository.QuizRepository
import altera.edu.app.data.repository.TutorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudyUiState(
    val quizSets: List<QuestionSetEntity> = emptyList(),
    val decks: List<FlashcardDeckEntity> = emptyList(),
    val sessions: List<ChatSessionEntity> = emptyList(),
)

@HiltViewModel
class StudyViewModel @Inject constructor(
    private val quizRepo: QuizRepository,
    private val flashcardRepo: FlashcardRepository,
    private val tutorRepo: TutorRepository,
) : ViewModel() {
    val state: StateFlow<StudyUiState> = combine(
        quizRepo.observeAllSets(),
        flashcardRepo.observeAllDecks(),
        tutorRepo.observeSessions(),
    ) { sets, decks, sessions -> StudyUiState(sets, decks, sessions) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudyUiState())

    fun deleteQuiz(id: String) { viewModelScope.launch { quizRepo.delete(id) } }
    fun deleteDeck(id: String) { viewModelScope.launch { flashcardRepo.delete(id) } }
    fun deleteSession(id: String) { viewModelScope.launch { tutorRepo.deleteSession(id) } }
}
