package altera.edu.app.feature.summary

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.GlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    onBack: () -> Unit,
    vm: SummaryViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus ringkasan?") },
            text = { Text("Ringkasan ini akan dihapus dari perangkat. Dokumen aslinya tetap ada.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete()
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            },
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(state.summary?.let { summaryModeLabel(it.mode) } ?: "Ringkasan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (!state.editing && state.summary != null) {
                        IconButton(onClick = vm::startEdit) {
                            Icon(AlteraIcons.Brand, contentDescription = "Edit ringkasan")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(AlteraIcons.Brand, contentDescription = "Hapus ringkasan")
                        }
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
            if (state.notFound) {
                Text("Ringkasan tidak ditemukan. Mungkin sudah dihapus.")
                OutlinedButton(onClick = onBack) { Text("Kembali") }
                return@Column
            }
            val summary = state.summary
            if (summary == null && !state.editing) {
                InlineLoading("Memuat...")
                return@Column
            }

            if (!state.editing && summary != null) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${summary.providerUsed ?: "AI"}${summary.model?.let { " - $it" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Dibuat ${formatSummaryTime(summary.createdAt)}  |  diubah ${formatSummaryTime(summary.updatedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        summary.warnings?.split("\n")?.filter { it.isNotBlank() }?.forEach { warning ->
                            Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    }
                }

                if (state.sections.isEmpty()) {
                    Text("Ringkasan kosong.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.sections.forEach { section ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            section.bullets.forEach { bullet -> Text("- $bullet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
                OutlinedButton(onClick = vm::startEdit) { Text("Edit ringkasan") }
            }

            if (state.editing) {
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                state.sections.forEachIndexed { sectionIndex, section ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = section.title,
                                onValueChange = { vm.updateSectionTitle(sectionIndex, it) },
                                label = { Text("Judul bagian") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                            )
                            section.bullets.forEachIndexed { bulletIndex, bullet ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = bullet,
                                        onValueChange = { vm.updateBullet(sectionIndex, bulletIndex, it) },
                                        label = { Text("Poin ${bulletIndex + 1}") },
                                        modifier = Modifier.weight(1f),
                                        minLines = 2,
                                        shape = MaterialTheme.shapes.medium,
                                    )
                                    IconButton(onClick = { vm.removeBullet(sectionIndex, bulletIndex) }) {
                                        Icon(AlteraIcons.Brand, contentDescription = "Hapus poin")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { vm.addBullet(sectionIndex) }) {
                                    Icon(AlteraIcons.Brand, contentDescription = null)
                                    Text("Tambah poin")
                                }
                                TextButton(onClick = { vm.removeSection(sectionIndex) }) { Text("Hapus bagian") }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = vm::addSection) {
                    Icon(AlteraIcons.Brand, contentDescription = null)
                    Text("Tambah bagian")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::save, enabled = !state.saving) {
                        Text(if (state.saving) "Menyimpan..." else "Simpan")
                    }
                    OutlinedButton(onClick = vm::cancelEdit, enabled = !state.saving) { Text("Batal") }
                }
            }
        }
    }
}

private fun formatSummaryTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(millis))
