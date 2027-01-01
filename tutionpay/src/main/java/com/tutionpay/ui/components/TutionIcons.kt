package com.tutionpay.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Tution Pay — Unified Professional Icon System.
 * Crafted on a consistent 24x24 optical grid with uniform 2.0dp rounded stroke geometry
 * matching Tutor Pay's AppIcons precision. Zero mixed icon styles or emojis.
 */
object TutionIcons {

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
    ).apply { block(strokeWidth) }.build()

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

    // Navigation & Core
    val Home: ImageVector by lazy {
        multiStroke("TpHome") { sw ->
            s(sw) {
                moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
                verticalLineTo(20f); arcTo(1f, 1f, 0f, false, true, 20f, 21f)
                horizontalLineTo(15f); verticalLineTo(14f); horizontalLineTo(9f)
                verticalLineTo(21f); horizontalLineTo(4f); arcTo(1f, 1f, 0f, false, true, 3f, 20f)
                close()
            }
        }
    }

    val Students: ImageVector by lazy {
        multiStroke("TpStudents") { sw ->
            s(sw) { moveTo(9f, 11f); arcTo(3.5f, 3.5f, 0f, true, false, 9f, 4f); arcTo(3.5f, 3.5f, 0f, true, false, 9f, 11f); close() }
            s(sw) { moveTo(2.5f, 20f); verticalLineTo(18.5f); arcTo(4f, 4f, 0f, false, true, 6.5f, 14.5f); horizontalLineTo(11.5f); arcTo(4f, 4f, 0f, false, true, 15.5f, 18.5f); verticalLineTo(20f) }
            s(sw) { moveTo(16.5f, 4.4f); arcTo(3.1f, 3.1f, 0f, false, true, 16.5f, 10.6f) }
            s(sw) { moveTo(21.5f, 20f); verticalLineTo(18.5f); arcTo(3.5f, 3.5f, 0f, false, false, 18.8f, 15.1f) }
        }
    }

    val UserPlus: ImageVector by lazy {
        multiStroke("TpUserPlus") { sw ->
            s(sw) { moveTo(9.5f, 11f); arcTo(3.6f, 3.6f, 0f, true, false, 9.5f, 3.8f); arcTo(3.6f, 3.6f, 0f, true, false, 9.5f, 11f); close() }
            s(sw) { moveTo(2.5f, 20f); verticalLineTo(18.5f); arcTo(4f, 4f, 0f, false, true, 6.5f, 14.5f); horizontalLineTo(12.5f); arcTo(4f, 4f, 0f, false, true, 16.5f, 18.5f); verticalLineTo(20f) }
            s(sw) { moveTo(19f, 8f); lineTo(19f, 14f) }
            s(sw) { moveTo(16f, 11f); lineTo(22f, 11f) }
        }
    }

    val User: ImageVector by lazy {
        multiStroke("TpUser") { sw ->
            s(sw) { moveTo(12f, 11f); arcTo(4f, 4f, 0f, true, false, 12f, 3f); arcTo(4f, 4f, 0f, true, false, 12f, 11f); close() }
            s(sw) { moveTo(4f, 20.5f); verticalLineTo(19f); arcTo(5f, 5f, 0f, false, true, 9f, 14f); horizontalLineTo(15f); arcTo(5f, 5f, 0f, false, true, 20f, 19f); verticalLineTo(20.5f) }
        }
    }

    val Wallet: ImageVector by lazy {
        multiStroke("TpWallet") { sw ->
            s(sw) {
                moveTo(4f, 6f); horizontalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 21f, 8f)
                verticalLineTo(18f); arcTo(2f, 2f, 0f, false, true, 19f, 20f)
                horizontalLineTo(5f); arcTo(2f, 2f, 0f, false, true, 3f, 18f)
                verticalLineTo(7f); arcTo(3f, 3f, 0f, false, true, 6f, 4f); horizontalLineTo(17f)
            }
            s(sw) { moveTo(21f, 11.5f); horizontalLineTo(16.5f); arcTo(1.5f, 1.5f, 0f, false, false, 16.5f, 14.5f); horizontalLineTo(21f) }
        }
    }

    val Banknote: ImageVector by lazy {
        multiStroke("TpBanknote") { sw ->
            s(sw) {
                moveTo(4f, 6f); horizontalLineTo(20f); arcTo(2f, 2f, 0f, false, true, 22f, 8f)
                verticalLineTo(16f); arcTo(2f, 2f, 0f, false, true, 20f, 18f)
                horizontalLineTo(4f); arcTo(2f, 2f, 0f, false, true, 2f, 16f)
                verticalLineTo(8f); arcTo(2f, 2f, 0f, false, true, 4f, 6f); close()
            }
            s(sw) { moveTo(12f, 14.5f); arcTo(2.5f, 2.5f, 0f, true, false, 12f, 9.5f); arcTo(2.5f, 2.5f, 0f, true, false, 12f, 14.5f); close() }
            s(sw) { moveTo(6f, 12f); lineTo(6.01f, 12f) }
            s(sw) { moveTo(18f, 12f); lineTo(18.01f, 12f) }
        }
    }

    val Analytics: ImageVector by lazy {
        multiStroke("TpAnalytics") { sw ->
            s(sw) {
                moveTo(5f, 3f); horizontalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 21f, 5f)
                verticalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f); arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(5f); arcTo(2f, 2f, 0f, false, true, 5f, 3f); close()
            }
            s(sw) { moveTo(8f, 16.5f); lineTo(8f, 13f) }
            s(sw) { moveTo(12f, 16.5f); lineTo(12f, 8.5f) }
            s(sw) { moveTo(16f, 16.5f); lineTo(16f, 11f) }
        }
    }

    val Settings: ImageVector by lazy {
        multiStroke("TpSettings") { sw ->
            s(sw) { moveTo(4f, 6f); lineTo(10f, 6f) }; s(sw) { moveTo(14f, 6f); lineTo(20f, 6f) }
            s(sw) { moveTo(12f, 8f); arcTo(2f, 2f, 0f, true, false, 12f, 4f); arcTo(2f, 2f, 0f, true, false, 12f, 8f); close() }
            s(sw) { moveTo(4f, 12f); lineTo(6f, 12f) }; s(sw) { moveTo(10f, 12f); lineTo(20f, 12f) }
            s(sw) { moveTo(8f, 14f); arcTo(2f, 2f, 0f, true, false, 8f, 10f); arcTo(2f, 2f, 0f, true, false, 8f, 14f); close() }
            s(sw) { moveTo(4f, 18f); lineTo(14f, 18f) }; s(sw) { moveTo(18f, 18f); lineTo(20f, 18f) }
            s(sw) { moveTo(16f, 20f); arcTo(2f, 2f, 0f, true, false, 16f, 16f); arcTo(2f, 2f, 0f, true, false, 16f, 20f); close() }
        }
    }

    val Bell: ImageVector by lazy {
        multiStroke("TpBell") { sw ->
            s(sw) {
                moveTo(6f, 9f); arcTo(6f, 6f, 0f, false, true, 18f, 9f)
                curveTo(18f, 14f, 20f, 16f, 20f, 16.5f); horizontalLineTo(4f)
                curveTo(4f, 16f, 6f, 14f, 6f, 9f); close()
            }
            s(sw) { moveTo(10f, 19.5f); arcTo(2.2f, 2.2f, 0f, false, false, 14f, 19.5f) }
        }
    }

    val Sun: ImageVector by lazy {
        multiStroke("TpSun") { sw ->
            s(sw) { moveTo(12f, 16f); arcTo(4f, 4f, 0f, true, false, 12f, 8f); arcTo(4f, 4f, 0f, true, false, 12f, 16f); close() }
            s(sw) { moveTo(12f, 2.5f); lineTo(12f, 4.5f) }; s(sw) { moveTo(12f, 19.5f); lineTo(12f, 21.5f) }
            s(sw) { moveTo(2.5f, 12f); lineTo(4.5f, 12f) }; s(sw) { moveTo(19.5f, 12f); lineTo(21.5f, 12f) }
            s(sw) { moveTo(5.3f, 5.3f); lineTo(6.8f, 6.8f) }; s(sw) { moveTo(17.2f, 17.2f); lineTo(18.7f, 18.7f) }
            s(sw) { moveTo(18.7f, 5.3f); lineTo(17.2f, 6.8f) }; s(sw) { moveTo(6.8f, 17.2f); lineTo(5.3f, 18.7f) }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("TpMoon") {
            moveTo(20f, 14.5f); arcTo(7.5f, 7.5f, 0f, false, true, 9.5f, 4f)
            arcTo(8.2f, 8.2f, 0f, true, false, 20f, 14.5f); close()
        }
    }

    val Plus: ImageVector by lazy {
        multiStroke("TpPlus", 2.3f) { sw ->
            s(sw) { moveTo(12f, 5f); lineTo(12f, 19f) }
            s(sw) { moveTo(5f, 12f); lineTo(19f, 12f) }
        }
    }

    val Close: ImageVector by lazy {
        multiStroke("TpClose", 2.1f) { sw ->
            s(sw) { moveTo(18f, 6f); lineTo(6f, 18f) }
            s(sw) { moveTo(6f, 6f); lineTo(18f, 18f) }
        }
    }

    val Search: ImageVector by lazy {
        multiStroke("TpSearch") { sw ->
            s(sw) { moveTo(11f, 18f); arcTo(7f, 7f, 0f, true, false, 11f, 4f); arcTo(7f, 7f, 0f, true, false, 11f, 18f); close() }
            s(sw) { moveTo(20f, 20f); lineTo(16.2f, 16.2f) }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("TpChevronLeft", 2.2f) { moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f) }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("TpChevronRight", 2.2f) { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) }
    }

    val ArrowLeft: ImageVector by lazy {
        multiStroke("TpArrowLeft", 2.1f) { sw ->
            s(sw) { moveTo(19f, 12f); lineTo(5f, 12f) }
            s(sw) { moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }
        }
    }

    val ArrowUp: ImageVector by lazy {
        multiStroke("TpArrowUp", 2.1f) { sw ->
            s(sw) { moveTo(12f, 19f); lineTo(12f, 5f) }
            s(sw) { moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f) }
        }
    }

    val ArrowDown: ImageVector by lazy {
        multiStroke("TpArrowDown", 2.1f) { sw ->
            s(sw) { moveTo(12f, 5f); lineTo(12f, 19f) }
            s(sw) { moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f) }
        }
    }

    val Calendar: ImageVector by lazy {
        multiStroke("TpCalendar") { sw ->
            s(sw) {
                moveTo(5f, 5f); horizontalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 21f, 7f)
                verticalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f); arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(7f); arcTo(2f, 2f, 0f, false, true, 5f, 5f); close()
            }
            s(sw) { moveTo(8f, 2.5f); lineTo(8f, 6f) }
            s(sw) { moveTo(16f, 2.5f); lineTo(16f, 6f) }
            s(sw) { moveTo(3f, 10f); lineTo(21f, 10f) }
        }
    }

    val CalendarCheck: ImageVector by lazy {
        multiStroke("TpCalendarCheck") { sw ->
            s(sw) {
                moveTo(5f, 5f); horizontalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 21f, 7f)
                verticalLineTo(19f); arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f); arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(7f); arcTo(2f, 2f, 0f, false, true, 5f, 5f); close()
            }
            s(sw) { moveTo(8f, 2.5f); lineTo(8f, 6f) }
            s(sw) { moveTo(16f, 2.5f); lineTo(16f, 6f) }
            s(sw) { moveTo(3f, 10f); lineTo(21f, 10f) }
            s(sw) { moveTo(9f, 15.2f); lineTo(11.1f, 17.2f); lineTo(15.2f, 13.3f) }
        }
    }

    val Clock: ImageVector by lazy {
        multiStroke("TpClock") { sw ->
            s(sw) { moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, false, 12f, 3f); arcTo(9f, 9f, 0f, true, false, 12f, 21f); close() }
            s(sw) { moveTo(12f, 7f); lineTo(12f, 12.2f); lineTo(15.5f, 14f) }
        }
    }

    val History: ImageVector by lazy {
        multiStroke("TpHistory") { sw ->
            s(sw) { moveTo(3f, 12f); arcTo(9f, 9f, 0f, true, false, 6f, 5.3f); lineTo(3f, 8f) }
            s(sw) { moveTo(3f, 3f); lineTo(3f, 8f); lineTo(8f, 8f) }
            s(sw) { moveTo(12f, 7.5f); lineTo(12f, 12.5f); lineTo(15.5f, 14.5f) }
        }
    }

    val Checklist: ImageVector by lazy {
        multiStroke("TpChecklist") { sw ->
            s(sw) { moveTo(4f, 6.5f); lineTo(6f, 8.5f); lineTo(9.5f, 5f) }
            s(sw) { moveTo(12.5f, 7f); lineTo(20f, 7f) }
            s(sw) { moveTo(4f, 12.5f); lineTo(6f, 14.5f); lineTo(9.5f, 11f) }
            s(sw) { moveTo(12.5f, 13f); lineTo(20f, 13f) }
            s(sw) { moveTo(4f, 18.5f); lineTo(6f, 20.5f); lineTo(9.5f, 17f) }
            s(sw) { moveTo(12.5f, 19f); lineTo(20f, 19f) }
        }
    }

    val GraduationCap: ImageVector by lazy {
        multiStroke("TpGradCap") { sw ->
            s(sw) { moveTo(22f, 10f); lineTo(12f, 5f); lineTo(2f, 10f); lineTo(12f, 15f); close() }
            s(sw) { moveTo(6f, 12f); verticalLineTo(17f); curveTo(6f, 18.5f, 8.7f, 20f, 12f, 20f); curveTo(15.3f, 20f, 18f, 18.5f, 18f, 17f); verticalLineTo(12f) }
            s(sw) { moveTo(22f, 10f); verticalLineTo(16f) }
        }
    }

    val Building: ImageVector by lazy {
        multiStroke("TpBuilding") { sw ->
            s(sw) { moveTo(3f, 21f); lineTo(21f, 21f) }
            s(sw) { moveTo(5f, 21f); lineTo(5f, 7f); lineTo(12f, 3f); lineTo(19f, 7f); lineTo(19f, 21f) }
            s(sw) { moveTo(9f, 11f); lineTo(9.01f, 11f) }; s(sw) { moveTo(15f, 11f); lineTo(15.01f, 11f) }
            s(sw) { moveTo(10f, 21f); verticalLineTo(16f); horizontalLineTo(14f); verticalLineTo(21f) }
        }
    }

    val Layers: ImageVector by lazy {
        multiStroke("TpLayers") { sw ->
            s(sw) { moveTo(12f, 3f); lineTo(21f, 7.5f); lineTo(12f, 12f); lineTo(3f, 7.5f); close() }
            s(sw) { moveTo(3f, 12.5f); lineTo(12f, 17f); lineTo(21f, 12.5f) }
            s(sw) { moveTo(3f, 17f); lineTo(12f, 21.5f); lineTo(21f, 17f) }
        }
    }

    val FilePdf: ImageVector by lazy {
        multiStroke("TpFilePdf") { sw ->
            s(sw) {
                moveTo(14f, 3f); horizontalLineTo(6f); arcTo(2f, 2f, 0f, false, false, 4f, 5f)
                verticalLineTo(19f); arcTo(2f, 2f, 0f, false, false, 6f, 21f)
                horizontalLineTo(18f); arcTo(2f, 2f, 0f, false, false, 20f, 19f)
                verticalLineTo(9f); close()
            }
            s(sw) { moveTo(14f, 3f); verticalLineTo(9f); horizontalLineTo(20f) }
            s(sw) { moveTo(8f, 14f); lineTo(16f, 14f) }
            s(sw) { moveTo(8f, 17.5f); lineTo(13f, 17.5f) }
        }
    }

    val Receipt: ImageVector by lazy {
        multiStroke("TpReceipt") { sw ->
            s(sw) {
                moveTo(5f, 3f); horizontalLineTo(19f); verticalLineTo(21f)
                lineTo(16f, 19f); lineTo(12f, 21f); lineTo(8f, 19f); lineTo(5f, 21f); close()
            }
            s(sw) { moveTo(9f, 8f); lineTo(15f, 8f) }
            s(sw) { moveTo(9f, 12f); lineTo(15f, 12f) }
            s(sw) { moveTo(9f, 16f); lineTo(12f, 16f) }
        }
    }

    val Award: ImageVector by lazy {
        multiStroke("TpAward") { sw ->
            s(sw) { moveTo(12f, 14f); arcTo(5.5f, 5.5f, 0f, true, false, 12f, 3f); arcTo(5.5f, 5.5f, 0f, true, false, 12f, 14f); close() }
            s(sw) { moveTo(8.5f, 13.5f); lineTo(7.5f, 21f); lineTo(12f, 18.5f); lineTo(16.5f, 21f); lineTo(15.5f, 13.5f) }
        }
    }

    val Phone: ImageVector by lazy {
        strokeIcon("TpPhone") {
            moveTo(21f, 16.9f); verticalLineTo(19.5f); arcTo(1.8f, 1.8f, 0f, false, true, 19f, 21.3f)
            curveTo(10.6f, 20.6f, 3.4f, 13.4f, 2.7f, 5f); arcTo(1.8f, 1.8f, 0f, false, true, 4.5f, 3f)
            horizontalLineTo(7.1f); arcTo(1.8f, 1.8f, 0f, false, true, 8.9f, 4.6f)
            lineTo(9.4f, 7.6f); arcTo(1.8f, 1.8f, 0f, false, true, 8.9f, 9.2f); lineTo(7.4f, 10.6f)
            curveTo(8.9f, 13.3f, 10.7f, 15.1f, 13.4f, 16.6f); lineTo(14.8f, 15.1f)
            arcTo(1.8f, 1.8f, 0f, false, true, 16.4f, 14.6f); lineTo(19.4f, 15.1f)
            arcTo(1.8f, 1.8f, 0f, false, true, 21f, 16.9f); close()
        }
    }

    val Message: ImageVector by lazy {
        strokeIcon("TpMessage") {
            moveTo(4f, 5f); horizontalLineTo(20f); arcTo(2f, 2f, 0f, false, true, 22f, 7f)
            verticalLineTo(16f); arcTo(2f, 2f, 0f, false, true, 20f, 18f)
            horizontalLineTo(8f); lineTo(3f, 21f); verticalLineTo(7f)
            arcTo(2f, 2f, 0f, false, true, 4f, 5f); close()
        }
    }

    val Edit: ImageVector by lazy {
        multiStroke("TpEdit") { sw ->
            s(sw) { moveTo(15.5f, 4.5f); lineTo(19.5f, 8.5f); lineTo(8.5f, 19.5f); lineTo(4f, 20f); lineTo(4.5f, 15.5f); close() }
            s(sw) { moveTo(13.5f, 6.5f); lineTo(17.5f, 10.5f) }
        }
    }

    val Trash: ImageVector by lazy {
        multiStroke("TpTrash") { sw ->
            s(sw) { moveTo(4f, 7f); lineTo(20f, 7f) }
            s(sw) { moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f) }
            s(sw) { moveTo(6f, 7f); lineTo(7f, 20f); arcTo(1.5f, 1.5f, 0f, false, false, 8.5f, 21f); horizontalLineTo(15.5f); arcTo(1.5f, 1.5f, 0f, false, false, 17f, 20f); lineTo(18f, 7f) }
            s(sw) { moveTo(10f, 11f); lineTo(10f, 17f) }; s(sw) { moveTo(14f, 11f); lineTo(14f, 17f) }
        }
    }

    val Undo: ImageVector by lazy {
        multiStroke("TpUndo") { sw ->
            s(sw) { moveTo(4f, 9f); lineTo(9f, 4f) }
            s(sw) { moveTo(4f, 9f); lineTo(9f, 14f) }
            s(sw) { moveTo(4f, 9f); horizontalLineTo(14.5f); arcTo(5.5f, 5.5f, 0f, false, true, 14.5f, 20f); horizontalLineTo(11f) }
        }
    }

    val Archive: ImageVector by lazy {
        multiStroke("TpArchive") { sw ->
            s(sw) { moveTo(3f, 4f); horizontalLineTo(21f); verticalLineTo(8f); horizontalLineTo(3f); close() }
            s(sw) { moveTo(5f, 8f); verticalLineTo(19f); arcTo(1.5f, 1.5f, 0f, false, false, 6.5f, 20.5f); horizontalLineTo(17.5f); arcTo(1.5f, 1.5f, 0f, false, false, 19f, 19f); verticalLineTo(8f) }
            s(sw) { moveTo(10f, 13f); horizontalLineTo(14f) }
        }
    }

    val Restore: ImageVector by lazy {
        multiStroke("TpRestore") { sw ->
            s(sw) { moveTo(4f, 12f); arcTo(8f, 8f, 0f, true, false, 6.5f, 6.2f); lineTo(4f, 8.5f) }
            s(sw) { moveTo(4f, 4f); lineTo(4f, 8.5f); lineTo(8.5f, 8.5f) }
        }
    }

    val Download: ImageVector by lazy {
        multiStroke("TpDownload") { sw ->
            s(sw) { moveTo(12f, 4f); lineTo(12f, 15f) }
            s(sw) { moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f) }
            s(sw) { moveTo(4f, 19f); horizontalLineTo(20f) }
        }
    }

    val Upload: ImageVector by lazy {
        multiStroke("TpUpload") { sw ->
            s(sw) { moveTo(12f, 15f); lineTo(12f, 4f) }
            s(sw) { moveTo(7.5f, 8.5f); lineTo(12f, 4f); lineTo(16.5f, 8.5f) }
            s(sw) { moveTo(4f, 19f); horizontalLineTo(20f) }
        }
    }

    val Table: ImageVector by lazy {
        multiStroke("TpTable") { sw ->
            s(sw) { moveTo(4f, 4f); horizontalLineTo(20f); arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 5.5f); verticalLineTo(18.5f); arcTo(1.5f, 1.5f, 0f, false, true, 20f, 20f); horizontalLineTo(4f); arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 18.5f); verticalLineTo(5.5f); arcTo(1.5f, 1.5f, 0f, false, true, 4f, 4f); close() }
            s(sw) { moveTo(2.5f, 9.5f); lineTo(21.5f, 9.5f) }
            s(sw) { moveTo(9.5f, 9.5f); lineTo(9.5f, 20f) }
        }
    }

    val Globe: ImageVector by lazy {
        multiStroke("TpGlobe") { sw ->
            s(sw) { moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, false, 12f, 3f); arcTo(9f, 9f, 0f, true, false, 12f, 21f); close() }
            s(sw) { moveTo(3.2f, 12f); lineTo(20.8f, 12f) }
            s(sw) { moveTo(12f, 3f); curveTo(15f, 6.2f, 16.2f, 9f, 16.2f, 12f); curveTo(16.2f, 15f, 15f, 17.8f, 12f, 21f); curveTo(9f, 17.8f, 7.8f, 15f, 7.8f, 12f); curveTo(7.8f, 9f, 9f, 6.2f, 12f, 3f); close() }
        }
    }

    val Info: ImageVector by lazy {
        multiStroke("TpInfo") { sw ->
            s(sw) { moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, false, 12f, 3f); arcTo(9f, 9f, 0f, true, false, 12f, 21f); close() }
            s(sw) { moveTo(12f, 11f); lineTo(12f, 16f) }
            s(sw) { moveTo(12f, 8f); lineTo(12.01f, 8f) }
        }
    }

    val CheckCircle: ImageVector by lazy {
        multiStroke("TpCheckCircle") { sw ->
            s(sw) { moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, false, 12f, 3f); arcTo(9f, 9f, 0f, true, false, 12f, 21f); close() }
            s(sw) { moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.8f, 9.7f) }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        multiStroke("TpAlert") { sw ->
            s(sw) { moveTo(10.3f, 4.3f); lineTo(2.7f, 18f); arcTo(1.8f, 1.8f, 0f, false, false, 4.3f, 20.5f); horizontalLineTo(19.7f); arcTo(1.8f, 1.8f, 0f, false, false, 21.3f, 18f); lineTo(13.7f, 4.3f); arcTo(1.9f, 1.9f, 0f, false, false, 10.3f, 4.3f); close() }
            s(sw) { moveTo(12f, 9.5f); lineTo(12f, 13.5f) }
            s(sw) { moveTo(12f, 16.8f); lineTo(12.01f, 16.8f) }
        }
    }

    val TrendingUp: ImageVector by lazy {
        multiStroke("TpTrendUp") { sw ->
            s(sw) { moveTo(3f, 17f); lineTo(9.5f, 10.5f); lineTo(13.5f, 14.5f); lineTo(21f, 7f) }
            s(sw) { moveTo(15f, 7f); lineTo(21f, 7f); lineTo(21f, 13f) }
        }
    }

    val Camera: ImageVector by lazy {
        multiStroke("TpCamera") { sw ->
            s(sw) { moveTo(4f, 8f); horizontalLineTo(7f); lineTo(8.8f, 5.5f); horizontalLineTo(15.2f); lineTo(17f, 8f); horizontalLineTo(20f); arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 9.5f); verticalLineTo(18f); arcTo(1.5f, 1.5f, 0f, false, true, 20f, 19.5f); horizontalLineTo(4f); arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 18f); verticalLineTo(9.5f); arcTo(1.5f, 1.5f, 0f, false, true, 4f, 8f); close() }
            s(sw) { moveTo(12f, 16.5f); arcTo(3f, 3f, 0f, true, false, 12f, 10.5f); arcTo(3f, 3f, 0f, true, false, 12f, 16.5f); close() }
        }
    }

    val Sort: ImageVector by lazy {
        multiStroke("TpSort") { sw ->
            s(sw) { moveTo(4f, 7f); lineTo(14f, 7f) }
            s(sw) { moveTo(4f, 12f); lineTo(11f, 12f) }
            s(sw) { moveTo(4f, 17f); lineTo(8f, 17f) }
            s(sw) { moveTo(18f, 7f); lineTo(18f, 18f) }
            s(sw) { moveTo(15f, 15f); lineTo(18f, 18f); lineTo(21f, 15f) }
        }
    }

    val Target: ImageVector by lazy {
        multiStroke("TpTarget") { sw ->
            s(sw) { moveTo(12f, 20f); arcTo(8f, 8f, 0f, true, false, 12f, 4f); arcTo(8f, 8f, 0f, true, false, 12f, 20f); close() }
            s(sw) { moveTo(12f, 16f); arcTo(4f, 4f, 0f, true, false, 12f, 8f); arcTo(4f, 4f, 0f, true, false, 12f, 16f); close() }
            s(sw) { moveTo(12f, 12.6f); arcTo(0.6f, 0.6f, 0f, true, false, 12f, 11.4f); arcTo(0.6f, 0.6f, 0f, true, false, 12f, 12.6f); close() }
        }
    }

    val SparkleCheck: ImageVector by lazy {
        multiStroke("TpSparkleCheck") { sw ->
            s(sw) { moveTo(12f, 2.5f); lineTo(14.5f, 8.5f); lineTo(20.5f, 11f); lineTo(14.5f, 13.5f); lineTo(12f, 19.5f); lineTo(9.5f, 13.5f); lineTo(3.5f, 11f); lineTo(9.5f, 8.5f); close() }
        }
    }

    val MapPin: ImageVector by lazy {
        multiStroke("TpMapPin") { sw ->
            s(sw) { moveTo(12f, 21.5f); curveTo(12f, 21.5f, 5f, 15.2f, 5f, 10f); arcTo(7f, 7f, 0f, true, true, 19f, 10f); curveTo(19f, 15.2f, 12f, 21.5f, 12f, 21.5f); close() }
            s(sw) { moveTo(12f, 12.6f); arcTo(2.6f, 2.6f, 0f, true, false, 12f, 7.4f); arcTo(2.6f, 2.6f, 0f, true, false, 12f, 12.6f); close() }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        multiStroke("TpShieldCheck") { sw ->
            s(sw) { moveTo(12f, 2.8f); lineTo(19.5f, 5.8f); verticalLineTo(11.4f); curveTo(19.5f, 16.4f, 16.2f, 19.8f, 12f, 21.3f); curveTo(7.8f, 19.8f, 4.5f, 16.4f, 4.5f, 11.4f); verticalLineTo(5.8f); close() }
            s(sw) { moveTo(8.8f, 12f); lineTo(11.1f, 14.3f); lineTo(15.5f, 9.7f) }
        }
    }

    val BookOpen: ImageVector by lazy {
        multiStroke("TpBookOpen") { sw ->
            s(sw) { moveTo(12f, 6.2f); curveTo(10f, 4.6f, 6.6f, 4.2f, 3f, 5.2f); verticalLineTo(18.5f); curveTo(6.6f, 17.5f, 10f, 17.9f, 12f, 19.5f) }
            s(sw) { moveTo(12f, 6.2f); curveTo(14f, 4.6f, 17.4f, 4.2f, 21f, 5.2f); verticalLineTo(18.5f); curveTo(17.4f, 17.5f, 14f, 17.9f, 12f, 19.5f) }
            s(sw) { moveTo(12f, 6.2f); verticalLineTo(19.5f) }
        }
    }

    val Mail: ImageVector by lazy {
        multiStroke("TpMail") { sw ->
            s(sw) {
                moveTo(4f, 5.5f); horizontalLineTo(20f); arcTo(2f, 2f, 0f, false, true, 22f, 7.5f)
                verticalLineTo(16.5f); arcTo(2f, 2f, 0f, false, true, 20f, 18.5f)
                horizontalLineTo(4f); arcTo(2f, 2f, 0f, false, true, 2f, 16.5f)
                verticalLineTo(7.5f); arcTo(2f, 2f, 0f, false, true, 4f, 5.5f); close()
            }
            s(sw) { moveTo(2.8f, 6.8f); lineTo(12f, 13.2f); lineTo(21.2f, 6.8f) }
        }
    }
}
