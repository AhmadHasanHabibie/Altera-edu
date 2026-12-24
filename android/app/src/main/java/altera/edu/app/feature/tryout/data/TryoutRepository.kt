package altera.edu.app.feature.tryout.data

import androidx.room.withTransaction
import altera.edu.app.core.database.AlteraDatabase
import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import altera.edu.app.feature.dailylearning.data.DailyLearningRepository
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TryoutRepository @Inject constructor(
    private val db: AlteraDatabase,
    private val packageDao: TryoutPackageDao,
    private val questionDao: TryoutQuestionDao,
    private val sessionDao: TryoutSessionDao,
    private val answerDao: TryoutAnswerDao,
    private val violationDao: TryoutViolationDao,
    private val learningRepository: DailyLearningRepository,
    private val ai: AiGatewayRepository,
    private val json: Json,
) {
    private val generationMutex = Mutex()
    private val sessionMutex = Mutex()

    fun todayDate(): String = TryoutTime.todayDate()

    fun observeHome(date: String): Flow<TryoutHomeSnapshot> =
        combine(
            packageDao.observeByDate(date),
            sessionDao.observeByDate(date),
            sessionDao.observeInProgress(),
        ) { packages, dateSession, activeSession ->
            val session = activeSession ?: dateSession
            val parsedResult = session?.resultJson?.let { raw ->
                runCatching { json.decodeFromString<TryoutResultSnapshot>(raw) }.getOrNull()
            }
            val score = parsedResult?.displayTotalEstimatedScore()
                ?: session?.totalEstimatedScore?.let { stored ->
                    if (stored <= 100) TRYOUT_SCORE_MIN + stored * 8 else stored
                }
            TryoutHomeSnapshot(
                date = date,
                packages = packages,
                session = session,
                sessionScore = score,
            )
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeExam(sessionId: String): Flow<TryoutExamSnapshot?> =
        sessionDao.observeById(sessionId).flatMapLatest { session ->
            if (session == null) {
                flowOf(null)
            } else {
                combine(
                    questionDao.observeForDate(session.sessionDate),
                    answerDao.observeBySession(sessionId),
                    violationDao.observeBySession(sessionId),
                ) { questions: List<TryoutQuestionEntity>, answers: List<TryoutAnswerEntity>, violations: List<TryoutViolationEntity> ->
                    TryoutExamSnapshot(
                        session = session,
                        questions = questions.sortedBy { it.examOrder }.mapNotNull { it.toExamQuestion() },
                        answers = answers.associate { it.questionId to it.selectedAnswer as String? },
                        violationCount = violations.size,
                    )
                }
            }
        }

    fun observeResult(sessionId: String): Flow<TryoutResultRecord> =
        sessionDao.observeById(sessionId).map { session ->
            val parsed = session?.resultJson?.let { raw ->
                runCatching { json.decodeFromString<TryoutResultSnapshot>(raw) }.getOrNull()
            }
            TryoutResultRecord(session = session, result = parsed)
        }

    suspend fun recoverInterruptedGenerations() {
        try {
            generationMutex.withLock {
                val now = System.currentTimeMillis()
                for (pkg in packageDao.getGenerating()) {
                    val subtest = TryoutSubtest.fromCode(pkg.subtestCode) ?: continue
                    val questions = runCatching { questionDao.getByPackage(pkg.packageId) }
                        .getOrDefault(emptyList())
                    if (isCompletePackageValid(subtest, questions)) {
                        packageDao.update(
                            pkg.copy(
                                status = TryoutPackageStatus.READY.name,
                                generatedQuestionCount = questions.size,
                                targetQuestionCount = subtest.questionCount,
                                batchSize = subtest.batchSize,
                                batchCount = subtest.batchCount,
                                lastError = null,
                                updatedAtEpochMs = now,
                            )
                        )
                    } else {
                        cleanupInvalidBatches(pkg.packageId, subtest)
                        val remainingCount = runCatching { questionDao.countByPackage(pkg.packageId) }
                            .getOrDefault(0)
                        if (remainingCount >= pkg.targetQuestionCount) {
                            questionDao.deleteByPackage(pkg.packageId)
                        }
                        val finalCount = runCatching { questionDao.countByPackage(pkg.packageId) }
                            .getOrDefault(0)
                        packageDao.update(
                            pkg.copy(
                                status = TryoutPackageStatus.FAILED.name,
                                generatedQuestionCount = finalCount,
                                lastError = "Proses generate terhenti. Tekan Coba Lagi untuk melanjutkan dari batch yang belum selesai.",
                                updatedAtEpochMs = now,
                            )
                        )
                    }
                }
                for (pkg in packageDao.getByStatus(TryoutPackageStatus.READY.name)) {
                    val subtest = TryoutSubtest.fromCode(pkg.subtestCode) ?: continue
                    val questions = runCatching { questionDao.getByPackage(pkg.packageId) }
                        .getOrDefault(emptyList())
                    if (isCompletePackageValid(subtest, questions)) {
                        if (pkg.generatedQuestionCount != questions.size ||
                            pkg.targetQuestionCount != subtest.questionCount ||
                            pkg.batchSize != subtest.batchSize ||
                            pkg.batchCount != subtest.batchCount ||
                            pkg.lastError != null
                        ) {
                            packageDao.update(
                                pkg.copy(
                                    generatedQuestionCount = questions.size,
                                    targetQuestionCount = subtest.questionCount,
                                    batchSize = subtest.batchSize,
                                    batchCount = subtest.batchCount,
                                    lastError = null,
                                    updatedAtEpochMs = now,
                                )
                            )
                        }
                    } else {
                        questionDao.deleteByPackage(pkg.packageId)
                        packageDao.update(
                            pkg.copy(
                                status = TryoutPackageStatus.FAILED.name,
                                generatedQuestionCount = 0,
                                lastError = "Paket soal lama tidak sesuai format pilihan ganda tunggal A-E atau aturan Bahasa Inggris LBE. Tekan Coba Lagi untuk membuat ulang.",
                                updatedAtEpochMs = now,
                            )
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Recover best-effort; the next retry is idempotent.
        }
    }

    suspend fun generateSubtest(
        subtest: TryoutSubtest,
        dateIso: String = todayDate(),
    ): Result<TryoutPackageEntity> {
        return try {
            generationMutex.withLock {
                generateSubtestLocked(subtest, dateIso)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutGenerationException("DB_ERROR", "Paket soal Tryout gagal disiapkan. Coba lagi.")
            )
        }
    }

    private suspend fun generateSubtestLocked(
        subtest: TryoutSubtest,
        dateIso: String,
    ): Result<TryoutPackageEntity> {
        val existing = packageDao.getBySubtestAndDate(subtest.code, dateIso)
        val existingStatus = TryoutPackageStatus.from(existing?.status)
        if (existing != null) {
            when (existingStatus) {
                TryoutPackageStatus.IN_PROGRESS,
                TryoutPackageStatus.COMPLETED -> return Result.success(existing)

                TryoutPackageStatus.READY -> {
                    val storedQuestions = questionDao.getByPackage(existing.packageId)
                    if (isCompletePackageValid(subtest, storedQuestions)) {
                        return Result.success(existing)
                    }
                    questionDao.deleteByPackage(existing.packageId)
                }

                else -> Unit
            }
        }

        val materials = loadMaterials(subtest, dateIso)
        if (materials.isEmpty()) {
            val message = noMaterialMessage(subtest)
            val failed = try {
                persistFailedPackage(
                    existing = existing,
                    subtest = subtest,
                    dateIso = dateIso,
                    error = message,
                    generatedCount = runCatching {
                        existing?.let { questionDao.countByPackage(it.packageId) } ?: 0
                    }.getOrDefault(0),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            val code = "NO_MATERIAL"
            return Result.failure(TryoutGenerationException(code, failed?.lastError ?: message))
        }

        val now = System.currentTimeMillis()
        val materialIdsJson = json.encodeToString(materials.map { it.id })
        val pkg = existing?.copy(
            status = TryoutPackageStatus.GENERATING.name,
            targetQuestionCount = subtest.questionCount,
            batchSize = subtest.batchSize,
            batchCount = subtest.batchCount,
            sourceMaterialIdsJson = materialIdsJson,
            lastError = null,
            updatedAtEpochMs = now,
        ) ?: TryoutPackageEntity(
            packageId = UUID.randomUUID().toString(),
            subtestCode = subtest.code,
            packageDate = dateIso,
            status = TryoutPackageStatus.GENERATING.name,
            targetQuestionCount = subtest.questionCount,
            generatedQuestionCount = 0,
            batchSize = subtest.batchSize,
            batchCount = subtest.batchCount,
            sourceMaterialIdsJson = materialIdsJson,
            lastError = null,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )

        try {
            if (existing == null) packageDao.insert(pkg) else packageDao.update(pkg)

            // Keep only complete, compliant batches. Legacy batches that still
            // contain multi-select/true-false/short-answer or non-English LBE
            // questions are removed and regenerated.
            cleanupInvalidBatches(pkg.packageId, subtest)

            var existingQuestions = questionDao.getByPackage(pkg.packageId)

            for (batchIndex in 0 until subtest.batchCount) {
                val expected = batchSizeFor(subtest, batchIndex)
                val existingForBatch = existingQuestions.filter { it.batchIndex == batchIndex }
                if (existingForBatch.size >= expected) continue

                val startNumber = batchIndex * subtest.batchSize + 1
                val request = TryoutBatchRequest(
                    subtest = subtest,
                    batchIndex = batchIndex,
                    batchCount = subtest.batchCount,
                    batchSize = expected,
                    startNumber = startNumber,
                    dateIso = dateIso,
                    materials = materials,
                    existingQuestionTexts = existingQuestions.map { it.questionText },
                )
                val aiResult = ai.generateTryoutBatch(request)
                when (aiResult) {
                    is AiResult.Failure -> {
                        val message = generationFailureMessage(aiResult)
                        persistFailedPackage(
                            existing = packageDao.getById(pkg.packageId) ?: pkg,
                            subtest = subtest,
                            dateIso = dateIso,
                            error = message,
                            generatedCount = questionDao.countByPackage(pkg.packageId),
                        )
                        return Result.failure(TryoutGenerationException(aiResult.code, message))
                    }
                    is AiResult.Success -> {
                        val generated = aiResult.data
                        if (generated.questions.size != expected) {
                            val message = "Jumlah soal batch tidak lengkap. Tekan Coba Lagi untuk melanjutkan."
                            persistFailedPackage(
                                existing = packageDao.getById(pkg.packageId) ?: pkg,
                                subtest = subtest,
                                dateIso = dateIso,
                                error = message,
                                generatedCount = questionDao.countByPackage(pkg.packageId),
                            )
                            return Result.failure(TryoutGenerationException("INVALID_BATCH", message))
                        }
                        val saved = saveBatch(
                            packageId = pkg.packageId,
                            subtest = subtest,
                            batchIndex = batchIndex,
                            expected = expected,
                            generated = generated,
                        )
                        if (saved.isFailure) {
                            val error = saved.exceptionOrNull()
                            val message = when (error) {
                                is TryoutGenerationException -> error.message
                                else -> "Batch soal gagal disimpan. Coba lagi."
                            }
                            return Result.failure(TryoutGenerationException("DB_ERROR", message))
                        }
                        existingQuestions = questionDao.getByPackage(pkg.packageId)
                    }
                }
            }

            val finalQuestions = questionDao.getByPackage(pkg.packageId)
            if (finalQuestions.size != subtest.questionCount) {
                val message = "Paket soal belum lengkap (${finalQuestions.size}/${subtest.questionCount}). Tekan Coba Lagi untuk melanjutkan."
                persistFailedPackage(
                    existing = packageDao.getById(pkg.packageId) ?: pkg,
                    subtest = subtest,
                    dateIso = dateIso,
                    error = message,
                    generatedCount = finalQuestions.size,
                )
                return Result.failure(TryoutGenerationException("INCOMPLETE_PACKAGE", message))
            }

            val latest = packageDao.getById(pkg.packageId) ?: pkg
            val ready = latest.copy(
                status = TryoutPackageStatus.READY.name,
                generatedQuestionCount = finalQuestions.size,
                lastError = null,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            packageDao.update(ready)
            return Result.success(ready)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching {
                persistFailedPackage(
                    existing = packageDao.getById(pkg.packageId) ?: pkg,
                    subtest = subtest,
                    dateIso = dateIso,
                    error = "Paket soal belum selesai disimpan. Coba lagi untuk melanjutkan.",
                    generatedCount = runCatching { questionDao.countByPackage(pkg.packageId) }.getOrDefault(0),
                )
            }
            return Result.failure(
                TryoutGenerationException("DB_ERROR", "Paket soal Tryout gagal disiapkan. Coba lagi.")
            )
        }
    }

    private suspend fun loadMaterials(
        subtest: TryoutSubtest,
        dateIso: String,
    ): List<TryoutMaterialSource> {
        val entities = learningRepository.getReadyMaterials(
            date = dateIso,
            subtestIds = subtest.sourceSubtestCodes,
        )
        val order = subtest.sourceSubtestCodes.withIndex().associate { it.value to it.index }
        return entities
            .filter { it.contentMarkdown.isNotBlank() }
            .sortedBy { order[it.subtestId] ?: Int.MAX_VALUE }
            .take(2)
            .map { material ->
                TryoutMaterialSource(
                    id = material.id,
                    subtestCode = material.subtestId,
                    subtestTitle = materialSubtestTitle(material.subtestId, subtest),
                    title = material.title.ifBlank { subtest.title },
                    topic = material.topic,
                    summary = material.summary,
                    contentMarkdown = material.contentMarkdown,
                )
            }
    }

    private fun materialSubtestTitle(code: String, fallback: TryoutSubtest): String = when {
        code.equals("LIP", ignoreCase = true) || code.equals("LBI", ignoreCase = true) ->
            TryoutSubtest.LBI.title
        else -> runCatching { DailySubtestId.fromCode(code).title }.getOrDefault(fallback.title)
    }

    private fun noMaterialMessage(subtest: TryoutSubtest): String {
        val mapped = if (subtest == TryoutSubtest.LBI) " (LBI)" else ""
        return "Materi Learning ${subtest.sourceLabel}$mapped untuk hari ini belum tersedia. " +
            "Buka menu Belajar untuk menyiapkan materi terlebih dahulu, lalu coba lagi."
    }

    private fun generationFailureMessage(failure: AiResult.Failure): String = when (failure.code) {
        "OFFLINE" -> "Kamu sedang offline. Sambungkan internet lalu coba lagi untuk melanjutkan batch."
        "NO_API_KEY" -> "API key Gemini belum diisi. Isi di Pengaturan lalu coba lagi."
        "TIMEOUT" -> "Permintaan AI terlalu lama. Coba lagi untuk melanjutkan batch."
        "NO_MODEL" -> "Model AI sedang tidak tersedia. Coba lagi nanti atau cek Pengaturan."
        "AI_INVALID_OUTPUT" -> "Soal dari AI belum lolos validasi. Coba lagi untuk mengulang batch yang gagal."
        else -> failure.message.ifBlank { "Gagal membuat batch soal Tryout. Coba lagi." }
    }

    private suspend fun persistFailedPackage(
        existing: TryoutPackageEntity?,
        subtest: TryoutSubtest,
        dateIso: String,
        error: String,
        generatedCount: Int,
    ): TryoutPackageEntity {
        val now = System.currentTimeMillis()
        val updated = existing?.copy(
            status = TryoutPackageStatus.FAILED.name,
            targetQuestionCount = subtest.questionCount,
            generatedQuestionCount = generatedCount,
            batchSize = subtest.batchSize,
            batchCount = subtest.batchCount,
            lastError = error,
            updatedAtEpochMs = now,
        ) ?: TryoutPackageEntity(
            packageId = UUID.randomUUID().toString(),
            subtestCode = subtest.code,
            packageDate = dateIso,
            status = TryoutPackageStatus.FAILED.name,
            targetQuestionCount = subtest.questionCount,
            generatedQuestionCount = generatedCount,
            batchSize = subtest.batchSize,
            batchCount = subtest.batchCount,
            sourceMaterialIdsJson = "[]",
            lastError = error,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        if (existing == null) packageDao.insert(updated) else packageDao.update(updated)
        return updated
    }

    private suspend fun saveBatch(
        packageId: String,
        subtest: TryoutSubtest,
        batchIndex: Int,
        expected: Int,
        generated: TryoutGeneratedBatch,
    ): Result<TryoutPackageEntity> {
        return try {
            db.withTransaction {
                val pkg = packageDao.getById(packageId)
                    ?: return@withTransaction Result.failure(
                        TryoutGenerationException("DB_ERROR", "Paket soal tidak ditemukan.")
                    )
                val status = TryoutPackageStatus.from(pkg.status)
                if (status in setOf(TryoutPackageStatus.READY, TryoutPackageStatus.IN_PROGRESS, TryoutPackageStatus.COMPLETED)) {
                    return@withTransaction Result.success(pkg)
                }
                val existingInBatch = questionDao.countByPackageAndBatch(packageId, batchIndex)
                if (existingInBatch >= expected) {
                    return@withTransaction Result.success(pkg)
                }
                if (existingInBatch > 0) {
                    questionDao.deleteByPackageAndBatch(packageId, batchIndex)
                }

                val existingQuestions = questionDao.getByPackage(packageId)
                val occupiedNumbers = existingQuestions.map { it.numberInSubtest }.toSet()
                val now = System.currentTimeMillis()
                val materialIdsJson = json.encodeToString(generated.sourceMaterialIds)

                val entities = generated.questions.mapIndexed { index, q ->
                    val number = q.numberInSubtest
                    if (number in occupiedNumbers) {
                        throw TryoutGenerationException(
                            "DUPLICATE_NUMBER",
                            "Nomor soal batch bertabrakan dengan paket tersimpan. Coba lagi.",
                        )
                    }
                    val examOrder = subtest.examStartOrder + number - 1
                    TryoutQuestionEntity(
                        questionId = UUID.randomUUID().toString(),
                        packageId = packageId,
                        subtestCode = subtest.code,
                        batchIndex = batchIndex,
                        numberInSubtest = number,
                        examOrder = examOrder,
                        questionType = q.type.name,
                        stimulus = q.stimulus,
                        questionText = q.questionText,
                        optionsJson = json.encodeToString(q.options),
                        statementsJson = json.encodeToString(q.statements),
                        correctAnswersJson = json.encodeToString(q.correctAnswers),
                        explanation = q.explanation,
                        difficultyLabel = q.difficultyLabel,
                        difficultyB = q.difficultyB,
                        discriminationA = q.discriminationA,
                        parameterSource = q.parameterSource,
                        sourceMaterialIdsJson = materialIdsJson,
                        createdAtEpochMs = now,
                    )
                }
                if (entities.map { it.numberInSubtest }.distinct().size != entities.size) {
                    throw TryoutGenerationException("DUPLICATE_NUMBER", "Nomor soal batch tidak unik.")
                }
                questionDao.insertAll(entities)

                val newCount = questionDao.countByPackage(packageId)
                val newStatus = if (newCount >= pkg.targetQuestionCount) {
                    TryoutPackageStatus.READY
                } else {
                    TryoutPackageStatus.GENERATING
                }
                val updated = pkg.copy(
                    status = newStatus.name,
                    generatedQuestionCount = newCount,
                    sourceMaterialIdsJson = materialIdsJson,
                    lastError = null,
                    updatedAtEpochMs = now,
                )
                packageDao.update(updated)
                Result.success(updated)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TryoutGenerationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                TryoutGenerationException("DB_ERROR", "Batch soal gagal disimpan. Coba lagi untuk melanjutkan.")
            )
        }
    }

    private fun batchSizeFor(subtest: TryoutSubtest, batchIndex: Int): Int {
        val remaining = subtest.questionCount - batchIndex * subtest.batchSize
        return minOf(subtest.batchSize, remaining).coerceAtLeast(0)
    }

    private fun isStoredQuestionCompliant(
        subtest: TryoutSubtest,
        question: TryoutQuestionEntity,
    ): Boolean {
        if (!question.subtestCode.equals(subtest.code, ignoreCase = true)) return false
        if (question.batchIndex !in 0 until subtest.batchCount) return false
        if (question.numberInSubtest !in 1..subtest.questionCount) return false
        if (question.batchIndex != (question.numberInSubtest - 1) / subtest.batchSize) return false
        if (question.examOrder != subtest.examStartOrder + question.numberInSubtest - 1) return false
        if (!TryoutIrtParameters.validateDifficultyB(question.difficultyB)) return false
        if (!TryoutIrtParameters.validateDiscriminationA(question.discriminationA)) return false
        val options = runCatching { json.decodeFromString<List<String>>(question.optionsJson) }
            .getOrNull() ?: return false
        val answers = runCatching { json.decodeFromString<List<String>>(question.correctAnswersJson) }
            .getOrNull() ?: return false
        return TryoutStoredQuestionValidator.isValid(
            subtest = subtest,
            questionType = question.questionType,
            stimulus = question.stimulus,
            questionText = question.questionText,
            options = options,
            correctAnswers = answers,
            explanation = question.explanation,
            difficultyLabel = question.difficultyLabel,
        )
    }

    private fun isCompletePackageValid(
        subtest: TryoutSubtest,
        questions: List<TryoutQuestionEntity>,
    ): Boolean {
        if (questions.size != subtest.questionCount) return false
        if (questions.map { it.numberInSubtest }.toSet() != (1..subtest.questionCount).toSet()) return false
        if (!questions.all { isStoredQuestionCompliant(subtest, it) }) return false
        for (batchIndex in 0 until subtest.batchCount) {
            if (questions.count { it.batchIndex == batchIndex } != batchSizeFor(subtest, batchIndex)) {
                return false
            }
        }
        val stems = mutableSetOf<String>()
        for (question in questions) {
            val stem = TryoutQuestionKeys.normalize(question.questionText)
            if (stem.isBlank() || !stems.add(stem)) return false
        }
        return true
    }

    private suspend fun cleanupInvalidBatches(packageId: String, subtest: TryoutSubtest) {
        val existing = questionDao.getByPackage(packageId)
        if (existing.isEmpty()) return
        val invalidBatchIndexes = mutableSetOf<Int>()
        for (question in existing) {
            if (question.batchIndex !in 0 until subtest.batchCount ||
                !isStoredQuestionCompliant(subtest, question)
            ) {
                invalidBatchIndexes += question.batchIndex
            }
        }
        for (batchIndex in 0 until subtest.batchCount) {
            val expected = batchSizeFor(subtest, batchIndex)
            if (existing.count { it.batchIndex == batchIndex } != expected) {
                invalidBatchIndexes += batchIndex
            }
        }
        for (batchIndex in invalidBatchIndexes) {
            questionDao.deleteByPackageAndBatch(packageId, batchIndex)
        }
    }

    private fun TryoutQuestionEntity.toModel(): TryoutQuestionModel {
        val type = TryoutQuestionType.fromRaw(questionType) ?: TryoutQuestionType.SINGLE_CHOICE
        val options = runCatching { json.decodeFromString<List<String>>(optionsJson) }
            .getOrDefault(emptyList())
            .map { TryoutOptionPolicy.normalize(it) }
        val statements = runCatching { json.decodeFromString<List<TryoutStatementPayload>>(statementsJson) }.getOrDefault(emptyList())
        val answers = runCatching { json.decodeFromString<List<String>>(correctAnswersJson) }.getOrDefault(emptyList())
        return TryoutQuestionModel(
            questionId = questionId,
            packageId = packageId,
            subtestCode = subtestCode,
            type = type,
            numberInSubtest = numberInSubtest,
            examOrder = examOrder,
            stimulus = stimulus,
            questionText = questionText,
            options = options,
            statements = statements,
            correctAnswers = answers,
            explanation = explanation,
            difficultyLabel = difficultyLabel,
            difficultyB = difficultyB,
            discriminationA = discriminationA,
            parameterSource = parameterSource,
        )
    }

    private fun TryoutQuestionEntity.toExamQuestion(): TryoutExamQuestion? {
        val type = TryoutQuestionType.fromRaw(questionType) ?: return null
        val options = runCatching { json.decodeFromString<List<String>>(optionsJson) }
            .getOrDefault(emptyList())
            .map { TryoutOptionPolicy.normalize(it) }
        val statements = runCatching { json.decodeFromString<List<TryoutStatementPayload>>(statementsJson) }.getOrDefault(emptyList())
        return TryoutExamQuestion(
            questionId = questionId,
            packageId = packageId,
            subtestCode = subtestCode,
            type = type,
            numberInSubtest = numberInSubtest,
            examOrder = examOrder,
            stimulus = stimulus,
            questionText = questionText,
            options = options,
            statementTexts = statements.map { it.text },
        )
    }

    suspend fun startSession(
        date: String = todayDate(),
        nowMs: Long = System.currentTimeMillis(),
    ): Result<TryoutSessionEntity> {
        return try {
            sessionMutex.withLock {
                for (active in sessionDao.getInProgress()) {
                    if (nowMs >= active.deadlineAtEpochMs) {
                        finalizeLocked(active.sessionId, TryoutCompletionReason.TIME_EXPIRED, nowMs)
                    } else {
                        return@withLock Result.success(active)
                    }
                }

                val existing = sessionDao.getByDate(date)
                if (existing != null) {
                    return@withLock when (TryoutSessionStatus.from(existing.status)) {
                        TryoutSessionStatus.COMPLETED -> Result.success(existing)
                        TryoutSessionStatus.IN_PROGRESS -> {
                            if (nowMs >= existing.deadlineAtEpochMs) {
                                finalizeLocked(existing.sessionId, TryoutCompletionReason.TIME_EXPIRED, nowMs)
                            } else {
                                Result.success(existing)
                            }
                        }
                    }
                }

                db.withTransaction {
                    val packages = packageDao.getByDate(date)
                    val byCode = packages.associateBy { it.subtestCode }
                    val missing = TryoutSubtest.ordered.filter { subtest ->
                        val pkg = byCode[subtest.code]
                        if (pkg == null ||
                            TryoutPackageStatus.from(pkg.status) != TryoutPackageStatus.READY ||
                            pkg.generatedQuestionCount != subtest.questionCount
                        ) {
                            true
                        } else {
                            val questions = questionDao.getByPackage(pkg.packageId)
                            questions.size != subtest.questionCount || !isCompletePackageValid(subtest, questions)
                        }
                    }
                    if (missing.isNotEmpty()) {
                        val labels = missing.joinToString(", ") { it.code }
                        return@withTransaction Result.failure<TryoutSessionEntity>(
                            TryoutOperationException(
                                "PACKAGES_NOT_READY",
                                "Paket subtes berikut belum siap: $labels. Selesaikan generate ketujuh subtes terlebih dahulu.",
                            )
                        )
                    }

                    val session = TryoutSessionEntity(
                        sessionId = UUID.randomUUID().toString(),
                        sessionDate = date,
                        status = TryoutSessionStatus.IN_PROGRESS.name,
                        startedAtEpochMs = nowMs,
                        deadlineAtEpochMs = nowMs + TryoutConfig.duration.totalDurationMs,
                        currentQuestionIndex = 0,
                        violationCount = 0,
                        updatedAtEpochMs = nowMs,
                    )
                    sessionDao.insert(session)
                    packageDao.updateAll(
                        packages.map {
                            it.copy(
                                status = TryoutPackageStatus.IN_PROGRESS.name,
                                updatedAtEpochMs = nowMs,
                            )
                        }
                    )
                    Result.success(session)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Sesi Tryout gagal dimulai. Coba lagi.")
            )
        }
    }

    suspend fun ensureSessionRecovered(
        sessionId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<TryoutSessionEntity> {
        return try {
            sessionMutex.withLock {
                val session = sessionDao.getById(sessionId)
                    ?: return@withLock Result.failure(
                        TryoutOperationException("NOT_FOUND", "Sesi Tryout tidak ditemukan.")
                    )
                if (TryoutSessionStatus.from(session.status) == TryoutSessionStatus.IN_PROGRESS &&
                    nowMs >= session.deadlineAtEpochMs
                ) {
                    finalizeLocked(sessionId, TryoutCompletionReason.TIME_EXPIRED, nowMs)
                } else {
                    Result.success(session)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Sesi Tryout gagal dipulihkan. Coba lagi.")
            )
        }
    }

    suspend fun settleExpiredForDate(
        date: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        try {
            sessionMutex.withLock {
                for (session in sessionDao.getInProgress()) {
                    if (nowMs >= session.deadlineAtEpochMs) {
                        finalizeLocked(session.sessionId, TryoutCompletionReason.TIME_EXPIRED, nowMs)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The next ticker pass or screen resume retries settlement.
        }
    }

    suspend fun finalizeSession(
        sessionId: String,
        reason: TryoutCompletionReason,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<TryoutSessionEntity> {
        return try {
            sessionMutex.withLock {
                finalizeLocked(sessionId, reason, nowMs)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Hasil Tryout gagal disimpan. Coba lagi.")
            )
        }
    }

    private suspend fun finalizeLocked(
        sessionId: String,
        reason: TryoutCompletionReason,
        nowMs: Long,
    ): Result<TryoutSessionEntity> {
        return try {
            db.withTransaction {
                val session = sessionDao.getById(sessionId)
                    ?: return@withTransaction Result.failure(
                        TryoutOperationException("NOT_FOUND", "Sesi Tryout tidak ditemukan.")
                    )
                if (TryoutSessionStatus.from(session.status) == TryoutSessionStatus.COMPLETED) {
                    return@withTransaction Result.success(session)
                }
                if (TryoutSessionStatus.from(session.status) != TryoutSessionStatus.IN_PROGRESS) {
                    return@withTransaction Result.failure(
                        TryoutOperationException("INVALID_STATE", "Sesi Tryout tidak dapat diselesaikan.")
                    )
                }

                val expired = nowMs >= session.deadlineAtEpochMs
                val effectiveReason = if (expired) TryoutCompletionReason.TIME_EXPIRED else reason
                val completedAt = if (expired) session.deadlineAtEpochMs else nowMs

                val questions = questionDao.getForDate(session.sessionDate).map { it.toModel() }
                val answers: Map<String, String?> = answerDao.getBySession(sessionId)
                    .associate { it.questionId to it.selectedAnswer as String? }
                val violationCount = violationDao.countBySession(sessionId)
                val snapshot = TryoutIrtScoring.score(
                    session = session,
                    questions = questions,
                    selectedAnswers = answers,
                    violationCount = violationCount,
                    completedAtEpochMs = completedAt,
                    completionReason = effectiveReason,
                )
                val updated = session.copy(
                    status = TryoutSessionStatus.COMPLETED.name,
                    completedAtEpochMs = completedAt,
                    durationSeconds = snapshot.durationSeconds,
                    violationCount = violationCount,
                    completionReason = effectiveReason.name,
            resultJson = json.encodeToString(snapshot),
            totalEstimatedScore = snapshot.displayTotalEstimatedScore(),
                    updatedAtEpochMs = nowMs,
                )
                sessionDao.update(updated)
                packageDao.updateAll(
                    packageDao.getByDate(session.sessionDate).map {
                        it.copy(
                            status = TryoutPackageStatus.COMPLETED.name,
                            completedAtEpochMs = completedAt,
                            updatedAtEpochMs = nowMs,
                        )
                    }
                )
                Result.success(updated)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Hasil Tryout gagal disimpan. Coba lagi.")
            )
        }
    }

    suspend fun saveAnswer(
        sessionId: String,
        questionId: String,
        selectedAnswer: String?,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        return try {
            sessionMutex.withLock {
                val session = sessionDao.getById(sessionId)
                    ?: return@withLock Result.failure(
                        TryoutOperationException("NOT_FOUND", "Sesi Tryout tidak ditemukan.")
                    )
                if (TryoutSessionStatus.from(session.status) != TryoutSessionStatus.IN_PROGRESS) {
                    return@withLock Result.failure(
                        TryoutOperationException("SESSION_COMPLETED", "Sesi Tryout sudah selesai.")
                    )
                }
                if (nowMs >= session.deadlineAtEpochMs) {
                    finalizeLocked(sessionId, TryoutCompletionReason.TIME_EXPIRED, nowMs)
                    return@withLock Result.failure(
                        TryoutOperationException("SESSION_EXPIRED", "Waktu Tryout telah habis.")
                    )
                }
                val question = questionDao.getQuestionForDate(questionId, session.sessionDate)
                    ?: return@withLock Result.failure(
                        TryoutOperationException("QUESTION_NOT_FOUND", "Soal tidak ditemukan pada sesi ini.")
                    )
                if (selectedAnswer.isNullOrBlank()) {
                    answerDao.delete(sessionId, question.questionId)
                } else {
                    answerDao.upsert(
                        TryoutAnswerEntity(
                            sessionId = sessionId,
                            questionId = question.questionId,
                            selectedAnswer = selectedAnswer,
                            answeredAtEpochMs = nowMs,
                        )
                    )
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Jawaban gagal disimpan. Coba lagi.")
            )
        }
    }

    suspend fun updateCurrentQuestionIndex(
        sessionId: String,
        index: Int,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        try {
            sessionMutex.withLock {
                val session = sessionDao.getById(sessionId) ?: return@withLock
                if (TryoutSessionStatus.from(session.status) == TryoutSessionStatus.IN_PROGRESS &&
                    nowMs < session.deadlineAtEpochMs
                ) {
                    sessionDao.updateCurrentQuestionIndex(
                        sessionId = sessionId,
                        index = index.coerceAtLeast(0),
                        updatedAt = nowMs,
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Navigation position is best-effort; answers remain safe.
        }
    }

    suspend fun recordViolation(
        sessionId: String,
        violationType: String,
        detail: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<Int> {
        return try {
            sessionMutex.withLock {
                db.withTransaction {
                    val session = sessionDao.getById(sessionId)
                        ?: return@withTransaction Result.failure(
                            TryoutOperationException("NOT_FOUND", "Sesi Tryout tidak ditemukan.")
                        )
                    if (TryoutSessionStatus.from(session.status) != TryoutSessionStatus.IN_PROGRESS) {
                        return@withTransaction Result.success(session.violationCount)
                    }
                    violationDao.insert(
                        TryoutViolationEntity(
                            sessionId = sessionId,
                            violationType = violationType,
                            detail = detail,
                            occurredAtEpochMs = nowMs,
                        )
                    )
                    val count = violationDao.countBySession(sessionId)
                    sessionDao.update(
                        session.copy(
                            violationCount = count,
                            updatedAtEpochMs = nowMs,
                        )
                    )
                    Result.success(count)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                TryoutOperationException("DB_ERROR", "Pelanggaran gagal dicatat.")
            )
        }
    }
}
