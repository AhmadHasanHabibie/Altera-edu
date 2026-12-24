package altera.edu.app.feature.learning

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import kotlinx.serialization.Serializable
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology

enum class LearningMode(val label: String, val desc: String) {
    FUNDAMENTAL("Fundamental", "Mulai dari dasar dengan penjelasan bertahap dan contoh yang membimbing."),
    AKSELERASI("Akselerasi", "Lebih ringkas dan mendalam, fokus strategi dan tantangan penalaran.")
}

enum class GenerationStatus(val label: String) {
    BELUM_DIBUAT("Belum dibuat"),
    MENUNGGU("Menunggu"),
    SEDANG_DIBUAT("Sedang disiapkan"),
    VALIDASI("Divalidasi"),
    SELESAI("Siap dipelajari"),
    GAGAL("Gagal")
}

data class SubjectConfig(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val tint: Color,
    val soft: Color,
    val questionCount: Int,
    val durationMinutes: Int,
)

object LearningConfig {
    const val TARGET_YEAR = 2026
    val subjects = listOf(
        SubjectConfig("PU", "PU", "Penalaran Umum", "Logika, pola, dan penalaran analitis.", Icons.Rounded.Psychology, Color(0xFF2563EB), Color(0xFFEAF2FF), 30, 30),
        SubjectConfig("PPU", "PPU", "Pengetahuan & Pemahaman Umum", "Pemahaman bacaan dan pengetahuan umum.", Icons.Rounded.MenuBook, Color(0xFF0F766E), Color(0xFFEAF9F6), 20, 15),
        SubjectConfig("PBM", "PBM", "Pemahaman Bacaan & Menulis", "Kaidah bahasa, ejaan, dan makna teks.", Icons.Rounded.AutoStories, Color(0xFF7C3AED), Color(0xFFF2EEFF), 20, 25),
        SubjectConfig("PK", "PK", "Pengetahuan Kuantitatif", "Konsep hitung dan pemecahan masalah angka.", Icons.Rounded.Calculate, Color(0xFF059669), Color(0xFFEAF7EF), 15, 20),
        SubjectConfig("LBI", "LBI", "Literasi Bahasa Indonesia", "Memahami dan mengevaluasi teks berbahasa Indonesia.", Icons.Rounded.Language, Color(0xFFDC6803), Color(0xFFFFF6E8), 30, 42),
        SubjectConfig("LBE", "LBE", "Literasi Bahasa Inggris", "Memahami teks dan makna dalam bahasa Inggris.", Icons.Rounded.Extension, Color(0xFF0284C7), Color(0xFFEAF6FF), 20, 30),
        SubjectConfig("PM", "PM", "Penalaran Matematika", "Penalaran matematis untuk masalah kontekstual.", Icons.Rounded.Functions, Color(0xFF4F46E5), Color(0xFFEEF2FF), 20, 37),
    )
    fun byId(id: String) = subjects.firstOrNull { it.id == id } ?: subjects.first()
}

data class LearningMaterial(
    val title: String,
    val goal: String,
    val explanation: String,
    val exampleTitle: String,
    val exampleQuestion: String,
    val exampleSolution: String,
    val keyPoints: List<String>,
    val summary: String,
)

data class LearningQuestionModel(
    val id: String,
    val number: Int,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val difficulty: String = "sedang",
)

data class SubjectLearningContent(
    val subjectId: String,
    val fundamental: LearningMaterial,
    val acceleration: LearningMaterial,
    val questions: List<LearningQuestionModel>,
)

data class SubjectUiState(
    val config: SubjectConfig,
    val status: GenerationStatus = GenerationStatus.SELESAI,
    val materialRead: Boolean = false,
    val lastScore: Int? = null,
    val lastPercent: Int? = null,
)

data class QuizAnswerState(
    val questionId: String,
    val selectedIndex: Int? = null,
)

data class QuizResult(
    val subjectId: String,
    val subjectName: String,
    val mode: LearningMode,
    val total: Int,
    val correct: Int,
    val wrong: Int,
    val unanswered: Int,
    val score: Int,
    val percent: Int,
    val durationSeconds: Long,
    val answers: List<QuizAnswerState>,
)
