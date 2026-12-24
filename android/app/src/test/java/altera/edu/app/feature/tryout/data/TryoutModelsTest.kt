package altera.edu.app.feature.tryout.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TryoutModelsTest {
    private fun question(
        id: String = "q1",
        type: TryoutQuestionType = TryoutQuestionType.SINGLE_CHOICE,
        correctAnswers: List<String> = listOf("A"),
        statements: List<TryoutStatementPayload> = emptyList(),
        difficultyB: Double = 0.0,
        examOrder: Int = 1,
    ) = TryoutQuestionModel(
        questionId = id,
        packageId = "pkg",
        subtestCode = "PU",
        type = type,
        numberInSubtest = 1,
        examOrder = examOrder,
        stimulus = "",
        questionText = "Pertanyaan $id",
        options = listOf("A", "B", "C", "D", "E"),
        statements = statements,
        correctAnswers = correctAnswers,
        explanation = "Penjelasan",
        difficultyLabel = "SEDANG",
        difficultyB = difficultyB,
        discriminationA = 1.0,
    )

    @Test
    fun `complex answer codec normalizes keys and encodes sorted json`() {
        assertEquals(setOf("A", "C"), TryoutAnswerCodec.parseComplex("[\"c\", \"a\", \"F\"]"))
        assertEquals("[\"A\",\"C\"]", TryoutAnswerCodec.encodeComplex(listOf("c", "A", "c", "F")))
        assertTrue(TryoutAnswerCodec.parseComplex(" ").isEmpty())
    }

    @Test
    fun `true false codec pads missing entries with null`() {
        assertEquals(
            listOf(true, null, false, null),
            TryoutAnswerCodec.parseTrueFalse("[true, null, false]", 4),
        )
        assertEquals("[true,null,false]", TryoutAnswerCodec.encodeTrueFalse(listOf(true, null, false)))
        assertEquals(listOf(null, null, null), TryoutAnswerCodec.parseTrueFalse("[]", 3))
    }

    @Test
    fun `short answer normalization trims spaces and decimal comma`() {
        assertEquals("3.14", TryoutAnswerCodec.normalizeShort(" 3,14 "))
        assertEquals("jakarta pusat", TryoutAnswerCodec.normalizeShort("  Jakarta   Pusat "))
        assertEquals("-2.5", TryoutAnswerCodec.normalizeShort("-2,5"))
    }

    @Test
    fun `single choice evaluator handles answer state and correctness`() {
        val q = question(correctAnswers = listOf("A"))

        assertTrue(TryoutAnswerEvaluator.isAnswered(q.type, " a "))
        assertFalse(TryoutAnswerEvaluator.isAnswered(q.type, "F"))
        assertFalse(TryoutAnswerEvaluator.isAnswered(q.type, null))
        assertTrue(TryoutAnswerEvaluator.isCorrect(q, "a"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "B"))
    }

    @Test
    fun `complex evaluator requires exact selected set`() {
        val q = question(
            type = TryoutQuestionType.COMPLEX_MULTIPLE_CHOICE,
            correctAnswers = listOf("A", "C"),
        )

        assertTrue(TryoutAnswerEvaluator.isCorrect(q, "[\"C\",\"A\"]"))
        assertTrue(TryoutAnswerEvaluator.isAnswered(q.type, "[\"A\"]"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "[\"A\"]"))
        assertFalse(TryoutAnswerEvaluator.isAnswered(q.type, "[]"))
    }

    @Test
    fun `true false evaluator rejects partial table`() {
        val q = question(
            type = TryoutQuestionType.TRUE_FALSE_TABLE,
            statements = listOf(
                TryoutStatementPayload("Satu", true),
                TryoutStatementPayload("Dua", false),
                TryoutStatementPayload("Tiga", true),
            ),
        )

        assertTrue(TryoutAnswerEvaluator.isCorrect(q, "[true,false,true]"))
        assertTrue(TryoutAnswerEvaluator.isAnswered(q.type, "[true,null,true]"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "[true,null,true]"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "[true,true,true]"))
    }

    @Test
    fun `short answer evaluator accepts equivalent formats`() {
        val q = question(
            type = TryoutQuestionType.SHORT_ANSWER,
            correctAnswers = listOf("3,14", "tiga koma satu empat"),
        )

        assertTrue(TryoutAnswerEvaluator.isCorrect(q, " 3.14 "))
        assertTrue(TryoutAnswerEvaluator.isCorrect(q, "Tiga   Koma Satu Empat"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "3.15"))
        assertFalse(TryoutAnswerEvaluator.isCorrect(q, "   "))
    }

    @Test
    fun `time helpers follow absolute deadlines and Jakarta date`() {
        assertEquals(1L, TryoutTime.remainingSeconds(10_000L, 9_500L))
        assertEquals(1L, TryoutTime.remainingSeconds(10_000L, 9_000L))
        assertEquals(2L, TryoutTime.remainingSeconds(10_000L, 8_999L))
        assertEquals(0L, TryoutTime.remainingSeconds(10_000L, 10_001L))
        assertEquals("03:15:00", TryoutTime.formatHms(11_700L))
        assertEquals("3j 15m", TryoutTime.formatDurationSummary(11_700L))
        assertEquals("1m 5d", TryoutTime.formatDurationSummary(65L))
        assertEquals(
            "2026-12-18",
            TryoutTime.todayDate(java.time.Instant.parse("2026-12-17T17:00:00Z").toEpochMilli()),
        )
        assertEquals("Kamis, 17 Desember 2026", TryoutTime.dateLabel("2026-12-17"))
    }

    @Test
    fun `irt estimate separates strong and weak response patterns`() {
        val easy = question(id = "easy", difficultyB = -1.0)
        val hard = question(id = "hard", difficultyB = 1.0, examOrder = 2)

        val high = TryoutIrtScoring.estimateTheta(listOf(easy to true, hard to true))
        val low = TryoutIrtScoring.estimateTheta(listOf(easy to false, hard to false))

        assertTrue(high > low)
        assertTrue(TryoutIrtScoring.thetaToScore(high) > TryoutIrtScoring.thetaToScore(low))
        assertEquals(200, TryoutIrtScoring.thetaToScore(-100.0))
        assertEquals(1000, TryoutIrtScoring.thetaToScore(100.0))
        assertEquals(600, TryoutIrtScoring.thetaToScore(0.0))
        assertEquals(200, TryoutIrtScoring.thetaToScore(-3.0))
        assertEquals(1000, TryoutIrtScoring.thetaToScore(3.0))
    }

    @Test
    fun `total score is average of completed subtests and partial results are flagged`() {
        val subtests = listOf(
            TryoutSubtestResultSnapshot("PU", "PU", 10, 8, 2, 0, 1.0, 700),
            TryoutSubtestResultSnapshot("LBI", "LBI", 10, 6, 2, 2, 0.2, 640),
            TryoutSubtestResultSnapshot("PM", "PM", 0, 0, 0, 0, -3.0, 200),
        )
        assertEquals(670.0, TryoutIrtScoring.averageSubtestScore(subtests), 0.001)
        assertEquals("670,00", TryoutIrtScoring.formatScore(670.0))
        val snapshot = TryoutResultSnapshot(
            sessionId = "s",
            packageDate = "2026-12-18",
            totalEstimatedScore = 670,
            totalThetaEstimate = 0.0,
            totalQuestions = 20,
            correctCount = 14,
            wrongCount = 4,
            unansweredCount = 2,
            durationSeconds = 60,
            violationCount = 0,
            completionReason = "MANUAL",
            completedAtEpochMs = 0L,
            subtests = subtests,
            scoringVersion = TryoutIrtScoring.SCORING_VERSION,
            totalAverageScore = 670.0,
            averageIsPartial = true,
            completedSubtestCount = 2,
        )
        assertEquals("670,00", snapshot.displayAverageScoreText())
        assertTrue(snapshot.displayAverageIsPartial())
        assertEquals(2, snapshot.displayCompletedSubtestCount())
    }

    @Test
    fun `legacy snapshots map old subtest scores and codes for display`() {
        val legacy = TryoutResultSnapshot(
            sessionId = "s",
            packageDate = "2026-12-18",
            totalEstimatedScore = 50,
            totalThetaEstimate = 0.0,
            totalQuestions = 10,
            correctCount = 5,
            wrongCount = 5,
            unansweredCount = 0,
            durationSeconds = 60,
            violationCount = 0,
            completionReason = "MANUAL",
            completedAtEpochMs = 0L,
            subtests = listOf(
                TryoutSubtestResultSnapshot("LIP", "Literasi Ilmu Pengetahuan", 10, 5, 5, 0, 0.0, 50),
            ),
            scoringVersion = "alterasim_2pl_eap_v1",
        )
        val displayed = legacy.displaySubtests()
        assertEquals("LBI", displayed.first().subtestCode)
        assertEquals("Literasi Bahasa Indonesia", displayed.first().title)
        assertEquals(600, displayed.first().estimatedScore)
        assertTrue(legacy.displayAverageIsPartial())
        assertEquals(600, legacy.displayTotalEstimatedScore())
    }

    @Test
    fun `score summary counts responses and caps duration`() {
        val startedAt = 1_000_000L
        val session = TryoutSessionEntity(
            sessionId = "session-1",
            sessionDate = "2026-12-17",
            status = TryoutSessionStatus.IN_PROGRESS.name,
            startedAtEpochMs = startedAt,
            deadlineAtEpochMs = startedAt + TRYOUT_TOTAL_DURATION_MS,
            updatedAtEpochMs = startedAt,
        )
        val questions = listOf(
            question(id = "q1", examOrder = 1),
            question(id = "q2", examOrder = 2),
        )

        val result = TryoutIrtScoring.score(
            session = session,
            questions = questions,
            selectedAnswers = mapOf("q1" to "A", "q2" to "B"),
            violationCount = 2,
            completedAtEpochMs = startedAt + 60_000L,
            completionReason = TryoutCompletionReason.MANUAL,
        )

        assertEquals("session-1", result.sessionId)
        assertEquals(2, result.totalQuestions)
        assertEquals(1, result.correctCount)
        assertEquals(1, result.wrongCount)
        assertEquals(0, result.unansweredCount)
        assertEquals(60L, result.durationSeconds)
        assertEquals(2, result.violationCount)
        assertEquals("MANUAL", result.completionReason)
        assertEquals(TryoutSubtest.ordered.map { it.code }, result.subtests.map { it.subtestCode })
        val pu = result.subtests.first { it.subtestCode == "PU" }
        assertEquals(2, pu.total)
        assertEquals(1, pu.correct)
        assertEquals(1, pu.wrong)
        assertEquals(0, pu.unanswered)
        assertTrue(result.totalEstimatedScore in 200..1000)
        val completed = result.subtests.filter { it.total > 0 }
        assertEquals(listOf("PU"), completed.map { it.subtestCode })
        assertEquals(1, result.completedSubtestCount)
        assertTrue(result.averageIsPartial)
        assertEquals(completed.sumOf { it.estimatedScore }.toDouble() / completed.size, result.totalAverageScore, 0.001)
    }
}
