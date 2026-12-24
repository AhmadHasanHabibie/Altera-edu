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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberShimmerBrush
import altera.edu.app.feature.habits.data.HabitQuestionEntity

internal val HABIT_OPTION_KEYS = listOf("A", "B", "C", "D", "E")

internal data class StatusPillStyle(
    val text: String,
    val background: Color,
    val contentColor: Color,
)

internal fun HabitQuestionEntity.optionText(key: String): String = when (key) {
    "A" -> optionA
    "B" -> optionB
    "C" -> optionC
    "D" -> optionD
    "E" -> optionE
    else -> ""
}

@Composable
fun HabitTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlteraBackButton(onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AlteraPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AlteraPalette.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun HabitStatusPill(
    text: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun HabitMessageBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    if (message.isNullOrBlank()) return
    val background = if (isError) AlteraPalette.ErrorBg else AlteraPalette.IceBlue
    val border = if (isError) AlteraPalette.ErrorBorder else AlteraPalette.IceBlueBorder
    val content = if (isError) AlteraPalette.Error else AlteraPalette.TextPrimary
    val icon = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Info
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .border(1.dp, border, shape)
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isError) AlteraPalette.Error else AlteraPalette.Primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = content,
            modifier = Modifier.weight(1f),
        )
        TactileSurface(
            onClick = onDismiss,
            shape = CircleShape,
            color = Color.Transparent,
            border = null,
            padding = PaddingValues(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Tutup pesan",
                tint = if (isError) AlteraPalette.Error else AlteraPalette.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun HabitCategorySkeleton(modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(rememberShimmerBrush()),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.45f), height = 16.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.85f), height = 12.dp)
                }
                Spacer(Modifier.width(12.dp))
                SkeletonBlock(Modifier.width(72.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
            }
            SkeletonBlock(Modifier.fillMaxWidth(0.38f), height = 11.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.9f), height = 12.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.72f), height = 12.dp)
            SkeletonBlock(
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
                shape = RoundedCornerShape(14.dp),
            )
        }
    }
}

@Composable
fun HabitStreakSkeleton(modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.35f), height = 12.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.5f), height = 26.dp)
                }
                SkeletonBlock(Modifier.width(78.dp), height = 38.dp, shape = RoundedCornerShape(12.dp))
            }
            SkeletonBlock(Modifier.fillMaxWidth(), height = 8.dp, shape = RoundedCornerShape(999.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.7f), height = 12.dp)
        }
    }
}

@Composable
fun HabitErrorPanel(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Data Habits belum bisa dimuat",
                style = MaterialTheme.typography.titleSmall,
                color = AlteraPalette.TextPrimary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AlteraPalette.TextSecondary,
            )
            Box(Modifier.height(2.dp))
            altera.edu.app.core.ui.PrimaryActionButton(
                text = "Coba Lagi",
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
