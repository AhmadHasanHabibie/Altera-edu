package altera.edu.app.feature.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import altera.edu.app.R
import altera.edu.app.core.database.entity.StudyTaskEntity
import altera.edu.app.core.database.entity.TaskStatus
import altera.edu.app.core.database.entity.UtbkSubtest
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.designsystem.GlassCard
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SummaryChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = color, border = BorderStroke(1.dp, AlteraPalette.Border.copy(alpha = 0.6f))) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun TaskCard(
    task: StudyTaskEntity,
    accent: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTimer: () -> Unit,
    dragging: Boolean = false,
) {
    var menu by remember { mutableStateOf(false) }
    val subtest = UtbkSubtest.fromCode(task.subtest)
    val dateText = task.dueDate?.let { formatDate(it) } ?: "Tanpa tanggal"
    val borderColor by animateColorAsState(
        targetValue = if (dragging) AlteraPalette.Primary.copy(alpha = 0.45f) else AlteraPalette.Border,
        animationSpec = tween(160),
        label = "taskCardBorder",
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            Box {
                TactileSurface(
                    onClick = { menu = true },
                    shape = CircleShape,
                    color = Color(0xFFF6F8FB),
                    border = BorderStroke(1.dp, AlteraPalette.Border),
                    padding = androidx.compose.foundation.layout.PaddingValues(6.dp),
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Kelola tugas", tint = AlteraPalette.TextSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Edit tugas") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(text = { Text("Hapus tugas", color = AlteraPalette.Error) }, leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = AlteraPalette.Error) }, onClick = { menu = false; onDelete() })
                }
            }

            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(7.dp).background(accent, CircleShape))
                    Text(task.title, style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (task.detail.isNotBlank()) {
                    Text(task.detail, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagChip(subtest.code, AlteraPalette.IceBlue, AlteraPalette.Primary)
                    TagChip(dateText, Color(0xFFF8FAFC), AlteraPalette.TextSecondary)
                }
                Text(
                    "Durasi: ${formatDuration(task.elapsedMs)} / ${formatDuration(task.timerDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AlteraPalette.TextSecondary,
                )
            }

            Spacer(Modifier.width(8.dp))
            TactileSurface(
                onClick = onTimer,
                shape = RoundedCornerShape(12.dp),
                color = if (task.status == TaskStatus.IN_PROGRESS.name) AlteraPalette.IceBlue else Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, if (task.status == TaskStatus.IN_PROGRESS.name) AlteraPalette.IceBlueBorder else AlteraPalette.Border),
                padding = androidx.compose.foundation.layout.PaddingValues(8.dp),
                modifier = Modifier.size(38.dp),
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = if (task.status == TaskStatus.IN_PROGRESS.name) AlteraPalette.Primary else AlteraPalette.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TagChip(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun TaskFormDialog(
    initial: StudyTaskEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, detail: String, dueDate: Long?, subtest: String, durationMs: Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var detail by remember(initial?.id) { mutableStateOf(initial?.detail.orEmpty()) }
    var subtest by remember(initial?.id) { mutableStateOf(UtbkSubtest.fromCode(initial?.subtest)) }
    var dueDate by remember(initial?.id) { mutableStateOf<Long?>(initial?.dueDate) }
    var durationMin by remember(initial?.id) { mutableLongStateOf(((initial?.timerDurationMs ?: 25 * 60_000L) / 60_000L).coerceAtLeast(1)) }
    var customMin by remember(initial?.id) { mutableStateOf("") }
    var showDate by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = initial?.dueDate ?: System.currentTimeMillis())

    if (showDate) {
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = { TextButton(onClick = { dueDate = dateState.selectedDateMillis; showDate = false }) { Text("Pilih") } },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Batal") } }
        ) { DatePicker(state = dateState) }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = AlteraPalette.Surface,
        modifier = Modifier.statusBarsPadding().padding(top = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 2.dp).size(width = 42.dp, height = 4.dp).background(AlteraPalette.BorderStrong, RoundedCornerShape(999.dp)))
        }
    ) {
        val maxSheetHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * 0.93f
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = maxSheetHeight).imePadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (initial == null) "Tambah Tugas" else "Edit Tugas", style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary)
                        Text("Susun langkah kecil menuju target belajarmu.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                    }
                    TactileSurface(
                        onClick = { if (!saving) onDismiss() },
                        shape = CircleShape,
                        color = Color(0xFFF6F8FB),
                        border = BorderStroke(1.dp, AlteraPalette.Border),
                        padding = androidx.compose.foundation.layout.PaddingValues(8.dp),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = AlteraPalette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Judul tugas", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; titleError = null },
                        placeholder = { Text("Contoh: Latihan soal Penalaran Umum") },
                        singleLine = true,
                        isError = titleError != null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (titleError != null) Text(titleError!!, style = MaterialTheme.typography.labelSmall, color = AlteraPalette.Error)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Detail tugas", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    OutlinedTextField(
                        value = detail,
                        onValueChange = { detail = it },
                        placeholder = { Text("Jelaskan apa yang ingin kamu pelajari...") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subtes UTBK", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UtbkSubtest.entries.forEach { s ->
                            val selected = subtest == s
                            FilterChip(
                                selected = selected,
                                onClick = { subtest = s },
                                label = { Text(s.code, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium) },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0xFFF8FAFC),
                                    labelColor = AlteraPalette.TextSecondary,
                                    selectedContainerColor = AlteraPalette.IceBlue,
                                    selectedLabelColor = AlteraPalette.Primary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = AlteraPalette.Border,
                                    selectedBorderColor = AlteraPalette.IceBlueBorder,
                                ),
                            )
                        }
                    }
                    Text(subtest.label, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tanggal target", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    TactileSurface(
                        onClick = { showDate = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, AlteraPalette.Border),
                        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.size(36.dp).background(AlteraPalette.IceBlue, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(if (dueDate == null) "Pilih tanggal target" else "Tanggal dipilih", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                                Text(dueDate?.let { formatDate(it) } ?: "Belum dipilih", style = MaterialTheme.typography.bodyMedium, color = if (dueDate == null) AlteraPalette.TextSecondary else AlteraPalette.TextPrimary)
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Durasi timer", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15L, 25L, 30L, 45L, 60L).forEach { m ->
                            val selected = durationMin == m && customMin.isBlank()
                            FilterChip(
                                selected = selected,
                                onClick = { durationMin = m; customMin = "" },
                                label = { Text("$m menit") },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color(0xFFF8FAFC),
                                    labelColor = AlteraPalette.TextSecondary,
                                    selectedContainerColor = AlteraPalette.IceBlue,
                                    selectedLabelColor = AlteraPalette.Primary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = AlteraPalette.Border,
                                    selectedBorderColor = AlteraPalette.IceBlueBorder,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customMin,
                        onValueChange = { v ->
                            val digits = v.filter { it.isDigit() }.take(3)
                            customMin = digits
                            digits.toLongOrNull()?.let { durationMin = it.coerceAtLeast(1) }
                        },
                        label = { Text("Atur sendiri (menit)") },
                        placeholder = { Text("Contoh: 40") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TactileSurface(
                        onClick = { if (!saving) onDismiss() },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, AlteraPalette.Border),
                        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Batal", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextSecondary)
                        }
                    }
                    TactileSurface(
                        onClick = {
                            if (saving) return@TactileSurface
                            val tt = title.trim()
                            if (tt.isEmpty()) { titleError = "Judul tugas wajib diisi."; return@TactileSurface }
                            val minutes = (customMin.toLongOrNull() ?: durationMin).coerceAtLeast(1)
                            saving = true
                            onSave(tt, detail, dueDate, subtest.code, minutes * 60_000L)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (saving) AlteraPalette.BorderStrong else AlteraPalette.Primary,
                        border = null,
                        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1.4f),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (saving) {
                                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Text(if (initial == null) "Simpan Tugas" else "Simpan Perubahan", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimerSheet(
    task: StudyTaskEntity,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onTickFinish: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(task.runningSince, task.elapsedMs, task.id) {
        while (true) {
            now = System.currentTimeMillis()
            val elapsed = task.elapsedMs + ((task.runningSince?.let { (now - it).coerceAtLeast(0L) }) ?: 0L)
            if (task.runningSince != null && elapsed >= task.timerDurationMs) { onTickFinish(); break }
            delay(1000)
        }
    }
    val elapsed = (task.elapsedMs + ((task.runningSince?.let { (now - it).coerceAtLeast(0L) }) ?: 0L)).coerceAtMost(task.timerDurationMs)
    val remaining = (task.timerDurationMs - elapsed).coerceAtLeast(0L)
    val running = task.runningSince != null && remaining > 0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = AlteraPalette.Surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(task.title, style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(formatDuration(remaining), style = MaterialTheme.typography.headlineMedium, color = if (remaining == 0L) Color(0xFFD97706) else AlteraPalette.Primary)
            Text("Durasi ${formatDuration(task.timerDurationMs)} • Terpakai ${formatDuration(elapsed)}", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            if (task.status != TaskStatus.IN_PROGRESS.name) {
                Text("Timer hanya bisa digunakan saat tugas berada di Sedang Dikerjakan.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
            } else if (remaining == 0L) {
                Text("Waktu habis. Kamu bisa menyelesaikan tugas atau atur ulang durasi lewat Edit.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TactileSurface(onClick = { if (running) onPause() else onStart() }, shape = RoundedCornerShape(14.dp), color = AlteraPalette.Primary, border = null, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(if (running) "Jeda" else if (elapsed > 0L) "Lanjutkan" else "Mulai", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
                TactileSurface(onClick = onStop, shape = RoundedCornerShape(14.dp), color = Color(0xFFF8FAFC), border = BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Stop, null, tint = AlteraPalette.TextPrimary, modifier = Modifier.size(18.dp))
                        Text("Selesai", color = AlteraPalette.TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

internal fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(millis))

internal fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AiPlannerSection(
    drafts: List<AiTaskDraft>,
    isGenerating: Boolean,
    error: String?,
    onGenerate: (String) -> Unit,
    onUpdateDraft: (String, (AiTaskDraft) -> AiTaskDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onSaveAll: () -> Unit,
    onClear: () -> Unit,
) {
    var instruction by remember { mutableStateOf("") }
    var showDateFor by remember { mutableStateOf<String?>(null) }
    val dateTarget = drafts.firstOrNull { it.localId == showDateFor }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = dateTarget?.dueDate)

    if (showDateFor != null) {
        DatePickerDialog(
            onDismissRequest = { showDateFor = null },
            confirmButton = { TextButton(onClick = { val id = showDateFor; val ms = dateState.selectedDateMillis; if (id != null) onUpdateDraft(id) { it.copy(dueDate = ms) }; showDateFor = null }) { Text("Pilih") } },
            dismissButton = { TextButton(onClick = { showDateFor = null }) { Text("Batal") } }
        ) { DatePicker(state = dateState) }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlteraPalette.IceBlue).border(1.dp, AlteraPalette.IceBlueBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.altera_logo_tutor_ai),
                        contentDescription = "Asisten Belajar ALTERA",
                        modifier = Modifier.size(34.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Asisten Belajar ALTERA", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                    Text("Bingung menyusun jadwal belajar? Ceritakan rencanamu, nanti aku bantu susun daftar tugasnya.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }
            OutlinedTextField(
                value = instruction,
                onValueChange = { instruction = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Contoh: Besok aku mau belajar silogisme PU, terus latihan 20 soal.") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                enabled = !isGenerating,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TactileSurface(
                    onClick = { if (!isGenerating && instruction.isNotBlank()) onGenerate(instruction) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isGenerating || instruction.isBlank()) AlteraPalette.Border else AlteraPalette.Primary,
                    border = null,
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(if (isGenerating) "Menyusun..." else "Buatkan", style = MaterialTheme.typography.labelLarge, color = if (isGenerating || instruction.isBlank()) AlteraPalette.TextSecondary else Color.White)
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = isGenerating) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AiGeneratingStatus()
                    SkeletonTaskCard()
                    SkeletonTaskCard()
                }
            }

            if (!error.isNullOrBlank() && !isGenerating) {
                Surface(shape = RoundedCornerShape(14.dp), color = AlteraPalette.ErrorBg, border = BorderStroke(1.dp, AlteraPalette.ErrorBorder)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(error, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Error, modifier = Modifier.weight(1f))
                        TactileSurface(
                            onClick = { if (instruction.isNotBlank()) onGenerate(instruction) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AlteraPalette.ErrorBorder),
                            padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        ) { Text("Coba lagi", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.Error) }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = drafts.isNotEmpty() && !isGenerating) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pratinjau tugas (belum disimpan)", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
                    drafts.forEach { draft ->
                        DraftTaskCard(
                            draft = draft,
                            onUpdate = { transform -> onUpdateDraft(draft.localId, transform) },
                            onRemove = { onRemoveDraft(draft.localId) },
                            onPickDate = { showDateFor = draft.localId },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TactileSurface(
                            onClick = onSaveAll,
                            shape = RoundedCornerShape(12.dp),
                            color = AlteraPalette.Primary,
                            border = null,
                            padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Simpan semua", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                        TactileSurface(
                            onClick = onClear,
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, AlteraPalette.Border),
                            padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text("Buang", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGeneratingStatus() {
    val messages = listOf("Memahami rencana belajarmu...", "Menyusun daftar tugas...", "Menyiapkan rekomendasi belajar...")
    var index by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1800)
            index = (index + 1) % messages.size
        }
    }
    Text(messages[index], style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
}

@Composable
private fun SkeletonTaskCard() {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(durationMillis = 1400, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "shimmerX"
    )
    val base = Color(0xFFE9EEF5)
    val highlight = Color(0xFFF7F9FC)
    val brush = androidx.compose.ui.graphics.Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = androidx.compose.ui.geometry.Offset(x, 0f),
        end = androidx.compose.ui.geometry.Offset(x + 260f, 260f)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(32.dp).background(brush, CircleShape))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth(0.58f).height(14.dp).background(brush, RoundedCornerShape(8.dp)))
                Box(Modifier.fillMaxWidth(0.92f).height(10.dp).background(brush, RoundedCornerShape(8.dp)))
                Box(Modifier.fillMaxWidth(0.72f).height(10.dp).background(brush, RoundedCornerShape(8.dp)))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(width = 54.dp, height = 22.dp).background(brush, RoundedCornerShape(999.dp)))
                    Box(Modifier.size(width = 96.dp, height = 22.dp).background(brush, RoundedCornerShape(999.dp)))
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(36.dp).background(brush, RoundedCornerShape(12.dp)))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftTaskCard(
    draft: AiTaskDraft,
    onUpdate: ((AiTaskDraft) -> AiTaskDraft) -> Unit,
    onRemove: () -> Unit,
    onPickDate: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF9FBFF),
        border = BorderStroke(1.dp, AlteraPalette.IceBlueBorder),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tugas baru", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary, modifier = Modifier.weight(1f))
                TactileSurface(onClick = onRemove, shape = CircleShape, color = Color.White, border = BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(6.dp), modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus draf", tint = AlteraPalette.Error, modifier = Modifier.size(16.dp))
                }
            }
            OutlinedTextField(value = draft.title, onValueChange = { v -> onUpdate { it.copy(title = v) } }, label = { Text("Judul") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.detail, onValueChange = { v -> onUpdate { it.copy(detail = v) } }, label = { Text("Detail") }, minLines = 2, maxLines = 3, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                UtbkSubtest.entries.forEach { s ->
                    FilterChip(
                        selected = draft.subtest == s.code,
                        onClick = { onUpdate { it.copy(subtest = s.code) } },
                        label = { Text(s.code) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AlteraPalette.IceBlue, selectedLabelColor = AlteraPalette.Primary)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TactileSurface(onClick = onPickDate, shape = RoundedCornerShape(10.dp), color = Color.White, border = BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = AlteraPalette.Primary, modifier = Modifier.size(16.dp))
                        Text(draft.dueDate?.let { formatDate(it) } ?: "Tanggal", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                    }
                }
                Text("Durasi:", style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary)
                DurationPill(draft.durationMinutes, onChange = { m -> onUpdate { it.copy(durationMinutes = m) } })
            }
        }
    }
}

@Composable
private fun DurationPill(minutes: Long, onChange: (Long) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TactileSurface(onClick = { onChange((minutes - 5).coerceAtLeast(10)) }, shape = CircleShape, color = Color.White, border = BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(4.dp), modifier = Modifier.size(28.dp)) {
            Text("-", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
        }
        Text("${minutes} mnt", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextPrimary)
        TactileSurface(onClick = { onChange((minutes + 5).coerceAtMost(300)) }, shape = CircleShape, color = Color.White, border = BorderStroke(1.dp, AlteraPalette.Border), padding = androidx.compose.foundation.layout.PaddingValues(4.dp), modifier = Modifier.size(28.dp)) {
            Text("+", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
        }
    }
}