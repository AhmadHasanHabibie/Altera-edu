package altera.edu.app.data.learning

import altera.edu.app.core.database.dao.LearningDao
import altera.edu.app.core.database.entity.DailyLearningPackageEntity
import altera.edu.app.core.database.entity.DailySubjectContentEntity
import altera.edu.app.core.database.entity.LearningHistoryEntity
import altera.edu.app.core.database.entity.LearningProgressEntity
import altera.edu.app.core.database.entity.LearningQuestionEntity
import altera.edu.app.core.network.GenerateLearningContentResponseDto
import altera.edu.app.core.network.LearningMaterialDto
import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import altera.edu.app.feature.learning.LearningConfig
import altera.edu.app.feature.learning.LearningDummyData
import altera.edu.app.feature.learning.LearningMaterial
import altera.edu.app.feature.learning.LearningMode
import altera.edu.app.feature.learning.LearningQuestionModel
import altera.edu.app.feature.learning.QuizAnswerState
import altera.edu.app.feature.learning.QuizResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class MaterialDto(
    val title: String = "",
    val goal: String = "",
    val explanation: String = "",
    val exampleTitle: String = "",
    val exampleQuestion: String = "",
    val exampleSolution: String = "",
    val keyPoints: List<String> = emptyList(),
    val summary: String = "",
)

