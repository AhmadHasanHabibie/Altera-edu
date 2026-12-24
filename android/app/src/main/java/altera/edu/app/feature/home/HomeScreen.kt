package altera.edu.app.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import altera.edu.app.R
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.FloatingAiMascot
import altera.edu.app.core.ui.SkeletonBlock
import altera.edu.app.core.ui.TactileSurface
import altera.edu.app.core.ui.rememberDownsampledBitmap
import altera.edu.app.data.profile.UserProfile
import altera.edu.app.feature.dailylearning.data.DailyMaterialStatus
import altera.edu.app.feature.dailylearning.data.DailyMaterialUi
import altera.edu.app.feature.dailylearning.data.DailySubtestId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime

private data class FeatureItem(
    val title: String,
    val description: String,
    val iconRes: Int,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    onOpenTutor: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onOpenStudy: () -> Unit = {},
    onOpenTryout: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenLiteracy: (String) -> Unit = {},
    vm: HomeViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val features = listOf(
        FeatureItem("Catatan Harian", "Simpan ide dan rangkuman belajarmu.", R.drawable.ic_catatan, AlteraPalette.CardBlue, onOpenNotes),
        FeatureItem("Tryout", "Latih pemahaman dengan soal terarah.", R.drawable.ic_tryout, AlteraPalette.CardMint, onOpenTryout),
        FeatureItem("Habits", "Bangun rutinitas belajar yang konsisten.", R.drawable.ic_habits, AlteraPalette.CardPeach, onOpenHabits),
        FeatureItem("Belajar", "Temukan materi untuk dipelajari hari ini.", R.drawable.ic_belajar, AlteraPalette.CardLavender, onOpenStudy),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = statusTop + 12.dp, bottom = navBottom + 104.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item { DashboardHeader(profile = state.profile, onOpenProfile = onOpenProfile) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionTitle(title = "Fitur utama", subtitle = "Pilih langkah belajar yang ingin kamu lakukan.")
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        features.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { item -> FeatureCard(item = item, modifier = Modifier.weight(1f)) }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionTitle(title = "Literasi harian", subtitle = "Bacaan singkat untuk menambah wawasan setiap hari.")
                    if (state.literacyLoading) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(end = 4.dp)) {
                            items(2) { LiteracyCardSkeleton() }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(end = 4.dp)) {
                            items(state.literacy, key = { it.subtestId.code }) { item ->
                                LiteracyCard(item = item, onClick = { onOpenLiteracy(item.subtestId.code) })
                            }
                        }
                    }
                }
            }
        }

        FloatingAiMascot(
            onClick = onOpenTutor,
            bottomPadding = navBottom + 18.dp,
            endPadding = 20.dp,
        )
    }
}

