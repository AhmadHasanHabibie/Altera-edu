package altera.edu.app.feature.tryout.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.tryout.data.TRYOUT_TOTAL_DURATION_MS
import altera.edu.app.feature.tryout.data.TryoutCompletionReason
import altera.edu.app.feature.tryout.data.TryoutExamQuestion
import altera.edu.app.feature.tryout.data.TryoutExamSnapshot
import altera.edu.app.feature.tryout.data.TryoutOperationException
import altera.edu.app.feature.tryout.data.TryoutRepository
import altera.edu.app.feature.tryout.data.TryoutSessionStatus
import altera.edu.app.feature.tryout.data.TryoutSubtest
import altera.edu.app.feature.tryout.data.TryoutTime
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

data class TryoutExamUiState(
    val isLoading: Boolean = true,
    val sessionId: String = "",
    val status: TryoutSessionStatus = TryoutSessionStatus.IN_PROGRESS,
    val questions: List<TryoutExamQuestion> = emptyList(),
    val answers: Map<String, String?> = emptyMap(),
    val currentIndex: Int = 0,
    val remainingSeconds: Long = TRYOUT_TOTAL_DURATION_MS / 1000L,
    val violationCount: Int = 0,
    val isFinishing: Boolean = false,
    val errorMessage: String? = null,
    val actionMessage: String? = null,
    val showViolationDialog: Boolean = false,
)

