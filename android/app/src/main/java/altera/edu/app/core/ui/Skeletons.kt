package altera.edu.app.core.ui

import altera.edu.app.core.ui.InlineLoading
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraPalette

@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerX",
    )
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFFE2E8F0),
            Color(0xFFDBEAFE),
            Color(0xFFE2E8F0),
        ),
        start = Offset(x, 0f),
        end = Offset(x + 500f, 300f),
    )
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    shape: RoundedCornerShape = RoundedCornerShape(8.dp),
) {
    val brush = rememberShimmerBrush()
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun AiThinkingIndicator(modifier: Modifier = Modifier, label: String = "Menyusun jawaban...") {
    val transition = rememberInfiniteTransition(label = "pulse")
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.height(20.dp)
        ) {
            repeat(3) { index ->
                val h by transition.animateFloat(
                    initialValue = 6f,
                    targetValue = 18f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(500, delayMillis = index * 120, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "bar$index",
                )
                Box(
                    Modifier
                        .width(4.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AlteraPalette.Primary)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
    }
}

@Composable
fun AiResponseSkeletonLoader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AlteraPalette.Surface)
            .border(1.dp, AlteraPalette.BorderStrong, RoundedCornerShape(16.dp))
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(140.dp)
                    .background(AlteraPalette.Primary)
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AiThinkingIndicator()
                Spacer(Modifier.height(2.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.92f))
                SkeletonBlock(Modifier.fillMaxWidth(0.85f))
                SkeletonBlock(Modifier.fillMaxWidth(0.68f))
                SkeletonBlock(Modifier.fillMaxWidth(0.45f))
            }
        }
    }
}

@Composable
fun ScreenSkeletonPlaceholder(
    modifier: Modifier = Modifier,
    lines: Int = 4,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth(0.55f), height = 18.dp)
        Spacer(Modifier.height(4.dp))
        repeat(lines) { i ->
            val w = when (i % 4) { 0 -> 0.95f; 1 -> 0.82f; 2 -> 0.7f; else -> 0.5f }
            SkeletonBlock(Modifier.fillMaxWidth(w))
        }
    }
}

@Composable
fun DailySubtestCardSkeleton(modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AlteraPalette.Surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, AlteraPalette.Border)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(rememberShimmerBrush()))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.fillMaxWidth(0.35f), height = 14.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.75f), height = 16.dp)
                SkeletonBlock(Modifier.fillMaxWidth(0.9f), height = 12.dp)
            }
        }
    }
}

@Composable
fun InlineLoading(
    label: String = "Memuat...",
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val transition = rememberInfiniteTransition(label = "inlinePulse")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(16.dp)) {
            repeat(3) { index ->
                val h by transition.animateFloat(
                    initialValue = 4f, targetValue = 14f,
                    animationSpec = infiniteRepeatable(tween(450, delayMillis = index * 100, easing = LinearEasing), RepeatMode.Reverse),
                    label = "il$index",
                )
                Box(Modifier.width(3.dp).height(h.dp).clip(RoundedCornerShape(2.dp)).background(AlteraPalette.Primary))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
    }
}
