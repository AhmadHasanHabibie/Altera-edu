package altera.edu.app.feature.dailylearning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.FloatingAiMascot
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import altera.edu.app.feature.dailylearning.data.LearningContentPhase

@Composable
fun DailySubtestDetailScreen(
    onBack: () -> Unit,
    onOpenTodayMaterial: (String) -> Unit,
    onOpenTutorWithContext: (subtestId: String, title: String, context: String) -> Unit,
    vm: DailySubtestDetailViewModel = hiltViewModel()
) {
    val state by vm.ui.collectAsState()
    val st = state.subtest

    LaunchedEffect(state.navigateTutorContext) {
        val ctx = state.navigateTutorContext ?: return@LaunchedEffect
        val mat = state.today ?: return@LaunchedEffect
        vm.consumeTutorNavigation()
        onOpenTutorWithContext(mat.subtestId.code, mat.title, ctx)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AlteraBackButton(onClick = onBack)
                Column(Modifier.weight(1f)) {
                    Text(st.title, style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
                    Text(state.dateLabel.ifBlank { "Hari ini" }, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }

            when (state.phase) {
                LearningContentPhase.INITIAL_LOADING,
                LearningContentPhase.GENERATING -> {
                    LearningDetailSkeleton(Modifier.fillMaxWidth())
                }

                LearningContentPhase.READY -> {
                    SubtestInfoCard(st)
                    val today = state.today
                    if (today != null) {
                        MaterialReadyCard(today = today, onOpen = { onOpenTodayMaterial(st.code) })
                    }
                }

                LearningContentPhase.EMPTY -> {
                    SubtestInfoCard(st)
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
                    SubtestInfoCard(st)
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

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Riwayat materi", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                    Text(
                        "Materi harian sebelumnya tetap tersimpan di perangkat dan tidak dihapus saat pembuatan materi terbaru gagal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(64.dp))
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
private fun SubtestInfoCard(st: DailySubtestId) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(44.dp).background(st.soft, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(st.icon, contentDescription = null, tint = st.tint)
                }
                Column {
                    Text(st.code, style = MaterialTheme.typography.labelLarge, color = st.tint, fontWeight = FontWeight.Bold)
                    Text("Materi inti harian", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                }
            }
            Text(st.shortDesc, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
        }
    }
}

@Composable
private fun MaterialReadyCard(today: DailyMaterialUi, onOpen: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Materi hari ini", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            if (today.status == DailyMaterialStatus.SIAP) {
                Text(today.title, style = MaterialTheme.typography.bodyLarge, color = AlteraPalette.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("Topik: ${today.topic}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                Text("Estimasi baca: ${today.estimatedReadingMinutes} menit", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                Spacer(Modifier.height(4.dp))
                TactileSurface(
                    onClick = onOpen,
                    shape = RoundedCornerShape(12.dp),
                    color = AlteraPalette.Primary,
                    border = null,
                    padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Buka materi", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Text("Materi sedang disiapkan. Skeleton akan berganti otomatis setelah selesai.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
            }
        }
    }
}
