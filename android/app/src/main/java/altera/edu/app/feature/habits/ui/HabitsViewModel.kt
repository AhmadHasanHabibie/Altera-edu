package altera.edu.app.feature.habits.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import altera.edu.app.feature.habits.data.HabitAttemptStatus
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitDaySnapshot
import altera.edu.app.feature.habits.data.HabitGenerationException
import altera.edu.app.feature.habits.data.HabitOperationException
import altera.edu.app.feature.habits.data.HabitTime
import altera.edu.app.feature.habits.data.HabitsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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

enum class HabitCardStatus {
    NOT_GENERATED,
    GENERATING,
    READY,
    IN_PROGRESS,
    COMPLETED,
}

data class HabitCardUi(
    val category: HabitCategory,
    val status: HabitCardStatus,
    val packageId: String? = null,
    val score: Int? = null,
    val errorMessage: String? = null,
    val remainingSeconds: Long? = null,
)

data class HabitsUiState(
    val isLoading: Boolean = true,
    val date: String = "",
    val dateLabel: String = "",
    val cards: List<HabitCardUi> = emptyList(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val completedToday: Int = 0,
    val loadError: String? = null,
    val actionMessage: String? = null,
)

sealed interface HabitsNavigation {
    data class OpenAttempt(val packageId: String) : HabitsNavigation
    data class OpenResult(val packageId: String) : HabitsNavigation
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val repo: HabitsRepository,
) : ViewModel() {
    private val date = MutableStateFlow(repo.todayDate())
    private val daySnapshot = MutableStateFlow(
        HabitDaySnapshot(date = date.value, isLoading = true)
    )
    private val generating = MutableStateFlow<Set<HabitCategory>>(emptySet())
    private val generationErrors = MutableStateFlow<Map<HabitCategory, String>>(emptyMap())
    private val ticker = MutableStateFlow(System.currentTimeMillis())
    private val actionMessage = MutableStateFlow<String?>(null)

    private val _navigation = MutableStateFlow<HabitsNavigation?>(null)
    val navigation: StateFlow<HabitsNavigation?> = _navigation.asStateFlow()

    private var observeJob: Job? = null
    private var settleJob: Job? = null
    private val generationJobs = mutableMapOf<HabitCategory, Job>()
    private val startJobs = mutableMapOf<HabitCategory, Job>()

    val ui: StateFlow<HabitsUiState> = combine(
        daySnapshot,
        generating,
        generationErrors,
        ticker,
        actionMessage,
    ) { snapshot, generatingSet, errors, now, message ->
        val packagesByCategory = snapshot.packages.associateBy { it.category }
        val cards = HabitCategory.entries.map { category ->
            val pkg = packagesByCategory[category.code]
            val status = when {
                category in generatingSet -> HabitCardStatus.GENERATING
                pkg == null -> HabitCardStatus.NOT_GENERATED
                else -> when (HabitAttemptStatus.from(pkg.status)) {
                    HabitAttemptStatus.READY -> HabitCardStatus.READY
                    HabitAttemptStatus.IN_PROGRESS -> HabitCardStatus.IN_PROGRESS
                    HabitAttemptStatus.COMPLETED -> HabitCardStatus.COMPLETED
                }
            }
            val remaining = if (pkg != null && HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.IN_PROGRESS) {
                HabitTime.remainingSeconds(pkg.deadlineAtEpochMs, now)
            } else {
                null
            }
            HabitCardUi(
                category = category,
                status = status,
                packageId = pkg?.packageId,
                score = pkg?.finalScore,
                errorMessage = errors[category],
                remainingSeconds = remaining,
            )
        }
        HabitsUiState(
            isLoading = snapshot.isLoading,
            date = snapshot.date,
            dateLabel = HabitTime.dateLabel(snapshot.date),
            cards = cards,
            currentStreak = snapshot.stats?.currentStreak ?: 0,
            bestStreak = snapshot.stats?.bestStreak ?: 0,
            completedToday = snapshot.packages.count { HabitAttemptStatus.from(it.status) == HabitAttemptStatus.COMPLETED },
            loadError = snapshot.errorMessage,
            actionMessage = message,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HabitsUiState(
            isLoading = true,
            date = date.value,
            dateLabel = HabitTime.dateLabel(date.value),
        ),
    )

    init {
        startObservingDate()
        startTicker()
        settleExpiredAsync()
    }

    private fun startObservingDate() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            date.flatMapLatest { currentDate ->
                repo.observeDay(currentDate)
                    .onStart { emit(HabitDaySnapshot(date = currentDate, isLoading = true)) }
                    .catch { e ->
                        if (e is CancellationException) throw e
                        emit(
                            HabitDaySnapshot(
                                date = currentDate,
                                errorMessage = "Data Habits gagal dimuat. Coba lagi.",
                            )
                        )
                    }
            }.collect { snapshot ->
                daySnapshot.value = snapshot
            }
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                ticker.value = now
                val today = HabitTime.todayDate(now)
                if (today != date.value) {
                    // New local day: refresh status only. Never request AI here.
                    date.value = today
                    generationErrors.value = emptyMap()
                    actionMessage.value = null
                    settleExpiredAsync()
                } else {
                    val snapshot = daySnapshot.value
                    val hasExpiredAttempt = snapshot.packages.any { pkg ->
                        HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.IN_PROGRESS &&
                            pkg.deadlineAtEpochMs != null && now >= pkg.deadlineAtEpochMs
                    }
                    if (hasExpiredAttempt) settleExpiredAsync()
                }
                delay(1000L)
            }
        }
    }

    private fun settleExpiredAsync() {
        if (settleJob?.isActive == true) return
        settleJob = viewModelScope.launch {
            try {
                repo.settleExpiredAttempts()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Transient DB issues are retried by the next ticker pass.
            }
        }
    }

    fun onResume() {
        val now = System.currentTimeMillis()
        ticker.value = now
        val today = HabitTime.todayDate(now)
        if (today != date.value) {
            date.value = today
            generationErrors.value = emptyMap()
            actionMessage.value = null
        }
        settleExpiredAsync()
    }

    fun retryLoad() {
        startObservingDate()
        settleExpiredAsync()
    }

    fun generate(category: HabitCategory) {
        if (category in generating.value || generationJobs[category]?.isActive == true) return
        generationErrors.value = generationErrors.value - category
        actionMessage.value = null
        generating.value = generating.value + category
        val dateForRequest = date.value
        generationJobs[category] = viewModelScope.launch {
            try {
                val result = repo.generateHabits(category, dateForRequest)
                result.onFailure { error ->
                    if (dateForRequest == date.value) {
                        val message = when (error) {
                            is HabitGenerationException -> error.message
                            else -> "Gagal membuat soal Habits. Coba lagi."
                        }
                        generationErrors.value = generationErrors.value + (category to message)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (dateForRequest == date.value) {
                    generationErrors.value = generationErrors.value +
                        (category to "Gagal membuat soal Habits. Coba lagi.")
                }
            } finally {
                generating.value = generating.value - category
                generationJobs.remove(category)
            }
        }
    }

    fun retryGenerate(category: HabitCategory) = generate(category)

    fun startHabit(category: HabitCategory) {
        val pkg = daySnapshot.value.packages.firstOrNull { it.category == category.code }
        if (pkg == null) {
            actionMessage.value = "Buat Habits terlebih dahulu sebelum mulai mengerjakan."
            return
        }
        if (HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.COMPLETED) {
            _navigation.value = HabitsNavigation.OpenResult(pkg.packageId)
            return
        }
        if (startJobs[category]?.isActive == true) return
        startJobs[category] = viewModelScope.launch {
            try {
                val result = repo.ensurePackageStartedAndSettled(pkg.packageId)
                result.fold(
                    onSuccess = { updated ->
                        _navigation.value = if (HabitAttemptStatus.from(updated.status) == HabitAttemptStatus.COMPLETED) {
                            HabitsNavigation.OpenResult(updated.packageId)
                        } else {
                            HabitsNavigation.OpenAttempt(updated.packageId)
                        }
                    },
                    onFailure = { error ->
                        actionMessage.value = when (error) {
                            is HabitOperationException -> error.message
                            else -> "Latihan Habits gagal dimulai. Coba lagi."
                        }
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                actionMessage.value = "Latihan Habits gagal dimulai. Coba lagi."
            } finally {
                startJobs.remove(category)
            }
        }
    }

    fun openResult(packageId: String) {
        if (packageId.isNotBlank()) {
            _navigation.value = HabitsNavigation.OpenResult(packageId)
        }
    }

    fun consumeNavigation() {
        _navigation.value = null
    }

    fun dismissActionMessage() {
        actionMessage.value = null
    }
}
