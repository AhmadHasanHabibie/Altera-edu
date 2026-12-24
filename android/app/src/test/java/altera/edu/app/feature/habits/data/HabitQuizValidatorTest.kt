package altera.edu.app.feature.habits.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitQuizValidatorTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = false
    }
    private val validator = HabitQuizValidator(json)

    private fun question(
        number: Int,
        text: String = "Pertanyaan unik nomor $number?",
        difficulty: String = if (number % 2 == 0) "SEDANG" else "MUDAH",
        options: Map<String, String> = mapOf(
            "A" to "Pilihan A nomor $number",
            "B" to "Pilihan B nomor $number",
            "C" to "Pilihan C nomor $number",
            "D" to "Pilihan D nomor $number",
            "E" to "Pilihan E nomor $number",
        ),
        correctAnswer: String = "A",
        explanation: String = "Penjelasan nomor $number.",
    ) = HabitQuestionPayload(
        question = text,
        options = options,
        correctAnswer = correctAnswer,
        explanation = explanation,
        difficulty = difficulty,
    )

    private fun validQuestions() = (1..HABIT_QUESTION_COUNT).map { question(it) }

    private fun payload(
        category: String = "INDONESIAN",
        questions: List<HabitQuestionPayload> = validQuestions(),
    ): String = json.encodeToString(HabitQuizPayload(category = category, questions = questions))

    @Test
    fun `valid payload returns exactly five normalized questions`() {
        val result = validator.parseAndValidate(payload(), "INDONESIAN", "Bahasa Indonesia")

        assertEquals(5, result.size)
        assertEquals((1..5).toList(), result.map { it.number })
        assertEquals("MUDAH", result[0].difficulty)
        assertEquals("SEDANG", result[1].difficulty)
        assertEquals("A", result[0].correctAnswer)
        assertEquals("Pilihan E nomor 1", result[0].options["E"])
        assertEquals("Penjelasan nomor 5.", result[4].explanation)
    }

    @Test
    fun `validator accepts fenced json and surrounding prose`() {
        val raw = "Berikut soal yang diminta:\n```json\n${payload()}\n```\nSelesai."

        val result = validator.parseAndValidate(raw, "INDONESIAN", "Bahasa Indonesia")

        assertEquals(5, result.size)
    }

    @Test
    fun `validator rejects fewer or more than five questions`() {
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(questions = validQuestions().take(4)),
                "INDONESIAN",
                "Bahasa Indonesia",
            )
        }
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(questions = validQuestions() + question(6)),
                "INDONESIAN",
                "Bahasa Indonesia",
            )
        }
    }

    @Test
    fun `validator rejects mismatched category`() {
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(category = "ENGLISH"), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator rejects incomplete options`() {
        val questions = validQuestions().toMutableList()
        questions[0] = questions[0].copy(options = questions[0].options - "E")

        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = questions), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator rejects blank and duplicate options`() {
        val blank = validQuestions().toMutableList()
        blank[0] = blank[0].copy(options = blank[0].options + ("A" to "   "))
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = blank), "INDONESIAN", "Bahasa Indonesia")
        }

        val duplicate = validQuestions().toMutableList()
        duplicate[1] = duplicate[1].copy(options = duplicate[1].options + ("B" to duplicate[1].options.getValue("A")))
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = duplicate), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator rejects invalid correct answer and blank explanation`() {
        val badKey = validQuestions().toMutableList()
        badKey[0] = badKey[0].copy(correctAnswer = "F")
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = badKey), "INDONESIAN", "Bahasa Indonesia")
        }

        val blankExplanation = validQuestions().toMutableList()
        blankExplanation[2] = blankExplanation[2].copy(explanation = " ")
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = blankExplanation), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator rejects normalized duplicate questions`() {
        val questions = validQuestions().toMutableList()
        questions[1] = questions[1].copy(
            question = "  ${questions[0].question.uppercase()}  ",
        )

        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = questions), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator requires varied normalized difficulty`() {
        val allEasy = validQuestions().map { it.copy(difficulty = "easy") }
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = allEasy), "INDONESIAN", "Bahasa Indonesia")
        }

        val unknown = validQuestions().toMutableList()
        unknown[0] = unknown[0].copy(difficulty = "GAMPANG")
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = unknown), "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator normalizes english difficulty labels`() {
        val questions = validQuestions().mapIndexed { index, item ->
            item.copy(difficulty = when (index) {
                0 -> "easy"
                1 -> "medium"
                2 -> "hard"
                3 -> "MUDAH"
                else -> "SEDANG"
            })
        }

        val result = validator.parseAndValidate(payload(questions = questions), "INDONESIAN", "Bahasa Indonesia")

        assertEquals(listOf("MUDAH", "SEDANG", "SULIT", "MUDAH", "SEDANG"), result.map { it.difficulty })
    }

    @Test
    fun `validator rejects malformed output`() {
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate("bukan json", "INDONESIAN", "Bahasa Indonesia")
        }
        assertThrows(HabitInvalidOutputException::class.java) {
            validator.parseAndValidate("{", "INDONESIAN", "Bahasa Indonesia")
        }
    }

    @Test
    fun `validator accepts blank category when schema omits it`() {
        val result = validator.parseAndValidate(payload(category = ""), "INDONESIAN", "Bahasa Indonesia")

        assertEquals(5, result.size)
        assertTrue(result.all { it.options.keys == setOf("A", "B", "C", "D", "E") })
    }
}
