package altera.edu.app.feature.habits.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class HabitTimeTest {
    @Test
    fun `formatClock renders minutes and seconds`() {
        assertEquals("10:00", HabitTime.formatClock(600))
        assertEquals("01:05", HabitTime.formatClock(65))
        assertEquals("00:00", HabitTime.formatClock(0))
        assertEquals("00:00", HabitTime.formatClock(-5))
    }

    @Test
    fun `remaining seconds rounds up partial seconds`() {
        assertEquals(0L, HabitTime.remainingSeconds(null, 1_000L))
        assertEquals(1L, HabitTime.remainingSeconds(10_000L, 9_500L))
        assertEquals(1L, HabitTime.remainingSeconds(10_000L, 9_000L))
        assertEquals(2L, HabitTime.remainingSeconds(10_000L, 8_999L))
        assertEquals(0L, HabitTime.remainingSeconds(10_000L, 10_001L))
    }

    @Test
    fun `todayDate follows Asia Jakarta midnight`() {
        val beforeMidnight = Instant.parse("2026-12-17T16:59:59Z").toEpochMilli()
        val afterMidnight = Instant.parse("2026-12-17T17:00:00Z").toEpochMilli()

        assertEquals("2026-12-17", HabitTime.todayDate(beforeMidnight))
        assertEquals("2026-12-18", HabitTime.todayDate(afterMidnight))
    }

    @Test
    fun `dateLabel uses Indonesian day and month names`() {
        assertEquals("Kamis, 17 Desember 2026", HabitTime.dateLabel("2026-12-17"))
        assertEquals("tanggal-tidak-valid", HabitTime.dateLabel("tanggal-tidak-valid"))
    }

    @Test
    fun `next date check waits until just after Jakarta midnight`() {
        val now = Instant.parse("2026-12-17T16:00:00Z").toEpochMilli()

        assertEquals(61L * 60L * 1000L, HabitTime.nextDateCheckDelayMs(now))
    }
}
