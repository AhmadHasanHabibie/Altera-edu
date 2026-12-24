package altera.edu.app.feature.tryout.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.roundToInt

const val TRYOUT_TARGET_YEAR = 2027
const val TRYOUT_TOTAL_QUESTIONS = 160
const val TRYOUT_TOTAL_DURATION_MS = 195L * 60L * 1000L
const val TRYOUT_DEFAULT_BATCH_SIZE = 10
const val TRYOUT_MAX_BATCH_ATTEMPTS = 2
const val TRYOUT_SCORE_MIN = 200
const val TRYOUT_SCORE_MAX = 1000
const val TRYOUT_SCORE_SCALE_MAX = TRYOUT_SCORE_MAX

enum class TryoutQuestionLanguage {
    INDONESIAN,
    ENGLISH,
}

data class TryoutDurationConfig(
    val totalDurationMs: Long = TRYOUT_TOTAL_DURATION_MS,
    // Official SNPMB 2027 information currently only confirms the 195-minute
    // total. Per-subtest limits can be added later without changing sessions.
    val subtestDurationMs: Map<String, Long> = emptyMap(),
)

object TryoutConfig {
    val duration: TryoutDurationConfig = TryoutDurationConfig()
}

enum class TryoutGroup(val label: String) {
    TPS("Tes Potensi Skolastik"),
    LITERASI("Tes Literasi"),
}

