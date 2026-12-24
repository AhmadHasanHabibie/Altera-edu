package altera.edu.app.feature.notes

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.database.entity.FlashcardDeckEntity
import altera.edu.app.core.database.entity.QuestionSetEntity
import altera.edu.app.core.database.entity.SummaryEntity
import altera.edu.app.feature.summary.summaryModeLabel
import altera.edu.app.feature.summary.summaryModeLabels
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    onBack: () -> Unit,
    onEditManual: (String) -> Unit,
    onOpenSummary: (String) -> Unit,
    onOpenQuiz: (String) -> Unit,
    onOpenFlashcards: (String) -> Unit,
    onOpenTutor: (String) -> Unit,
    vm: DocumentDetailViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()
    val generatedSummaryId by vm.generatedSummaryId.collectAsState()
    val generatedQuizId by vm.generatedQuizId.collectAsState()
    val generatedDeckId by vm.generatedDeckId.collectAsState()
    val doc = state.document
    var mode by rememberSaveable { mutableStateOf("quick") }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var showQuizDialog by remember { mutableStateOf(false) }
    var showFlashDialog by remember { mutableStateOf(false) }

    LaunchedEffect(generatedSummaryId) { generatedSummaryId?.let { vm.consumeGeneratedSummary(); onOpenSummary(it) } }
    LaunchedEffect(generatedQuizId) { generatedQuizId?.let { vm.consumeGeneratedQuiz(); onOpenQuiz(it) } }
    LaunchedEffect(generatedDeckId) { generatedDeckId?.let { vm.consumeGeneratedDeck(); onOpenFlashcards(it) } }

    if (showQuizDialog) {
        QuizGenerateDialog(
            onDismiss = { showQuizDialog = false },
            onGenerate = { types, count, difficulty ->
                showQuizDialog = false
                vm.generateQuiz(types, count, difficulty)
            },
        )
    }
    if (showFlashDialog) {
        FlashcardGenerateDialog(
            onDismiss = { showFlashDialog = false },
            onGenerate = { count ->
                showFlashDialog = false
                vm.generateFlashcards(count)
            },
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(doc?.title ?: "Detail Dokumen") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (doc == null) {
                Text("Memuat...")
                return@Column
            }
            Text("Tipe: ${doc.sourceType}  Status: ${doc.status}", style = MaterialTheme.typography.labelLarge)
            if (doc.pageCount != null) Text("Halaman: ${doc.pageCount}", style = MaterialTheme.typography.labelMedium)
            if (doc.errorMessage != null) {
                Text("Error: ${doc.errorMessage}", color = MaterialTheme.colorScheme.error)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (doc.sourceType == "MANUAL") {
                    Button(onClick = { onEditManual(doc.id) }) { Text("Edit catatan") }
                }
                if (doc.status == "FAILED" || doc.status == "READY") {
                    OutlinedButton(onClick = vm::retry, enabled = !state.isBusy && doc.internalPath != null) { Text("Proses ulang ekstraksi") }
                }
            }
            if (state.isBusy) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { InlineLoading("Memuat..."); Text("Memproses...") }
            }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }

            val canGenerate = state.online && !state.isBusy && doc.status == "READY"
            SummaryCard(
                summaries = state.summaries, online = state.online, canGenerate = canGenerate, mode = mode,
                modeMenuOpen = modeMenuOpen, onModeMenuOpenChange = { modeMenuOpen = it },
                onModeChange = { mode = it }, onGenerate = { vm.generateSummary(mode) },
                onOpenSummary = onOpenSummary, onDeleteSummary = vm::deleteSummary,
            )

            StudyToolsCard(
                online = state.online, canGenerate = canGenerate,
                quizSets = state.quizSets, decks = state.decks,
                onGenerateQuiz = { showQuizDialog = true },
                onGenerateFlashcards = { showFlashDialog = true },
                onOpenQuiz = onOpenQuiz, onDeleteQuiz = vm::deleteQuizSet,
                onOpenDeck = onOpenFlashcards, onDeleteDeck = vm::deleteDeck,
                onOpenTutor = { onOpenTutor(doc.id) },
            )

            Spacer(Modifier.height(8.dp))
            Text("Hasil ekstraksi / isi", style = MaterialTheme.typography.titleMedium)
            Text(doc.contentText?.ifBlank { "(Kosong)" } ?: "(Belum ada konten teks)", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SummaryCard(
    summaries: List<SummaryEntity>, online: Boolean, canGenerate: Boolean, mode: String,
    modeMenuOpen: Boolean, onModeMenuOpenChange: (Boolean) -> Unit, onModeChange: (String) -> Unit,
    onGenerate: () -> Unit, onOpenSummary: (String) -> Unit, onDeleteSummary: (String) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ringkasan AI", style = MaterialTheme.typography.titleMedium)
            if (!online) Text("Offline. Ringkasan AI butuh internet; ringkasan tersimpan tetap bisa dibaca.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { onModeMenuOpenChange(true) }, enabled = canGenerate) {
                        Text(summaryModeLabel(mode), modifier = Modifier.weight(1f))
                        Icon(AlteraIcons.Brand, contentDescription = "Pilih mode")
                    }
                    DropdownMenu(expanded = modeMenuOpen, onDismissRequest = { onModeMenuOpenChange(false) }) {
                        summaryModeLabels.forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { onModeChange(value); onModeMenuOpenChange(false) })
                        }
                    }
                }
                Button(onClick = onGenerate, enabled = canGenerate) { Text("Buat") }
            }
            Text("AI akan meringkas materi dokumen ini. Butuh beberapa detik dan memakai kuota AI harian.", style = MaterialTheme.typography.bodySmall)
            if (summaries.isEmpty()) Text("Belum ada ringkasan tersimpan.", style = MaterialTheme.typography.bodySmall)
            else summaries.forEach { summary ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(summaryModeLabel(summary.mode), style = MaterialTheme.typography.bodyLarge)
                        Text("${formatTime(summary.createdAt)} · ${summary.providerUsed ?: "AI"}${summary.model?.let { " ($it)" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onOpenSummary(summary.id) }) { Text("Buka") }
                    IconButton(onClick = { onDeleteSummary(summary.id) }) { Icon(AlteraIcons.Brand, contentDescription = "Hapus ringkasan") }
                }
            }
        }
    }
}

