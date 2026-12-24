package altera.edu.app.feature.notes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.core.database.entity.StudyTaskEntity
import altera.edu.app.core.database.entity.TaskStatus
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.CustomFloatingBanner
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberAppNotificationController
import kotlin.math.roundToInt

private data class DragState(
    val task: StudyTaskEntity,
    val originStatus: TaskStatus,
    val holdOffsetInCard: Offset = Offset.Zero,
    val cardSize: androidx.compose.ui.geometry.Size = androidx.compose.ui.geometry.Size.Zero,
    val pointerInRoot: Offset = Offset.Zero,
)

@Composable
fun NotesScreen(
    onOpenCreate: () -> Unit = {},
    vm: NotesViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsState()
    val notify = rememberAppNotificationController()
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudyTaskEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<StudyTaskEntity?>(null) }
    var timerTask by remember { mutableStateOf<StudyTaskEntity?>(null) }

    var drag by remember { mutableStateOf<DragState?>(null) }
    val sectionBounds = remember { mutableStateMapOf<TaskStatus, Rect>() }
    var listOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(state.message) {
        state.message?.let { notify.show(it); vm.clearMessage() }
    }

    val todo = state.tasks.filter { it.status == TaskStatus.TODO.name }
    val doing = state.tasks.filter { it.status == TaskStatus.IN_PROGRESS.name }
    val done = state.tasks.filter { it.status == TaskStatus.DONE.name }

    fun targetStatusFor(pointer: Offset): TaskStatus? {
        return sectionBounds.entries.firstOrNull { (_, rect) -> pointer.y >= rect.top && pointer.y <= rect.bottom }?.key
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                containerColor = AlteraPalette.Primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
            ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah tugas") }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { listOriginInRoot = it.positionInRoot() },
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "header") {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Catatan Harian", style = MaterialTheme.typography.headlineSmall, color = AlteraPalette.TextPrimary)
                            Text("Atur tugas, bangun kebiasaan, dan pantau progres belajarmu.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
                        }
                        TactileSurface(
                            onClick = onOpenCreate,
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.IceBlue,
                            border = BorderStroke(1.dp, AlteraPalette.IceBlueBorder),
                            padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(18.dp))
                                Text("Impor", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.Primary)
                            }
                        }
                    }
                }
                item(key = "summary") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SummaryChip("Total", state.tasks.size.toString(), AlteraPalette.IceBlue, Modifier.weight(1f))
                        SummaryChip("Belum", todo.size.toString(), Color(0xFFEAF2FF), Modifier.weight(1f))
                        SummaryChip("Proses", doing.size.toString(), Color(0xFFFFF4DB), Modifier.weight(1f))
                        SummaryChip("Selesai", done.size.toString(), Color(0xFFEAF7EF), Modifier.weight(1f))
                    }
                }


                item(key = "section_TODO") {
                    SectionBlock(
                        title = "Belum Dikerjakan",
                        status = TaskStatus.TODO,
                        tasks = todo,
                        empty = "Belum ada tugas. Yuk, susun rencana belajarmu.",
                        accent = AlteraPalette.Primary,
                        tint = Color(0xFFF3F8FF),
                        drag = drag,
                        sectionBounds = sectionBounds,
                        onBounds = { sectionBounds[TaskStatus.TODO] = it },
                        onDragStart = { task, holdOffset, cardSize, pointer ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag = DragState(task, TaskStatus.TODO, holdOffset, cardSize, pointer)
                        },
                        onDragMove = { pointer -> drag = drag?.copy(pointerInRoot = pointer) },
                        onDragEnd = {
                            val d = drag ?: return@SectionBlock
                            val target = targetStatusFor(d.pointerInRoot)
                            if (target != null && target != d.originStatus) vm.moveTask(d.task.id, target)
                            drag = null
                        },
                        onDragCancel = { drag = null },
                        onEdit = { editing = it; showForm = true },
                        onDelete = { confirmDelete = it },
                        onTimer = { task -> timerTask = task; vm.onTimerPressed(task) },
                    )
                }
                item(key = "section_IN_PROGRESS") {
                    SectionBlock(
                        title = "Sedang Dikerjakan",
                        status = TaskStatus.IN_PROGRESS,
                        tasks = doing,
                        empty = "Belum ada tugas yang sedang kamu kerjakan.",
                        accent = Color(0xFFD97706),
                        tint = Color(0xFFFFFAEF),
                        drag = drag,
                        sectionBounds = sectionBounds,
                        onBounds = { sectionBounds[TaskStatus.IN_PROGRESS] = it },
                        onDragStart = { task, holdOffset, cardSize, pointer ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag = DragState(task, TaskStatus.IN_PROGRESS, holdOffset, cardSize, pointer)
                        },
                        onDragMove = { pointer -> drag = drag?.copy(pointerInRoot = pointer) },
                        onDragEnd = {
                            val d = drag ?: return@SectionBlock
                            val target = targetStatusFor(d.pointerInRoot)
                            if (target != null && target != d.originStatus) vm.moveTask(d.task.id, target)
                            drag = null
                        },
                        onDragCancel = { drag = null },
                        onEdit = { editing = it; showForm = true },
                        onDelete = { confirmDelete = it },
                        onTimer = { task -> timerTask = task; vm.onTimerPressed(task) },
                    )
                }
                item(key = "section_DONE") {
                    SectionBlock(
                        title = "Selesai",
                        status = TaskStatus.DONE,
                        tasks = done,
                        empty = "Tugas yang sudah kamu selesaikan akan muncul di sini.",
                        accent = Color(0xFF059669),
                        tint = Color(0xFFF3FBF7),
                        drag = drag,
                        sectionBounds = sectionBounds,
                        onBounds = { sectionBounds[TaskStatus.DONE] = it },
                        onDragStart = { task, holdOffset, cardSize, pointer ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag = DragState(task, TaskStatus.DONE, holdOffset, cardSize, pointer)
                        },
                        onDragMove = { pointer -> drag = drag?.copy(pointerInRoot = pointer) },
                        onDragEnd = {
                            val d = drag ?: return@SectionBlock
                            val target = targetStatusFor(d.pointerInRoot)
                            if (target != null && target != d.originStatus) vm.moveTask(d.task.id, target)
                            drag = null
                        },
                        onDragCancel = { drag = null },
                        onEdit = { editing = it; showForm = true },
                        onDelete = { confirmDelete = it },
                        onTimer = { task -> timerTask = task; vm.onTimerPressed(task) },
                    )
                }

                item(key = "ai_planner") {
                    AiPlannerSection(
                        drafts = state.aiDrafts,
                        isGenerating = state.isGeneratingAi,
                        error = state.aiError,
                        onGenerate = vm::generateTasksFromAi,
                        onUpdateDraft = vm::updateDraft,
                        onRemoveDraft = vm::removeDraft,
                        onSaveAll = vm::saveDrafts,
                        onClear = vm::clearDrafts,
                    )
                }
            }

            // Drag overlay (always on top)
            val d = drag
            if (d != null) {
                val x = d.pointerInRoot.x - d.holdOffsetInCard.x - listOriginInRoot.x
                val y = d.pointerInRoot.y - d.holdOffsetInCard.y - listOriginInRoot.y
                val scale by animateFloatAsState(targetValue = 1.03f, animationSpec = spring(stiffness = 500f), label = "dragScale")
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .size(width = with(density) { d.cardSize.width.toDp() }, height = with(density) { d.cardSize.height.toDp() })
                        .zIndex(20f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            shadowElevation = 24f
                            shape = RoundedCornerShape(18.dp)
                            clip = false
                        }
                ) {
                    TaskCard(
                        task = d.task,
                        accent = when (d.originStatus) {
                            TaskStatus.TODO -> AlteraPalette.Primary
                            TaskStatus.IN_PROGRESS -> Color(0xFFD97706)
                            TaskStatus.DONE -> Color(0xFF059669)
                        },
                        onEdit = {},
                        onDelete = {},
                        onTimer = {},
                        dragging = true,
                    )
                }
            }

            CustomFloatingBanner(controller = notify, modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
        }
    }

    if (showForm) {
        TaskFormDialog(
            initial = editing,
            onDismiss = { showForm = false; editing = null },
            onSave = { title, detail, dueDate, subtest, durationMs ->
                vm.saveTask(editing?.id, title, detail, dueDate, subtest, durationMs, editing)
                showForm = false; editing = null
            }
        )
    }

    confirmDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Hapus tugas?") },
            text = { Text("Tugas \"${task.title}\" akan dihapus secara permanen.") },
            confirmButton = { TextButton(onClick = { vm.deleteTask(task.id); confirmDelete = null }) { Text("Hapus", color = AlteraPalette.Error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Batal") } }
        )
    }

    timerTask?.let { task ->
        val live = state.tasks.firstOrNull { it.id == task.id } ?: task
        TimerSheet(
            task = live,
            onDismiss = { timerTask = null },
            onStart = { vm.onTimerPressed(live) },
            onPause = { vm.pauseTimer(live.id) },
            onStop = { vm.stopTimer(live.id); timerTask = null },
            onTickFinish = { vm.finishIfElapsed(live.id) },
        )
    }
}

