package altera.edu.app.data.repository

import altera.edu.app.BuildConfig
import altera.edu.app.core.network.ChatTurnDto
import altera.edu.app.core.network.ContentChunkDto
import altera.edu.app.core.network.GeminiApi
import altera.edu.app.core.network.GeminiContent
import altera.edu.app.core.network.GeminiGenerateContentRequest
import altera.edu.app.core.network.GeminiGenerationConfig
import altera.edu.app.core.network.GeminiInlineData
import altera.edu.app.core.network.GeminiPart
import altera.edu.app.core.network.GenerateFlashcardsResponseDto
import altera.edu.app.core.network.GenerateQuestionsResponseDto
import altera.edu.app.core.network.NetworkMonitor
import altera.edu.app.core.network.QuestionDto
import altera.edu.app.core.network.SummarizeResponseDto
import altera.edu.app.core.network.SummaryDto
import altera.edu.app.core.network.SummarySectionDto
import altera.edu.app.core.network.TutorChatResponseDto
import altera.edu.app.data.ai.AiSettingsStore
import altera.edu.app.data.ai.AssistantResponseSanitizer
import altera.edu.app.data.ai.prompt.DeveloperIdentity
import altera.edu.app.data.ai.prompt.PromptBuilder
import altera.edu.app.data.ai.router.AiCapability
import altera.edu.app.data.ai.router.ModelRegistry
import altera.edu.app.data.ai.router.ModelSpec
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitGeneratedQuiz
import altera.edu.app.feature.habits.data.HabitInvalidOutputException
import altera.edu.app.feature.habits.data.HabitMaterialSource
import altera.edu.app.feature.habits.data.HabitPromptBuilder
import altera.edu.app.feature.habits.data.HabitQuizValidator
import altera.edu.app.feature.tryout.data.TRYOUT_MAX_BATCH_ATTEMPTS
import altera.edu.app.feature.tryout.data.TryoutBatchRequest
import altera.edu.app.feature.tryout.data.TryoutGeneratedBatch
import altera.edu.app.feature.tryout.data.TryoutInvalidOutputException
import altera.edu.app.feature.tryout.data.TryoutPromptBuilder
import altera.edu.app.feature.tryout.data.TryoutQuizValidator
import altera.edu.app.feature.tryout.data.TryoutSubtest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.max

sealed interface AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>
    data class Failure(val code: String, val message: String, val retryable: Boolean) : AiResult<Nothing>
}

data class ImagePart(val mimeType: String, val base64: String)

