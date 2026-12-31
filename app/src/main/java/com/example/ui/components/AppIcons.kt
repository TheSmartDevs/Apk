package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Tutor Pay — Unified Professional Icon System.
 * Crafted on a consistent 24x24 optical grid with uniform 2.0dp rounded stroke geometry
 * (Lucide / Phosphor-inspired clean FinTech precision). Zero mixed icon libraries or styles.
 */
object AppIcons {

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 2.0f,
        builder: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = builder
        )
    }.build()

    // Helper for clean multi-path stroke icons
    private fun multiStroke(
        name: String,
        strokeWidth: Float = 2.0f,
        block: ImageVector.Builder.(Float) -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        block(strokeWidth)
    }.build()

    private fun ImageVector.Builder.s(sw: Float, builder: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = sw,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = builder
        )
    }

    val Home: ImageVector by lazy {
        multiStroke("AppHome") { sw ->
            s(sw) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(20f)
                arcTo(1f, 1f, 0f, false, true, 20f, 21f)
                horizontalLineTo(15f)
                verticalLineTo(14f)
                horizontalLineTo(9f)
                verticalLineTo(21f)
                horizontalLineTo(4f)
                arcTo(1f, 1f, 0f, false, true, 3f, 20f)
                close()
            }
        }
    }

    val Tutors: ImageVector by lazy {
        multiStroke("AppTutors") { sw ->
            // Primary user head
            s(sw) {
                moveTo(9f, 11f)
                arcTo(3.5f, 3.5f, 0f, true, false, 9f, 4f)
                arcTo(3.5f, 3.5f, 0f, true, false, 9f, 11f)
                close()
            }
            // Primary shoulders
            s(sw) {
                moveTo(2.5f, 20f)
                verticalLineTo(18.5f)
                arcTo(4f, 4f, 0f, false, true, 6.5f, 14.5f)
                horizontalLineTo(11.5f)
                arcTo(4f, 4f, 0f, false, true, 15.5f, 18.5f)
                verticalLineTo(20f)
            }
            // Secondary head
            s(sw) {
                moveTo(16.5f, 4.4f)
                arcTo(3.1f, 3.1f, 0f, false, true, 16.5f, 10.6f)
            }
            // Secondary shoulder
            s(sw) {
                moveTo(21.5f, 20f)
                verticalLineTo(18.5f)
                arcTo(3.5f, 3.5f, 0f, false, false, 18.8f, 15.1f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        multiStroke("AppCalendar") { sw ->
            s(sw) {
                moveTo(5f, 5f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 7f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 5f)
                close()
            }
            s(sw) { moveTo(8f, 2.5f); lineTo(8f, 6f) }
            s(sw) { moveTo(16f, 2.5f); lineTo(16f, 6f) }
            s(sw) { moveTo(3f, 10f); lineTo(21f, 10f) }
            // Check mark inside calendar
            s(sw) { moveTo(9f, 15.2f); lineTo(11.1f, 17.2f); lineTo(15.2f, 13.3f) }
        }
    }

    val Analytics: ImageVector by lazy {
        multiStroke("AppAnalytics") { sw ->
            s(sw) {
                moveTo(5f, 3f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 5f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                close()
            }
            s(sw) { moveTo(8f, 16.5f); lineTo(8f, 13f) }
            s(sw) { moveTo(12f, 16.5f); lineTo(12f, 8.5f) }
            s(sw) { moveTo(16f, 16.5f); lineTo(16f, 11f) }
        }
    }

    val Settings: ImageVector by lazy {
        multiStroke("AppSettings") { sw ->
            // Clean sliders icon (modern FinTech settings!)
            s(sw) { moveTo(4f, 6f); lineTo(10f, 6f) }
            s(sw) { moveTo(14f, 6f); lineTo(20f, 6f) }
            s(sw) {
                moveTo(12f, 8f)
                arcTo(2f, 2f, 0f, true, false, 12f, 4f)
                arcTo(2f, 2f, 0f, true, false, 12f, 8f)
                close()
            }
            s(sw) { moveTo(4f, 12f); lineTo(6f, 12f) }
            s(sw) { moveTo(10f, 12f); lineTo(20f, 12f) }
            s(sw) {
                moveTo(8f, 14f)
                arcTo(2f, 2f, 0f, true, false, 8f, 10f)
                arcTo(2f, 2f, 0f, true, false, 8f, 14f)
                close()
            }
            s(sw) { moveTo(4f, 18f); lineTo(14f, 18f) }
            s(sw) { moveTo(18f, 18f); lineTo(20f, 18f) }
            s(sw) {
                moveTo(16f, 20f)
                arcTo(2f, 2f, 0f, true, false, 16f, 16f)
                arcTo(2f, 2f, 0f, true, false, 16f, 20f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        multiStroke("AppBell") { sw ->
            s(sw) {
                moveTo(6f, 9f)
                arcTo(6f, 6f, 0f, false, true, 18f, 9f)
                curveTo(18f, 14f, 20f, 16f, 20f, 16.5f)
                horizontalLineTo(4f)
                curveTo(4f, 16f, 6f, 14f, 6f, 9f)
                close()
            }
            s(sw) {
                moveTo(10f, 19.5f)
                arcTo(2.2f, 2.2f, 0f, false, false, 14f, 19.5f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        multiStroke("AppWallet") { sw ->
            s(sw) {
                moveTo(4f, 6f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 8f)
                verticalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 19f, 20f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 18f)
                verticalLineTo(7f)
                arcTo(3f, 3f, 0f, false, true, 6f, 4f)
                horizontalLineTo(17f)
            }
            s(sw) {
                moveTo(21f, 11.5f)
                horizontalLineTo(16.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 16.5f, 14.5f)
                horizontalLineTo(21f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        multiStroke("AppRepeat") { sw ->
            s(sw) { moveTo(17f, 2.5f); lineTo(20.5f, 6f); lineTo(17f, 9.5f) }
            s(sw) {
                moveTo(4f, 11f)
                verticalLineTo(9f)
                arcTo(3f, 3f, 0f, false, true, 7f, 6f)
                horizontalLineTo(20f)
            }
            s(sw) { moveTo(7f, 21.5f); lineTo(3.5f, 18f); lineTo(7f, 14.5f) }
            s(sw) {
                moveTo(20f, 13f)
                verticalLineTo(15f)
                arcTo(3f, 3f, 0f, false, true, 17f, 18f)
                horizontalLineTo(4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        multiStroke("AppPlus", 2.3f) { sw ->
            s(sw) { moveTo(12f, 5f); lineTo(12f, 19f) }
            s(sw) { moveTo(5f, 12f); lineTo(19f, 12f) }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("AppChevronRight", 2.2f) {
            moveTo(9f, 6f)
            lineTo(15f, 12f)
            lineTo(9f, 18f)
        }
    }

    val Edit: ImageVector by lazy {
        multiStroke("AppEdit") { sw ->
            s(sw) {
                moveTo(15.5f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(8.5f, 19.5f)
                lineTo(4f, 20f)
                lineTo(4.5f, 15.5f)
                close()
            }
            s(sw) { moveTo(13.5f, 6.5f); lineTo(17.5f, 10.5f) }
        }
    }

    val Target: ImageVector by lazy {
        multiStroke("AppTarget") { sw ->
            s(sw) {
                moveTo(12f, 20f)
                arcTo(8f, 8f, 0f, true, false, 12f, 4f)
                arcTo(8f, 8f, 0f, true, false, 12f, 20f)
                close()
            }
            s(sw) {
                moveTo(12f, 16f)
                arcTo(4f, 4f, 0f, true, false, 12f, 8f)
                arcTo(4f, 4f, 0f, true, false, 12f, 16f)
                close()
            }
            s(sw) {
                moveTo(12f, 12.6f)
                arcTo(0.6f, 0.6f, 0f, true, false, 12f, 11.4f)
                arcTo(0.6f, 0.6f, 0f, true, false, 12f, 12.6f)
                close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        multiStroke("AppSun") { sw ->
            s(sw) {
                moveTo(12f, 16f)
                arcTo(4f, 4f, 0f, true, false, 12f, 8f)
                arcTo(4f, 4f, 0f, true, false, 12f, 16f)
                close()
            }
            s(sw) { moveTo(12f, 2.5f); lineTo(12f, 4.5f) }
            s(sw) { moveTo(12f, 19.5f); lineTo(12f, 21.5f) }
            s(sw) { moveTo(2.5f, 12f); lineTo(4.5f, 12f) }
            s(sw) { moveTo(19.5f, 12f); lineTo(21.5f, 12f) }
            s(sw) { moveTo(5.3f, 5.3f); lineTo(6.8f, 6.8f) }
            s(sw) { moveTo(17.2f, 17.2f); lineTo(18.7f, 18.7f) }
            s(sw) { moveTo(18.7f, 5.3f); lineTo(17.2f, 6.8f) }
            s(sw) { moveTo(6.8f, 17.2f); lineTo(5.3f, 18.7f) }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("AppMoon") {
            moveTo(20f, 14.5f)
            arcTo(7.5f, 7.5f, 0f, false, true, 9.5f, 4f)
            arcTo(8.2f, 8.2f, 0f, true, false, 20f, 14.5f)
            close()
        }
    }

    val Globe: ImageVector by lazy {
        multiStroke("AppGlobe") { sw ->
            s(sw) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
            }
            s(sw) { moveTo(3.2f, 12f); lineTo(20.8f, 12f) }
            s(sw) {
                moveTo(12f, 3f)
                curveTo(15f, 6.2f, 16.2f, 9f, 16.2f, 12f)
                curveTo(16.2f, 15f, 15f, 17.8f, 12f, 21f)
                curveTo(9f, 17.8f, 7.8f, 15f, 7.8f, 12f)
                curveTo(7.8f, 9f, 9f, 6.2f, 12f, 3f)
                close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        multiStroke("AppClock") { sw ->
            s(sw) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
            }
            s(sw) { moveTo(12f, 7f); lineTo(12f, 12.2f); lineTo(15.5f, 14f) }
        }
    }

    val CheckCircle: ImageVector by lazy {
        multiStroke("AppCheckCircle") { sw ->
            s(sw) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
            }
            s(sw) { moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.8f, 9.7f) }
        }
    }

    val CircleOutline: ImageVector by lazy {
        strokeIcon("AppCircleOutline") {
            moveTo(12f, 21f)
            arcTo(9f, 9f, 0f, true, false, 12f, 3f)
            arcTo(9f, 9f, 0f, true, false, 12f, 21f)
            close()
        }
    }

    val Search: ImageVector by lazy {
        multiStroke("AppSearch") { sw ->
            s(sw) {
                moveTo(11f, 18f)
                arcTo(7f, 7f, 0f, true, false, 11f, 4f)
                arcTo(7f, 7f, 0f, true, false, 11f, 18f)
                close()
            }
            s(sw) { moveTo(20f, 20f); lineTo(16.2f, 16.2f) }
        }
    }

    val Banknote: ImageVector by lazy {
        multiStroke("AppBanknote") { sw ->
            s(sw) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 22f, 8f)
                verticalLineTo(16f)
                arcTo(2f, 2f, 0f, false, true, 20f, 18f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 16f)
                verticalLineTo(8f)
                arcTo(2f, 2f, 0f, false, true, 4f, 6f)
                close()
            }
            s(sw) {
                moveTo(12f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, true, false, 12f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, true, false, 12f, 14.5f)
                close()
            }
            s(sw) { moveTo(6f, 12f); lineTo(6.01f, 12f) }
            s(sw) { moveTo(18f, 12f); lineTo(18.01f, 12f) }
        }
    }

    val User: ImageVector by lazy {
        multiStroke("AppUser") { sw ->
            s(sw) {
                moveTo(12f, 11f)
                arcTo(4f, 4f, 0f, true, false, 12f, 3f)
                arcTo(4f, 4f, 0f, true, false, 12f, 11f)
                close()
            }
            s(sw) {
                moveTo(4f, 20.5f)
                verticalLineTo(19f)
                arcTo(5f, 5f, 0f, false, true, 9f, 14f)
                horizontalLineTo(15f)
                arcTo(5f, 5f, 0f, false, true, 20f, 19f)
                verticalLineTo(20.5f)
            }
        }
    }
}
