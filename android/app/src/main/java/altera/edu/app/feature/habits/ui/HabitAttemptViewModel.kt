package altera.edu.app.feature.habits.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.habits.data.HABIT_DURATION_MS
import altera.edu.app.feature.habits.data.HabitAttemptSnapshot
import altera.edu.app.feature.habits.data.HabitAttemptStatus
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitOperationException
import altera.edu.app.feature.habits.data.HabitQuestionEntity
import altera.edu.app.feature.habits.data.HabitTime
import altera.edu.app.feature.habits.data.HabitsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class HabitAttemptUiState(
    val isLoading: Boolean = true,
    val packageId: String = "",
    val category: HabitCategory? = null,
    val status: HabitAttemptStatus = HabitAttemptStatus.READY,
    val questions: List<HabitQuestionEntity> = emptyList(),
    val answers: Map<String, String> = emptyMap(),
    val startedAtEpochMs: Long? = null,
    val deadlineAtEpochMs: Long? = null,
    val remainingSeconds: Long = HABIT_DURATION_MS / 1000L,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val isFinishing: Boolean = false,
)

@HiltViewModel
class HabitAttemptViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: HabitsRepository,
) : ViewModel() {
    private val packageId: String = savedStateHandle.get<String>("packageId")?.takeIf { it.isNotBlank() }.orEmpty()
    private val _ui = MutableStateFlow(HabitAttemptUiState(packageId = packageId))
    val ui: StateFlow<HabitAttemptUiState> = _ui.asStateFlow()

    private val _navigateToResult = MutableStateFlow<String?>(null)
    val navigateToResult: StateFlow<String?> = _navigateToResult.asStateFlow()

    private val answerMutex = Mutex()
    private var latestSnapshot: HabitAttemptSnapshot? = null
    private var observeJob: Job? = null
    private var completionJob: Job? = null
    private var resumeJob: Job? = null
    private var lastCompletionAttemptMs: Long = 0L
    private var resultNavigationSent: Boolean = false
    private var pendingAnswerSaves: Int = 0

    init {
        if (packageId.isBlank()) {
            _ui.update { it.copy(isLoading = false, errorMessage = "Paket Habits tidak ditemukan.") }
        } else {
            observeAttempt()
            startInitialAttempt()
            startTicker()
        }
    }

    private fun observeAttempt() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repo.observeAttempt(packageId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Latihan Habits gagal dimuat. Coba lagi.",
                        )
                    }
                }
                .collect { snapshot ->
                    if (snapshot == null) {
                        latestSnapshot = null
                        _ui.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Paket Habits tidak ditemukan.",
                            )
                        }
                        return@collect
                    }
                    latestSnapshot = snapshot
                    val pkg = snapshot.pkg
                    val status = HabitAttemptStatus.from(pkg.status)
                    val remaining = when (status) {
                        HabitAttemptStatus.IN_PROGRESS -> HabitTime.remainingSeconds(
                            pkg.deadlineAtEpochMs,
                            System.currentTimeMillis(),
                        )
                        HabitAttemptStatus.COMPLETED -> 0L
                        HabitAttemptStatus.READY -> HABIT_DURATION_MS / 1000L
                    }
                    _ui.update { state ->
                        state.copy(
                            isLoading = false,
                            category = HabitCategory.fromCode(pkg.category),
                            status = status,
                            questions = snapshot.questions.sortedBy { it.number },
                            answers = snapshot.answers,
                            startedAtEpochMs = pkg.startedAtEpochMs,
                            deadlineAtEpochMs = pkg.deadlineAtEpochMs,
                            remainingSeconds = remaining,
                            errorMessage = if (status == HabitAttemptStatus.READY) state.errorMessage else null,
                        )
                    }
                    if (status == HabitAttemptStatus.COMPLETED) triggerResultNavigation()
                }
        }
    }

    private fun startInitialAttempt() {
        viewModelScope.launch {
            val result = repo.ensurePackageStartedAndSettled(packageId)
            result.fold(
                onSuccess = { pkg ->
                    if (HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.COMPLETED) {
                        triggerResultNavigation()
                    }
                },
                onFailure = { error ->
                    _ui.update { state ->
                        if (state.status == HabitAttemptStatus.IN_PROGRESS || state.status == HabitAttemptStatus.COMPLETED) {
                            state
                        } else {
                            state.copy(
                                isLoading = false,
                                errorMessage = error.habitMessage("Latihan Habits gagal dimuat. Coba lagi."),
                            )
                        }
                    }
                },
            )
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                val snapshot = latestSnapshot
                if (snapshot != null && HabitAttemptStatus.from(snapshot.pkg.status) == HabitAttemptStatus.IN_PROGRESS) {
                    val now = System.currentTimeMillis()
                    val deadline = snapshot.pkg.deadlineAtEpochMs
                    if (deadline != null) {
                        val remaining = HabitTime.remainingSeconds(deadline, now)
                        if (_ui.value.remainingSeconds != remaining) {
                            _ui.update { it.copy(remainingSeconds = remaining) }
                        }
                        if (now >= deadline && now - lastCompletionAttemptMs >= 2000L) {
                            completeAttempt(now)
                        }
                    }
                }
                delay(200L)
            }
        }
    }

    fun onResume() {
        if (packageId.isBlank() || resumeJob?.isActive == true) return
        resumeJob = viewModelScope.launch {
            try {
                val result = repo.ensurePackageStartedAndSettled(packageId)
                result.fold(
                    onSuccess = { pkg ->
                        if (HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.COMPLETED) {
                            triggerResultNavigation()
                        }
                    },
                    onFailure = { error ->
                        _ui.update { state ->
                            if (state.status == HabitAttemptStatus.IN_PROGRESS || state.status == HabitAttemptStatus.COMPLETED) {
                                state
                            } else {
                                state.copy(
                                    isLoading = false,
                                    errorMessage = error.habitMessage("Latihan Habits gagal dimuat. Coba lagi."),
                                )
                            }
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { state ->
                    if (state.status == HabitAttemptStatus.IN_PROGRESS || state.status == HabitAttemptStatus.COMPLETED) {
                        state
                    } else {
                        state.copy(
                            isLoading = false,
                            errorMessage = "Latihan Habits gagal dimuat. Coba lagi.",
                        )
                    }
                }
            }
        }
    }

    fun retryLoad() {
        if (packageId.isBlank()) return
        _ui.update { it.copy(isLoading = true, errorMessage = null) }
        observeAttempt()
        onResume()
    }

    fun selectAnswer(questionId: String, answer: String) {
        val snapshot = latestSnapshot ?: return
        if (HabitAttemptStatus.from(snapshot.pkg.status) != HabitAttemptStatus.IN_PROGRESS) return
        val now = System.currentTimeMillis()
        val deadline = snapshot.pkg.deadlineAtEpochMs
        if (deadline != null && now >= deadline) {
            completeAttempt(now)
            return
        }
        pendingAnswerSaves++
        viewModelScope.launch {
            try {
                answerMutex.withLock {
                    try {
                        val result = repo.saveAnswer(packageId, questionId, answer, System.currentTimeMillis())
                        result.fold(
                            onSuccess = { _ui.update { it.copy(actionMessage = null) } },
                            onFailure = { error ->
                                when ((error as? HabitOperationException)?.code) {
                                    "EXPIRED", "COMPLETED" -> triggerResultNavigation()
                                    else -> _ui.update {
                                        it.copy(actionMessage = error.habitMessage("Jawaban gagal disimpan. Coba lagi."))
                                    }
                                }
                            },
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _ui.update { it.copy(actionMessage = "Jawaban gagal disimpan. Coba lagi.") }
                    }
                }
            } finally {
                pendingAnswerSaves--
            }
        }
    }

    /**
     * Lets the user leave only after answers that are still being written have
     * settled, so Back never drops the latest selection.
     */
    fun flushAndThen(action: () -> Unit) {
        viewModelScope.launch {
            while (pendingAnswerSaves > 0) delay(20)
            action()
        }
    }

    fun finish() {
        val snapshot = latestSnapshot ?: return
        when (HabitAttemptStatus.from(snapshot.pkg.status)) {
            HabitAttemptStatus.COMPLETED -> triggerResultNavigation()
            HabitAttemptStatus.READY -> return
            HabitAttemptStatus.IN_PROGRESS -> completeAttempt(System.currentTimeMillis())
        }
    }

    private fun completeAttempt(nowMs: Long) {
        if (completionJob?.isActive == true) return
        lastCompletionAttemptMs = nowMs
        _ui.update { it.copy(isFinishing = true) }
        completionJob = viewModelScope.launch {
            try {
                val result = repo.completePackage(packageId, nowMs)
                result.fold(
                    onSuccess = {
                        _ui.update { it.copy(isFinishing = false) }
                        triggerResultNavigation()
                    },
                    onFailure = { error ->
                        _ui.update {
                            it.copy(
                                isFinishing = false,
                                actionMessage = error.habitMessage("Hasil Habits gagal disimpan. Coba lagi."),
                            )
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        isFinishing = false,
                        actionMessage = "Hasil Habits gagal disimpan. Coba lagi.",
                    )
                }
            }
        }
    }

    private fun triggerResultNavigation() {
        if (resultNavigationSent || packageId.isBlank()) return
        resultNavigationSent = true
        _navigateToResult.value = packageId
    }

    fun consumeResultNavigation() {
        _navigateToResult.value = null
    }

    fun dismissActionMessage() {
        _ui.update { it.copy(actionMessage = null) }
    }
}

internal fun Throwable.habitMessage(fallback: String): String = when (this) {
    is HabitOperationException -> message
    is altera.edu.app.feature.habits.data.HabitGenerationException -> message
    else -> fallback
}
