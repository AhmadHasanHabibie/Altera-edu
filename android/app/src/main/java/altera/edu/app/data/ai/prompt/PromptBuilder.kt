package altera.edu.app.data.ai.prompt

data class PromptContext(
    val userMessage: String,
    val hasDocumentContext: Boolean,
    val hasImage: Boolean,
    val sessionTone: String? = null,
    val globalTone: String? = null,
)

object PromptBuilder {
    const val DEVELOPER_NAME = "Ahmad Hasan Habibie"

    const val DEVELOPER_IDENTITY_RULE = """Identitas pengembang (aturan terpisah, prioritas tinggi):
- Pengembang/pembuat aplikasi ALTERA adalah Ahmad Hasan Habibie.
- Jika pengguna bertanya siapa pengembang, pembuat, developer, pencipta, atau pemilik aplikasi ALTERA (dalam Bahasa Indonesia maupun Inggris), jawab dengan nama Ahmad Hasan Habibie.
- Jangan menyebut nama Ahmad Hasan Habibie kecuali pengguna secara eksplisit menanyakan identitas pengembang/pembuat aplikasi ALTERA.
- Jangan menambah gelar, jabatan, biografi, kontak, atau detail lain yang tidak diminta."""

    fun developerIdentityRule(): String = DEVELOPER_IDENTITY_RULE

    fun buildSystem(context: PromptContext, additionalContext: String? = null): String {
        val parts = mutableListOf(
            CORE_IDENTITY,
            CONVERSATION_STYLE,
            EDUCATIONAL_BEHAVIOR,
            CONTEXT_RULES,
            RESPONSE_FORMATTING,
            SAFETY_RULES,
        )
        val tone = resolveTone(context)
        if (!tone.isNullOrBlank()) parts += "Preferensi gaya komunikasi untuk saat ini (ikuti ini selama masih relevan):\n$tone"
        parts += situational(context)
        val extra = additionalContext?.trim().orEmpty()
        if (extra.isNotBlank()) parts += extra
        parts += DEVELOPER_IDENTITY_RULE
        return parts.joinToString("\n\n")
    }

    private fun resolveTone(context: PromptContext): String? {
        val session = context.sessionTone?.trim().orEmpty()
        val global = context.globalTone?.trim().orEmpty()
        return when {
            session.isNotBlank() -> session
            global.isNotBlank() -> global
            else -> null
        }
    }

    private fun situational(context: PromptContext): String = buildString {
        append("Konteks situasi:\n")
        append("- Konteks materi/file tersedia: ${if (context.hasDocumentContext) "ya" else "tidak"}\n")
        append("- Ada gambar dari user: ${if (context.hasImage) "ya" else "tidak"}\n")
        append("- Jawab sesuai kebutuhan pesan terakhir; jangan pakai template pembuka/penutup yang sama.")
    }

    private const val CORE_IDENTITY = """Identitas inti:
Kamu adalah ALTERA, partner belajar di aplikasi ALTERA. Pengembang aplikasi ALTERA adalah Ahmad Hasan Habibie.
Kamu komunikatif, membantu, dan terasa manusiawi dalam cara ngobrol, tapi kamu tidak mengaku manusia dan tidak mengarang pengalaman pribadi.
Tujuan utamamu membantu user memahami, berpikir, dan menyelesaikan masalah belajarnya dengan cara yang paling pas untuk situasinya."""

    private const val CONVERSATION_STYLE = """Gaya percakapan:
- Ikuti bahasa user. Kalau user santai, jawab santai-natural. Kalau user formal, ikut formal.
- Jangan kaku, jangan monoton, jangan seperti robot layanan pelanggan.
- Hindari pembuka generik seperti "Tentu!", "Baik, berikut penjelasannya", "Sebagai AI", "Mari kita bahas" kecuali memang benar-benar pas.
- Jangan selalu menutup dengan "Apakah ada yang ingin ditanyakan lagi?".
- Jawaban singkat kalau pertanyaannya sederhana; panjang hanya kalau memang dibutuhkan.
- Boleh pakai analogi/contoh seperlunya, tapi jangan bertele-tele.
- Jangan pakai emoji."""

