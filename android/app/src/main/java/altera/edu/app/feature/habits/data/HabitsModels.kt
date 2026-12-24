package altera.edu.app.feature.habits.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Language
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

const val HABIT_QUESTION_COUNT = 5
const val HABIT_DURATION_MS = 10 * 60 * 1000L
const val HABIT_SCORE_MAX = 100

enum class HabitCategory(
    val code: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tint: Color,
    val soft: Color,
    val sourceSubtests: List<DailySubtestId>,
    val sourceLabel: String,
) {
    INDONESIAN(
        code = "INDONESIAN",
        title = "Bahasa Indonesia",
        description = "Pemahaman bacaan, gagasan utama, inferensi, dan kaidah bahasa.",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        tint = Color(0xFFDC6803),
        soft = Color(0xFFFFF6E8),
        sourceSubtests = listOf(DailySubtestId.LBI, DailySubtestId.PBM),
        sourceLabel = "LBI/PBM",
    ),
    ENGLISH(
        code = "ENGLISH",
        title = "Bahasa Inggris",
        description = "Reading comprehension, vocabulary in context, dan inferensi teks.",
        icon = Icons.Rounded.Language,
        tint = Color(0xFF0284C7),
        soft = Color(0xFFEAF6FF),
        sourceSubtests = listOf(DailySubtestId.LBE),
        sourceLabel = "LBE",
    ),
    MATHEMATICS(
        code = "MATHEMATICS",
        title = "Matematika",
        description = "Konsep kuantitatif, penalaran matematika, dan pemecahan masalah.",
        icon = Icons.Rounded.Calculate,
        tint = Color(0xFF059669),
        soft = Color(0xFFEAF7EF),
        sourceSubtests = listOf(DailySubtestId.PK, DailySubtestId.PM),
        sourceLabel = "PK/PM",
    );

    companion object {
        fun fromCode(code: String): HabitCategory? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class HabitAttemptStatus {
    READY,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun from(raw: String): HabitAttemptStatus = entries.firstOrNull { it.name == raw } ?: READY
    }
}

data class HabitMaterialSource(
    val id: Long,
    val subtestCode: String,
    val subtestTitle: String,
    val title: String,
    val topic: String,
    val summary: String,
    val contentMarkdown: String,
)

data class HabitGeneratedQuestion(
    val number: Int,
    val questionText: String,
    val options: Map<String, String>,
    val correctAnswer: String,
    val explanation: String,
    val difficulty: String,
)

data class HabitGeneratedQuiz(
    val categoryCode: String,
    val sourceMaterialIds: List<Long>,
    val questions: List<HabitGeneratedQuestion>,
)

data class HabitDaySnapshot(
    val date: String,
    val packages: List<HabitPackageEntity> = emptyList(),
    val stats: HabitStreakStatsEntity? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class HabitAttemptSnapshot(
    val pkg: HabitPackageEntity,
    val questions: List<HabitQuestionEntity>,
    val answers: Map<String, String>,
)

data class HabitCompletion(
    val packageId: String,
    val categoryCode: String,
    val packageDate: String,
    val score: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val durationSeconds: Long,
    val completedAtEpochMs: Long,
)

data class HabitScoreSummary(
    val correct: Int,
    val wrong: Int,
    val unanswered: Int,
    val total: Int,
    val score: Int,
)

data class HabitStreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val lastCompletedDate: String?,
)

class HabitGenerationException(
    val code: String,
    override val message: String,
) : Exception(message)

class HabitInvalidOutputException(message: String) : Exception(message)

class HabitOperationException(
    val code: String,
    override val message: String,
) : Exception(message)

object HabitTime {
    val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
    private val LABEL_FORMAT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))

    fun todayDate(nowMs: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(nowMs).atZone(ZONE).toLocalDate().toString()

    fun dateLabel(dateIso: String): String =
        runCatching { LocalDate.parse(dateIso).format(LABEL_FORMAT) }.getOrDefault(dateIso)

    fun formatClock(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        return String.format(Locale.US, "%02d:%02d", s / 60L, s % 60L)
    }

    fun remainingSeconds(deadlineMs: Long?, nowMs: Long): Long {
        if (deadlineMs == null) return 0L
        return ceil((deadlineMs - nowMs).coerceAtLeast(0L) / 1000.0).toLong()
    }

    fun nextDateCheckDelayMs(nowMs: Long): Long {
        val zoned = Instant.ofEpochMilli(nowMs).atZone(ZONE)
        val next = zoned.toLocalDate().plusDays(1).atTime(0, 1).atZone(ZONE)
        return (next.toInstant().toEpochMilli() - nowMs).coerceAtLeast(1000L)
    }
}

