package altera.edu.app.feature.tryout.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.richtext.InlineMarkdownText
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.feature.tryout.data.TRYOUT_TOTAL_QUESTIONS
import altera.edu.app.feature.tryout.data.TryoutAnswerEvaluator
import altera.edu.app.feature.tryout.data.TryoutExamQuestion
import altera.edu.app.feature.tryout.data.TryoutSessionStatus
import altera.edu.app.feature.tryout.data.TryoutSubtest
import altera.edu.app.feature.tryout.data.TryoutTime

@Composable
fun TryoutExamScreen(
    onBack: () -> Unit,
    onFinished: (String) -> Unit,
    vm: TryoutExamViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsState()
    val navigateToResult by vm.navigateToResult.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val navOwner = LocalLifecycleOwner.current
    val lifecycleOwner: LifecycleOwner = activity as? LifecycleOwner ?: navOwner

    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.onResume() }
    LaunchedEffect(navigateToResult) {
        val sessionId = navigateToResult ?: return@LaunchedEffect
        vm.consumeResultNavigation()
        onFinished(sessionId)
    }

    DisposableEffect(activity, vm) {
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            applyExamWindowMode(activity)
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            runCatching { activity?.stopLockTask() }
        }
    }

    DisposableEffect(lifecycleOwner, activity, vm) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    val changingConfig = activity?.isChangingConfigurations == true
                    vm.onAppBackgrounded(recordViolation = !changingConfig)
                }
                Lifecycle.Event.ON_RESUME -> {
                    applyExamWindowMode(activity)
                    vm.onAppForegrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(
        enabled = ui.status == TryoutSessionStatus.IN_PROGRESS &&
            !ui.isLoading &&
            ui.errorMessage.isNullOrBlank() &&
            ui.questions.isNotEmpty()
    ) {
        if (!ui.isFinishing) showExitDialog = true
    }

    val inProgress = ui.status == TryoutSessionStatus.IN_PROGRESS
    val examActive = inProgress && ui.remainingSeconds > 0L && !ui.isFinishing

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        when {
            ui.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TryoutTopBar(
                        title = "Tryout",
                        subtitle = "Menyiapkan sesi ujian",
                        onBack = onBack,
                    )
                    ExamLoadingSkeleton()
                }
            }

            !ui.errorMessage.isNullOrBlank() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TryoutTopBar(
                        title = "Tryout",
                        subtitle = "Sesi ujian",
                        onBack = onBack,
                    )
                    TryoutErrorPanel(
                        title = "Sesi Tryout belum bisa dibuka",
                        message = ui.errorMessage.orEmpty(),
                        onRetry = vm::retryLoad,
                        onBack = onBack,
                        backText = "Kembali ke Tryout",
                    )
                }
            }

            ui.questions.isEmpty() || ui.status == TryoutSessionStatus.COMPLETED -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TryoutTopBar(
                        title = "Tryout",
                        subtitle = if (ui.status == TryoutSessionStatus.COMPLETED) "Menyiapkan hasil" else "Memuat soal",
                        onBack = onBack,
                    )
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        InlineLoading(
                            label = if (ui.status == TryoutSessionStatus.COMPLETED) {
                                "Menyelesaikan Tryout dan menyiapkan hasil..."
                            } else {
                                "Memuat soal Tryout..."
                            }
                        )
                    }
                }
            }

            else -> {
                val currentIndex = ui.currentIndex.coerceIn(0, ui.questions.lastIndex)
                val currentQuestion = ui.questions[currentIndex]
                val activeSubtest = TryoutSubtest.fromCode(currentQuestion.subtestCode)
                    ?: TryoutSubtest.ordered.first()
                val subtestQuestions = ui.questions.filter { it.subtestCode == activeSubtest.code }
                val answeredTotal = ui.questions.count { question ->
                    TryoutAnswerEvaluator.isAnswered(question.type, ui.answers[question.questionId])
                }
                val isLastOverall = currentIndex == ui.questions.lastIndex

                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = AlteraPalette.Surface,
                        border = BorderStroke(1.dp, AlteraPalette.Border),
                        shadowElevation = 0.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AlteraBackButton(onClick = { if (!ui.isFinishing) showExitDialog = true })
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tryout UTBK-SNBT 2027",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AlteraPalette.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${activeSubtest.code} • ${activeSubtest.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AlteraPalette.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                ExamTimerBadge(
                                    remainingSeconds = ui.remainingSeconds,
                                    active = inProgress,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Terjawab $answeredTotal/$TRYOUT_TOTAL_QUESTIONS",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AlteraPalette.TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "${activeSubtest.code} • ${subtestQuestions.size} soal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AlteraPalette.TextSecondary,
                                        )
                                    }
                                    TryoutLinearProgress(
                                        progress = if (ui.questions.isNotEmpty()) {
                                            answeredTotal.toFloat() / ui.questions.size
                                        } else {
                                            0f
                                        },
                                        color = activeSubtest.tint,
                                    )
                                }
                                if (activity != null) {
                                    val lockShape = RoundedCornerShape(12.dp)
                                    TactileSurface(
                                        onClick = { runCatching { activity.startLockTask() } },
                                        enabled = examActive,
                                        shape = lockShape,
                                        color = AlteraPalette.SurfaceAlt,
                                        border = BorderStroke(1.dp, AlteraPalette.Border),
                                        padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = if (examActive) AlteraPalette.Primary else AlteraPalette.TextSecondary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = "Kunci",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (examActive) AlteraPalette.Primary else AlteraPalette.TextSecondary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            SubtestTabs(
                                questions = ui.questions,
                                answers = ui.answers,
                                activeCode = activeSubtest.code,
                                enabled = examActive,
                                onSelect = vm::jumpToSubtest,
                            )
                        }
                    }

                    TryoutBanner(
                        message = ui.actionMessage,
                        onDismiss = vm::dismissActionMessage,
                        isError = true,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )

                    if (ui.remainingSeconds <= 0L && inProgress) {
                        TryoutBanner(
                            message = "Waktu pengerjaan habis. Jawaban yang tersimpan sedang dinilai.",
                            onDismiss = {},
                            isError = true,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item(key = "navigator-${activeSubtest.code}") {
                            QuestionNumberRow(
                                questions = ui.questions,
                                subtestQuestions = subtestQuestions,
                                currentIndex = currentIndex,
                                answers = ui.answers,
                                enabled = examActive,
                                accent = activeSubtest.tint,
                                onSelect = vm::goToQuestion,
                            )
                        }

                        if (currentQuestion.stimulus.isNotBlank()) {
                            item(key = "stimulus-${currentQuestion.questionId}") {
                                ExamStimulusCard(
                                    stimulus = currentQuestion.stimulus,
                                    subtest = activeSubtest,
                                )
                            }
                        }

                        item(key = "question-${currentQuestion.questionId}") {
                            ExamQuestionCard(
                                question = currentQuestion,
                                subtest = activeSubtest,
                                totalInSubtest = subtestQuestions.size,
                            )
                        }

                        item(key = "answer-${currentQuestion.questionId}") {
                            ExamAnswerArea(
                                question = currentQuestion,
                                selectedAnswer = ui.answers[currentQuestion.questionId],
                                enabled = examActive,
                                onAnswer = { answer, immediate ->
                                    vm.selectAnswer(currentQuestion.questionId, answer, immediate)
                                },
                            )
                        }

                        item(key = "save-note-${currentQuestion.questionId}") {
                            Text(
                                text = "Jawaban tersimpan otomatis di perangkat. Timer memakai batas waktu absolut dan tetap berjalan bila aplikasi ditinggalkan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlteraPalette.TextSecondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }

                    ExamBottomBar(
                        canGoPrevious = currentIndex > 0 && examActive,
                        onPrevious = { if (currentIndex > 0) vm.goToQuestion(currentIndex - 1) },
                        primaryText = when {
                            ui.isFinishing -> "Menyimpan..."
                            !inProgress -> "Menyiapkan..."
                            else -> "Berikutnya"
                        },
                        primaryEnabled = examActive && !isLastOverall && !ui.isFinishing,
                        onPrimary = {
                            if (!isLastOverall) vm.goToQuestion(currentIndex + 1)
                        },
                        finishEnabled = examActive && !ui.isFinishing,
                        onFinish = { showFinishDialog = true },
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
                    text = "Keluar dari Tryout?",
                    style = MaterialTheme.typography.titleLarge,
                    color = AlteraPalette.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Timer tetap berjalan dan sesi dapat dilanjutkan dari halaman Tryout. Jawaban yang sudah dipilih akan disimpan terlebih dahulu.",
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
        val unanswered = (ui.questions.size - ui.questions.count { question ->
            TryoutAnswerEvaluator.isAnswered(question.type, ui.answers[question.questionId])
        }).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { if (!ui.isFinishing) showFinishDialog = false },
            containerColor = AlteraPalette.Surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Selesaikan Tryout?",
                    style = MaterialTheme.typography.titleLarge,
                    color = AlteraPalette.TextPrimary,
                )
            },
            text = {
                Text(
                    text = if (unanswered > 0) {
                        "Masih ada $unanswered soal yang belum dijawab. Soal kosong tidak bernilai benar, dan seluruh jawaban terkunci setelah Tryout selesai."
                    } else {
                        "Semua soal sudah dijawab. Setelah diselesaikan, jawaban terkunci dan hasil tidak dapat diubah."
                    },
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

    if (ui.showViolationDialog) {
        AlertDialog(
            onDismissRequest = vm::dismissViolationDialog,
            containerColor = AlteraPalette.Surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Aktivitas di luar ujian terdeteksi",
                    style = MaterialTheme.typography.titleLarge,
                    color = AlteraPalette.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Aplikasi terdeteksi keluar dari layar ujian. Kejadian ini dicatat pada sesi (total ${ui.violationCount} pelanggaran). Timer tetap berjalan dan jawabanmu tidak dihapus. Tetap fokus mengerjakan sampai selesai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = vm::dismissViolationDialog) {
                    Text(
                        text = "Mengerti",
                        style = MaterialTheme.typography.labelLarge,
                        color = AlteraPalette.Primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        )
    }
}

@Composable
private fun ExamTimerBadge(remainingSeconds: Long, active: Boolean) {
    val danger = active && remainingSeconds <= 300L
    val warning = active && remainingSeconds <= 900L && !danger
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
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = TryoutTime.formatHms(remainingSeconds),
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "Sisa waktu",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

@Composable
private fun SubtestTabs(
    questions: List<TryoutExamQuestion>,
    answers: Map<String, String?>,
    activeCode: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(TryoutSubtest.ordered, key = { it.code }) { subtest ->
            val selected = subtest.code.equals(activeCode, ignoreCase = true)
            val subtestQuestions = questions.filter { it.subtestCode == subtest.code }
            val answered = subtestQuestions.count { question ->
                TryoutAnswerEvaluator.isAnswered(question.type, answers[question.questionId])
            }
            val shape = RoundedCornerShape(14.dp)
            TactileSurface(
                onClick = { onSelect(subtest.code) },
                enabled = enabled,
                shape = shape,
                color = if (selected) subtest.tint else AlteraPalette.Surface,
                border = BorderStroke(1.dp, if (selected) subtest.tint else AlteraPalette.Border),
                padding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = subtest.code,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else AlteraPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = "$answered/${subtest.questionCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White.copy(alpha = 0.9f) else AlteraPalette.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionNumberRow(
    questions: List<TryoutExamQuestion>,
    subtestQuestions: List<TryoutExamQuestion>,
    currentIndex: Int,
    answers: Map<String, String?>,
    enabled: Boolean,
    accent: Color,
    onSelect: (Int) -> Unit,
) {
    val currentQuestionId = questions.getOrNull(currentIndex)?.questionId
    val currentSubtestPosition = subtestQuestions.indexOfFirst { it.questionId == currentQuestionId } + 1
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Navigasi nomor",
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (currentSubtestPosition > 0) {
                        "Soal $currentSubtestPosition dari ${subtestQuestions.size}"
                    } else {
                        "${subtestQuestions.size} soal"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextSecondary,
                )
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp),
            ) {
                items(subtestQuestions, key = { it.questionId }) { question ->
                    val globalIndex = questions.indexOfFirst { it.questionId == question.questionId }
                    val isCurrent = globalIndex == currentIndex
                    val isAnswered = TryoutAnswerEvaluator.isAnswered(question.type, answers[question.questionId])
                    val shape = RoundedCornerShape(13.dp)
                    TactileSurface(
                        onClick = { if (globalIndex >= 0) onSelect(globalIndex) },
                        enabled = enabled && globalIndex >= 0,
                        modifier = Modifier.size(44.dp),
                        shape = shape,
                        color = when {
                            isCurrent -> accent
                            isAnswered -> AlteraPalette.IceBlue
                            else -> AlteraPalette.Surface
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = when {
                                isCurrent -> accent
                                isAnswered -> AlteraPalette.IceBlueBorder
                                else -> AlteraPalette.Border
                            },
                        ),
                        padding = PaddingValues(0.dp),
                    ) {
                        Text(
                            text = question.numberInSubtest.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isCurrent -> Color.White
                                isAnswered -> AlteraPalette.Primary
                                else -> AlteraPalette.TextPrimary
                            },
                            fontWeight = if (isCurrent || isAnswered) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                NumberLegendDot(color = AlteraPalette.IceBlue, borderColor = AlteraPalette.IceBlueBorder, label = "Dijawab")
                NumberLegendDot(color = accent, borderColor = accent, label = "Aktif")
                NumberLegendDot(color = AlteraPalette.Surface, borderColor = AlteraPalette.Border, label = "Belum")
            }
        }
    }
}

@Composable
private fun NumberLegendDot(color: Color, borderColor: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
                .border(1.dp, borderColor, RoundedCornerShape(4.dp)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AlteraPalette.TextSecondary,
        )
    }
}

@Composable
private fun ExamStimulusCard(
    stimulus: String,
    subtest: TryoutSubtest,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = AlteraPalette.Surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "STIMULUS / BACAAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = subtest.tint,
                    fontWeight = FontWeight.Bold,
                )
                TryoutPill(
                    text = subtest.code,
                    background = subtest.soft,
                    contentColor = subtest.tint,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AlteraPalette.Border),
            )
            RichMarkdownText(
                markdown = stimulus,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ExamQuestionCard(
    question: TryoutExamQuestion,
    subtest: TryoutSubtest,
    totalInSubtest: Int,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TryoutPill(
                    text = "${subtest.code} • Soal ${question.numberInSubtest}/$totalInSubtest",
                    background = subtest.soft,
                    contentColor = subtest.tint,
                )
                TryoutPill(
                    text = "Pilihan ganda",
                    background = AlteraPalette.IceBlue,
                    contentColor = AlteraPalette.Primary,
                )
            }

            RichMarkdownText(
                markdown = question.questionText,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ExamAnswerArea(
    question: TryoutExamQuestion,
    selectedAnswer: String?,
    enabled: Boolean,
    onAnswer: (String?, Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Pilih satu jawaban yang paling tepat.",
            style = MaterialTheme.typography.bodyMedium,
            color = AlteraPalette.TextSecondary,
            modifier = Modifier.padding(top = 2.dp),
        )
        TRYOUT_OPTION_KEYS.forEachIndexed { index, key ->
            val optionText = question.options.getOrNull(index).orEmpty()
            ExamOptionRow(
                key = key,
                text = optionText,
                selected = selectedAnswer?.trim()?.equals(key, ignoreCase = true) == true,
                enabled = enabled,
                onClick = { onAnswer(key, true) },
            )
        }
    }
}

@Composable
private fun ExamOptionRow(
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
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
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
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ExamBottomBar(
    canGoPrevious: Boolean,
    onPrevious: () -> Unit,
    primaryText: String,
    primaryEnabled: Boolean,
    onPrimary: () -> Unit,
    finishEnabled: Boolean,
    onFinish: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExamBottomButton(
                text = "Sebelumnya",
                onClick = onPrevious,
                enabled = canGoPrevious,
                modifier = Modifier.weight(1f),
                containerColor = AlteraPalette.Surface,
                contentColor = AlteraPalette.TextPrimary,
                borderColor = AlteraPalette.BorderStrong,
            )
            ExamBottomButton(
                text = primaryText,
                onClick = onPrimary,
                enabled = primaryEnabled,
                modifier = Modifier.weight(1f),
                containerColor = AlteraPalette.Primary,
                contentColor = Color.White,
                borderColor = AlteraPalette.PrimaryDark,
            )
            ExamBottomButton(
                text = "Akhiri Ujian",
                onClick = onFinish,
                enabled = finishEnabled,
                modifier = Modifier.weight(1.2f),
                containerColor = AlteraPalette.ErrorBg,
                contentColor = AlteraPalette.Error,
                borderColor = AlteraPalette.ErrorBorder,
            )
        }
    }
}

@Composable
private fun ExamBottomButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
) {
    val shape = RoundedCornerShape(14.dp)
    TactileSurface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = shape,
        color = if (enabled) containerColor else AlteraPalette.SurfaceAlt,
        contentColor = if (enabled) contentColor else AlteraPalette.TextSecondary,
        border = BorderStroke(1.dp, if (enabled) borderColor else AlteraPalette.Border),
        padding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) contentColor else AlteraPalette.TextSecondary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun ExamLoadingSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                SkeletonBlock(
                    modifier = Modifier.weight(1f),
                    height = 42.dp,
                    shape = RoundedCornerShape(12.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(7) {
                SkeletonBlock(
                    modifier = Modifier
                        .width(38.dp)
                        .height(38.dp),
                    shape = RoundedCornerShape(11.dp),
                )
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SkeletonBlock(Modifier.width(150.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
                    SkeletonBlock(Modifier.width(96.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
                }
                SkeletonBlock(Modifier.fillMaxWidth(), height = 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.9f), height = 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.72f), height = 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.48f), height = 14.dp)
            }
        }
        repeat(4) {
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBlock(Modifier.size(32.dp), height = 32.dp, shape = RoundedCornerShape(9.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.86f), height = 12.dp)
                        SkeletonBlock(Modifier.fillMaxWidth(0.58f), height = 12.dp)
                    }
                }
            }
        }
    }
}

private fun applyExamWindowMode(activity: Activity?) {
    val window = activity?.window ?: return
    WindowCompat.getInsetsController(window, window.decorView).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.statusBars())
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
