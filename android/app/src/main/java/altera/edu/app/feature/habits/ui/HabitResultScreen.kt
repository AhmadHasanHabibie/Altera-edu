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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.core.ui.richtext.InlineMarkdownText
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.feature.habits.data.HabitAttemptStatus
import altera.edu.app.feature.habits.data.HabitCategory
import altera.edu.app.feature.habits.data.HabitQuestionEntity
import java.util.Locale

@Composable
fun HabitResultScreen(
    onBack: () -> Unit,
    onBackToHabits: () -> Unit,
    vm: HabitResultViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()
    var showReview by rememberSaveable { mutableStateOf(false) }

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
                    title = "Hasil Habits",
                    subtitle = when {
                        ui.isLoading -> "Memuat hasil latihan"
                        ui.category != null -> "${ui.category?.title ?: "Latihan Habits"} • ${ui.dateLabel}"
                        else -> "Ringkasan latihan"
                    },
                    onBack = onBack,
                )
            }

            when {
                ui.isLoading -> {
                    item { ResultSkeleton() }
                }

                !ui.errorMessage.isNullOrBlank() -> {
                    item {
                        ResultMessagePanel(
                            title = "Hasil Habits belum bisa dimuat",
                            message = ui.errorMessage.orEmpty(),
                            primaryText = "Kembali ke Habits",
                            onPrimary = onBackToHabits,
                            onBack = onBack,
                        )
                    }
                }

                ui.status != HabitAttemptStatus.COMPLETED -> {
                    item {
                        ResultMessagePanel(
                            title = "Hasil belum tersedia",
                            message = "Latihan ini belum selesai. Kembali ke daftar Habits untuk melanjutkan latihan yang sedang berjalan.",
                            primaryText = "Kembali ke Habits",
                            onPrimary = onBackToHabits,
                            onBack = onBack,
                        )
                    }
                }

                else -> {
                    item {
                        ScoreHero(
                            state = ui,
                        )
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton(
                                text = if (showReview) "Sembunyikan Pembahasan" else "Lihat Pembahasan",
                                onClick = { showReview = !showReview },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Hasil sudah tersimpan di perangkat dan tidak dapat diubah. Paket hari ini tidak dapat dikerjakan ulang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                            )
                        }
                    }
                    if (showReview) {
                        item {
                            Text(
                                text = "Pembahasan",
                                style = MaterialTheme.typography.titleMedium,
                                color = AlteraPalette.TextPrimary,
                            )
                        }
                        items(ui.questions, key = { it.questionId }) { question ->
                            val index = ui.questions.indexOfFirst { it.questionId == question.questionId }
                            ReviewQuestionCard(
                                question = question,
                                index = index,
                                selectedAnswer = ui.answers[question.questionId],
                            )
                        }
                    }
                    item {
                        PrimaryActionButton(
                            text = "Kembali ke Habits",
                            onClick = onBackToHabits,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreHero(state: HabitResultUiState) {
    val category = state.category
    val scoreColor = when {
        state.score >= 75 -> AlteraPalette.Success
        state.score >= 60 -> AlteraPalette.Primary
        else -> AlteraPalette.Warning
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AlteraPalette.HeaderBlue),
        border = BorderStroke(1.dp, AlteraPalette.HeaderBlueAccent),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (category != null) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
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
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category?.title ?: "Latihan Habits",
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                    Text(
                        text = state.dateLabel.ifBlank { state.packageDate },
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
                HabitStatusPill(
                    text = "Selesai",
                    background = AlteraPalette.SuccessBg,
                    contentColor = AlteraPalette.Success,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Skor akhir",
                    style = MaterialTheme.typography.labelMedium,
                    color = AlteraPalette.Primary,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = state.score.toString(),
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "/100",
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextSecondary,
                        modifier = Modifier.padding(bottom = 7.dp),
                    )
                }
                Text(
                    text = scoreMessage(state.score),
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ResultStatBox(
                    label = "Benar",
                    value = state.correctCount,
                    background = AlteraPalette.SuccessBg,
                    contentColor = AlteraPalette.Success,
                    modifier = Modifier.weight(1f),
                )
                ResultStatBox(
                    label = "Salah",
                    value = state.wrongCount,
                    background = AlteraPalette.ErrorBg,
                    contentColor = AlteraPalette.Error,
                    modifier = Modifier.weight(1f),
                )
                ResultStatBox(
                    label = "Kosong",
                    value = state.unansweredCount,
                    background = Color.White,
                    contentColor = AlteraPalette.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = AlteraPalette.TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Durasi pengerjaan: ${formatDuration(state.durationSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.TextSecondary,
                )
            }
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
            )
        }
    }
}

@Composable
private fun ReviewQuestionCard(
    question: HabitQuestionEntity,
    index: Int,
    selectedAnswer: String?,
) {
    val selected = selectedAnswer?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotBlank() }
    val correct = question.correctAnswer.trim().uppercase(Locale.ROOT)
    val result = when {
        selected == null -> StatusPillStyle("Tidak dijawab", AlteraPalette.WarningBg, AlteraPalette.Warning)
        selected == correct -> StatusPillStyle("Benar", AlteraPalette.SuccessBg, AlteraPalette.Success)
        else -> StatusPillStyle("Salah", AlteraPalette.ErrorBg, AlteraPalette.Error)
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HabitStatusPill(
                    text = "Soal ${index + 1}",
                    background = AlteraPalette.IceBlue,
                    contentColor = AlteraPalette.Primary,
                )
                HabitStatusPill(
                    text = result.text,
                    background = result.background,
                    contentColor = result.contentColor,
                )
            }
            RichMarkdownText(
                markdown = question.questionText,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HABIT_OPTION_KEYS.forEach { key ->
                    ReviewOptionRow(
                        optionKey = key,
                        text = question.optionText(key),
                        isCorrect = key == correct,
                        isSelected = key == selected,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AlteraPalette.SurfaceAlt)
                    .border(1.dp, AlteraPalette.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AlteraPalette.Primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Pembahasan • Kunci $correct",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.TextPrimary,
                    )
                }
                RichMarkdownText(
                    markdown = question.explanation.ifBlank { "Penjelasan belum tersedia." },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ReviewOptionRow(
    optionKey: String,
    text: String,
    isCorrect: Boolean,
    isSelected: Boolean,
) {
    val shape = RoundedCornerShape(14.dp)
    val background = when {
        isCorrect -> AlteraPalette.SuccessBg
        isSelected -> AlteraPalette.ErrorBg
        else -> AlteraPalette.Surface
    }
    val border = when {
        isCorrect -> AlteraPalette.SuccessBorder
        isSelected -> AlteraPalette.ErrorBorder
        else -> AlteraPalette.Border
    }
    val accent = when {
        isCorrect -> AlteraPalette.Success
        isSelected -> AlteraPalette.Error
        else -> AlteraPalette.TextSecondary
    }
    val tag = when {
        isCorrect && isSelected -> "Kunci • Jawabanmu"
        isCorrect -> "Kunci jawaban"
        isSelected -> "Jawabanmu"
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isCorrect || isSelected) accent else AlteraPalette.SurfaceAlt)
                .border(
                    width = 1.dp,
                    color = if (isCorrect || isSelected) accent else AlteraPalette.BorderStrong,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = optionKey,
                style = MaterialTheme.typography.labelMedium,
                color = if (isCorrect || isSelected) Color.White else AlteraPalette.TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            InlineMarkdownText(text = text.ifBlank { "-" })
            if (tag != null) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ResultMessagePanel(
    title: String,
    message: String,
    primaryText: String,
    onPrimary: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AlteraPalette.TextSecondary,
            )
            PrimaryActionButton(
                text = primaryText,
                onClick = onPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (onBack != null) {
                androidx.compose.material3.TextButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "Kembali",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }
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
                        SkeletonBlock(Modifier.fillMaxWidth(0.5f), height = 16.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.7f), height = 12.dp)
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth(0.35f), height = 12.dp)
                SkeletonBlock(Modifier.width(120.dp), height = 48.dp, shape = RoundedCornerShape(12.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.8f), height = 12.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        SkeletonBlock(
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            shape = RoundedCornerShape(14.dp),
        )
        SkeletonBlock(
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            shape = RoundedCornerShape(14.dp),
        )
    }
}

private fun scoreMessage(score: Int): String = when {
    score >= 90 -> "Luar biasa! Pemahamanmu sangat kuat."
    score >= 75 -> "Bagus! Pertahankan ritme belajarmu."
    score >= 60 -> "Cukup baik. Pelajari pembahasan untuk menguatkan konsep."
    else -> "Jangan menyerah. Baca pembahasan, lalu lanjutkan latihan berikutnya."
}

private fun formatDuration(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val minutes = total / 60L
    val remainder = total % 60L
    return when {
        minutes > 0L && remainder > 0L -> "$minutes menit $remainder detik"
        minutes > 0L -> "$minutes menit"
        else -> "$remainder detik"
    }
}
