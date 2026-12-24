package altera.edu.app.feature.tryout.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.tryout.data.TryoutGenerationException
import altera.edu.app.feature.tryout.data.TryoutHomeSnapshot
import altera.edu.app.feature.tryout.data.TryoutOperationException
import altera.edu.app.feature.tryout.data.TryoutPackageStatus
import altera.edu.app.feature.tryout.data.TryoutRepository
import altera.edu.app.feature.tryout.data.TryoutSessionStatus
import altera.edu.app.feature.tryout.data.TryoutSubtest
import altera.edu.app.feature.tryout.data.TryoutTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TryoutCardStatus {
    NOT_GENERATED,
    GENERATING,
    READY,
    FAILED,
    IN_PROGRESS,
    COMPLETED,
}

data class TryoutCardUi(
    val subtest: TryoutSubtest,
    val status: TryoutCardStatus,
    val packageId: String? = null,
    val generatedCount: Int = 0,
    val targetCount: Int = 0,
    val errorMessage: String? = null,
    val score: Int? = null,
)

data class TryoutUiState(
    val isLoading: Boolean = true,
    val date: String = "",
    val dateLabel: String = "",
    val cards: List<TryoutCardUi> = emptyList(),
    val sessionId: String? = null,
    val sessionStatus: TryoutSessionStatus? = null,
    val remainingSeconds: Long = 0L,
    val sessionScore: Int? = null,
    val activeGeneration: TryoutSubtest? = null,
    val allPackagesReady: Boolean = false,
    val loadError: String? = null,
    val actionMessage: String? = null,
)

sealed interface TryoutNavigation {
    data class OpenExam(val sessionId: String) : TryoutNavigation
    data class OpenResult(val sessionId: String) : TryoutNavigation
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TryoutViewModel @Inject constructor(
    private val repo: TryoutRepository,
) : ViewModel() {
    private val date = MutableStateFlow(repo.todayDate())
    private val home = MutableStateFlow(TryoutHomeSnapshot(date = date.value, isLoading = true))
    private val activeGeneration = MutableStateFlow<TryoutSubtest?>(null)
    private val generationErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    private val ticker = MutableStateFlow(System.currentTimeMillis())
    private val actionMessage = MutableStateFlow<String?>(null)

    private val _navigation = MutableStateFlow<TryoutNavigation?>(null)
    val navigation: StateFlow<TryoutNavigation?> = _navigation.asStateFlow()

    private var observeJob: Job? = null
    private var recoveryJob: Job? = null
    private var settleJob: Job? = null
    private var startJob: Job? = null

    val ui: StateFlow<TryoutUiState> = combine(
        home,
        activeGeneration,
        generationErrors,
        ticker,
        actionMessage,
    ) { snapshot: TryoutHomeSnapshot, generating: TryoutSubtest?, errors: Map<String, String>, now: Long, message: String? ->
        val packagesByCode = snapshot.packages.associateBy { it.subtestCode }
        val cards = TryoutSubtest.ordered.map { subtest ->
            val pkg = packagesByCode[subtest.code]
            val dbStatus = pkg?.let { TryoutPackageStatus.from(it.status) } ?: TryoutPackageStatus.NOT_GENERATED
            val status = when {
                generating == subtest -> TryoutCardStatus.GENERATING
                dbStatus == TryoutPackageStatus.NOT_GENERATED -> TryoutCardStatus.NOT_GENERATED
                dbStatus == TryoutPackageStatus.GENERATING -> TryoutCardStatus.GENERATING
                dbStatus == TryoutPackageStatus.READY -> TryoutCardStatus.READY
                dbStatus == TryoutPackageStatus.FAILED -> TryoutCardStatus.FAILED
                dbStatus == TryoutPackageStatus.IN_PROGRESS -> TryoutCardStatus.IN_PROGRESS
                else -> TryoutCardStatus.COMPLETED
            }
            TryoutCardUi(
                subtest = subtest,
                status = status,
                packageId = pkg?.packageId,
                generatedCount = pkg?.generatedQuestionCount ?: 0,
                targetCount = pkg?.targetQuestionCount ?: subtest.questionCount,
                errorMessage = when (status) {
                    TryoutCardStatus.GENERATING, TryoutCardStatus.READY -> null
                    TryoutCardStatus.FAILED -> errors[subtest.code] ?: pkg?.lastError
                    TryoutCardStatus.NOT_GENERATED -> errors[subtest.code]
                    else -> null
                },
                score = if (status == TryoutCardStatus.COMPLETED) snapshot.sessionScore else null,
            )
        }
        val allReady = TryoutSubtest.ordered.all { subtest ->
            val pkg = packagesByCode[subtest.code]
            pkg != null &&
                TryoutPackageStatus.from(pkg.status) == TryoutPackageStatus.READY &&
                pkg.generatedQuestionCount == subtest.questionCount
        }
        val session = snapshot.session
        val sessionStatus = session?.let { TryoutSessionStatus.from(it.status) }
        val remaining = if (sessionStatus == TryoutSessionStatus.IN_PROGRESS) {
            TryoutTime.remainingSeconds(session.deadlineAtEpochMs, now)
        } else {
            0L
        }
        TryoutUiState(
            isLoading = snapshot.isLoading,
            date = snapshot.date,
            dateLabel = TryoutTime.dateLabel(snapshot.date),
            cards = cards,
            sessionId = session?.sessionId,
            sessionStatus = sessionStatus,
            remainingSeconds = remaining,
            sessionScore = snapshot.sessionScore,
            activeGeneration = generating,
            allPackagesReady = allReady,
            loadError = snapshot.errorMessage,
            actionMessage = message,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TryoutUiState(
            isLoading = true,
            date = date.value,
            dateLabel = TryoutTime.dateLabel(date.value),
        ),
    )

    init {
        startObservingDate()
        recoverInterruptedAsync()
        startTicker()
        settleExpiredAsync()
    }

    private fun startObservingDate() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            date.flatMapLatest { currentDate ->
                repo.observeHome(currentDate)
                    .onStart { emit(TryoutHomeSnapshot(date = currentDate, isLoading = true)) }
                    .catch { e ->
                        if (e is CancellationException) throw e
                        emit(
                            TryoutHomeSnapshot(
                                date = currentDate,
                                errorMessage = "Data Tryout gagal dimuat. Coba lagi.",
                            )
                        )
                    }
            }.collect { snapshot ->
                home.value = snapshot
            }
        }
    }

