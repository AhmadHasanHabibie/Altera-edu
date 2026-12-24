package altera.edu.app.data.ai

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import altera.edu.app.BuildConfig
import altera.edu.app.data.ai.router.AiCapability
import altera.edu.app.data.ai.router.ModelRegistry
import altera.edu.app.data.ai.router.ModelRuntimeState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.aiDataStore by preferencesDataStore(name = "altera_ai_settings")

@Singleton
class AiSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val keyApiKey = stringPreferencesKey("gemini_api_key")
    private val keyModel = stringPreferencesKey("gemini_model") // selected preferred model / auto
    private val keyAutoRoute = stringPreferencesKey("auto_route") // "1"/"0"
    private val keyEnabledModels = stringSetPreferencesKey("enabled_models")
    private val keyRuntime = stringPreferencesKey("model_runtime_json")
    private val keyGlobalTone = stringPreferencesKey("global_tone_instruction")
    private val keyActiveModelId = stringPreferencesKey("active_model_id")
    private val keyActivePriorityIdx = stringPreferencesKey("active_model_priority_index")
    private val keyActiveQuotaStatus = stringPreferencesKey("active_model_quota_status")
    private val keyActiveQuotaDate = stringPreferencesKey("active_model_exhausted_date")
    private val keyActiveLastError = stringPreferencesKey("active_model_last_error")
    private val keyActiveSwitchAt = stringPreferencesKey("active_model_switch_at")
    private val keyActiveSuccessAt = stringPreferencesKey("active_model_success_at")

    data class Settings(
        val userApiKey: String = "",
        val preferredModel: String = AUTO,
        val autoRoute: Boolean = true,
        val enabledModels: Set<String> = defaultEnabled(),
        val globalToneInstruction: String = "",
        val activeModelId: String = "",
        val activePriorityIndex: Int = 0,
        val activeQuotaStatus: String = "OK",
        val activeExhaustedDate: String = "",
        val activeLastError: String = "",
        val activeSwitchAt: Long = 0L,
        val activeSuccessAt: Long = 0L,
    )

    @Volatile private var cached: Settings = runBlocking { runCatching { read() }.getOrDefault(Settings()) }
    @Volatile private var runtime: MutableMap<String, ModelRuntimeState> = runBlocking { runCatching { readRuntime() }.getOrDefault(mutableMapOf()) }

    init {
        scope.launch {
            context.aiDataStore.data.collect { p ->
                val actId = p[keyActiveModelId].orEmpty()
                cached = Settings(
                    userApiKey = p[keyApiKey].orEmpty(),
                    preferredModel = p[keyModel].orEmpty().ifBlank { AUTO },
                    autoRoute = (p[keyAutoRoute] ?: "1") != "0",
                    enabledModels = p[keyEnabledModels] ?: defaultEnabled(),
                    globalToneInstruction = p[keyGlobalTone].orEmpty(),
                    activeModelId = actId,
                    activePriorityIndex = p[keyActivePriorityIdx]?.toIntOrNull() ?: 0,
                    activeQuotaStatus = p[keyActiveQuotaStatus].orEmpty().ifBlank { "OK" },
                    activeExhaustedDate = p[keyActiveQuotaDate].orEmpty(),
                    activeLastError = p[keyActiveLastError].orEmpty(),
                    activeSwitchAt = p[keyActiveSwitchAt]?.toLongOrNull() ?: 0L,
                    activeSuccessAt = p[keyActiveSuccessAt]?.toLongOrNull() ?: 0L,
                )
                runtime = decodeRuntime(p[keyRuntime])
            }
        }
    }

    private suspend fun read(): Settings {
        val p = context.aiDataStore.data.first()
        return Settings(
            userApiKey = p[keyApiKey].orEmpty(),
            preferredModel = p[keyModel].orEmpty().ifBlank { AUTO },
            autoRoute = (p[keyAutoRoute] ?: "1") != "0",
            enabledModels = p[keyEnabledModels] ?: defaultEnabled(),
            globalToneInstruction = p[keyGlobalTone].orEmpty(),
            activeModelId = p[keyActiveModelId].orEmpty(),
            activePriorityIndex = p[keyActivePriorityIdx]?.toIntOrNull() ?: 0,
            activeQuotaStatus = p[keyActiveQuotaStatus].orEmpty().ifBlank { "OK" },
            activeExhaustedDate = p[keyActiveQuotaDate].orEmpty(),
            activeLastError = p[keyActiveLastError].orEmpty(),
            activeSwitchAt = p[keyActiveSwitchAt]?.toLongOrNull() ?: 0L,
            activeSuccessAt = p[keyActiveSuccessAt]?.toLongOrNull() ?: 0L,
        )
    }

    private suspend fun readRuntime(): MutableMap<String, ModelRuntimeState> {
        val p = context.aiDataStore.data.first()
        return decodeRuntime(p[keyRuntime])
    }

    private fun decodeRuntime(raw: String?): MutableMap<String, ModelRuntimeState> {
        if (raw.isNullOrBlank()) return mutableMapOf()
        return runCatching { json.decodeFromString<Map<String, ModelRuntimeState>>(raw).toMutableMap() }
            .onFailure { if (BuildConfig.DEBUG) Log.e(TAG, "Failed to decode model runtime state; keeping in-memory defaults", it) }
            .getOrDefault(mutableMapOf())
    }

    private fun persistRuntime() {
        val snapshot = runtime.toMap()
        val encoded = runCatching { json.encodeToString(snapshot) }
            .onFailure { if (BuildConfig.DEBUG) Log.e(TAG, "Failed to serialize model runtime state; skipping persistence", it) }
            .getOrNull() ?: return
        scope.launch {
            runCatching { context.aiDataStore.edit { it[keyRuntime] = encoded } }
                .onFailure { if (BuildConfig.DEBUG) Log.e(TAG, "Failed to persist model runtime state", it) }
        }
    }

    fun getApiKey(): String {
        val user = cached.userApiKey.trim()
        return user.ifBlank { BuildConfig.GEMINI_API_KEY.trim() }
    }

    fun getUserApiKey(): String = cached.userApiKey.trim()
    fun setUserApiKey(value: String) {
        val v = value.trim(); cached = cached.copy(userApiKey = v)
        scope.launch { context.aiDataStore.edit { it[keyApiKey] = v } }
    }

    fun getPreferredModel(): String = cached.preferredModel.ifBlank { AUTO }
    fun setPreferredModel(value: String) {
        val v = value.trim().ifBlank { AUTO }; cached = cached.copy(preferredModel = v)
        scope.launch { context.aiDataStore.edit { it[keyModel] = v } }
    }

    fun isAutoRoute(): Boolean = cached.autoRoute
    fun setAutoRoute(enabled: Boolean) {
        cached = cached.copy(autoRoute = enabled)
        scope.launch { context.aiDataStore.edit { it[keyAutoRoute] = if (enabled) "1" else "0" } }
    }

    fun enabledModels(): Set<String> = cached.enabledModels
    fun setModelEnabled(modelId: String, enabled: Boolean) {
        val next = cached.enabledModels.toMutableSet().also { if (enabled) it.add(modelId) else it.remove(modelId) }
        cached = cached.copy(enabledModels = next)
        scope.launch { context.aiDataStore.edit { it[keyEnabledModels] = next } }
    }

    fun isModelEnabled(modelId: String): Boolean = cached.enabledModels.contains(modelId)

    fun getGlobalToneInstruction(): String = cached.globalToneInstruction
    fun setGlobalToneInstruction(value: String) {
        val v = value.trim().take(240)
        cached = cached.copy(globalToneInstruction = v)
        scope.launch { context.aiDataStore.edit { it[keyGlobalTone] = v } }
    }
    fun clearGlobalToneInstruction() = setGlobalToneInstruction("")

    fun getRuntime(modelId: String): ModelRuntimeState {
        val today = todayKey()
        val cur = runtime[modelId] ?: ModelRuntimeState()
        return if (cur.lastRpdResetDay != today) cur.copy(lastRpdResetDay = today, estimatedRequestsToday = 0, estimatedInputTokensToday = 0, estimatedOutputTokensToday = 0) else cur
    }

    fun updateRuntime(modelId: String, transform: (ModelRuntimeState) -> ModelRuntimeState) {
        val today = todayKey()
        val base = getRuntime(modelId).copy(lastRpdResetDay = today)
        runtime[modelId] = transform(base)
        persistRuntime()
    }

    fun markCooldown(modelId: String, untilMs: Long, error: String?) {
        updateRuntime(modelId) { it.copy(cooldownUntilEpochMs = untilMs, lastError = error, available = true) }
    }
    fun markSuccess(modelId: String, inTok: Int, outTok: Int) {
        updateRuntime(modelId) { it.copy(lastSuccessEpochMs = System.currentTimeMillis(), estimatedRequestsToday = it.estimatedRequestsToday + 1, estimatedInputTokensToday = it.estimatedInputTokensToday + inTok, estimatedOutputTokensToday = it.estimatedOutputTokensToday + outTok, lastError = null) }
    }
    fun markUnavailable(modelId: String, error: String?) { updateRuntime(modelId) { it.copy(available = false, lastError = error) } }

    fun getActiveModelId(): String = cached.activeModelId
    fun getActivePriorityIndex(): Int = cached.activePriorityIndex
    fun setActiveModel(modelId: String, index: Int, status: String, lastError: String?, switchAtMs: Long) {
        cached = cached.copy(activeModelId = modelId, activePriorityIndex = index, activeQuotaStatus = status, activeLastError = lastError.orEmpty(), activeSwitchAt = switchAtMs)
        scope.launch {
            context.aiDataStore.edit {
                it[keyActiveModelId] = modelId
                it[keyActivePriorityIdx] = index.toString()
                it[keyActiveQuotaStatus] = status
                it[keyActiveLastError] = lastError.orEmpty()
                it[keyActiveSwitchAt] = switchAtMs.toString()
            }
        }
    }
    fun setActiveModelQuotaStatus(status: String, exhaustedDate: String, lastError: String?) {
        cached = cached.copy(activeQuotaStatus = status, activeExhaustedDate = exhaustedDate, activeLastError = lastError.orEmpty())
        scope.launch {
            context.aiDataStore.edit {
                it[keyActiveQuotaStatus] = status
                it[keyActiveQuotaDate] = exhaustedDate
                it[keyActiveLastError] = lastError.orEmpty()
            }
        }
    }
    fun setActiveModelSuccess(nowMs: Long) {
        cached = cached.copy(activeSuccessAt = nowMs, activeLastError = "")
        scope.launch { context.aiDataStore.edit { it[keyActiveSuccessAt] = nowMs.toString(); it[keyActiveLastError] = "" } }
    }

    fun hasKey(): Boolean = getApiKey().isNotBlank()
    fun maskedSource(): String = when {
        getUserApiKey().isNotBlank() -> "Pakai API key dari pengaturan aplikasi"
        BuildConfig.GEMINI_API_KEY.isNotBlank() -> "Pakai API key dari local.properties / BuildConfig"
        else -> "Belum ada API key"
    }

    fun eligibleModels(capability: AiCapability): List<altera.edu.app.data.ai.router.ModelSpec> {
        val now = System.currentTimeMillis()
        return ModelRegistry.models.filter { spec ->
            spec.verified && spec.capabilities.contains(capability) && cached.enabledModels.contains(spec.id) && run {
                val st = getRuntime(spec.id)
                st.available && st.cooldownUntilEpochMs <= now && (spec.quota.rpd <= 0 || st.estimatedRequestsToday < spec.quota.rpd)
            }
        }
    }

    companion object {
        private const val TAG = "AiSettingsStore"
        const val AUTO = "auto"
        fun defaultEnabled(): Set<String> = ModelRegistry.models.filter { it.enabledByDefault && it.verified }.map { it.id }.toSet()
        private fun todayKey(): String = LocalDate.now().toString()
    }
}
