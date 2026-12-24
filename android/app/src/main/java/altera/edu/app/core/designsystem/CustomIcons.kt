package altera.edu.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AlteraIcons {
    private fun icon(
        name: String,
        viewport: Float = 24f,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewport,
        viewportHeight = viewport,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        color: Color = AlteraPalette.TextPrimary,
        width: Float = 1.8f,
        fill: Color = Color.Transparent,
        fillType: PathFillType = PathFillType.NonZero,
        pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) = path(
        fill = if (fill == Color.Transparent) null else SolidColor(fill),
        stroke = if (color == Color.Transparent) null else SolidColor(color),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathFillType = fillType,
        pathBuilder = pathBuilder,
    )

    val Brand: ImageVector = icon("AlteraBrand") {
        strokePath(color = AlteraPalette.Primary, width = 1.8f) {
            moveTo(12f, 3.5f); lineTo(19.5f, 7.8f); lineTo(19.5f, 16.2f); lineTo(12f, 20.5f); lineTo(4.5f, 16.2f); lineTo(4.5f, 7.8f); close()
        }
        strokePath(color = AlteraPalette.Primary, width = 1.8f) {
            moveTo(8.2f, 9.8f); lineTo(12f, 7.6f); lineTo(15.8f, 9.8f); lineTo(15.8f, 14.2f); lineTo(12f, 16.4f); lineTo(8.2f, 14.2f); close()
        }
        strokePath(color = AlteraPalette.PrimaryDark, width = 1.8f) {
            moveTo(12f, 7.6f); lineTo(12f, 12f); lineTo(15.8f, 14.2f)
        }
    }

    val Send: ImageVector = icon("AlteraSend") {
        strokePath(color = Color.White, width = 1.8f) {
            moveTo(3.5f, 11.8f); lineTo(20.2f, 4.5f); lineTo(14.2f, 20.2f); lineTo(11.2f, 13.1f); close()
        }
        strokePath(color = Color.White, width = 1.6f) {
            moveTo(11.2f, 13.1f); lineTo(20.2f, 4.5f)
        }
    }

    val NewChat: ImageVector = icon("AlteraNewChat") {
        strokePath(color = AlteraPalette.Primary, width = 1.8f) {
            moveTo(5f, 6f); lineTo(19f, 6f); lineTo(19f, 16f); lineTo(9f, 16f); lineTo(5.5f, 19f); lineTo(5.5f, 16f); lineTo(5f, 16f); close()
        }
        strokePath(color = AlteraPalette.Primary, width = 1.8f) {
            moveTo(12f, 9f); lineTo(12f, 13f)
            moveTo(10f, 11f); lineTo(14f, 11f)
        }
    }

    val Copy: ImageVector = icon("AlteraCopy") {
        strokePath {
            moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 20f); lineTo(9f, 20f); close()
        }
        strokePath {
            moveTo(7f, 15f); lineTo(5f, 15f); lineTo(5f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
        }
    }

    val Back: ImageVector = icon("AlteraBack") {
        strokePath {
            moveTo(10.5f, 6f); lineTo(5f, 12f); lineTo(10.5f, 18f)
            moveTo(5.5f, 12f); lineTo(20f, 12f)
        }
    }

    val Settings: ImageVector = icon("AlteraSettings") {
        strokePath {
            moveTo(12f, 8.2f)
            curveTo(9.9f, 8.2f, 8.2f, 9.9f, 8.2f, 12f)
            curveTo(8.2f, 14.1f, 9.9f, 15.8f, 12f, 15.8f)
            curveTo(14.1f, 15.8f, 15.8f, 14.1f, 15.8f, 12f)
            curveTo(15.8f, 9.9f, 14.1f, 8.2f, 12f, 8.2f)
            close()
        }
        strokePath(width = 1.7f) {
            moveTo(12f, 3.5f); lineTo(12f, 5.5f)
            moveTo(12f, 18.5f); lineTo(12f, 20.5f)
            moveTo(3.5f, 12f); lineTo(5.5f, 12f)
            moveTo(18.5f, 12f); lineTo(20.5f, 12f)
            moveTo(6.1f, 6.1f); lineTo(7.5f, 7.5f)
            moveTo(16.5f, 16.5f); lineTo(17.9f, 17.9f)
            moveTo(17.9f, 6.1f); lineTo(16.5f, 7.5f)
            moveTo(7.5f, 16.5f); lineTo(6.1f, 17.9f)
        }
    }

    val Info: ImageVector = icon("AlteraInfo") {
        strokePath(color = AlteraPalette.Primary) {
            moveTo(12f, 3.5f)
            curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
            curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
            curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
            curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
            close()
        }
        strokePath(color = AlteraPalette.Primary) {
            moveTo(12f, 10.5f); lineTo(12f, 16f)
            moveTo(12f, 7.5f); lineTo(12f, 7.8f)
        }
    }

    val Success: ImageVector = icon("AlteraSuccess") {
        strokePath(color = AlteraPalette.Success) {
            moveTo(12f, 3.5f)
            curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
            curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
            curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
            curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
            close()
        }
        strokePath(color = AlteraPalette.Success) {
            moveTo(7.8f, 12.2f); lineTo(10.6f, 15f); lineTo(16.4f, 9.2f)
        }
    }

    val Error: ImageVector = icon("AlteraError") {
        strokePath(color = AlteraPalette.Error) {
            moveTo(12f, 3.5f)
            curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
            curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
            curveTo(16.7f, 20.5f, 20.5f, 16.7f, 20.5f, 12f)
            curveTo(20.5f, 7.3f, 16.7f, 3.5f, 12f, 3.5f)
            close()
        }
        strokePath(color = AlteraPalette.Error) {
            moveTo(9.2f, 9.2f); lineTo(14.8f, 14.8f)
            moveTo(14.8f, 9.2f); lineTo(9.2f, 14.8f)
        }
    }

    val EmptyState: ImageVector = icon("AlteraEmpty") {
        strokePath(color = AlteraPalette.BorderStrong, width = 1.6f) {
            moveTo(4f, 6.5f); lineTo(20f, 6.5f); lineTo(20f, 18.5f); lineTo(4f, 18.5f); close()
        }
        strokePath(color = AlteraPalette.Primary, width = 1.6f) {
            moveTo(7f, 10f); lineTo(13f, 10f)
            moveTo(7f, 13.5f); lineTo(11f, 13.5f)
        }
        strokePath(color = AlteraPalette.BorderStrong, width = 1.6f) {
            moveTo(15.2f, 12.2f)
            curveTo(13.9f, 12.2f, 12.8f, 13.3f, 12.8f, 14.6f)
            curveTo(12.8f, 15.9f, 13.9f, 17f, 15.2f, 17f)
            curveTo(16.5f, 17f, 17.6f, 15.9f, 17.6f, 14.6f)
            curveTo(17.6f, 13.3f, 16.5f, 12.2f, 15.2f, 12.2f)
            close()
            moveTo(17f, 16.4f); lineTo(18.8f, 18.2f)
        }
    }
}
