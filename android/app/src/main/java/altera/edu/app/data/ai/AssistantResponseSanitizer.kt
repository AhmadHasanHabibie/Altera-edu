package altera.edu.app.data.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Defensive cleanup for chat responses coming from the AI gateway.
 *
 * Goals:
 * - Never show internal transport JSON / metadata to the user.
 * - Still preserve intentional fenced code blocks (including JSON examples the
 *   user explicitly asked for).
 * - Never throw on malformed output; worst case the original text is returned.
 */
object AssistantResponseSanitizer {
    private const val MAX_CHARS = 200_000

    private val textKeys = listOf("reply", "answer", "content", "message", "text", "response", "output")
    private val structuralKeys = setOf("sections", "section", "questions", "question", "flashcards", "tasks", "needsClarification", "choices", "items")
    private val metadataKeys = setOf(
        "providerUsed", "provider_used", "sourceMode", "source_mode", "citations", "warnings",
        "model", "usageMetadata", "usage", "finishReason", "requestId", "latencyMs", "tokens",
    )

    private val fenceRegex = Regex("^```([A-Za-z0-9_-]*)\\s*\\n([\\s\\S]*?)\\n?```$")
    private val embeddedFenceRegex = Regex("```([A-Za-z0-9_-]*)\\s*\\n([\\s\\S]*?)\\n?```")

    fun sanitize(raw: String, json: Json): String {
        var text = raw.replace("\uFEFF", "").trim()
        if (text.isEmpty()) return ""
        if (text.length > MAX_CHARS) text = text.take(MAX_CHARS)
        text = stripRouterLines(text)
        text = extractFromJsonText(text, json) ?: text
        text = unwrapFenceIfInternal(text, json) ?: text
        text = replaceEmbeddedInternalJsonFences(text, json)
        text = stripInternalArtifacts(text)
        return text.trim()
    }

    private fun unwrapFenceIfInternal(text: String, json: Json): String? {
        val match = fenceRegex.find(text) ?: return null
        val lang = match.groupValues[1].lowercase()
        val inner = match.groupValues[2].trim()
        if (lang == "markdown" || lang == "md") return inner

        val element = parseJson(inner, json)
        val obj = element as? JsonObject
        if (obj == null) {
            // A whole answer wrapped in a bare ``` ... ``` fence is usually a
            // model formatting mistake; unwrap markdown-looking prose but keep
            // actual code blocks intact.
            if (lang.isEmpty() && !looksLikeCode(inner) && looksLikeMarkdown(inner)) return inner
            return null
        }
        val keys = obj.keys
        val hasMetadata = keys.any { it in metadataKeys }
        val hasEnvelope = "reply" in keys || keys.any { it in structuralKeys }
        return if (lang == "json" || lang.isEmpty()) {
            val internal = hasMetadata ||
                ("reply" in keys && keys.size <= 3) ||
                (lang.isEmpty() && hasEnvelope) ||
                (keys.any { it in textKeys } && keys.size == 1)
            if (internal) extractFromElement(element).orEmpty() else null
        } else {
            null
        }
    }

    private fun replaceEmbeddedInternalJsonFences(text: String, json: Json): String {
        if (!text.contains("```")) return text
        return embeddedFenceRegex.replace(text) { match ->
            val lang = match.groupValues[1].lowercase()
            val inner = match.groupValues[2]
            if (lang.isNotEmpty() && lang != "json") return@replace match.value
            val obj = parseJson(inner, json) as? JsonObject ?: return@replace match.value
            val keys = obj.keys
            val internal = keys.any { it in metadataKeys } ||
                ("reply" in keys && keys.size <= 3) ||
                (keys.any { it in textKeys } && keys.size == 1)
            if (!internal) match.value else (extractFromObject(obj) ?: "")
        }
    }

    private fun stripRouterLines(text: String): String {
        if (!text.contains("[AI_ROUTER]")) return text
        val out = ArrayList<String>()
        var inCode = false
        for (line in text.lines()) {
            if (line.trimStart().startsWith("```")) {
                inCode = !inCode
                out += line
            } else if (!inCode && line.contains("[AI_ROUTER]")) {
                continue
            } else {
                out += line
            }
        }
        return out.joinToString("\n").trim()
    }

