package altera.edu.app.data.ai

import altera.edu.app.core.network.ContentChunkDto

data class ChunkBatch(val chunks: List<ContentChunkDto>) {
    val totalChars: Int get() = chunks.sumOf { it.text.length }
}

data class SummaryPlan(
    val batches: List<ChunkBatch>,
    val truncated: Boolean,
    val totalChars: Int,
    val includedChars: Int,
) {
    val requiresMerge: Boolean get() = batches.size > 1
}

/**
 * Memecah materi menjadi batch permintaan AI yang aman.
 * Materi panjang diringkas bertahap (map-reduce), bukan dikirim utuh.
 */
object SummaryPlanner {
    const val MAX_CHARS_PER_BATCH = 24_000
    const val MAX_BATCHES = 4
    const val DEFAULT_CHUNK_CHARS = 1_800

    fun chunksFromText(
        text: String,
        chunkIdPrefix: String = "t",
        maxChars: Int = DEFAULT_CHUNK_CHARS,
    ): List<ContentChunkDto> {
        val clean = text.replace("\r\n", "\n").trim()
        if (clean.isEmpty()) return emptyList()
        val parts = mutableListOf<String>()
        val paragraphs = clean.split(Regex("\n\n+"))
        val current = StringBuilder()
        fun flush() {
            if (current.isNotEmpty()) {
                parts.add(current.toString().trim())
                current.clear()
            }
        }
        for (raw in paragraphs) {
            val para = raw.trim()
            if (para.isEmpty()) continue
            if (para.length > maxChars) {
                flush()
                var i = 0
                while (i < para.length) {
                    val end = (i + maxChars).coerceAtMost(para.length)
                    parts.add(para.substring(i, end).trim())
                    i = end
                }
                continue
            }
            if (current.length + para.length + 2 > maxChars) flush()
            if (current.isNotEmpty()) current.append("\n\n")
            current.append(para)
        }
        flush()
        return parts.filter { it.isNotBlank() }
            .mapIndexed { index, part -> ContentChunkDto(chunkId = "$chunkIdPrefix-$index", text = part) }
    }

    fun plan(
        chunks: List<ContentChunkDto>,
        maxCharsPerBatch: Int = MAX_CHARS_PER_BATCH,
        maxBatches: Int = MAX_BATCHES,
    ): SummaryPlan {
        require(maxCharsPerBatch > 0) { "maxCharsPerBatch harus > 0" }
        require(maxBatches > 0) { "maxBatches harus > 0" }

        val safeChunks = chunks
            .map { it.copy(text = it.text.trim()) }
            .filter { it.text.isNotBlank() }
        val totalChars = safeChunks.sumOf { it.text.length }
        if (safeChunks.isEmpty()) {
            return SummaryPlan(emptyList(), truncated = false, totalChars = 0, includedChars = 0)
        }

        val batches = mutableListOf<ChunkBatch>()
        var current = mutableListOf<ContentChunkDto>()
        var currentChars = 0
        var includedChars = 0
        var truncated = false

        fun flush() {
            if (current.isNotEmpty()) {
                batches.add(ChunkBatch(current.toList()))
                includedChars += currentChars
                current = mutableListOf()
                currentChars = 0
            }
        }

        outer@ for (chunk in safeChunks) {
            var remaining = chunk.text
            var part = 0
            while (remaining.isNotEmpty()) {
                val piece = if (remaining.length > maxCharsPerBatch) {
                    remaining.substring(0, maxCharsPerBatch)
                } else {
                    remaining
                }
                remaining = remaining.removePrefix(piece)
                val dto = ContentChunkDto(
                    chunkId = if (part == 0) chunk.chunkId else "${chunk.chunkId}#$part",
                    page = chunk.page,
                    text = piece,
                )
                if (currentChars + piece.length > maxCharsPerBatch && current.isNotEmpty()) flush()
                if (batches.size >= maxBatches) {
                    truncated = true
                    break@outer
                }
                current.add(dto)
                currentChars += piece.length
                part++
            }
        }
        flush()
        return SummaryPlan(
            batches = batches,
            truncated = truncated || includedChars < totalChars,
            totalChars = totalChars,
            includedChars = includedChars,
        )
    }
}
