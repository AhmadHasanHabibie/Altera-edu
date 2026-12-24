package altera.edu.app.data.ai

import altera.edu.app.core.network.ContentChunkDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryPlannerTest {

    private fun chunk(id: String, chars: Int, page: Int? = null) =
        ContentChunkDto(chunkId = id, page = page, text = "a".repeat(chars))

    @Test
    fun `small material uses a single batch`() {
        val plan = SummaryPlanner.plan(listOf(chunk("a", 1000), chunk("b", 1000)))
        assertEquals(1, plan.batches.size)
        assertFalse(plan.requiresMerge)
        assertFalse(plan.truncated)
        assertEquals(2000, plan.includedChars)
    }

    @Test
    fun `large material is split into multiple batches`() {
        val plan = SummaryPlanner.plan(
            listOf(chunk("a", 1000), chunk("b", 1000), chunk("c", 1000)),
            maxCharsPerBatch = 2000,
        )
        assertEquals(2, plan.batches.size)
        assertTrue(plan.requiresMerge)
        assertFalse(plan.truncated)
        assertTrue(plan.batches.all { it.totalChars <= 2000 })
    }

    @Test
    fun `excess material beyond max batches is truncated`() {
        val chunks = (1..6).map { chunk("c$it", 1000) }
        val plan = SummaryPlanner.plan(chunks, maxCharsPerBatch = 2000, maxBatches = 2)
        assertEquals(2, plan.batches.size)
        assertTrue(plan.truncated)
        assertEquals(6000, plan.totalChars)
        assertTrue(plan.includedChars < plan.totalChars)
    }

    @Test
    fun `single oversized chunk is sliced to batch limit`() {
        val plan = SummaryPlanner.plan(listOf(chunk("x", 5000, page = 3)), maxCharsPerBatch = 2000)
        assertTrue(plan.batches.flatMap { it.chunks }.all { it.text.length <= 2000 })
        assertTrue(plan.batches.flatMap { it.chunks }.all { it.page == 3 })
        assertEquals(plan.totalChars, plan.includedChars)
    }

    @Test
    fun `chunksFromText splits long paragraphs and keeps ids`() {
        val text = "paragraf pertama. ".repeat(200)
        val chunks = SummaryPlanner.chunksFromText(text, chunkIdPrefix = "doc", maxChars = 500)
        assertTrue(chunks.isNotEmpty())
        assertTrue(chunks.all { it.text.length <= 500 })
        assertEquals("doc-0", chunks.first().chunkId)
    }

    @Test
    fun `chunksFromText ignores blank text`() {
        assertTrue(SummaryPlanner.chunksFromText("   \n\n  ").isEmpty())
    }
}
