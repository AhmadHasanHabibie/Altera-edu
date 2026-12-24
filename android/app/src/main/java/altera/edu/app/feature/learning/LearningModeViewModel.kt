package altera.edu.app.feature.learning

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.learning.LearningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningModeUiState(
    val subject: SubjectConfig = LearningConfig.subjects.first(),
    val status: GenerationStatus = GenerationStatus.SELESAI,
    val fundamentalRead: Boolean = false,
    val accelerationRead: Boolean = false,
)

@HiltViewModel
class LearningModeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: LearningRepository,
) : ViewModel() {
    private val subjectId: String = savedStateHandle.get<String>("subjectId") ?: "PU"
    private val _ui = MutableStateFlow(LearningModeUiState(subject = LearningConfig.byId(subjectId)))
    val ui: StateFlow<LearningModeUiState> = _ui

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            val date = repo.ensureTodayPackageSeeded()
            val progress = repo.getProgress(subjectId, date)
            val content = repo.getContent(subjectId, date)
            val status = when (content?.generationStatus) {
                "SELESAI" -> GenerationStatus.SELESAI
                "SEDANG_DIBUAT" -> GenerationStatus.SEDANG_DIBUAT
                "MENUNGGU" -> GenerationStatus.MENUNGGU
                "VALIDASI" -> GenerationStatus.VALIDASI
                "GAGAL" -> GenerationStatus.GAGAL
                else -> GenerationStatus.MENUNGGU
            }
            _ui.value = LearningModeUiState(
                subject = LearningConfig.byId(subjectId),
                status = status,
                fundamentalRead = progress?.materialReadFundamental == true,
                accelerationRead = progress?.materialReadAcceleration == true,
            )
        }
    }
}
