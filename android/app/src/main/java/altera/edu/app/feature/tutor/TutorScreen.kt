package altera.edu.app.feature.tutor

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.R
import altera.edu.app.core.database.entity.ChatMessageEntity
import altera.edu.app.core.database.entity.ChatSessionSummary
import altera.edu.app.core.designsystem.AlteraIcons
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.AiResponseSkeletonLoader
import altera.edu.app.core.ui.AlteraBackButton
import altera.edu.app.core.ui.AppNotificationType
import altera.edu.app.core.ui.CustomFloatingBanner
import altera.edu.app.core.ui.InlineLoading
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberAppNotificationController
import altera.edu.app.core.ui.rememberDownsampledBitmap
import altera.edu.app.core.ui.richtext.RichMarkdownText
import altera.edu.app.data.repository.ChatAttachment
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun sourceModeLabel(mode: String?): String = if (mode == null) "ALTERA" else "ALTERA"

private val chatAttachmentsJson = Json { ignoreUnknownKeys = true }

private fun LazyListState.isAtBottom(): Boolean {
    val info = layoutInfo
    val lastIndex = info.totalItemsCount - 1
    if (lastIndex < 0) return true
    val last = info.visibleItemsInfo.firstOrNull { it.index == lastIndex } ?: return false
    return last.offset + last.size <= info.viewportEndOffset
}

private suspend fun LazyListState.scrollToLatest(animated: Boolean) {
    val info = layoutInfo
    if (info.totalItemsCount == 0) return
    val lastIndex = info.totalItemsCount - 1
    val lastVisible = info.visibleItemsInfo.lastOrNull()?.takeIf { it.index == lastIndex }
    if (lastVisible != null) {
        val overflow = lastVisible.offset + lastVisible.size - info.viewportEndOffset
        if (overflow > 0) {
            if (animated) animateScrollBy(overflow.toFloat()) else scrollBy(overflow.toFloat())
        }
        return
    }
    if (animated) animateScrollToItem(lastIndex) else scrollToItem(lastIndex)
    withFrameNanos { }
    val settled = layoutInfo
    val visible = settled.visibleItemsInfo.firstOrNull { it.index == lastIndex } ?: return
    val overflow = visible.offset + visible.size - settled.viewportEndOffset
    if (overflow > 0) {
        if (animated) animateScrollBy(overflow.toFloat()) else scrollBy(overflow.toFloat())
    }
}

