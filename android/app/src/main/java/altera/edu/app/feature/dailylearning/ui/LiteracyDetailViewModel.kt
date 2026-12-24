package altera.edu.app.feature.dailylearning.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.dailylearning.data.DailyLearningRepository
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiteracyDetailUiState(
    val subtest: DailySubtestId = DailySubtestId.LBI,
    val dateLabel: String = "",
    val material: DailyMaterialUi? = null,
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

/**
 * Read-only detail for a daily literacy material. It only observes material
 * that is already stored on device; it never triggers AI generation.
 */
@HiltViewModel
class LiteracyDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: DailyLearningRepository,
) : ViewModel() {
    private val subtest = DailySubtestId.fromCode(savedStateHandle.get<String>("subtestId") ?: "LBI")

    private val _ui = MutableStateFlow(LiteracyDetailUiState(subtest = subtest))
    val ui: StateFlow<LiteracyDetailUiState> = _ui.asStateFlow()

    private var collectJob: Job? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        collectJob?.cancel()
        _ui.value = _ui.value.copy(loading = true, errorMessage = null)
        collectJob = viewModelScope.launch {
            try {
                val date = repo.todayDate()
                repo.observeLibrary(date).collect { lib ->
                    val item = lib.items.firstOrNull { it.subtestId == subtest }
                    _ui.value = _ui.value.copy(
                        dateLabel = lib.dateLabel,
                        material = item,
                        loading = lib.isLoading,
                        errorMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    loading = false,
                    errorMessage = "Materi belum bisa dimuat. Periksa penyimpanan perangkat lalu coba lagi.",
                )
            }
        }
    }
}
