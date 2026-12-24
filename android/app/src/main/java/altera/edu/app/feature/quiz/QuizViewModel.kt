package altera.edu.app.feature.quiz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.QuestionEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.network.SourceRefDto
import altera.edu.app.data.repository.QuizRepository
import altera.edu.app.data.study.QuizAnswerChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class QuizUiState(
    val loading: Boolean = true,
    val set: QuestionSetEntity? = null,
    val questions: List<QuestionEntity> = emptyList(),
    val options: List<List<String>> = emptyList(),
    val index: Int = 0,
    val selectedIndex: Int? = null,
    val selfText: String = "",
    val revealed: Boolean = false,
    val graded: Boolean = false,
    val correct: Boolean? = null,
    val correctIndex: Int? = null,
    val score: Int = 0,
    val finished: Boolean = false,
    val error: String? = null,
) {
    val current: QuestionEntity? get() = questions.getOrNull(index)
    val total: Int get() = questions.size
    val selfGraded: Boolean get() = current?.let { QuizAnswerChecker.isSelfGraded(it.type) } == true
}

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val repo: QuizRepository,
    private val json: Json,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val setId: String = savedStateHandle.get<String>("setId").orEmpty()
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val set = repo.getSet(setId)
            if (set == null) {
                _state.update { it.copy(loading = false, error = "Set soal tidak ditemukan.") }
                return@launch
            }
            val questions = repo.getQuestions(setId)
            if (questions.isEmpty()) {
                _state.update { it.copy(loading = false, set = set, error = "Set soal kosong.") }
                return@launch
            }
            val options = questions.map { QuizAnswerChecker.optionsFor(it.type, repo.parseOptions(it)) }
            _state.update {
                it.copy(loading = false, set = set, questions = questions, options = options)
            }
        }
    }

    fun selectOption(index: Int) {
        val s = _state.value
        if (s.revealed || s.graded) return
        val opts = s.options.getOrNull(s.index).orEmpty()
        if (index !in opts.indices) return
        _state.update { it.copy(selectedIndex = index) }
    }

    fun updateSelfText(text: String) {
        if (_state.value.revealed) return
        _state.update { it.copy(selfText = text) }
    }

    fun check() {
        val s = _state.value
        val question = s.current ?: return
        if (s.revealed) return
        if (QuizAnswerChecker.isSelfGraded(question.type)) {
            _state.update { it.copy(revealed = true) }
            return
        }
        if (s.selectedIndex == null) {
            _state.update { it.copy(error = "Pilih jawaban dulu.") }
            return
        }
        val options = s.options[s.index]
        val isCorrect = QuizAnswerChecker.autoCheck(question.type, question.answer, options, s.selectedIndex) == true
        _state.update {
            it.copy(
                revealed = true,
                graded = true,
                correct = isCorrect,
                correctIndex = QuizAnswerChecker.correctOptionIndex(question.answer, options),
                score = it.score + if (isCorrect) 1 else 0,
                error = null,
            )
        }
    }

    fun gradeSelf(correct: Boolean) {
        val s = _state.value
        if (!s.revealed || s.graded) return
        _state.update {
            it.copy(
                graded = true,
                correct = correct,
                score = it.score + if (correct) 1 else 0,
            )
        }
    }

    fun next() {
        val s = _state.value
        if (!s.graded) return
        if (s.index + 1 >= s.questions.size) {
            _state.update { it.copy(finished = true) }
        } else {
            _state.update {
                it.copy(
                    index = it.index + 1,
                    selectedIndex = null,
                    selfText = "",
                    revealed = false,
                    graded = false,
                    correct = null,
                    correctIndex = null,
                    error = null,
                )
            }
        }
    }

    fun restart() {
        _state.update {
            it.copy(
                index = 0,
                selectedIndex = null,
                selfText = "",
                revealed = false,
                graded = false,
                correct = null,
                correctIndex = null,
                score = 0,
                finished = false,
                error = null,
            )
        }
    }

    fun sourcePages(question: QuestionEntity): List<Int> =
        runCatching { json.decodeFromString<List<SourceRefDto>>(question.sourceRefsJson) }
            .getOrDefault(emptyList())
            .mapNotNull { it.page }
            .distinct()
}

