package altera.edu.app.feature.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.data.profile.ProfileStore
import altera.edu.app.data.profile.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class UserProfileUiState(
    val name: String = "",
    val targetCampus: String = "",
    val targetScore: String = "",
    val motivation: String = "",
    val photoPath: String = "",
    val loaded: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val store: ProfileStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _state = MutableStateFlow(UserProfileUiState())
    val state: StateFlow<UserProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store.profileFlow.collect { p ->
                _state.update { cur ->
                    if (!cur.loaded) {
                        cur.copy(
                            name = p.name,
                            targetCampus = p.targetCampus,
                            targetScore = p.targetScore,
                            motivation = p.motivation,
                            photoPath = p.photoPath,
                            loaded = true,
                        )
                    } else {
                        // keep local edits, but sync photo if changed externally
                        if (cur.photoPath != p.photoPath && cur.photoPath.isBlank()) cur.copy(photoPath = p.photoPath) else cur
                    }
                }
            }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, message = null) }
    fun onCampus(v: String) = _state.update { it.copy(targetCampus = v, message = null) }
    fun onScore(v: String) = _state.update { it.copy(targetScore = v.filter { c -> c.isDigit() }.take(4), message = null) }
    fun onMotivation(v: String) = _state.update { it.copy(motivation = v, message = null) }

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { runCatching { copyPhotoToInternal(uri) }.getOrNull() }
            if (path != null) {
                _state.update { it.copy(photoPath = path, message = null) }
                store.updatePhoto(path)
            } else {
                _state.update { it.copy(message = "Foto tidak bisa dimuat. Coba pilih gambar lain.") }
            }
        }
    }

    fun save() {
        val s = _state.value
        val name = s.name.trim()
        val campus = s.targetCampus.trim()
        val score = s.targetScore.trim()
        val motivation = s.motivation.trim()
        if (score.isNotEmpty()) {
            val n = score.toIntOrNull()
            if (n == null || n <= 0 || n > 1000) {
                _state.update { it.copy(message = "Target nilai belum valid.") }
                return
            }
        }
        viewModelScope.launch {
            store.save(UserProfile(name = name, targetCampus = campus, targetScore = score, motivation = motivation, photoPath = s.photoPath))
            _state.update { it.copy(name = name, targetCampus = campus, targetScore = score, motivation = motivation, message = "Profil berhasil disimpan.") }
        }
    }

    fun consumeMessage() { _state.update { it.copy(message = null) } }

    private fun copyPhotoToInternal(uri: Uri): String {
        val dir = File(context.filesDir, "profile").apply { mkdirs() }
        val out = File(dir, "profile_photo.jpg")
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Input stream null" }
            out.outputStream().use { output -> input.copyTo(output) }
        }
        return out.absolutePath
    }
}