    private fun recoverInterruptedAsync() {
        if (recoveryJob?.isActive == true) return
        recoveryJob = viewModelScope.launch {
            try {
                repo.recoverInterruptedGenerations()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Recovered again on the next resume; generation retries are idempotent.
            }
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                ticker.value = now
                val today = TryoutTime.todayDate(now)
                if (today != date.value) {
                    date.value = today
                    generationErrors.value = emptyMap()
                    actionMessage.value = null
                    settleExpiredAsync()
                } else {
                    val session = home.value.session
                    if (session != null &&
                        TryoutSessionStatus.from(session.status) == TryoutSessionStatus.IN_PROGRESS &&
                        now >= session.deadlineAtEpochMs
                    ) {
                        settleExpiredAsync()
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun settleExpiredAsync() {
        if (settleJob?.isActive == true) return
        val dateForRequest = date.value
        settleJob = viewModelScope.launch {
            try {
                repo.settleExpiredForDate(dateForRequest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The next ticker pass or resume retries settlement.
            }
        }
    }

    fun onResume() {
        val now = System.currentTimeMillis()
        ticker.value = now
        val today = TryoutTime.todayDate(now)
        if (today != date.value) {
            date.value = today
            generationErrors.value = emptyMap()
            actionMessage.value = null
        }
        recoverInterruptedAsync()
        settleExpiredAsync()
    }

    fun retryLoad() {
        startObservingDate()
        recoverInterruptedAsync()
        settleExpiredAsync()
    }

    fun generate(subtest: TryoutSubtest) {
        if (activeGeneration.value != null) return
        val snapshot = home.value
        if (snapshot.session != null) {
            actionMessage.value = "Sesi Tryout hari ini sudah dimulai. Paket soal tidak dapat diubah lagi."
            return
        }
        val existing = snapshot.packages.firstOrNull { it.subtestCode == subtest.code }
        val existingStatus = existing?.let { TryoutPackageStatus.from(it.status) }
        if (existingStatus in setOf(
                TryoutPackageStatus.READY,
                TryoutPackageStatus.IN_PROGRESS,
                TryoutPackageStatus.COMPLETED,
            )
        ) {
            return
        }
        actionMessage.value = null
        generationErrors.value = generationErrors.value - subtest.code
        activeGeneration.value = subtest
        val dateForRequest = date.value
        viewModelScope.launch {
            try {
                val result = repo.generateSubtest(subtest, dateForRequest)
                result.onFailure { error ->
                    if (dateForRequest == date.value) {
                        generationErrors.value = generationErrors.value +
                            (subtest.code to error.tryoutMessage("Gagal membuat paket soal Tryout. Coba lagi."))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (dateForRequest == date.value) {
                    generationErrors.value = generationErrors.value +
                        (subtest.code to "Gagal membuat paket soal Tryout. Coba lagi.")
                }
            } finally {
                if (activeGeneration.value == subtest) activeGeneration.value = null
            }
        }
    }

    fun startTryout() {
        if (startJob?.isActive == true) return
        val current = ui.value
        if (current.sessionStatus == TryoutSessionStatus.COMPLETED) {
            current.sessionId?.let { _navigation.value = TryoutNavigation.OpenResult(it) }
            return
        }
        if (current.sessionStatus == null && !current.allPackagesReady) {
            actionMessage.value = "Siapkan ketujuh paket subtes terlebih dahulu sebelum memulai Tryout."
            return
        }
        actionMessage.value = null
        val dateForRequest = date.value
        startJob = viewModelScope.launch {
            try {
                val result = repo.startSession(dateForRequest)
                result.fold(
                    onSuccess = { session ->
                        _navigation.value = if (TryoutSessionStatus.from(session.status) == TryoutSessionStatus.COMPLETED) {
                            TryoutNavigation.OpenResult(session.sessionId)
                        } else {
                            TryoutNavigation.OpenExam(session.sessionId)
                        }
                    },
                    onFailure = { error ->
                        actionMessage.value = error.tryoutMessage("Sesi Tryout gagal dimulai. Coba lagi.")
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionMessage.value = "Sesi Tryout gagal dimulai. Coba lagi."
            } finally {
                startJob = null
            }
        }
    }

    fun consumeNavigation() {
        _navigation.value = null
    }

    fun dismissActionMessage() {
        actionMessage.value = null
    }
}

internal fun Throwable.tryoutMessage(fallback: String): String = when (this) {
    is TryoutGenerationException -> message
    is TryoutOperationException -> message
    else -> fallback
}
