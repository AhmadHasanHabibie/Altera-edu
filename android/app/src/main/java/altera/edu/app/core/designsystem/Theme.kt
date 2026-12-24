package altera.edu.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import altera.edu.app.R

object AlteraPalette {
    val Background = Color(0xFFF8FAFC)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFF1F5F9)
    val IceBlue = Color(0xFFEFF6FF)
    val IceBlueBorder = Color(0xFFBFDBFE)
    val Border = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)
    val Primary = Color(0xFF2563EB)
    val PrimaryDark = Color(0xFF1D4ED8)
    val PrimaryPressed = Color(0xFF1E40AF)
    val TextPrimary = Color(0xFF1E293B)
    val TextSecondary = Color(0xFF64748B)
    val Success = Color(0xFF059669)
    val SuccessBg = Color(0xFFECFDF5)
    val SuccessBorder = Color(0xFFA7F3D0)
    val Warning = Color(0xFFD97706)
    val WarningBg = Color(0xFFFFFBEB)
    val WarningBorder = Color(0xFFFDE68A)
    val Error = Color(0xFFDC2626)
    val ErrorBg = Color(0xFFFEF2F2)
    val ErrorBorder = Color(0xFFFECACA)

    val HeaderBlue = Color(0xFFEAF3FF)
    val HeaderBlueAccent = Color(0xFFDCEBFF)
    val CardBlue = Color(0xFFDCEEFF)
    val CardMint = Color(0xFFDDF5EE)
    val CardPeach = Color(0xFFFFF1D8)
    val CardLavender = Color(0xFFEAE8FF)
    val CardTextOnTint = Color(0xFF334155)
}

private val LightColors = lightColorScheme(
    primary = AlteraPalette.Primary,
    onPrimary = Color.White,
    primaryContainer = AlteraPalette.IceBlue,
    onPrimaryContainer = AlteraPalette.PrimaryPressed,
    secondary = AlteraPalette.TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = AlteraPalette.SurfaceAlt,
    onSecondaryContainer = AlteraPalette.TextPrimary,
    tertiary = AlteraPalette.PrimaryDark,
    onTertiary = Color.White,
    background = AlteraPalette.Background,
    onBackground = AlteraPalette.TextPrimary,
    surface = AlteraPalette.Surface,
    onSurface = AlteraPalette.TextPrimary,
    surfaceVariant = AlteraPalette.SurfaceAlt,
    onSurfaceVariant = AlteraPalette.TextSecondary,
    outline = AlteraPalette.BorderStrong,
    outlineVariant = AlteraPalette.Border,
    error = AlteraPalette.Error,
    onError = Color.White,
    errorContainer = AlteraPalette.ErrorBg,
    onErrorContainer = AlteraPalette.Error,
)

private val AlteraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val NunitoFamily = FontFamily(
    Font(R.font.nunito_400, FontWeight.Normal),
    Font(R.font.nunito_500, FontWeight.Medium),
    Font(R.font.nunito_600, FontWeight.SemiBold),
    Font(R.font.nunito_700, FontWeight.Bold),
)

private val AlteraTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun AlteraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        shapes = AlteraShapes,
        typography = AlteraTypography,
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    colors: CardColors = CardDefaults.cardColors(containerColor = AlteraPalette.Surface),
    border: BorderStroke? = BorderStroke(1.dp, AlteraPalette.Border),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content,
    )
}
