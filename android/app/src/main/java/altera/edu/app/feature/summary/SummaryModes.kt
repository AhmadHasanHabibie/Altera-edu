package altera.edu.app.feature.summary

val summaryModeLabels: Map<String, String> = linkedMapOf(
    "quick" to "Ringkas cepat",
    "detailed" to "Ringkasan detail",
    "key_points" to "Poin kunci",
    "definitions" to "Definisi",
    "formulas" to "Rumus",
    "conclusions" to "Kesimpulan",
    "difficult_concepts" to "Konsep sulit",
)

fun summaryModeLabel(mode: String): String = summaryModeLabels[mode] ?: mode
