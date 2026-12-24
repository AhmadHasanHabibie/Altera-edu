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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SecondaryActionButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.core.ui.richtext.InlineMarkdownText
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.feature.habits.data.HabitAttemptStatus
import altera.edu.app.feature.habits.data.HabitQuestionEntity
import altera.edu.app.feature.habits.data.HabitTime

@Composable
fun HabitAttemptScreen(
    onBack: () -> Unit,
    onFinished: (String) -> Unit,
    vm: HabitAttemptViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()
    val navigateToResult by vm.navigateToResult.collectAsState()
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.onResume()
    }
    LaunchedEffect(navigateToResult) {
        val packageId = navigateToResult ?: return@LaunchedEffect
        vm.consumeResultNavigation()
        onFinished(packageId)
    }
    LaunchedEffect(ui.questions.size) {
        if (ui.questions.isNotEmpty()) {
            currentIndex = currentIndex.coerceIn(0, ui.questions.lastIndex)
        }
    }

    val questions = ui.questions
    val safeIndex = currentIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
    val currentQuestion = questions.getOrNull(safeIndex)
    val answeredCount = questions.count { question -> ui.answers.containsKey(question.questionId) }
    val unansweredCount = (questions.size - answeredCount).coerceAtLeast(0)
    val expired = ui.status == HabitAttemptStatus.IN_PROGRESS && ui.remainingSeconds <= 0L
    val confirmExit = ui.status == HabitAttemptStatus.IN_PROGRESS && !ui.isFinishing

    BackHandler(enabled = confirmExit) { showExitDialog = true }

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HabitTopBar(
                    title = ui.category?.title ?: "Latihan Habits",
                    subtitle = "Latihan mandiri • ${ui.category?.sourceLabel?.let { "materi $it" } ?: "5 soal"}",
                    onBack = { if (confirmExit) showExitDialog = true else onBack() },
                    trailing = {
                        HabitTimerBadge(
                            remainingSeconds = ui.remainingSeconds,
                            warning = ui.status == HabitAttemptStatus.IN_PROGRESS && ui.remainingSeconds <= 180L,
                            danger = ui.status == HabitAttemptStatus.IN_PROGRESS && ui.remainingSeconds <= 60L,
                        )
                    },
                )

                HabitMessageBanner(
                    message = ui.actionMessage,
                    onDismiss = vm::dismissActionMessage,
                    isError = true,
                )
            }

            when {
                ui.isLoading -> {
                    AttemptBodyPadding {
                        AttemptSkeleton()
                    }
                }

                !ui.errorMessage.isNullOrBlank() -> {
                    AttemptBodyPadding {
                        AttemptLoadError(
                            message = ui.errorMessage.orEmpty(),
                            onRetry = vm::retryLoad,
                            onBack = onBack,
                        )
                    }
                }

                ui.status == HabitAttemptStatus.READY -> {
                    AttemptBodyPadding {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            InlineLoading(label = "Menyiapkan latihan...")
                            AttemptSkeleton()
                        }
                    }
                }

                ui.status == HabitAttemptStatus.COMPLETED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        InlineLoading(label = "Menyelesaikan latihan...")
                    }
                }

                currentQuestion == null -> {
                    AttemptBodyPadding {
                        AttemptLoadError(
                            message = "Soal untuk paket Habits ini tidak ditemukan. Kembali ke daftar Habits untuk memuat ulang.",
                            onRetry = null,
                            onBack = onBack,
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Navigasi soal",
                                style = MaterialTheme.typography.labelMedium,
                                color = AlteraPalette.TextSecondary,
                            )
                            Text(
                                text = "$answeredCount dari ${questions.size} soal terjawab",
                                style = MaterialTheme.typography.labelSmall,
                                color = AlteraPalette.TextSecondary,
                            )
                        }
                        QuestionNavigationRow(
                            questions = questions,
                            currentIndex = safeIndex,
                            answers = ui.answers,
                            enabled = !ui.isFinishing,
                            onSelectIndex = { currentIndex = it },
                        )
                    }

                    if (expired) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            HabitMessageBanner(
                                message = "Waktu pengerjaan sudah habis. Latihan sedang diselesaikan dengan jawaban yang tersimpan.",
                                onDismiss = {},
                                isError = true,
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "question-${currentQuestion.questionId}") {
                            QuestionCard(
                                question = currentQuestion,
                                index = safeIndex,
                                total = questions.size,
                            )
                        }
                        items(HABIT_OPTION_KEYS.size) { optionIndex ->
                            val key = HABIT_OPTION_KEYS[optionIndex]
                            val selected = ui.answers[currentQuestion.questionId] == key
                            val enabled = ui.status == HabitAttemptStatus.IN_PROGRESS &&
                                !ui.isFinishing && !expired
                            OptionCard(
                                key = key,
                                text = currentQuestion.optionText(key),
                                selected = selected,
                                enabled = enabled,
                                onClick = { vm.selectAnswer(currentQuestion.questionId, key) },
                            )
                        }
                        item(key = "answer-note") {
                            Text(
                                text = "Jawaban tersimpan otomatis di perangkat saat dipilih. Timer tetap berjalan bila kamu kembali ke daftar Habits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }

                    AttemptBottomBar(
                        canGoPrevious = safeIndex > 0 && !ui.isFinishing,
                        onPrevious = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        primaryText = when {
                            ui.isFinishing -> "Menyimpan..."
                            expired -> "Selesaikan Sekarang"
                            safeIndex < questions.lastIndex -> "Berikutnya"
                            else -> "Selesai"
                        },
                        primaryEnabled = ui.status == HabitAttemptStatus.IN_PROGRESS && !ui.isFinishing,
                        onPrimary = {
                            if (expired) {
                                vm.finish()
                            } else if (safeIndex < questions.lastIndex) {
                                currentIndex = (safeIndex + 1).coerceAtMost(questions.lastIndex)
                            } else if (unansweredCount > 0) {
                                showFinishDialog = true
                            } else {
                                vm.finish()
                            }
                        },
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = AlteraPalette.Surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Keluar dari latihan?",
                    style = MaterialTheme.typography.titleLarge,
                    color = AlteraPalette.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Timer tetap berjalan dan jawaban yang sudah dipilih tersimpan. Kamu bisa melanjutkan latihan ini nanti dari daftar Habits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        vm.flushAndThen(onBack)
                    },
                ) {
                    Text(
                        text = "Keluar",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.Primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(
                        text = "Tetap Mengerjakan",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            },
        )
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!ui.isFinishing) showFinishDialog = false
            },
            containerColor = AlteraPalette.Surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Selesaikan latihan?",
                    style = MaterialTheme.typography.titleLarge,
                    color = AlteraPalette.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Masih ada $unansweredCount soal yang belum dijawab. Soal kosong dihitung salah, dan jawaban tidak dapat diubah setelah latihan selesai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishDialog = false
                        vm.finish()
                    },
                ) {
                    Text(
                        text = "Selesaikan",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.Primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text(
                        text = "Periksa Lagi",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun AttemptBodyPadding(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        content()
    }
}

@Composable
private fun HabitTimerBadge(
    remainingSeconds: Long,
    warning: Boolean,
    danger: Boolean,
) {
    val contentColor = when {
        danger -> AlteraPalette.Error
        warning -> AlteraPalette.Warning
        else -> AlteraPalette.Primary
    }
    val background = when {
        danger -> AlteraPalette.ErrorBg
        warning -> AlteraPalette.WarningBg
        else -> AlteraPalette.IceBlue
    }
    val border = when {
        danger -> AlteraPalette.ErrorBorder
        warning -> AlteraPalette.WarningBorder
        else -> AlteraPalette.IceBlueBorder
    }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = HabitTime.formatClock(remainingSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "10 menit",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

@Composable
private fun QuestionNavigationRow(
    questions: List<HabitQuestionEntity>,
    currentIndex: Int,
    answers: Map<String, String>,
    enabled: Boolean,
    onSelectIndex: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        questions.forEachIndexed { index, question ->
            val isCurrent = index == currentIndex
            val isAnswered = answers.containsKey(question.questionId)
            val background = when {
                isCurrent -> AlteraPalette.Primary
                isAnswered -> AlteraPalette.IceBlue
                else -> AlteraPalette.Surface
            }
            val contentColor = when {
                isCurrent -> Color.White
                isAnswered -> AlteraPalette.Primary
                else -> AlteraPalette.TextPrimary
            }
            val borderColor = when {
                isCurrent -> AlteraPalette.PrimaryDark
                isAnswered -> AlteraPalette.IceBlueBorder
                else -> AlteraPalette.Border
            }
            TactileSurface(
                onClick = { onSelectIndex(index) },
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = background,
                border = BorderStroke(1.dp, borderColor),
                padding = PaddingValues(0.dp),
            ) {
                Text(
                    text = (index + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun QuestionCard(
    question: HabitQuestionEntity,
    index: Int,
    total: Int,
) {
    val difficulty = difficultyStyle(question.difficulty)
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
                    text = "Soal ${index + 1} dari $total",
                    background = AlteraPalette.IceBlue,
                    contentColor = AlteraPalette.Primary,
                )
                HabitStatusPill(
                    text = difficulty.text,
                    background = difficulty.background,
                    contentColor = difficulty.contentColor,
                )
            }
            RichMarkdownText(
                markdown = question.questionText,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Pilih satu jawaban yang paling tepat.",
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun OptionCard(
    key: String,
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    TactileSurface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (selected) AlteraPalette.IceBlue else AlteraPalette.Surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AlteraPalette.Primary else AlteraPalette.Border,
        ),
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
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (selected) AlteraPalette.Primary else AlteraPalette.SurfaceAlt)
                    .border(
                        width = 1.dp,
                        color = if (selected) AlteraPalette.Primary else AlteraPalette.BorderStrong,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = key,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else AlteraPalette.TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                InlineMarkdownText(text = text.ifBlank { "-" })
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Dipilih",
                    tint = AlteraPalette.Primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AttemptBottomBar(
    canGoPrevious: Boolean,
    onPrevious: () -> Unit,
    primaryText: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SecondaryActionButton(
                text = "Sebelumnya",
                onClick = onPrevious,
                enabled = canGoPrevious,
                modifier = Modifier.weight(0.42f),
            )
            PrimaryActionButton(
                text = primaryText,
                onClick = onPrimary,
                enabled = primaryEnabled,
                modifier = Modifier.weight(0.58f),
            )
        }
    }
}

@Composable
private fun AttemptLoadError(
    message: String,
    onRetry: (() -> Unit)?,
    onBack: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Latihan belum bisa dimuat",
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AlteraPalette.TextSecondary,
            )
            if (onRetry != null) {
                PrimaryActionButton(
                    text = "Coba Lagi",
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SecondaryActionButton(
                text = "Kembali ke Habits",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AttemptSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SkeletonBlock(
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp,
            shape = RoundedCornerShape(12.dp),
        )
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SkeletonBlock(Modifier.width(102.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
                    SkeletonBlock(Modifier.width(62.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
                }
                SkeletonBlock(Modifier.fillMaxWidth(), height = 16.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.88f), height = 16.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.6f), height = 16.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.32f), height = 12.dp)
            }
        }
        repeat(HABIT_OPTION_KEYS.size) {
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(rememberShimmerBrush()),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.86f), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.56f), height = 12.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun difficultyStyle(raw: String): StatusPillStyle = when (raw.trim().uppercase()) {
    "MUDAH" -> StatusPillStyle("Mudah", AlteraPalette.SuccessBg, AlteraPalette.Success)
    "SEDANG" -> StatusPillStyle("Sedang", AlteraPalette.WarningBg, AlteraPalette.Warning)
    "SULIT" -> StatusPillStyle("Sulit", AlteraPalette.ErrorBg, AlteraPalette.Error)
    else -> StatusPillStyle("Sedang", AlteraPalette.IceBlue, AlteraPalette.Primary)
}
