package altera.edu.app.feature.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.SummaryEntity
import altera.edu.app.core.network.SummarySectionDto
import altera.edu.app.data.repository.SummaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SummaryUiState(
    val summary: SummaryEntity? = null,
    val sections: List<SummarySectionDto> = emptyList(),
    val editing: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
    val deleted: Boolean = false,
    val notFound: Boolean = false,
)

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val repo: SummaryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val summaryId: String = savedStateHandle.get<String>("summaryId").orEmpty()
    private val _state = MutableStateFlow(SummaryUiState())
    val state: StateFlow<SummaryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeSummary(summaryId).collect { summary ->
                if (summary == null) {
                    if (!_state.value.deleted) {
                        _state.update { it.copy(notFound = true) }
                    }
                } else {
                    _state.update { current ->
                        current.copy(
                            summary = summary,
                            sections = if (current.editing) current.sections else repo.parseSections(summary),
                            notFound = false,
                        )
                    }
                }
            }
        }
    }

    fun startEdit() {
        val summary = _state.value.summary ?: return
        _state.update {
            it.copy(editing = true, sections = repo.parseSections(summary), message = null)
        }
    }

    fun cancelEdit() {
        val summary = _state.value.summary
        _state.update {
            it.copy(
                editing = false,
                sections = summary?.let(repo::parseSections) ?: emptyList(),
                message = null,
            )
        }
    }

    fun addSection() {
        _state.update {
            it.copy(sections = it.sections + SummarySectionDto(title = "Bagian baru", bullets = listOf("")))
        }
    }

    fun removeSection(index: Int) {
        _state.update { current ->
            current.copy(sections = current.sections.filterIndexed { i, _ -> i != index })
        }
    }

    fun updateSectionTitle(index: Int, title: String) {
        _state.update { current ->
            current.copy(sections = current.sections.mapIndexed { i, section ->
                if (i == index) section.copy(title = title) else section
            })
        }
    }

    fun addBullet(sectionIndex: Int) {
        _state.update { current ->
            current.copy(sections = current.sections.mapIndexed { i, section ->
                if (i == sectionIndex) section.copy(bullets = section.bullets + "") else section
            })
        }
    }

    fun updateBullet(sectionIndex: Int, bulletIndex: Int, text: String) {
        _state.update { current ->
            current.copy(sections = current.sections.mapIndexed { i, section ->
                if (i != sectionIndex) section
                else section.copy(bullets = section.bullets.mapIndexed { b, bullet ->
                    if (b == bulletIndex) text else bullet
                })
            })
        }
    }

    fun removeBullet(sectionIndex: Int, bulletIndex: Int) {
        _state.update { current ->
            current.copy(sections = current.sections.mapIndexed { i, section ->
                if (i != sectionIndex) section
                else section.copy(bullets = section.bullets.filterIndexed { b, _ -> b != bulletIndex })
            })
        }
    }

    fun save() {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, message = null) }
            val result = repo.saveEdited(summaryId, _state.value.sections)
            _state.update { it.copy(saving = false) }
            result.fold(
                onSuccess = {
                    _state.update { it.copy(editing = false, message = "Ringkasan diperbarui.") }
                },
                onFailure = { error ->
                    _state.update { it.copy(message = error.message ?: "Gagal menyimpan ringkasan.") }
                },
            )
        }
    }

    fun delete() {
        viewModelScope.launch {
            repo.delete(summaryId)
            _state.update { it.copy(deleted = true) }
        }
    }
}