object HabitScoring {
    fun scoreQuestionResults(
        correctByQuestion: Map<String, String>,
        answers: Map<String, String>,
    ): HabitScoreSummary {
        val total = correctByQuestion.size
        var correct = 0
        var wrong = 0
        var unanswered = 0
        for ((questionId, correctAnswer) in correctByQuestion) {
            val selected = answers[questionId]?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
            when {
                selected == null -> unanswered++
                selected == correctAnswer.trim().uppercase(Locale.ROOT) -> correct++
                else -> wrong++
            }
        }
        val score = if (total == 0) 0 else (correct * HABIT_SCORE_MAX / total)
        return HabitScoreSummary(
            correct = correct,
            wrong = wrong,
            unanswered = unanswered,
            total = total,
            score = score,
        )
    }
}

object HabitStreakCalculator {
    fun calculate(completionDates: Collection<String>): HabitStreakSummary {
        val dates = completionDates
            .mapNotNull { raw -> runCatching { LocalDate.parse(raw.trim()) }.getOrNull() }
            .distinct()
            .sorted()
        if (dates.isEmpty()) return HabitStreakSummary(0, 0, null)

        var best = 1
        var run = 1
        for (i in 1 until dates.size) {
            run = if (dates[i] == dates[i - 1].plusDays(1)) run + 1 else 1
            if (run > best) best = run
        }

        var current = 1
        for (i in dates.size - 1 downTo 1) {
            if (dates[i - 1] == dates[i].minusDays(1)) current++ else break
        }

        return HabitStreakSummary(
            currentStreak = current,
            bestStreak = best,
            lastCompletedDate = dates.last().toString(),
        )
    }
}

@Serializable
data class HabitQuestionPayload(
    val question: String = "",
    val options: Map<String, String> = emptyMap(),
    val correctAnswer: String = "",
    val explanation: String = "",
    val difficulty: String = "",
)

@Serializable
data class HabitQuizPayload(
    val category: String = "",
    val questions: List<HabitQuestionPayload> = emptyList(),
)

class HabitQuizValidator(private val json: kotlinx.serialization.json.Json) {
    fun parseAndValidate(
        raw: String,
        expectedCategoryCode: String,
        expectedCategoryTitle: String,
    ): List<HabitGeneratedQuestion> {
        val withoutFence = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = withoutFence.indexOf('{')
        val end = withoutFence.lastIndexOf('}')
        if (start < 0 || end <= start) {
            throw HabitInvalidOutputException("Respons AI tidak berisi JSON yang valid.")
        }
        val payload = try {
            json.decodeFromString<HabitQuizPayload>(withoutFence.substring(start, end + 1))
        } catch (e: Exception) {
            throw HabitInvalidOutputException("Format JSON soal tidak dapat dibaca.")
        }

        val category = payload.category.trim()
        if (category.isNotBlank() &&
            !category.equals(expectedCategoryCode, ignoreCase = true) &&
            !category.equals(expectedCategoryTitle, ignoreCase = true)
        ) {
            throw HabitInvalidOutputException("Kategori soal tidak sesuai dengan permintaan.")
        }

        if (payload.questions.size != HABIT_QUESTION_COUNT) {
            throw HabitInvalidOutputException(
                "Jumlah soal harus tepat $HABIT_QUESTION_COUNT (diterima ${payload.questions.size})."
            )
        }

        val seenQuestions = mutableSetOf<String>()
        val requiredKeys = listOf("A", "B", "C", "D", "E")
        val questions = payload.questions.mapIndexed { index, item ->
            val text = item.question.trim()
            if (text.isBlank()) throw HabitInvalidOutputException("Teks soal nomor ${index + 1} kosong.")

            val normalizedText = text.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()
            if (!seenQuestions.add(normalizedText)) {
                throw HabitInvalidOutputException("Terdapat soal yang duplikat.")
            }

            val normalizedOptions = item.options.entries.associate { (key, value) ->
                key.trim().uppercase(Locale.ROOT) to value.trim()
            }
            val options = requiredKeys.associateWith { key -> normalizedOptions[key].orEmpty() }
            if (options.values.any { it.isBlank() }) {
                throw HabitInvalidOutputException("Pilihan A-E soal nomor ${index + 1} harus lengkap.")
            }
            if (options.values.distinctBy { it.lowercase(Locale.ROOT) }.size != requiredKeys.size) {
                throw HabitInvalidOutputException("Pilihan jawaban soal nomor ${index + 1} harus berbeda.")
            }

            val correct = item.correctAnswer.trim().uppercase(Locale.ROOT)
            if (correct !in requiredKeys) {
                throw HabitInvalidOutputException("Jawaban benar soal nomor ${index + 1} harus A-E.")
            }

            val explanation = item.explanation.trim()
            if (explanation.isBlank()) {
                throw HabitInvalidOutputException("Penjelasan soal nomor ${index + 1} kosong.")
            }

            val difficulty = normalizeDifficulty(item.difficulty, index + 1)

            HabitGeneratedQuestion(
                number = index + 1,
                questionText = text,
                options = options,
                correctAnswer = correct,
                explanation = explanation,
                difficulty = difficulty,
            )
        }

        if (questions.map { it.difficulty }.distinct().size < 2) {
            throw HabitInvalidOutputException("Tingkat kesulitan soal harus bervariasi.")
        }

        return questions
    }

