package altera.edu.app.data.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SrsSchedulerTest {
    private val start = SrsState(intervalDays = 0.0, ease = 2.5, repetitions = 0, dueAt = 0L)
    private val now = 1_000_000L
    private val day = 24L * 60L * 60L * 1000L

    @Test
    fun `again resets repetitions and keeps card due now`() {
        val next = SrsScheduler.schedule(start.copy(intervalDays = 5.0, ease = 2.5, repetitions = 3), SrsGrade.AGAIN, now)
        assertEquals(0, next.repetitions)
        assertEquals(0.0, next.intervalDays, 0.0001)
        assertEquals(now, next.dueAt)
        assertTrue(next.ease >= SrsScheduler.MIN_EASE)
    }

    @Test
    fun `good grows interval across repetitions`() {
        val first = SrsScheduler.schedule(start, SrsGrade.GOOD, now)
        val second = SrsScheduler.schedule(first, SrsGrade.GOOD, now)
        val third = SrsScheduler.schedule(second, SrsGrade.GOOD, now)
        assertEquals(1.0, first.intervalDays, 0.0001)
        assertEquals(3.0, second.intervalDays, 0.0001)
        assertTrue(third.intervalDays > second.intervalDays)
        assertEquals(now + day, first.dueAt)
    }

    @Test
    fun `easy gives longer interval than good`() {
        val good = SrsScheduler.schedule(start.copy(repetitions = 2, intervalDays = 3.0, ease = 2.5), SrsGrade.GOOD, now)
        val easy = SrsScheduler.schedule(start.copy(repetitions = 2, intervalDays = 3.0, ease = 2.5), SrsGrade.EASY, now)
        assertTrue(easy.intervalDays > good.intervalDays)
        assertTrue(easy.ease >= good.ease)
    }
}
