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
fun LearningMaterialScreen(
    onBack: () -> Unit,
    onStartQuiz: (String, LearningMode) -> Unit,
    vm: LearningMaterialViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()
    val m = state.material
    val cfg = state.subject

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AlteraBackButton(onClick = onBack)
            Column(Modifier.weight(1f)) {
                Text(cfg.name, style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                Text("Mode ${state.mode.label}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            }
        }

        if (state.loading || !state.isReady || m == null) {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GeneratingSkeletonCard()
                SkeletonLine(1f); SkeletonLine(0.9f); SkeletonLine(0.7f)
            }
            return
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Materi hari ini", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
                    Text(m.title, style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
                    Text(m.goal, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
                }
            }

            SectionCard("Penjelasan konsep") {
                RichMarkdownText(m.explanation)
            }

            SectionCard(m.exampleTitle) {
                Text("Soal contoh", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.Primary)
                RichMarkdownText(m.exampleQuestion)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().background(AlteraPalette.IceBlue, RoundedCornerShape(12.dp)).padding(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Penyelesaian", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                        RichMarkdownText(m.exampleSolution)
                    }
                }
            }

            SectionCard("Poin penting") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    m.keyPoints.forEach { point ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.padding(top = 6.dp).size(6.dp).background(AlteraPalette.Primary, RoundedCornerShape(99.dp)))
                            Box(Modifier.weight(1f)) { Text(point, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary) }
                        }
                    }
                }
            }

            SectionCard("Rangkuman") {
                Text(m.summary, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
            }

            Spacer(Modifier.height(4.dp))
            TactileSurface(
                onClick = {
                    vm.markRead()
                    onStartQuiz(cfg.id, state.mode)
                },
                shape = RoundedCornerShape(14.dp),
                color = AlteraPalette.Primary,
                border = null,
                padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Lanjut ke Latihan Soal", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            content()
        }
    }
}
