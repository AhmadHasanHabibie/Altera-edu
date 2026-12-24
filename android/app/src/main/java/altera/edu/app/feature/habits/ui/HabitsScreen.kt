package altera.edu.app.feature.habits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitTime

@Composable
fun HabitsScreen(
    onBack: () -> Unit,
    onOpenAttempt: (String) -> Unit,
    onOpenResult: (String) -> Unit,
    onOpenHistory: () -> Unit,
    vm: HabitsViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()
    val navigation by vm.navigation.collectAsState()

    LaunchedEffect(Unit) {
        vm.onResume()
    }
    LaunchedEffect(navigation) {
        when (val target = navigation) {
            is HabitsNavigation.OpenAttempt -> {
                vm.consumeNavigation()
                onOpenAttempt(target.packageId)
            }
            is HabitsNavigation.OpenResult -> {
                vm.consumeNavigation()
                onOpenResult(target.packageId)
            }
            null -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HabitTopBar(
                    title = "Habits",
                    subtitle = ui.dateLabel.ifBlank { "Latihan rutin harian" },
                    onBack = onBack,
                    trailing = {
                        TactileSurface(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.Surface,
                            border = BorderStroke(1.dp, AlteraPalette.Border),
                            padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = AlteraPalette.Primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Riwayat",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AlteraPalette.TextPrimary,
                                )
                            }
                        }
                    },
                )
            }

            item {
                HabitMessageBanner(
                    message = ui.actionMessage,
                    onDismiss = vm::dismissActionMessage,
                )
            }

            when {
                ui.isLoading -> {
                    item { HabitsLoadingSkeleton() }
                }

                ui.loadError != null -> {
                    item {
                        HabitErrorPanel(
                            message = ui.loadError ?: "Data Habits gagal dimuat. Coba lagi.",
                            onRetry = vm::retryLoad,
                        )
                    }
                }

                else -> {
                    item { StreakHero(ui = ui) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Latihan hari ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = AlteraPalette.TextPrimary,
                            )
                            Text(
                                text = "Pilih kategori untuk mengerjakan paket 5 soal. Setiap kategori berdiri sendiri.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                            )
                        }
                    }
                    items(ui.cards, key = { it.category.code }) { card ->
                        HabitCategoryCard(
                            card = card,
                            onGenerate = { vm.generate(card.category) },
                            onRetryGenerate = { vm.retryGenerate(card.category) },
                            onStart = { vm.startHabit(card.category) },
                            onOpenResult = { packageId -> vm.openResult(packageId) },
                        )
                    }
                    item { HabitsInfoFooter() }
                }
            }
        }
    }
}

@Composable
private fun HabitsLoadingSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HabitStreakSkeleton()
        SkeletonBlock(
            modifier = Modifier.fillMaxWidth(0.42f),
            height = 18.dp,
        )
        SkeletonBlock(
            modifier = Modifier.fillMaxWidth(0.78f),
            height = 12.dp,
        )
        repeat(HabitCategory.entries.size) {
            HabitCategorySkeleton()
        }
    }
}

