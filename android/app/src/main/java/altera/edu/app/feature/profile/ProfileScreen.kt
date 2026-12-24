package altera.edu.app.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.BuildConfig
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.designsystem.GlassCard
import altera.edu.app.core.ui.AppNotificationType
import altera.edu.app.core.ui.CustomFloatingBanner
import altera.edu.app.core.ui.PrimaryActionButton
import altera.edu.app.core.ui.SecondaryActionButton
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberAppNotificationController
import altera.edu.app.core.ui.rememberDownsampledBitmap

private val campusSuggestions = listOf(
    "Universitas Indonesia",
    "Institut Teknologi Bandung",
    "Universitas Gadjah Mada",
    "Institut Pertanian Bogor",
    "Universitas Airlangga",
    "Institut Teknologi Sepuluh Nopember",
    "Universitas Diponegoro",
    "Universitas Brawijaya",
    "Universitas Padjadjaran",
    "Universitas Negeri Yogyakarta",
    "Universitas Sebelas Maret",
    "Universitas Hasanuddin",
    "Universitas Sumatera Utara",
    "Universitas Pendidikan Indonesia",
    "Universitas Negeri Malang",
    "UIN Syarif Hidayatullah Jakarta",
    "Politeknik Elektronika Negeri Surabaya",
    "Universitas Telkom",
)

@Composable
fun ProfileScreen(
    onOpenAbout: () -> Unit = {},
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()
    val notify = rememberAppNotificationController()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.onPhotoSelected(uri)
    }

    LaunchedEffect(state.message) { state.message?.let { notify.show(it, AppNotificationType.SUCCESS); vm.consumeMessage() } }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth()) {
                Text("Profil", style = MaterialTheme.typography.headlineMedium, color = AlteraPalette.TextPrimary)
                Text("Ruang untuk mengenal tujuan belajarmu.", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextSecondary)
            }

            ProfileHeader(
                name = state.name,
                photoPath = state.photoPath,
                onPickPhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            )

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Identitas & tujuan", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
                    LabeledField(
                        label = "Nama kamu",
                        value = state.name,
                        onValueChange = vm::onName,
                        placeholder = "Masukkan nama panggilan",
                    )
                    CampusField(
                        value = state.targetCampus,
                        onValueChange = vm::onCampus,
                    )
                    LabeledField(
                        label = "Target nilai",
                        value = state.targetScore,
                        onValueChange = vm::onScore,
                        placeholder = "Contoh: 750",
                        keyboardType = KeyboardType.Number,
                    )
                    LabeledField(
                        label = "Apa yang ingin kamu capai?",
                        value = state.motivation,
                        onValueChange = vm::onMotivation,
                        placeholder = "Ceritakan sedikit tentang tujuan belajarmu...",
                        minLines = 3,
                    )
                    Spacer(Modifier.height(2.dp))
                    PrimaryActionButton(text = "Simpan Profil", onClick = vm::save, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Kamu bisa mengubahnya kapan saja. Isi seperlunya saja dulu juga tidak apa-apa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }

            TactileSurface(
                onClick = onOpenAbout,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = AlteraPalette.Surface,
                border = BorderStroke(1.dp, AlteraPalette.Border),
                padding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(AlteraPalette.IceBlue), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tentang ALTERA", style = MaterialTheme.typography.titleSmall, color = AlteraPalette.TextPrimary)
                        Text("Informasi aplikasi, versi, dan pengembang.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = AlteraPalette.TextSecondary)
                }
            }

            Spacer(Modifier.height(12.dp))
        }
        CustomFloatingBanner(controller = notify, modifier = Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun ProfileHeader(name: String, photoPath: String, onPickPhoto: () -> Unit) {
    val bitmap = rememberDownsampledBitmap(photoPath, maxSizePx = 384)
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(76.dp).clip(CircleShape).background(AlteraPalette.IceBlue).border(2.dp, AlteraPalette.IceBlueBorder, CircleShape)
                    .clickable(onClick = onPickPhoto),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Foto profil", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).size(26.dp).clip(CircleShape).background(AlteraPalette.Primary).border(2.dp, AlteraPalette.Surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = AlteraPalette.Surface, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name.ifBlank { "Profil Belajar" }, style = MaterialTheme.typography.titleLarge, color = AlteraPalette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (name.isBlank()) "Tambahkan namamu agar sapaan terasa lebih personal." else "Siap menemani perjalanan belajarmu.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                Spacer(Modifier.height(2.dp))
                TactileSurface(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(10.dp),
                    color = AlteraPalette.IceBlue,
                    border = BorderStroke(1.dp, AlteraPalette.IceBlueBorder),
                    padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("Ganti foto", style = MaterialTheme.typography.labelMedium, color = AlteraPalette.Primary)
                }
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
            singleLine = minLines == 1,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors(),
        )
    }
}

private const val CAMPUS_MIN_QUERY = 2
private const val CAMPUS_DEBOUNCE_MS = 500L

