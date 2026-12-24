package altera.edu.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---- Gemini REST models ----

@Serializable
data class GeminiGenerateContentRequest(
    val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null,
)

@Serializable
data class GeminiInlineData(
    val mimeType: String,
    val data: String, // base64
)

@Serializable
data class GeminiGenerationConfig(
    val temperature: Double? = null,
    val topP: Double? = null,
    val maxOutputTokens: Int? = null,
    val responseMimeType: String? = null,
    @SerialName("response_schema")
    val responseSchema: kotlinx.serialization.json.JsonObject? = null,
)

@Serializable
data class GeminiGenerateContentResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val promptFeedback: GeminiPromptFeedback? = null,
    val error: GeminiError? = null,
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null,
)

@Serializable
data class GeminiPromptFeedback(
    val blockReason: String? = null,
)

@Serializable
data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)

// ---- App-level AI DTOs (kept for DB/UI compatibility) ----

@Serializable
data class SourceRefDto(
    val chunkId: String = "",
    val page: Int? = null,
)

@Serializable
data class ContentChunkDto(
    val chunkId: String,
    val page: Int? = null,
    val text: String,
)

@Serializable
data class SummarySectionDto(
    val title: String = "",
    val bullets: List<String> = emptyList(),
)

@Serializable
data class SummaryDto(
    val mode: String = "",
    val sections: List<SummarySectionDto> = emptyList(),
)

@Serializable
data class SummarizeResponseDto(
    val summary: SummaryDto? = null,
    val providerUsed: String = "",
    val model: String = "",
    val warnings: List<String> = emptyList(),
)

@Serializable
data class QuestionDto(
    val type: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val answer: String = "",
    val explanation: String = "",
    val sourceRefs: List<SourceRefDto> = emptyList(),
)

@Serializable
data class GenerateQuestionsResponseDto(
    val questions: List<QuestionDto> = emptyList(),
    val providerUsed: String = "",
    val model: String = "",
    val warnings: List<String> = emptyList(),
)

@Serializable
data class FlashcardDto(
    val front: String = "",
    val back: String = "",
    val sourceRefs: List<SourceRefDto> = emptyList(),
)

@Serializable
data class GenerateFlashcardsResponseDto(
    val flashcards: List<FlashcardDto> = emptyList(),
    val providerUsed: String = "",
    val model: String = "",
    val warnings: List<String> = emptyList(),
)

@Serializable
data class ChatTurnDto(
    val role: String,
    val content: String,
)

@Serializable
data class TutorChatResponseDto(
    val reply: String = "",
    val citations: List<SourceRefDto> = emptyList(),
    val sourceMode: String = "",
    val providerUsed: String = "",
    val model: String = "",
    val warnings: List<String> = emptyList(),
)
