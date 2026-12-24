package altera.edu.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import altera.edu.app.core.designsystem.AlteraPalette

/**
 * Shared back affordance for child screens. Uses a 48dp touch target and the
 * same tactile feedback as the rest of ALTERA.
 */
@Composable
fun AlteraBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Kembali",
) {
    TactileSurface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = AlteraPalette.Surface,
        border = BorderStroke(1.dp, AlteraPalette.Border),
        padding = PaddingValues(13.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = contentDescription,
            tint = AlteraPalette.TextPrimary,
            modifier = Modifier.size(22.dp),
        )
    }
}
