package altera.edu.app.feature.tryout.ui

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
import androidx.compose.material.icons.rounded.Schedule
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
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.feature.tryout.data.TRYOUT_DEFAULT_BATCH_SIZE
import altera.edu.app.feature.tryout.data.TRYOUT_TARGET_YEAR
import altera.edu.app.feature.tryout.data.TRYOUT_TOTAL_DURATION_MS
import altera.edu.app.feature.tryout.data.TRYOUT_TOTAL_QUESTIONS
import altera.edu.app.feature.tryout.data.TryoutGroup
import altera.edu.app.feature.tryout.data.TryoutSessionStatus
import altera.edu.app.feature.tryout.data.TryoutSubtest
import altera.edu.app.feature.tryout.data.TryoutTime

@Composable
fun TryoutScreen(
    onBack: () -> Unit,
    onOpenExam: (String) -> Unit,
    onOpenResult: (String) -> Unit,
    vm: TryoutViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()
    val navigation by vm.navigation.collectAsState()

    LaunchedEffect(Unit) { vm.onResume() }
    LaunchedEffect(navigation) {
        when (val target = navigation) {
            is TryoutNavigation.OpenExam -> {
                vm.consumeNavigation()
                onOpenExam(target.sessionId)
            }
            is TryoutNavigation.OpenResult -> {
                vm.consumeNavigation()
                onOpenResult(target.sessionId)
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
                TryoutTopBar(
                    title = "Tryout",
                    subtitle = if (ui.dateLabel.isBlank()) "Simulasi UTBK-SNBT $TRYOUT_TARGET_YEAR" else "Simulasi UTBK-SNBT $TRYOUT_TARGET_YEAR • ${ui.dateLabel}",
                    onBack = onBack,
                    trailing = { TryoutPill("$TRYOUT_TARGET_YEAR", AlteraPalette.IceBlue, AlteraPalette.Primary) },
                )
            }
            item {
                TryoutBanner(
                    message = ui.actionMessage,
                    onDismiss = vm::dismissActionMessage,
                    isError = true,
                )
            }

            when {
                ui.isLoading -> {
                    item { TryoutHomeSkeleton() }
                }
                !ui.loadError.isNullOrBlank() -> {
                    item {
                        TryoutErrorPanel(
                            title = "Data Tryout belum bisa dimuat",
                            message = ui.loadError.orEmpty(),
                            onRetry = vm::retryLoad,
                        )
                    }
                }
                else -> {
                    item { TryoutHero(ui = ui, onStart = vm::startTryout) }

                    item {
                        TryoutSectionHeader(
                            title = "Tes Potensi Skolastik",
                            subtitle = "Empat subtes fondasi penalaran dan pemahaman.",
                        )
                    }
                    items(
                        items = ui.cards.filter { it.subtest.group == TryoutGroup.TPS },
                        key = { it.subtest.code },
                    ) { card ->
                        TryoutSubtestCard(
                            card = card,
                            activeGeneration = ui.activeGeneration,
                            sessionLocked = ui.sessionStatus != null,
                            onGenerate = { vm.generate(card.subtest) },
                        )
                    }

                    item {
                        TryoutSectionHeader(
                            title = "Tes Literasi",
                            subtitle = "Literasi ilmu pengetahuan, bahasa Inggris, dan penalaran matematika.",
                        )
                    }
                    items(
                        items = ui.cards.filter { it.subtest.group == TryoutGroup.LITERASI },
                        key = { it.subtest.code },
                    ) { card ->
                        TryoutSubtestCard(
                            card = card,
                            activeGeneration = ui.activeGeneration,
                            sessionLocked = ui.sessionStatus != null,
                            onGenerate = { vm.generate(card.subtest) },
                        )
                    }

                    item { TryoutInfoFooter() }
                }
            }
        }
    }
}

@Composable
private fun TryoutSectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AlteraPalette.TextPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AlteraPalette.TextSecondary,
        )
    }
}

