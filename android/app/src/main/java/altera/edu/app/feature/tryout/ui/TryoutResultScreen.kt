package altera.edu.app.feature.tryout.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.feature.tryout.data.TRYOUT_SCORE_MAX
import altera.edu.app.feature.tryout.data.TRYOUT_SCORE_MIN
import altera.edu.app.feature.tryout.data.TryoutResultSnapshot
import altera.edu.app.feature.tryout.data.TryoutSubtest
import altera.edu.app.feature.tryout.data.TryoutSubtestResultSnapshot
import altera.edu.app.feature.tryout.data.TryoutTime

@Composable
fun TryoutResultScreen(
    onBack: () -> Unit,
    vm: TryoutResultViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()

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
                    title = "Hasil Tryout",
                    subtitle = when {
                        ui.isLoading -> "Memuat hasil Tryout"
                        ui.dateLabel.isNotBlank() -> "Tryout UTBK-SNBT 2027 • ${ui.dateLabel}"
                        else -> "Ringkasan hasil Tryout"
                    },
                    onBack = onBack,
                )
            }

            val result = ui.result
            when {
                ui.isLoading -> {
                    item { ResultSkeleton() }
                }

                !ui.errorMessage.isNullOrBlank() || result == null -> {
                    item {
                        TryoutErrorPanel(
                            title = "Hasil Tryout belum bisa ditampilkan",
                            message = ui.errorMessage ?: "Ringkasan hasil Tryout tidak tersedia.",
                            onBack = onBack,
                            backText = "Kembali ke Tryout",
                        )
                    }
                }

                else -> {
                    val subtests = result.displaySubtests()
                    item { ResultSummaryCard(result = result) }
                    item { ResultStatsCard(result = result) }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Rincian per subtes",
                                style = MaterialTheme.typography.titleMedium,
                                color = AlteraPalette.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Skor setiap subtes 200–1000, dihitung dari pola jawaban dengan estimasi IRT 2PL-EAP. Indikator posisi menunjukkan letak skor pada rentang 200–1000.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                            )
                        }
                    }
                    items(subtests, key = { it.subtestCode }) { subtest ->
                        SubtestResultCard(subtest)
                    }
                    item { ResultNoteCard(result = result) }
                    item {
                        PrimaryActionButton(
                            text = "Kembali ke Tryout",
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultSummaryCard(result: TryoutResultSnapshot) {
    val averageScore = result.displayAverageScore()
    val partial = result.displayAverageIsPartial()
    val completed = result.displayCompletedSubtestCount()
    val scoreColor = when {
        averageScore >= 800.0 -> AlteraPalette.Success
        averageScore >= 600.0 -> AlteraPalette.Primary
        else -> AlteraPalette.Warning
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AlteraPalette.HeaderBlue),
        border = BorderStroke(1.dp, AlteraPalette.HeaderBlueAccent),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (partial) "Rata-rata sementara" else "Rata-rata skor Tryout",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlteraPalette.Primary,
                    )
                    Text(
                        text = "Tryout UTBK-SNBT 2027",
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                }
                TryoutPill(
                    text = if (result.completionReason == "TIME_EXPIRED") "Waktu habis" else "Selesai",
                    background = if (result.completionReason == "TIME_EXPIRED") AlteraPalette.WarningBg else AlteraPalette.SuccessBg,
                    contentColor = if (result.completionReason == "TIME_EXPIRED") AlteraPalette.Warning else AlteraPalette.Success,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = result.displayAverageScoreText(),
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "/ $TRYOUT_SCORE_MAX",
                        style = MaterialTheme.typography.titleSmall,
                        color = AlteraPalette.TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                TryoutPill(
                    text = "Skala $TRYOUT_SCORE_MIN–$TRYOUT_SCORE_MAX",
                    background = Color.White,
                    contentColor = AlteraPalette.Primary,
                )
                Text(
                    text = "Rata-rata dari ${if (partial) "$completed subtes yang dikerjakan" else "tujuh subtes"} • Estimasi IRT ALTERA — simulasi internal",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                )
            }

            if (partial) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AlteraPalette.WarningBg)
                        .border(1.dp, AlteraPalette.WarningBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AlteraPalette.Warning,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Hasil sebagian: baru $completed dari 7 subtes yang memiliki soal. Rata-rata ini belum final.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.Warning,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatsCard(result: TryoutResultSnapshot) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Statistik pengerjaan",
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResultStatBox(
                    label = "Benar",
                    value = result.correctCount,
                    background = AlteraPalette.SuccessBg,
                    contentColor = AlteraPalette.Success,
                    modifier = Modifier.weight(1f),
                )
                ResultStatBox(
                    label = "Salah",
                    value = result.wrongCount,
                    background = AlteraPalette.ErrorBg,
                    contentColor = AlteraPalette.Error,
                    modifier = Modifier.weight(1f),
                )
                ResultStatBox(
                    label = "Tidak dijawab",
                    value = result.unansweredCount,
                    background = AlteraPalette.SurfaceAlt,
                    contentColor = AlteraPalette.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ResultStatBox(
                    label = "Total soal",
                    value = result.totalQuestions,
                    background = AlteraPalette.IceBlue,
                    contentColor = AlteraPalette.Primary,
                    modifier = Modifier.weight(1f),
                )
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AlteraPalette.SurfaceAlt),
                    border = BorderStroke(1.dp, AlteraPalette.Border),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = AlteraPalette.TextPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = TryoutTime.formatDurationSummary(result.durationSeconds),
                                style = MaterialTheme.typography.titleSmall,
                                color = AlteraPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "Durasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = AlteraPalette.TextSecondary,
                        )
                    }
                }
            }
            Text(
                text = "Jawaban kosong dihitung sebagai jawaban tidak benar. Pelanggaran layar: ${result.violationCount}.",
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun ResultStatBox(
    label: String,
    value: Int,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.16f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SubtestResultCard(subtest: TryoutSubtestResultSnapshot) {
    val subtestMeta = TryoutSubtest.fromCode(subtest.subtestCode)
    val accent = subtestMeta?.tint ?: AlteraPalette.Primary
    val soft = subtestMeta?.soft ?: AlteraPalette.IceBlue
    val hasQuestions = subtest.total > 0
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(soft),
                    contentAlignment = Alignment.Center,
                ) {
                    if (subtestMeta != null) {
                        Icon(
                            imageVector = subtestMeta.icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text(
                            text = subtest.subtestCode.take(2),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = subtest.subtestCode,
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = subtest.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = AlteraPalette.TextPrimary,
                            maxLines = 2,
                        )
                    }
                    Text(
                        text = if (hasQuestions) {
                            "Benar ${subtest.correct} • Salah ${subtest.wrong} • Kosong ${subtest.unanswered} dari ${subtest.total}"
                        } else {
                            "Belum ada soal untuk subtes ini"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hasQuestions) subtest.estimatedScore.toString() else "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (hasQuestions) "skor $TRYOUT_SCORE_MIN–$TRYOUT_SCORE_MAX" else "tidak dihitung",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }

            if (hasQuestions) {
                ScoreScaleBar(
                    score = subtest.estimatedScore,
                    accent = accent,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Posisi estimasi pada skala $TRYOUT_SCORE_MIN–$TRYOUT_SCORE_MAX",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlteraPalette.TextSecondary,
                    )
                    Text(
                        text = "${subtest.total} soal",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            } else {
                Text(
                    text = "Subtes ini tidak memiliki soal pada sesi ini, sehingga tidak disertakan dalam rata-rata.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ScoreScaleBar(score: Int, accent: Color) {
    val fraction = ((score - TRYOUT_SCORE_MIN).toFloat() / (TRYOUT_SCORE_MAX - TRYOUT_SCORE_MIN))
        .coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
        ) {
            val markerSize = 16.dp
            val centerY = Alignment.CenterStart
            Box(
                modifier = Modifier
                    .align(centerY)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AlteraPalette.SurfaceAlt),
            )
            Box(
                modifier = Modifier
                    .align(centerY)
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.35f)),
            )
            Box(
                modifier = Modifier
                    .align(centerY)
                    .offset(x = (maxWidth - markerSize) * fraction)
                    .size(markerSize)
                    .clip(CircleShape)
                    .background(accent)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = TRYOUT_SCORE_MIN.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )
            Text(
                text = ((TRYOUT_SCORE_MIN + TRYOUT_SCORE_MAX) / 2).toString(),
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )
            Text(
                text = TRYOUT_SCORE_MAX.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun ResultNoteCard(result: TryoutResultSnapshot) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = AlteraPalette.Primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Catatan hasil",
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "Skor dihitung lokal di perangkat sebagai estimasi IRT 2PL-EAP dan dipetakan ke skala $TRYOUT_SCORE_MIN–$TRYOUT_SCORE_MAX. Skor akhir adalah rata-rata dari skor tujuh subtes (subtes tanpa soal tidak dihitung). Parameter soal masih sementara/simulasi internal dan belum dikalibrasi resmi, sehingga hasil ini bukan skor resmi SNPMB.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
            Text(
                text = "Hasil ini tidak menampilkan kunci jawaban, pembahasan, atau penanda benar/salah per soal. Hasil tersimpan dan tidak dapat diubah.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
            Text(
                text = "Versi penilaian: ${result.scoringVersion}",
                style = MaterialTheme.typography.labelSmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun ResultSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(rememberShimmerBrush()),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.48f), height = 16.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.7f), height = 12.dp)
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth(0.35f), height = 12.dp)
                SkeletonBlock(Modifier.width(180.dp), height = 52.dp, shape = RoundedCornerShape(12.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.8f), height = 12.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) {
                        SkeletonBlock(
                            modifier = Modifier.weight(1f),
                            height = 62.dp,
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth(0.6f), height = 12.dp)
            }
        }
        repeat(3) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(rememberShimmerBrush()),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.5f), height = 14.dp)
                            SkeletonBlock(Modifier.fillMaxWidth(0.82f), height = 12.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        SkeletonBlock(Modifier.width(44.dp), height = 26.dp, shape = RoundedCornerShape(10.dp))
                    }
                    SkeletonBlock(Modifier.fillMaxWidth(), height = 8.dp, shape = RoundedCornerShape(999.dp))
                }
            }
        }
    }
}
