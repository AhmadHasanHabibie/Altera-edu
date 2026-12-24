package altera.edu.app.data.ai.router

import kotlinx.serialization.Serializable

enum class AiCapability { TEXT, IMAGE, DOCUMENT_TEXT }

data class ModelQuota(
    val rpm: Int,
    val tpm: Int,
    val rpd: Int,
)

data class ModelSpec(
    val id: String,
    val displayName: String,
    val provider: String = "gemini",
    val capabilities: Set<AiCapability>,
    val quota: ModelQuota,
    val contextWindowTokens: Int = 1_048_576,
    val maxOutputTokens: Int = 65_536,
    val enabledByDefault: Boolean = true,
    val verified: Boolean = true,
    val notes: String = "",
)

@Serializable
data class ModelRuntimeState(
    val cooldownUntilEpochMs: Long = 0L,
    val lastSuccessEpochMs: Long = 0L,
    val estimatedRequestsToday: Int = 0,
    val estimatedInputTokensToday: Int = 0,
    val estimatedOutputTokensToday: Int = 0,
    val lastRpdResetDay: String = "",
    val lastError: String? = null,
    val available: Boolean = true,
)

object ModelRegistry {
    // Absolute priority (per patch): 1) Gemini 3.5 Flash Lite,2) Gemini 3.1 Flash Lite,3) Gemma 4 26B,4) Gemma 4 31B,
    // 5) Gemini 3.8 Flash,6) Gemini 4 Hydrogen,7) Gemini 3.6 Flash,8) Gemini 3 Flash.
    // IDs unverified => verified=false, disabled. Gemma only after verified tests.
    val models: List<ModelSpec> = listOf(
        ModelSpec(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash Lite",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 15, tpm = 250_000, rpd = 500),
            notes = "Priority 1."
        ),
        ModelSpec(
            id = "gemini-3.1-flash-lite",
            displayName = "Gemini 3.1 Flash Lite",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 15, tpm = 250_000, rpd = 500),
            notes = "Priority 2."
        ),
        ModelSpec(
            id = "gemma-4-26b-a4b-it",
            displayName = "Gemma 4 26B A4B IT",
            capabilities = setOf(AiCapability.TEXT),
            quota = ModelQuota(rpm = 30, tpm = 16_000, rpd = 14_400),
            enabledByDefault = false,
            verified = false,
            notes = "Priority 3. Unverified generateContent/Free Tier; disabled until tested."
        ),
        ModelSpec(
            id = "gemma-4-31b-it",
            displayName = "Gemma 4 31B IT",
            capabilities = setOf(AiCapability.TEXT),
            quota = ModelQuota(rpm = 30, tpm = 16_000, rpd = 14_400),
            enabledByDefault = false,
            verified = false,
            notes = "Priority 4. Unverified; disabled until tested."
        ),
        ModelSpec(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 5, tpm = 250_000, rpd = 20),
            notes = "Priority 5."
        ),
        ModelSpec(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 5, tpm = 250_000, rpd = 20),
            enabledByDefault = false,
            verified = false,
            notes = "Priority 6. Unverified API ID; disabled until confirmed."
        ),
        ModelSpec(
            id = "gemini-3.6-flash",
            displayName = "Gemini 3.6 Flash",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 5, tpm = 250_000, rpd = 20),
            enabledByDefault = false,
            verified = false,
            notes = "Priority 7. Verify API ID/availability; disabled until confirmed."
        ),
        ModelSpec(
            id = "gemini-3-flash",
            displayName = "Gemini 3 Flash",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.DOCUMENT_TEXT),
            quota = ModelQuota(rpm = 5, tpm = 250_000, rpd = 20),
            enabledByDefault = false,
            verified = false,
            notes = "Priority 8. API ID unverified; disabled until confirmed."
        ),
    )

    val byId: Map<String, ModelSpec> = models.associateBy { it.id }

    fun defaultsForTextOnly(): List<String> = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-4-hydrogen",
    )

    fun defaultsForImage(): List<String> = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-4-hydrogen",
    )
}