@Composable
fun TutorScreen(
    onBack: () -> Unit,
    onClearLearningContext: () -> Unit = {},
    vm: TutorViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    val listState = rememberLazyListState()
    val notify = rememberAppNotificationController()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var stickToBottom by remember { mutableStateOf(true) }
    var observedReady by remember { mutableStateOf(false) }
    var observedSessionId by remember { mutableStateOf<String?>(null) }
    var observedMessageCount by remember { mutableStateOf(0) }
    var showNewChatConfirm by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ChatSessionSummary?>(null) }
    var inputFocused by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun dismissInputFocus() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        if (uris.isNotEmpty()) vm.addImages(uris)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) vm.addImages(listOf(uri))
        pendingCameraUri = null
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.addFiles(uris)
    }

    BackHandler(enabled = showHistory || pendingDelete != null) {
        if (pendingDelete != null) pendingDelete = null else showHistory = false
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) stickToBottom = listState.isAtBottom()
            }
    }

    LaunchedEffect(listState) {
        var previousHeight = 0
        snapshotFlow { listState.layoutInfo.viewportSize.height }
            .distinctUntilChanged()
            .collect { height ->
                if (height > 0) {
                    if (previousHeight > 0 && height < previousHeight && stickToBottom) {
                        listState.scrollToLatest(animated = false)
                    }
                    previousHeight = height
                }
            }
    }

    val lastMessage = state.messages.lastOrNull()
    LaunchedEffect(
        state.loading,
        state.sessionId,
        state.messages.size,
        lastMessage?.id,
        lastMessage?.content?.length,
        state.sending,
    ) {
        if (state.loading) return@LaunchedEffect
        val firstReady = !observedReady
        val sessionChanged = observedReady && state.sessionId != observedSessionId
        val messageAdded = state.messages.size > observedMessageCount
        observedReady = true
        observedSessionId = state.sessionId
        observedMessageCount = state.messages.size
        if (state.messages.isEmpty() && !state.sending) {
            if (firstReady || sessionChanged) stickToBottom = true
            return@LaunchedEffect
        }
        when {
            firstReady || sessionChanged -> {
                stickToBottom = true
                withFrameNanos { }
                listState.scrollToLatest(animated = false)
            }
            stickToBottom -> {
                withFrameNanos { }
                listState.scrollToLatest(animated = messageAdded)
            }
        }
    }
    LaunchedEffect(state.message) { state.message?.let { notify.show(it, AppNotificationType.WARNING) } }

    Box(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(AlteraPalette.Surface).border(1.dp, AlteraPalette.Border).padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlteraBackButton(onClick = { onClearLearningContext(); onBack() })
                    Spacer(Modifier.width(6.dp))
                    TutorLogoBadge(size = 34.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tutor AI", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                        Text(state.documentTitle ?: "Obrolan belajar lokal di perangkat ini", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TactileSurface(
                        onClick = {
                            dismissInputFocus()
                            showHistory = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showHistory) AlteraPalette.IceBlue else AlteraPalette.SurfaceAlt,
                        border = BorderStroke(1.dp, if (showHistory) AlteraPalette.IceBlueBorder else AlteraPalette.Border),
                        padding = PaddingValues(8.dp),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Riwayat percakapan", tint = AlteraPalette.Primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    TactileSurface(
                        onClick = {
                            dismissInputFocus()
                            showNewChatConfirm = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = AlteraPalette.IceBlue,
                        border = BorderStroke(1.dp, AlteraPalette.IceBlueBorder),
                        padding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(AlteraIcons.NewChat, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sesi baru", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary, maxLines = 1)
                        }
                    }
                }

                if (!state.online) {
                    Box(Modifier.fillMaxWidth().background(AlteraPalette.WarningBg).border(1.dp, AlteraPalette.WarningBorder).padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text("Kamu lagi offline. Tutor AI butuh internet, tapi riwayat chat tetap bisa dibaca.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
                    }
                }

                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
                    if (state.loading) {
                        item { InlineLoading("Memuat percakapan...") }
                    } else if (state.messages.isEmpty() && !state.sending) {
                        item { EmptyTutorCard(state.documentTitle) }
                    }
                    items(state.messages, key = { it.id }) { message ->
                        MessageBubble(message = message, onCopy = {
                            clipboard.setText(AnnotatedString(message.content))
                            notify.show("Jawaban disalin", AppNotificationType.SUCCESS)
                        })
                    }
                    if (state.sending) {
                        item {
                            AiResponseSkeletonLoader(Modifier.fillMaxWidth())
                        }
                    }
                }

                if (state.pendingImages.isNotEmpty() || state.pendingDocs.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).background(AlteraPalette.Surface).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.pendingImages.forEach { img ->
                            Box(Modifier.size(72.dp)) {
                                val bmp = rememberDownsampledBitmap(img.localPreviewPath, maxSizePx = 256)
                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).border(1.dp, AlteraPalette.Border, RoundedCornerShape(10.dp)).background(AlteraPalette.SurfaceAlt)) {
                                    if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Lampiran gambar", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                TactileSurface(onClick = { vm.removePendingImage(img.localPreviewPath) }, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp), shape = RoundedCornerShape(8.dp), color = AlteraPalette.Surface, border = BorderStroke(1.dp, AlteraPalette.BorderStrong), padding = PaddingValues(2.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus gambar", tint = AlteraPalette.Error, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        state.pendingDocs.forEach { doc ->
                            Box(Modifier.height(72.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, AlteraPalette.Border, RoundedCornerShape(10.dp)).background(AlteraPalette.SurfaceAlt).padding(start = 10.dp, end = 28.dp, top = 10.dp, bottom = 10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(doc.meta.displayName.take(22), style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextPrimary, maxLines = 1)
                                    Text(doc.meta.mimeType.substringAfterLast('/').uppercase(), style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                                }
                                TactileSurface(onClick = { vm.removePendingDoc(doc.meta.localPath) }, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp), shape = RoundedCornerShape(8.dp), color = AlteraPalette.Surface, border = BorderStroke(1.dp, AlteraPalette.BorderStrong), padding = PaddingValues(2.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus file", tint = AlteraPalette.Error, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                Column(Modifier.fillMaxWidth().background(AlteraPalette.Surface).border(1.dp, AlteraPalette.Border).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TactileSurface(onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, shape = RoundedCornerShape(10.dp), color = AlteraPalette.SurfaceAlt, border = BorderStroke(1.dp, AlteraPalette.Border), padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) { Text("Galeri", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextPrimary) }
                        TactileSurface(onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(dir, "cam_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        }, shape = RoundedCornerShape(10.dp), color = AlteraPalette.SurfaceAlt, border = BorderStroke(1.dp, AlteraPalette.Border), padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) { Text("Kamera", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextPrimary) }
                        TactileSurface(onClick = { fileLauncher.launch(arrayOf("application/pdf", "text/plain", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/jpeg", "image/png")) }, shape = RoundedCornerShape(10.dp), color = AlteraPalette.SurfaceAlt, border = BorderStroke(1.dp, AlteraPalette.Border), padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) { Text("File", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextPrimary) }
                        if (state.pendingImages.isNotEmpty() || state.pendingDocs.isNotEmpty()) {
                            Text("${state.pendingImages.size + state.pendingDocs.size} lampiran", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary, modifier = Modifier.align(Alignment.CenterVertically))
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val borderColor = if (inputFocused) AlteraPalette.Primary else AlteraPalette.BorderStrong
                        val borderW = if (inputFocused) 1.5.dp else 1.dp
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(AlteraPalette.Background).border(borderW, borderColor, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                            if (state.input.isBlank()) Text(if (state.pendingImages.isEmpty() && state.pendingDocs.isEmpty()) "Tanya apa saja..." else "Tulis pertanyaan tentang lampiran (opsional)...", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
                            BasicTextField(value = state.input, onValueChange = vm::updateInput, modifier = Modifier.fillMaxWidth().onFocusChanged { inputFocused = it.isFocused }, textStyle = MaterialTheme.typography.bodyMedium.copy(color = AlteraPalette.TextPrimary), cursorBrush = SolidColor(AlteraPalette.Primary), maxLines = 5, enabled = !state.sending)
                        }
                        val canSend = state.online && !state.sending && (state.input.isNotBlank() || state.pendingImages.isNotEmpty() || state.pendingDocs.isNotEmpty())
                        TactileSurface(onClick = { if (canSend) { stickToBottom = true; vm.send() } }, enabled = canSend, shape = RoundedCornerShape(14.dp), color = if (canSend) AlteraPalette.Primary else AlteraPalette.Border, border = BorderStroke(1.dp, if (canSend) AlteraPalette.PrimaryDark else AlteraPalette.BorderStrong), haptic = HapticFeedbackType.LongPress, padding = PaddingValues(12.dp)) {
                            Icon(AlteraIcons.Send, contentDescription = "Kirim", tint = if (canSend) Color.White else AlteraPalette.TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showHistory,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(120)),
                modifier = Modifier.matchParentSize(),
            ) {
                Box(
                    Modifier.fillMaxSize().background(Color(0x661E293B)).clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showHistory = false },
                    )
                )
            }

            AnimatedVisibility(
                visible = showHistory,
                enter = slideInVertically(tween(220)) { it } + fadeIn(tween(160)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            ) {
                HistoryPanel(
                    sessions = state.sessions,
                    hasMore = state.sessionsHasMore,
                    currentSessionId = state.sessionId,
                    onOpen = { id ->
                        dismissInputFocus()
                        stickToBottom = true
                        showHistory = false
                        vm.openSession(id)
                    },
                    onDelete = { summary -> pendingDelete = summary },
                    onLoadMore = vm::loadMoreSessions,
                    onClose = { showHistory = false },
                )
            }

            ConfirmDialog(
                visible = showNewChatConfirm,
                title = "Mulai sesi baru?",
                body = "Riwayat percakapan di layar ini akan dipisah ke sesi baru di perangkat ini. Riwayat lama tetap tersimpan lokal.",
                confirmText = "Mulai baru",
                onDismiss = { showNewChatConfirm = false },
                onConfirm = {
                    dismissInputFocus()
                    stickToBottom = true
                    showNewChatConfirm = false
                    vm.startNewSession()
                    notify.show("Sesi baru siap", AppNotificationType.INFO)
                },
            )

            ConfirmDialog(
                visible = pendingDelete != null,
                title = "Hapus sesi?",
                body = "Sesi ini beserta seluruh pesannya akan dihapus permanen dari perangkat ini.",
                confirmText = "Hapus",
                destructive = true,
                onDismiss = { pendingDelete = null },
                onConfirm = {
                    val target = pendingDelete
                    pendingDelete = null
                    if (target != null) {
                        vm.deleteSession(target.session.id)
                        notify.show("Sesi dihapus", AppNotificationType.INFO)
                    }
                },
            )

            CustomFloatingBanner(controller = notify, modifier = Modifier.align(Alignment.TopCenter))
        }
}

@Composable
private fun TutorLogoBadge(modifier: Modifier = Modifier, size: Dp = 36.dp) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(Color.White).border(1.dp, AlteraPalette.IceBlueBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.altera_logo_tutor_ai),
            contentDescription = "Logo Tutor AI ALTERA",
            modifier = Modifier.fillMaxSize().padding(2.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun HistoryPanel(
    sessions: List<ChatSessionSummary>,
    hasMore: Boolean,
    currentSessionId: String?,
    onOpen: (String) -> Unit,
    onDelete: (ChatSessionSummary) -> Unit,
    onLoadMore: () -> Unit,
    onClose: () -> Unit,
) {
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Column(
        Modifier.fillMaxWidth().fillMaxHeight(0.72f).clip(shape).background(AlteraPalette.Surface).border(1.dp, AlteraPalette.Border, shape).padding(top = 10.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).size(width = 42.dp, height = 4.dp).clip(RoundedCornerShape(999.dp)).background(AlteraPalette.BorderStrong))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TutorLogoBadge(size = 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Riwayat percakapan", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                Text("${sessions.size} sesi tersimpan lokal", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            }
            TactileSurface(
                onClick = onClose,
                shape = CircleShape,
                color = AlteraPalette.SurfaceAlt,
                border = BorderStroke(1.dp, AlteraPalette.Border),
                padding = PaddingValues(8.dp),
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup riwayat", tint = AlteraPalette.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
        if (sessions.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada riwayat. Mulai percakapan baru nanti akan tersimpan otomatis di perangkat ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlteraPalette.TextSecondary,
                    modifier = Modifier.padding(horizontal = 28.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(sessions, key = { it.session.id }) { summary ->
                    HistoryRow(
                        summary = summary,
                        isCurrent = summary.session.id == currentSessionId,
                        onOpen = { onOpen(summary.session.id) },
                        onDelete = { onDelete(summary) },
                    )
                }
                if (hasMore) {
                    item {
                        TactileSurface(
                            onClick = onLoadMore,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.SurfaceAlt,
                            border = BorderStroke(1.dp, AlteraPalette.Border),
                            padding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text("Muat lebih banyak", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    summary: ChatSessionSummary,
    isCurrent: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val session = summary.session
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(if (isCurrent) AlteraPalette.IceBlue else AlteraPalette.SurfaceAlt)
            .border(1.dp, if (isCurrent) AlteraPalette.IceBlueBorder else AlteraPalette.Border, shape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    session.title.ifBlank { "Percakapan" },
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isCurrent) {
                    Text("Aktif", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.Primary)
                }
            }
            val preview = summary.lastMessagePreview?.replace('\n', ' ')?.trim().orEmpty()
            if (preview.isNotEmpty()) {
                Text(preview, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(formatSessionTime(session.updatedAt), style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
        }
        Spacer(Modifier.width(8.dp))
        TactileSurface(
            onClick = onDelete,
            shape = CircleShape,
            color = AlteraPalette.ErrorBg,
            border = BorderStroke(1.dp, AlteraPalette.ErrorBorder),
            padding = PaddingValues(7.dp),
            modifier = Modifier.size(32.dp),
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus sesi", tint = AlteraPalette.Error, modifier = Modifier.size(18.dp))
        }
    }
}

private fun formatSessionTime(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val dt = Instant.ofEpochMilli(millis).atZone(zone)
    val time = dt.format(DateTimeFormatter.ofPattern("HH:mm", Locale("id", "ID")))
    return when (dt.toLocalDate()) {
        LocalDate.now(zone) -> "Hari ini, $time"
        LocalDate.now(zone).minusDays(1) -> "Kemarin, $time"
        else -> dt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("id", "ID")))
    }
}

@Composable
private fun EmptyTutorCard(documentTitle: String?) {
    Box(Modifier.fillMaxWidth().animateContentSize().clip(RoundedCornerShape(16.dp)).background(AlteraPalette.Surface).border(1.dp, AlteraPalette.Border, RoundedCornerShape(16.dp)).padding(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TutorLogoBadge(size = 48.dp)
            Text("Mulai ngobrol", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
            Text(if (documentTitle != null) "Tanya apa saja tentang materi \"$documentTitle\". Bisa juga kirim foto/file (PDF, TXT, DOCX)." else "Tanya apa saja, atau kirim foto/file (PDF, TXT, DOCX, JPG, PNG) buat dibahas bareng.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessageEntity, onCopy: () -> Unit) {
    val isUser = message.role == "user"
    val attachments = remember(message.attachmentsJson) { runCatching { chatAttachmentsJson.decodeFromString<List<ChatAttachment>>(message.attachmentsJson) }.getOrDefault(emptyList()) }
    Row(Modifier.fillMaxWidth().animateContentSize(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        val shape = RoundedCornerShape(16.dp)
        if (isUser) {
            Box(Modifier.fillMaxWidth(0.86f).clip(shape).background(AlteraPalette.IceBlue).border(1.dp, AlteraPalette.IceBlueBorder, shape).padding(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kamu", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
                    if (attachments.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            attachments.forEach { att ->
                                if (att.kind == "document") {
                                    Box(Modifier.height(56.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, AlteraPalette.IceBlueBorder, RoundedCornerShape(10.dp)).background(AlteraPalette.Surface).padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Column { Text(att.displayName.take(18), style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextPrimary, maxLines = 1); Text(att.mimeType.substringAfterLast('/').uppercase(), style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary) }
                                    }
                                } else {
                                    val bmp = rememberDownsampledBitmap(att.localPath, maxSizePx = 256)
                                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, AlteraPalette.IceBlueBorder, RoundedCornerShape(10.dp)).background(AlteraPalette.Surface)) {
                                        if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = "Gambar terkirim", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                }
                            }
                        }
                    }
                    if (message.content.isNotBlank()) Text(message.content, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
                }
            }
        } else {
            Box(Modifier.fillMaxWidth(0.94f).clip(shape).background(AlteraPalette.Surface).border(1.dp, AlteraPalette.BorderStrong, shape)) {
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.width(3.dp).height(120.dp).background(AlteraPalette.Primary))
                    Column(Modifier.padding(14.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.altera_logo_tutor_ai),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                contentScale = ContentScale.Fit,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(sourceModeLabel(message.sourceMode), style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary, modifier = Modifier.weight(1f))
                            TactileSurface(onClick = onCopy, shape = RoundedCornerShape(8.dp), color = AlteraPalette.SurfaceAlt, border = BorderStroke(1.dp, AlteraPalette.Border), haptic = HapticFeedbackType.LongPress, padding = PaddingValues(6.dp)) {
                                Icon(AlteraIcons.Copy, contentDescription = "Salin", tint = AlteraPalette.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        RichMarkdownText(message.content)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    visible: Boolean,
    title: String,
    body: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(120)),
    ) {
        Box(
            Modifier.fillMaxSize().background(AlteraPalette.TextPrimary.copy(alpha = 0.35f)).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.padding(24.dp).clip(RoundedCornerShape(18.dp)).background(AlteraPalette.Surface).border(1.dp, AlteraPalette.BorderStrong, RoundedCornerShape(18.dp)).clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ).padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TactileSurface(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = AlteraPalette.Surface, border = BorderStroke(1.dp, AlteraPalette.BorderStrong), padding = PaddingValues(vertical = 12.dp)) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Batal", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary) } }
                        val confirmBg = if (destructive) AlteraPalette.Error else AlteraPalette.Primary
                        val confirmBorder = if (destructive) AlteraPalette.Error else AlteraPalette.PrimaryDark
                        TactileSurface(onClick = onConfirm, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = confirmBg, border = BorderStroke(1.dp, confirmBorder), haptic = HapticFeedbackType.LongPress, padding = PaddingValues(vertical = 12.dp)) { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(confirmText, style = MaterialTheme.typography.labelLarge, color = Color.White) } }
                    }
                }
            }
        }
    }
}
