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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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

@Composable
fun LearningModeScreen(
    onBack: () -> Unit,
    onOpenMaterial: (String, LearningMode) -> Unit,
    vm: LearningModeViewModel = hiltViewModel(),
) {
    val state by vm.ui.collectAsState()
    LaunchedEffect(Unit) { vm.refresh() }
    val cfg = state.subject

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AlteraBackButton(onClick = onBack)
            Column(Modifier.weight(1f)) {
                Text(cfg.name, style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
                Text("${cfg.code} • ${cfg.questionCount} soal • ${cfg.durationMinutes} menit", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pilih mode belajar", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                Text("Pilih cara belajar yang paling cocok untukmu hari ini. Jumlah soal tetap sama untuk kedua mode.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            }
        }

        ModeCard(
            title = LearningMode.FUNDAMENTAL.label,
            desc = LearningMode.FUNDAMENTAL.desc,
            icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = AlteraPalette.Primary) },
            accent = AlteraPalette.Primary,
            soft = AlteraPalette.IceBlue,
            badge = if (state.fundamentalRead) "Materi sudah dibaca" else "Cocok untuk pemula",
            enabled = state.status != GenerationStatus.SEDANG_DIBUAT && state.status != GenerationStatus.MENUNGGU,
            status = state.status,
            onClick = { onOpenMaterial(cfg.id, LearningMode.FUNDAMENTAL) }
        )

        ModeCard(
            title = LearningMode.AKSELERASI.label,
            desc = LearningMode.AKSELERASI.desc,
            icon = { Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFFD97706)) },
            accent = Color(0xFFD97706),
            soft = Color(0xFFFFF6DB),
            badge = if (state.accelerationRead) "Materi sudah dibaca" else "Fokus strategi & tantangan",
            enabled = state.status != GenerationStatus.SEDANG_DIBUAT && state.status != GenerationStatus.MENUNGGU,
            status = state.status,
            onClick = { onOpenMaterial(cfg.id, LearningMode.AKSELERASI) }
        )

        if (state.status == GenerationStatus.SEDANG_DIBUAT || state.status == GenerationStatus.MENUNGGU || state.status == GenerationStatus.VALIDASI) {
            GeneratingSkeletonCard()
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    desc: String,
    icon: @Composable () -> Unit,
    accent: Color,
    soft: Color,
    badge: String,
    enabled: Boolean,
    status: GenerationStatus,
    onClick: () -> Unit,
) {
    TactileSurface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(20.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.25f) else AlteraPalette.Border),
        padding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).background(soft, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { icon() }
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(badge, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            Text(desc, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            if (!enabled) {
                Text("Materi sedang disiapkan. Kamu bisa masuk setelah status siap.", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.Warning)
            }
        }
    }
}

@Composable
fun GeneratingSkeletonCard() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sedang disiapkan oleh Asisten AI", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
            Text("Asisten AI sedang menyusun materi dan latihan untuk sesi belajarmu hari ini. Tunggu sebentar, ya.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            SkeletonLine(0.6f)
            SkeletonLine(1f)
            SkeletonLine(0.92f)
            SkeletonLine(0.75f)
        }
    }
}

@Composable
fun SkeletonLine(fraction: Float) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sk")
    val x by transition.animateFloat(
        initialValue = -300f, targetValue = 900f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.LinearEasing)),
        label = "skx"
    )
    val brush = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Color(0xFFE9EEF5), Color(0xFFF7F9FC), Color(0xFFE9EEF5)),
        start = androidx.compose.ui.geometry.Offset(x, 0f),
        end = androidx.compose.ui.geometry.Offset(x + 260f, 260f)
    )
    Box(Modifier.fillMaxWidth(fraction).height(12.dp).background(brush, RoundedCornerShape(8.dp)))
}
