package altera.edu.app.feature.dailylearning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.FloatingAiMascot
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.LearningContentPhase

@Composable
fun DailyMaterialDetailScreen(
    onBack: () -> Unit,
    onOpenAdditional: (Long) -> Unit,
    onOpenTutorWithContext: (subtestId: String, title: String, context: String) -> Unit,
    vm: DailyMaterialDetailViewModel = hiltViewModel()
) {
    val state by vm.ui.collectAsState()
    val additional by vm.additionalList.collectAsState()

    LaunchedEffect(state.navigateTutorContext) {
        val ctx = state.navigateTutorContext ?: return@LaunchedEffect
        val mat = state.material ?: return@LaunchedEffect
        vm.consumeTutorNavigation()
        onOpenTutorWithContext(mat.subtestId.code, mat.title, ctx)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AlteraBackButton(onClick = onBack)
                Column(Modifier.weight(1f)) {
                    Text(state.subtest.title, style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                    Text(state.dateLabel.ifBlank { "Hari ini" }, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }

            when (state.phase) {
                LearningContentPhase.INITIAL_LOADING,
                LearningContentPhase.GENERATING -> {
                    LearningDetailSkeleton(Modifier.fillMaxWidth())
                }

                LearningContentPhase.READY -> {
                    val mat = state.material
                    if (mat != null && mat.status == DailyMaterialStatus.SIAP) {
                        MaterialContent(
                            mat = mat,
                            additional = additional,
                            onOpenAdditional = onOpenAdditional,
                            state = state,
                            vm = vm,
                        )
                    }
                }

                LearningContentPhase.EMPTY -> {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Belum ada materi untuk hari ini", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                            Text(
                                "Pemeriksaan selesai dan belum ada materi tersimpan untuk subtes ini. Kamu bisa menyiapkannya sekarang.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AlteraPalette.TextSecondary
                            )
                            TactileSurface(
                                onClick = { vm.retryGenerate() },
                                shape = RoundedCornerShape(12.dp),
                                color = AlteraPalette.Primary,
                                border = null,
                                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("Siapkan materi", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                LearningContentPhase.FAILED -> {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Materi belum berhasil dibuat", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                            Text(
                                state.errorMessage ?: "Koneksi ke AI sedang bermasalah. Materi lama yang sudah tersimpan tetap aman. Ketuk tombol muat ulang di kanan bawah untuk mencoba lagi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AlteraPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(84.dp))
        }

        if (state.phase == LearningContentPhase.READY) {
            FloatingAiMascot(
                onClick = { vm.openGlobalTutor() },
                bottomPadding = 20.dp,
                endPadding = 16.dp,
            )
        }

        if (state.phase == LearningContentPhase.FAILED) {
            LearningRetryFab(
                onClick = { vm.retryGenerate() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
            )
        }
    }
}

@Composable
private fun MaterialContent(
    mat: DailyMaterialUi,
    additional: List<altera.edu.app.feature.dailylearning.data.AdditionalMaterialUi>,
    onOpenAdditional: (Long) -> Unit,
    state: DailyMaterialDetailUiState,
    vm: DailyMaterialDetailViewModel,
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Materi Inti Hari Ini", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
            Text(mat.title, style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
            Text("Topik: ${mat.topic}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            Text("Estimasi baca: ${mat.estimatedReadingMinutes} menit", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            if (mat.learningObjectives.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Tujuan Pembelajaran", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                mat.learningObjectives.forEach { obj ->
                    Text("• $obj", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
                }
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Isi Materi", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            RichMarkdownText(mat.contentMarkdown)
        }
    }
    if (mat.summary.isNotBlank()) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Rangkuman", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                Text(mat.summary, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Pendalaman Materi", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            if (additional.isEmpty()) {
                Text(
                    "Belum ada materi tambahan yang disetujui. Kamu bisa meminta pendalaman atau bertanya lewat Asisten AI di kanan bawah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary
                )
            } else {
                additional.forEach { add ->
                    TactileSurface(
                        onClick = { onOpenAdditional(add.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = AlteraPalette.SurfaceAlt,
                        border = BorderStroke(1.dp, AlteraPalette.Border),
                        padding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(add.title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                            Text("Ketuk untuk membuka", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                        }
                    }
                }
            }
            TactileSurface(
                onClick = { vm.openAssistant() },
                enabled = !state.assistantGenerating,
                shape = RoundedCornerShape(12.dp),
                color = AlteraPalette.Surface,
                border = BorderStroke(1.dp, AlteraPalette.Primary),
                padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Minta materi pendalaman", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.Primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (state.assistantOpen) {
        AdditionalAssistantDialog(
            generating = state.assistantGenerating,
            previewReady = state.assistantPreviewReady,
            previewTitle = state.assistantPreviewTitle,
            previewContent = state.assistantPreviewContent,
            error = state.assistantError,
            onDismiss = { if (!state.assistantGenerating) vm.closeAssistant() },
            onRequest = { prompt -> vm.requestAdditional(prompt) },
            onApprove = { vm.approvePreview() },
            onReject = { vm.rejectPreview() },
        )
    }
}

@Composable
private fun AdditionalAssistantDialog(
    generating: Boolean,
    previewReady: Boolean,
    previewTitle: String,
    previewContent: String,
    error: String?,
    onDismiss: () -> Unit,
    onRequest: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    var prompt by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AlteraPalette.Surface,
            border = BorderStroke(1.dp, AlteraPalette.Border),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Materi Pendalaman", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                if (previewReady) {
                    Text(previewTitle, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.Primary)
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            RichMarkdownText(previewContent)
                        }
                    }
                    error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TactileSurface(
                            onClick = onReject,
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.Surface,
                            border = BorderStroke(1.dp, AlteraPalette.Border),
                            padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Buang", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                            }
                        }
                        TactileSurface(
                            onClick = onApprove,
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.Primary,
                            border = null,
                            padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Simpan", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    Text(
                        "Tulis topik atau bagian yang ingin diperdalam dari materi ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it.take(500) },
                        enabled = !generating,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Contoh: jelaskan langkah pengerjaan soal penalaran deduktif") },
                        maxLines = 4,
                    )
                    error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
                    }
                    if (generating) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = AlteraPalette.Primary)
                            Text("Sedang menyusun materi pendalaman...", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            TactileSurface(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                color = AlteraPalette.Surface,
                                border = BorderStroke(1.dp, AlteraPalette.Border),
                                padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("Tutup", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                                }
                            }
                            TactileSurface(
                                onClick = { onRequest(prompt) },
                                enabled = prompt.trim().length >= 4,
                                shape = RoundedCornerShape(12.dp),
                                color = AlteraPalette.Primary,
                                border = null,
                                padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text("Buat", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
