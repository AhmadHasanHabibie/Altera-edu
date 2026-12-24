package altera.edu.app.feature.learning

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.learning.LearningRepository
import altera.edu.app.data.learning.toResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningResultUiState(
    val subject: SubjectConfig = LearningConfig.subjects.first(),
    val mode: LearningMode = LearningMode.FUNDAMENTAL,
    val result: QuizResult? = null,
    val questions: List<LearningQuestionModel> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class LearningResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: LearningRepository,
) : ViewModel() {
    private val subjectId: String = savedStateHandle.get<String>("subjectId") ?: "PU"
    private val mode: LearningMode = runCatching { LearningMode.valueOf(savedStateHandle.get<String>("mode") ?: "FUNDAMENTAL") }.getOrDefault(LearningMode.FUNDAMENTAL)

    private val _ui = MutableStateFlow(
        LearningResultUiState(subject = LearningConfig.byId(subjectId), mode = mode)
    )
    val ui: StateFlow<LearningResultUiState> = _ui

    init {
        viewModelScope.launch {
            val date = repo.ensureTodayPackageSeeded()
            val questions = repo.getQuestions(subjectId, date)
            repo.observeHistoryBySubject(subjectId).collect { history ->
                val latest = history.firstOrNull { it.selectedMode == mode.name } ?: history.firstOrNull()
                val result = latest?.toResult()
                // attach answers with question context from stored ids
                val mappedResult = result?.let { r ->
                    val answers = runCatching {
                        val raw = latest?.answersJson ?: "[]"
                        kotlinx.serialization.json.Json { ignoreUnknownKeys = true }.decodeFromString<List<QuizAnswerState>>(raw)
                    }.getOrDefault(emptyList())
                    r.copy(answers = answers)
                }
                _ui.value = LearningResultUiState(
                    subject = LearningConfig.byId(subjectId),
                    mode = mode,
                    result = mappedResult,
                    questions = questions,
                    loading = false,
                )
            }
        }
    }
}
