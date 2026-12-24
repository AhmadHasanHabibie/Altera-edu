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

data class LearningMaterialUiState(
    val subject: SubjectConfig = LearningConfig.subjects.first(),
    val mode: LearningMode = LearningMode.FUNDAMENTAL,
    val material: LearningMaterial? = null,
    val isReady: Boolean = false,
    val loading: Boolean = true,
)

@HiltViewModel
class LearningMaterialViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: LearningRepository,
) : ViewModel() {
    private val subjectId: String = savedStateHandle.get<String>("subjectId") ?: "PU"
    private val mode: LearningMode = runCatching { LearningMode.valueOf(savedStateHandle.get<String>("mode") ?: "FUNDAMENTAL") }.getOrDefault(LearningMode.FUNDAMENTAL)

    private val _ui = MutableStateFlow(LearningMaterialUiState(subject = LearningConfig.byId(subjectId), mode = mode))
    val ui: StateFlow<LearningMaterialUiState> = _ui

    init {
        viewModelScope.launch {
            val date = repo.ensureTodayPackageSeeded()
            val material = repo.getMaterial(subjectId, mode, date)
            _ui.value = LearningMaterialUiState(
                subject = LearningConfig.byId(subjectId),
                mode = mode,
                material = material,
                isReady = material != null,
                loading = false,
            )
        }
    }

    fun markRead() {
        viewModelScope.launch { repo.markMaterialRead(subjectId, mode) }
    }
}
