package altera.edu.app.data.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizAnswerCheckerTest {
    @Test
    fun `multiple choice accepts letter answer`() {
        val options = listOf("Fotosintesis", "Respirasi", "Transpirasi", "Fermentasi")
        assertTrue(QuizAnswerChecker.autoCheck("multiple_choice", "A", options, 0) == true)
        assertFalse(QuizAnswerChecker.autoCheck("multiple_choice", "A", options, 1) == true)
    }

    @Test
    fun `multiple choice accepts full option text`() {
        val options = listOf("A. Fotosintesis", "B. Respirasi")
        assertTrue(QuizAnswerChecker.autoCheck("multiple_choice", "Fotosintesis", options, 0) == true)
    }

    @Test
    fun `true false maps answer`() {
        assertTrue(QuizAnswerChecker.autoCheck("true_false", "Benar", emptyList(), 0) == true)
        assertTrue(QuizAnswerChecker.autoCheck("true_false", "Salah", emptyList(), 1) == true)
        assertFalse(QuizAnswerChecker.autoCheck("true_false", "Benar", emptyList(), 1) == true)
    }

    @Test
    fun `short answer and essay are self graded`() {
        assertTrue(QuizAnswerChecker.isSelfGraded("short_answer"))
        assertTrue(QuizAnswerChecker.isSelfGraded("essay"))
        assertNull(QuizAnswerChecker.autoCheck("short_answer", "apa saja", emptyList(), null))
    }
}