    private fun looksLikeCode(text: String): Boolean {
        val t = text.trim()
        if (t.startsWith("{") || t.startsWith("[") || t.startsWith("<?xml") || t.startsWith("<html")) return true
        val cues = listOf("fun ", "val ", "var ", "class ", "def ", "import ", "public ", "private ", "function ", "const ", "SELECT ", "<div", "package ")
        return cues.any { t.contains(it) } && t.contains('\n')
    }

    private fun looksLikeMarkdown(text: String): Boolean {
        val lines = text.lines()
        if (lines.any { Regex("^#{1,6}\\s+").containsMatchIn(it.trim()) }) return true
        if (lines.any { Regex("^([-*+]|\\d+\\.)\\s+").containsMatchIn(it.trim()) }) return true
        return text.contains("**") || text.contains("$$") ||
            text.contains("[!NOTE]") || text.contains("[!TIP]") ||
            text.contains("[!IMPORTANT]") || text.contains("[!WARNING]")
    }

    private fun extractFromJsonText(text: String, json: Json): String? {
        val trimmed = text.trim()
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[") && !trimmed.startsWith("\"")) return null
        val element = parseJson(trimmed, json) ?: return null
        return when (element) {
            is JsonObject -> {
                val keys = element.keys
                val looksInternal = keys.any { it in metadataKeys } ||
                    "reply" in keys ||
                    keys.any { it in structuralKeys } ||
                    (keys.any { it in textKeys } && keys.any { it in metadataKeys })
                if (!looksInternal) null else extractFromElement(element).orEmpty()
            }
            is JsonArray -> {
                val extracted = element.mapNotNull { extractFromElement(it) }.filter { it.isNotBlank() }
                if (extracted.isEmpty()) null else extracted.joinToString("\n\n")
            }
            is JsonPrimitive -> element.contentOrNull?.takeIf { element.isString }
            else -> null
        }
    }

    private fun parseJson(text: String, json: Json): JsonElement? =
        runCatching { json.parseToJsonElement(text.trim()) }.getOrNull()

    private fun extractFromElement(element: JsonElement): String? = when (element) {
        is JsonObject -> extractFromObject(element)
        is JsonArray -> element.mapNotNull { extractFromElement(it) }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
            .takeIf { it.isNotBlank() }
        is JsonPrimitive -> element.contentOrNull?.takeIf { element.isString && it.isNotBlank() }
        else -> null
    }

    private fun extractFromObject(obj: JsonObject): String? {
        for (key in textKeys) {
            val primitive = obj[key] as? JsonPrimitive ?: continue
            if (primitive.isString) {
                val value = primitive.contentOrNull?.trim().orEmpty()
                if (value.isNotBlank()) return value
            }
        }
        val nested = obj["data"] as? JsonObject
        if (nested != null) extractFromObject(nested)?.let { return it }

        val sections = obj["sections"] as? JsonArray
        if (sections != null) {
            val sb = StringBuilder()
            sections.forEach { section ->
                val sec = section as? JsonObject ?: return@forEach
                val title = (sec["title"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                val bullets = (sec["bullets"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                if (title.isNotBlank()) sb.append("## ").append(title).append('\n')
                bullets.forEach { sb.append("- ").append(it).append('\n') }
                sb.append('\n')
            }
            val out = sb.toString().trim()
            if (out.isNotBlank()) return out
        }
        return null
    }

    /**
     * Removes known internal artifacts outside fenced code blocks only, so
     * legitimate code samples are left untouched.
     */
    private fun stripInternalArtifacts(text: String): String {
        val lines = text.lines()
        val out = ArrayList<String>(lines.size)
        var inCode = false
        for (line in lines) {
            if (line.trimStart().startsWith("```")) {
                inCode = !inCode
                out += line
                continue
            }
            if (inCode) {
                out += line
                continue
            }
            if (line.contains("[AI_ROUTER]")) continue
            var cleaned = line
            cleaned = cleaned.replace(Regex("\\[doc-\\d+\\]", RegexOption.IGNORE_CASE), "")
            cleaned = cleaned.replace(Regex("\\[/?(?:source|bagian)(?:\\s+[^\\]]*)?\\]", RegexOption.IGNORE_CASE), "")
            out += cleaned
        }
        return out.joinToString("\n")
    }
}
