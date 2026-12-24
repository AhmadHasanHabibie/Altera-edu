package altera.edu.app.feature.importer

import altera.edu.app.core.ui.InlineLoading
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.ui.AppNotificationType
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.CustomFloatingBanner
import altera.edu.app.core.ui.rememberAppNotificationController
import altera.edu.app.core.designsystem.GlassCard

@Composable
fun CreateScreen(
    onBack: () -> Unit = {},
    onCreateManualNote: () -> Unit = {},
    onOpenDocument: (String) -> Unit = {},
    vm: CreateViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()
    val notify = rememberAppNotificationController()

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importUri(uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) vm.importCamera(bmp)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            notify.show(it, AppNotificationType.INFO)
            vm.clearMessage()
        }
    }
    LaunchedEffect(state.lastImportedId) {
        state.lastImportedId?.let { onOpenDocument(it) }
    }

    Scaffold(
        containerColor = Color.Transparent,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AlteraBackButton(onClick = onBack)
                Column(Modifier.weight(1f)) {
                    Text("Tambah Materi", style = MaterialTheme.typography.headlineSmall)
                    Text("Tambah materi belajar. Semua disimpan aman di perangkat.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (state.isImporting) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InlineLoading("Memuat...")
                        Text("Memproses dokumen...", style = MaterialTheme.typography.titleSmall)
                        Text("Ekstraksi teks berjalan di perangkat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Catatan manual", style = MaterialTheme.typography.titleMedium)
                    Text("Tulis catatan langsung tanpa internet. Bisa diedit kapan saja.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onCreateManualNote, enabled = !state.isImporting) { Text("Buat catatan") }
                }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Impor PDF / DOCX / gambar", style = MaterialTheme.typography.titleMedium)
                    Text("File disalin ke penyimpanan internal. Teks diekstrak otomatis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { docPicker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/*")) },
                        enabled = !state.isImporting
                    ) { Text("Pilih file") }
                    OutlinedButton(onClick = { camera.launch(null) }, enabled = !state.isImporting) { Text("Ambil foto (kamera)") }
                }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Fitur AI", style = MaterialTheme.typography.titleMedium)
                    Text("Ringkasan, soal, flashcard, dan tutor tersedia saat online dari detail dokumen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
            CustomFloatingBanner(controller = notify, modifier = Modifier.align(Alignment.TopCenter))
        }
    }
}