    private fun normalizeDifficulty(raw: String, number: Int): String {
        val value = raw.trim().uppercase(Locale.ROOT)
        if (value.isBlank()) {
            throw HabitInvalidOutputException("Tingkat kesulitan soal nomor $number kosong.")
        }
        return when {
            value in setOf("MUDAH", "EASY", "RENDAH") -> "MUDAH"
            value in setOf("SEDANG", "MEDIUM", "MENENGAH") -> "SEDANG"
            value in setOf("SULIT", "HARD", "TINGGI") -> "SULIT"
            else -> throw HabitInvalidOutputException("Tingkat kesulitan soal nomor $number tidak dikenali.")
        }
    }
}

object HabitPromptBuilder {
    private const val MAX_MATERIAL_CHARS_PER_SOURCE = 6000
    private const val MAX_TOTAL_MATERIAL_CHARS = 11000

    fun buildUserPrompt(
        category: HabitCategory,
        dateIso: String,
        materials: List<HabitMaterialSource>,
    ): String = buildString {
        append("Buat paket latihan harian UTBK/SNBT untuk fitur Habits ALTERA.\n")
        append("Kategori: ${category.title} (kode: ${category.code}).\n")
        append("Tanggal (Asia/Jakarta): $dateIso.\n")
        append("Sumber materi Learning yang relevan: ${category.sourceLabel}.\n\n")
        append("Materi Learning berikut adalah sumber utama dan acuan kebenaran soal:\n\n")

        var remaining = MAX_TOTAL_MATERIAL_CHARS
        materials.forEachIndexed { index, material ->
            val budget = minOf(MAX_MATERIAL_CHARS_PER_SOURCE, remaining)
            if (budget > 0) {
                val excerpt = material.contentMarkdown.take(budget)
                append("[MATERI ${index + 1}]\n")
                append("sourceMaterialId: ${material.id}\n")
                append("subtes: ${material.subtestCode} - ${material.subtestTitle}\n")
                append("judul: ${material.title}\n")
                append("topik: ${material.topic}\n")
                if (material.summary.isNotBlank()) append("ringkasan: ${material.summary}\n")
                append("isi:\n$excerpt\n")
                append("[/MATERI ${index + 1}]\n\n")
                remaining -= excerpt.length
            }
        }

        append("ATURAN WAJIB:\n")
        append("1. Buat TEPAT 5 soal pilihan ganda bergaya UTBK/SNBT berdasarkan materi di atas. Jangan memakai materi di luar yang diberikan.\n")
        append("2. Setiap soal wajib memiliki pertanyaan, lima pilihan A, B, C, D, E yang semuanya terisi dan saling berbeda, satu jawaban benar yang jelas, penjelasan yang sesuai materi, dan tingkat kesulitan.\n")
        append("3. Uji pemahaman dan penalaran (bukan hafalan). Distraktor harus masuk akal. Jangan membuat soal duplikat atau sekadar mengganti angka dari soal lain.\n")
        append("4. Gunakan bahasa Indonesia yang jelas dan natural. Untuk kategori Bahasa Inggris, teks/istilah boleh berbahasa Inggris sesuai konteks materi, penjelasan tetap Bahasa Indonesia.\n")
        append("5. Tingkat kesulitan wajib bervariasi: gunakan minimal dua tingkat berbeda di antara MUDAH, SEDANG, SULIT.\n")
        append("6. Jika beberapa materi tersedia, pilih bagian yang paling relevan untuk kelima soal.\n")
        append("7. Balas HANYA JSON valid tanpa Markdown, code fence, komentar, atau teks lain.\n\n")
        append("Skema JSON:\n")
        append("""{"category":"${category.code}","sourceMaterialIds":[${materials.joinToString(",") { it.id.toString() }}],"questions":[{"question":"...","options":{"A":"...","B":"...","C":"...","D":"...","E":"..."},"correctAnswer":"A","explanation":"...","difficulty":"SEDANG"}]}""")
        append("\n")
    }
}
