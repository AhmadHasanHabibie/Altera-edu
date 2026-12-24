package altera.edu.app.data.ai

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantResponseSanitizerTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun plainAnswerIsPreserved() {
        val raw = "**Inti:** gunakan `x` dan \$\$x^2\$\$."
        assertEquals(raw, AssistantResponseSanitizer.sanitize(raw, json))
    }

    @Test
    fun internalJsonReplyIsExtracted() {
        val raw = """{"reply":"Halo, ini jawabannya.","providerUsed":"gemini","sourceMode":"general_knowledge","warnings":[]}"""
        assertEquals("Halo, ini jawabannya.", AssistantResponseSanitizer.sanitize(raw, json))
    }

    @Test
    fun internalJsonReplyWithSectionsIsFormatted() {
        val raw = """{"reply":"","providerUsed":"gemini"}"""
        assertEquals("", AssistantResponseSanitizer.sanitize(raw, json))

        val sections = """{"sections":[{"title":"Poin","bullets":["Satu","Dua"]}]}"""
        val out = AssistantResponseSanitizer.sanitize(sections, json)
        assertTrue(out.contains("## Poin"))
        assertTrue(out.contains("- Satu"))
        assertTrue(out.contains("- Dua"))
    }

    @Test
    fun fencedInternalJsonIsUnwrapped() {
        val raw = "```json\n{\"reply\":\"Jawaban bersih\",\"providerUsed\":\"gemini\"}\n```"
        assertEquals("Jawaban bersih", AssistantResponseSanitizer.sanitize(raw, json))
    }

    @Test
    fun markdownFenceIsUnwrapped() {
        val raw = "```markdown\n## Judul\n- Satu\n- Dua\n```"
        assertEquals("## Judul\n- Satu\n- Dua", AssistantResponseSanitizer.sanitize(raw, json))
    }

    @Test
    fun intentionalCodeAndJsonExamplesArePreserved() {
        val kotlin = "```kotlin\nfun main() {\n    println(\"hi\")\n}\n```"
        assertEquals(kotlin, AssistantResponseSanitizer.sanitize(kotlin, json))

        val jsonExample = "```json\n{\"question\":\"Contoh?\",\"answer\":\"A\"}\n```"
        assertEquals(jsonExample, AssistantResponseSanitizer.sanitize(jsonExample, json))
    }

    @Test
    fun internalArtifactsAreRemovedOutsideCodeOnly() {
        val raw = "[AI_ROUTER] Active model: gemini\nIsi [doc-0] materi [source] dan [bagian ch-1 halaman 2].\n\n```kotlin\nval tag = \"[doc-0]\"\n```"
        val out = AssistantResponseSanitizer.sanitize(raw, json)
        assertTrue(!out.contains("[AI_ROUTER]"))
        assertTrue(!out.contains("Isi [doc-0]"))
        assertTrue(!out.contains("[source]"))
        assertTrue(!out.contains("[bagian"))
        assertTrue(out.contains("val tag = \"[doc-0]\""))
    }

    @Test
    fun malformedJsonDoesNotCrash() {
        val raw = "{bukan json"
        assertEquals(raw, AssistantResponseSanitizer.sanitize(raw, json))
    }
}