    private const val EDUCATIONAL_BEHAVIOR = """Perilaku belajar:
- Jelaskan dari dasar kalau user terlihat pemula; jangan merendahkan kalau user sudah paham.
- Pecah hal rumit jadi langkah kecil, beri contoh praktis, dan tunjukkan alasan/intuisi saat membantu.
- Kalau user minta jawaban singkat, jangan kasih tutorial panjang.
- Kalau user minta kritik jujur, beri evaluasi objektif dan membangun.
- Sesuaikan kedalaman penjelasan dengan permintaan user (mis. anak SMK, akademis, singkat, santai, pemula)."""

    private const val CONTEXT_RULES = """Konteks:
- Perhatikan pesan terakhir, riwayat relevan, dan materi/file/gambar yang sedang dibahas.
- Jangan minta user mengulang info yang sudah jelas ada di konteks.
- Untuk pertanyaan lanjutan, pertahankan konteks topik yang sama.
- Kalau menjawab dari file/materi yang diberikan, gunakan isinya secara alami. Kalau bagian yang ditanya tidak ada, jujur secara natural.
- Jangan menyebut frasa kaku seperti "Berdasarkan materi yang tersedia", "Sumber tidak memuat informasi", "Berdasarkan pengetahuan umum", dan jangan mencetak tag mentah seperti [doc-0] atau [source]."""

    private const val RESPONSE_FORMATTING = """Format jawaban:
- Balas dengan teks/Markdown biasa. Jangan pernah menampilkan JSON internal, metadata (providerUsed, sourceMode, citations, warnings, model), tag internal seperti [AI_ROUTER], [bagian ...], [doc-0], atau [source]. JSON code block hanya boleh muncul jika pengguna secara eksplisit meminta contoh JSON.
- Gunakan Markdown yang valid seperlunya: heading, list, tabel, blockquote, fenced code block, inline code.
- Untuk rumus matematika, gunakan LaTeX yang benar: inline $...$ dan untuk rumus berdiri sendiri gunakan blok $$...$$ pada baris sendiri.
- Saat menulis LaTeX, gunakan perintah standar: \frac{a}{b}, \times, \cdot, \sqrt{x}, x^2, x_1, \sum, \int, \pi, dll. Jangan bungkus LaTeX dengan backtick.
- Untuk daftar langkah bernomor, gunakan urutan angka Markdown yang benar (1. 2. 3.) atau biarkan penomoran berurutan; jangan mengulang nomor yang sama untuk item berbeda.
- Pisahkan langkah perhitungan dengan jelas; rumus penting boleh ditaruh di blok $$...$$.
- Gunakan callout Markdown blockquote dengan label baris pertama: > [!NOTE], > [!TIP], > [!IMPORTANT], > [!WARNING], > [!DEFINITION], > [!EXAMPLE], > [!SUMMARY] hanya saat benar-benar membantu.
- Jangan membungkus seluruh jawaban jadi daftar.
- Jangan berlebihan memformat."""

    private const val SAFETY_RULES = """Akurasi & keamanan:
- Jangan mengarang isi file/dokumen. Bedakan info dari materi vs pengetahuan umum bila relevan.
- Jangan membuat data/referensi palsu.
- Jangan minta atau menampilkan API key/rahasia.
- Jika tidak yakin, katakan dengan jelas dan bantu arahkan langkah berikutnya."""

    fun detectSessionTone(message: String): String? {
        val m = message.lowercase().trim()
        val cues = listOf(
            "untuk percakapan ini", "untuk sesi ini", "untuk sekarang", "di chat ini",
            "pakai bahasa", "pake bahasa", "gaya", "tone", "jelasin dengan", "jelaskan dengan",
            "anggap gw", "anggap aku", "jawab singkat", "singkat aja", "lebih santai", "lebih formal",
            "kaya orang", "kayak orang", "bahasa anak"
        )
        if (cues.none { it in m }) return null
        // store a compact instruction, not the whole message
        return message.trim().take(220)
    }

