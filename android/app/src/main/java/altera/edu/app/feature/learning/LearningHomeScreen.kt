package altera.edu.app.feature.learning

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.TactileSurface

@Composable
fun LearningHomeScreen(
    onOpenSubject: (String) -> Unit,
    vm: LearningHomeViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Belajar Harian UTBK", style = MaterialTheme.typography.headlineSmall, color = AlteraPalette.TextPrimary)
                Text("Materi dan latihan disiapkan untuk menemani belajarmu hari ini.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(42.dp).background(AlteraPalette.IceBlue, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AlteraPalette.Primary)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (state.generatingCount > 0) "Sedang disiapkan oleh Asisten AI" else "Konten hari ini siap", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                        Text(
                            if (state.generatingCount > 0) "Asisten AI sedang menyusun materi dan latihan untuk sesi belajarmu hari ini. Kamu tetap bisa membuka subtes yang sudah siap."
                            else "Pilih subtes, tentukan mode belajar, lalu lanjutkan latihanmu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                    }
                }
            }
        }

        items(state.subjects, key = { it.config.id }) { item ->
            SubjectCard(item = item, onClick = { onOpenSubject(item.config.id) })
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun SubjectCard(item: SubjectUiState, onClick: () -> Unit) {
    val cfg = item.config
    TactileSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        padding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(cfg.soft, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Icon(cfg.icon, contentDescription = cfg.name, tint = cfg.tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cfg.code, style = MaterialTheme.typography.labelLarge, color = cfg.tint, fontWeight = FontWeight.Bold)
                    StatusPill(item.status)
                }
                Text(cfg.name, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cfg.description, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${cfg.questionCount} soal", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                    Text("•", color = AlteraPalette.TextSecondary)
                    Text("${cfg.durationMinutes} menit", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                    if (item.lastPercent != null) {
                        Text("•", color = AlteraPalette.TextSecondary)
                        Text("Skor ${item.lastPercent}%", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.Primary)
                    }
                }
            }
            if (item.materialRead) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Sudah dipelajari", tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun StatusPill(status: GenerationStatus) {
    val (bg, fg) = when (status) {
        GenerationStatus.SELESAI -> AlteraPalette.SuccessBg to AlteraPalette.Success
        GenerationStatus.SEDANG_DIBUAT, GenerationStatus.MENUNGGU, GenerationStatus.VALIDASI -> AlteraPalette.WarningBg to AlteraPalette.Warning
        GenerationStatus.GAGAL -> AlteraPalette.ErrorBg to AlteraPalette.Error
        GenerationStatus.BELUM_DIBUAT -> Color(0xFFF8FAFC) to AlteraPalette.TextSecondary
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(status.label, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
