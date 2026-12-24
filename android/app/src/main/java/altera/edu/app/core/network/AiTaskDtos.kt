package altera.edu.app.core.network

import kotlinx.serialization.Serializable

@Serializable
data class AiTaskDraftDto(
    val title: String = "",
    val detail: String = "",
    val subtest: String = "PU",
    val dueDateIso: String? = null,
    val durationMinutes: Int = 30,
)

@Serializable
data class GenerateTasksResponseDto(
    val tasks: List<AiTaskDraftDto> = emptyList(),
    val needsClarification: String? = null,
)
