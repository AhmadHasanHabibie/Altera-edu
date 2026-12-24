package altera.edu.app.feature.flashcards

import altera.edu.app.core.designsystem.AlteraIcons
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.R
import altera.edu.app.core.designsystem.GlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudyScreen(
    onOpenQuiz: (String) -> Unit,
    onOpenDeck: (String) -> Unit,
    onOpenTutor: (String) -> Unit,
    vm: StudyViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Study", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Latihan soal, flashcard, dan sesi tutor AI. Buat materi belajar dari Detail Dokumen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionCard("Set Soal", state.quizSets.isEmpty(), "Belum ada set soal. Buka dokumen lalu pilih \"Buat soal\".") {
            state.quizSets.forEach { set ->
                StudyRow(
                    title = "Latihan ${difficultyLabel(set.difficulty)}",
                    subtitle = formatStudyTime(set.createdAt),
                    onOpen = { onOpenQuiz(set.id) },
                    onDelete = { vm.deleteQuiz(set.id) },
                )
            }
        }

        SectionCard("Flashcard", state.decks.isEmpty(), "Belum ada deck. Buka dokumen lalu pilih \"Buat flashcard\".") {
            state.decks.forEach { deck ->
                StudyRow(
                    title = deck.title.ifBlank { "Deck flashcard" },
                    subtitle = formatStudyTime(deck.createdAt),
                    onOpen = { onOpenDeck(deck.id) },
                    onDelete = { vm.deleteDeck(deck.id) },
                )
            }
        }

        SectionCard("Tutor AI", state.sessions.isEmpty(), "Belum ada sesi tutor. Buka dokumen lalu pilih \"Tanya tutor\".", logoRes = R.drawable.altera_logo_tutor_ai) {
            state.sessions.forEach { session ->
                StudyRow(
                    title = session.title,
                    subtitle = formatStudyTime(session.updatedAt),
                    onOpen = { onOpenTutor(session.id) },
                    onDelete = { vm.deleteSession(session.id) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    empty: Boolean,
    emptyText: String,
    logoRes: Int? = null,
    content: @Composable () -> Unit,
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (logoRes != null) {
                    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = logoRes),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            if (empty) Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) else content()
        }
    }
}

@Composable
private fun StudyRow(
    title: String,
    subtitle: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onOpen) { Text("Buka") }
        IconButton(onClick = onDelete) { Icon(AlteraIcons.Brand, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

private fun difficultyLabel(value: String): String = when (value) {
    "easy" -> "mudah"
    "hard" -> "sulit"
    else -> "sedang"
}

private fun formatStudyTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(millis))
