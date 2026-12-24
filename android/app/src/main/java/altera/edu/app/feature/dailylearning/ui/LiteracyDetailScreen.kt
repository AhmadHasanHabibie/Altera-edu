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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.ScreenSkeletonPlaceholder
import altera.edu.app.core.ui.SecondaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId

@Composable
fun LiteracyDetailScreen(
    onBack: () -> Unit,
    vm: LiteracyDetailViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = statusTop + 10.dp, bottom = navBottom + 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AlteraBackButton(onClick = onBack)
                Text(
                    text = "Literasi Harian",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlteraPalette.TextPrimary,
                )
            }

            val error = state.errorMessage
            val material = state.material
            when {
                state.loading -> LiteracyDetailSkeleton()

                error != null -> LiteracyErrorState(
                    message = error,
                    onRetry = { vm.retry() },
                    onBack = onBack,
                )

                material != null && material.status == DailyMaterialStatus.SIAP -> LiteracyReadyContent(
                    material = material,
                    dateLabel = state.dateLabel.ifBlank { material.materialDate },
                    onBack = onBack,
                )

                else -> LiteracyUnavailableState(
                    subtest = state.subtest,
                    status = material?.status ?: DailyMaterialStatus.BELUM_ADA,
                    dateLabel = state.dateLabel,
                    onBack = onBack,
                )
            }
        }
    }
}

@Composable
private fun LiteracyReadyContent(
    material: DailyMaterialUi,
    dateLabel: String,
    onBack: () -> Unit,
) {
    val category = literacyCategoryLabel(material.subtestId)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryBadge(label = category, tint = material.subtestId.tint, background = material.subtestId.soft)
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AlteraPalette.TextSecondary,
                )
            }
            Text(
                text = material.title,
                style = MaterialTheme.typography.headlineSmall,
                color = AlteraPalette.TextPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AlteraPalette.Surface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = AlteraPalette.Primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${material.estimatedReadingMinutes.coerceAtLeast(1)} menit baca",
                            style = MaterialTheme.typography.labelMedium,
                            color = AlteraPalette.TextSecondary,
                        )
                    }
                }
            }
            if (material.topic.isNotBlank()) {
                Text(
                    text = "Topik: ${material.topic}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
            }
        }

        if (material.summary.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = AlteraPalette.IceBlue,
                border = BorderStroke(1.dp, AlteraPalette.IceBlueBorder),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Ringkasan singkat",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.Primary,
                    )
                    Text(
                        text = material.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                }
            }
        }

        if (material.learningObjectives.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Yang akan kamu pelajari",
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                )
                material.learningObjectives.forEach { objective ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AlteraPalette.Primary,
                        )
                        Text(
                            text = objective,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AlteraPalette.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = AlteraPalette.Surface,
            border = BorderStroke(1.dp, AlteraPalette.Border),
            shadowElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
                RichMarkdownText(
                    markdown = material.contentMarkdown,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        SecondaryActionButton(
            text = "Kembali ke Dashboard",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LiteracyUnavailableState(
    subtest: DailySubtestId,
    status: DailyMaterialStatus,
    dateLabel: String,
    onBack: () -> Unit,
) {
    val message = when (status) {
        DailyMaterialStatus.MENUNGGU,
        DailyMaterialStatus.SEDANG_DISIAPKAN -> "Materi literasi hari ini sedang disiapkan. Silakan kembali lagi beberapa saat."
        DailyMaterialStatus.GAGAL -> "Materi literasi hari ini belum berhasil dibuat. Kamu bisa mencobanya lagi dari menu Belajar."
        else -> "Materi literasi untuk hari ini belum tersedia di perangkat. Kamu bisa membukanya lagi nanti."
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryBadge(
                    label = when (subtest) {
                        DailySubtestId.LBI -> "Literasi Bahasa Indonesia"
                        DailySubtestId.LBE -> "English Literacy"
                        else -> subtest.title
                    },
                    tint = subtest.tint,
                    background = subtest.soft,
                )
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }
            Text(
                text = subtest.title,
                style = MaterialTheme.typography.headlineSmall,
                color = AlteraPalette.TextPrimary,
            )
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Materi belum tersedia",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlteraPalette.TextPrimary,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
            }
        }

        SecondaryActionButton(
            text = "Kembali ke Dashboard",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LiteracyErrorState(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Materi belum bisa dibuka",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlteraPalette.TextPrimary,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                PrimaryActionButton(
                    text = "Coba lagi",
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        SecondaryActionButton(
            text = "Kembali ke Dashboard",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CategoryBadge(label: String, tint: Color, background: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun LiteracyDetailSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SkeletonBlock(Modifier.width(170.dp), height = 26.dp, shape = RoundedCornerShape(999.dp))
                SkeletonBlock(Modifier.width(120.dp), height = 14.dp)
            }
            SkeletonBlock(Modifier.fillMaxWidth(0.92f), height = 24.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.68f), height = 24.dp)
            SkeletonBlock(Modifier.width(140.dp), height = 26.dp, shape = RoundedCornerShape(999.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.55f), height = 14.dp)
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBlock(Modifier.width(130.dp), height = 16.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.95f), height = 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.85f), height = 14.dp)
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenSkeletonPlaceholder(lines = 7)
            }
        }
    }
}

private fun literacyCategoryLabel(subtest: DailySubtestId): String = when (subtest) {
    DailySubtestId.LBI -> "Literasi Bahasa Indonesia"
    DailySubtestId.LBE -> "English Literacy"
    else -> subtest.title
}
