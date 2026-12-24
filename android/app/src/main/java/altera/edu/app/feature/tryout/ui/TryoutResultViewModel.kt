package altera.edu.app.feature.tryout.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.tryout.data.TryoutRepository
import altera.edu.app.feature.tryout.data.TryoutResultSnapshot
import altera.edu.app.feature.tryout.data.TryoutSessionStatus
import altera.edu.app.feature.tryout.data.TryoutTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TryoutResultUiState(
    val isLoading: Boolean = true,
    val sessionId: String = "",
    val packageDate: String = "",
    val dateLabel: String = "",
    val status: TryoutSessionStatus? = null,
    val result: TryoutResultSnapshot? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class TryoutResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repo: TryoutRepository,
) : ViewModel() {
    private val sessionId: String = savedStateHandle.get<String>("sessionId")?.takeIf { it.isNotBlank() }.orEmpty()

    val ui: StateFlow<TryoutResultUiState> = (
        if (sessionId.isBlank()) {
            flowOf(
                TryoutResultUiState(
                    isLoading = false,
                    errorMessage = "Hasil Tryout tidak ditemukan.",
                )
            )
        } else {
            repo.observeResult(sessionId)
                .map { record ->
                    val session = record.session
                    when {
                        session == null -> TryoutResultUiState(
                            isLoading = false,
                            sessionId = sessionId,
                            errorMessage = "Hasil Tryout tidak ditemukan.",
                        )
                        TryoutSessionStatus.from(session.status) != TryoutSessionStatus.COMPLETED -> TryoutResultUiState(
                            isLoading = false,
                            sessionId = sessionId,
                            packageDate = session.sessionDate,
                            dateLabel = TryoutTime.dateLabel(session.sessionDate),
                            status = TryoutSessionStatus.from(session.status),
                            errorMessage = "Sesi Tryout ini belum selesai.",
                        )
                        record.result == null -> TryoutResultUiState(
                            isLoading = false,
                            sessionId = sessionId,
                            packageDate = session.sessionDate,
                            dateLabel = TryoutTime.dateLabel(session.sessionDate),
                            status = TryoutSessionStatus.COMPLETED,
                            errorMessage = "Ringkasan hasil Tryout tidak dapat dibaca.",
                        )
                        else -> TryoutResultUiState(
                            isLoading = false,
                            sessionId = sessionId,
                            packageDate = session.sessionDate,
                            dateLabel = TryoutTime.dateLabel(session.sessionDate),
                            status = TryoutSessionStatus.COMPLETED,
                            result = record.result,
                        )
                    }
                }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(
                        TryoutResultUiState(
                            isLoading = false,
                            sessionId = sessionId,
                            errorMessage = "Hasil Tryout gagal dimuat. Coba lagi.",
                        )
                    )
                }
        }
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TryoutResultUiState(isLoading = true, sessionId = sessionId),
    )
}
