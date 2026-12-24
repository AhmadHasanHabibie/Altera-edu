package altera.edu.app.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TaskStatus { TODO, IN_PROGRESS, DONE }

enum class UtbkSubtest(val code: String, val label: String) {
    PU("PU", "Penalaran Umum"),
    PPU("PPU", "Pengetahuan dan Pemahaman Umum"),
    PBM("PBM", "Pemahaman Bacaan dan Menulis"),
    PK("PK", "Pengetahuan Kuantitatif"),
    LBI("LBI", "Literasi Bahasa Indonesia"),
    LBE("LBE", "Literasi Bahasa Inggris"),
    PM("PM", "Penalaran Matematika");

    val display: String get() = "$code — $label"
    companion object {
        fun fromCode(code: String?): UtbkSubtest = entries.firstOrNull { it.code == code } ?: PU
    }
}

@Entity(
    tableName = "study_tasks",
    indices = [Index("status"), Index("dueDate"), Index("updatedAt")]
)
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val detail: String = "",
    val dueDate: Long? = null,
    val subtest: String = UtbkSubtest.PU.code,
    val status: String = TaskStatus.TODO.name,
    val timerDurationMs: Long = 25 * 60_000L,
    val elapsedMs: Long = 0L,
    val runningSince: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
