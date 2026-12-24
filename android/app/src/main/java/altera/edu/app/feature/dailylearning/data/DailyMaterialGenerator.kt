package altera.edu.app.feature.dailylearning.data

import altera.edu.app.data.repository.AiGatewayRepository
import altera.edu.app.data.repository.AiResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyMaterialGenerator @Inject constructor(
    private val ai: AiGatewayRepository
) {
    suspend fun generateForSubtest(subtestId: DailySubtestId, dateIso: String, usedTopics: List<String>): Result<DailyGeneratedMaterial> {
        val promptHint = when (subtestId) {
            DailySubtestId.PU -> "Fokus Penalaran Umum: deduktif/induktif, argumen, asumsi, konsistensi pernyataan."
            DailySubtestId.PPU -> "Fokus Pengetahuan dan Pemahaman Umum: makna kata/konteks, hubungan antarkonsep, interpretasi informasi."
            DailySubtestId.PBM -> "Fokus Pemahaman Bacaan dan Menulis: gagasan utama, struktur paragraf, kohesi/koherensi, kalimat efektif."
            DailySubtestId.PK -> "Fokus Pengetahuan Kuantitatif: bilangan, aljabar dasar, rasio/persen, geometri/statistika dasar (konsep, bukan latihan soal)."
            DailySubtestId.LBI -> "Fokus Literasi Bahasa Indonesia: pemahaman teks, inferensi, simpulan, tujuan penulis (pakai contoh teks orisinal singkat)."
            DailySubtestId.LBE -> "Fokus Literasi Bahasa Inggris: reading comprehension, main idea, inference, vocabulary in context (contoh bahasa Inggris singkat, jelaskan dalam Bahasa Indonesia)."
            DailySubtestId.PM -> "Fokus Penalaran Matematika: pemodelan matematika kontekstual, interpretasi data, menerjemahkan soal cerita ke model (berbeda dari PK)."
        }
        val avoid = if (usedTopics.isEmpty()) "Tidak ada." else usedTopics.takeLast(30).joinToString("; ")
        val prompt = """
Buat 1 materi inti UTBK harian untuk subtes ${subtestId.code} - ${subtestId.title}.
Tanggal: $dateIso (Asia/Jakarta). $promptHint

Topik yang SUDAH PERNAH dipakai (hindari duplikasi/kemiripan kuat): $avoid
Pilih topik baru yang relevan UTBK dan variatif.

Tulis dalam Bahasa Indonesia yang jelas (untuk LBE boleh contoh singkat berbahasa Inggris lalu jelaskan dalam Bahasa Indonesia).
Struktur WAJIB (Markdown):
# Judul Materi
## Pengantar
## Konsep Dasar
## Pembahasan Mendalam
## Prinsip/Rumus/Kaidah Penting (jika relevan; jika tidak relevan boleh singkat tapi tetap ada subjudul)
## Contoh Penerapan
## Strategi Memahami Materi UTBK
## Kesalahan Umum dan Miskonsepsi
## Rangkuman
## Istilah Penting (jika ada; jika tidak ada tulis "Tidak ada istilah teknis khusus pada materi ini.")

Persyaratan:
- Materi mendalam (bukan rangkuman pendek), minimal ~900 kata isi (sesuaikan kompleksitas).
- Jangan membuat latihan soal/kuis/skor.
- Berikan ringkasan 3-6 kalimat di akhir sebagai blok: [RINGKASAN] ... [/RINGKASAN]
- Berikan 3-5 tujuan pembelajaran di akhir sebagai blok: [TUJUAN]\n- ...\n[/TUJUAN]
- Berikan topik utama sebagai blok: [TOPIK] ... [/TOPIK]
- Berikan estimasi waktu baca menit sebagai blok: [MENIT] angka [/MENIT]

Balas HANYA konten materi (Markdown) beserta blok-blok tersebut, tanpa code fence luar.
        """.trimIndent()

        return when (val res = ai.generateLearningMaterialDraft(prompt, subtestId.code, dateIso)) {
            is AiResult.Success -> parseDraft(res.data, null)
            is AiResult.Failure -> Result.failure(IllegalStateException("${res.code}: ${res.message}"))
        }
    }

    private fun parseDraft(raw: String, modelUsed: String?): Result<DailyGeneratedMaterial> {
        val text = raw.trim().removePrefix("```markdown").removePrefix("```md").removePrefix("```").removeSuffix("```").trim()
        fun extract(tag: String): String? {
            val re = Regex("\\[$tag\\]([\\s\\S]*?)\\[/$tag\\]", RegexOption.IGNORE_CASE)
            return re.find(text)?.groupValues?.getOrNull(1)?.trim()
        }
        val topic = extract("TOPIK") ?: "Topik Harian"
        val menit = extract("MENIT")?.filter { it.isDigit() }?.toIntOrNull() ?: 15
        val tujuanRaw = extract("TUJUAN") ?: ""
        val ringkasan = extract("RINGKASAN") ?: ""
        val objectives = tujuanRaw.lines().map { it.trim().removePrefix("-").trim() }.filter { it.isNotBlank() }.take(5)
        if (objectives.isEmpty()) return Result.failure(IllegalStateException("AI tidak mengembalikan tujuan pembelajaran yang valid."))
        var content = text
            .replace(Regex("\\[TOPIK\\][\\s\\S]*?\\[/TOPIK\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[MENIT\\][\\s\\S]*?\\[/MENIT\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[TUJUAN\\][\\s\\S]*?\\[/TUJUAN\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[RINGKASAN\\][\\s\\S]*?\\[/RINGKASAN\\]", RegexOption.IGNORE_CASE), "")
            .trim()
        if (!content.startsWith("#")) {
            content = "# $topic\n\n$content"
        }
        if (content.length < 400) return Result.failure(IllegalStateException("Konten terlalu pendek/tidak valid."))
        val summary = ringkasan.ifBlank { "Ringkasan materi $topic." }
        return Result.success(
            DailyGeneratedMaterial(
                title = extractTitle(content) ?: topic,
                topic = topic,
                learningObjectives = objectives,
                estimatedReadingMinutes = menit.coerceIn(5, 60),
                contentMarkdown = content,
                summary = summary,
                modelUsed = modelUsed
            )
        )
    }

    private fun extractTitle(md: String): String? {
        val firstLine = md.lineSequence().firstOrNull { it.trim().startsWith("#") } ?: return null
        return firstLine.trim().trimStart('#').trim().ifBlank { null }
    }
}