@HiltViewModel
class TryoutExamViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: TryoutRepository,
) : ViewModel() {
    private val sessionId: String = savedStateHandle.get<String>("sessionId")?.takeIf { it.isNotBlank() }.orEmpty()
    private val _ui = MutableStateFlow(TryoutExamUiState(sessionId = sessionId))
    val ui: StateFlow<TryoutExamUiState> = _ui.asStateFlow()

    private val _navigateToResult = MutableStateFlow<String?>(null)
    val navigateToResult: StateFlow<String?> = _navigateToResult.asStateFlow()

    private var latestSnapshot: TryoutExamSnapshot? = null
    private val optimisticAnswers = mutableMapOf<String, String?>()
    private val pendingSaves = LinkedHashMap<String, String?>()
    private val flushMutex = Mutex()

    private var observeJob: Job? = null
    private var resumeJob: Job? = null
    private var debounceJob: Job? = null
    private var completionJob: Job? = null
    private var exitJob: Job? = null
    private var indexInitialized = false
    private var lastCompletionAttemptMs = 0L
    private var resultNavigationSent = false

    init {
        if (sessionId.isBlank()) {
            _ui.update { it.copy(isLoading = false, errorMessage = "Sesi Tryout tidak ditemukan.") }
        } else {
            observeExam()
            startTicker()
        }
    }

    private fun observeExam() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repo.observeExam(sessionId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Sesi Tryout gagal dimuat. Coba lagi.",
                        )
                    }
                }
                .collect { snapshot ->
                    if (snapshot == null) {
                        latestSnapshot = null
                        _ui.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Sesi Tryout tidak ditemukan.",
                            )
                        }
                        return@collect
                    }
                    latestSnapshot = snapshot
                    val status = TryoutSessionStatus.from(snapshot.session.status)
                    val now = System.currentTimeMillis()
                    val remaining = when (status) {
                        TryoutSessionStatus.IN_PROGRESS ->
                            TryoutTime.remainingSeconds(snapshot.session.deadlineAtEpochMs, now)
                        TryoutSessionStatus.COMPLETED -> 0L
                    }
                    _ui.update { state ->
                        val initialIndex = if (!indexInitialized) {
                            indexInitialized = true
                            snapshot.session.currentQuestionIndex
                        } else {
                            state.currentIndex
                        }
                        val safeIndex = initialIndex.coerceIn(0, (snapshot.questions.size - 1).coerceAtLeast(0))
                        state.copy(
                            isLoading = false,
                            status = status,
                            questions = snapshot.questions,
                            answers = snapshot.answers + optimisticAnswers,
                            currentIndex = safeIndex,
                            remainingSeconds = remaining,
                            violationCount = snapshot.violationCount,
                            errorMessage = null,
                        )
                    }
                    if (status == TryoutSessionStatus.COMPLETED) triggerResultNavigation()
                }
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                val snapshot = latestSnapshot
                if (snapshot != null && TryoutSessionStatus.from(snapshot.session.status) == TryoutSessionStatus.IN_PROGRESS) {
                    val now = System.currentTimeMillis()
                    val remaining = TryoutTime.remainingSeconds(snapshot.session.deadlineAtEpochMs, now)
                    if (_ui.value.remainingSeconds != remaining) {
                        _ui.update { it.copy(remainingSeconds = remaining) }
                    }
                    if (now >= snapshot.session.deadlineAtEpochMs &&
                        completionJob?.isActive != true &&
                        now - lastCompletionAttemptMs >= 2000L
                    ) {
                        completeSession(TryoutCompletionReason.TIME_EXPIRED, System.currentTimeMillis())
                    }
                }
                delay(200L)
            }
        }
    }

    fun onResume() {
        if (sessionId.isBlank() || resumeJob?.isActive == true) return
        resumeJob = viewModelScope.launch {
            try {
                val result = repo.ensureSessionRecovered(sessionId, System.currentTimeMillis())
                result.fold(
                    onSuccess = { session ->
                        if (TryoutSessionStatus.from(session.status) == TryoutSessionStatus.COMPLETED) {
                            triggerResultNavigation()
                        }
                    },
                    onFailure = { error ->
                        _ui.update { state ->
                            if (latestSnapshot != null) {
                                state
                            } else {
                                state.copy(
                                    isLoading = false,
                                    errorMessage = error.tryoutMessage("Sesi Tryout gagal dimuat. Coba lagi."),
                                )
                            }
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { state ->
                    if (latestSnapshot != null) {
                        state
                    } else {
                        state.copy(
                            isLoading = false,
                            errorMessage = "Sesi Tryout gagal dimuat. Coba lagi.",
                        )
                    }
                }
            }
        }
    }

    fun retryLoad() {
        if (sessionId.isBlank()) return
        _ui.update { it.copy(isLoading = true, errorMessage = null) }
        observeExam()
        onResume()
    }

    fun selectAnswer(questionId: String, answer: String?, immediate: Boolean = false) {
        val snapshot = latestSnapshot ?: return
        if (TryoutSessionStatus.from(snapshot.session.status) != TryoutSessionStatus.IN_PROGRESS) return
        val now = System.currentTimeMillis()
        if (now >= snapshot.session.deadlineAtEpochMs) {
            completeSession(TryoutCompletionReason.TIME_EXPIRED, now)
            return
        }
        val clean = answer?.takeIf { it.isNotBlank() }
        optimisticAnswers[questionId] = clean
        pendingSaves[questionId] = clean
        _ui.update { state ->
            state.copy(
                answers = state.answers + (questionId to clean),
                actionMessage = null,
            )
        }
        debounceJob?.cancel()
        if (immediate) {
            viewModelScope.launch { flushPendingAnswers() }
        } else {
            debounceJob = viewModelScope.launch {
                delay(300L)
                flushPendingAnswers()
            }
        }
    }

    private suspend fun flushPendingAnswers(): Boolean = flushMutex.withLock {
        if (pendingSaves.isEmpty()) return@withLock true
        val batch = pendingSaves.toMap()
        pendingSaves.clear()
        var allSaved = true
        for ((questionId, answer) in batch) {
            val result = repo.saveAnswer(sessionId, questionId, answer, System.currentTimeMillis())
            result.fold(
                onSuccess = { },
                onFailure = { error ->
                    val code = (error as? TryoutOperationException)?.code
                    when (code) {
                        "SESSION_EXPIRED" -> {
                            triggerCompletionAsync(TryoutCompletionReason.TIME_EXPIRED)
                            return@withLock false
                        }
                        "SESSION_COMPLETED" -> {
                            triggerResultNavigation()
                            return@withLock false
                        }
                        else -> {
                            allSaved = false
                            if (!pendingSaves.containsKey(questionId)) {
                                pendingSaves[questionId] = answer
                            }
                            _ui.update { state ->
                                val message = error.tryoutMessage("Jawaban gagal disimpan. Coba lagi.")
                                state.copy(actionMessage = state.actionMessage ?: message)
                            }
                        }
                    }
                },
            )
        }
        allSaved
    }

    private fun triggerCompletionAsync(reason: TryoutCompletionReason) {
        if (completionJob?.isActive == true) return
        viewModelScope.launch { completeSession(reason, System.currentTimeMillis()) }
    }

    fun goToQuestion(index: Int) {
        val state = _ui.value
        if (state.isFinishing || state.status != TryoutSessionStatus.IN_PROGRESS || state.questions.isEmpty()) return
        val target = index.coerceIn(0, state.questions.lastIndex)
        if (target == state.currentIndex) return
        _ui.update { it.copy(currentIndex = target, actionMessage = null) }
        viewModelScope.launch {
            debounceJob?.cancel()
            flushPendingAnswers()
            repo.updateCurrentQuestionIndex(sessionId, target, System.currentTimeMillis())
        }
    }

    fun jumpToSubtest(code: String) {
        val state = _ui.value
        val index = state.questions.indexOfFirst { it.subtestCode.equals(code, ignoreCase = true) }
        if (index >= 0) goToQuestion(index)
    }

    fun finish() {
        val snapshot = latestSnapshot ?: return
        if (TryoutSessionStatus.from(snapshot.session.status) == TryoutSessionStatus.COMPLETED) {
            triggerResultNavigation()
            return
        }
        completeSession(TryoutCompletionReason.MANUAL, System.currentTimeMillis())
    }

    private fun completeSession(reason: TryoutCompletionReason, nowMs: Long) {
        if (completionJob?.isActive == true) return
        lastCompletionAttemptMs = nowMs
        _ui.update { it.copy(isFinishing = true) }
        completionJob = viewModelScope.launch {
            try {
                debounceJob?.cancel()
                val flushed = flushPendingAnswers()
                if (reason == TryoutCompletionReason.MANUAL && !flushed) {
                    val currentStatus = latestSnapshot?.let { TryoutSessionStatus.from(it.session.status) }
                    if (currentStatus != TryoutSessionStatus.COMPLETED) {
                        _ui.update { state ->
                            state.copy(
                                isFinishing = false,
                                actionMessage = state.actionMessage
                                    ?: "Jawaban belum tersimpan. Coba lagi sebelum menyelesaikan Tryout.",
                            )
                        }
                        return@launch
                    }
                }
                val result = repo.finalizeSession(sessionId, reason, System.currentTimeMillis())
                result.fold(
                    onSuccess = {
                        _ui.update { it.copy(isFinishing = false) }
                        triggerResultNavigation()
                    },
                    onFailure = { error ->
                        _ui.update {
                            it.copy(
                                isFinishing = false,
                                actionMessage = error.tryoutMessage("Hasil Tryout gagal disimpan. Coba lagi."),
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
                        actionMessage = "Hasil Tryout gagal disimpan. Coba lagi.",
                    )
                }
            } finally {
                completionJob = null
            }
        }
    }

    fun onAppBackgrounded(recordViolation: Boolean) {
        viewModelScope.launch {
            val snapshot = latestSnapshot
            val active = snapshot != null &&
                TryoutSessionStatus.from(snapshot.session.status) == TryoutSessionStatus.IN_PROGRESS &&
                System.currentTimeMillis() < snapshot.session.deadlineAtEpochMs
            if (recordViolation && active && !_ui.value.isFinishing) {
                val result = repo.recordViolation(
                    sessionId = sessionId,
                    violationType = "APP_BACKGROUND",
                    detail = "Aplikasi keluar dari layar ujian.",
                    nowMs = System.currentTimeMillis(),
                )
                result.onSuccess { count ->
                    _ui.update {
                        it.copy(
                            violationCount = maxOf(it.violationCount, count),
                            showViolationDialog = true,
                        )
                    }
                }
            }
            debounceJob?.cancel()
            flushPendingAnswers()
        }
    }

    fun onAppForegrounded() {
        onResume()
    }

    fun flushAndThen(after: () -> Unit) {
        if (exitJob?.isActive == true) return
        exitJob = viewModelScope.launch {
            try {
                debounceJob?.cancel()
                flushPendingAnswers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Best-effort flush; answers already written remain stored.
            } finally {
                exitJob = null
            }
            after()
        }
    }

    fun dismissViolationDialog() {
        _ui.update { it.copy(showViolationDialog = false) }
    }

    fun dismissActionMessage() {
        _ui.update { it.copy(actionMessage = null) }
    }

    fun consumeResultNavigation() {
        _navigateToResult.value = null
    }

    private fun triggerResultNavigation() {
        if (resultNavigationSent || sessionId.isBlank()) return
        resultNavigationSent = true
        _navigateToResult.value = sessionId
    }
}
