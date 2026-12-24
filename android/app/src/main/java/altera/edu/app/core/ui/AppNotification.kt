package altera.edu.app.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraIcons
import altera.edu.app.core.designsystem.AlteraPalette
import kotlinx.coroutines.delay
import java.util.UUID

enum class AppNotificationType { INFO, SUCCESS, ERROR, WARNING }

data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val type: AppNotificationType = AppNotificationType.INFO,
    val durationMs: Long = 3000L,
)

@Stable
class AppNotificationController {
    var current by mutableStateOf<AppNotification?>(null)
        private set

    fun show(message: String, type: AppNotificationType = AppNotificationType.INFO, durationMs: Long = 3000L) {
        if (message.isBlank()) return
        current = AppNotification(message = message, type = type, durationMs = durationMs)
    }

    fun info(message: String) = show(message, AppNotificationType.INFO)
    fun success(message: String) = show(message, AppNotificationType.SUCCESS)
    fun error(message: String) = show(message, AppNotificationType.ERROR)
    fun warning(message: String) = show(message, AppNotificationType.WARNING)
    fun dismiss() { current = null }
}

@Composable
fun rememberAppNotificationController(): AppNotificationController = remember { AppNotificationController() }

@Composable
fun CustomFloatingBanner(
    controller: AppNotificationController,
    modifier: Modifier = Modifier,
) {
    val notification = controller.current
    val visibleState = remember { MutableTransitionState(false) }
    var displayed by remember { mutableStateOf<AppNotification?>(null) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(notification?.id) {
        if (notification != null) {
            displayed = notification
            visibleState.targetState = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            delay(notification.durationMs)
            if (controller.current?.id == notification.id) visibleState.targetState = false
        } else {
            visibleState.targetState = false
        }
    }
    LaunchedEffect(visibleState.currentState, visibleState.targetState) {
        if (!visibleState.currentState && !visibleState.targetState) {
            if (controller.current?.id == displayed?.id) controller.dismiss()
            displayed = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically(initialOffsetY = { -it - 40 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it - 40 }) + fadeOut(),
        ) {
            val item = displayed ?: return@AnimatedVisibility
            val accent = when (item.type) {
                AppNotificationType.INFO -> AlteraPalette.Primary
                AppNotificationType.SUCCESS -> AlteraPalette.Success
                AppNotificationType.ERROR -> AlteraPalette.Error
                AppNotificationType.WARNING -> AlteraPalette.Warning
            }
            val badgeBg = when (item.type) {
                AppNotificationType.INFO -> AlteraPalette.IceBlue
                AppNotificationType.SUCCESS -> AlteraPalette.SuccessBg
                AppNotificationType.ERROR -> AlteraPalette.ErrorBg
                AppNotificationType.WARNING -> AlteraPalette.WarningBg
            }
            val icon = when (item.type) {
                AppNotificationType.INFO -> AlteraIcons.Brand
                AppNotificationType.SUCCESS -> AlteraIcons.Brand
                AppNotificationType.ERROR -> AlteraIcons.Brand
                AppNotificationType.WARNING -> AlteraIcons.Brand
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(14.dp), clip = false)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AlteraPalette.Surface)
                    .border(1.dp, AlteraPalette.BorderStrong, RoundedCornerShape(14.dp))
                    .pointerInput(item.id) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -12f) visibleState.targetState = false
                        }
                    }
                    .padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(4.dp)
                        .size(width = 4.dp, height = 56.dp)
                        .background(accent)
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(1.dp, accent.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.Center) {
                    Text(
                        text = item.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                }
            }
        }
    }
}
