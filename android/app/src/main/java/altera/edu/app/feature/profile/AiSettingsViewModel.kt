package altera.edu.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.BuildConfig
import altera.edu.app.core.network.NetworkMonitor
import altera.edu.app.data.ai.AiSettingsStore
import altera.edu.app.data.ai.router.ModelRegistry
import altera.edu.app.data.repository.TutorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelUi(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val available: Boolean,
    val note: String,
    val usage: String,
)

data class AiSettingsUiState(
    val online: Boolean = false,
    val apiKeyInput: String = "",
    val preferredModel: String = AiSettingsStore.AUTO,
    val autoRoute: Boolean = true,
    val keyConfigured: Boolean = false,
    val keySource: String = "",
    val globalTone: String = "",
    val models: List<ModelUi> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class AiSettingsViewModel @Inject constructor(
    private val settings: AiSettingsStore,
    private val tutorRepo: TutorRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val _state = MutableStateFlow(
        AiSettingsUiState(
            online = networkMonitor.isOnline(),
            apiKeyInput = settings.getUserApiKey(),
            preferredModel = settings.getPreferredModel(),
            autoRoute = settings.isAutoRoute(),
            keyConfigured = settings.hasKey(),
            keySource = settings.maskedSource(),
            globalTone = settings.getGlobalToneInstruction(),
            models = buildModels(),
        )
    )
    val state: StateFlow<AiSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            networkMonitor.observe().collect { online -> _state.update { it.copy(online = online) } }
        }
    }

    fun refresh() { _state.update { it.copy(models = buildModels(), keyConfigured = settings.hasKey(), keySource = settings.maskedSource(), preferredModel = settings.getPreferredModel(), autoRoute = settings.isAutoRoute(), globalTone = settings.getGlobalToneInstruction()) } }

    private fun buildModels(): List<ModelUi> = ModelRegistry.models.map { spec ->
        val st = settings.getRuntime(spec.id)
        val usage = "RPM ${spec.quota.rpm} / TPM ${spec.quota.tpm} / RPD ${spec.quota.rpd} | hari ini: ${st.estimatedRequestsToday} req"
        val cooldown = if (st.cooldownUntilEpochMs > System.currentTimeMillis()) " (cooldown)" else ""
        val avail = if (!spec.verified) "Belum terverifikasi" else if (!st.available) "Tidak tersedia" else "Siap$cooldown"
        ModelUi(spec.id, spec.displayName, settings.isModelEnabled(spec.id), st.available && spec.verified, "$avail. ${spec.notes}", usage)
    }

    fun onApiKeyChange(value: String) { _state.update { it.copy(apiKeyInput = value, message = null) } }
    fun onPreferredModelChange(value: String) { _state.update { it.copy(preferredModel = value, message = null) } }
    fun setAutoRoute(enabled: Boolean) { settings.setAutoRoute(enabled); _state.update { it.copy(autoRoute = enabled, message = null) }; refresh() }
    fun toggleModel(id: String, enabled: Boolean) { settings.setModelEnabled(id, enabled); refresh() }

    fun save() {
        settings.setUserApiKey(_state.value.apiKeyInput)
        val model = _state.value.preferredModel.trim().ifBlank { AiSettingsStore.AUTO }
        settings.setPreferredModel(model)
        _state.update { it.copy(apiKeyInput = settings.getUserApiKey(), preferredModel = settings.getPreferredModel(), keyConfigured = settings.hasKey(), keySource = settings.maskedSource(), globalTone = settings.getGlobalToneInstruction(), message = "Pengaturan AI disimpan.", models = buildModels()) }
    }

    fun clearKey() {
        settings.setUserApiKey("")
        _state.update { it.copy(apiKeyInput = "", keyConfigured = settings.hasKey(), keySource = settings.maskedSource(), message = "API key dari aplikasi dihapus.") }
    }

    fun clearGlobalTone() {
        settings.clearGlobalToneInstruction()
        _state.update { it.copy(globalTone = "", message = "Preferensi gaya AI direset.") }
    }

    fun clearAllChats() {
        viewModelScope.launch {
            try {
                tutorRepo.deleteAllSessions()
                _state.update { it.copy(message = "Semua percakapan lokal dihapus.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(message = "Gagal menghapus percakapan.") }
            }
        }
    }
}
