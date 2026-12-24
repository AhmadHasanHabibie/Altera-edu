package altera.edu.app.feature.habits.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitTime
import altera.edu.app.feature.habits.data.HabitsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HabitHistoryItemUi(
    val packageId: String,
    val category: HabitCategory,
    val packageDate: String,
    val dateLabel: String,
    val score: Int,
    val completedAtEpochMs: Long,
)

data class HabitsHistoryUiState(
    val isLoading: Boolean = true,
    val items: List<HabitHistoryItemUi> = emptyList(),
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HabitsHistoryViewModel @Inject constructor(
    private val repo: HabitsRepository,
) : ViewModel() {
    private val retryTrigger = MutableStateFlow(0)

    val ui: StateFlow<HabitsHistoryUiState> = retryTrigger
        .flatMapLatest {
            repo.observeHistory()
                .map<List<altera.edu.app.feature.habits.data.HabitPackageEntity>, HabitsHistoryUiState> { packages ->
                    HabitsHistoryUiState(
                        isLoading = false,
                        items = packages.mapNotNull { pkg ->
                            val category = HabitCategory.fromCode(pkg.category) ?: return@mapNotNull null
                            HabitHistoryItemUi(
                                packageId = pkg.packageId,
                                category = category,
                                packageDate = pkg.packageDate,
                                dateLabel = HabitTime.dateLabel(pkg.packageDate),
                                score = pkg.finalScore ?: 0,
                                completedAtEpochMs = pkg.completedAtEpochMs ?: pkg.createdAtEpochMs,
                            )
                        },
                    )
                }
                .onStart { emit(HabitsHistoryUiState(isLoading = true)) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(
                        HabitsHistoryUiState(
                            isLoading = false,
                            errorMessage = "Riwayat Habits gagal dimuat. Coba lagi.",
                        )
                    )
                }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            HabitsHistoryUiState(isLoading = true),
        )

    fun retry() {
        retryTrigger.value += 1
    }
}