enum class TryoutSubtest(
    val code: String,
    val title: String,
    val description: String,
    val group: TryoutGroup,
    val questionCount: Int,
    val sourceSubtestCodes: List<String>,
    val sourceLabel: String,
    val icon: ImageVector,
    val tint: Color,
    val soft: Color,
    val batchBriefs: List<String>,
    val language: TryoutQuestionLanguage,
) {
    PU(
        code = "PU",
        title = "Penalaran Umum",
        description = "Penalaran induktif, deduktif, dan kuantitatif.",
        group = TryoutGroup.TPS,
        questionCount = 30,
        sourceSubtestCodes = listOf("PU"),
        sourceLabel = "PU",
        icon = Icons.Rounded.Psychology,
        tint = Color(0xFF2563EB),
        soft = Color(0xFFEAF2FF),
        batchBriefs = listOf(
            "Penalaran induktif: pola, analogi, klasifikasi, dan penarikan simpulan umum dari informasi.",
            "Penalaran deduktif: premis, implikasi, kontraposisi, asumsi, dan simpulan yang pasti benar.",
            "Penalaran kuantitatif: analisis pola angka, relasi kuantitatif, perbandingan, dan pemecahan masalah berbasis data.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    ),
    PPU(
        code = "PPU",
        title = "Pengetahuan dan Pemahaman Umum",
        description = "Makna kata, istilah, konteks, dan penalaran kebahasaan.",
        group = TryoutGroup.TPS,
        questionCount = 20,
        sourceSubtestCodes = listOf("PPU"),
        sourceLabel = "PPU",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        tint = Color(0xFF0F766E),
        soft = Color(0xFFEAF9F6),
        batchBriefs = listOf(
            "Makna kata dalam konteks, hubungan antarkata, pemahaman istilah, dan penalaran kebahasaan.",
            "Pemahaman informasi dan konteks: gagasan, hubungan antarinformasi, serta inferensi kebahasaan.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    ),
    PBM(
        code = "PBM",
        title = "Pemahaman Bacaan dan Menulis",
        description = "Kalimat efektif, kepaduan paragraf, ejaan, dan penyuntingan teks.",
        group = TryoutGroup.TPS,
        questionCount = 20,
        sourceSubtestCodes = listOf("PBM"),
        sourceLabel = "PBM",
        icon = Icons.Rounded.AutoStories,
        tint = Color(0xFF7C3AED),
        soft = Color(0xFFF2EEFF),
        batchBriefs = listOf(
            "Kalimat efektif, kepaduan paragraf, kohesi, koherensi, dan perbaikan struktur teks.",
            "Ejaan dan tanda baca, pemilihan kata, penyuntingan teks, serta perbaikan kalimat tidak efektif.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    ),
    PK(
        code = "PK",
        title = "Pengetahuan Kuantitatif",
        description = "Bilangan, aljabar, geometri, statistika, dan peluang.",
        group = TryoutGroup.TPS,
        questionCount = 20,
        sourceSubtestCodes = listOf("PK"),
        sourceLabel = "PK",
        icon = Icons.Rounded.Calculate,
        tint = Color(0xFF059669),
        soft = Color(0xFFEAF7EF),
        batchBriefs = listOf(
            "Bilangan dan operasi, aljabar, perbandingan kuantitatif, dan penyelesaian persamaan.",
            "Geometri, statistika, peluang, serta analisis data kuantitatif.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    ),
    LBI(
        code = "LBI",
        title = "Literasi Bahasa Indonesia",
        description = "Pemahaman teks berbahasa Indonesia, interpretasi data, dan evaluasi informasi.",
        group = TryoutGroup.LITERASI,
        questionCount = 30,
        sourceSubtestCodes = listOf("LBI"),
        sourceLabel = "LBI",
        icon = Icons.Rounded.Science,
        tint = Color(0xFFDC6803),
        soft = Color(0xFFFFF6E8),
        batchBriefs = listOf(
            "Pemahaman teks berbahasa Indonesia, gagasan utama, dan interpretasi data atau grafik.",
            "Hubungan sebab-akibat, inferensi, serta evaluasi pernyataan berdasarkan stimulus.",
            "Analisis informasi dan literasi dalam konteks kehidupan sehari-hari.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    ),
    LBE(
        code = "LBE",
        title = "Literasi Bahasa Inggris",
        description = "Ide pokok, inferensi, kosakata kontekstual, tujuan penulis, dan nada dalam teks Bahasa Inggris.",
        group = TryoutGroup.LITERASI,
        questionCount = 20,
        sourceSubtestCodes = listOf("LBE"),
        sourceLabel = "LBE",
        icon = Icons.Rounded.Language,
        tint = Color(0xFF0284C7),
        soft = Color(0xFFEAF6FF),
        batchBriefs = listOf(
            "Ide pokok, detail pendukung, kosakata dalam konteks, dan interpretasi teks Bahasa Inggris.",
            "Inferensi, tujuan penulis, nada, sikap penulis, dan analisis argumen dalam teks Bahasa Inggris.",
        ),
        language = TryoutQuestionLanguage.ENGLISH,
    ),
    PM(
        code = "PM",
        title = "Penalaran Matematika",
        description = "Matematika kontekstual, tabel dan grafik, pemodelan, serta analisis kuantitatif.",
        group = TryoutGroup.LITERASI,
        questionCount = 20,
        sourceSubtestCodes = listOf("PM"),
        sourceLabel = "PM",
        icon = Icons.Rounded.Functions,
        tint = Color(0xFF4F46E5),
        soft = Color(0xFFEEF2FF),
        batchBriefs = listOf(
            "Matematika dalam konteks kehidupan nyata, interpretasi tabel dan grafik, serta pemodelan matematika.",
            "Perbandingan, aljabar kontekstual, dan analisis kuantitatif dalam situasi nyata.",
        ),
        language = TryoutQuestionLanguage.INDONESIAN,
    );

    val batchSize: Int get() = TRYOUT_DEFAULT_BATCH_SIZE
    val batchCount: Int get() = (questionCount + batchSize - 1) / batchSize
    val examStartOrder: Int get() = entries.take(ordinal).sumOf { it.questionCount }

    val usesEnglish: Boolean get() = language == TryoutQuestionLanguage.ENGLISH

    companion object {
        val ordered: List<TryoutSubtest> = entries.toList()

        fun fromCode(code: String): TryoutSubtest? {
            val normalized = code.trim()
            if (normalized.equals("LIP", ignoreCase = true)) return LBI
            return entries.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
        }
    }
}

enum class TryoutPackageStatus {
    NOT_GENERATED,
    GENERATING,
    READY,
    FAILED,
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun from(raw: String?): TryoutPackageStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_GENERATED
    }
}

enum class TryoutSessionStatus {
    IN_PROGRESS,
    COMPLETED;

    companion object {
        fun from(raw: String?): TryoutSessionStatus =
            entries.firstOrNull { it.name == raw } ?: IN_PROGRESS
    }
}

enum class TryoutCompletionReason {
    MANUAL,
    TIME_EXPIRED
}

enum class TryoutQuestionType {
    SINGLE_CHOICE,
    COMPLEX_MULTIPLE_CHOICE,
    TRUE_FALSE_TABLE,
    SHORT_ANSWER;

    companion object {
        fun fromRaw(raw: String): TryoutQuestionType? {
            val key = raw.trim().uppercase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_')
            return when (key) {
                "SINGLE_CHOICE", "PILIHAN_GANDA", "PILIHAN_GANDA_TUNGGAL" -> SINGLE_CHOICE
                "COMPLEX_MULTIPLE_CHOICE", "PILIHAN_GANDA_KOMPLEKS", "MULTIPLE_CHOICE", "MULTI_SELECT" -> COMPLEX_MULTIPLE_CHOICE
                "TRUE_FALSE_TABLE", "BENAR_SALAH", "BENAR_SALAH_TABEL", "TRUE_FALSE" -> TRUE_FALSE_TABLE
                "SHORT_ANSWER", "ISIAN_SINGKAT", "ISIAN" -> SHORT_ANSWER
                else -> null
            }
        }
    }
}

data class TryoutMaterialSource(
    val id: Long,
    val subtestCode: String,
    val subtestTitle: String,
    val title: String,
    val topic: String,
    val summary: String,
    val contentMarkdown: String,
)

data class TryoutBatchRequest(
    val subtest: TryoutSubtest,
    val batchIndex: Int,
    val batchCount: Int,
    val batchSize: Int,
    val startNumber: Int,
    val dateIso: String,
    val materials: List<TryoutMaterialSource>,
    val existingQuestionTexts: List<String>,
)

@Serializable
data class TryoutStatementPayload(
    val text: String = "",
    val answer: Boolean? = null,
)

@Serializable
data class TryoutQuestionPayload(
    val type: String = "",
    val stimulus: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val statements: List<TryoutStatementPayload> = emptyList(),
    val correctAnswers: List<String> = emptyList(),
    val explanation: String = "",
    val difficulty: String = "",
    val difficultyB: Double? = null,
    val discriminationA: Double? = null,
)

@Serializable
data class TryoutBatchPayload(
    val subtestCode: String = "",
    val questions: List<TryoutQuestionPayload> = emptyList(),
)

data class TryoutGeneratedQuestion(
    val numberInSubtest: Int,
    val type: TryoutQuestionType,
    val stimulus: String,
    val questionText: String,
    val options: List<String>,
    val statements: List<TryoutStatementPayload>,
    val correctAnswers: List<String>,
    val explanation: String,
    val difficultyLabel: String,
    val difficultyB: Double,
    val discriminationA: Double,
    val parameterSource: String = TryoutIrtParameters.SOURCE_SIMULATED,
)

data class TryoutGeneratedBatch(
    val subtestCode: String,
    val questions: List<TryoutGeneratedQuestion>,
    val sourceMaterialIds: List<Long>,
)

data class TryoutQuestionModel(
    val questionId: String,
    val packageId: String,
    val subtestCode: String,
    val type: TryoutQuestionType,
    val numberInSubtest: Int,
    val examOrder: Int,
    val stimulus: String,
    val questionText: String,
    val options: List<String>,
    val statements: List<TryoutStatementPayload>,
    val correctAnswers: List<String>,
    val explanation: String,
    val difficultyLabel: String,
    val difficultyB: Double,
    val discriminationA: Double,
    val parameterSource: String = TryoutIrtParameters.SOURCE_SIMULATED,
)

data class TryoutExamQuestion(
    val questionId: String,
    val packageId: String,
    val subtestCode: String,
    val type: TryoutQuestionType,
    val numberInSubtest: Int,
    val examOrder: Int,
    val stimulus: String,
    val questionText: String,
    val options: List<String>,
    val statementTexts: List<String>,
)

data class TryoutHomeSnapshot(
    val date: String,
    val packages: List<TryoutPackageEntity> = emptyList(),
    val session: TryoutSessionEntity? = null,
    val sessionScore: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class TryoutExamSnapshot(
    val session: TryoutSessionEntity,
    val questions: List<TryoutExamQuestion>,
    val answers: Map<String, String?>,
    val violationCount: Int,
)

data class TryoutResultRecord(
    val session: TryoutSessionEntity?,
    val result: TryoutResultSnapshot?,
)

class TryoutGenerationException(
    val code: String,
    override val message: String,
) : Exception(message)

class TryoutOperationException(
    val code: String,
    override val message: String,
) : Exception(message)

class TryoutInvalidOutputException(message: String) : Exception(message)

object TryoutTime {
    val ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
    private val LABEL_FORMAT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))

    fun todayDate(nowMs: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(nowMs).atZone(ZONE).toLocalDate().toString()

    fun dateLabel(dateIso: String): String =
        runCatching { LocalDate.parse(dateIso).format(LABEL_FORMAT) }.getOrDefault(dateIso)

    fun remainingSeconds(deadlineMs: Long, nowMs: Long): Long =
        ceil((deadlineMs - nowMs).coerceAtLeast(0L) / 1000.0).toLong()

    fun formatHms(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val minutes = (s % 3600L) / 60L
        val seconds = s % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatDurationSummary(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val minutes = (s % 3600L) / 60L
        return when {
            hours > 0 -> "${hours}j ${minutes}m"
            minutes > 0 -> "${minutes}m ${s % 60L}d"
            else -> "${s}d"
        }
    }
}

object TryoutAnswerCodec {
    private val validKeys = setOf("A", "B", "C", "D", "E")

    fun normalizeShort(raw: String): String {
        val normalized = raw.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        return if (Regex("^[+-]?\\d+,\\d+$").matches(normalized)) {
            normalized.replace(',', '.')
        } else {
            normalized
        }
    }

    fun parseComplex(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.trim()
            .removePrefix("[")
            .removeSuffix("]")
            .split(',')
            .map { it.trim().trim('"', '\'').uppercase(Locale.ROOT) }
            .filter { it in validKeys }
            .toSet()
    }

    fun encodeComplex(keys: Collection<String>): String {
        val clean = keys.map { it.trim().uppercase(Locale.ROOT) }
            .filter { it in validKeys }
            .distinct()
            .sorted()
        return clean.joinToString(prefix = "[", postfix = "]", separator = ",") { "\"$it\"" }
    }

    fun parseTrueFalse(raw: String?, expectedSize: Int): List<Boolean?> {
        if (expectedSize <= 0) return emptyList()
        val parsed = raw.orEmpty()
            .trim()
            .removePrefix("[")
            .removeSuffix("]")
            .split(',')
            .map { token ->
                when (token.trim().trim('"', '\'').lowercase(Locale.ROOT)) {
                    "true" -> true
                    "false" -> false
                    else -> null
                }
            }
        return List(expectedSize) { index -> parsed.getOrNull(index) }
    }

    fun encodeTrueFalse(values: List<Boolean?>): String =
        values.joinToString(prefix = "[", postfix = "]", separator = ",") { value ->
            value?.toString() ?: "null"
        }
}

object TryoutAnswerEvaluator {
    fun isAnswered(type: TryoutQuestionType, selectedAnswer: String?): Boolean {
        if (selectedAnswer.isNullOrBlank()) return false
        return when (type) {
            TryoutQuestionType.SINGLE_CHOICE -> {
                selectedAnswer.trim().uppercase(Locale.ROOT) in setOf("A", "B", "C", "D", "E")
            }
            TryoutQuestionType.COMPLEX_MULTIPLE_CHOICE -> TryoutAnswerCodec.parseComplex(selectedAnswer).isNotEmpty()
            TryoutQuestionType.TRUE_FALSE_TABLE -> {
                val lower = selectedAnswer.lowercase(Locale.ROOT)
                lower.contains("true") || lower.contains("false")
            }
            TryoutQuestionType.SHORT_ANSWER -> selectedAnswer.isNotBlank()
        }
    }

    fun isCorrect(question: TryoutQuestionModel, selectedAnswer: String?): Boolean {
        if (!isAnswered(question.type, selectedAnswer)) return false
        return when (question.type) {
            TryoutQuestionType.SINGLE_CHOICE -> {
                val selected = selectedAnswer.orEmpty().trim().uppercase(Locale.ROOT)
                selected == question.correctAnswers.firstOrNull()?.trim()?.uppercase(Locale.ROOT)
            }
            TryoutQuestionType.COMPLEX_MULTIPLE_CHOICE -> {
                val selected = TryoutAnswerCodec.parseComplex(selectedAnswer)
                val correct = question.correctAnswers
                    .map { it.trim().uppercase(Locale.ROOT) }
                    .filter { it.isNotBlank() }
                    .toSet()
                correct.isNotEmpty() && selected == correct
            }
            TryoutQuestionType.TRUE_FALSE_TABLE -> {
                val expected = question.statements.map { it.answer == true }
                if (expected.isEmpty()) return false
                val selected = TryoutAnswerCodec.parseTrueFalse(selectedAnswer, expected.size)
                selected.all { it != null } && selected.map { it == true } == expected
            }
            TryoutQuestionType.SHORT_ANSWER -> {
                val normalized = TryoutAnswerCodec.normalizeShort(selectedAnswer.orEmpty())
                normalized.isNotBlank() && question.correctAnswers.any {
                    TryoutAnswerCodec.normalizeShort(it) == normalized
                }
            }
        }
    }
}

object TryoutQuestionKeys {
    fun normalize(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
}

object TryoutIrtParameters {
    const val SOURCE_SIMULATED = "SIMULATED_PROVISIONAL"
    const val SOURCE_EMPIRICAL = "EMPIRICAL_CALIBRATED"
    const val DISCRIMINATION_MIN = 0.25
    const val DISCRIMINATION_MAX = 2.5
    const val DIFFICULTY_MIN = -3.0
    const val DIFFICULTY_MAX = 3.0
    const val PROVISIONAL_DISCRIMINATION = 1.0

    fun provisionalDifficultyB(label: String): Double = when (label.uppercase(Locale.ROOT)) {
        "MUDAH" -> -0.85
        "SULIT" -> 0.90
        else -> 0.0
    }

    fun provisionalDiscriminationA(label: String): Double = PROVISIONAL_DISCRIMINATION

    fun sanitizeDiscriminationA(raw: Double): Double =
        if (raw.isFinite() && raw > 0.0) raw.coerceIn(DISCRIMINATION_MIN, DISCRIMINATION_MAX)
        else PROVISIONAL_DISCRIMINATION

    fun sanitizeDifficultyB(raw: Double): Double =
        if (raw.isFinite()) raw.coerceIn(DIFFICULTY_MIN, DIFFICULTY_MAX) else 0.0

    fun validateDiscriminationA(raw: Double): Boolean =
        raw.isFinite() && raw in DISCRIMINATION_MIN..DISCRIMINATION_MAX

    fun validateDifficultyB(raw: Double): Boolean =
        raw.isFinite() && raw in DIFFICULTY_MIN..DIFFICULTY_MAX
}

object TryoutOptionPolicy {
    private val optionPrefix = Regex("^\\s*[A-Ea-e]\\s*[.)]\\s+")
    private val shortcutPatterns = listOf(
        Regex(
            "\\bsemua\\s+(jawaban|pilihan|pernyataan|opsi)(?:\\s+(?:yang|berikut|tersebut|di\\s+bawah\\s+ini|di\\s+atas))?\\s+(?:adalah\\s+)?(?:benar|tepat|sesuai)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\btidak\\s+ada\\s+(jawaban|pilihan|pernyataan|opsi)(?:\\s+(?:yang|berikut|tersebut|di\\s+bawah\\s+ini|di\\s+atas))?\\s+(?:yang\\s+)?(?:benar|tepat|sesuai)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\b(jawaban|pilihan|opsi|pernyataan)\\s+[a-e](?:(?:\\s*,\\s*(?:(?:dan|and)\\s+)?|\\s+(?:dan|and)\\s+|\\s*&\\s*)[a-e])+\\s+(?:keduanya\\s+|semuanya\\s+)?(?:adalah\\s+)?(?:benar|tepat|sesuai)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\b[a-e](?:(?:\\s*,\\s*(?:(?:dan|and)\\s+)?|\\s+(?:dan|and)\\s+|\\s*&\\s*)[a-e])+\\s+(?:keduanya\\s+|semuanya\\s+)?(?:adalah\\s+)?(?:benar|tepat|sesuai)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\b(keduanya|ketiganya|keempatnya|semuanya)\\s+(?:adalah\\s+)?(?:benar|tepat|sesuai)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex("\\ball\\s+of\\s+(?:the\\s+)?above\\b", RegexOption.IGNORE_CASE),
        Regex("\\bnone\\s+of\\s+(?:the\\s+)?(?:above|these|them|the\\s+answers?|the\\s+options?)\\b", RegexOption.IGNORE_CASE),
        Regex(
            "\\ball\\s+(?:of\\s+the\\s+)?(?:above\\s+)?(?:answers?|options?|statements?|choices?)(?:\\s+above)?\\s+(?:are\\s+|is\\s+)?(?:correct|true|right|valid)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\bno\\s+(?:answer|option|statement|choice)\\s+(?:is\\s+|are\\s+)?(?:correct|true|right|valid)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex("\\b(?:both|either)\\s+[a-e]\\s+(?:and|or)\\s+[a-e]\\b", RegexOption.IGNORE_CASE),
        Regex(
            "\\b[a-e](?:(?:\\s*,\\s*(?:(?:dan|and)\\s+)?|\\s+(?:dan|and)\\s+|\\s*&\\s*)[a-e])+\\s+(?:are\\s+|is\\s+)?(?:both\\s+|all\\s+)?(?:correct|true|right|valid)\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\b(?:options?|answers?|choices?|statements?)\\s+[a-e](?:(?:\\s*,\\s*(?:(?:dan|and)\\s+)?|\\s+(?:dan|and)\\s+|\\s*&\\s*)[a-e])+\\b",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            "\\b(?:options?|answers?|choices?|statements?)\\s+[a-e]\\s+(?:and|&)\\s+[a-e]\\b",
            RegexOption.IGNORE_CASE,
        ),
    )

    fun normalize(raw: String): String =
        raw.trim().replace(optionPrefix, "").trim().replace(Regex("\\s+"), " ")

    fun isForbiddenShortcut(text: String): Boolean {
        val clean = text.trim()
        if (clean.isBlank()) return true
        return shortcutPatterns.any { it.containsMatchIn(clean) }
    }
}

object TryoutLanguageValidator {
    private val indonesianTokens = setOf(
        // Function words and common verbs/adverbs that are effectively unique to Indonesian.
        "yang", "dan", "di", "ke", "dari", "untuk", "dengan", "pada", "dalam", "adalah", "ialah",
        "merupakan", "ini", "itu", "tersebut", "sebagai", "oleh", "karena", "sebab", "sehingga",
        "maka", "tetapi", "tapi", "namun", "melainkan", "atau", "serta", "jika", "jikalau", "apabila",
        "bila", "ketika", "setelah", "sebelum", "selama", "sampai", "hingga", "tanpa", "bagi",
        "tentang", "terhadap", "antara", "melalui", "secara", "tidak", "bukan", "belum", "sudah",
        "telah", "akan", "sedang", "masih", "harus", "wajib", "dapat", "bisa", "mampu", "perlu",
        "lebih", "paling", "sangat", "agak", "hanya", "saja", "juga", "pula", "lagi", "kembali",
        "saling", "sesuai", "berdasarkan", "mengenai", "terkait", "adanya", "menjadi", "memiliki",
        "menggunakan", "dilakukan", "dilaksanakan", "digunakan", "ditunjukkan", "menunjukkan",
        "menyatakan", "menjelaskan", "menggambarkan", "membandingkan", "menentukan", "menghitung",
        "memperoleh", "diperoleh", "terdapat", "terjadi", "meningkat", "menurun", "berubah",
        "sebuah", "seorang", "sebagian", "setiap", "para", "suatu", "hal", "halnya", "dimana",
        // Question words and instructions.
        "apakah", "siapakah", "kapankah", "mengapakah", "bagaimanakah", "berapakah", "manakah",
        "jelaskan", "sebutkan", "tentukan", "tentukanlah", "hitunglah", "hitung", "uraikan",
        "pilihlah", "pilih", "berikan", "tuliskan", "tulis", "lengkapilah", "perhatikan", "bacalah",
        "simpulkan", "bandingkan", "analisislah", "identifikasilah", "tunjukkan", "sebutkanlah",
        "jelaskanlah", "bagaimana", "mengapa", "kenapa", "kapan", "siapa", "berapa", "nilai",
        "diketahui", "ditanyakan", "diminta", "pernyataan", "kesimpulan", "jawabannya", "hasilnya",
        // Distinctive academic/content words.
        "soal", "pertanyaan", "jawaban", "pilihan", "teks", "bacaan", "kalimat",
        "paragraf", "gagasan", "penulis", "tujuan", "makna", "istilah", "hubungan", "simpulan",
        "informasi", "berikut", "benar", "semua", "kecuali", "alasan",
        "contoh", "hasil", "jumlah", "selisih", "perbandingan", "peluang", "bilangan", "persamaan",
        "fungsi", "grafik", "tabel", "proses", "sistem", "materi", "konsep", "teori", "hukum",
        "percobaan", "penelitian", "lingkungan", "energi", "makhluk", "tumbuhan", "hewan",
        "jaringan", "zat", "campuran", "larutan", "unsur", "senyawa", "cahaya", "bunyi", "panas",
        "suhu", "waktu", "jarak", "kecepatan", "percepatan", "tekanan", "listrik", "gelombang",
        "reaksi", "kimia", "fisika", "biologi", "ekonomi", "sosial", "budaya", "sejarah", "geografi",
        "penduduk", "masyarakat", "pemerintah", "negara", "kebijakan", "dampak", "pengaruh",
        "manfaat", "ciri", "sifat", "bentuk", "peran", "kedudukan", "faktor", "penyebab", "akibat",
        "solusi", "upaya", "langkah", "tahap", "urutan", "pokok", "segitiga", "luas", "keliling",
        "panjang", "sisi", "sudut", "volume", "rata", "median", "modus", "data", "diagram",
        "pernyataan", "argumen", "bacaan", "kutipan", "kalimat", "ejaan", "tanda", "baca",
    )

    private val englishSignalTokens = setOf(
        "the", "and", "of", "to", "in", "is", "are", "was", "were", "be", "been", "being", "for",
        "on", "with", "as", "by", "at", "from", "that", "this", "these", "those", "it", "its",
        "which", "what", "who", "whom", "whose", "when", "where", "why", "how", "a", "an", "or",
        "but", "if", "then", "than", "so", "because", "while", "although", "though", "however",
        "therefore", "thus", "hence", "not", "can", "could", "would", "should", "may", "might",
        "must", "has", "have", "had", "do", "does", "did", "will", "shall", "into", "onto", "over",
        "under", "after", "before", "during", "through", "about", "above", "below", "between",
        "among", "each", "every", "other", "another", "such", "more", "most", "less", "least",
        "many", "much", "some", "any", "few", "several", "one", "two", "three", "first", "second",
        "third", "new", "used", "using", "use", "make", "makes", "made", "show", "shows", "shown",
        "found", "find", "increase", "decrease", "result", "results", "study", "research",
        "evidence", "passage", "author", "writer", "reader", "text", "purpose", "tone", "attitude",
        "inference", "infer", "suggest", "suggests", "implies", "according", "statement",
        "following", "question", "answer", "correct", "true", "false", "option", "best", "main",
        "idea", "detail", "details", "paragraph", "sentence", "word", "meaning", "choose", "select",
        "based", "describe", "explain", "compare", "effect", "cause", "claim", "argument", "support",
        "does", "likely", "probably", "infer", "purpose", "passage", "above", "below", "which",
        "their", "there", "they", "them", "his", "her", "he", "she", "we", "you", "your", "our",
        "will", "would", "could", "should", "may", "might", "can", "cannot", "never", "always",
        "important", "probably", "suggests", "indicates", "shows", "states", "implies",
    )

    private val tokenRegex = Regex("[A-Za-z]+")

    private fun tokens(text: String): List<String> =
        tokenRegex.findAll(text.lowercase(Locale.ROOT)).map { it.value }.toList()

    fun containsIndonesian(text: String): Boolean =
        tokens(text).any { it in indonesianTokens }

    fun hasEnglishSignal(text: String): Boolean =
        tokens(text).any { it in englishSignalTokens }

    private fun looksEnglishNotIndonesian(text: String): Boolean {
        val alpha = tokens(text)
        if (alpha.size < 2) return false
        val indonesianHits = alpha.count { it in indonesianTokens }
        val englishHits = alpha.count { it in englishSignalTokens }
        if (englishHits == 0) return false
        if (indonesianHits == 0 && englishHits >= 3) return true
        if (indonesianHits == 0 && englishHits >= 2 && alpha.size <= 4) return true
        return englishHits >= 4 && englishHits >= indonesianHits * 3
    }

    fun fullEnglishError(
        stimulus: String,
        question: String,
        options: List<String>,
        explanation: String,
    ): String? {
        if (stimulus.isBlank()) {
            return "Passage/stimulus soal LBE wajib berbahasa Inggris dan tidak boleh kosong."
        }
        if (question.isBlank()) return "Pertanyaan LBE tidak boleh kosong."
        if (options.size != 5) return "Soal LBE wajib memiliki tepat 5 opsi A-E."
        val fields = buildList {
            add("passage/stimulus" to stimulus)
            add("pertanyaan" to question)
            options.forEachIndexed { index, option -> add("opsi ${'A' + index}" to option) }
            add("explanation" to explanation)
        }
        for ((label, value) in fields) {
            if (value.isBlank()) return "Teks $label soal LBE tidak boleh kosong."
            if (containsIndonesian(value)) {
                return "Teks $label soal LBE terdeteksi mengandung Bahasa Indonesia; seluruh konten LBE wajib 100% Bahasa Inggris."
            }
        }
        if (!hasEnglishSignal("$stimulus $question")) {
            return "Teks soal LBE tidak terdeteksi sebagai Bahasa Inggris yang valid."
        }
        return null
    }

    fun fullIndonesianError(
        subtest: TryoutSubtest,
        stimulus: String,
        question: String,
        options: List<String>,
        explanation: String,
    ): String? {
        if (question.isBlank()) return "Pertanyaan soal ${subtest.code} tidak boleh kosong."
        if (options.size != 5) return "Soal ${subtest.code} wajib memiliki tepat 5 opsi A-E."
        val fields = buildList {
            if (stimulus.isNotBlank()) add("stimulus" to stimulus)
            add("pertanyaan" to question)
            options.forEachIndexed { index, option -> add("opsi ${'A' + index}" to option) }
            add("explanation" to explanation)
        }
        for ((label, value) in fields) {
            if (value.isBlank()) return "Teks $label soal ${subtest.code} tidak boleh kosong."
            if (looksEnglishNotIndonesian(value)) {
                return "Teks $label soal ${subtest.code} terdeteksi menggunakan Bahasa Inggris; seluruh konten subtes ${subtest.code} wajib Bahasa Indonesia."
            }
        }
        if (looksEnglishNotIndonesian("$stimulus $question $explanation")) {
            return "Teks soal ${subtest.code} terdeteksi menggunakan Bahasa Inggris; seluruh konten subtes ${subtest.code} wajib Bahasa Indonesia."
        }
        return null
    }

    fun errorFor(
        subtest: TryoutSubtest,
        stimulus: String,
        question: String,
        options: List<String>,
        explanation: String,
    ): String? = when (subtest.language) {
        TryoutQuestionLanguage.ENGLISH -> fullEnglishError(stimulus, question, options, explanation)
        TryoutQuestionLanguage.INDONESIAN -> fullIndonesianError(subtest, stimulus, question, options, explanation)
    }
}

object TryoutStoredQuestionValidator {
    private val validKeys = setOf("A", "B", "C", "D", "E")
    private val validDifficulties = setOf("MUDAH", "SEDANG", "SULIT")

    fun isValid(
        subtest: TryoutSubtest,
        questionType: String,
        stimulus: String,
        questionText: String,
        options: List<String>,
        correctAnswers: List<String>,
        explanation: String,
        difficultyLabel: String,
    ): Boolean {
        val type = TryoutQuestionType.fromRaw(questionType) ?: return false
        if (type != TryoutQuestionType.SINGLE_CHOICE) return false
        val cleanQuestion = questionText.trim()
        val cleanExplanation = explanation.trim()
        if (cleanQuestion.isBlank() || cleanExplanation.isBlank()) return false
        if (subtest in setOf(TryoutSubtest.LBI, TryoutSubtest.LBE) && stimulus.isBlank()) return false
        val normalizedOptions = options.map { TryoutOptionPolicy.normalize(it) }
        if (normalizedOptions.size != 5) return false
        if (normalizedOptions.any { it.isBlank() || TryoutOptionPolicy.isForbiddenShortcut(it) }) return false
        if (normalizedOptions.map { it.lowercase(Locale.ROOT) }.distinct().size != 5) return false
        val answers = correctAnswers.map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
        if (answers.size != 1 || answers.first() !in validKeys) return false
        if (difficultyLabel.trim().uppercase(Locale.ROOT) !in validDifficulties) return false
        if (TryoutLanguageValidator.errorFor(
                subtest = subtest,
                stimulus = stimulus.trim(),
                question = cleanQuestion,
                options = normalizedOptions,
                explanation = cleanExplanation,
            ) != null
        ) {
            return false
        }
        return true
    }
}

class TryoutQuizValidator(private val json: Json) {
    private val validKeys = setOf("A", "B", "C", "D", "E")

    fun parseAndValidate(
        raw: String,
        request: TryoutBatchRequest,
    ): List<TryoutGeneratedQuestion> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) {
            throw TryoutInvalidOutputException("Respons AI tidak berisi JSON yang valid.")
        }
        val payload = try {
            json.decodeFromString<TryoutBatchPayload>(cleaned.substring(start, end + 1))
        } catch (e: Exception) {
            throw TryoutInvalidOutputException("Format JSON batch soal tidak dapat dibaca.")
        }

        val subtestCode = payload.subtestCode.trim()
        if (subtestCode.isNotBlank() && !subtestCode.equals(request.subtest.code, ignoreCase = true)) {
            throw TryoutInvalidOutputException("Kode subtes pada batch tidak sesuai.")
        }
        if (payload.questions.size != request.batchSize) {
            throw TryoutInvalidOutputException(
                "Jumlah soal harus tepat ${request.batchSize} (diterima ${payload.questions.size})."
            )
        }

        val seen = request.existingQuestionTexts
            .map { TryoutQuestionKeys.normalize(it) }
            .filter { it.isNotBlank() }
            .toMutableSet()

        val questions = payload.questions.mapIndexed { index, item ->
            val number = request.startNumber + index
            val type = TryoutQuestionType.fromRaw(item.type.ifBlank { TryoutQuestionType.SINGLE_CHOICE.name })
                ?: throw TryoutInvalidOutputException("Tipe soal nomor $number tidak dikenali.")
            if (type != TryoutQuestionType.SINGLE_CHOICE) {
                throw TryoutInvalidOutputException(
                    "Soal nomor $number wajib pilihan ganda tunggal A-E; tipe ${item.type.trim()} tidak diizinkan."
                )
            }

            val questionText = item.question.trim()
            if (questionText.isBlank()) {
                throw TryoutInvalidOutputException("Teks soal nomor $number kosong.")
            }
            val key = TryoutQuestionKeys.normalize(questionText)
            if (!seen.add(key)) {
                throw TryoutInvalidOutputException("Terdapat soal duplikat atau mirip soal sebelumnya pada nomor $number.")
            }

            val stimulus = item.stimulus.trim()
            if (request.subtest in setOf(TryoutSubtest.LBI, TryoutSubtest.LBE) && stimulus.isBlank()) {
                throw TryoutInvalidOutputException(
                    "Stimulus/bacaan soal nomor $number wajib tersedia untuk subtes ${request.subtest.code}."
                )
            }

            val explanation = item.explanation.trim()
            if (explanation.isBlank()) {
                throw TryoutInvalidOutputException("Penjelasan soal nomor $number kosong.")
            }

            val options = item.options.map { TryoutOptionPolicy.normalize(it) }
            if (options.size != 5) {
                throw TryoutInvalidOutputException("Soal nomor $number harus memiliki tepat 5 opsi A-E.")
            }
            if (options.any { it.isBlank() }) {
                throw TryoutInvalidOutputException("Opsi soal nomor $number tidak boleh kosong.")
            }
            if (options.map { it.lowercase(Locale.ROOT) }.distinct().size != 5) {
                throw TryoutInvalidOutputException("Opsi soal nomor $number harus berbeda.")
            }
            if (options.any { TryoutOptionPolicy.isForbiddenShortcut(it) }) {
                throw TryoutInvalidOutputException(
                    "Opsi soal nomor $number memakai pola jawaban terlarang seperti 'semua jawaban benar', 'tidak ada jawaban benar', 'A dan B benar', 'all of the above', atau 'none of the above'."
                )
            }

            val answers = item.correctAnswers
                .map { it.trim().uppercase(Locale.ROOT) }
                .filter { it.isNotBlank() }
                .distinct()
            if (answers.any { it !in validKeys }) {
                throw TryoutInvalidOutputException("Kunci soal nomor $number harus berupa huruf A-E.")
            }
            if (answers.size != 1) {
                throw TryoutInvalidOutputException(
                    "Soal pilihan ganda tunggal nomor $number harus memiliki tepat satu jawaban benar."
                )
            }

            TryoutLanguageValidator.errorFor(
                subtest = request.subtest,
                stimulus = stimulus,
                question = questionText,
                options = options,
                explanation = explanation,
            )?.let { error ->
                throw TryoutInvalidOutputException("Soal ${request.subtest.code} nomor $number: $error")
            }

            val difficulty = normalizeDifficulty(item.difficulty, number)
            val difficultyB = item.difficultyB
                ?.takeIf { TryoutIrtParameters.validateDifficultyB(it) }
                ?: TryoutIrtParameters.provisionalDifficultyB(difficulty)
            val discriminationA = item.discriminationA
                ?.takeIf { TryoutIrtParameters.validateDiscriminationA(it) }
                ?: TryoutIrtParameters.provisionalDiscriminationA(difficulty)
            TryoutGeneratedQuestion(
                numberInSubtest = number,
                type = TryoutQuestionType.SINGLE_CHOICE,
                stimulus = stimulus,
                questionText = questionText,
                options = options,
                statements = emptyList(),
                correctAnswers = answers,
                explanation = explanation,
                difficultyLabel = difficulty,
                difficultyB = TryoutIrtParameters.sanitizeDifficultyB(difficultyB),
                discriminationA = TryoutIrtParameters.sanitizeDiscriminationA(discriminationA),
            )
        }

        if (questions.map { it.difficultyLabel }.distinct().size < 2) {
            throw TryoutInvalidOutputException("Tingkat kesulitan dalam batch harus bervariasi.")
        }
        return questions
    }

    private fun normalizeDifficulty(raw: String, number: Int): String {
        val value = raw.trim().uppercase(Locale.ROOT)
        if (value.isBlank()) {
            throw TryoutInvalidOutputException("Tingkat kesulitan soal nomor $number kosong.")
        }
        return when (value) {
            "MUDAH", "EASY", "RENDAH" -> "MUDAH"
            "SEDANG", "MEDIUM", "MENENGAH" -> "SEDANG"
            "SULIT", "HARD", "TINGGI" -> "SULIT"
            else -> throw TryoutInvalidOutputException("Tingkat kesulitan soal nomor $number tidak dikenali.")
        }
    }
}

object TryoutPromptBuilder {
    private const val MAX_CHARS_PER_MATERIAL = 9_000
    private const val MAX_TOTAL_MATERIAL_CHARS = 18_000
    private const val MAX_EXISTING_STEMS = 80

    fun build(request: TryoutBatchRequest): String = buildString {
        val subtest = request.subtest
        val batchFocus = subtest.batchBriefs.getOrElse(request.batchIndex) {
            "Lanjutan kompetensi ${subtest.title}."
        }
        append("Buat SATU BATCH soal Tryout UTBK-SNBT ${TRYOUT_TARGET_YEAR} untuk aplikasi ALTERA.\n")
        append("Subtes: ${subtest.title} (${subtest.code}).\n")
        append("Batch: ${request.batchIndex + 1} dari ${request.batchCount}.\n")
        append("Jumlah soal batch ini: PERSIS ${request.batchSize} soal.\n")
        append("Nomor soal pada subtes dimulai dari ${request.startNumber} sampai ${request.startNumber + request.batchSize - 1}.\n")
        append("Tanggal acuan (Asia/Jakarta): ${request.dateIso}.\n")
        append("Fokus batch ini: $batchFocus\n")
        if (subtest == TryoutSubtest.PU) {
            val section = when (request.batchIndex) {
                0 -> "Bagian 1 dari 3: Penalaran Induktif (soal 1-10)"
                1 -> "Bagian 2 dari 3: Penalaran Deduktif (soal 11-20)"
                2 -> "Bagian 3 dari 3: Penalaran Kuantitatif (soal 21-30)"
                else -> "Bagian lanjutan Penalaran Umum"
            }
            append("Struktur PU: $section. Batch ini WAJIB fokus pada bagian tersebut.\n")
        }
        append("Sumber materi Learning: ${subtest.sourceLabel}.\n")
        if (subtest == TryoutSubtest.LBI) {
            append("Catatan pemetaan: LBI adalah nama subtes Literasi Bahasa Indonesia; materi Learning tersimpan dengan kode LBI.\n")
        }
        append("\n")

        append("MATERI LEARNING (sumber utama; gunakan sebagai acuan konsep dan konteks):\n")
        var remaining = MAX_TOTAL_MATERIAL_CHARS
        request.materials.forEachIndexed { index, material ->
            val budget = minOf(MAX_CHARS_PER_MATERIAL, remaining)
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

        if (request.existingQuestionTexts.isNotEmpty()) {
            append("SOAL YANG SUDAH ADA (jangan duplikat, jangan sekadar mengganti angka/nama):\n")
            request.existingQuestionTexts.takeLast(MAX_EXISTING_STEMS).forEachIndexed { index, stem ->
                val singleLine = stem.replace(Regex("\\s+"), " ").trim().take(170)
                append("${index + 1}. $singleLine\n")
            }
            append("\n")
        }

        append("ATURAN FORMAT WAJIB:\n")
        append("- Setiap soal WAJIB berbentuk PILIHAN GANDA TUNGGAL dengan tepat 5 opsi A-E dan TEPAT SATU jawaban benar.\n")
        append("- DILARANG membuat pilihan ganda kompleks (lebih dari satu jawaban benar), benar/salah, tabel kombinasi, isian singkat, jawaban bebas, atau soal tanpa 5 opsi.\n")
        append("- Jangan memakai opsi jebakan seperti 'semua jawaban benar', 'semua pilihan benar', 'tidak ada jawaban benar', 'A dan B benar', 'all of the above', 'none of the above', atau varian sejenis yang secara teknis bukan satu jawaban.\n")
        append("- Field options berisi 5 teks opsi saja tanpa awalan huruf A./B./C./D./E.; sistem menampilkan label A-E secara otomatis.\n")
        append("- correctAnswers WAJIB berisi tepat satu huruf: A, B, C, D, atau E. Sebarkan posisi kunci secara wajar dan jangan selalu menaruh kunci di A.\n")
        append("- Setiap soal wajib memiliki pertanyaan jelas, opsi berbeda, explanation internal, dan tingkat kesulitan MUDAH/SEDANG/SULIT.\n")
        append("- Tingkat kesulitan dalam satu batch harus bervariasi dan minimal ada dua tingkat berbeda.\n")
        append("- Stimulus wajib diisi bila soal membutuhkan bacaan, data, atau konteks; untuk LBI dan LBE stimulus/bacaan wajib tersedia pada setiap soal.\n")
        append("- Semua tipe pada JSON WAJIB bernilai \"SINGLE_CHOICE\". Jangan mengirim tipe lain.\n")
        if (subtest.usesEnglish) {
            append("\nATURAN KHUSUS ${subtest.code} — WAJIB 100% BAHASA INGGRIS:\n")
            append("- Passage/stimulus, pertanyaan, seluruh opsi A-E, dan explanation WAJIB ditulis sepenuhnya dalam Bahasa Inggris yang natural dan benar.\n")
            append("- DILARANG mencampurkan Bahasa Indonesia, memberikan terjemahan Bahasa Indonesia, atau menyisipkan kata/kalimat Bahasa Indonesia di bagian mana pun, termasuk explanation internal.\n")
            append("- Materi Learning LBE dapat memuat penjelasan berbahasa Indonesia sebagai panduan belajar; jangan menyalin atau menerjemahkan kalimat Bahasa Indonesia ke dalam soal. Seluruh konten soal LBE wajib asli berbahasa Inggris.\n")
            append("- Buat passage original yang cukup kaya untuk soal ide pokok, detail, inferensi, kosakata dalam konteks, tujuan penulis, nada, sikap penulis, struktur teks, rujukan, atau interpretasi.\n")
            append("- Variasikan jenis pertanyaan dan topik passage; jangan mengulang pertanyaan yang sama.\n")
        } else {
            append("\nATURAN KHUSUS ${subtest.code} — WAJIB 100% BAHASA INDONESIA:\n")
            append("- Stimulus/bacaan (bila ada), pertanyaan, seluruh opsi A-E, dan explanation WAJIB ditulis sepenuhnya dalam Bahasa Indonesia yang baik, formal, dan natural.\n")
            append("- DILARANG menulis pertanyaan, opsi, stimulus, atau explanation dalam Bahasa Inggris, termasuk kalimat pembuka/penutup berbahasa Inggris atau opsi berbahasa Inggris.\n")
            append("- Nama diri, merek, istilah teknis baku, singkatan resmi, serta notasi matematika/simbol ilmiah tetap diperbolehkan sepanjang diperlukan; kalimat tetap disusun dalam Bahasa Indonesia.\n")
            append("- Jangan menyalin mentah materi Learning berbahasa Inggris ke dalam soal; terjemahkan dan sesuaikan seluruh konten soal ke Bahasa Indonesia.\n")
        }
        append("\n")

        append("KUALITAS DAN KARAKTERISTIK SOAL:\n")
        append("- Buat soal ORIGINAL, bukan salinan soal berhak cipta. Karakter dan kompleksitasnya harus mendekati UTBK/SNBT; target internal ALTERA adalah kemiripan format sekitar 90%, dan ini bukan klaim pengukuran resmi.\n")
        append("- Gunakan materi Learning di atas sebagai sumber utama. Jangan mengarang fakta, data, sumber, atau konsep di luar materi. Operasi matematika/logika yang diperlukan untuk menjawab tetap boleh dilakukan.\n")
        append("- Kualitas harus tinggi: stimulus kontekstual, penalaran multi-langkah, distraktor masuk akal, opsi tidak mudah ditebak, bahasa formal, natural, tidak ambigu, dan kunci dapat dipertahankan.\n")
        append("- Jangan membuat soal hafalan sederhana atau soal jebakan yang ambigu.\n")
        append("- Untuk soal berbasis bacaan/stimulus panjang, maksimal 3-4 stimulus utama per batch dan satu stimulus boleh dipakai untuk 1-3 soal berbeda agar format menyerupai UTBK namun tidak melebihi batas output.\n")
        append("- Untuk LBI, gunakan Bahasa Indonesia dan fokus literasi bahasa Indonesia, gagasan utama, interpretasi data, sebab-akibat, serta evaluasi informasi.\n")
        append("- Jangan menampilkan metadata internal, tag, atau komentar.\n\n")

        append("STANDAR SUBTES:\n")
        append(subtestStandard(subtest))
        append("\n\n")

        append("FORMAT OUTPUT WAJIB:\n")
        append("Balas HANYA JSON valid tanpa Markdown/code fence/teks lain, dengan skema persis:\n")
        append("""{"subtestCode":"${subtest.code}","questions":[{"type":"SINGLE_CHOICE","stimulus":"...","question":"...","options":["...","...","...","...","..."],"correctAnswers":["A"],"explanation":"...","difficulty":"SEDANG"}]}""")
        append("\n")
        append("Jumlah objek dalam questions harus tepat ${request.batchSize}. Semua type harus \"SINGLE_CHOICE\". Jangan menambah field di luar skema.\n")
    }

    private fun subtestStandard(subtest: TryoutSubtest): String = when (subtest) {
        TryoutSubtest.PU -> "PU menguji penalaran induktif, deduktif, dan kuantitatif (masing-masing 10 soal per subtes). Soal harus menuntut analisis pola, informasi, premis, atau hubungan kuantitatif, bukan hafalan."
        TryoutSubtest.PPU -> "PPU menguji makna kata dalam konteks, hubungan antarkata, pemahaman istilah, pemahaman informasi dan konteks, serta penalaran kebahasaan."
        TryoutSubtest.PBM -> "PBM menguji kalimat efektif, kepaduan paragraf, ejaan dan tanda baca, pemilihan kata, serta penyuntingan teks."
        TryoutSubtest.PK -> "PK menguji bilangan dan operasi, aljabar, geometri, statistika, peluang, dan perbandingan kuantitatif."
        TryoutSubtest.LBI -> "LBI (Literasi Bahasa Indonesia) menguji pemahaman teks berbahasa Indonesia, gagasan utama, interpretasi data, hubungan sebab-akibat, analisis informasi, evaluasi pernyataan berdasarkan stimulus, dan literasi dalam konteks kehidupan. Seluruh konten soal wajib 100% Bahasa Indonesia."
        TryoutSubtest.LBE -> "LBE menguji main idea, supporting details, inference, vocabulary in context, author's purpose, tone and attitude, serta text interpretation. Seluruh passage, pertanyaan, opsi, dan explanation wajib 100% Bahasa Inggris."
        TryoutSubtest.PM -> "PM menguji matematika dalam konteks kehidupan nyata, interpretasi tabel dan grafik, pemodelan matematika, perbandingan, aljabar kontekstual, dan analisis kuantitatif."
    }
}

object TryoutIrtScoring {
    const val SCORING_VERSION = "alterasim_2pl_eap_v2_200_1000"
    private const val LEGACY_SCORING_VERSION_PREFIX = "alterasim_2pl_eap_v1"
    private const val THETA_MIN = -4.0
    private const val THETA_MAX = 4.0
    private const val THETA_STEP = 0.05
    private const val PRIOR_SD = 1.0
    private const val SCORE_ANCHOR_THETA = 3.0
    private const val PROBABILITY_FLOOR = 1e-12

    fun estimateTheta(responses: List<Pair<TryoutQuestionModel, Boolean>>): Double {
        if (responses.isEmpty()) return 0.0
        val steps = ((THETA_MAX - THETA_MIN) / THETA_STEP).roundToInt()
        var maxLogPosterior = Double.NEGATIVE_INFINITY
        val logPosteriors = DoubleArray(steps + 1)
        for (i in 0..steps) {
            val theta = THETA_MIN + i * THETA_STEP
            val prior = -0.5 * (theta / PRIOR_SD) * (theta / PRIOR_SD)
            var logLikelihood = 0.0
            for ((question, correct) in responses) {
                val a = question.discriminationA.takeIf { it > 0.0 } ?: 1.0
                val b = question.difficultyB
                val prob = 1.0 / (1.0 + exp(-a * (theta - b)))
                val observed = if (correct) prob else 1.0 - prob
                logLikelihood += kotlin.math.ln(observed.coerceIn(PROBABILITY_FLOOR, 1.0))
            }
            val lp = prior + logLikelihood
            logPosteriors[i] = lp
            if (lp > maxLogPosterior) maxLogPosterior = lp
        }
        var denominator = 0.0
        var numerator = 0.0
        for (i in 0..steps) {
            val theta = THETA_MIN + i * THETA_STEP
            val weight = exp(logPosteriors[i] - maxLogPosterior)
            denominator += weight
            numerator += theta * weight
        }
        return if (denominator > 0.0) numerator / denominator else 0.0
    }

    fun thetaToScoreContinuous(theta: Double): Double {
        val safeTheta = if (theta.isFinite()) theta.coerceIn(-SCORE_ANCHOR_THETA, SCORE_ANCHOR_THETA) else 0.0
        return TRYOUT_SCORE_MIN + ((safeTheta + SCORE_ANCHOR_THETA) / (2.0 * SCORE_ANCHOR_THETA)) *
            (TRYOUT_SCORE_MAX - TRYOUT_SCORE_MIN)
    }

    fun thetaToScore(theta: Double): Int =
        thetaToScoreContinuous(theta).roundToInt().coerceIn(TRYOUT_SCORE_MIN, TRYOUT_SCORE_MAX)

    fun isLegacyScoringVersion(version: String): Boolean =
        version.isBlank() || (version.startsWith(LEGACY_SCORING_VERSION_PREFIX) && version != SCORING_VERSION)

    fun averageSubtestScore(subtests: List<TryoutSubtestResultSnapshot>): Double {
        val completed = subtests.filter { it.total > 0 }
        if (completed.isEmpty()) return 0.0
        return completed.sumOf { it.estimatedScore.toDouble() } / completed.size
    }

    fun formatScore(score: Double): String {
        val rounded = (score * 100.0).roundToInt() / 100.0
        return String.format(Locale("id", "ID"), "%.2f", rounded)
    }

    fun score(
        session: TryoutSessionEntity,
        questions: List<TryoutQuestionModel>,
        selectedAnswers: Map<String, String?>,
        violationCount: Int,
        completedAtEpochMs: Long,
        completionReason: TryoutCompletionReason,
    ): TryoutResultSnapshot {
        val ordered = questions.sortedBy { it.examOrder }
        val allResponses = ArrayList<Pair<TryoutQuestionModel, Boolean>>(ordered.size)
        var totalCorrect = 0
        var totalWrong = 0
        var totalUnanswered = 0

        val bySubtest = ordered.groupBy { it.subtestCode.uppercase(Locale.ROOT) }
        val subtests = TryoutSubtest.ordered.map { subtest ->
            val subtestQuestions = bySubtest[subtest.code].orEmpty()
            var correct = 0
            var wrong = 0
            var unanswered = 0
            val responses = ArrayList<Pair<TryoutQuestionModel, Boolean>>(subtestQuestions.size)
            for (question in ordered.filter { it.subtestCode.equals(subtest.code, ignoreCase = true) }) {
                val selected = selectedAnswers[question.questionId]
                val answered = TryoutAnswerEvaluator.isAnswered(question.type, selected)
                val isCorrect = TryoutAnswerEvaluator.isCorrect(question, selected)
                val response = question to isCorrect
                responses += response
                allResponses += response
                when {
                    !answered -> unanswered++
                    isCorrect -> correct++
                    else -> wrong++
                }
            }
            totalCorrect += correct
            totalWrong += wrong
            totalUnanswered += unanswered
            val theta = if (responses.isEmpty()) -SCORE_ANCHOR_THETA else estimateTheta(responses)
            TryoutSubtestResultSnapshot(
                subtestCode = subtest.code,
                title = subtest.title,
                total = subtestQuestions.size,
                correct = correct,
                wrong = wrong,
                unanswered = unanswered,
                thetaEstimate = theta,
                estimatedScore = thetaToScore(theta),
            )
        }

        val totalTheta = if (allResponses.isEmpty()) -SCORE_ANCHOR_THETA else estimateTheta(allResponses)
        val completedSubtestCount = subtests.count { it.total > 0 }
        val averageScore = averageSubtestScore(subtests)
        val averageIsPartial = completedSubtestCount < subtests.size
        val durationSeconds = ((completedAtEpochMs - session.startedAtEpochMs) / 1000L)
            .coerceIn(0L, TryoutConfig.duration.totalDurationMs / 1000L)

        return TryoutResultSnapshot(
            sessionId = session.sessionId,
            packageDate = session.sessionDate,
            totalEstimatedScore = averageScore.roundToInt().coerceIn(TRYOUT_SCORE_MIN, TRYOUT_SCORE_MAX),
            totalThetaEstimate = totalTheta,
            totalQuestions = ordered.size,
            correctCount = totalCorrect,
            wrongCount = totalWrong,
            unansweredCount = totalUnanswered,
            durationSeconds = durationSeconds,
            violationCount = violationCount,
            completionReason = completionReason.name,
            completedAtEpochMs = completedAtEpochMs,
            subtests = subtests,
            scoringVersion = SCORING_VERSION,
            totalAverageScore = averageScore,
            averageIsPartial = averageIsPartial,
            completedSubtestCount = completedSubtestCount,
        )
    }
}

@Serializable
data class TryoutSubtestResultSnapshot(
    val subtestCode: String,
    val title: String,
    val total: Int,
    val correct: Int,
    val wrong: Int,
    val unanswered: Int,
    val thetaEstimate: Double,
    val estimatedScore: Int,
)

@Serializable
data class TryoutResultSnapshot(
    val sessionId: String,
    val packageDate: String,
    val totalEstimatedScore: Int,
    val totalThetaEstimate: Double,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val durationSeconds: Long,
    val violationCount: Int,
    val completionReason: String,
    val completedAtEpochMs: Long,
    val subtests: List<TryoutSubtestResultSnapshot>,
    val scoringVersion: String = "",
    val totalAverageScore: Double = 0.0,
    val averageIsPartial: Boolean = false,
    val completedSubtestCount: Int = 0,
) {
    val isLegacyScoring: Boolean
        get() = TryoutIrtScoring.isLegacyScoringVersion(scoringVersion)

    fun displaySubtests(): List<TryoutSubtestResultSnapshot> {
        val legacy = isLegacyScoring
        return subtests.map { item ->
            val subtest = TryoutSubtest.fromCode(item.subtestCode)
            item.copy(
                subtestCode = subtest?.code ?: item.subtestCode,
                title = subtest?.title ?: item.title,
                estimatedScore = if (legacy) TryoutIrtScoring.thetaToScore(item.thetaEstimate) else item.estimatedScore,
            )
        }
    }

    fun displayCompletedSubtestCount(): Int =
        if (scoringVersion == TryoutIrtScoring.SCORING_VERSION && completedSubtestCount > 0) {
            completedSubtestCount
        } else {
            displaySubtests().count { it.total > 0 }
        }

    fun displayAverageIsPartial(): Boolean =
        if (scoringVersion == TryoutIrtScoring.SCORING_VERSION) {
            averageIsPartial
        } else {
            val completed = displaySubtests().count { it.total > 0 }
            completed < TryoutSubtest.ordered.size
        }

    fun displayAverageScore(): Double {
        val computed = TryoutIrtScoring.averageSubtestScore(displaySubtests())
        return if (scoringVersion == TryoutIrtScoring.SCORING_VERSION && totalAverageScore > 0.0) {
            totalAverageScore
        } else {
            computed
        }
    }

    fun displayTotalEstimatedScore(): Int =
        displayAverageScore().roundToInt().coerceIn(TRYOUT_SCORE_MIN, TRYOUT_SCORE_MAX)

    fun displayAverageScoreText(): String =
        TryoutIrtScoring.formatScore(displayAverageScore())
}
