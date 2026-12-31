package com.focusly.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lucide-inspired 24dp stroke iconography library for FOCUSLY.
 * Every primary navigation, quick action, and feature icon uses crisp rounded strokes.
 */
object FocuslyIcons {
    private fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(d: String, width: Float = 1.9f) {
        // Note: Compose path helper expects builder commands; use pathData helpers below.
    }

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9.5f)
                verticalLineTo(19f)
                curveTo(5f, 20.1f, 5.9f, 21f, 7f, 21f)
                horizontalLineTo(17f)
                curveTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                verticalLineTo(9.5f)
                moveTo(9.5f, 21f)
                verticalLineTo(15f)
                horizontalLineTo(14.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        strokeIcon("Timer") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 2.5f)
                horizontalLineTo(14f)
                moveTo(12f, 2.5f)
                verticalLineTo(5.5f)
                moveTo(12f, 13.5f)
                lineTo(15.2f, 10.3f)
                moveTo(12f, 6f)
                curveTo(16.4f, 6f, 20f, 9.6f, 20f, 14f)
                curveTo(20f, 18.4f, 16.4f, 22f, 12f, 22f)
                curveTo(7.6f, 22f, 4f, 18.4f, 4f, 14f)
                curveTo(4f, 9.6f, 7.6f, 6f, 12f, 6f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        strokeIcon("Sparkles") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(12.2f, 7.4f, 14.6f, 9.8f, 19f, 10f)
                curveTo(14.6f, 10.2f, 12.2f, 12.6f, 12f, 17f)
                curveTo(11.8f, 12.6f, 9.4f, 10.2f, 5f, 10f)
                curveTo(9.4f, 9.8f, 11.8f, 7.4f, 12f, 3f)
                close()
                moveTo(19f, 16f)
                lineTo(19.6f, 17.9f)
                lineTo(21.5f, 18.5f)
                lineTo(19.6f, 19.1f)
                lineTo(19f, 21f)
                lineTo(18.4f, 19.1f)
                lineTo(16.5f, 18.5f)
                lineTo(18.4f, 17.9f)
                close()
                moveTo(5.5f, 4f)
                lineTo(6f, 5.5f)
                lineTo(7.5f, 6f)
                lineTo(6f, 6.5f)
                lineTo(5.5f, 8f)
                lineTo(5f, 6.5f)
                lineTo(3.5f, 6f)
                lineTo(5f, 5.5f)
                close()
            }
        }
    }

    val Profile: ImageVector by lazy {
        strokeIcon("Profile") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                curveTo(14.2f, 4f, 16f, 5.8f, 16f, 8f)
                curveTo(16f, 10.2f, 14.2f, 12f, 12f, 12f)
                curveTo(9.8f, 12f, 8f, 10.2f, 8f, 8f)
                curveTo(8f, 5.8f, 9.8f, 4f, 12f, 4f)
                close()
                moveTo(4.5f, 20f)
                curveTo(4.5f, 16.4f, 7.9f, 14f, 12f, 14f)
                curveTo(16.1f, 14f, 19.5f, 16.4f, 19.5f, 20f)
            }
        }
    }

    val Cards: ImageVector by lazy {
        strokeIcon("Cards") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 7f)
                horizontalLineTo(18f)
                curveTo(19.1f, 7f, 20f, 7.9f, 20f, 9f)
                verticalLineTo(18f)
                curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
                horizontalLineTo(6f)
                curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f)
                verticalLineTo(9f)
                curveTo(4f, 7.9f, 4.9f, 7f, 6f, 7f)
                close()
                moveTo(7f, 4f)
                horizontalLineTo(17f)
                moveTo(8f, 12f)
                horizontalLineTo(16f)
                moveTo(8f, 15.5f)
                horizontalLineTo(13f)
            }
        }
    }

    val Note: ImageVector by lazy {
        strokeIcon("Note") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                horizontalLineTo(15f)
                lineTo(19f, 7f)
                verticalLineTo(19f)
                curveTo(19f, 20.1f, 18.1f, 21f, 17f, 21f)
                horizontalLineTo(6f)
                curveTo(4.9f, 21f, 4f, 20.1f, 4f, 19f)
                verticalLineTo(5f)
                curveTo(4f, 3.9f, 4.9f, 3f, 6f, 3f)
                close()
                moveTo(14.5f, 3f)
                verticalLineTo(7.5f)
                horizontalLineTo(19f)
                moveTo(8f, 12f)
                horizontalLineTo(15f)
                moveTo(8f, 16f)
                horizontalLineTo(13f)
            }
        }
    }

    val Quiz: ImageVector by lazy {
        strokeIcon("Quiz") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(17f, 3f, 21f, 7f, 21f, 12f)
                curveTo(21f, 17f, 17f, 21f, 12f, 21f)
                curveTo(7f, 21f, 3f, 17f, 3f, 12f)
                curveTo(3f, 7f, 7f, 3f, 12f, 3f)
                close()
                moveTo(9.5f, 9.2f)
                curveTo(9.5f, 7.8f, 10.6f, 6.8f, 12f, 6.8f)
                curveTo(13.4f, 6.8f, 14.5f, 7.8f, 14.5f, 9.1f)
                curveTo(14.5f, 10.5f, 13.1f, 11.2f, 12f, 12f)
                verticalLineTo(13.4f)
                moveTo(12f, 16.8f)
                verticalLineTo(17f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("Calendar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                curveTo(20.1f, 5f, 21f, 5.9f, 21f, 7f)
                verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
                horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
                verticalLineTo(7f)
                curveTo(3f, 5.9f, 3.9f, 5f, 5f, 5f)
                close()
                moveTo(8f, 2.5f)
                verticalLineTo(6f)
                moveTo(16f, 2.5f)
                verticalLineTo(6f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
                moveTo(8f, 14.5f)
                horizontalLineTo(10f)
                moveTo(14f, 14.5f)
                horizontalLineTo(16f)
            }
        }
    }

    val Music: ImageVector by lazy {
        strokeIcon("Music") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f)
                verticalLineTo(6f)
                lineTo(20f, 3.5f)
                verticalLineTo(16f)
                moveTo(9f, 18f)
                curveTo(9f, 19.6f, 7.6f, 21f, 6f, 21f)
                curveTo(4.4f, 21f, 3f, 19.6f, 3f, 18f)
                curveTo(3f, 16.4f, 4.4f, 15f, 6f, 15f)
                curveTo(7.6f, 15f, 9f, 16.4f, 9f, 18f)
                close()
                moveTo(20f, 16f)
                curveTo(20f, 17.6f, 18.6f, 19f, 17f, 19f)
                curveTo(15.4f, 19f, 14f, 17.6f, 14f, 16f)
                curveTo(14f, 14.4f, 15.4f, 13f, 17f, 13f)
                curveTo(18.6f, 13f, 20f, 14.4f, 20f, 16f)
                close()
            }
        }
    }

    val Analytics: ImageVector by lazy {
        strokeIcon("Analytics") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f)
                horizontalLineTo(20f)
                moveTo(7f, 20f)
                verticalLineTo(13f)
                moveTo(12f, 20f)
                verticalLineTo(7f)
                moveTo(17f, 20f)
                verticalLineTo(10f)
            }
        }
    }

    val Trophy: ImageVector by lazy {
        strokeIcon("Trophy") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4f)
                horizontalLineTo(17f)
                verticalLineTo(10f)
                curveTo(17f, 12.8f, 14.8f, 15f, 12f, 15f)
                curveTo(9.2f, 15f, 7f, 12.8f, 7f, 10f)
                close()
                moveTo(7f, 6f)
                horizontalLineTo(4.5f)
                curveTo(4.5f, 9f, 5.5f, 10.5f, 7f, 10.5f)
                moveTo(17f, 6f)
                horizontalLineTo(19.5f)
                curveTo(19.5f, 9f, 18.5f, 10.5f, 17f, 10.5f)
                moveTo(12f, 15f)
                verticalLineTo(20f)
                moveTo(8f, 20f)
                horizontalLineTo(16f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        strokeIcon("Flame") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                curveTo(15f, 6.2f, 18.5f, 9.2f, 18.5f, 13.8f)
                curveTo(18.5f, 17.8f, 15.6f, 21f, 12f, 21f)
                curveTo(8.4f, 21f, 5.5f, 17.8f, 5.5f, 13.8f)
                curveTo(5.5f, 11.4f, 6.8f, 9.2f, 8.2f, 7.6f)
                curveTo(8.3f, 9.8f, 9.7f, 10.8f, 10.8f, 10.2f)
                curveTo(11f, 7.4f, 10.6f, 4.9f, 12f, 2.5f)
                close()
            }
        }
    }

    val GraduationCap: ImageVector by lazy {
        strokeIcon("GraduationCap") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 10f)
                lineTo(12f, 5f)
                lineTo(22f, 10f)
                lineTo(12f, 15f)
                close()
                moveTo(6f, 12f)
                verticalLineTo(16.5f)
                curveTo(6f, 18f, 8.7f, 19.5f, 12f, 19.5f)
                curveTo(15.3f, 19.5f, 18f, 18f, 18f, 16.5f)
                verticalLineTo(12f)
                moveTo(22f, 10f)
                verticalLineTo(15f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("Bell") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 16.5f)
                horizontalLineTo(6f)
                lineTo(7.5f, 14f)
                verticalLineTo(10f)
                curveTo(7.5f, 7.2f, 9.5f, 5f, 12f, 5f)
                curveTo(14.5f, 5f, 16.5f, 7.2f, 16.5f, 10f)
                verticalLineTo(14f)
                close()
                moveTo(10f, 19f)
                curveTo(10.5f, 20.1f, 11.2f, 20.7f, 12f, 20.7f)
                curveTo(12.8f, 20.7f, 13.5f, 20.1f, 14f, 19f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(11f, 4f)
                curveTo(14.9f, 4f, 18f, 7.1f, 18f, 11f)
                curveTo(18f, 14.9f, 14.9f, 18f, 11f, 18f)
                curveTo(7.1f, 18f, 4f, 14.9f, 4f, 11f)
                curveTo(4f, 7.1f, 7.1f, 4f, 11f, 4f)
                close()
                moveTo(20.5f, 20.5f)
                lineTo(16.2f, 16.2f)
            }
        }
    }

    val Leaf: ImageVector by lazy {
        strokeIcon("Leaf") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 19f)
                curveTo(5f, 10f, 11f, 4f, 20f, 4f)
                curveTo(20f, 13f, 14f, 19f, 5f, 19f)
                close()
                moveTo(5f, 19f)
                lineTo(13f, 11f)
            }
        }
    }

    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f)
                lineTo(8f, 12f)
                lineTo(15f, 19f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Send: ImageVector by lazy {
        strokeIcon("Send") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 3f)
                lineTo(10f, 14f)
                moveTo(21f, 3f)
                lineTo(14.5f, 21f)
                lineTo(10f, 14f)
                lineTo(3f, 9.5f)
                close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        strokeIcon("Mic") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                curveTo(13.7f, 3f, 15f, 4.3f, 15f, 6f)
                verticalLineTo(11f)
                curveTo(15f, 12.7f, 13.7f, 14f, 12f, 14f)
                curveTo(10.3f, 14f, 9f, 12.7f, 9f, 11f)
                verticalLineTo(6f)
                curveTo(9f, 4.3f, 10.3f, 3f, 12f, 3f)
                close()
                moveTo(6f, 11f)
                curveTo(6f, 14.3f, 8.7f, 17f, 12f, 17f)
                curveTo(15.3f, 17f, 18f, 14.3f, 18f, 11f)
                moveTo(12f, 17f)
                verticalLineTo(21f)
                moveTo(8.5f, 21f)
                horizontalLineTo(15.5f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        strokeIcon("Camera") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f)
                horizontalLineTo(7f)
                lineTo(9f, 5.5f)
                horizontalLineTo(15f)
                lineTo(17f, 8f)
                horizontalLineTo(20f)
                curveTo(21.1f, 8f, 22f, 8.9f, 22f, 10f)
                verticalLineTo(18f)
                curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
                horizontalLineTo(4f)
                curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
                verticalLineTo(10f)
                curveTo(2f, 8.9f, 2.9f, 8f, 4f, 8f)
                close()
                moveTo(12f, 10.5f)
                curveTo(13.9f, 10.5f, 15.5f, 12.1f, 15.5f, 14f)
                curveTo(15.5f, 15.9f, 13.9f, 17.5f, 12f, 17.5f)
                curveTo(10.1f, 17.5f, 8.5f, 15.9f, 8.5f, 14f)
                curveTo(8.5f, 12.1f, 10.1f, 10.5f, 12f, 10.5f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                verticalLineTo(15f)
                moveTo(7.5f, 10.5f)
                lineTo(12f, 15f)
                lineTo(16.5f, 10.5f)
                moveTo(4f, 19f)
                horizontalLineTo(20f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8.5f)
                curveTo(13.9f, 8.5f, 15.5f, 10.1f, 15.5f, 12f)
                curveTo(15.5f, 13.9f, 13.9f, 15.5f, 12f, 15.5f)
                curveTo(10.1f, 15.5f, 8.5f, 13.9f, 8.5f, 12f)
                curveTo(8.5f, 10.1f, 10.1f, 8.5f, 12f, 8.5f)
                close()
                moveTo(12f, 2.5f)
                verticalLineTo(5f)
                moveTo(12f, 19f)
                verticalLineTo(21.5f)
                moveTo(4.9f, 4.9f)
                lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f)
                lineTo(19.1f, 19.1f)
                moveTo(2.5f, 12f)
                horizontalLineTo(5f)
                moveTo(19f, 12f)
                horizontalLineTo(21.5f)
                moveTo(4.9f, 19.1f)
                lineTo(6.7f, 17.3f)
                moveTo(17.3f, 6.7f)
                lineTo(19.1f, 4.9f)
            }
        }
    }
}
