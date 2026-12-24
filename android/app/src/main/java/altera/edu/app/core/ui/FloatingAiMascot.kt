package altera.edu.app.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import altera.edu.app.R
import altera.edu.app.core.designsystem.AlteraPalette
import kotlin.math.roundToInt

/**
 * Global ALTERA AI Assistant mascot. Extracted from the Dashboard floating
 * button so Dashboard and Learning share the exact same visual, image and
 * interaction, and made draggable within the available overlay bounds.
 */
@Composable
fun FloatingAiMascot(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Tanya AI Tutor",
    bottomPadding: Dp = 18.dp,
    endPadding: Dp = 20.dp,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val endPx = with(density) { endPadding.toPx() }
        val bottomPx = with(density) { bottomPadding.toPx() }

        var elementSize by remember { mutableStateOf(IntSize.Zero) }
        var dragOffset by remember { mutableStateOf<Offset?>(null) }

        val defaultOffset = remember(maxWidthPx, maxHeightPx, elementSize) {
            Offset(
                x = (maxWidthPx - endPx - elementSize.width).coerceAtLeast(0f),
                y = (maxHeightPx - bottomPx - elementSize.height).coerceAtLeast(0f),
            )
        }
        val maxX = (maxWidthPx - elementSize.width).coerceAtLeast(0f)
        val maxY = (maxHeightPx - elementSize.height).coerceAtLeast(0f)
        val current = dragOffset ?: defaultOffset

        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "mascotScale",
        )

        Column(
            modifier = Modifier
                .offset {
                    IntOffset(
                        current.x.coerceIn(0f, maxX).roundToInt(),
                        current.y.coerceIn(0f, maxY).roundToInt(),
                    )
                }
                .onSizeChanged { elementSize = it }
                .pointerInput(maxX, maxY, defaultOffset, elementSize) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val base = dragOffset ?: defaultOffset
                        dragOffset = Offset(
                            (base.x + dragAmount.x).coerceIn(0f, maxX),
                            (base.y + dragAmount.y).coerceIn(0f, maxY),
                        )
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (elementSize == IntSize.Zero) 0f else 1f
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AlteraPalette.Surface,
                border = BorderStroke(1.dp, AlteraPalette.Border),
                shadowElevation = 2.dp,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDCE8FA)),
                shadowElevation = 8.dp,
                modifier = Modifier.size(72.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.altera_logo_tutor_ai),
                    contentDescription = "Buka Tutor AI",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}
