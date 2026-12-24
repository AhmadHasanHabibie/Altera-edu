package altera.edu.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.DocumentEntity
import altera.edu.app.data.profile.ProfileStore
import altera.edu.app.data.profile.UserProfile
import altera.edu.app.data.repository.NotesRepository
import altera.edu.app.feature.dailylearning.data.DailyLearningRepository
import altera.edu.app.feature.dailylearning.data.DailyLibraryUiState
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val documentCount: Int = 0,
    val recent: List<DocumentEntity> = emptyList(),
    val profile: UserProfile = UserProfile(),
    val literacy: List<DailyMaterialUi> = emptyList(),
    val literacyDateLabel: String = "",
    val literacyLoading: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repo: NotesRepository,
    profileStore: ProfileStore,
    dailyLearning: DailyLearningRepository,
) : ViewModel() {
    private val today = dailyLearning.todayDate()

    val uiState: StateFlow<HomeUiState> = combine(
        repo.observeDocumentCount(),
        repo.observeDocuments(),
        profileStore.profileFlow,
        dailyLearning.observeLibrary(today).catch { emit(DailyLibraryUiState(isLoading = false)) },
    ) { count, docs, profile, library ->
        HomeUiState(
            documentCount = count,
            recent = docs.take(5),
            profile = profile,
            literacy = library.items.filter {
                it.subtestId == DailySubtestId.LBI || it.subtestId == DailySubtestId.LBE
            },
            literacyDateLabel = library.dateLabel,
            literacyLoading = library.isLoading,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
