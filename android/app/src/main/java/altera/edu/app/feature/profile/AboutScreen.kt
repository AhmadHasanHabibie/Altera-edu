package altera.edu.app.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import altera.edu.app.BuildConfig
import altera.edu.app.R
import altera.edu.app.core.designsystem.AlteraPalette
import altera.edu.app.core.ui.AlteraBackButton

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = statusTop + 10.dp, bottom = navBottom + 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AlteraBackButton(onClick = onBack)
                Text(
                    text = "Tentang ALTERA",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlteraPalette.TextPrimary,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = AlteraPalette.Surface,
                border = BorderStroke(1.dp, AlteraPalette.Border),
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = AlteraPalette.HeaderBlue,
                        border = BorderStroke(1.dp, AlteraPalette.HeaderBlueAccent),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.altera_logo_utama),
                            contentDescription = "Logo ALTERA",
                            modifier = Modifier.size(104.dp).padding(8.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Text(
                        text = "ALTERA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AlteraPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "A smarter companion for learning and academic growth.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlteraPalette.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Developed by",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlteraPalette.TextSecondary,
                    )
                    Text(
                        text = "Ahmad Hasan Habibie",
                        style = MaterialTheme.typography.titleMedium,
                        color = AlteraPalette.TextPrimary,
                    )
                    Text(
                        text = "Lead Developer & Creator",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AlteraPalette.Primary,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = AlteraPalette.Surface,
                border = BorderStroke(1.dp, AlteraPalette.Border),
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Versi aplikasi",
                        style = MaterialTheme.typography.labelMedium,
                        color = AlteraPalette.TextSecondary,
                    )
                    Text(
                        text = BuildConfig.VERSION_NAME,
                        style = MaterialTheme.typography.titleSmall,
                        color = AlteraPalette.TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "© 2026 Ahmad Hasan Habibie. All rights reserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlteraPalette.TextSecondary,
                    )
                }
            }
        }
    }
}