@Composable
private fun SectionBlock(
    title: String,
    status: TaskStatus,
    tasks: List<StudyTaskEntity>,
    empty: String,
    accent: Color,
    tint: Color,
    drag: DragState?,
    sectionBounds: Map<TaskStatus, Rect>,
    onBounds: (Rect) -> Unit,
    onDragStart: (StudyTaskEntity, Offset, androidx.compose.ui.geometry.Size, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onEdit: (StudyTaskEntity) -> Unit,
    onDelete: (StudyTaskEntity) -> Unit,
    onTimer: (StudyTaskEntity) -> Unit,
) {
    val hoveredTarget = drag?.let { d -> sectionBounds.entries.firstOrNull { (_, rect) -> d.pointerInRoot.y >= rect.top && d.pointerInRoot.y <= rect.bottom }?.key }
    val isTarget = drag != null && hoveredTarget == status && drag.originStatus != status
    val borderColor by animateColorAsState(if (isTarget) accent.copy(alpha = 0.7f) else AlteraPalette.Border, label = "drop_border_${status.name}")
    val bgTint by animateColorAsState(if (isTarget) accent.copy(alpha = 0.10f) else tint, label = "drop_bg_${status.name}")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .background(bgTint, RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(8.dp).background(accent, CircleShape))
            Text(title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(999.dp), color = Color.White, border = BorderStroke(1.dp, borderColor)) {
                Text(tasks.size.toString(), style = MaterialTheme.typography.labelSmall, color = if (isTarget) accent else AlteraPalette.TextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 16.dp)
            ) {
                Text(
                    if (isTarget) "Lepaskan untuk memindahkan tugas ke sini" else empty,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isTarget) accent else AlteraPalette.TextSecondary,
                    fontWeight = if (isTarget) FontWeight.Medium else FontWeight.Normal,
                )
            }
        } else {
            tasks.forEach { task ->
                val isDragging = drag?.task?.id == task.id
                val placeholderAlpha by animateFloatAsState(if (isDragging) 0.18f else 1f, label = "ph_${task.id}")
                var cardBounds by remember(task.id) { mutableStateOf(Rect.Zero) }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { cardBounds = it.boundsInRoot() }
                        .graphicsLayer { alpha = placeholderAlpha }
                        .pointerInput(task.id, task.status) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                                val startPointer = cardBounds.topLeft + longPress.position
                                val holdOffset = longPress.position
                                onDragStart(task, holdOffset, cardBounds.size, startPointer)
                                val pointerId = longPress.id
                                drag(pointerId) { change ->
                                    val currentPointer = cardBounds.topLeft + change.position
                                    onDragMove(currentPointer)
                                    if (change.positionChange() != Offset.Zero) change.consume()
                                }
                                onDragEnd()
                            }
                        }
                ) {
                    TaskCard(task = task, accent = accent, onEdit = { onEdit(task) }, onDelete = { onDelete(task) }, onTimer = { onTimer(task) }, dragging = false)
                }
            }
            if (isTarget) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Lepaskan untuk memindahkan ke sini", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        }
    }
}
