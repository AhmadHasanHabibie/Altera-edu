package altera.edu.app.feature.habits.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitStreakCalculatorTest {
    @Test
    fun `empty completion history has no streak`() {
        val summary = HabitStreakCalculator.calculate(emptyList())

        assertEquals(0, summary.currentStreak)
        assertEquals(0, summary.bestStreak)
        assertNull(summary.lastCompletedDate)
    }

    @Test
    fun `single completed day starts a one day streak`() {
        val summary = HabitStreakCalculator.calculate(listOf("2026-12-17"))

        assertEquals(1, summary.currentStreak)
        assertEquals(1, summary.bestStreak)
        assertEquals("2026-12-17", summary.lastCompletedDate)
    }

    @Test
    fun `consecutive days build current and best streak`() {
        val summary = HabitStreakCalculator.calculate(
            listOf("2026-12-15", "2026-12-16", "2026-12-17")
        )

        assertEquals(3, summary.currentStreak)
        assertEquals(3, summary.bestStreak)
        assertEquals("2026-12-17", summary.lastCompletedDate)
    }

    @Test
    fun `missed day resets current streak while preserving best`() {
        val summary = HabitStreakCalculator.calculate(
            listOf(
                "2026-12-01",
                "2026-12-02",
                "2026-12-03",
                "2026-12-05",
                "2026-12-06",
            )
        )

        assertEquals(2, summary.currentStreak)
        assertEquals(3, summary.bestStreak)
        assertEquals("2026-12-06", summary.lastCompletedDate)
    }

    @Test
    fun `duplicates and unsorted dates are normalized`() {
        val summary = HabitStreakCalculator.calculate(
            listOf("2026-12-02", "2026-12-01", "2026-12-02", "2026-12-03")
        )

        assertEquals(3, summary.currentStreak)
        assertEquals(3, summary.bestStreak)
        assertEquals("2026-12-03", summary.lastCompletedDate)
    }

    @Test
    fun `invalid dates are ignored`() {
        val summary = HabitStreakCalculator.calculate(
            listOf("2026-12-01", "bukan-tanggal", "2026-12-02", "2026-13-40")
        )

        assertEquals(2, summary.currentStreak)
        assertEquals(2, summary.bestStreak)
        assertEquals("2026-12-02", summary.lastCompletedDate)
    }
}