@Composable
private fun DashboardHeader(profile: UserProfile, onOpenProfile: () -> Unit) {
    val bitmap = rememberDownsampledBitmap(profile.photoPath, maxSizePx = 256)
    val banner = rememberBannerBitmap()
    val greeting = greetingForNow()
    val nameLine = if (profile.hasName) "$greeting, ${profile.name.trim()}!" else "$greeting!"
    val subtitle = if (profile.hasName) "Siap melangkah lebih dekat ke kampus impianmu?" else "Ruang belajar pribadimu, siap menemani langkah belajarmu hari ini."
    val hasCampus = profile.targetCampus.isNotBlank()
    val hasTarget = profile.targetScore.isNotBlank()
    val base = AlteraPalette.HeaderBlue
    val shape = RoundedCornerShape(28.dp)
    val navy = Color(0xFF0F2A4A)
    val subtitleInk = Color(0xFF35526F)
    val nameStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        shadow = Shadow(color = Color.White.copy(alpha = 0.72f), offset = Offset(0f, 1f), blurRadius = 8f),
    )
    val subtitleStyle = MaterialTheme.typography.bodyMedium.copy(
        shadow = Shadow(color = Color.White.copy(alpha = 0.62f), offset = Offset(0f, 1f), blurRadius = 6f),
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(base)
            .border(1.dp, Color(0xFFD3E4FB), shape),
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            banner?.let { image ->
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.45f)
                        .align(Alignment.TopCenter),
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to base.copy(alpha = 0f),
                            0.14f to base.copy(alpha = 0.02f),
                            0.30f to base.copy(alpha = 0.42f),
                            0.46f to base.copy(alpha = 0.86f),
                            0.56f to base.copy(alpha = 0.985f),
                            0.64f to base,
                            1f to base,
                        ),
                    ),
                ),
        )
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White),
                        shadowElevation = 0.dp,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.altera_logo_utama),
                            contentDescription = "Logo ALTERA",
                            modifier = Modifier.size(44.dp).padding(6.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Surface(
                        modifier = Modifier.weight(1f, fill = false),
                        shape = RoundedCornerShape(13.dp),
                        color = Color.White.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.92f)),
                        shadowElevation = 0.dp,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                            Text(
                                text = "ALTERA",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
                                color = navy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Ruang belajar pribadimu",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                                color = subtitleInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                TactileSurface(
                    onClick = onOpenProfile,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color.White),
                    padding = PaddingValues(2.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    if (bitmap != null) {
                        Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Profil", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Person, contentDescription = "Profil", tint = AlteraPalette.Primary, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = nameLine,
                    style = nameStyle,
                    color = navy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = subtitleStyle,
                    color = subtitleInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (profile.hasName && (hasCampus || hasTarget)) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hasCampus) {
                        InfoChip(
                            label = "Kampus tujuan",
                            value = profile.targetCampus,
                            icon = Icons.Rounded.School,
                            modifier = Modifier.weight(if (hasTarget) 1.55f else 1f).fillMaxHeight(),
                        )
                    }
                    if (hasTarget) {
                        InfoChip(
                            label = "Target nilai",
                            value = profile.targetScore,
                            icon = Icons.Rounded.Flag,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            } else if (!profile.hasAnyData) {
                Spacer(Modifier.height(16.dp))
                TactileSurface(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(14.dp),
                    color = AlteraPalette.Primary,
                    border = null,
                    padding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lengkapi profil", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberBannerBitmap(): ImageBitmap? {
    val resources = LocalContext.current.resources
    val bitmap by produceState<ImageBitmap?>(initialValue = null, resources) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(resources, R.drawable.altera_backround_banner, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
private fun InfoChip(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color(0xFFD8E7FA)),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(imageVector = icon, contentDescription = null, tint = AlteraPalette.Primary, modifier = Modifier.size(13.dp))
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = AlteraPalette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
                color = Color(0xFF0F2A4A),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = AlteraPalette.TextPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AlteraPalette.TextSecondary)
    }
}

@Composable
private fun FeatureCard(item: FeatureItem, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    TactileSurface(
        onClick = item.onClick,
        modifier = modifier.aspectRatio(0.76f),
        shape = shape,
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border.copy(alpha = 0.6f)),
        padding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.White),
            ) {
                Image(
                    painter = painterResource(id = item.iconRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(item.tint)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = AlteraPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AlteraPalette.CardTextOnTint,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun literacyCategoryLabel(item: DailyMaterialUi): String = when (item.subtestId) {
    DailySubtestId.LBI -> "Literasi Bahasa Indonesia"
    DailySubtestId.LBE -> "English Literacy"
    else -> item.subtestId.title
}

private fun literacyDescription(item: DailyMaterialUi): String {
    if (item.status == DailyMaterialStatus.SIAP) {
        return item.summary.ifBlank { item.topic.ifBlank { item.subtestId.shortDesc } }
    }
    return when (item.status) {
        DailyMaterialStatus.BELUM_ADA -> "Materi hari ini belum tersedia. Ketuk untuk melihat."
        DailyMaterialStatus.MENUNGGU, DailyMaterialStatus.SEDANG_DISIAPKAN -> "Materi harian sedang disiapkan."
        DailyMaterialStatus.GAGAL -> "Materi belum berhasil dibuat. Ketuk untuk melihat."
        DailyMaterialStatus.SIAP -> item.subtestId.shortDesc
    }
}

@Composable
private fun LiteracyCard(item: DailyMaterialUi, onClick: () -> Unit) {
    val ready = item.status == DailyMaterialStatus.SIAP
    val title = if (ready) item.title else item.subtestId.title
    val readLabel = if (ready && item.estimatedReadingMinutes > 0) {
        "${item.estimatedReadingMinutes} menit baca"
    } else {
        item.status.label
    }
    TactileSurface(
        onClick = onClick,
        modifier = Modifier.width(286.dp),
        shape = RoundedCornerShape(22.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        padding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(item.subtestId.soft).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(text = literacyCategoryLabel(item), style = MaterialTheme.typography.labelMedium, color = item.subtestId.tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AlteraPalette.TextPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = literacyDescription(item),
                style = MaterialTheme.typography.bodyMedium,
                color = AlteraPalette.TextSecondary,
                minLines = 3,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(imageVector = Icons.Rounded.Schedule, contentDescription = null, tint = AlteraPalette.TextSecondary, modifier = Modifier.size(16.dp))
                Text(text = readLabel, style = MaterialTheme.typography.labelMedium, color = AlteraPalette.TextSecondary)
            }
        }
    }
}

@Composable
private fun LiteracyCardSkeleton() {
    Surface(
        modifier = Modifier.width(286.dp),
        shape = RoundedCornerShape(22.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(Modifier.width(150.dp), height = 24.dp, shape = RoundedCornerShape(999.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.9f), height = 18.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.75f), height = 18.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.95f), height = 14.dp)
            SkeletonBlock(Modifier.fillMaxWidth(0.85f), height = 14.dp)
            SkeletonBlock(Modifier.width(110.dp), height = 14.dp)
        }
    }
}

private fun greetingForNow(): String {
    val hour = runCatching { LocalTime.now().hour }.getOrDefault(9)
    return when (hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }
}
