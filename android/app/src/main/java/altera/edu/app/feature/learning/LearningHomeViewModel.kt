package altera.edu.app.feature.learning

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.learning.LearningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningHomeUiState(
    val subjects: List<SubjectUiState> = emptyList(),
    val generatingCount: Int = 0,
    val loading: Boolean = true,
)

@HiltViewModel
class LearningHomeViewModel @Inject constructor(
    private val repo: LearningRepository,
) : ViewModel() {
    private val _ui = MutableStateFlow(LearningHomeUiState())
    val ui: StateFlow<LearningHomeUiState> = _ui

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            val date = repo.ensureTodayPackageSeeded()
            // trigger generation in background (keeps UI responsive; status updates via Room flow)
            launch {
                try {
                    repo.ensureTodayPackageGenerated()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Error is surfaced through the persisted generation status flow.
                }
            }
            combine(
                repo.observeContents(repo.packageIdFor(date)),
                repo.observeProgress(date),
                repo.observeHistory(),
            ) { contentList, progList, history ->
                val progBySubject = progList.associateBy { it.subjectId }
                val statusBySubject = contentList.associate { it.subjectId to it.generationStatus }
                val lastBySubject = history.groupBy { it.subjectId }.mapValues { (_, v) -> v.maxByOrNull { it.completedAt } }
                val subjects = LearningConfig.subjects.map { cfg ->
                    val p = progBySubject[cfg.id]
                    val read = (p?.materialReadFundamental == true) || (p?.materialReadAcceleration == true)
                    val status = when (statusBySubject[cfg.id]) {
                        "SELESAI" -> GenerationStatus.SELESAI
                        "SEDANG_DIBUAT" -> GenerationStatus.SEDANG_DIBUAT
                        "MENUNGGU" -> GenerationStatus.MENUNGGU
                        "VALIDASI" -> GenerationStatus.VALIDASI
                        "GAGAL" -> GenerationStatus.GAGAL
                        else -> GenerationStatus.MENUNGGU
                    }
                    val last = lastBySubject[cfg.id]
                    SubjectUiState(cfg, status = status, materialRead = read, lastScore = last?.score, lastPercent = last?.score)
                }
                LearningHomeUiState(
                    subjects = subjects,
                    generatingCount = subjects.count { it.status == GenerationStatus.MENUNGGU || it.status == GenerationStatus.SEDANG_DIBUAT || it.status == GenerationStatus.VALIDASI },
                    loading = false,
                )
            }.collect { _ui.value = it }
        }
    }
}
