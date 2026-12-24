package altera.edu.app.feature.dailylearning.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import altera.edu.app.feature.dailylearning.data.AdditionalMaterialUi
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DailyMaterialDetailUiState(
    val subtest: DailySubtestId = DailySubtestId.PU,
    val dateLabel: String = "",
    val material: DailyMaterialUi? = null,
    val phase: LearningContentPhase = LearningContentPhase.INITIAL_LOADING,
    val errorMessage: String? = null,
    val navigateTutorContext: String? = null,
    val assistantOpen: Boolean = false,
    val assistantGenerating: Boolean = false,
    val assistantPreviewTitle: String = "",
    val assistantPreviewContent: String = "",
    val assistantPreviewReady: Boolean = false,
    val assistantError: String? = null,
)

@HiltViewModel
class DailyMaterialDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: DailyLearningRepository,
    private val ai: AiGatewayRepository
) : ViewModel() {
    private val subtestCode: String = savedStateHandle.get<String>("subtestId") ?: "PU"
    private val subtest = DailySubtestId.fromCode(subtestCode)

    private val _ui = MutableStateFlow(DailyMaterialDetailUiState(subtest = subtest))
    val ui: StateFlow<DailyMaterialDetailUiState> = _ui.asStateFlow()

    val additionalList: StateFlow<List<AdditionalMaterialUi>> = _ui
        .flatMapLatest { st ->
            val id = st.material?.id ?: return@flatMapLatest flowOf(emptyList())
            repo.observeAdditionalApproved(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
            material = item,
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

    fun openAssistant() {
        _ui.value = _ui.value.copy(assistantOpen = true, assistantError = null)
    }

    fun closeAssistant() {
        _ui.value = _ui.value.copy(
            assistantOpen = false,
            assistantGenerating = false,
            assistantPreviewReady = false,
            assistantPreviewTitle = "",
            assistantPreviewContent = "",
            assistantError = null
        )
    }

    fun requestAdditional(prompt: String) {
        val mat = _ui.value.material ?: return
        if (mat.status != DailyMaterialStatus.SIAP) return
        val req = prompt.trim()
        if (req.length < 4) {
            _ui.value = _ui.value.copy(assistantError = "Tulis permintaan yang lebih jelas (minimal 4 karakter).")
            return
        }
        viewModelScope.launch {
            _ui.value = _ui.value.copy(assistantGenerating = true, assistantError = null, assistantPreviewReady = false)
            val res = try {
                ai.generateDailyAdditionalDraft(
                    subtestTitle = mat.subtestId.title,
                    topic = mat.topic,
                    parentTitle = mat.title,
                    userRequest = req
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AiResult.Failure("UNEXPECTED_ERROR", "Materi pendalaman gagal dibuat. Coba lagi.", true)
            }
            when (res) {
                is AiResult.Success -> {
                    val raw = res.data.trim().removePrefix("```markdown").removePrefix("```md").removePrefix("```").removeSuffix("```").trim()
                    val summaryRe = Regex("\\[RINGKASAN\\]([\\s\\S]*?)\\[/RINGKASAN\\]", RegexOption.IGNORE_CASE)
                    val summary = summaryRe.find(raw)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    var content = raw.replace(summaryRe, "").trim()
                    if (content.isBlank()) content = raw
                    if (summary.isNotBlank()) {
                        content = content + "\n\n---\n\n**Ringkasan singkat:** " + summary
                    }
                    val title = "Pendalaman: ${mat.topic}"
                    _ui.value = _ui.value.copy(
                        assistantGenerating = false,
                        assistantPreviewReady = true,
                        assistantPreviewTitle = title,
                        assistantPreviewContent = content.ifBlank { raw },
                        assistantError = null
                    )
                }
                is AiResult.Failure -> {
                    _ui.value = _ui.value.copy(
                        assistantGenerating = false,
                        assistantPreviewReady = false,
                        assistantError = res.message
                    )
                }
            }
        }
    }

    fun approvePreview() {
        val mat = _ui.value.material ?: return
        val title = _ui.value.assistantPreviewTitle
        val content = _ui.value.assistantPreviewContent
        if (!_ui.value.assistantPreviewReady || content.isBlank()) return
        viewModelScope.launch {
            try {
                repo.saveApprovedAdditional(mat, title, content)
                _ui.value = _ui.value.copy(
                    assistantPreviewReady = false,
                    assistantPreviewTitle = "",
                    assistantPreviewContent = "",
                    assistantOpen = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(assistantError = "Pendalaman gagal disimpan. Coba lagi.")
            }
        }
    }

    fun rejectPreview() {
        _ui.value = _ui.value.copy(
            assistantPreviewReady = false,
            assistantPreviewTitle = "",
            assistantPreviewContent = "",
            assistantError = null
        )
    }

    fun openGlobalTutor() {
        val mat = _ui.value.material ?: return
        if (mat.status != DailyMaterialStatus.SIAP) return
        _ui.value = _ui.value.copy(navigateTutorContext = mat.toTutorContext())
    }

    fun consumeTutorNavigation() {
        _ui.value = _ui.value.copy(navigateTutorContext = null)
    }
}
