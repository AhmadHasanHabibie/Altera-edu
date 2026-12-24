package altera.edu.app.data.study

object QuizAnswerChecker {
    private val optionLabel = Regex("(?i)^\\s*[a-h]\\s*(?:[.)\\]:-]\\s+|\\s+)")

    fun isSelfGraded(type: String): Boolean = type == "short_answer" || type == "essay"

    fun optionsFor(type: String, options: List<String>): List<String> =
        if (type == "true_false" && options.isEmpty()) listOf("Benar", "Salah") else options

    /**
     * Mengembalikan null bila soal perlu dinilai sendiri (jawaban singkat/esai).
     */
    fun autoCheck(type: String, answer: String, options: List<String>, selectedIndex: Int?): Boolean? =
        when (type) {
            "multiple_choice" -> {
                val index = selectedIndex ?: return false
                val correctIndex = correctOptionIndex(answer, options)
                correctIndex != null && correctIndex == index
            }
            "true_false" -> {
                val index = selectedIndex ?: return false
                val normalized = normalize(answer)
                val expected = when (normalized) {
                    "benar", "true" -> 0
                    "salah", "false" -> 1
                    else -> return false
                }
                expected == index
            }
            else -> null
        }

    fun correctOptionIndex(answer: String, options: List<String>): Int? {
        val trimmed = answer.trim()
        if (trimmed.length == 1) {
            val c = trimmed[0].uppercaseChar()
            if (c in 'A'..'H') {
                val index = c - 'A'
                if (index < options.size) return index
            }
        }
        val normalized = normalize(trimmed)
        if (normalized.isEmpty()) return null
        options.forEachIndexed { index, option ->
            if (normalize(option) == normalized) return index
        }
        options.forEachIndexed { index, option ->
            if (normalize(stripLabel(option)) == normalized || normalize(stripLabel(trimmed)) == normalize(option)) {
                return index
            }
        }
        return null
    }

    fun normalize(value: String): String =
        stripLabel(value.lowercase().trim()).replace(Regex("\\s+"), " ").trim()

    private fun stripLabel(value: String): String = optionLabel.replace(value.trim(), "")
}

