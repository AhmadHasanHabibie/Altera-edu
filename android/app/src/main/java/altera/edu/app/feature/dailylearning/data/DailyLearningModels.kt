package altera.edu.app.feature.dailylearning.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class DailySubtestId(val code: String, val title: String, val shortDesc: String, val icon: ImageVector, val tint: Color, val soft: Color) {
    PU("PU", "Penalaran Umum", "Logika, pola, dan penalaran analitis.", Icons.Rounded.Psychology, Color(0xFF2563EB), Color(0xFFEAF2FF)),
    PPU("PPU", "Pengetahuan dan Pemahaman Umum", "Makna kata, konteks, dan pemahaman umum.", Icons.Rounded.MenuBook, Color(0xFF0F766E), Color(0xFFEAF9F6)),
    PBM("PBM", "Pemahaman Bacaan dan Menulis", "Kaidah bahasa, struktur paragraf, dan penulisan.", Icons.Rounded.AutoStories, Color(0xFF7C3AED), Color(0xFFF2EEFF)),
    PK("PK", "Pengetahuan Kuantitatif", "Konsep hitung dan pemecahan masalah angka.", Icons.Rounded.Calculate, Color(0xFF059669), Color(0xFFEAF7EF)),
    LBI("LBI", "Literasi Bahasa Indonesia", "Memahami dan mengevaluasi teks berbahasa Indonesia.", Icons.Rounded.Language, Color(0xFFDC6803), Color(0xFFFFF6E8)),
    LBE("LBE", "Literasi Bahasa Inggris", "Memahami teks dan makna dalam bahasa Inggris.", Icons.Rounded.Extension, Color(0xFF0284C7), Color(0xFFEAF6FF)),
    PM("PM", "Penalaran Matematika", "Penalaran matematis untuk masalah kontekstual.", Icons.Rounded.Functions, Color(0xFF4F46E5), Color(0xFFEEF2FF));

    companion object {
        fun fromCode(code: String): DailySubtestId = entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PU
        val ordered: List<DailySubtestId> = listOf(PU, PPU, PBM, PK, LBI, LBE, PM)
    }
}

enum class DailyMaterialStatus(val label: String) {
    BELUM_ADA("Belum tersedia"),
    MENUNGGU("Menunggu"),
    SEDANG_DISIAPKAN("Sedang menyiapkan materi"),
    SIAP("Materi siap dibaca"),
    GAGAL("Gagal dibuat")
}

/**
 * Single source of truth for what the Learning screens should render.
 * Avoids the previous mix of conflicting loading booleans.
 */
enum class LearningContentPhase {
    INITIAL_LOADING,
    GENERATING,
    READY,
    EMPTY,
    FAILED,
}

enum class AdditionalMaterialStatus(val label: String) {
    GENERATING("Sedang dibuat"),
    PREVIEW_READY("Pratinjau siap"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
    FAILED("Gagal")
}

data class DailyMaterialUi(
    val id: Long = 0L,
    val subtestId: DailySubtestId,
    val title: String,
    val topic: String,
    val contentMarkdown: String,
    val summary: String,
    val learningObjectives: List<String>,
    val createdAtEpochMs: Long,
    val materialDate: String, // yyyy-MM-dd Asia/Jakarta
    val status: DailyMaterialStatus,
    val modelUsed: String?,
    val estimatedReadingMinutes: Int
)

data class AdditionalMaterialUi(
    val id: Long = 0L,
    val parentMaterialId: Long,
    val subtestId: DailySubtestId,
    val title: String,
    val contentMarkdown: String,
    val createdAtEpochMs: Long,
    val status: AdditionalMaterialStatus
)

data class DailyLibraryUiState(
    val dateLabel: String = "",
    val materialDate: String = "",
    val items: List<DailyMaterialUi> = emptyList(),
    val isLoading: Boolean = true,
    val generatingCount: Int = 0
)

data class DailyGeneratedMaterial(
    val title: String,
    val topic: String,
    val learningObjectives: List<String>,
    val estimatedReadingMinutes: Int,
    val contentMarkdown: String,
    val summary: String,
    val modelUsed: String? = null
)

/**
 * Builds the dynamic context sent to the global ALTERA assistant when the user
 * opens the assistant from a Learning screen. Kept intentionally compact so the
 * model gets the subtest, active material title and the relevant content.
 */
fun DailyMaterialUi.toTutorContext(maxContentChars: Int = 12_000): String = buildString {
    append("Konteks aplikasi ALTERA (Learning Harian UTBK).\n")
    append("currentScreen: LEARNING\n")
    append("currentSubtestId: ").append(subtestId.code).append('\n')
    append("currentSubtestName: ").append(subtestId.title).append('\n')
    append("currentMaterialTitle: ").append(title).append('\n')
    append("currentMaterialTopic: ").append(topic).append('\n')
    if (learningObjectives.isNotEmpty()) {
        append("learningObjectives: ").append(learningObjectives.joinToString(" | ")).append('\n')
    }
    append("\nMateri aktif (isi relevan):\n")
    append(contentMarkdown.take(maxContentChars))
    append("\n\nInstruksi: Bantu pengguna memahami materi subtes ini secara mendalam. ")
    append("Prioritaskan konteks materi aktif. Jawab pertanyaan langsung dan jelas dalam Bahasa Indonesia. ")
    append("Jangan menganggap setiap pesan sebagai permintaan membuat materi baru kecuali diminta.")
}
