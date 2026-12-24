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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.richtext.RichMarkdownText

@Composable
private fun QuizHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AlteraBackButton(onClick = onBack)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
        }
    }
}

@Composable
fun LearningQuizScreen(
    onBack: () -> Unit,
    onFinished: (String, LearningMode) -> Unit,
    vm: LearningQuizViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()
    var showConfirm by remember { mutableStateOf(false) }
    if (state.loading) {
        Column(Modifier.fillMaxSize()) {
            QuizHeader(title = state.subject.name, subtitle = "Menyiapkan soal...", onBack = onBack)
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GeneratingSkeletonCard(); SkeletonLine(1f); SkeletonLine(0.8f)
            }
        }
        return
    }
    val q = state.questions.getOrNull(state.index) ?: run {
        Column(Modifier.fillMaxSize()) {
            QuizHeader(title = state.subject.name, subtitle = "Belum ada soal", onBack = onBack)
            Box(Modifier.padding(20.dp)) {
                Text("Belum ada soal untuk subtes ini.", color = AlteraPalette.TextSecondary)
            }
        }
        return
    }
    val total = state.questions.size
    val selected = state.answers[q.id]
    val answered = state.answers.values.count { it != null }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Akhiri latihan?") },
            text = { Text("Kamu sudah menjawab $answered dari $total soal. ${total - answered} soal belum dijawab. Kamu yakin ingin mengakhiri latihan ini?") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    vm.submit()
                    onFinished(state.subject.id, state.mode)
                }) { Text("Akhiri", color = AlteraPalette.Primary) }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Lanjutkan") } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        QuizHeader(
            title = state.subject.name,
            subtitle = "Mode ${state.mode.label} • Soal ${state.index + 1} dari $total",
            onBack = onBack,
        )

        LinearProgressIndicator(
            progress = { (state.index + 1).toFloat() / total.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(6.dp).clip(RoundedCornerShape(99.dp)),
            color = AlteraPalette.Primary,
            trackColor = AlteraPalette.IceBlue,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(state.questions) { i, item ->
                val isCurrent = i == state.index
                val isAnswered = state.answers[item.id] != null
                val bg = when {
                    isCurrent -> AlteraPalette.Primary
                    isAnswered -> AlteraPalette.IceBlue
                    else -> AlteraPalette.Surface
                }
                val fg = when {
                    isCurrent -> Color.White
                    isAnswered -> AlteraPalette.Primary
                    else -> AlteraPalette.TextSecondary
                }
                TactileSurface(
                    onClick = { vm.goTo(i) },
                    shape = CircleShape,
                    color = bg,
                    border = BorderStroke(1.dp, if (isCurrent) AlteraPalette.Primary else if (isAnswered) AlteraPalette.IceBlueBorder else AlteraPalette.Border),
                    padding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pertanyaan ${state.index + 1}", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
                    RichMarkdownText(q.text)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                q.options.forEachIndexed { idx, option ->
                    val isSelected = selected == idx
                    TactileSurface(
                        onClick = { vm.select(idx) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) AlteraPalette.IceBlue else AlteraPalette.Surface,
                        border = BorderStroke(1.dp, if (isSelected) AlteraPalette.Primary else AlteraPalette.Border),
                        padding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.size(28.dp).background(if (isSelected) AlteraPalette.Primary else Color(0xFFF8FAFC), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(('A' + idx).toString(), style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color.White else AlteraPalette.TextSecondary, fontWeight = FontWeight.SemiBold)
                            }
                            Box(Modifier.weight(1f).padding(top = 2.dp)) {
                                RichMarkdownText(option)
                            }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TactileSurface(
                onClick = { vm.prev() },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, AlteraPalette.Border),
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f),
            ) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Sebelumnya", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextSecondary) } }

            if (state.index < total - 1) {
                TactileSurface(
                    onClick = { vm.next() },
                    shape = RoundedCornerShape(12.dp),
                    color = AlteraPalette.Primary,
                    border = null,
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                ) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Berikutnya", style = MaterialTheme.typography.labelLarge, color = Color.White) } }
            } else {
                TactileSurface(
                    onClick = { showConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    color = AlteraPalette.Primary,
                    border = null,
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f),
                ) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Akhiri Latihan", style = MaterialTheme.typography.labelLarge, color = Color.White) } }
            }
        }
    }
}