@Singleton
class AiGatewayRepository @Inject constructor(
    private val api: GeminiApi,
    private val networkMonitor: NetworkMonitor,
    private val json: Json,
    private val settings: AiSettingsStore,
) {
    private val activeModelMutex = Mutex()
    private val requestMutex = Mutex()
    suspend fun summarize(mode: String, chunks: List<ContentChunkDto>): AiResult<SummarizeResponseDto> =
        call(capability = AiCapability.DOCUMENT_TEXT, textForEstimate = chunks.joinToString { it.text }) { model ->
            val prompt = buildString {
                append("Buat ringkasan materi belajar dari konteks di bawah.\n")
                append("Mode ringkasan: $mode.\n")
                append("Bahasa: Indonesia, santai tapi jelas dan mudah dicerna.\n")
                append("Balas HANYA JSON valid dengan bentuk: ")
                append("""{"sections":[{"title":"...","bullets":["..."]}]}""")
                append("\nJangan pakai markdown/code fence.\n\n")
                append(formatChunks(chunks))
            }
            val raw = generate(prompt = prompt, jsonMode = true, system = studySystemPrompt(), model = model)
            val parsed = decodeJson<SummaryPayload>(raw)
            val sections = parsed.sections.mapNotNull { s ->
                val title = s.title.trim().ifBlank { "Poin penting" }
                val bullets = s.bullets.map { it.trim() }.filter { it.isNotBlank() }
                if (bullets.isEmpty() && s.title.isBlank()) null else SummarySectionDto(title, bullets)
            }
            SummarizeResponseDto(summary = SummaryDto(mode = mode, sections = sections), providerUsed = "gemini", model = model)
        }

    suspend fun generateQuestions(
        chunks: List<ContentChunkDto>,
        questionTypes: List<String>,
        count: Int,
        difficulty: String,
    ): AiResult<GenerateQuestionsResponseDto> = call(capability = AiCapability.DOCUMENT_TEXT, textForEstimate = chunks.joinToString { it.text }) { model ->
        val prompt = buildString {
            append("Buat soal latihan dari konteks materi di bawah.\n")
            append("Jumlah soal: $count. Tingkat kesulitan: $difficulty.\n")
            append("Tipe soal yang boleh dipakai: ${questionTypes.joinToString(", ")}.\n")
            append("Gunakan bahasa Indonesia yang jelas.\n")
            append("Balas HANYA JSON valid dengan bentuk: ")
            append("""{"questions":[{"type":"multiple_choice|true_false|short_answer|essay","question":"...","options":["..."],"answer":"...","explanation":"...","sourceRefs":[{"chunkId":"...","page":1}]}]}""")
            append("\nAturan: multiple_choice punya 4 opsi dan answer harus sama persis dengan salah satu opsi; true_false pakai answer 'Benar' atau 'Salah'; explanation singkat dan jelas. sourceRefs boleh kosong kalau tidak yakin.\n")
            append("Jangan pakai markdown/code fence.\n\n")
            append(formatChunks(chunks))
        }
        val raw = generate(prompt = prompt, jsonMode = true, system = studySystemPrompt(), model = model)
        val parsed = decodeJson<QuestionsPayload>(raw)
        val questions = parsed.questions.map { q ->
            QuestionDto(type = q.type.trim(), question = q.question.trim(), options = q.options.map { it.trim() }.filter { it.isNotBlank() }, answer = q.answer.trim(), explanation = q.explanation.trim(), sourceRefs = q.sourceRefs)
        }.filter { it.question.isNotBlank() && it.answer.isNotBlank() }
        GenerateQuestionsResponseDto(questions = questions, providerUsed = "gemini", model = model)
    }

    suspend fun generateFlashcards(chunks: List<ContentChunkDto>, maxCards: Int): AiResult<GenerateFlashcardsResponseDto> =
        call(capability = AiCapability.DOCUMENT_TEXT, textForEstimate = chunks.joinToString { it.text }) { model ->
            val prompt = buildString {
                append("Buat flashcard belajar dari konteks materi di bawah.\n")
                append("Jumlah maksimal: $maxCards kartu.\n")
                append("Gunakan bahasa Indonesia yang ringkas dan enak dipahami.\n")
                append("Balas HANYA JSON valid dengan bentuk: ")
                append("""{"flashcards":[{"front":"...","back":"...","sourceRefs":[{"chunkId":"...","page":1}]}]}""")
                append("\nFront singkat (pertanyaan/istilah), back jelas tapi padat. sourceRefs boleh kosong kalau tidak yakin.\n")
                append("Jangan pakai markdown/code fence.\n\n")
                append(formatChunks(chunks))
            }
            val raw = generate(prompt = prompt, jsonMode = true, system = studySystemPrompt(), model = model)
            val parsed = decodeJson<FlashcardsPayload>(raw)
            val cards = parsed.flashcards.map { altera.edu.app.core.network.FlashcardDto(front = it.front.trim(), back = it.back.trim(), sourceRefs = it.sourceRefs) }.filter { it.front.isNotBlank() && it.back.isNotBlank() }
            GenerateFlashcardsResponseDto(flashcards = cards, providerUsed = "gemini", model = model)
        }

    suspend fun tutorChat(
        message: String,
        history: List<ChatTurnDto>,
        chunks: List<ContentChunkDto>,
        images: List<ImagePart> = emptyList(),
        systemInstruction: String? = null,
    ): AiResult<TutorChatResponseDto> {
        if (DeveloperIdentity.isDeveloperIdentityQuestion(message)) {
            return AiResult.Success(
                TutorChatResponseDto(
                    reply = DeveloperIdentity.answer,
                    citations = emptyList(),
                    sourceMode = "general_knowledge",
                    providerUsed = "altera_identity",
                    model = "",
                )
            )
        }
        return call(
        capability = if (images.isNotEmpty()) AiCapability.IMAGE else AiCapability.TEXT,
        textForEstimate = message + "\n" + chunks.joinToString { it.text },
        preferComplex = isComplexPrompt(message, chunks),
        hasImages = images.isNotEmpty(),
    ) { model ->
        val context = formatChunks(chunks)
        val contents = mutableListOf<GeminiContent>()
        val historyTail = history.takeLast(8)
        for (turn in historyTail) {
            val role = if (turn.role == "assistant") "model" else "user"
            val text = turn.content.trim()
            if (text.isNotBlank()) contents += GeminiContent(role = role, parts = listOf(GeminiPart(text = text)))
        }
        val userText = buildString {
            append(message.trim().ifBlank { "Tolong jelaskan gambar ini." })
            if (context.isNotBlank()) {
                append("\n\nKonteks materi/file (pakai secara alami kalau memang nyambung):\n")
                append(context)
            }
        }
        val parts = mutableListOf<GeminiPart>()
        parts += GeminiPart(text = userText)
        images.forEach { img -> parts += GeminiPart(inlineData = GeminiInlineData(mimeType = img.mimeType, data = img.base64)) }
        contents += GeminiContent(role = "user", parts = parts)

        val reply = AssistantResponseSanitizer.sanitize(
            raw = generateContents(system = systemInstruction ?: tutorSystemPrompt(), contents = contents, jsonMode = false, model = model),
            json = json,
        )
        val sourceMode = when {
            images.isNotEmpty() && chunks.isNotEmpty() -> "mixed"
            chunks.isNotEmpty() -> "mixed"
            else -> "general_knowledge"
        }
        TutorChatResponseDto(reply = reply, citations = emptyList(), sourceMode = sourceMode, providerUsed = "gemini", model = model)
    }
    }

    private fun isComplexPrompt(message: String, chunks: List<ContentChunkDto>): Boolean {
        val m = message.lowercase()
        val cues = listOf("jelaskan", "analisis", "banding", "mengapa", "kenapa", "uraikan", "langkah", "buktikan", "hitung", "turunan", "integral", "esai")
        return message.length > 280 || chunks.sumOf { it.text.length } > 6000 || cues.any { it in m }
    }

    private fun estimateTokens(text: String): Int = max(1, ceil(text.length / 4.0).toInt())

    private fun orderedEnabledForCapability(capability: AiCapability): List<ModelSpec> {
        return ModelRegistry.models.filter { it.verified && capability in it.capabilities && settings.isModelEnabled(it.id) }
    }

    private fun isDailyQuotaExhausted(spec: ModelSpec): Boolean {
        if (spec.quota.rpd <= 0) return false
        val st = settings.getRuntime(spec.id)
        return st.estimatedRequestsToday >= spec.quota.rpd
    }

    private suspend fun resolveActiveModelSpecLocked(capability: AiCapability): ModelSpec? {
        val ordered: List<ModelSpec> = orderedEnabledForCapability(capability)
        if (ordered.isEmpty()) return null
        val nowMs = System.currentTimeMillis()
        val activeId = settings.getActiveModelId()
        var activeIdx = -1
        if (activeId.isNotBlank()) {
            for (i in ordered.indices) {
                if (ordered[i].id == activeId) {
                    activeIdx = i
                    break
                }
            }
        }
        if (activeIdx < 0) {
            val first = ordered[0]
            settings.setActiveModel(first.id, 0, "OK", "", nowMs)
            activeIdx = 0
        }
        for (i in activeIdx until ordered.size) {
            val s = ordered[i]
            val st = settings.getRuntime(s.id)
            if (!st.available) continue
            if (st.cooldownUntilEpochMs > nowMs) continue
            if (!isDailyQuotaExhausted(s)) {
                if (i != activeIdx || settings.getActiveModelId() != s.id) {
                    settings.setActiveModel(s.id, i, "OK", "", nowMs)
                }
                return s
            } else {
                // daily exhausted for this one -> will promote below
                continue
            }
        }
        val last = ordered[ordered.lastIndex]
        settings.setActiveModel(last.id, ordered.lastIndex, "QUOTA_EXHAUSTED", "Daily quota exhausted or unavailable", nowMs)
        return null
    }

    private suspend fun promoteToNextModelLocked(capability: AiCapability, reason: String) {
        val ordered: List<ModelSpec> = orderedEnabledForCapability(capability)
        if (ordered.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val currentId = settings.getActiveModelId()
        var currentIdx = -1
        if (currentId.isNotBlank()) {
            for (i in ordered.indices) {
                if (ordered[i].id == currentId) {
                    currentIdx = i
                    break
                }
            }
        }
        val startIdx = if (currentIdx >= 0) currentIdx + 1 else 0
        for (j in startIdx until ordered.size) {
            val cand = ordered[j]
            settings.setActiveModel(cand.id, j, "OK", "", nowMs)
            aiLogInfo("[AI_ROUTER] Switching active model to next enabled model: ${cand.id} (reason=$reason)")
            return
        }
        if (ordered.isNotEmpty()) {
            val lastIdx = ordered.lastIndex
            val last = ordered[lastIdx]
            settings.setActiveModel(last.id, lastIdx, "QUOTA_EXHAUSTED", reason, nowMs)
        }
    }

    private suspend fun <T> call(
        capability: AiCapability,
        textForEstimate: String,
        preferComplex: Boolean = false,
        hasImages: Boolean = false,
        block: suspend (String) -> T,
    ): AiResult<T> = requestMutex.withLock {
        callLocked(capability, textForEstimate, preferComplex, hasImages, block)
    }

    private suspend fun <T> callLocked(capability: AiCapability, textForEstimate: String, preferComplex: Boolean = false, hasImages: Boolean = false, block: suspend (String) -> T): AiResult<T> = withContext(Dispatchers.IO) {
        if (!networkMonitor.isOnline()) {
            return@withContext AiResult.Failure("OFFLINE", "Kamu lagi offline. Fitur AI butuh internet, tapi catatan & materi yang sudah ada tetap bisa dibuka.", true)
        }
        val key = settings.getApiKey()
        if (key.isBlank()) {
            return@withContext AiResult.Failure("NO_API_KEY", "API key Gemini belum diisi. Isi dulu di Pengaturan ya.", false)
        }
        val specResolved = activeModelMutex.withLock {
            resolveActiveModelSpecLocked(capability)
        }
        if (specResolved == null) {
            return@withContext AiResult.Failure("NO_MODEL", "Semua model terkonfigurasi sudah habis kuota harian atau tidak tersedia. Coba lagi besok atau cek Pengaturan.", true)
        }
        val model = specResolved.id
        aiLogInfo("[AI_ROUTER] Active model: $model capability=${capability.name} preferComplex=$preferComplex hasImages=$hasImages")
        try {
            val result = block(model)
            settings.markSuccess(model, estimateTokens(textForEstimate), 256)
            settings.setActiveModelSuccess(nowMs = System.currentTimeMillis())
            aiLogInfo("[AI_ROUTER] Request successful (model=$model)")
            return@withContext AiResult.Success(result)
        } catch (e: HttpException) {
            val failure = parseHttpError(e, model)
            val retryAfterMs = retryAfterMillis(e)
            val code = e.code()
            val errBody = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            aiLogWarn("[AI_ROUTER] Request failed model=$model http=$code msg=${failure.message}")
            when (code) {
                429 -> {
                    val lower = (failure.message + " " + errBody).lowercase()
                    val dailyHint = lower.contains("quota exceeded") || lower.contains("resource_exhausted") || lower.contains("daily") || lower.contains("rpd")
                    // Heuristic: only promote on clear daily hints; RPM/TPM usually not stated as daily
                    if (dailyHint && (lower.contains("per day") || lower.contains("daily") || lower.contains("rpd") || lower.contains("quota exceeded for metric: generate_content_free_tier_requests"))) {
                        activeModelMutex.withLock {
                            settings.markUnavailable(model, failure.message)
                            settings.setActiveModelQuotaStatus("QUOTA_EXHAUSTED", java.time.LocalDate.now().toString(), failure.message)
                            aiLogWarn("[AI_ROUTER] DAILY_QUOTA_EXHAUSTED suspected -> promote (model=$model)")
                            promoteToNextModelLocked(capability, "HTTP_429_DAILY_QUOTA")
                        }
                    } else {
                        // RPM/TPM or unknown -> cooldown only, do not rotate permanently
                        settings.markCooldown(model, System.currentTimeMillis() + (retryAfterMs ?: 30_000L), failure.message)
                        aiLogInfo("[AI_ROUTER] 429 treated as RPM/TPM/unknown quota -> cooldown only (model=$model)")
                    }
                }
                401, 403 -> return@withContext failure
                404 -> {
                    activeModelMutex.withLock {
                        settings.markUnavailable(model, "INVALID_MODEL_OR_NOT_FOUND: ${failure.message}")
                        aiLogWarn("[AI_ROUTER] INVALID_MODEL/NOT_FOUND (404) -> mark unavailable, no permanent rotation assumption beyond config issue (model=$model)")
                        // Do not auto-promote on 404 as daily quota; treat as config/model issue
                    }
                    return@withContext AiResult.Failure("HTTP_404", "Model tidak tersedia/ID salah untuk endpoint ini. Periksa konfigurasi model.", false)
                }
                503 -> settings.markCooldown(model, System.currentTimeMillis() + (retryAfterMs ?: 10_000L), failure.message)
                in 500..599 -> settings.markCooldown(model, System.currentTimeMillis() + 10_000L, failure.message)
            }
            return@withContext failure
        } catch (e: CancellationException) {
            throw e
        } catch (e: SocketTimeoutException) {
            aiLogWarn("[AI_ROUTER] Request timeout model=$model")
            return@withContext AiResult.Failure("TIMEOUT", "Permintaan AI terlalu lama. Coba lagi sebentar.", true)
        } catch (e: IOException) {
            aiLogWarn("[AI_ROUTER] Network error model=$model: ${e.message}")
            return@withContext AiResult.Failure("NETWORK_ERROR", "Gagal nyambung ke Gemini. Cek koneksi internet kamu lalu coba lagi.", true)
        } catch (e: AiBadOutput) {
            return@withContext AiResult.Failure("AI_INVALID_OUTPUT", e.message ?: "Jawaban AI nggak bisa dibaca. Coba lagi ya.", true)
        } catch (e: AiHttpLikeException) {
            aiLogWarn("[AI_ROUTER] Upstream error model=$model code=${e.code}: ${e.message}")
            val friendly = when (e.code) {
                401, 403 -> "API key Gemini nggak valid atau nggak punya akses. Cek lagi key-nya ya."
                404 -> "Model yang dipilih tidak tersedia. Coba model lain di Pengaturan."
                429 -> "Permintaan AI lagi dibatasi. Coba lagi sebentar."
                503 -> "Layanan AI lagi sibuk. Coba lagi sebentar."
                else -> "Permintaan AI gagal. Coba lagi sebentar."
            }
            val failure = AiResult.Failure("HTTP_${e.code}", friendly, e.code == 429 || e.code >= 500 || e.code == 503)
            if (e.code == 429 || e.code == 503) settings.markCooldown(model, System.currentTimeMillis() + 30_000L, failure.message)
            if (e.code == 404) {
                activeModelMutex.withLock {
                    settings.markUnavailable(model, failure.message)
                }
            }
            return@withContext failure
        } catch (e: Exception) {
            aiLogWarn("[AI_ROUTER] Unexpected error model=$model: ${e.javaClass.simpleName}")
            return@withContext AiResult.Failure("UNEXPECTED_ERROR", "Ada kendala saat memproses permintaan AI. Coba lagi sebentar.", true)
        }
    }

    private fun retryAfterMillis(e: HttpException): Long? {
        val v = e.response()?.headers()?.get("Retry-After")?.trim() ?: return null
        val sec = v.toLongOrNull() ?: return null
        return (sec * 1000L).coerceIn(1000L, 120_000L)
    }

    private suspend fun generate(
        prompt: String,
        jsonMode: Boolean,
        system: String,
        model: String,
        maxOutputTokens: Int = 4096,
    ): String {
        return generateContents(
            system = system,
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
            jsonMode = jsonMode,
            model = model,
            maxOutputTokens = maxOutputTokens,
        )
    }

    private suspend fun generateContents(
        system: String,
        contents: List<GeminiContent>,
        jsonMode: Boolean,
        model: String,
        maxOutputTokens: Int = 4096,
    ): String {
        val key = settings.getApiKey()
        val req = GeminiGenerateContentRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = system))),
            contents = contents,
            generationConfig = GeminiGenerationConfig(
                temperature = 0.8,
                topP = 0.95,
                maxOutputTokens = maxOutputTokens,
                responseMimeType = if (jsonMode) "application/json" else null,
            ),
        )
        val res = api.generateContent(model = model, apiKey = key, request = req)
        res.error?.let { throw AiHttpLikeException(it.code ?: 500, it.message ?: "Gemini error", it.status) }
        val text = res.candidates.firstOrNull()?.content?.parts?.mapNotNull { it.text }?.joinToString("")?.trim().orEmpty()
        if (text.isBlank()) {
            throw AiBadOutput("AI tidak memberi jawaban. Coba lagi atau ubah pertanyaanmu.")
        }
        return text
    }

    private fun parseHttpError(e: HttpException, model: String): AiResult.Failure {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val apiMsg = raw?.let { runCatching { json.decodeFromString<GeminiErrorEnvelope>(it).error?.message }.getOrNull() }
        val lower = (apiMsg ?: raw.orEmpty()).lowercase()
        val quotaLike = lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("exceeded")
        val msg = when (e.code()) {
            400 -> apiMsg ?: "Permintaan ke Gemini ditolak. Coba kecilkan materi/gambar atau cek formatnya."
            401, 403 -> "API key Gemini nggak valid atau nggak punya akses. Cek lagi key-nya ya."
            404 -> "Model $model tidak tersedia untuk API key/proyek ini. Coba model lain di Pengaturan."
            429 -> if (quotaLike) "Kuota model $model lagi habis/mentok limit. ALTERA akan coba model lain kalau tersedia." else "Model $model lagi kena rate limit. ALTERA akan coba lagi/model lain sebentar."
            503 -> "Model $model lagi sibuk/overloaded. Coba lagi sebentar."
            in 500..599 -> "Server Gemini lagi bermasalah. Coba lagi nanti."
            else -> apiMsg ?: "Permintaan AI gagal (HTTP ${e.code()})."
        }
        val retryable = e.code() == 429 || e.code() == 503 || e.code() >= 500 || e.code() == 404
        return AiResult.Failure("HTTP_${e.code()}", msg, retryable)
    }

    private fun formatChunks(chunks: List<ContentChunkDto>): String {
        if (chunks.isEmpty()) return ""
        return chunks.joinToString("\n\n") { c ->
            val page = c.page?.let { " halaman $it" } ?: ""
            "[bagian ${c.chunkId}$page]\n${c.text.trim()}"
        }.take(MAX_CONTEXT_CHARS)
    }

    private inline fun <reified T> decodeJson(raw: String): T {
        val cleaned = raw.trim().removePrefix("```json").removePrefix("```JSON").removePrefix("```").removeSuffix("```").trim()
        return runCatching { json.decodeFromString<T>(cleaned) }
            .getOrElse {
                val start = cleaned.indexOf('{')
                val end = cleaned.lastIndexOf('}')
                if (start >= 0 && end > start) {
                    runCatching { json.decodeFromString<T>(cleaned.substring(start, end + 1)) }
                        .getOrElse { throw AiBadOutput("Format jawaban AI nggak sesuai. Coba lagi ya.") }
                } else {
                    throw AiBadOutput("Format jawaban AI nggak sesuai. Coba lagi ya.")
                }
            }
    }

    private fun studySystemPrompt(): String = """
Kamu adalah asisten belajar ALTERA yang santai, suportif, dan jelas. Gunakan bahasa Indonesia yang luwes dan mudah dicerna.
Aturan: jangan pakai emoji; jangan pakai frasa kaku seperti "Berdasarkan materi yang tersedia"; jangan cetak tag mentah [doc-0]/[source].
Pakai konteks materi secara alami kalau relevan.
""".trimIndent()

    private fun tutorSystemPrompt(): String = """
Kamu adalah ALTERA, partner belajar yang asik, santai, suportif, dan komunikatif. Gunakan bahasa Indonesia yang natural, luwes, dan menyesuaikan gaya user.
Aturan penting:
- Jangan kaku/robotik, jangan pakai pembuka generik berulang, jangan selalu menutup dengan pertanyaan template.
- Pakai materi/file/gambar yang diberikan secara alami kalau relevan. Jangan bilang "Berdasarkan materi yang tersedia" / "Sumber tidak memuat informasi" / "Berdasarkan pengetahuan umum".
- Jangan cetak tag mentah seperti [doc-0] atau [source].
- Jangan pakai emoji.
- Jawaban singkat untuk hal sederhana, rinci saat dibutuhkan. Gunakan Markdown/LaTeX seperlunya agar mudah dibaca.
${PromptBuilder.DEVELOPER_IDENTITY_RULE}
""".trimIndent()

    suspend fun generateTasks(
        instruction: String,
        todayIso: String,
    ): AiResult<altera.edu.app.core.network.GenerateTasksResponseDto> = call(
        capability = AiCapability.TEXT,
        textForEstimate = instruction,
        preferComplex = false,
        hasImages = false,
    ) { model ->
        val prompt = buildString {
            append("Ubah permintaan pengguna menjadi daftar tugas belajar UTBK yang terstruktur.\n")
            append("Tanggal hari ini (acuan): $todayIso (format YYYY-MM-DD).\n")
            append("Pahami bahasa Indonesia sehari-hari dan tanggal relatif seperti hari ini, besok, lusa, minggu depan.\n")
            append("Subtes yang valid (pakai kode saja): PU, PPU, PBM, PK, LBI, LBE, PM.\n")
            append("Balas HANYA JSON valid dengan bentuk: ")
            append("""{"tasks":[{"title":"...","detail":"...","subtest":"PU","dueDateIso":"YYYY-MM-DD atau null","durationMinutes":30}],"needsClarification":null}""")
            append("\nAturan:\n")
            append("- Pecah permintaan menjadi tugas-tugas yang jelas dan bisa dikerjakan.\n")
            append("- Jika user menyebut rentang/berapa hari, buat beberapa tugas.\n")
            append("- durationMinutes angka bulat masuk akal (15-180). Jika tidak disebut, sarankan yang wajar.\n")
            append("- dueDateIso isi null hanya jika tanggal benar-benar tidak bisa ditentukan dari permintaan; jangan mengarang tanggal.\n")
            append("- needsClarification isi string singkat hanya jika info penting benar-benar ambigu; selain itu null.\n")
            append("- Jangan pakai markdown/code fence.\n\n")
            append("Permintaan pengguna:\n")
            append(instruction.trim())
        }
        val raw = generate(prompt = prompt, jsonMode = true, system = taskPlannerSystemPrompt(), model = model)
        val parsed = decodeJson<TasksPayload>(raw)
        val allowed = setOf("PU","PPU","PBM","PK","LBI","LBE","PM")
        val tasks = parsed.tasks.mapNotNull { t ->
            val title = t.title.trim()
            if (title.isBlank()) return@mapNotNull null
            val sub = t.subtest.trim().uppercase().let { if (it in allowed) it else "PU" }
            val dur = t.durationMinutes.takeIf { it > 0 } ?: 30
            val due = t.dueDateIso?.trim()?.takeIf { it.isNotBlank() }
            altera.edu.app.core.network.AiTaskDraftDto(
                title = title,
                detail = t.detail.trim(),
                subtest = sub,
                dueDateIso = due,
                durationMinutes = dur.coerceIn(10, 300),
            )
        }
        altera.edu.app.core.network.GenerateTasksResponseDto(
            tasks = tasks,
            needsClarification = parsed.needsClarification?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun generateLearningMaterialDraft(
        prompt: String,
        subtestCode: String,
        dateIso: String,
    ): AiResult<String> = call(
        capability = AiCapability.TEXT,
        textForEstimate = "$subtestCode $dateIso $prompt",
        preferComplex = true,
        hasImages = false,
    ) { model ->
        generate(prompt = prompt, jsonMode = false, system = dailyLearningMaterialSystemPrompt(), model = model)
    }

    suspend fun generateDailyAdditionalDraft(
        subtestTitle: String,
        topic: String,
        parentTitle: String,
        userRequest: String,
    ): AiResult<String> = call(
        capability = AiCapability.TEXT,
        textForEstimate = "$subtestTitle $topic $userRequest",
        preferComplex = false,
        hasImages = false,
    ) { model ->
        val prompt = """
Buat materi pendalaman (tambahan) untuk materi UTBK berikut.
Subtes: $subtestTitle
Topik materi inti: $topic
Judul materi inti: $parentTitle
Permintaan pengguna: "$userRequest"

Tulis dalam Bahasa Indonesia, terstruktur (Markdown), mendalam tapi ringkas (sekitar 400-900 kata), fokus menjawab permintaan pengguna dan relevan dengan materi inti.
Jangan buat latihan soal/kuis/skor. Sertakan subjudul yang jelas (## ...).
Akhiri dengan satu blok ringkas: [RINGKASAN] ... [/RINGKASAN]
Balas HANYA Markdown + blok ringkasan, tanpa code fence luar.
        """.trimIndent()
        generate(prompt = prompt, jsonMode = false, system = dailyLearningMaterialSystemPrompt(), model = model)
    }

    suspend fun generateHabitQuiz(
        category: HabitCategory,
        dateIso: String,
        materials: List<HabitMaterialSource>,
    ): AiResult<HabitGeneratedQuiz> {
        val basePrompt = HabitPromptBuilder.buildUserPrompt(category, dateIso, materials)
        val validator = HabitQuizValidator(json)
        return call(
            capability = AiCapability.TEXT,
            textForEstimate = basePrompt,
            preferComplex = true,
            hasImages = false,
        ) { model ->
            var lastError: String? = null
            var generated: HabitGeneratedQuiz? = null
            for (attempt in 0 until 2) {
                val prompt = if (lastError == null) basePrompt else buildString {
                    append(basePrompt)
                    append("\n\nPERBAIKAN: Output sebelumnya belum memenuhi validasi (")
                    append(lastError)
                    append("). Pastikan tepat 5 soal, pilihan A-E lengkap dan berbeda, jawaban benar A-E, penjelasan terisi, tingkat kesulitan bervariasi, tanpa soal duplikat. Balas hanya JSON valid.")
                }
                try {
                    val raw = generate(prompt = prompt, jsonMode = true, system = habitSystemPrompt(), model = model)
                    val questions = validator.parseAndValidate(raw, category.code, category.title)
                    generated = HabitGeneratedQuiz(
                        categoryCode = category.code,
                        sourceMaterialIds = materials.map { it.id },
                        questions = questions,
                    )
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: AiBadOutput) {
                    lastError = e.message ?: "Respons AI kosong."
                } catch (e: HabitInvalidOutputException) {
                    lastError = e.message ?: "Format soal tidak valid."
                }
            }
            generated ?: throw AiBadOutput("Soal Habits yang dibuat AI belum valid. Coba lagi ya.")
        }
    }

    suspend fun generateTryoutBatch(request: TryoutBatchRequest): AiResult<TryoutGeneratedBatch> {
        val basePrompt = TryoutPromptBuilder.build(request)
        val validator = TryoutQuizValidator(json)
        return call(
            capability = AiCapability.TEXT,
            textForEstimate = basePrompt,
            preferComplex = true,
            hasImages = false,
        ) { model ->
            var lastError: String? = null
            var generated: TryoutGeneratedBatch? = null
            for (attempt in 0 until TRYOUT_MAX_BATCH_ATTEMPTS) {
                val prompt = if (lastError == null) {
                    basePrompt
                } else {
                    buildString {
                        append(basePrompt)
                        append("\n\nPERBAIKAN WAJIB: Output sebelumnya belum lolos validasi (")
                        append(lastError)
                        append("). Perbaiki dan kirim ulang HANYA JSON valid. Pastikan jumlah soal tepat ")
                        append(request.batchSize)
                        append(", semua type SINGLE_CHOICE dengan tepat 5 opsi A-E dan satu kunci A-E, tanpa opsi shortcut terlarang, explanation terisi, tidak ada duplikat, serta variasi tingkat kesulitan terpenuhi.")
                        if (request.subtest.usesEnglish) {
                            append(" Untuk LBE, seluruh passage, pertanyaan, opsi, dan explanation WAJIB 100% Bahasa Inggris tanpa kata atau kalimat Bahasa Indonesia.")
                        } else {
                            append(" Untuk ${request.subtest.code}, seluruh stimulus, pertanyaan, opsi, dan explanation WAJIB 100% Bahasa Indonesia tanpa kalimat berbahasa Inggris.")
                        }
                    }
                }
                try {
                    val raw = generate(
                        prompt = prompt,
                        jsonMode = true,
                        system = tryoutSystemPrompt(request.subtest),
                        model = model,
                        maxOutputTokens = 8192,
                    )
                    val questions = validator.parseAndValidate(raw, request)
                    generated = TryoutGeneratedBatch(
                        subtestCode = request.subtest.code,
                        questions = questions,
                        sourceMaterialIds = request.materials.map { it.id },
                    )
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: AiBadOutput) {
                    lastError = e.message ?: "Respons AI kosong."
                } catch (e: TryoutInvalidOutputException) {
                    lastError = e.message ?: "Format batch soal tidak valid."
                }
            }
            generated ?: throw AiBadOutput("Batch soal Tryout belum lolos validasi. Coba lagi ya.")
        }
    }

    suspend fun generateLearningContent(
        subjectId: String,
        subjectName: String,
        questionCount: Int,
        durationMinutes: Int,
        dateIso: String,
    ): AiResult<altera.edu.app.core.network.GenerateLearningContentResponseDto> = call(
        capability = AiCapability.TEXT,
        textForEstimate = "$subjectId $subjectName $questionCount $durationMinutes $dateIso UTBK belajar harian",
        preferComplex = true,
        hasImages = false,
    ) { model ->
        val prompt = buildString {
            append("Buat paket belajar harian UTBK untuk subtes $subjectId - $subjectName.\n")
            append("Tanggal acuan: $dateIso. Jumlah soal latihan: $questionCount. Durasi target: $durationMinutes menit.\n")
            append("Fokus kurikulum UTBK/SNBT tahun 2026.\n")
            append("Balas HANYA JSON valid dengan bentuk:\n")
            append("""{"fundamental":{"title":"...","goal":"...","explanation":"...","exampleTitle":"...","exampleQuestion":"...","exampleSolution":"...","keyPoints":["..."],"summary":"..."},"acceleration":{"title":"...","goal":"...","explanation":"...","exampleTitle":"...","exampleQuestion":"...","exampleSolution":"...","keyPoints":["..."],"summary":"..."},"questions":[{"number":1,"text":"...","options":["A","B","C","D","E"],"correctIndex":0,"explanation":"...","difficulty":"mudah|sedang|sulit"}]}""")
            append("\nAturan penting:\n")
            append("- fundamental: bahasa sederhana, bertahap, ramah pemula.\n")
            append("- acceleration: ringkas, lebih mendalam, fokus strategi/trik.\n")
            append("- questions jumlah PERSIS $questionCount. Setiap soal punya tepat 5 options.\n")
            append("- correctIndex adalah indeks 0-4 sesuai jawaban benar pada options.\n")
            append("- explanation singkat, jelas, edukatif.\n")
            append("- Semua konten bahasa Indonesia (kecuali subtes LBE boleh English natural sesuai konteks).\n")
            append("- Jangan pakai markdown/code fence. Jangan tambah field lain.\n")
        }
        val raw = generate(prompt = prompt, jsonMode = true, system = learningSystemPrompt(), model = model)
        val parsed = decodeJson<LearningContentPayload>(raw)
        val qs = parsed.questions.mapIndexedNotNull { idx, q ->
            val text = q.text.trim()
            val opts = q.options.map { it.trim() }.filter { it.isNotBlank() }
            if (text.isBlank() || opts.size < 4) return@mapIndexedNotNull null
            val safeOpts = (opts.take(5) + List((5 - opts.size).coerceAtLeast(0)) { "-" }).take(5)
            val correct = q.correctIndex.coerceIn(0, safeOpts.lastIndex)
            altera.edu.app.core.network.LearningQuestionDto(
                number = if (q.number > 0) q.number else idx + 1,
                text = text,
                options = safeOpts,
                correctIndex = correct,
                explanation = q.explanation.trim().ifBlank { "Pembahasan belum tersedia." },
                difficulty = q.difficulty.trim().ifBlank { "sedang" },
            )
        }.take(questionCount)
        if (qs.isEmpty()) throw AiBadOutput("AI tidak menghasilkan soal latihan yang valid.")
        altera.edu.app.core.network.GenerateLearningContentResponseDto(
            fundamental = parsed.fundamental.toDto(),
            acceleration = parsed.acceleration.toDto(),
            questions = qs,
        )
    }


    private fun taskPlannerSystemPrompt(): String = """
Kamu adalah asisten perencana belajar ALTERA. Tugasmu mengubah permintaan belajar menjadi daftar tugas UTBK yang rapi dan realistis.
Gunakan bahasa Indonesia yang natural. Jawab HANYA JSON valid sesuai skema yang diminta.
Jangan mengarang tanggal. Jangan menambah field lain.
""".trimIndent()

    private fun dailyLearningMaterialSystemPrompt(): String = """
Kamu adalah penulis materi belajar UTBK untuk aplikasi ALTERA.
Tugas: membuat materi inti harian yang mendalam, terstruktur, akurat secara konsep, relevan UTBK, Bahasa Indonesia jelas.
Jangan membuat soal/kuis/skor. Jangan mengarang sumber/fakta palsu. Ikuti struktur dan blok yang diminta pengguna.
""".trimIndent()

    private fun habitSystemPrompt(): String = """
Kamu adalah penyusun soal latihan harian UTBK/SNBT untuk aplikasi ALTERA.
Soal harus diturunkan dari materi Learning yang diberikan sebagai sumber utama, akurat, jelas, dan menguji penalaran.
Jangan mengarang fakta atau materi di luar sumber. Jangan menampilkan tag internal atau metadata.
Jawab HANYA JSON valid sesuai skema yang diminta, tanpa Markdown/code fence.
""".trimIndent()

    private fun tryoutSystemPrompt(subtest: TryoutSubtest): String = buildString {
        append(
            """
            Kamu adalah penyusun soal Tryout UTBK-SNBT 2027 untuk aplikasi ALTERA.
            Buat soal original berkualitas tinggi yang diturunkan dari materi Learning yang diberikan sebagai sumber utama. Soal harus menguji penalaran dan pemahaman, bukan hafalan dangkal, dengan distraktor yang masuk akal dan kunci yang dapat dipertahankan.
            Semua soal WAJIB pilihan ganda tunggal A-E dengan tepat satu jawaban benar. Dilarang membuat pilihan ganda kompleks, benar/salah, isian singkat, atau opsi shortcut seperti "semua jawaban benar"/"all of the above".
            """.trimIndent()
        )
        append("\n")
        if (subtest.usesEnglish) {
            append("Untuk subtes LBE, passage, pertanyaan, seluruh opsi, dan explanation WAJIB 100% Bahasa Inggris yang natural; jangan mencampurkan Bahasa Indonesia.\n")
        } else {
            append("Untuk subtes ${subtest.code} (${subtest.title}), stimulus/bacaan, pertanyaan, seluruh opsi, dan explanation WAJIB 100% Bahasa Indonesia yang natural; jangan menulis kalimat berbahasa Inggris (nama diri/istilah teknis baku/notasi matematika diperbolehkan seperlunya).\n")
        }
        append("Jangan menyalin soal berhak cipta. Jangan mengarang fakta, data, atau sumber di luar materi. Jangan menampilkan metadata internal.\n")
        append("Jawab HANYA JSON valid sesuai skema yang diminta, tanpa Markdown/code fence. Jangan menambah field lain.")
    }

    private fun learningSystemPrompt(): String = """
Kamu adalah Asisten Belajar UTBK ALTERA. Buat materi dan latihan harian yang akurat, jelas, dan sesuai kurikulum UTBK/SNBT 2026.
Gaya: suportif, rapi, mudah dipahami. Jangan pakai emoji. Jangan menyebut sumber internal.
Jawab HANYA JSON valid sesuai skema yang diminta. Jangan menambah field lain.
""".trimIndent()

    companion object {
        private const val MAX_CONTEXT_CHARS = 30000
    }
}

private fun aiLogInfo(message: String) {
    if (BuildConfig.DEBUG) android.util.Log.i("AI_ROUTER", message)
}

private fun aiLogWarn(message: String) {
    if (BuildConfig.DEBUG) android.util.Log.w("AI_ROUTER", message)
}

private class AiBadOutput(message: String) : Exception(message)
private class AiHttpLikeException(val code: Int, message: String, val status: String?) : Exception(message)

@Serializable
private data class GeminiErrorEnvelope(val error: altera.edu.app.core.network.GeminiError? = null)

@Serializable private data class SummaryPayload(val sections: List<SummarySectionPayload> = emptyList())
@Serializable private data class SummarySectionPayload(val title: String = "", val bullets: List<String> = emptyList())
@Serializable private data class QuestionsPayload(val questions: List<QuestionPayload> = emptyList())
@Serializable private data class QuestionPayload(
    val type: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val answer: String = "",
    val explanation: String = "",
    val sourceRefs: List<altera.edu.app.core.network.SourceRefDto> = emptyList(),
)
@Serializable private data class FlashcardsPayload(val flashcards: List<FlashcardPayload> = emptyList())
@Serializable private data class FlashcardPayload(
    val front: String = "",
    val back: String = "",
    val sourceRefs: List<altera.edu.app.core.network.SourceRefDto> = emptyList(),
)

@Serializable private data class TasksPayload(
    val tasks: List<TaskPayload> = emptyList(),
    val needsClarification: String? = null,
)
@Serializable private data class TaskPayload(
    val title: String = "",
    val detail: String = "",
    val subtest: String = "PU",
    val dueDateIso: String? = null,
    val durationMinutes: Int = 30,
)

@Serializable private data class LearningContentPayload(
    val fundamental: LearningMaterialPayload = LearningMaterialPayload(),
    val acceleration: LearningMaterialPayload = LearningMaterialPayload(),
    val questions: List<LearningQuestionPayload> = emptyList(),
)
@Serializable private data class LearningMaterialPayload(
    val title: String = "",
    val goal: String = "",
    val explanation: String = "",
    val exampleTitle: String = "",
    val exampleQuestion: String = "",
    val exampleSolution: String = "",
    val keyPoints: List<String> = emptyList(),
    val summary: String = "",
) {
    fun toDto() = altera.edu.app.core.network.LearningMaterialDto(
        title = title.trim(), goal = goal.trim(), explanation = explanation.trim(),
        exampleTitle = exampleTitle.trim(), exampleQuestion = exampleQuestion.trim(), exampleSolution = exampleSolution.trim(),
        keyPoints = keyPoints.map { it.trim() }.filter { it.isNotBlank() }, summary = summary.trim()
    )
}
@Serializable private data class LearningQuestionPayload(
    val number: Int = 0,
    val text: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val difficulty: String = "sedang",
)
