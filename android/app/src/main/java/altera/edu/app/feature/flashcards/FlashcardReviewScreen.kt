package altera.edu.app.feature.flashcards

import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.designsystem.AlteraIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import altera.edu.app.data.study.SrsGrade

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardReviewScreen(onBack: () -> Unit, vm: FlashcardViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(state.deck?.deck?.title ?: "Flashcard") },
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
            if (state.loading) {
                InlineLoading("Memuat...")
                return@Column
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onBack) { Text("Kembali") }
                return@Column
            }

            val info = state.deck ?: return@Column
            info.deck.warnings?.split("\n")?.filter { it.isNotBlank() }?.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (!state.started) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(info.deck.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${info.deck.providerUsed ?: "AI"}${info.deck.model?.let { " - $it" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("Total ${info.total} kartu  |  ${info.due} jatuh tempo", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Button(onClick = { vm.start(false) }, enabled = info.due > 0) {
                    Text("Mulai review (${info.due})")
                }
                if (info.due == 0) {
                    Text("Tidak ada kartu yang jatuh tempo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { vm.start(true) }) { Text("Ulangi semua kartu") }
                }
                return@Column
            }

            if (state.finished) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Review selesai", style = MaterialTheme.typography.headlineSmall)
                        Text("Kartu direview: ${state.reviewed}", style = MaterialTheme.typography.bodyLarge)
                        Text("Lupa: ${state.againCount}  |  Cukup: ${state.goodCount}  |  Mudah: ${state.easyCount}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.start(true) }) { Text("Ulangi semua") }
                    OutlinedButton(onClick = onBack) { Text("Selesai") }
                }
                return@Column
            }

            val card = state.current ?: return@Column
            Text("Kartu ${state.index + 1} / ${state.queue.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Depan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(card.front, style = MaterialTheme.typography.headlineSmall)
                }
            }

            if (!state.revealed) {
                Button(onClick = vm::reveal, modifier = Modifier.fillMaxWidth()) { Text("Lihat jawaban") }
            } else {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Belakang", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(card.back, style = MaterialTheme.typography.bodyLarge)
                        val pages = vm.sourcePages(card)
                        if (pages.isNotEmpty()) {
                            Text("Sumber: halaman ${pages.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text("Seberapa mudah kartu ini?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { vm.grade(SrsGrade.AGAIN) }, modifier = Modifier.weight(1f)) { Text("Lupa") }
                    OutlinedButton(onClick = { vm.grade(SrsGrade.GOOD) }, modifier = Modifier.weight(1f)) { Text("Cukup") }
                    Button(onClick = { vm.grade(SrsGrade.EASY) }, modifier = Modifier.weight(1f)) { Text("Mudah") }
                }
            }
        }
    }
}
