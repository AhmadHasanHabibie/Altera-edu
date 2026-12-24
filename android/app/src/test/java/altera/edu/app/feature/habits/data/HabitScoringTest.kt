package altera.edu.app.feature.habits.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HabitScoringTest {
    private fun correctAnswers(): Map<String, String> = (1..5).associate { "q$it" to "A" }

    @Test
    fun `all correct answers produce full score`() {
        val summary = HabitScoring.scoreQuestionResults(
            correctByQuestion = correctAnswers(),
            answers = (1..5).associate { "q$it" to "A" },
        )

        assertEquals(5, summary.correct)
        assertEquals(0, summary.wrong)
        assertEquals(0, summary.unanswered)
        assertEquals(5, summary.total)
        assertEquals(100, summary.score)
    }

    @Test
    fun `mixed answers count correct wrong and unanswered`() {
        val summary = HabitScoring.scoreQuestionResults(
            correctByQuestion = correctAnswers(),
            answers = mapOf(
                "q1" to "A",
                "q2" to "A",
                "q3" to "A",
                "q4" to "B",
            ),
        )

        assertEquals(3, summary.correct)
        assertEquals(1, summary.wrong)
        assertEquals(1, summary.unanswered)
        assertEquals(60, summary.score)
    }

    @Test
    fun `answers are trimmed and normalized before comparison`() {
        val summary = HabitScoring.scoreQuestionResults(
            correctByQuestion = mapOf("q1" to "a", "q2" to "B"),
            answers = mapOf("q1" to " a ", "q2" to " b "),
        )

        assertEquals(2, summary.correct)
        assertEquals(0, summary.wrong)
        assertEquals(100, summary.score)
    }

    @Test
    fun `blank answer is treated as unanswered`() {
        val summary = HabitScoring.scoreQuestionResults(
            correctByQuestion = mapOf("q1" to "A"),
            answers = mapOf("q1" to "   "),
        )

        assertEquals(0, summary.correct)
        assertEquals(0, summary.wrong)
        assertEquals(1, summary.unanswered)
        assertEquals(0, summary.score)
    }

    @Test
    fun `empty question set scores zero safely`() {
        val summary = HabitScoring.scoreQuestionResults(
            correctByQuestion = emptyMap(),
            answers = mapOf("q1" to "A"),
        )

        assertEquals(0, summary.total)
        assertEquals(0, summary.score)
    }
}
