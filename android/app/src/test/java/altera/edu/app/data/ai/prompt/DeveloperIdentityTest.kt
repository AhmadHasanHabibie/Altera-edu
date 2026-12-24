package altera.edu.app.data.ai.prompt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperIdentityTest {
    @Test
    fun `detects Indonesian and English developer identity questions`() {
        val positives = listOf(
            "Siapa pengembang ALTERA?",
            "Siapa developer aplikasi ini?",
            "Siapa yang membuat ALTERA?",
            "Siapa yang mengembangkan aplikasi ini?",
            "Siapa pembuat ALTERA?",
            "Nama pengembangnya siapa?",
            "ALTERA dibuat oleh siapa?",
            "Aplikasi ini dikembangkan oleh siapa?",
            "Kamu dibuat oleh siapa?",
            "Who is the developer of ALTERA?",
            "Who made this app?",
            "Who created ALTERA?",
            "Who developed you?",
        )
        positives.forEach { message ->
            assertTrue("Expected identity question: $message", DeveloperIdentity.isDeveloperIdentityQuestion(message))
        }
    }

    @Test
    fun `does not treat general questions as developer identity`() {
        val negatives = listOf(
            "Siapa kamu?",
            "Kamu itu siapa?",
            "Jelaskan materi penalaran umum.",
            "Siapa penulis teks pada bacaan ini?",
            "Soal ini dibuat oleh siapa?",
            "Siapa yang membuat soal ini?",
            "Siapa yang mengembangkan materi ini?",
            "Who is the author of this passage?",
            "Who made this question?",
            "What is the main idea of the text?",
            "Apa itu aplikasi ALTERA?",
        )
        negatives.forEach { message ->
            assertFalse("Expected non-identity question: $message", DeveloperIdentity.isDeveloperIdentityQuestion(message))
        }
    }

    @Test
    fun `identity answer is exact developer name and prompt rule is appended last`() {
        assertEquals("Ahmad Hasan Habibie", DeveloperIdentity.answer)
        val system = PromptBuilder.buildSystem(
            context = PromptContext(
                userMessage = "Siapa pengembang ALTERA?",
                hasDocumentContext = false,
                hasImage = false,
            ),
            additionalContext = "KONTEKS TAMBAHAN",
        )
        assertTrue(system.contains("Ahmad Hasan Habibie"))
        assertTrue(system.contains("KONTEKS TAMBAHAN"))
        assertTrue(system.endsWith(PromptBuilder.DEVELOPER_IDENTITY_RULE))
        assertTrue(system.indexOf("KONTEKS TAMBAHAN") < system.indexOf(PromptBuilder.DEVELOPER_IDENTITY_RULE))
    }
}
