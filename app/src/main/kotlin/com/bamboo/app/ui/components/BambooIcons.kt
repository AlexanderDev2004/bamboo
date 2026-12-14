package com.bamboo.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The handful of icons the app needs beyond Compose's core set. Keeping these locally avoids
 * pulling the very large material-icons-extended artifact into the APK.
 */
object BambooIcons {

    val Camera: ImageVector by lazy {
        icon("Bamboo.Camera") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(9f, 3.5f)
                lineTo(7.6f, 5.5f)
                horizontalLineTo(4f)
                curveTo(2.9f, 5.5f, 2f, 6.4f, 2f, 7.5f)
                verticalLineTo(18.5f)
                curveTo(2f, 19.6f, 2.9f, 20.5f, 4f, 20.5f)
                horizontalLineTo(20f)
                curveTo(21.1f, 20.5f, 22f, 19.6f, 22f, 18.5f)
                verticalLineTo(7.5f)
                curveTo(22f, 6.4f, 21.1f, 5.5f, 20f, 5.5f)
                horizontalLineTo(16.4f)
                lineTo(15f, 3.5f)
                close()
                moveTo(12f, 18f)
                curveTo(9.24f, 18f, 7f, 15.76f, 7f, 13f)
                curveTo(7f, 10.24f, 9.24f, 8f, 12f, 8f)
                curveTo(14.76f, 8f, 17f, 10.24f, 17f, 13f)
                curveTo(17f, 15.76f, 14.76f, 18f, 12f, 18f)
                close()
                moveTo(12f, 16f)
                curveTo(13.66f, 16f, 15f, 14.66f, 15f, 13f)
                curveTo(15f, 11.34f, 13.66f, 10f, 12f, 10f)
                curveTo(10.34f, 10f, 9f, 11.34f, 9f, 13f)
                curveTo(9f, 14.66f, 10.34f, 16f, 12f, 16f)
                close()
            }
        }
    }

    val Photo: ImageVector by lazy {
        icon("Bamboo.Photo") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(21f, 5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                close()
                moveTo(8.5f, 11.5f)
                lineTo(11f, 14.5f)
                lineTo(14.5f, 10f)
                lineTo(19f, 16f)
                horizontalLineTo(5f)
                close()
                moveTo(8f, 8.5f)
                curveTo(8f, 7.67f, 8.67f, 7f, 9.5f, 7f)
                curveTo(10.33f, 7f, 11f, 7.67f, 11f, 8.5f)
                curveTo(11f, 9.33f, 10.33f, 10f, 9.5f, 10f)
                curveTo(8.67f, 10f, 8f, 9.33f, 8f, 8.5f)
                close()
            }
        }
    }

    val Book: ImageVector by lazy {
        icon("Bamboo.Book") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(4f)
                curveTo(20f, 2.9f, 19.1f, 2f, 18f, 2f)
                close()
                moveTo(8f, 4f)
                horizontalLineTo(11f)
                verticalLineTo(12f)
                lineTo(9.5f, 11f)
                lineTo(8f, 12f)
                close()
            }
        }
    }

    val Speaker: ImageVector by lazy {
        icon("Bamboo.Speaker") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                close()
                moveTo(16.5f, 12f)
                curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
                verticalLineTo(16.02f)
                curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f)
                close()
                moveTo(14f, 3.23f)
                verticalLineTo(5.29f)
                curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
                curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f)
                verticalLineTo(20.77f)
                curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
                curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
                close()
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("Bamboo.ChevronRight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.5f, 6f)
                lineTo(8.09f, 7.41f)
                lineTo(12.67f, 12f)
                lineTo(8.09f, 16.59f)
                lineTo(9.5f, 18f)
                lineTo(15.5f, 12f)
                close()
            }
        }
    }

    val Waveform: ImageVector by lazy {
        icon("Bamboo.Waveform") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 10f)
                horizontalLineTo(5f)
                verticalLineTo(14f)
                horizontalLineTo(3f)
                close()
                moveTo(6f, 7f)
                horizontalLineTo(8f)
                verticalLineTo(17f)
                horizontalLineTo(6f)
                close()
                moveTo(9f, 4f)
                horizontalLineTo(11f)
                verticalLineTo(20f)
                horizontalLineTo(9f)
                close()
                moveTo(12f, 8f)
                horizontalLineTo(14f)
                verticalLineTo(16f)
                horizontalLineTo(12f)
                close()
                moveTo(15f, 5f)
                horizontalLineTo(17f)
                verticalLineTo(19f)
                horizontalLineTo(15f)
                close()
                moveTo(18f, 10f)
                horizontalLineTo(20f)
                verticalLineTo(14f)
                horizontalLineTo(18f)
                close()
            }
        }
    }

    val Database: ImageVector by lazy {
        icon("Bamboo.Database") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 3f)
                curveTo(7.58f, 3f, 4f, 4.79f, 4f, 7f)
                verticalLineTo(17f)
                curveTo(4f, 19.21f, 7.58f, 21f, 12f, 21f)
                curveTo(16.42f, 21f, 20f, 19.21f, 20f, 17f)
                verticalLineTo(7f)
                curveTo(20f, 4.79f, 16.42f, 3f, 12f, 3f)
                close()
                moveTo(12f, 5f)
                curveTo(15.87f, 5f, 18f, 6.28f, 18f, 7f)
                curveTo(18f, 7.72f, 15.87f, 9f, 12f, 9f)
                curveTo(8.13f, 9f, 6f, 7.72f, 6f, 7f)
                curveTo(6f, 6.28f, 8.13f, 5f, 12f, 5f)
                close()
                moveTo(6f, 10.5f)
                curveTo(7.9f, 11.7f, 10.3f, 12f, 12f, 12f)
                curveTo(13.7f, 12f, 16.1f, 11.7f, 18f, 10.5f)
                verticalLineTo(13f)
                curveTo(18f, 13.72f, 15.87f, 15f, 12f, 15f)
                curveTo(8.13f, 15f, 6f, 13.72f, 6f, 13f)
                close()
                moveTo(6f, 15.5f)
                curveTo(7.9f, 16.7f, 10.3f, 17f, 12f, 17f)
                curveTo(13.7f, 17f, 16.1f, 16.7f, 18f, 15.5f)
                verticalLineTo(17f)
                curveTo(18f, 17.72f, 15.87f, 19f, 12f, 19f)
                curveTo(8.13f, 19f, 6f, 17.72f, 6f, 17f)
                close()
            }
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bamboo.Bolt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13f, 2f)
                lineTo(4.5f, 13.5f)
                horizontalLineTo(10f)
                lineTo(9f, 22f)
                lineTo(19.5f, 9.5f)
                horizontalLineTo(13.5f)
                close()
            }
        }
    }

    val Lens: ImageVector by lazy {
        icon("Bamboo.Lens") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f)
                horizontalLineTo(9f)
                verticalLineTo(5f)
                horizontalLineTo(5f)
                verticalLineTo(9f)
                close()
                moveTo(19f, 3f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f)
                verticalLineTo(9f)
                horizontalLineTo(19f)
                verticalLineTo(5f)
                horizontalLineTo(15f)
                verticalLineTo(3f)
                close()
                moveTo(19f, 19f)
                verticalLineTo(15f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(15f)
                verticalLineTo(19f)
                close()
                moveTo(5f, 19f)
                horizontalLineTo(9f)
                verticalLineTo(21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(15f)
                horizontalLineTo(5f)
                close()
                moveTo(12f, 8f)
                curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f)
                curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
                curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
                curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f)
                close()
            }
        }
    }

    val Radicals: ImageVector by lazy {
        icon("Bamboo.Radicals") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15.5f, 3.5f)
                lineTo(10.5f, 8f)
                moveTo(12.2f, 7.4f)
                curveTo(11.4f, 11.5f, 10.7f, 15.8f, 9f, 20.5f)
            }
        }
    }

    val Review: ImageVector by lazy {
        icon("Bamboo.Review") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
            ) {
                moveTo(8.5f, 3.5f)
                horizontalLineTo(19f)
                curveTo(20.1f, 3.5f, 21f, 4.4f, 21f, 5.5f)
                verticalLineTo(14f)
                curveTo(21f, 15.1f, 20.1f, 16f, 19f, 16f)
                horizontalLineTo(17.5f)
                moveTo(3f, 8.5f)
                curveTo(3f, 7.4f, 3.9f, 6.5f, 5f, 6.5f)
                horizontalLineTo(14f)
                curveTo(15.1f, 6.5f, 16f, 7.4f, 16f, 8.5f)
                verticalLineTo(18.5f)
                curveTo(16f, 19.6f, 15.1f, 20.5f, 14f, 20.5f)
                horizontalLineTo(5f)
                curveTo(3.9f, 20.5f, 3f, 19.6f, 3f, 18.5f)
                close()
                moveTo(6.5f, 10.5f)
                horizontalLineTo(12.5f)
                moveTo(6.5f, 14f)
                horizontalLineTo(10.5f)
            }
        }
    }

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
}
