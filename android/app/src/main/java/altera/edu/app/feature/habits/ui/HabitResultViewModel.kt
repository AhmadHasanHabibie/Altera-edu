package altera.edu.app.feature.habits.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.habits.data.HabitAttemptStatus
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitQuestionEntity
import altera.edu.app.feature.habits.data.HabitTime
import altera.edu.app.feature.habits.data.HabitsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HabitResultUiState(
    val isLoading: Boolean = true,
    val packageId: String = "",
    val category: HabitCategory? = null,
    val packageDate: String = "",
    val dateLabel: String = "",
    val status: HabitAttemptStatus = HabitAttemptStatus.READY,
    val score: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val unansweredCount: Int = 0,
    val durationSeconds: Long = 0L,
    val questions: List<HabitQuestionEntity> = emptyList(),
    val answers: Map<String, String> = emptyMap(),
    val errorMessage: String? = null,
)

@HiltViewModel
class HabitResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repo: HabitsRepository,
) : ViewModel() {
    private val packageId: String = savedStateHandle.get<String>("packageId")?.takeIf { it.isNotBlank() }.orEmpty()

    val ui: StateFlow<HabitResultUiState> = if (packageId.isBlank()) {
        flowOf(
            HabitResultUiState(
                isLoading = false,
                errorMessage = "Hasil Habits tidak ditemukan.",
            )
        )
    } else {
        repo.observeAttempt(packageId)
            .map { snapshot ->
                if (snapshot == null) {
                    HabitResultUiState(
                        isLoading = false,
                        packageId = packageId,
                        errorMessage = "Hasil Habits tidak ditemukan.",
                    )
                } else {
                    val pkg = snapshot.pkg
                    HabitResultUiState(
                        isLoading = false,
                        packageId = pkg.packageId,
                        category = HabitCategory.fromCode(pkg.category),
                        packageDate = pkg.packageDate,
                        dateLabel = HabitTime.dateLabel(pkg.packageDate),
                        status = HabitAttemptStatus.from(pkg.status),
                        score = pkg.finalScore ?: 0,
                        correctCount = pkg.correctCount,
                        wrongCount = pkg.wrongCount,
                        unansweredCount = pkg.unansweredCount,
                        durationSeconds = pkg.durationSeconds,
                        questions = snapshot.questions.sortedBy { it.number },
                        answers = snapshot.answers,
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(
                    HabitResultUiState(
                        isLoading = false,
                        packageId = packageId,
                        errorMessage = "Hasil Habits gagal dimuat. Coba lagi.",
                    )
                )
            }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HabitResultUiState(isLoading = true, packageId = packageId),
    )
}