@Composable
private fun CampusField(value: String, onValueChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    var debouncedQuery by remember { mutableStateOf("") }

    LaunchedEffect(value) {
        if (value.trim().length >= CAMPUS_MIN_QUERY) {
            delay(CAMPUS_DEBOUNCE_MS)
            debouncedQuery = value
        } else {
            debouncedQuery = ""
        }
    }

    val filtered = remember(debouncedQuery) {
        val q = debouncedQuery.trim()
        if (q.length < CAMPUS_MIN_QUERY) {
            emptyList()
        } else {
            campusSuggestions
                .mapNotNull { campus ->
                    val idx = campus.indexOf(q, ignoreCase = true)
                    if (idx < 0) null else campus to (if (idx == 0) 0 else 1)
                }
                .sortedWith(compareBy({ it.second }, { it.first.length }))
                .map { it.first }
                .take(6)
        }
    }

    val showDropdown = focused && !dismissed && filtered.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Kampus impian", style = MaterialTheme.typography.labelLarge, color = AlteraPalette.TextPrimary)
        Box(Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {
                    dismissed = false
                    onValueChange(it)
                },
                placeholder = { Text("Cari atau ketik nama kampus...") },
                modifier = Modifier.fillMaxWidth().onFocusChanged { state ->
                    focused = state.isFocused
                    if (state.isFocused) {
                        dismissed = false
                    } else {
                        dismissed = true
                        debouncedQuery = ""
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                trailingIcon = { Icon(Icons.Outlined.School, contentDescription = null, tint = AlteraPalette.TextSecondary) }
            )
            DropdownMenu(
                expanded = showDropdown,
                onDismissRequest = { dismissed = true },
                modifier = Modifier.fillMaxWidth(0.92f).background(AlteraPalette.Surface),
                offset = DpOffset(0.dp, 6.dp),
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                filtered.forEach { campus ->
                    DropdownMenuItem(
                        text = { Text(campus, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary) },
                        onClick = {
                            dismissed = true
                            debouncedQuery = ""
                            onValueChange(campus)
                        }
                    )
                }
            }
        }
        Text("Bisa pilih dari saran atau ketik manual.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
    }
}

@Composable
private fun AiSettingsSection(aiState: AiSettingsUiState, vm: AiSettingsViewModel) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pengaturan AI (Gemini)", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
            StatusPill(text = if (aiState.online) "Jaringan: online" else "Jaringan: offline (fitur AI nonaktif)", ok = aiState.online)
            StatusPill(text = aiState.keySource, ok = aiState.keyConfigured)
            OutlinedTextField(value = aiState.apiKeyInput, onValueChange = vm::onApiKeyChange, label = { Text("Gemini API Key (opsional)") }, placeholder = { Text("Kosongkan kalau pakai dari local.properties") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors())
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Pilih model otomatis", style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
                    Text("Router memilih model berdasarkan tugas dan ketersediaan.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
                Switch(checked = aiState.autoRoute, onCheckedChange = vm::setAutoRoute, colors = SwitchDefaults.colors(checkedTrackColor = AlteraPalette.Primary, checkedThumbColor = AlteraPalette.Surface))
            }
            OutlinedTextField(value = aiState.preferredModel, onValueChange = vm::onPreferredModelChange, label = { Text("Model pilihan (atau 'auto')") }, placeholder = { Text("auto") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryActionButton(text = "Simpan", onClick = vm::save)
                SecondaryActionButton(text = "Hapus key", onClick = vm::clearKey)
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Model AI & Fallback", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
            Text("Estimasi kuota lokal (bukan data resmi Google).", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            aiState.models.forEach { m ->
                Column(Modifier.fillMaxWidth().background(AlteraPalette.SurfaceAlt, RoundedCornerShape(12.dp)).border(1.dp, AlteraPalette.Border, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.bodyMedium, color = AlteraPalette.TextPrimary)
                            Text(m.id, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                        }
                        Switch(checked = m.enabled, onCheckedChange = { vm.toggleModel(m.id, it) }, colors = SwitchDefaults.colors(checkedTrackColor = AlteraPalette.Primary, checkedThumbColor = AlteraPalette.Surface))
                    }
                    Text(m.note, style = MaterialTheme.typography.bodySmall, color = if (m.available) AlteraPalette.Success else AlteraPalette.Warning)
                    Text(m.usage, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
                }
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gaya Jawaban AI", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
            val tone = aiState.globalTone.ifBlank { "Belum ada preferensi khusus (AI pakai gaya default yang santai & adaptif)." }
            Text(tone, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            SecondaryActionButton(text = "Reset gaya AI", onClick = vm::clearGlobalTone)
        }
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Data & Privasi", style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
            Text("Catatan, chat, lampiran, dan API key custom disimpan lokal di perangkat ini.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
            SecondaryActionButton(text = "Hapus semua percakapan lokal", onClick = vm::clearAllChats)
            Text("API key sisi klien cocok untuk private beta, bukan distribusi publik.", style = MaterialTheme.typography.bodySmall, color = AlteraPalette.Warning)
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AlteraPalette.Primary,
    unfocusedBorderColor = AlteraPalette.BorderStrong,
    focusedContainerColor = AlteraPalette.Surface,
    unfocusedContainerColor = AlteraPalette.Surface,
    cursorColor = AlteraPalette.Primary,
)

@Composable
private fun StatusPill(text: String, ok: Boolean) {
    val bg = if (ok) AlteraPalette.SuccessBg else AlteraPalette.ErrorBg
    val border = if (ok) AlteraPalette.SuccessBorder else AlteraPalette.ErrorBorder
    val fg = if (ok) AlteraPalette.Success else AlteraPalette.Error
    Box(Modifier.background(bg, RoundedCornerShape(8.dp)).border(BorderStroke(1.dp, border), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = fg)
    }
}
