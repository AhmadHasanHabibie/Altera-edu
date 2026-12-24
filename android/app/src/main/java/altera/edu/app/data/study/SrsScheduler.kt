package altera.edu.app.data.study

enum class SrsGrade { AGAIN, GOOD, EASY }

data class SrsState(
    val intervalDays: Double,
    val ease: Double,
    val repetitions: Int,
    val dueAt: Long,
)

object SrsScheduler {
    const val MIN_EASE = 1.3
    const val MAX_EASE = 2.8
    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun schedule(previous: SrsState, grade: SrsGrade, now: Long): SrsState = when (grade) {
        SrsGrade.AGAIN -> SrsState(
            intervalDays = 0.0,
            ease = (previous.ease - 0.2).coerceAtLeast(MIN_EASE),
            repetitions = 0,
            dueAt = now,
        )
        SrsGrade.GOOD -> {
            val repetitions = previous.repetitions + 1
            val interval = when (previous.repetitions) {
                0 -> 1.0
                1 -> 3.0
                else -> (previous.intervalDays * previous.ease).coerceAtLeast(1.0)
            }
            SrsState(
                intervalDays = interval,
                ease = previous.ease.coerceIn(MIN_EASE, MAX_EASE),
                repetitions = repetitions,
                dueAt = now + (interval * DAY_MILLIS).toLong(),
            )
        }
        SrsGrade.EASY -> {
            val repetitions = previous.repetitions + 1
            val base = when (previous.repetitions) {
                0 -> 1.0
                1 -> 3.0
                else -> (previous.intervalDays * previous.ease).coerceAtLeast(1.0)
            }
            val interval = (base * 1.3).coerceAtLeast(1.0)
            SrsState(
                intervalDays = interval,
                ease = (previous.ease + 0.15).coerceAtMost(MAX_EASE),
                repetitions = repetitions,
                dueAt = now + (interval * DAY_MILLIS).toLong(),
            )
        }
    }
}
