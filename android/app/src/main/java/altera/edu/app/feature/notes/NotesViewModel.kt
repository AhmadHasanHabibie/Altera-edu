package altera.edu.app.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.core.database.entity.StudyTaskEntity
import altera.edu.app.core.database.entity.TaskStatus
import altera.edu.app.core.database.entity.UtbkSubtest
import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import altera.edu.app.data.repository.TaskRepository
import altera.edu.app.data.repository.TimerStartResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

data class AiTaskDraft(
    val localId: String = UUID.randomUUID().toString(),
    val title: String = "",
    val detail: String = "",
    val dueDate: Long? = null,
    val subtest: String = UtbkSubtest.PU.code,
    val durationMinutes: Long = 30,
)

data class NotesUiState(
    val tasks: List<StudyTaskEntity> = emptyList(),
    val isLoading: Boolean = true,
    val message: String? = null,
    val aiDrafts: List<AiTaskDraft> = emptyList(),
    val isGeneratingAi: Boolean = false,
    val aiError: String? = null,
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val repo: TaskRepository,
    private val ai: AiGatewayRepository,
) : ViewModel() {
    private val message = MutableStateFlow<String?>(null)
    private val aiDrafts = MutableStateFlow<List<AiTaskDraft>>(emptyList())
    private val isGeneratingAi = MutableStateFlow(false)
    private val aiError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NotesUiState> = combine(
        repo.observeTasks(),
        message,
        aiDrafts,
        isGeneratingAi,
        aiError,
    ) { tasks, msg, drafts, generating, err ->
        NotesUiState(tasks = tasks, isLoading = false, message = msg, aiDrafts = drafts, isGeneratingAi = generating, aiError = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotesUiState())

    fun clearMessage() { message.value = null }

    fun saveTask(
        id: String? = null,
        title: String,
        detail: String,
        dueDate: Long?,
        subtest: String,
        timerDurationMs: Long,
        existing: StudyTaskEntity? = null,
    ) = viewModelScope.launch {
        val t = title.trim()
        if (t.isEmpty()) { message.value = "Judul tugas wajib diisi."; return@launch }
        if (subtest.isBlank()) { message.value = "Pilih subtes terlebih dahulu."; return@launch }
        if (timerDurationMs <= 0L) { message.value = "Durasi timer harus lebih dari 0."; return@launch }
        repo.upsert(id = id, title = t, detail = detail, dueDate = dueDate, subtest = subtest, timerDurationMs = timerDurationMs, existing = existing)
        message.value = if (id == null) "Tugas berhasil ditambahkan." else "Tugas berhasil diperbarui."
    }

    fun deleteTask(id: String) = viewModelScope.launch {
        repo.delete(id)
        message.value = "Tugas dihapus."
    }

    fun moveTask(id: String, target: TaskStatus) = viewModelScope.launch {
        val task = uiState.value.tasks.firstOrNull { it.id == id } ?: return@launch
        if (task.status == target.name) return@launch
        repo.moveToStatus(id, target)
    }

    fun onTimerPressed(task: StudyTaskEntity) = viewModelScope.launch {
        when (val r = repo.startTimer(task.id)) {
            TimerStartResult.Started, TimerStartResult.AlreadyRunning -> Unit
            TimerStartResult.Finished -> message.value = "Waktu timer sudah habis. Atur ulang durasinya lewat Edit tugas."
            TimerStartResult.NotFound -> message.value = "Tugas tidak ditemukan."
            is TimerStartResult.WrongStatus -> {
                message.value = when (r.status) {
                    TaskStatus.TODO -> "Mulai kerjakan tugas ini terlebih dahulu dengan memindahkannya ke bagian Sedang Dikerjakan."
                    TaskStatus.DONE -> "Tugas ini sudah selesai. Pindahkan kembali ke Sedang Dikerjakan jika ingin menggunakan timer."
                    else -> "Timer hanya bisa digunakan saat tugas sedang dikerjakan."
                }
            }
        }
    }

    fun pauseTimer(id: String) = viewModelScope.launch { repo.pauseTimer(id) }
    fun stopTimer(id: String) = viewModelScope.launch { repo.stopTimer(id) }
    fun finishIfElapsed(id: String) = viewModelScope.launch { repo.finishIfElapsed(id) }

    fun generateTasksFromAi(instruction: String) = viewModelScope.launch {
        val text = instruction.trim()
        if (text.isEmpty()) { aiError.value = "Tulis dulu rencana belajarmu."; return@launch }
        isGeneratingAi.value = true
        aiError.value = null
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        when (val res = ai.generateTasks(text, today)) {
            is AiResult.Success -> {
                val drafts = res.data.tasks.map { t ->
                    AiTaskDraft(
                        title = t.title.trim(),
                        detail = t.detail.trim(),
                        dueDate = parseIsoDate(t.dueDateIso),
                        subtest = UtbkSubtest.fromCode(t.subtest.uppercase()).code,
                        durationMinutes = t.durationMinutes.toLong().coerceIn(10, 300),
                    )
                }.filter { it.title.isNotBlank() }
                if (drafts.isEmpty()) {
                    aiError.value = res.data.needsClarification ?: "AI belum bisa membuat daftar tugas dari permintaan ini. Coba jelaskan lebih spesifik."
                } else {
                    aiDrafts.value = drafts
                    if (!res.data.needsClarification.isNullOrBlank()) message.value = res.data.needsClarification
                }
            }
            is AiResult.Failure -> {
                aiError.value = res.message
            }
        }
        isGeneratingAi.value = false
    }

    fun updateDraft(localId: String, transform: (AiTaskDraft) -> AiTaskDraft) {
        aiDrafts.value = aiDrafts.value.map { if (it.localId == localId) transform(it) else it }
    }

    fun removeDraft(localId: String) {
        aiDrafts.value = aiDrafts.value.filterNot { it.localId == localId }
    }

    fun clearDrafts() { aiDrafts.value = emptyList(); aiError.value = null }

    fun saveDrafts() = viewModelScope.launch {
        val drafts = aiDrafts.value
        if (drafts.isEmpty()) { aiError.value = "Tidak ada tugas untuk disimpan."; return@launch }
        var saved = 0
        for (d in drafts) {
            val title = d.title.trim()
            if (title.isBlank()) continue
            repo.upsert(
                title = title,
                detail = d.detail,
                dueDate = d.dueDate,
                subtest = d.subtest,
                timerDurationMs = d.durationMinutes.coerceAtLeast(5) * 60_000L,
            )
            saved++
        }
        if (saved == 0) {
            aiError.value = "Tidak ada tugas valid untuk disimpan."
        } else {
            aiDrafts.value = emptyList()
            aiError.value = null
            message.value = "$saved tugas berhasil disimpan ke Belum Dikerjakan."
        }
    }

    private fun parseIsoDate(iso: String?): Long? {
        val s = iso?.trim().orEmpty()
        if (s.isBlank() || s.equals("null", true)) return null
        return runCatching {
            LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()
    }
}
