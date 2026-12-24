package altera.edu.app.feature.dailylearning.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.dailylearning.data.DailyLearningRepository
import altera.edu.app.feature.dailylearning.data.DailyLibraryUiState
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import altera.edu.app.feature.dailylearning.data.LearningContentPhase
import altera.edu.app.feature.dailylearning.data.toTutorContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DailySubtestDetailUiState(
    val subtest: DailySubtestId = DailySubtestId.PU,
    val dateLabel: String = "",
    val today: DailyMaterialUi? = null,
    val phase: LearningContentPhase = LearningContentPhase.INITIAL_LOADING,
    val errorMessage: String? = null,
    val navigateTutorContext: String? = null,
)

@HiltViewModel
class DailySubtestDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: DailyLearningRepository
) : ViewModel() {
    private val subtestCode: String = savedStateHandle.get<String>("subtestId") ?: "PU"
    private val subtest = DailySubtestId.fromCode(subtestCode)

    private val _ui = MutableStateFlow(DailySubtestDetailUiState(subtest = subtest))
    val ui: StateFlow<DailySubtestDetailUiState> = _ui.asStateFlow()

    private var latestLibrary: DailyLibraryUiState? = null
    private var generationRequested = false
    private var lastError: String? = null
    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            val date = repo.todayDate()
            repo.observeLibrary(date).collectLatest { lib ->
                latestLibrary = lib
                publish()
            }
        }
        requestGeneration()
    }

    private fun publish() {
        val lib = latestLibrary
        val item = lib?.items?.firstOrNull { it.subtestId == subtest }
        val phase = when {
            lastError != null -> LearningContentPhase.FAILED
            lib == null || lib.isLoading -> LearningContentPhase.INITIAL_LOADING
            item?.status == DailyMaterialStatus.SIAP -> LearningContentPhase.READY
            item?.status == DailyMaterialStatus.GAGAL -> LearningContentPhase.FAILED
            item?.status == DailyMaterialStatus.SEDANG_DISIAPKAN ||
                item?.status == DailyMaterialStatus.MENUNGGU -> LearningContentPhase.GENERATING
            generationRequested -> LearningContentPhase.GENERATING
            else -> LearningContentPhase.EMPTY
        }
        _ui.value = _ui.value.copy(
            subtest = subtest,
            dateLabel = lib?.dateLabel ?: _ui.value.dateLabel,
            today = item,
            phase = phase,
            errorMessage = lastError,
        )
    }

    private fun requestGeneration() {
        if (generationJob?.isActive == true || generationRequested) return
        generationRequested = true
        lastError = null
        publish()
        generationJob = viewModelScope.launch {
            try {
                repo.ensureGeneratedForSubtest(subtestCode)
                generationRequested = false
                publish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = "Materi belum bisa disiapkan. Coba lagi."
                generationRequested = false
                publish()
            }
        }
    }

    fun retryGenerate() {
        if (generationJob?.isActive == true) return
        lastError = null
        publish()
        requestGeneration()
    }

    fun openGlobalTutor() {
        val mat = _ui.value.today ?: return
        if (mat.status != DailyMaterialStatus.SIAP) return
        _ui.value = _ui.value.copy(navigateTutorContext = mat.toTutorContext())
    }

    fun consumeTutorNavigation() {
        _ui.value = _ui.value.copy(navigateTutorContext = null)
    }
}
