package altera.edu.app.data.repository

import altera.edu.app.core.database.dao.StudyTaskDao
import altera.edu.app.core.database.entity.StudyTaskEntity
import altera.edu.app.core.database.entity.TaskStatus
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val dao: StudyTaskDao,
) {
    fun observeTasks(): Flow<List<StudyTaskEntity>> = dao.observeAll()
    fun observeTask(id: String): Flow<StudyTaskEntity?> = dao.observeById(id)

    suspend fun upsert(
        id: String? = null,
        title: String,
        detail: String,
        dueDate: Long?,
        subtest: String,
        timerDurationMs: Long,
        existing: StudyTaskEntity? = null,
    ): String {
        val now = System.currentTimeMillis()
        val taskId = id ?: UUID.randomUUID().toString()
        val base = existing ?: id?.let { dao.getById(it) }
        dao.upsert(
            StudyTaskEntity(
                id = taskId,
                title = title.trim(),
                detail = detail.trim(),
                dueDate = dueDate,
                subtest = subtest,
                status = base?.status ?: TaskStatus.TODO.name,
                timerDurationMs = timerDurationMs.coerceAtLeast(60_000L),
                elapsedMs = base?.elapsedMs ?: 0L,
                runningSince = base?.runningSince,
                createdAt = base?.createdAt ?: now,
                updatedAt = now,
            )
        )
        return taskId
    }

    suspend fun delete(id: String) = dao.deleteById(id)

    suspend fun moveToStatus(id: String, target: TaskStatus) {
        val task = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        val elapsed = currentElapsed(task, now).coerceAtMost(task.timerDurationMs)
        // Timer hanya boleh berjalan di status Sedang Dikerjakan; pindah status selalu menghentikan timer aktif.
        dao.updateStatus(id, target.name, now, elapsed, null)
    }

    suspend fun startTimer(id: String): TimerStartResult {
        val task = dao.getById(id) ?: return TimerStartResult.NotFound
        val now = System.currentTimeMillis()
        val elapsed = currentElapsed(task, now)
        if (task.status != TaskStatus.IN_PROGRESS.name) {
            return TimerStartResult.WrongStatus(TaskStatus.valueOf(task.status))
        }
        if (elapsed >= task.timerDurationMs) return TimerStartResult.Finished
        if (task.runningSince != null) return TimerStartResult.AlreadyRunning
        dao.updateTimer(id, elapsed, now, now)
        return TimerStartResult.Started
    }

    suspend fun pauseTimer(id: String) {
        val task = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        val elapsed = currentElapsed(task, now).coerceAtMost(task.timerDurationMs)
        dao.updateTimer(id, elapsed, null, now)
    }

    suspend fun stopTimer(id: String) {
        val task = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        val elapsed = currentElapsed(task, now).coerceAtMost(task.timerDurationMs)
        dao.updateTimer(id, elapsed, null, now)
    }

    suspend fun finishIfElapsed(id: String) {
        val task = dao.getById(id) ?: return
        val now = System.currentTimeMillis()
        val elapsed = currentElapsed(task, now)
        if (elapsed >= task.timerDurationMs && task.runningSince != null) {
            dao.updateTimer(id, task.timerDurationMs, null, now)
        }
    }

    fun currentElapsed(task: StudyTaskEntity, now: Long = System.currentTimeMillis()): Long {
        val running = task.runningSince?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        return (task.elapsedMs + running).coerceAtLeast(0L)
    }
}

sealed interface TimerStartResult {
    data object Started : TimerStartResult
    data object AlreadyRunning : TimerStartResult
    data object Finished : TimerStartResult
    data object NotFound : TimerStartResult
    data class WrongStatus(val status: TaskStatus) : TimerStartResult
}
