package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clean, recognizable Lucide-inspired deciduous family tree icons for
 * bottom navigation, Home shortcuts, and Vamshvruksh empty states.
 */
object VamshvrukshIcons {

    /**
     * Outlined deciduous family tree icon (Lucide TreeDeciduous / Trees style).
     */
    val TreesOutlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "VamshvrukshTreesOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Main deciduous tree canopy
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 17f)
                horizontalLineTo(5.5f)
                curveTo(3.6f, 17f, 2.2f, 15.5f, 2.5f, 13.6f)
                curveTo(2.7f, 12.2f, 3.8f, 11.2f, 5.1f, 11.0f)
                curveTo(4.7f, 9.7f, 5.2f, 8.2f, 6.4f, 7.5f)
                curveTo(6.7f, 5.4f, 8.5f, 3.8f, 10.6f, 3.8f)
                curveTo(12.8f, 3.8f, 14.6f, 5.4f, 14.9f, 7.5f)
                curveTo(16.1f, 8.1f, 16.8f, 9.5f, 16.4f, 10.9f)
                curveTo(17.8f, 11.2f, 18.8f, 12.4f, 18.8f, 13.9f)
                curveTo(18.8f, 15.6f, 17.4f, 17f, 15.7f, 17f)
                horizontalLineTo(13f)
            }
            // Main tree trunk & root base
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.6f, 21f)
                verticalLineTo(12f)
                moveTo(10.6f, 15f)
                lineTo(8.2f, 12.8f)
                moveTo(10.6f, 14f)
                lineTo(13.0f, 11.8f)
                moveTo(7.5f, 21f)
                horizontalLineTo(14.0f)
            }
            // Companion smaller tree on the right (Lucide Trees motif)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.5f, 8.2f)
                curveTo(19.5f, 8.4f, 21.2f, 10.0f, 21.2f, 12.1f)
                curveTo(21.2f, 13.5f, 20.4f, 14.7f, 19.3f, 15.4f)
                moveTo(18.5f, 15.8f)
                verticalLineTo(21f)
                moveTo(16.8f, 21f)
                horizontalLineTo(20.5f)
            }
        }.build()
    }

    /**
     * Filled deciduous family tree icon for active Bottom Navigation tabs & Home shortcut tiles.
     */
    val TreesFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "VamshvrukshTreesFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Lush filled main deciduous canopy
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(10.5f, 2.8f)
                curveTo(8.0f, 2.8f, 6.0f, 4.6f, 5.7f, 7.0f)
                curveTo(4.2f, 7.8f, 3.5f, 9.4f, 4.0f, 10.9f)
                curveTo(2.5f, 11.4f, 1.5f, 12.8f, 1.7f, 14.5f)
                curveTo(1.9f, 16.5f, 3.6f, 18.0f, 5.6f, 18.0f)
                horizontalLineTo(9.4f)
                verticalLineTo(20.2f)
                horizontalLineTo(7.2f)
                curveTo(6.6f, 20.2f, 6.2f, 20.6f, 6.2f, 21.1f)
                curveTo(6.2f, 21.6f, 6.6f, 22.0f, 7.2f, 22.0f)
                horizontalLineTo(13.8f)
                curveTo(14.4f, 22.0f, 14.8f, 21.6f, 14.8f, 21.1f)
                curveTo(14.8f, 20.6f, 14.4f, 20.2f, 13.8f, 20.2f)
                horizontalLineTo(11.6f)
                verticalLineTo(18.0f)
                horizontalLineTo(15.2f)
                curveTo(17.4f, 18.0f, 19.1f, 16.3f, 19.1f, 14.1f)
                curveTo(19.1f, 12.4f, 18.0f, 11.0f, 16.5f, 10.5f)
                curveTo(16.9f, 9.0f, 16.1f, 7.4f, 14.8f, 6.8f)
                curveTo(14.4f, 4.5f, 12.7f, 2.8f, 10.5f, 2.8f)
                close()
            }
            // Companion right grove tree
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(18.2f, 7.4f)
                curveTo(17.9f, 7.4f, 17.6f, 7.45f, 17.3f, 7.55f)
                curveTo(17.7f, 8.3f, 17.9f, 9.1f, 17.8f, 9.9f)
                curveTo(19.3f, 10.8f, 20.3f, 12.3f, 20.3f, 14.1f)
                curveTo(20.3f, 15.2f, 19.9f, 16.2f, 19.2f, 17.0f)
                curveTo(21.0f, 16.6f, 22.3f, 15.0f, 22.3f, 13.1f)
                curveTo(22.3f, 11.6f, 21.5f, 10.3f, 20.3f, 9.7f)
                curveTo(20.1f, 8.3f, 19.3f, 7.4f, 18.2f, 7.4f)
                close()
                moveTo(18.0f, 17.6f)
                verticalLineTo(20.2f)
                horizontalLineTo(16.7f)
                curveTo(16.2f, 20.2f, 15.8f, 20.6f, 15.8f, 21.1f)
                curveTo(15.8f, 21.6f, 16.2f, 22.0f, 16.7f, 22.0f)
                horizontalLineTo(20.8f)
                curveTo(21.3f, 22.0f, 21.7f, 21.6f, 21.7f, 21.1f)
                curveTo(21.7f, 20.6f, 21.3f, 20.2f, 20.8f, 20.2f)
                horizontalLineTo(19.6f)
                verticalLineTo(17.6f)
                close()
            }
        }.build()
    }
}
