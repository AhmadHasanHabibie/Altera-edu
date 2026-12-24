package altera.edu.app.feature.notes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.repository.NotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NoteEditorState(
    val id: String? = null,
    val title: String = "",
    val content: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class NoteEditorViewModel @Inject constructor(
    private val repo: NotesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val docId: String? = savedStateHandle.get<String>("docId")?.takeIf { it.isNotBlank() }
    private val _state = MutableStateFlow(NoteEditorState(id = docId))
    val state: StateFlow<NoteEditorState> = _state.asStateFlow()

    init {
        if (docId != null) {
            viewModelScope.launch {
                val doc = repo.observeDocument(docId).first()
                if (doc != null) {
                    _state.value = _state.value.copy(title = doc.title, content = doc.contentText.orEmpty())
                }
            }
        }
    }

    fun onTitle(v: String) { _state.value = _state.value.copy(title = v) }
    fun onContent(v: String) { _state.value = _state.value.copy(content = v) }

    fun save() {
        val s = _state.value
        if (s.title.isBlank() && s.content.isBlank()) {
            _state.value = s.copy(error = "Isi judul atau isi catatan dulu.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, error = null)
            val id = repo.saveManualNote(id = s.id, title = s.title, content = s.content, subjectId = null, folderId = null)
            _state.value = _state.value.copy(id = id, isSaving = false, saved = true)
        }
    }
}