@Composable
private fun StreakHero(ui: HabitsUiState) {
    val completed = ui.completedToday.coerceIn(0, HabitCategory.entries.size)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AlteraPalette.HeaderBlue),
        border = BorderStroke(1.dp, AlteraPalette.HeaderBlueAccent),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = AlteraPalette.Primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Streak belajar",
                            style = MaterialTheme.typography.labelMedium,
                            color = AlteraPalette.Primary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${ui.currentStreak} hari",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlteraPalette.TextPrimary,
                    )
                    Text(
                        text = if (ui.currentStreak == 0) "Belum ada streak aktif" else "Streak berjalan",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rekor terbaik",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlteraPalette.TextSecondary,
                    )
                    Text(
                        text = "${ui.bestStreak} hari",
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(HabitCategory.entries.size) { index ->
                    val done = index < completed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (done) AlteraPalette.Primary else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (done) AlteraPalette.Primary else AlteraPalette.HeaderBlueAccent,
                                shape = RoundedCornerShape(999.dp),
                            ),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$completed dari ${HabitCategory.entries.size} kategori selesai hari ini",
                    style = MaterialTheme.typography.labelLarge,
                    color = AlteraPalette.TextPrimary,
                )
                Text(
                    text = when {
                        completed == HabitCategory.entries.size ->
                            "Semua kategori selesai. Streak hari ini sudah tercatat di perangkat."
                        ui.currentStreak > 0 ->
                            "Selesaikan ketiga kategori hari ini untuk menjaga streak-mu."
                        else ->
                            "Selesaikan ketiga kategori pada hari yang sama untuk memulai streak."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun HabitCategoryCard(
    card: HabitCardUi,
    onGenerate: () -> Unit,
    onRetryGenerate: () -> Unit,
    onStart: () -> Unit,
    onOpenResult: (String) -> Unit,
) {
    val category = card.category
    val pill = statusPill(card.status)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(category.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = category.tint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = category.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HabitStatusPill(
                    text = pill.text,
                    background = pill.background,
                    contentColor = pill.contentColor,
                )
                Text(
                    text = "Materi Learning: ${category.sourceLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when (card.status) {
                HabitCardStatus.GENERATING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InlineLoading(label = "Menyusun 5 soal dari materi Learning...")
                        SkeletonBlock(Modifier.fillMaxWidth(), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.82f), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.6f), height = 12.dp)
                    }
                }

                HabitCardStatus.NOT_GENERATED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Paket latihan kategori ini belum dibuat untuk hari ini. Soal disusun dari materi Learning yang sudah siap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        if (!card.errorMessage.isNullOrBlank()) {
                            HabitInlineError(message = card.errorMessage)
                        }
                        PrimaryActionButton(
                            text = if (card.errorMessage.isNullOrBlank()) "Buat Soal" else "Coba Lagi",
                            onClick = if (card.errorMessage.isNullOrBlank()) onGenerate else onRetryGenerate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                HabitCardStatus.READY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "5 soal pilihan ganda • waktu 10 menit. Timer mulai berjalan setelah kamu menekan Mulai Latihan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        PrimaryActionButton(
                            text = "Mulai Latihan",
                            onClick = onStart,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                HabitCardStatus.IN_PROGRESS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = AlteraPalette.Warning,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Waktu tersisa",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                            )
                            Text(
                                text = HabitTime.formatClock(card.remainingSeconds ?: 0L),
                                style = MaterialTheme.typography.titleMedium,
                                color = AlteraPalette.TextPrimary,
                            )
                        }
                        Text(
                            text = "Latihan sedang berjalan. Timer memakai batas waktu tersimpan dan tidak dapat dijeda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        PrimaryActionButton(
                            text = "Lanjutkan Latihan",
                            onClick = onStart,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                HabitCardStatus.COMPLETED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "Skor akhir",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlteraPalette.TextSecondary,
                                )
                                Text(
                                    text = "${card.score ?: 0}/100",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = AlteraPalette.Primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "Selesai • jawaban terkunci",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlteraPalette.Success,
                            )
                        }
                        PrimaryActionButton(
                            text = "Lihat Hasil",
                            onClick = { card.packageId?.let(onOpenResult) },
                            enabled = !card.packageId.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private fun statusPill(status: HabitCardStatus): StatusPillStyle = when (status) {
    HabitCardStatus.NOT_GENERATED -> StatusPillStyle(
        text = "Belum dibuat",
        background = AlteraPalette.SurfaceAlt,
        contentColor = AlteraPalette.TextSecondary,
    )
    HabitCardStatus.GENERATING -> StatusPillStyle(
        text = "Menyusun soal",
        background = AlteraPalette.IceBlue,
        contentColor = AlteraPalette.Primary,
    )
    HabitCardStatus.READY -> StatusPillStyle(
        text = "Siap dikerjakan",
        background = AlteraPalette.IceBlue,
        contentColor = AlteraPalette.Primary,
    )
    HabitCardStatus.IN_PROGRESS -> StatusPillStyle(
        text = "Sedang berjalan",
        background = AlteraPalette.WarningBg,
        contentColor = AlteraPalette.Warning,
    )
    HabitCardStatus.COMPLETED -> StatusPillStyle(
        text = "Selesai",
        background = AlteraPalette.SuccessBg,
        contentColor = AlteraPalette.Success,
    )
}

@Composable
private fun HabitInlineError(message: String) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AlteraPalette.ErrorBg)
            .border(1.dp, AlteraPalette.ErrorBorder, shape)
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = AlteraPalette.Error,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = AlteraPalette.Error,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HabitsInfoFooter() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Cara kerja Habits",
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = "Setiap kategori punya paket 5 soal dan timer 10 menit sendiri. Jawaban tersimpan otomatis di perangkat. Streak bertambah satu hari setelah ketiga kategori selesai pada tanggal yang sama.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}
