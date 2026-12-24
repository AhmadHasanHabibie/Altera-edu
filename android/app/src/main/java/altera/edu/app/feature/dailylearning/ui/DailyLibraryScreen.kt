package altera.edu.app.feature.dailylearning.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.DailySubtestCardSkeleton
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi

@Composable
fun DailyLibraryScreen(
    onBack: () -> Unit,
    onOpenSubtest: (String) -> Unit,
    vm: DailyLibraryViewModel = hiltViewModel()
) {
    val state by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.ensureGenerated() }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 96.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AlteraBackButton(onClick = onBack)
                    Column(Modifier.weight(1f)) {
                        Text("Belajar Harian UTBK", style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
                        Text(state.dateLabel, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                    }
                }
            }
            item {
                Text(
                    "Tujuh materi inti setiap hari (satu per subtes). Materi dibuat mendalam oleh AI dan disimpan di perangkat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary
                )
            }
            item {
                val hasFailed = state.items.any { it.status == DailyMaterialStatus.GAGAL }
                val allEmpty = state.items.isNotEmpty() && state.items.all { it.status == DailyMaterialStatus.BELUM_ADA || it.status == DailyMaterialStatus.MENUNGGU || it.status == DailyMaterialStatus.SEDANG_DISIAPKAN }
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(42.dp).background(AlteraPalette.IceBlue, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AlteraPalette.Primary)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                when {
                                    state.isLoading || (allEmpty && state.generatingCount == 0) -> "Menyiapkan daftar materi..."
                                    state.generatingCount > 0 -> "Sedang menyiapkan materi..."
                                    hasFailed -> "Sebagian materi gagal dibuat"
                                    else -> "Materi hari ini siap"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = AlteraPalette.TextPrimary
                            )
                            Text(
                                when {
                                    state.isLoading -> "Memuat data harian dari perangkat."
                                    state.generatingCount > 0 -> "${state.generatingCount} subtes sedang diproses oleh AI. Pastikan koneksi internet dan API key Gemini tersedia. Kamu bisa membuka yang sudah siap."
                                    hasFailed -> "Beberapa subtes gagal. Ketuk subtes yang bertanda gagal lalu pilih “Coba buat lagi”, atau gunakan tombol di pojok bawah untuk memproses ulang."
                                    else -> "Pilih subtes untuk membaca materi inti hari ini."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            if (state.isLoading || state.items.isEmpty()) {
                items(5) { DailySubtestCardSkeleton() }
            } else {
                items(state.items, key = { it.subtestId.code }) { item ->
                    DailySubtestCard(item = item, onClick = { onOpenSubtest(item.subtestId.code) })
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        val showFab = state.generatingCount > 0 || state.items.any { it.status == DailyMaterialStatus.GAGAL } || (state.items.isNotEmpty() && state.items.all { it.status == DailyMaterialStatus.BELUM_ADA || it.status == DailyMaterialStatus.MENUNGGU })
        if (showFab) {
            TactileSurface(
                onClick = { vm.retryGenerate() },
                shape = CircleShape,
                color = if (state.generatingCount > 0) AlteraPalette.IceBlue else AlteraPalette.Primary,
                border = if (state.generatingCount > 0) BorderStroke(1.dp, AlteraPalette.IceBlueBorder) else null,
                padding = PaddingValues(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = navBottom + 16.dp)
                    .shadow(8.dp, CircleShape)
            ) {
                if (state.generatingCount > 0) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = AlteraPalette.Primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Autorenew, contentDescription = "Proses ulang / generate", tint = androidx.compose.ui.graphics.Color.White)
                }
            }
        }
    }
}

@Composable
private fun DailySubtestCard(item: DailyMaterialUi, onClick: () -> Unit) {
    val cfg = item.subtestId
    TactileSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        padding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).background(cfg.soft, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Icon(cfg.icon, contentDescription = cfg.title, tint = cfg.tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cfg.code, style = MaterialTheme.typography.labelLarge, color = cfg.tint, fontWeight = FontWeight.Bold)
                    DailyStatusPill(item.status)
                }
                Text(cfg.title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (item.status == DailyMaterialStatus.SIAP) item.title else cfg.shortDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyStatusPill(status: DailyMaterialStatus) {
    val (bg, fg) = when (status) {
        DailyMaterialStatus.SIAP -> AlteraPalette.SuccessBg to AlteraPalette.Success
        DailyMaterialStatus.SEDANG_DISIAPKAN, DailyMaterialStatus.MENUNGGU -> AlteraPalette.WarningBg to AlteraPalette.Warning
        DailyMaterialStatus.GAGAL -> AlteraPalette.ErrorBg to AlteraPalette.Error
        DailyMaterialStatus.BELUM_ADA -> AlteraPalette.SurfaceAlt to AlteraPalette.TextSecondary
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(status.label, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

// replaced by DailySubtestCardSkeleton in Skeletons.kt
