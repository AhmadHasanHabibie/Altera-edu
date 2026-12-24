package altera.edu.app.feature.learning

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.learning.LearningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningQuizUiState(
    val subject: SubjectConfig = LearningConfig.subjects.first(),
    val mode: LearningMode = LearningMode.FUNDAMENTAL,
    val questions: List<LearningQuestionModel> = emptyList(),
    val index: Int = 0,
    val answers: Map<String, Int?> = emptyMap(),
    val finished: Boolean = false,
    val startedAtMs: Long = System.currentTimeMillis(),
    val loading: Boolean = true,
)

@HiltViewModel
class LearningQuizViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: LearningRepository,
) : ViewModel() {
    private val subjectId: String = savedStateHandle.get<String>("subjectId") ?: "PU"
    private val mode: LearningMode = runCatching { LearningMode.valueOf(savedStateHandle.get<String>("mode") ?: "FUNDAMENTAL") }.getOrDefault(LearningMode.FUNDAMENTAL)

    private val _ui = MutableStateFlow(
        LearningQuizUiState(subject = LearningConfig.byId(subjectId), mode = mode)
    )
    val ui: StateFlow<LearningQuizUiState> = _ui

    init {
        viewModelScope.launch {
            val date = repo.ensureTodayPackageSeeded()
            val questions = repo.getQuestions(subjectId, date)
            val saved = repo.getAnswers(subjectId, date)
            _ui.value = LearningQuizUiState(
                subject = LearningConfig.byId(subjectId),
                mode = mode,
                questions = questions,
                answers = saved,
                startedAtMs = System.currentTimeMillis(),
                loading = false,
            )
        }
    }

    val current: LearningQuestionModel? get() = _ui.value.questions.getOrNull(_ui.value.index)

    fun select(option: Int) {
        val q = current ?: return
        _ui.update { it.copy(answers = it.answers + (q.id to option)) }
        viewModelScope.launch { repo.saveAnswer(subjectId, q.id, option) }
    }

    fun goTo(i: Int) { _ui.update { s -> s.copy(index = i.coerceIn(0, (s.questions.size - 1).coerceAtLeast(0))) } }
    fun next() { _ui.update { s -> s.copy(index = (s.index + 1).coerceAtMost(s.questions.lastIndex.coerceAtLeast(0))) } }
    fun prev() { _ui.update { s -> s.copy(index = (s.index - 1).coerceAtLeast(0)) } }

    fun submit(): QuizResult {
        val s = _ui.value
        var correct = 0
        var wrong = 0
        var unanswered = 0
        val answerStates = s.questions.map { q ->
            val sel = s.answers[q.id]
            when (sel) {
                null -> unanswered++
                q.correctIndex -> correct++
                else -> wrong++
            }
            QuizAnswerState(q.id, sel)
        }
        val total = s.questions.size.coerceAtLeast(1)
        val percent = ((correct * 100f) / total).toInt()
        val duration = ((System.currentTimeMillis() - s.startedAtMs) / 1000L).coerceAtLeast(1)
        val result = QuizResult(subjectId, s.subject.name, mode, s.questions.size, correct, wrong, unanswered, percent, percent, duration, answerStates)
        viewModelScope.launch { repo.saveResult(result) }
        _ui.update { it.copy(finished = true) }
        return result
    }

    fun answeredCount(): Int = _ui.value.answers.values.count { it != null }
    fun unansweredCount(): Int = _ui.value.questions.size - answeredCount()
}
