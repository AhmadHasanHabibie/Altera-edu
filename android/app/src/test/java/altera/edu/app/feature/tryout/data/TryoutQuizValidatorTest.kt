package altera.edu.app.feature.tryout.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TryoutQuizValidatorTest {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    private val validator = TryoutQuizValidator(json)

    private fun request(
        subtest: TryoutSubtest = TryoutSubtest.PU,
        batchIndex: Int = 0,
        batchCount: Int = 3,
        batchSize: Int = 10,
        startNumber: Int = 1,
        existing: List<String> = emptyList(),
    ) = TryoutBatchRequest(
        subtest = subtest,
        batchIndex = batchIndex,
        batchCount = batchCount,
        batchSize = batchSize,
        startNumber = startNumber,
        dateIso = "2026-12-17",
        materials = emptyList(),
        existingQuestionTexts = existing,
    )

    private fun single(number: Int): TryoutQuestionPayload = TryoutQuestionPayload(
        type = "SINGLE_CHOICE",
        stimulus = "Bacaan nomor $number untuk soal penalaran.",
        question = "Soal nomor $number meminta penalaran yang tepat?",
        options = (1..5).map { "Opsi ${it + number}" },
        correctAnswers = listOf("A"),
        explanation = "Penjelasan nomor $number.",
        difficulty = when (number % 3) {
            0 -> "SULIT"
            1 -> "MUDAH"
            else -> "SEDANG"
        },
    )

    private fun validQuestions(): List<TryoutQuestionPayload> = (1..10).map { single(it) }

    private fun lbeSingle(number: Int): TryoutQuestionPayload {
        val passage = when (number % 3) {
            0 -> "Passage $number: Green plants use sunlight to make food through photosynthesis. This process supports life on Earth."
            1 -> "Passage $number: Scientists study fossil records to understand how ancient animals lived. Their findings help explain changes in climate."
            else -> "Passage $number: A well-designed public library offers books, quiet study rooms, and digital archives. These services support lifelong learning."
        }
        val options = listOf(
            "It explains a central idea about the topic in the passage.",
            "It argues that the topic has no practical value.",
            "It describes an event that never happened.",
            "It lists unrelated facts without a focus.",
            "It predicts an impossible future event.",
        )
        return TryoutQuestionPayload(
            type = "SINGLE_CHOICE",
            stimulus = passage,
            question = "What is the main idea of passage $number?",
            options = options,
            correctAnswers = listOf("A"),
            explanation = "The passage presents a clear central idea about the topic.",
            difficulty = if (number % 2 == 0) "SEDANG" else "MUDAH",
        )
    }

    private fun lbeQuestions(): List<TryoutQuestionPayload> = (1..10).map { lbeSingle(it) }

    private fun payload(
        subtestCode: String = "PU",
        questions: List<TryoutQuestionPayload> = validQuestions(),
    ): String = json.encodeToString(TryoutBatchPayload(subtestCode = subtestCode, questions = questions))

    @Test
    fun `valid single choice batch returns normalized questions and parameters`() {
        val result = validator.parseAndValidate(payload(), request())

        assertEquals(10, result.size)
        assertEquals((1..10).toList(), result.map { it.numberInSubtest })
        assertTrue(result.all { it.type == TryoutQuestionType.SINGLE_CHOICE })
        assertTrue(result.all { it.statements.isEmpty() })
        assertTrue(result.all { it.correctAnswers.size == 1 })
        assertEquals(TryoutQuestionType.SINGLE_CHOICE, result.first().type)
        assertEquals(1.0, result.first().discriminationA, 0.0)
        assertEquals(-0.85, result[0].difficultyB, 0.0)
        assertEquals(0.0, result[1].difficultyB, 0.0)
        assertEquals(0.90, result[2].difficultyB, 0.0)
    }

    @Test
    fun `validator accepts fenced json surrounding prose and blank subtest code`() {
        val raw = "Berikut hasil batch:\n```json\n${payload(subtestCode = "")}\n```\nSelesai."
        assertEquals(10, validator.parseAndValidate(raw, request()).size)
    }

    @Test
    fun `validator rejects wrong code wrong count and invalid json`() {
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(subtestCode = "PK"), request())
        }
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = validQuestions().dropLast(1)), request())
        }
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate("bukan json", request())
        }
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate("{", request())
        }
    }

    @Test
    fun `validator rejects duplicate against existing stems and within batch`() {
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(),
                request(existing = listOf("  SOAL NOMOR 1   MEMINTA PENALARAN YANG TEPAT? ")),
            )
        }

        val duplicated = validQuestions().toMutableList()
        duplicated[1] = duplicated[1].copy(question = "  ${duplicated[0].question.uppercase()}  ")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = duplicated), request())
        }
    }

    @Test
    fun `validator rejects every non single choice question type`() {
        val complex = validQuestions().toMutableList()
        complex[7] = complex[7].copy(
            type = "COMPLEX_MULTIPLE_CHOICE",
            correctAnswers = listOf("B", "D"),
        )
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = complex), request())
        }

        val trueFalse = validQuestions().toMutableList()
        trueFalse[8] = trueFalse[8].copy(
            type = "TRUE_FALSE_TABLE",
            options = emptyList(),
            statements = listOf(
                TryoutStatementPayload("Pernyataan pertama", true),
                TryoutStatementPayload("Pernyataan kedua", false),
                TryoutStatementPayload("Pernyataan ketiga", true),
            ),
            correctAnswers = emptyList(),
        )
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = trueFalse), request())
        }

        val shortAnswer = validQuestions().toMutableList()
        shortAnswer[9] = shortAnswer[9].copy(
            type = "SHORT_ANSWER",
            options = emptyList(),
            correctAnswers = listOf("42", "empat puluh dua"),
        )
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = shortAnswer), request())
        }
    }

    @Test
    fun `validator rejects malformed answer shapes options and explanation`() {
        val badKey = validQuestions().toMutableList()
        badKey[0] = badKey[0].copy(correctAnswers = listOf("F"))
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = badKey), request())
        }

        val multipleKeys = validQuestions().toMutableList()
        multipleKeys[0] = multipleKeys[0].copy(correctAnswers = listOf("A", "B"))
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = multipleKeys), request())
        }

        val emptyKey = validQuestions().toMutableList()
        emptyKey[0] = emptyKey[0].copy(correctAnswers = emptyList())
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = emptyKey), request())
        }

        val fourOptions = validQuestions().toMutableList()
        fourOptions[0] = fourOptions[0].copy(options = listOf("A", "B", "C", "D"))
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = fourOptions), request())
        }

        val duplicateOptions = validQuestions().toMutableList()
        duplicateOptions[0] = duplicateOptions[0].copy(options = listOf("Satu", "Satu", "Tiga", "Empat", "Lima"))
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = duplicateOptions), request())
        }

        val blankOption = validQuestions().toMutableList()
        blankOption[0] = blankOption[0].copy(options = listOf("Satu", " ", "Tiga", "Empat", "Lima"))
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = blankOption), request())
        }

        val blankExplanation = validQuestions().toMutableList()
        blankExplanation[2] = blankExplanation[2].copy(explanation = " ")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = blankExplanation), request())
        }
    }

    @Test
    fun `validator strips option prefixes and accepts blank type as single choice`() {
        val questions = validQuestions().toMutableList()
        questions[0] = questions[0].copy(
            type = "",
            options = listOf("A. Satu", "B. Dua", "C. Tiga", "D. Empat", "E. Lima"),
        )
        val result = validator.parseAndValidate(payload(questions = questions), request())

        assertEquals(listOf("Satu", "Dua", "Tiga", "Empat", "Lima"), result.first().options)
        assertEquals(TryoutQuestionType.SINGLE_CHOICE, result.first().type)
    }

    @Test
    fun `validator rejects forbidden shortcut options in Indonesian and English`() {
        val shortcuts = listOf(
            "Semua jawaban benar",
            "Semua jawaban tersebut benar",
            "Semua pilihan di atas benar",
            "Tidak ada jawaban yang benar",
            "A dan B benar",
            "A dan B keduanya benar",
            "Pilihan A dan B benar",
            "A, B, dan C benar",
            "All of the above",
            "None of the above",
            "A and B are correct",
            "Both A and B",
            "Options A and B are correct",
        )
        for (shortcut in shortcuts) {
            val questions = validQuestions().toMutableList()
            questions[0] = questions[0].copy(
                options = listOf(shortcut, "Opsi dua", "Opsi tiga", "Opsi empat", "Opsi lima"),
            )
            assertThrows("Shortcut must be rejected: $shortcut", TryoutInvalidOutputException::class.java) {
                validator.parseAndValidate(payload(questions = questions), request())
            }
        }
    }

    @Test
    fun `validator requires varied difficulty and stimulus for LBI`() {
        val sameDifficulty = validQuestions().map { it.copy(difficulty = "SEDANG") }
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(payload(questions = sameDifficulty), request())
        }

        val missingStimulus = validQuestions().toMutableList()
        missingStimulus[0] = missingStimulus[0].copy(stimulus = " ")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBI", questions = missingStimulus),
                request(subtest = TryoutSubtest.LBI, batchCount = 3),
            )
        }
    }

    @Test
    fun `validator rejects English content in Indonesian subtests`() {
        val questions = validQuestions().toMutableList()
        questions[0] = questions[0].copy(
            stimulus = "The graph shows how the population changed over time.",
            question = "What is the main idea of the passage?",
            options = listOf(
                "The population increased significantly.",
                "The population stayed the same.",
                "The population disappeared.",
                "The graph has no data.",
                "The passage has no clear idea.",
            ),
            explanation = "The passage explains the population trend clearly.",
        )
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBI", questions = questions),
                request(subtest = TryoutSubtest.LBI, batchCount = 3),
            )
        }

        val lbePayload = lbeQuestions().toMutableList()
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBI", questions = lbePayload),
                request(subtest = TryoutSubtest.LBI, batchCount = 3),
            )
        }
    }

    @Test
    fun `validator accepts full English LBE batch`() {
        val result = validator.parseAndValidate(
            payload(subtestCode = "LBE", questions = lbeQuestions()),
            request(subtest = TryoutSubtest.LBE, batchCount = 2),
        )

        assertEquals(10, result.size)
        assertTrue(result.all { it.type == TryoutQuestionType.SINGLE_CHOICE })
        assertTrue(result.all { it.stimulus.isNotBlank() })
        assertTrue(result.all { it.options.size == 5 })
        assertTrue(result.all { TryoutLanguageValidator.fullEnglishError(it.stimulus, it.questionText, it.options, it.explanation) == null })
    }

    @Test
    fun `validator rejects LBE with Indonesian in any field and blank stimulus`() {
        val base = lbeQuestions()

        val badStimulus = base.toMutableList()
        badStimulus[0] = badStimulus[0].copy(stimulus = "Ini adalah passage bahasa Indonesia.")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBE", questions = badStimulus),
                request(subtest = TryoutSubtest.LBE, batchCount = 2),
            )
        }

        val badQuestion = base.toMutableList()
        badQuestion[0] = badQuestion[0].copy(question = "What adalah the main idea of the passage?")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBE", questions = badQuestion),
                request(subtest = TryoutSubtest.LBE, batchCount = 2),
            )
        }

        val badOption = base.toMutableList()
        badOption[0] = badOption[0].copy(
            options = badOption[0].options.mapIndexed { index, option ->
                if (index == 0) "Jawaban yang benar tentang topik" else option
            },
        )
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBE", questions = badOption),
                request(subtest = TryoutSubtest.LBE, batchCount = 2),
            )
        }

        val badExplanation = base.toMutableList()
        badExplanation[0] = badExplanation[0].copy(explanation = "Penjelasan passage ini dalam Bahasa Indonesia.")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBE", questions = badExplanation),
                request(subtest = TryoutSubtest.LBE, batchCount = 2),
            )
        }

        val blankStimulus = base.toMutableList()
        blankStimulus[0] = blankStimulus[0].copy(stimulus = " ")
        assertThrows(TryoutInvalidOutputException::class.java) {
            validator.parseAndValidate(
                payload(subtestCode = "LBE", questions = blankStimulus),
                request(subtest = TryoutSubtest.LBE, batchCount = 2),
            )
        }
    }

    @Test
    fun `stored question validator enforces strict single choice and language rules`() {
        val lbe = lbeSingle(1)
        assertTrue(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.LBE,
                questionType = "SINGLE_CHOICE",
                stimulus = lbe.stimulus,
                questionText = lbe.question,
                options = lbe.options,
                correctAnswers = lbe.correctAnswers,
                explanation = lbe.explanation,
                difficultyLabel = lbe.difficulty,
            )
        )
        assertTrue(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.PU,
                questionType = "SINGLE_CHOICE",
                stimulus = "",
                questionText = "Pertanyaan valid?",
                options = listOf("Satu", "Dua", "Tiga", "Empat", "Lima"),
                correctAnswers = listOf("A"),
                explanation = "Penjelasan valid.",
                difficultyLabel = "SEDANG",
            )
        )
        assertFalse(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.PU,
                questionType = "COMPLEX_MULTIPLE_CHOICE",
                stimulus = "",
                questionText = "Pertanyaan kompleks?",
                options = listOf("Satu", "Dua", "Tiga", "Empat", "Lima"),
                correctAnswers = listOf("A", "C"),
                explanation = "Penjelasan valid.",
                difficultyLabel = "SEDANG",
            )
        )
        assertFalse(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.PU,
                questionType = "SINGLE_CHOICE",
                stimulus = "",
                questionText = "Pertanyaan shortcut?",
                options = listOf("Semua jawaban benar", "Dua", "Tiga", "Empat", "Lima"),
                correctAnswers = listOf("A"),
                explanation = "Penjelasan valid.",
                difficultyLabel = "SEDANG",
            )
        )
        assertFalse(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.LBE,
                questionType = "SINGLE_CHOICE",
                stimulus = "Ini adalah bacaan.",
                questionText = lbe.question,
                options = lbe.options,
                correctAnswers = lbe.correctAnswers,
                explanation = lbe.explanation,
                difficultyLabel = lbe.difficulty,
            )
        )
        assertFalse(
            TryoutStoredQuestionValidator.isValid(
                subtest = TryoutSubtest.PU,
                questionType = "SINGLE_CHOICE",
                stimulus = "The table shows the number of students in each class.",
                questionText = "Which statement best describes the data?",
                options = listOf("The data increases.", "The data is empty.", "The data has no trend.", "The data is unrelated.", "The data is missing."),
                correctAnswers = listOf("A"),
                explanation = "The table shows an increasing trend.",
                difficultyLabel = "SEDANG",
            )
        )
    }

    @Test
    fun `prompt builder uses learning materials and target subtest`() {
        val material = TryoutMaterialSource(
            id = 7L,
            subtestCode = "LBI",
            subtestTitle = "Literasi Bahasa Indonesia",
            title = "Membaca kritis",
            topic = "Ide pokok",
            summary = "Ringkasan materi.",
            contentMarkdown = "Isi materi literasi dari Learning.",
        )
        val prompt = TryoutPromptBuilder.build(
            request(TryoutSubtest.LBI).copy(materials = listOf(material)),
        )

        assertTrue(prompt.contains("Literasi Bahasa Indonesia (LBI)"))
        assertTrue(prompt.contains("100% BAHASA INDONESIA"))
        assertTrue(prompt.contains("DILARANG menulis pertanyaan, opsi, stimulus, atau explanation dalam Bahasa Inggris"))
        assertTrue(prompt.contains("Isi materi literasi dari Learning."))
        assertTrue(prompt.contains("PERSIS 10 soal"))
        assertTrue(prompt.contains("sourceMaterialId: 7"))
        assertTrue(prompt.contains("PILIHAN GANDA TUNGGAL"))
        assertTrue(prompt.contains("tepat 5 opsi A-E"))
        assertTrue(prompt.contains("DILARANG membuat pilihan ganda kompleks"))
        assertFalse(prompt.contains("COMPLEX_MULTIPLE_CHOICE"))
        assertFalse(prompt.contains("TRUE_FALSE_TABLE"))
        assertFalse(prompt.contains("SHORT_ANSWER"))
    }

    @Test
    fun `PU prompt maps inductive deductive and quantitative batches`() {
        val inductive = TryoutPromptBuilder.build(request(TryoutSubtest.PU, batchIndex = 0))
        assertTrue(inductive.contains("Penalaran Induktif"))
        assertTrue(inductive.contains("soal 1-10"))

        val deductive = TryoutPromptBuilder.build(request(TryoutSubtest.PU, batchIndex = 1))
        assertTrue(deductive.contains("Penalaran Deduktif"))
        assertTrue(deductive.contains("soal 11-20"))

        val quantitative = TryoutPromptBuilder.build(request(TryoutSubtest.PU, batchIndex = 2))
        assertTrue(quantitative.contains("Penalaran Kuantitatif"))
        assertTrue(quantitative.contains("soal 21-30"))
    }

    @Test
    fun `LBE prompt requires fully English content`() {
        val prompt = TryoutPromptBuilder.build(request(TryoutSubtest.LBE, batchCount = 2))

        assertTrue(prompt.contains("100% BAHASA INGGRIS"))
        assertTrue(prompt.contains("DILARANG mencampurkan Bahasa Indonesia"))
        assertTrue(prompt.contains("Seluruh passage, pertanyaan, opsi, dan explanation wajib 100% Bahasa Inggris"))
        assertTrue(prompt.contains("PERSIS 10 soal"))
        assertTrue(prompt.contains("\"type\":\"SINGLE_CHOICE\""))
    }
}
