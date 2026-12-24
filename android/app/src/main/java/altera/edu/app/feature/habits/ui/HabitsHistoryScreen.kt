package altera.edu.app.feature.habits.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.feature.habits.data.HabitTime
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HISTORY_TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH.mm", Locale("id", "ID")).withZone(HabitTime.ZONE)

@Composable
fun HabitsHistoryScreen(
    onBack: () -> Unit,
    onOpenResult: (String) -> Unit,
    vm: HabitsHistoryViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HabitTopBar(
                    title = "Riwayat Habits",
                    subtitle = "Latihan yang sudah selesai tersimpan di perangkat",
                    onBack = onBack,
                )
            }

            when {
                ui.isLoading -> {
                    item { HistorySkeleton() }
                }

                !ui.errorMessage.isNullOrBlank() -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Riwayat belum bisa dimuat",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlteraPalette.TextPrimary,
                                )
                                Text(
                                    text = ui.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AlteraPalette.TextSecondary,
                                )
                                PrimaryActionButton(
                                    text = "Coba Lagi",
                                    onClick = vm::retry,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                ui.items.isEmpty() -> {
                    item {
                        EmptyHistoryCard(onStart = onBack)
                    }
                }

                else -> {
                    val groups = ui.items.groupBy { it.packageDate }
                    groups.forEach { (_, groupItems) ->
                        val first = groupItems.first()
                        item(key = "date-${first.packageDate}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = first.dateLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlteraPalette.TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${groupItems.size} latihan selesai",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlteraPalette.TextSecondary,
                                )
                            }
                        }
                        groupItems.forEach { historyItem ->
                            item(key = historyItem.packageId) {
                                HistoryItemCard(
                                    item = historyItem,
                                    onClick = { onOpenResult(historyItem.packageId) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: HabitHistoryItemUi,
    onClick: () -> Unit,
) {
    val scoreColor = when {
        item.score >= 75 -> AlteraPalette.Success
        item.score >= 60 -> AlteraPalette.Primary
        else -> AlteraPalette.Warning
    }
    TactileSurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        padding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(item.category.soft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = item.category.icon,
                    contentDescription = null,
                    tint = item.category.tint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.category.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Selesai pukul ${formatHistoryTime(item.completedAtEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HabitStatusPill(
                    text = "Selesai",
                    background = AlteraPalette.SuccessBg,
                    contentColor = AlteraPalette.Success,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = item.score.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = scoreColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlteraPalette.TextSecondary,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                Text(
                    text = "Skor",
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextSecondary,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Lihat hasil",
                tint = AlteraPalette.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard(onStart: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(AlteraPalette.IceBlue),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = AlteraPalette.Primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = "Belum ada riwayat Habits",
                style = MaterialTheme.typography.titleMedium,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = "Selesaikan paket latihan hari ini. Setelah selesai, tanggal, kategori, dan skormu akan tersimpan di halaman ini.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            PrimaryActionButton(
                text = "Mulai Habits",
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HistorySkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth(0.48f), height = 16.dp)
        repeat(4) {
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(rememberShimmerBrush()),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.52f), height = 14.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.7f), height = 12.dp)
                        SkeletonBlock(Modifier.width(62.dp), height = 20.dp, shape = RoundedCornerShape(999.dp))
                    }
                    SkeletonBlock(Modifier.width(52.dp), height = 28.dp, shape = RoundedCornerShape(10.dp))
                }
            }
        }
    }
}

private fun formatHistoryTime(epochMs: Long): String =
    runCatching { HISTORY_TIME_FORMAT.format(Instant.ofEpochMilli(epochMs)) }.getOrDefault("-")
