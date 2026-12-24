package altera.edu.app.feature.dailylearning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.ScreenSkeletonPlaceholder
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberShimmerBrush

/**
 * Skeleton that mirrors the real Learning detail layout (info card + content
 * cards) so the screen never flashes an empty "no material" message while Room
 * is being checked or AI is generating.
 */
@Composable
fun LearningDetailSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(rememberShimmerBrush())
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.35f), height = 16.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.7f))
                }
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(rememberShimmerBrush())
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBlock(Modifier.fillMaxWidth(0.4f))
                        SkeletonBlock(Modifier.fillMaxWidth(0.65f))
                    }
                }
                SkeletonBlock(Modifier.fillMaxWidth(0.9f))
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScreenSkeletonPlaceholder(lines = 5)
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ScreenSkeletonPlaceholder(lines = 4)
            }
        }
    }
}

@Composable
fun LearningRetryFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TactileSurface(
        onClick = onClick,
        shape = CircleShape,
        color = AlteraPalette.Primary,
        border = null,
        padding = PaddingValues(16.dp),
        modifier = modifier
            .shadow(8.dp, CircleShape)
            .size(56.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Coba lagi",
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}