@Singleton
class LearningRepository @Inject constructor(
    private val dao: LearningDao,
    private val json: Json,
    private val ai: AiGatewayRepository,
) {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    fun todayDate(): String = LocalDate.now(zone).toString()
    fun packageIdFor(date: String) = "pkg_"

    fun observePackage(date: String): Flow<DailyLearningPackageEntity?> = dao.observePackageByDate(date)
    fun observeContents(packageId: String): Flow<List<DailySubjectContentEntity>> = dao.observeContents(packageId)
    fun observeProgress(date: String): Flow<List<LearningProgressEntity>> = dao.observeProgressByDate(date)
    fun observeHistory(): Flow<List<LearningHistoryEntity>> = dao.observeHistory()
    fun observeHistoryBySubject(subjectId: String): Flow<List<LearningHistoryEntity>> = dao.observeHistoryBySubject(subjectId)

    suspend fun ensureTodayPackageSeeded(): String {
        val date = todayDate()
        val packageId = packageIdFor(date)
        val existing = dao.getPackageByDate(date)
        if (existing == null) {
            dao.upsertPackage(DailyLearningPackageEntity(packageId = packageId, packageDate = date, status = "MENUNGGU", promptVersion = "v1"))
        }
        val contents = dao.observeContents(packageId).first()
        if (contents.isEmpty()) {
            val placeholders = LearningConfig.subjects.map { cfg ->
                DailySubjectContentEntity(
                    contentId = "content__",
                    packageId = packageId,
                    subjectId = cfg.id,
                    subjectName = cfg.name,
                    fundamentalJson = "",
                    accelerationJson = "",
                    generationStatus = "MENUNGGU",
                    generatedAt = System.currentTimeMillis(),
                )
            }
            dao.upsertContents(placeholders)
        }
        dao.getOldPackageDates(date).forEach { dao.deletePackageData(it) }
        return date
    }

    suspend fun ensureTodayPackageGenerated(force: Boolean = false): String {
        val date = ensureTodayPackageSeeded()
        val packageId = packageIdFor(date)
        val contents = dao.observeContents(packageId).first()
        val needs = force || contents.isEmpty() || contents.any { it.generationStatus != "SELESAI" || it.fundamentalJson.isBlank() }
        if (!needs) return date
        dao.upsertPackage(DailyLearningPackageEntity(packageId = packageId, packageDate = date, status = "SEDANG_DIBUAT", promptVersion = "v1"))
        for (cfg in LearningConfig.subjects) {
            val current = dao.getContent(packageId, cfg.id)
            if (!force && current?.generationStatus == "SELESAI" && current.fundamentalJson.isNotBlank()) continue
            markContentStatus(packageId, date, cfg.id, cfg.name, "SEDANG_DIBUAT")
            val res = ai.generateLearningContent(
                subjectId = cfg.id,
                subjectName = cfg.name,
                questionCount = cfg.questionCount,
                durationMinutes = cfg.durationMinutes,
                dateIso = date,
            )
            when (res) {
                is AiResult.Success -> {
                    val ok = saveGeneratedContent(packageId, date, cfg.id, cfg.name, res.data)
                    if (!ok) saveDummyForSubject(packageId, date, cfg.id, cfg.name, "SELESAI")
                }
                is AiResult.Failure -> {
                    saveDummyForSubject(packageId, date, cfg.id, cfg.name, "SELESAI")
                }
            }
        }
        val finalContents = dao.observeContents(packageId).first()
        val allOk = finalContents.isNotEmpty() && finalContents.all { it.generationStatus == "SELESAI" }
        dao.upsertPackage(DailyLearningPackageEntity(packageId = packageId, packageDate = date, status = if (allOk) "SELESAI" else "SEBAGIAN_GAGAL", promptVersion = "v1"))
        return date
    }

    private suspend fun markContentStatus(packageId: String, date: String, subjectId: String, subjectName: String, status: String) {
        val existing = dao.getContent(packageId, subjectId)
        dao.upsertContents(listOf(
            (existing ?: DailySubjectContentEntity(
                contentId = "content__",
                packageId = packageId,
                subjectId = subjectId,
                subjectName = subjectName,
                fundamentalJson = "",
                accelerationJson = "",
            )).copy(generationStatus = status, generatedAt = System.currentTimeMillis())
        ))
    }

    private suspend fun saveGeneratedContent(packageId: String, date: String, subjectId: String, subjectName: String, data: GenerateLearningContentResponseDto): Boolean {
        val fundamental = data.fundamental.toMaterialModel()
        val acceleration = data.acceleration.toMaterialModel()
        if (fundamental.title.isBlank() || acceleration.title.isBlank() || data.questions.isEmpty()) return false
        dao.upsertContents(listOf(
            DailySubjectContentEntity(
                contentId = "content__",
                packageId = packageId,
                subjectId = subjectId,
                subjectName = subjectName,
                fundamentalJson = json.encodeToString(fundamental.toDto()),
                accelerationJson = json.encodeToString(acceleration.toDto()),
                generationStatus = "SELESAI",
                generatedAt = System.currentTimeMillis(),
            )
        ))
        val questions = data.questions.mapIndexed { idx, q ->
            LearningQuestionEntity(
                questionId = "__",
                contentId = "content__",
                subjectId = subjectId,
                packageDate = date,
                number = if (q.number > 0) q.number else idx + 1,
                text = q.text,
                optionsJson = json.encodeToString(q.options),
                correctIndex = q.correctIndex.coerceIn(0, (q.options.lastIndex).coerceAtLeast(0)),
                explanation = q.explanation,
                difficulty = q.difficulty.ifBlank { "sedang" },
            )
        }
        dao.upsertQuestions(questions)
        return true
    }

    private suspend fun saveDummyForSubject(packageId: String, date: String, subjectId: String, subjectName: String, status: String) {
        val c = LearningDummyData.contentFor(subjectId)
        dao.upsertContents(listOf(
            DailySubjectContentEntity(
                contentId = "content__",
                packageId = packageId,
                subjectId = subjectId,
                subjectName = subjectName,
                fundamentalJson = json.encodeToString(c.fundamental.toDto()),
                accelerationJson = json.encodeToString(c.acceleration.toDto()),
                generationStatus = status,
                generatedAt = System.currentTimeMillis(),
            )
        ))
        val questions = c.questions.map { q ->
            LearningQuestionEntity(
                questionId = "__",
                contentId = "content__",
                subjectId = subjectId,
                packageDate = date,
                number = q.number,
                text = q.text,
                optionsJson = json.encodeToString(q.options),
                correctIndex = q.correctIndex,
                explanation = q.explanation,
                difficulty = q.difficulty,
            )
        }
        dao.upsertQuestions(questions)
    }

    private suspend fun seedDummyPackage(date: String, packageId: String) {
        dao.upsertPackage(DailyLearningPackageEntity(packageId = packageId, packageDate = date, status = "SELESAI", promptVersion = "dummy-v1"))
        val contents = LearningConfig.subjects.map { cfg ->
            val c = LearningDummyData.contentFor(cfg.id)
            DailySubjectContentEntity(
                contentId = "content__",
                packageId = packageId,
                subjectId = cfg.id,
                subjectName = cfg.name,
                fundamentalJson = json.encodeToString(c.fundamental.toDto()),
                accelerationJson = json.encodeToString(c.acceleration.toDto()),
                generationStatus = "SELESAI",
                generatedAt = System.currentTimeMillis(),
            )
        }
        dao.upsertContents(contents)
        val questions = LearningConfig.subjects.flatMap { cfg ->
            val c = LearningDummyData.contentFor(cfg.id)
            c.questions.map { q ->
                LearningQuestionEntity(
                    questionId = "_",
                    contentId = "content__",
                    subjectId = cfg.id,
                    packageDate = date,
                    number = q.number,
                    text = q.text,
                    optionsJson = json.encodeToString(q.options),
                    correctIndex = q.correctIndex,
                    explanation = q.explanation,
                    difficulty = q.difficulty,
                )
            }
        }
        dao.upsertQuestions(questions)
        dao.getOldPackageDates(date).forEach { dao.deletePackageData(it) }
    }

    suspend fun getContent(subjectId: String, date: String = todayDate()): DailySubjectContentEntity? =
        dao.getContent(packageIdFor(date), subjectId)

    suspend fun getQuestions(subjectId: String, date: String = todayDate()): List<LearningQuestionModel> {
        val content = getContent(subjectId, date) ?: return emptyList()
        return dao.getQuestions(content.contentId).map { e ->
            val options = runCatching { json.decodeFromString<List<String>>(e.optionsJson) }.getOrDefault(emptyList())
            LearningQuestionModel(e.questionId, e.number, e.text, options, e.correctIndex, e.explanation, e.difficulty)
        }
    }

    suspend fun getMaterial(subjectId: String, mode: LearningMode, date: String = todayDate()): LearningMaterial? {
        val content = getContent(subjectId, date) ?: return null
        val raw = if (mode == LearningMode.FUNDAMENTAL) content.fundamentalJson else content.accelerationJson
        val dto = runCatching { json.decodeFromString<MaterialDto>(raw) }.getOrNull() ?: return null
        return dto.toModel()
    }

    suspend fun getProgress(subjectId: String, date: String = todayDate()): LearningProgressEntity? =
        dao.getProgress(progressId(subjectId, date))

    fun observeProgress(subjectId: String, date: String): Flow<LearningProgressEntity?> =
        dao.observeProgress(progressId(subjectId, date))

    suspend fun markMaterialRead(subjectId: String, mode: LearningMode, date: String = todayDate()) {
        val cur = getProgress(subjectId, date) ?: LearningProgressEntity(progressId(subjectId, date), subjectId, date)
        val next = if (mode == LearningMode.FUNDAMENTAL) cur.copy(materialReadFundamental = true) else cur.copy(materialReadAcceleration = true)
        dao.upsertProgress(next.copy(selectedMode = mode.name, updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveAnswer(subjectId: String, questionId: String, selectedIndex: Int?, date: String = todayDate()) {
        val cur = getProgress(subjectId, date) ?: LearningProgressEntity(progressId(subjectId, date), subjectId, date, startedAt = System.currentTimeMillis())
        val map = runCatching { json.decodeFromString<MutableMap<String, Int?>>(cur.answersJson) }.getOrDefault(mutableMapOf())
        map[questionId] = selectedIndex
        dao.upsertProgress(cur.copy(answersJson = json.encodeToString(map), updatedAt = System.currentTimeMillis()))
    }

    suspend fun getAnswers(subjectId: String, date: String = todayDate()): Map<String, Int?> {
        val cur = getProgress(subjectId, date) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Int?>>(cur.answersJson) }.getOrDefault(emptyMap())
    }

    suspend fun clearAnswers(subjectId: String, date: String = todayDate()) {
        val cur = getProgress(subjectId, date) ?: return
        dao.upsertProgress(cur.copy(answersJson = "{}", updatedAt = System.currentTimeMillis()))
    }

    suspend fun saveResult(result: QuizResult, date: String = todayDate()) {
        val history = LearningHistoryEntity(
            historyId = UUID.randomUUID().toString(),
            subjectId = result.subjectId,
            subjectName = result.subjectName,
            packageDate = date,
            selectedMode = result.mode.name,
            correctCount = result.correct,
            wrongCount = result.wrong,
            unansweredCount = result.unanswered,
            score = result.percent,
            durationSeconds = result.durationSeconds,
            completedAt = System.currentTimeMillis(),
            answersJson = json.encodeToString(result.answers),
        )
        dao.insertHistory(history)
        clearAnswers(result.subjectId, date)
        val cur = getProgress(result.subjectId, date) ?: LearningProgressEntity(progressId(result.subjectId, date), result.subjectId, date)
        dao.upsertProgress(cur.copy(selectedMode = result.mode.name, updatedAt = System.currentTimeMillis()))
    }

    fun observeLatestHistory(subjectId: String): Flow<LearningHistoryEntity?> =
        dao.observeHistoryBySubject(subjectId).map { it.firstOrNull() }

    private fun progressId(subjectId: String, date: String) = "_"

    private fun LearningMaterial.toDto() = MaterialDto(title, goal, explanation, exampleTitle, exampleQuestion, exampleSolution, keyPoints, summary)
    private fun MaterialDto.toModel() = LearningMaterial(title, goal, explanation, exampleTitle, exampleQuestion, exampleSolution, keyPoints, summary)
    private fun LearningMaterialDto.toMaterialModel() = LearningMaterial(
        title = title.trim(), goal = goal.trim(), explanation = explanation.trim(),
        exampleTitle = exampleTitle.trim(), exampleQuestion = exampleQuestion.trim(), exampleSolution = exampleSolution.trim(),
        keyPoints = keyPoints.map { it.trim() }.filter { it.isNotBlank() }, summary = summary.trim()
    )
}

fun LearningHistoryEntity.toResult(): QuizResult = QuizResult(
    subjectId = subjectId,
    subjectName = subjectName,
    mode = runCatching { LearningMode.valueOf(selectedMode) }.getOrDefault(LearningMode.FUNDAMENTAL),
    total = correctCount + wrongCount + unansweredCount,
    correct = correctCount,
    wrong = wrongCount,
    unanswered = unansweredCount,
    score = score,
    percent = score,
    durationSeconds = durationSeconds,
    answers = emptyList(),
)