@Composable
private fun TryoutHero(ui: TryoutUiState, onStart: () -> Unit) {
    val readyCount = ui.cards.count { it.status == TryoutCardStatus.READY }
    val sessionStatus = ui.sessionStatus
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
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tryout UTBK-SNBT $TRYOUT_TARGET_YEAR",
                        style = MaterialTheme.typography.titleLarge,
                        color = AlteraPalette.TextPrimary,
                    )
                    Text(
                        text = "Simulasi lengkap tujuh subtes dengan soal yang disusun dari materi Learning hari ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
                TryoutPill(
                    text = when (sessionStatus) {
                        TryoutSessionStatus.COMPLETED -> "Selesai"
                        TryoutSessionStatus.IN_PROGRESS -> if (ui.remainingSeconds <= 0L) "Waktu habis" else "Berjalan"
                        null -> when {
                            ui.activeGeneration != null -> "Menyusun"
                            ui.allPackagesReady -> "Siap"
                            else -> "Persiapan"
                        }
                    },
                    background = when (sessionStatus) {
                        TryoutSessionStatus.COMPLETED -> AlteraPalette.SuccessBg
                        TryoutSessionStatus.IN_PROGRESS -> AlteraPalette.WarningBg
                        null -> AlteraPalette.IceBlue
                    },
                    contentColor = when (sessionStatus) {
                        TryoutSessionStatus.COMPLETED -> AlteraPalette.Success
                        TryoutSessionStatus.IN_PROGRESS -> AlteraPalette.Warning
                        null -> AlteraPalette.Primary
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TryoutMetricBox("7", "Subtes", Modifier.weight(1f))
                TryoutMetricBox(TRYOUT_TOTAL_QUESTIONS.toString(), "Soal", Modifier.weight(1f))
                TryoutMetricBox((TRYOUT_TOTAL_DURATION_MS / 60_000L).toString(), "Menit", Modifier.weight(1f))
            }

            when (sessionStatus) {
                TryoutSessionStatus.COMPLETED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Sesi hari ini sudah selesai dan jawaban terkunci.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        if (ui.sessionScore != null) {
                            Text(
                                text = "Estimasi skor internal: ${ui.sessionScore}/1000",
                                style = MaterialTheme.typography.titleSmall,
                                color = AlteraPalette.Primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    PrimaryActionButton(
                        text = "Lihat Hasil Tryout",
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TryoutSessionStatus.IN_PROGRESS -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (ui.remainingSeconds <= 300L) AlteraPalette.Error else AlteraPalette.Primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (ui.remainingSeconds <= 0L) "Waktu habis. Hasil sedang disiapkan." else "Sisa waktu ${TryoutTime.formatHms(ui.remainingSeconds)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (ui.remainingSeconds <= 300L) AlteraPalette.Error else AlteraPalette.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = "Timer memakai batas waktu tersimpan dan terus berjalan saat kamu meninggalkan layar ujian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                    PrimaryActionButton(
                        text = if (ui.remainingSeconds <= 0L) "Lihat Hasil Tryout" else "Lanjutkan Tryout",
                        onClick = onStart,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (ui.allPackagesReady) {
                                "Ketujuh paket sudah siap. Tryout dapat dimulai kapan saja hari ini."
                            } else {
                                "Paket siap: $readyCount dari 7 subtes. Buat paket per subtes terlebih dahulu."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        TryoutLinearProgress(progress = readyCount / 7f)
                    }
                    PrimaryActionButton(
                        text = "Mulai Tryout",
                        onClick = onStart,
                        enabled = ui.allPackagesReady && ui.activeGeneration == null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Satu sesi per hari. Setelah dimulai, paket terkunci dan tidak dapat dikerjakan ulang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TryoutMetricBox(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .border(1.dp, AlteraPalette.HeaderBlueAccent, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = AlteraPalette.Primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AlteraPalette.TextSecondary,
        )
    }
}

@Composable
private fun TryoutSubtestCard(
    card: TryoutCardUi,
    activeGeneration: TryoutSubtest?,
    sessionLocked: Boolean,
    onGenerate: () -> Unit,
) {
    val subtest = card.subtest
    val pill = statusPillStyle(card.status)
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
                        .background(subtest.soft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = subtest.icon,
                        contentDescription = null,
                        tint = subtest.tint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = subtest.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = AlteraPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = subtest.code,
                            style = MaterialTheme.typography.labelMedium,
                            color = subtest.tint,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = subtest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TryoutPill(
                    text = pill.text,
                    background = pill.background,
                    contentColor = pill.contentColor,
                )
                Text(
                    text = "${subtest.questionCount} soal • ${subtest.batchCount} batch × $TRYOUT_DEFAULT_BATCH_SIZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (card.generatedCount > 0 || card.status == TryoutCardStatus.GENERATING) {
                val target = card.targetCount.coerceAtLeast(1)
                val progress = card.generatedCount.toFloat() / target.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Progres soal",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        Text(
                            text = "${card.generatedCount}/${card.targetCount} soal",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlteraPalette.TextSecondary,
                        )
                    }
                    TryoutLinearProgress(
                        progress = progress,
                        color = if (card.status == TryoutCardStatus.FAILED) AlteraPalette.Error else subtest.tint,
                    )
                }
            }

            Text(
                text = "Materi Learning: ${subtest.sourceLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )

            when (card.status) {
                TryoutCardStatus.GENERATING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InlineLoading(label = "Menyusun batch soal dari materi Learning...")
                        SkeletonBlock(Modifier.fillMaxWidth(), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.82f), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.6f), height = 12.dp)
                    }
                }

                TryoutCardStatus.NOT_GENERATED,
                TryoutCardStatus.FAILED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = when {
                                card.generatedCount > 0 -> "Batch yang sudah selesai tetap tersimpan (${card.generatedCount}/${card.targetCount}). Lanjutkan untuk membuat sisa soal."
                                else -> "Paket subtes ini belum dibuat untuk hari ini. Soal disusun bertahap dari materi Learning yang sudah siap."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AlteraPalette.TextSecondary,
                        )
                        if (!card.errorMessage.isNullOrBlank()) {
                            TryoutInlineError(card.errorMessage)
                        }
                        val waitingOther = activeGeneration != null && activeGeneration != subtest
                        PrimaryActionButton(
                            text = when {
                                waitingOther -> "Menunggu Subtes Lain"
                                card.generatedCount > 0 -> "Lanjutkan Generate"
                                card.errorMessage.isNullOrBlank() -> "Buat Soal"
                                else -> "Coba Lagi"
                            },
                            onClick = onGenerate,
                            enabled = !sessionLocked && activeGeneration == null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                TryoutCardStatus.READY -> {
                    Text(
                        text = "Paket siap digunakan (${card.generatedCount}/${card.targetCount} soal). Paket akan terkunci setelah sesi Tryout dimulai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.Success,
                    )
                }

                TryoutCardStatus.IN_PROGRESS -> {
                    Text(
                        text = "Paket sedang digunakan dalam sesi Tryout hari ini. Selesaikan sesi untuk membuka hasil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.Warning,
                    )
                }

                TryoutCardStatus.COMPLETED -> {
                    Text(
                        text = if (card.score != null) {
                            "Paket sudah selesai dikerjakan. Estimasi skor internal: ${card.score}/1000."
                        } else {
                            "Paket sudah selesai dikerjakan dan terkunci."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.Success,
                    )
                }
            }
        }
    }
}

@Composable
private fun TryoutInlineError(message: String) {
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
private fun TryoutInfoFooter() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Cara kerja Tryout",
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = "Seluruh soal berbentuk pilihan ganda tunggal A-E. Subtes wajib berbahasa Indonesia, sedangkan khusus LBE konten soal 100% Bahasa Inggris. Setiap subtes dibuat bertahap per batch $TRYOUT_DEFAULT_BATCH_SIZE soal dari materi Learning hari ini. Generate berjalan satu subtes dalam satu waktu dan dapat dilanjutkan bila gagal. Saat Tryout dimulai, ketujuh paket terkunci dan timer 195 menit berjalan tanpa jeda. Hasil memakai estimasi simulasi IRT 2PL-EAP skala 200-1000 dengan parameter sementara yang belum dikalibrasi; skor total adalah rata-rata skor tujuh subtes dan bukan skor resmi SNPMB.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}

private fun statusPillStyle(status: TryoutCardStatus): TryoutPillStyle = when (status) {
    TryoutCardStatus.NOT_GENERATED -> TryoutPillStyle(
        text = "Belum dibuat",
        background = AlteraPalette.SurfaceAlt,
        contentColor = AlteraPalette.TextSecondary,
    )
    TryoutCardStatus.GENERATING -> TryoutPillStyle(
        text = "Menyusun soal",
        background = AlteraPalette.IceBlue,
        contentColor = AlteraPalette.Primary,
    )
    TryoutCardStatus.READY -> TryoutPillStyle(
        text = "Siap",
        background = AlteraPalette.IceBlue,
        contentColor = AlteraPalette.Primary,
    )
    TryoutCardStatus.FAILED -> TryoutPillStyle(
        text = "Gagal / tertunda",
        background = AlteraPalette.ErrorBg,
        contentColor = AlteraPalette.Error,
    )
    TryoutCardStatus.IN_PROGRESS -> TryoutPillStyle(
        text = "Sedang dikerjakan",
        background = AlteraPalette.WarningBg,
        contentColor = AlteraPalette.Warning,
    )
    TryoutCardStatus.COMPLETED -> TryoutPillStyle(
        text = "Selesai",
        background = AlteraPalette.SuccessBg,
        contentColor = AlteraPalette.Success,
    )
}

@Composable
private fun TryoutHomeSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBlock(Modifier.fillMaxWidth(0.58f), height = 22.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.9f), height = 12.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.72f), height = 12.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        SkeletonBlock(
                            modifier = Modifier.weight(1f),
                            height = 64.dp,
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth(), height = 8.dp, shape = RoundedCornerShape(999.dp))
                SkeletonBlock(Modifier.fillMaxWidth(), height = 48.dp, shape = RoundedCornerShape(14.dp))
            }
        }
        repeat(3) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(rememberShimmerBrush()),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.48f), height = 16.dp)
                            SkeletonBlock(Modifier.fillMaxWidth(0.85f), height = 12.dp)
                        }
                    }
                    SkeletonBlock(Modifier.fillMaxWidth(0.38f), height = 22.dp, shape = RoundedCornerShape(999.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(), height = 12.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.72f), height = 12.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(), height = 46.dp, shape = RoundedCornerShape(14.dp))
                }
            }
        }
    }
}
