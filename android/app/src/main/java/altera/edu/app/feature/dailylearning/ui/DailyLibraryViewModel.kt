package altera.edu.app.feature.dailylearning.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.dailylearning.data.DailyLearningRepository
import altera.edu.app.feature.dailylearning.data.DailyLibraryUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DailyLibraryViewModel @Inject constructor(
    private val repo: DailyLearningRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(DailyLibraryUiState(isLoading = true))
    val ui: StateFlow<DailyLibraryUiState> = _ui
    private var observeJob: Job? = null
    private var ensureJob: Job? = null
    private var lastObservedDate: String = ""

    init {
        refresh()
    }

    fun refresh() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            val date = repo.todayDate()
            lastObservedDate = date
            repo.observeLibrary(date).collectLatest { state ->
                _ui.value = state.copy(dateLabel = repo.todayLabel(), materialDate = date, isLoading = false)
            }
        }
    }

    fun ensureGenerated() {
        if (ensureJob?.isActive == true) return
        ensureJob = viewModelScope.launch {
            val date = repo.todayDate()
            if (date != lastObservedDate) {
                refresh()
            }
            try {
                repo.ensureTodayGenerated()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The Room state flow already exposes GAGAL; never crash the screen.
            }
        }
    }

    fun retryGenerate() {
        ensureGenerated()
    }
}