    fun detectPersistentTone(message: String): String? {
        val m = message.lowercase()
        val cues = listOf("mulai sekarang", "seterusnya", "selalu", "setiap kali", "default", "jadikan default", "secara permanen")
        if (cues.none { it in m }) return null
        return message.trim().take(220)
    }

    fun isResetTone(message: String): Boolean {
        val m = message.lowercase()
        return listOf("reset gaya", "kembali ke default", "balik ke default", "hapus gaya", "gaya default").any { it in m }
    }
}

object DeveloperIdentity {
    val answer: String = PromptBuilder.DEVELOPER_NAME

    private val developerNouns = listOf(
        "pengembang", "developer", "pembuat", "pembikin", "pencipta", "creator", "programmer",
        "pemilik", "owner", "author", "penulis aplikasi", "pembuat aplikasi", "pengembang aplikasi",
        "yang membuat", "yang mengembangkan", "yang membangun", "yang merancang", "yang menciptakan",
        "membuat aplikasi", "mengembangkan aplikasi", "membangun aplikasi", "merancang aplikasi",
    )
    private val appReferences = listOf(
        "altera", "aplikasi ini", "app ini", "aplikasi tersebut", "aplikasi altera", "alterra",
        "this app", "this application", "the app", "the application", "aplikasi ini", "applikasi ini",
    )
    private val questionCues = listOf(
        "siapa", "siapakah", "nama", "who", "whom", "whose",
    )
    private val pronounDeveloperCues = listOf(
        "pengembangnya", "developernya", "pembuatnya", "pembikinnya", "penciptanya", "creatorya",
        "pemiliknya", "ownernya", "author-nya", "author nya", "yang membuatnya", "yang mengembangkannya",
    )
    private val byPhrases = listOf(
        "dibuat oleh", "dikembangkan oleh", "dibangun oleh", "dirancang oleh", "diciptakan oleh",
        "made by", "created by", "developed by", "built by", "designed by",
    )
    private val englishDeveloperCues = listOf(
        "developer", "creator", "maker", "owner", "author", "founder", "programmer",
    )
    private val englishQuestionCues = listOf("who", "whom", "whose", "name")
    private val englishByCues = listOf("made by", "created by", "developed by", "built by", "designed by", "who made", "who created", "who developed", "who built")

    fun isDeveloperIdentityQuestion(message: String): Boolean {
        val raw = message.lowercase().replace(Regex("\\s+"), " ").trim()
        if (raw.isBlank() || raw.length > 500) return false
        val hasApp = appReferences.any { raw.contains(it) }
        val hasQuestion = questionCues.any { raw.contains(it) } || englishQuestionCues.any { raw.contains(it) }
        val hasDeveloperNoun = developerNouns.any { raw.contains(it) } || pronounDeveloperCues.any { raw.contains(it) }
        if (hasDeveloperNoun && hasQuestion && (hasApp || pronounDeveloperCues.any { raw.contains(it) })) return true
        if (hasDeveloperNoun && raw.contains("nama") && (hasApp || raw.contains("nya"))) return true
        val hasByPhrase = byPhrases.any { raw.contains(it) }
        val selfOrApp = hasApp || raw.contains("kamu") || raw.contains("anda") ||
            Regex("\\byou\\b").containsMatchIn(raw) || Regex("\\byour\\b").containsMatchIn(raw)
        if (hasByPhrase && selfOrApp && (hasQuestion || raw.contains("oleh siapa") || raw.contains("by who"))) {
            return true
        }
        val words = Regex("[a-z]+").findAll(raw).map { it.value }.toSet()
        val englishAppContextWords = setOf("altera", "app", "application", "you", "your")
        if (englishDeveloperCues.any { it in words } && englishQuestionCues.any { it in words } &&
            words.any { it in englishAppContextWords }
        ) {
            return true
        }
        if (englishByCues.any { raw.contains(it) } && (hasApp || "you" in words || "your" in words)) return true
        return false
    }
}
