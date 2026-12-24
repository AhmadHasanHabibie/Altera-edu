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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun LearningResultScreen(
    onBack: () -> Unit,
    onRetry: (String, LearningMode) -> Unit,
    vm: LearningResultViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()
    val result = state.result

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AlteraBackButton(onClick = onBack)
            Column(Modifier.weight(1f)) {
                Text("Hasil Latihan", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                Text("${state.subject.name} • ${state.mode.label}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            }
        }

        if (result == null) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Hasil belum tersedia.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
            }
            return
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ringkasan hasil", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                    Text("${result.percent}%", style = MaterialTheme.typography.headlineMedium, color = AlteraPalette.Primary, fontWeight = FontWeight.SemiBold)
                    Text("Nilai estimasi internal ALTERA (bukan IRT resmi).", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatBox("Benar", result.correct.toString(), AlteraPalette.SuccessBg, AlteraPalette.Success, Modifier.weight(1f))
                        StatBox("Salah", result.wrong.toString(), AlteraPalette.ErrorBg, AlteraPalette.Error, Modifier.weight(1f))
                        StatBox("Kosong", result.unanswered.toString(), Color(0xFFF1F5F9), AlteraPalette.TextSecondary, Modifier.weight(1f))
                    }
                    Text("Terjawab ${result.correct + result.wrong}/${result.total} soal • Durasi ${result.durationSeconds / 60} menit ${result.durationSeconds % 60} detik", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }

            Text("Pembahasan", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)

            state.questions.forEach { q ->
                val answer = result.answers.firstOrNull { it.questionId == q.id }?.selectedIndex
                val status = when (answer) {
                    null -> "Kosong"
                    q.correctIndex -> "Benar"
                    else -> "Salah"
                }
                val (bg, fg) = when (status) {
                    "Benar" -> AlteraPalette.SuccessBg to AlteraPalette.Success
                    "Salah" -> AlteraPalette.ErrorBg to AlteraPalette.Error
                    else -> Color(0xFFF1F5F9) to AlteraPalette.TextSecondary
                }
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Soal ${q.number}", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                                Text(status, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        RichMarkdownText(q.text)
                        Text("Jawaban kamu: ${answer?.let { ('A' + it).toString() } ?: "-"}", style = MaterialTheme.typography.bodySmall, color = fg)
                        Text("Jawaban benar: ${('A' + q.correctIndex)}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Success)
                        Box(Modifier.fillMaxWidth().background(AlteraPalette.IceBlue, RoundedCornerShape(12.dp)).padding(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Pembahasan", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                                RichMarkdownText(q.explanation)
                            }
                        }
                    }
                }
            }

            TactileSurface(
                onClick = { onRetry(state.subject.id, state.mode) },
                shape = RoundedCornerShape(14.dp),
                color = AlteraPalette.Primary,
                border = null,
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Ulangi Latihan", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = bg) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}
