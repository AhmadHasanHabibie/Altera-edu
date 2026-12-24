package altera.edu.app.feature.habits.data

import altera.edu.app.core.database.AlteraDatabase
import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import altera.edu.app.feature.dailylearning.data.DailyMaterialDao
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitsRepository @Inject constructor(
    private val db: AlteraDatabase,
    private val packageDao: HabitPackageDao,
    private val questionDao: HabitQuestionDao,
    private val answerDao: HabitAnswerDao,
    private val completionDao: HabitDailyCompletionDao,
    private val streakDao: HabitStreakDao,
    private val materialDao: DailyMaterialDao,
    private val ai: AiGatewayRepository,
    private val json: Json,
) {
    private val generateLocks = ConcurrentHashMap<String, Mutex>()
    private val aiRequestMutex = Mutex()

    fun todayDate(): String = HabitTime.todayDate()

    fun observeDay(date: String): Flow<HabitDaySnapshot> =
        combine(packageDao.observeByDate(date), streakDao.observe()) { packages, stats ->
            HabitDaySnapshot(date = date, packages = packages, stats = stats)
        }

    fun observeAttempt(packageId: String): Flow<HabitAttemptSnapshot?> =
        combine(
            packageDao.observeById(packageId),
            questionDao.observeByPackage(packageId),
            answerDao.observeByPackage(packageId),
        ) { pkg, questions, answers ->
            if (pkg == null) {
                null
            } else {
                HabitAttemptSnapshot(
                    pkg = pkg,
                    questions = questions,
                    answers = answers.associate { it.questionId to it.selectedAnswer },
                )
            }
        }

    fun observeHistory(): Flow<List<HabitPackageEntity>> = packageDao.observeCompleted()

    suspend fun generateHabits(
        category: HabitCategory,
        dateIso: String = todayDate(),
    ): Result<HabitPackageEntity> {
        val lock = generateLocks.getOrPut("${category.code}|$dateIso") { Mutex() }
        return lock.withLock {
            val existing = try {
                packageDao.getByCategoryAndDate(category.code, dateIso)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withLock Result.failure(
                    HabitGenerationException("DB_ERROR", "Data Habits gagal dibaca. Coba lagi.")
                )
            }
            if (existing != null) return@withLock Result.success(existing)

            val materials = try {
                loadMaterials(category, dateIso)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withLock Result.failure(
                    HabitGenerationException("DB_ERROR", "Materi Learning gagal dimuat. Coba lagi.")
                )
            }
            if (materials.isEmpty()) {
                return@withLock Result.failure(
                    HabitGenerationException("NO_MATERIAL", noMaterialMessage(category))
                )
            }

            val aiResult = try {
                // Serialize Habits AI calls so multiple categories never call
                // models in parallel; the global ALTERA router still picks the model.
                aiRequestMutex.withLock {
                    ai.generateHabitQuiz(category, dateIso, materials)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@withLock Result.failure(
                    HabitGenerationException("AI_ERROR", "Gagal menyiapkan soal Habits. Coba lagi.")
                )
            }

            when (aiResult) {
                is AiResult.Success -> saveGenerated(category, dateIso, aiResult.data)
                is AiResult.Failure -> Result.failure(
                    HabitGenerationException(aiResult.code, generationFailureMessage(aiResult))
                )
            }
        }
    }

    private suspend fun loadMaterials(category: HabitCategory, dateIso: String): List<HabitMaterialSource> {
        val entities = materialDao.getReadyByDateAndSubtests(
            date = dateIso,
            subtestIds = category.sourceSubtests.map { it.code },
        )
        val bySubtest = entities.groupBy { it.subtestId }
        return category.sourceSubtests.mapNotNull { subtest ->
            val material = bySubtest[subtest.code].orEmpty().firstOrNull { it.contentMarkdown.isNotBlank() }
                ?: return@mapNotNull null
            HabitMaterialSource(
                id = material.id,
                subtestCode = subtest.code,
                subtestTitle = subtest.title,
                title = material.title.ifBlank { subtest.title },
                topic = material.topic,
                summary = material.summary,
                contentMarkdown = material.contentMarkdown,
            )
        }.take(2)
    }

    private fun noMaterialMessage(category: HabitCategory): String =
        "Materi Learning ${category.title} (${category.sourceLabel}) untuk hari ini belum tersedia. " +
            "Buka menu Belajar untuk menyiapkan materi terlebih dahulu, lalu coba lagi."

    private fun generationFailureMessage(failure: AiResult.Failure): String = when (failure.code) {
        "OFFLINE" -> "Kamu sedang offline. Sambungkan internet lalu coba lagi."
        "NO_API_KEY" -> "API key Gemini belum diisi. Isi di Pengaturan lalu coba lagi."
        "TIMEOUT" -> "Permintaan AI terlalu lama. Coba lagi sebentar."
        "NO_MODEL" -> "Model AI sedang tidak tersedia. Coba lagi nanti atau cek Pengaturan."
        "AI_INVALID_OUTPUT" -> "Soal dari AI belum valid. Coba lagi ya."
        else -> failure.message.ifBlank { "Gagal membuat soal Habits. Coba lagi." }
    }

    private suspend fun saveGenerated(
        category: HabitCategory,
        dateIso: String,
        generated: HabitGeneratedQuiz,
    ): Result<HabitPackageEntity> {
        return try {
            val saved = db.withTransaction {
                val existing = packageDao.getByCategoryAndDate(category.code, dateIso)
                if (existing != null) return@withTransaction existing

                val packageId = UUID.randomUUID().toString()
                val pkg = HabitPackageEntity(
                    packageId = packageId,
                    category = category.code,
                    packageDate = dateIso,
                    status = HabitAttemptStatus.READY.name,
                    createdAtEpochMs = System.currentTimeMillis(),
                    sourceMaterialIdsJson = json.encodeToString(generated.sourceMaterialIds),
                )
                packageDao.insert(pkg)

                val questionEntities = generated.questions.mapIndexed { index, question ->
                    HabitQuestionEntity(
                        questionId = UUID.randomUUID().toString(),
                        packageId = packageId,
                        number = question.number.takeIf { it > 0 } ?: (index + 1),
                        questionText = question.questionText,
                        optionA = question.options["A"].orEmpty(),
                        optionB = question.options["B"].orEmpty(),
                        optionC = question.options["C"].orEmpty(),
                        optionD = question.options["D"].orEmpty(),
                        optionE = question.options["E"].orEmpty(),
                        correctAnswer = question.correctAnswer,
                        explanation = question.explanation,
                        difficulty = question.difficulty,
                    )
                }
                questionDao.insertAll(questionEntities)
                pkg
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                HabitGenerationException("DB_ERROR", "Paket soal gagal disimpan. Coba lagi.")
            )
        }
    }

    suspend fun settleExpiredAttempts(nowMs: Long = System.currentTimeMillis()) {
        val expired = try {
            packageDao.getExpiredInProgress(nowMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        for (pkg in expired) {
            try {
                completePackage(pkg.packageId, nowMs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep settling other expired attempts; never crash the screen.
            }
        }
    }

    /**
     * Starts a READY package once, or returns the existing IN_PROGRESS package
     * without resetting its deadline. If the stored deadline already passed,
     * completes it immediately using the stored answers.
     */
    suspend fun ensurePackageStartedAndSettled(
        packageId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<HabitPackageEntity> {
        return try {
            db.withTransaction {
                val pkg = packageDao.getById(packageId)
                    ?: return@withTransaction Result.failure(
                        HabitOperationException("NOT_FOUND", "Paket Habits tidak ditemukan.")
                    )
                when (HabitAttemptStatus.from(pkg.status)) {
                    HabitAttemptStatus.COMPLETED -> Result.success(pkg)
                    HabitAttemptStatus.READY -> {
                        packageDao.markInProgress(
                            packageId = packageId,
                            startedAt = nowMs,
                            deadlineAt = nowMs + HABIT_DURATION_MS,
                        )
                        val updated = packageDao.getById(packageId)
                        if (updated == null) {
                            Result.failure(HabitOperationException("NOT_FOUND", "Paket Habits tidak ditemukan."))
                        } else {
                            Result.success(updated)
                        }
                    }
                    HabitAttemptStatus.IN_PROGRESS -> {
                        val deadline = pkg.deadlineAtEpochMs
                        if (deadline != null && nowMs >= deadline) {
                            val completion = completeInternal(pkg, nowMs)
                            completion.fold(
                                onSuccess = {
                                    val updated = packageDao.getById(packageId) ?: pkg
                                    Result.success(updated)
                                },
                                onFailure = { Result.failure(it) },
                            )
                        } else {
                            Result.success(pkg)
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(HabitOperationException("DB_ERROR", "Latihan Habits gagal dimuat. Coba lagi."))
        }
    }

    suspend fun saveAnswer(
        packageId: String,
        questionId: String,
        selectedAnswer: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        val selected = selectedAnswer.trim().uppercase(Locale.ROOT)
        if (selected !in listOf("A", "B", "C", "D", "E")) {
            return Result.failure(HabitOperationException("INVALID_ANSWER", "Pilihan jawaban tidak valid."))
        }
        return try {
            db.withTransaction {
                val pkg = packageDao.getById(packageId)
                    ?: return@withTransaction Result.failure(
                        HabitOperationException("NOT_FOUND", "Paket Habits tidak ditemukan.")
                    )
                when (HabitAttemptStatus.from(pkg.status)) {
                    HabitAttemptStatus.COMPLETED -> return@withTransaction Result.failure(
                        HabitOperationException("COMPLETED", "Latihan sudah selesai. Jawaban dikunci.")
                    )
                    HabitAttemptStatus.READY -> return@withTransaction Result.failure(
                        HabitOperationException("NOT_STARTED", "Latihan belum dimulai.")
                    )
                    HabitAttemptStatus.IN_PROGRESS -> Unit
                }
                val deadline = pkg.deadlineAtEpochMs
                if (deadline != null && nowMs >= deadline) {
                    val completion = completeInternal(pkg, nowMs)
                    return@withTransaction if (completion.isSuccess) {
                        Result.failure(
                            HabitOperationException("EXPIRED", "Waktu pengerjaan Habits sudah habis.")
                        )
                    } else {
                        Result.failure(
                            completion.exceptionOrNull()
                                ?: HabitOperationException("DB_ERROR", "Latihan gagal diselesaikan.")
                        )
                    }
                }
                val question = questionDao.getById(questionId)
                if (question == null || question.packageId != packageId) {
                    return@withTransaction Result.failure(
                        HabitOperationException("QUESTION_NOT_FOUND", "Soal tidak ditemukan.")
                    )
                }
                answerDao.upsert(
                    HabitAnswerEntity(
                        packageId = packageId,
                        questionId = questionId,
                        selectedAnswer = selected,
                        answeredAtEpochMs = nowMs,
                    )
                )
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(HabitOperationException("DB_ERROR", "Jawaban gagal disimpan. Coba lagi."))
        }
    }

    suspend fun completePackage(
        packageId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<HabitCompletion> {
        return try {
            db.withTransaction {
                val pkg = packageDao.getById(packageId)
                    ?: return@withTransaction Result.failure(
                        HabitOperationException("NOT_FOUND", "Paket Habits tidak ditemukan.")
                    )
                completeInternal(pkg, nowMs)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(HabitOperationException("DB_ERROR", "Hasil Habits gagal disimpan. Coba lagi."))
        }
    }

    /**
     * Must be called inside a Room transaction.
     */
    private suspend fun completeInternal(
        pkg: HabitPackageEntity,
        nowMs: Long,
    ): Result<HabitCompletion> {
        if (HabitAttemptStatus.from(pkg.status) == HabitAttemptStatus.COMPLETED) {
            return Result.success(pkg.toCompletion())
        }
        if (HabitAttemptStatus.from(pkg.status) != HabitAttemptStatus.IN_PROGRESS) {
            return Result.failure(HabitOperationException("NOT_STARTED", "Latihan Habits belum dimulai."))
        }

        val questions = questionDao.getByPackage(pkg.packageId)
        if (questions.size != HABIT_QUESTION_COUNT) {
            return Result.failure(
                HabitOperationException(
                    "INVALID_PACKAGE",
                    "Paket soal tidak lengkap. Kembali ke Habits lalu coba lagi."
                )
            )
        }
        val answers = answerDao.getByPackage(pkg.packageId).associate { it.questionId to it.selectedAnswer }
        val scoring = HabitScoring.scoreQuestionResults(
            correctByQuestion = questions.associate { it.questionId to it.correctAnswer },
            answers = answers,
        )
        val startedAt = pkg.startedAtEpochMs
        val deadline = pkg.deadlineAtEpochMs
        val effectiveEnd = if (deadline != null && nowMs > deadline) deadline else nowMs
        val durationSeconds = if (startedAt != null) {
            ((effectiveEnd - startedAt).coerceAtLeast(0L) / 1000L)
        } else {
            0L
        }

        val updated = packageDao.markCompleted(
            packageId = pkg.packageId,
            score = scoring.score,
            correct = scoring.correct,
            wrong = scoring.wrong,
            unanswered = scoring.unanswered,
            completedAt = nowMs,
            durationSeconds = durationSeconds,
        )
        if (updated == 0) {
            val latest = packageDao.getById(pkg.packageId)
                ?: return Result.failure(
                    HabitOperationException("DB_ERROR", "Hasil Habits gagal disimpan. Coba lagi.")
                )
            return Result.success(latest.toCompletion())
        }

        val completedCount = packageDao.countCompletedByDate(pkg.packageDate)
        if (completedCount >= HabitCategory.entries.size) {
            completionDao.insertIgnore(
                HabitDailyCompletionEntity(
                    completionDate = pkg.packageDate,
                    completedAtEpochMs = nowMs,
                )
            )
            val streak = HabitStreakCalculator.calculate(completionDao.getAllDates())
            streakDao.upsert(
                HabitStreakStatsEntity(
                    id = 1,
                    currentStreak = streak.currentStreak,
                    bestStreak = streak.bestStreak,
                    lastCompletedDate = streak.lastCompletedDate,
                    updatedAtEpochMs = nowMs,
                )
            )
        }

        return Result.success(
            HabitCompletion(
                packageId = pkg.packageId,
                categoryCode = pkg.category,
                packageDate = pkg.packageDate,
                score = scoring.score,
                correctCount = scoring.correct,
                wrongCount = scoring.wrong,
                unansweredCount = scoring.unanswered,
                durationSeconds = durationSeconds,
                completedAtEpochMs = nowMs,
            )
        )
    }

    private fun HabitPackageEntity.toCompletion(): HabitCompletion = HabitCompletion(
        packageId = packageId,
        categoryCode = category,
        packageDate = packageDate,
        score = finalScore ?: 0,
        correctCount = correctCount,
        wrongCount = wrongCount,
        unansweredCount = unansweredCount,
        durationSeconds = durationSeconds,
        completedAtEpochMs = completedAtEpochMs ?: createdAtEpochMs,
    )
}