@Composable
private fun StudyToolsCard(
    online: Boolean, canGenerate: Boolean,
    quizSets: List<QuestionSetEntity>, decks: List<FlashcardDeckEntity>,
    onGenerateQuiz: () -> Unit, onGenerateFlashcards: () -> Unit,
    onOpenQuiz: (String) -> Unit, onDeleteQuiz: (String) -> Unit,
    onOpenDeck: (String) -> Unit, onDeleteDeck: (String) -> Unit,
    onOpenTutor: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Belajar AI", style = MaterialTheme.typography.titleMedium)
            if (!online) Text("Offline. Membuat soal, flashcard, dan tutor AI butuh internet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onGenerateQuiz, enabled = canGenerate, modifier = Modifier.weight(1f)) { Text("Buat soal") }
                Button(onClick = onGenerateFlashcards, enabled = canGenerate, modifier = Modifier.weight(1f)) { Text("Buat kartu") }
            }
            OutlinedButton(onClick = onOpenTutor, enabled = true, modifier = Modifier.fillMaxWidth()) { Text("Tanya tutor AI") }

            Text("Set soal", style = MaterialTheme.typography.labelLarge)
            if (quizSets.isEmpty()) Text("Belum ada set soal.", style = MaterialTheme.typography.bodySmall)
            quizSets.forEach { set ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Latihan ${difficultyLabel(set.difficulty)}", style = MaterialTheme.typography.bodyMedium)
                        Text(formatTime(set.createdAt), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onOpenQuiz(set.id) }) { Text("Kerjakan") }
                    IconButton(onClick = { onDeleteQuiz(set.id) }) { Icon(AlteraIcons.Brand, contentDescription = "Hapus set soal") }
                }
            }

            Text("Flashcard", style = MaterialTheme.typography.labelLarge)
            if (decks.isEmpty()) Text("Belum ada deck.", style = MaterialTheme.typography.bodySmall)
            decks.forEach { deck ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(deck.title.ifBlank { "Deck flashcard" }, style = MaterialTheme.typography.bodyMedium)
                        Text(formatTime(deck.createdAt), style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onOpenDeck(deck.id) }) { Text("Review") }
                    IconButton(onClick = { onDeleteDeck(deck.id) }) { Icon(AlteraIcons.Brand, contentDescription = "Hapus deck") }
                }
            }
        }
    }
}

@Composable
private fun QuizGenerateDialog(onDismiss: () -> Unit, onGenerate: (List<String>, Int, String) -> Unit) {
    var count by rememberSaveable { mutableStateOf(10) }
    var difficulty by rememberSaveable { mutableStateOf("medium") }
    var mc by rememberSaveable { mutableStateOf(true) }
    var tf by rememberSaveable { mutableStateOf(true) }
    var sa by rememberSaveable { mutableStateOf(false) }
    var essay by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat latihan soal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jumlah soal", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15).forEach { n ->
                        if (count == n) Button(onClick = { count = n }) { Text("$n") }
                        else OutlinedButton(onClick = { count = n }) { Text("$n") }
                    }
                }
                Text("Kesulitan", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("easy" to "Mudah", "medium" to "Sedang", "hard" to "Sulit").forEach { (v, label) ->
                        if (difficulty == v) Button(onClick = { difficulty = v }) { Text(label) }
                        else OutlinedButton(onClick = { difficulty = v }) { Text(label) }
                    }
                }
                Text("Tipe soal", style = MaterialTheme.typography.labelLarge)
                TypeCheck("Pilihan ganda", mc) { mc = it }
                TypeCheck("Benar/Salah", tf) { tf = it }
                TypeCheck("Jawaban singkat", sa) { sa = it }
                TypeCheck("Uraian", essay) { essay = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val types = buildList {
                    if (mc) add("multiple_choice")
                    if (tf) add("true_false")
                    if (sa) add("short_answer")
                    if (essay) add("essay")
                }.ifEmpty { listOf("multiple_choice") }
                onGenerate(types, count, difficulty)
            }) { Text("Buat") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun TypeCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FlashcardGenerateDialog(onDismiss: () -> Unit, onGenerate: (Int) -> Unit) {
    var count by rememberSaveable { mutableStateOf(10) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat flashcard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jumlah kartu", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 20, 30).forEach { n ->
                        if (count == n) Button(onClick = { count = n }) { Text("$n") }
                        else OutlinedButton(onClick = { count = n }) { Text("$n") }
                    }
                }
                Text("Kartu akan dibuat dari materi dokumen ini.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { Button(onClick = { onGenerate(count) }) { Text("Buat") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(millis))

private fun difficultyLabel(value: String): String = when (value) {
    "easy" -> "mudah"
    "hard" -> "sulit"
    else -> "sedang"
}
