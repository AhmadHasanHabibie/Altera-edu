package altera.edu.app.core.network

import kotlinx.serialization.Serializable

@Serializable
data class LearningMaterialDto(
    val title: String = "",
    val goal: String = "",
    val explanation: String = "",
    val exampleTitle: String = "",
    val exampleQuestion: String = "",
    val exampleSolution: String = "",
    val keyPoints: List<String> = emptyList(),
    val summary: String = "",
)

@Serializable
data class LearningQuestionDto(
    val number: Int = 0,
    val text: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val difficulty: String = "sedang",
)

@Serializable
data class GenerateLearningContentResponseDto(
    val fundamental: LearningMaterialDto = LearningMaterialDto(),
    val acceleration: LearningMaterialDto = LearningMaterialDto(),
    val questions: List<LearningQuestionDto> = emptyList(),
)
