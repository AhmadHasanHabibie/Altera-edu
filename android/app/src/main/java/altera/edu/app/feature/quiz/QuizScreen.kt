package altera.edu.app.feature.quiz

import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.designsystem.AlteraIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.GlassCard

private val typeLabels = mapOf(
    "multiple_choice" to "Pilihan ganda",
    "true_false" to "Benar / Salah",
    "short_answer" to "Jawaban singkat",
    "essay" to "Uraian",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(onBack: () -> Unit, vm: QuizViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Latihan Soal") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                state.loading -> {
                    InlineLoading("Memuat...")
                    return@Column
                }
                state.error != null && state.questions.isEmpty() -> {
                    Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onBack) { Text("Kembali") }
                    return@Column
                }
            }

            if (state.finished) {
                val total = state.total
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Latihan selesai", style = MaterialTheme.typography.headlineSmall)
                        Text("Skor kamu: ${state.score} / $total", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (total > 0 && state.score == total) "Semua benar." else "Ulangi untuk memperkuat pemahaman.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::restart) { Text("Ulangi") }
                    OutlinedButton(onClick = onBack) { Text("Selesai") }
                }
                return@Column
            }

            val question = state.current ?: return@Column
            Text(
                "Soal ${state.index + 1} / ${state.total}  |  Skor ${state.score}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(typeLabels[question.type] ?: question.type, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(question.questionText, style = MaterialTheme.typography.bodyLarge)
                }
            }

            val options = state.options.getOrNull(state.index).orEmpty()
            if (!state.selfGraded) {
                options.forEachIndexed { index, option ->
                    val isSelected = state.selectedIndex == index
                    val isCorrectOption = state.revealed && state.correctIndex == index
                    val isWrongSelection = state.revealed && isSelected && state.correctIndex != index
                    val label = buildString {
                        if (isCorrectOption) append("[jawaban benar] ")
                        if (isWrongSelection) append("[pilihanmu salah] ")
                        append(option)
                    }
                    if (isSelected && !state.revealed) {
                        Button(onClick = { vm.selectOption(index) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                    } else {
                        OutlinedButton(
                            onClick = { vm.selectOption(index) },
                            enabled = !state.revealed,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label) }
                    }
                }
            } else {
                OutlinedTextField(
                    value = state.selfText,
                    onValueChange = vm::updateSelfText,
                    label = { Text("Jawabanmu (opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.revealed,
                    minLines = 3,
                    shape = MaterialTheme.shapes.medium,
                )
            }

            if (state.revealed) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Jawaban acuan", style = MaterialTheme.typography.labelLarge)
                        Text(question.answer, style = MaterialTheme.typography.bodyLarge)
                        if (question.explanation.isNotBlank()) {
                            Text("Penjelasan", style = MaterialTheme.typography.labelLarge)
                            Text(question.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val pages = vm.sourcePages(question)
                        if (pages.isNotEmpty()) {
                            Text("Sumber: halaman ${pages.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (state.graded) {
                    Text(
                        if (state.correct == true) "Benar." else "Belum tepat.",
                        color = if (state.correct == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = vm::next) {
                        Text(if (state.index + 1 >= state.total) "Lihat hasil" else "Lanjut")
                    }
                } else {
                    Text("Bandingkan jawabanmu, lalu nilai sendiri:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.gradeSelf(true) }) { Text("Benar") }
                        OutlinedButton(onClick = { vm.gradeSelf(false) }) { Text("Salah") }
                    }
                }
            } else if (state.selfGraded) {
                Button(onClick = vm::check) { Text("Lihat jawaban") }
            } else {
                Button(onClick = vm::check, enabled = state.selectedIndex != null) { Text("Periksa") }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
