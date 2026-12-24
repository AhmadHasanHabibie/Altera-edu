package altera.edu.app.feature.importer

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.repository.NotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateUiState(
    val isImporting: Boolean = false,
    val message: String? = null,
    val lastImportedId: String? = null,
)

@HiltViewModel
class CreateViewModel @Inject constructor(
    private val repo: NotesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(CreateUiState())
    val state: StateFlow<CreateUiState> = _state.asStateFlow()

    fun importUri(uri: Uri) {
        viewModelScope.launch {
            _state.value = CreateUiState(isImporting = true)
            val result = repo.importDocument(uri)
            _state.value = result.fold(
                onSuccess = { CreateUiState(message = "Berhasil diimpor & diekstrak.", lastImportedId = it) },
                onFailure = { CreateUiState(message = it.message ?: "Gagal impor dokumen.") }
            )
        }
    }

    fun importCamera(bitmap: Bitmap) {
        viewModelScope.launch {
            _state.value = CreateUiState(isImporting = true)
            val result = repo.importCameraBitmap(bitmap)
            _state.value = result.fold(
                onSuccess = { CreateUiState(message = "Foto berhasil diproses (OCR).", lastImportedId = it) },
                onFailure = { CreateUiState(message = it.message ?: "Gagal memproses foto.") }
            )
        }
    }

    fun clearMessage() { _state.value = _state.value.copy(message = null) }
}
