package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.LedgerDate
import com.example.domain.MonthlyActivityPoint
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.currencyAnnotated
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedMonthName
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import java.io.File

fun parseColorHex(hex: String, fallback: Color = Color(0xFF0E5A4C)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Composable
fun TeacherAvatar(
    teacher: Teacher,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = parseColorHex(teacher.avatarColorHex, MaterialTheme.colorScheme.primary)
    val hasPhoto = !teacher.avatarPath.isNullOrBlank() && File(teacher.avatarPath).exists()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(bgColor, bgColor.copy(alpha = 0.82f))
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            AsyncImage(
                model = File(teacher.avatarPath!!),
                contentDescription = "${teacher.displayTitle} avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = teacher.initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun CycleProgressRing(
    progress: Float,
    centerTop: String,
    centerBottom: String = "",
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "cycle_ring"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            val pad = strokeWidth.toPx() / 2f
            val arcSize = Size(this.size.width - strokeWidth.toPx(), this.size.height - strokeWidth.toPx())
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = stroke
            )
            if (animatedProgress > 0.001f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = stroke
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTop,
                fontFamily = MonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.21f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (centerBottom.isNotBlank()) {
                Text(
                    text = centerBottom,
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTheme.colors.mutedText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun CycleLinearBar(
    progress: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    height: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "linear_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animated > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MonoNumber(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    modifier: Modifier = Modifier
) {
    val language = LocalStrings.current.language
    val family = if (language == com.example.domain.AppLanguage.BANGLA) NotoSansBengaliFontFamily else JakartaFontFamily
    Text(
        text = currencyAnnotated(text, fontWeight),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = family,
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = if (language == com.example.domain.AppLanguage.BANGLA) 0.sp else (-0.4).sp,
            fontFeatureSettings = "tnum"
        ),
        modifier = modifier
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = LedgerTheme.colors.coralText
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_ledger_1798627023131)
    } else null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(4f / 3f)
        ) {
            AsyncImage(
                model = R.drawable.img_empty_ledger_1798627023131,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = LedgerTheme.colors.mutedText
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LedgerTheme.colors.coral,
                    contentColor = Color.White
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = if (isDestructive) {
            {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        } else null,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else ButtonDefaults.buttonColors()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun MonthSelectorBar(
    year: Int,
    month: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous month"
                )
            }
            val strings = LocalStrings.current
            Text(
                text = "${localizedMonthName(month, strings.language)} ${year.toString().localizedDigits(strings.language)}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next month"
                )
            }
        }
    }
}

@Composable
fun InteractiveCalendarGrid(
    year: Int,
    month: Int,
    recordsByEpochDay: Map<Long, AttendanceRecord>,
    teacher: Teacher?,
    lastTeachingDate: LedgerDate?,
    selectedDate: LedgerDate?,
    bulkMode: Boolean = false,
    bulkSelectedDays: Set<Long> = emptySet(),
    onDateClick: (LedgerDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstOfMonth = LedgerDate(year, month, 1)
    val daysCount = LedgerDate.daysInMonth(year, month)
    val leadingBlanks = firstOfMonth.isoDayOfWeek - 1 // Mon=0 .. Sun=6
    val today = LedgerDate.today()

    val primaryColor = MaterialTheme.colorScheme.primary
    val successBg = LedgerTheme.colors.successContainer
    val warningBg = LedgerTheme.colors.warningContainer
    val warningColor = LedgerTheme.colors.warning
    val errorBg = MaterialTheme.colorScheme.errorContainer
    val errorColor = MaterialTheme.colorScheme.error
    val hairline = LedgerTheme.colors.hairline

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, hairline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth()) {
                (1..7).forEach { iso ->
                    Text(
                        text = LedgerDate.dayOfWeekShort(iso),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val totalCells = leadingBlanks + daysCount
            val rows = (totalCells + 6) / 7
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - leadingBlanks + 1
                        if (dayNumber < 1 || dayNumber > daysCount) {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        } else {
                            val date = LedgerDate(year, month, dayNumber)
                            val record = recordsByEpochDay[date.epochDay]
                            val isToday = date == today
                            val isSelected = if (bulkMode) date.epochDay in bulkSelectedDays else date == selectedDate
                            val isScheduled = teacher?.isScheduledOn(date, lastTeachingDate) == true

                            val bgColor = when {
                                isSelected && bulkMode -> primaryColor
                                record == null -> Color.Transparent
                                record.effectiveDays >= 1.0 -> successBg
                                record.effectiveDays > 0.0 -> warningBg
                                record.attendanceStatus == AttendanceStatus.ABSENT || record.attendanceStatus == AttendanceStatus.CANCELLED -> errorBg
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            }
                            val txtColor = when {
                                isSelected && bulkMode -> MaterialTheme.colorScheme.onPrimary
                                record == null -> MaterialTheme.colorScheme.onSurface
                                record.effectiveDays >= 1.0 -> LedgerTheme.colors.onSuccessContainer
                                record.effectiveDays > 0.0 -> LedgerTheme.colors.onWarningContainer
                                record.attendanceStatus == AttendanceStatus.ABSENT || record.attendanceStatus == AttendanceStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val dotColor = when {
                                record == null -> Color.Transparent
                                record.effectiveDays >= 1.0 -> primaryColor
                                record.effectiveDays > 0.0 -> warningColor
                                record.attendanceStatus == AttendanceStatus.ABSENT || record.attendanceStatus == AttendanceStatus.CANCELLED -> errorColor
                                else -> LedgerTheme.colors.mutedText
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bgColor)
                                    .then(
                                        when {
                                            isSelected && !bulkMode -> Modifier.border(2.dp, primaryColor, RoundedCornerShape(16.dp))
                                            isToday -> Modifier.border(1.5.dp, primaryColor.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                            isScheduled && record == null -> Modifier.border(1.dp, hairline, RoundedCornerShape(16.dp))
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { onDateClick(date) }
                                    .semantics {
                                        val statusText = record?.let { "${it.attendanceStatus.label} ${it.completionStatus.label}" } ?: if (isScheduled) "Scheduled" else "Unmarked"
                                        contentDescription = "${date.fullLabel()}, $statusText"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        fontFamily = MonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isToday || record != null || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = txtColor
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    if (bulkMode && isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    } else if (record != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (record.completionStatus == CompletionStatus.PARTIAL) 7.dp else 5.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    } else if (isScheduled) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(primaryColor.copy(alpha = 0.25f))
                                        )
                                    } else {
                                        Spacer(Modifier.height(5.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendDot("Completed", primaryColor)
                LegendDot("Partial (0.5)", warningColor)
                LegendDot("Absent", errorColor)
                LegendDot("Scheduled", primaryColor.copy(alpha = 0.28f))
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LedgerTheme.colors.mutedText
        )
    }
}

@Composable
fun MonthlyActivityBarChart(
    points: List<MonthlyActivityPoint>,
    modifier: Modifier = Modifier
) {
    val barColor = LedgerTheme.colors.sandTrack
    val trackColor = MaterialTheme.colorScheme.surfaceContainerLow
    val accentColor = LedgerTheme.colors.coral
    val maxDays = (points.maxOfOrNull { it.completedDays } ?: 1.0).coerceAtLeast(4.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, point ->
                val ratio = (point.completedDays / maxDays).toFloat().coerceIn(0f, 1f)
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio,
                    animationSpec = tween(650 + idx * 50, easing = FastOutSlowInEasing),
                    label = "bar_$idx"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = SalaryCalculator.formatDays(point.completedDays),
                        fontFamily = MonoFamily,
                        fontSize = 11.sp,
                        fontWeight = if (idx == points.lastIndex) FontWeight.Bold else FontWeight.Medium,
                        color = if (point.completedDays > 0) MaterialTheme.colorScheme.onSurface else LedgerTheme.colors.mutedText
                    )
                    Spacer(Modifier.height(6.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(82.dp)
                    ) {
                        val cr = CornerRadius(size.width / 2f, size.width / 2f)
                        drawRoundRect(
                            color = trackColor,
                            size = size,
                            cornerRadius = cr
                        )
                        if (animatedRatio > 0.01f) {
                            val barH = (size.height * animatedRatio).coerceAtLeast(size.width * 0.4f)
                            drawRoundRect(
                                color = if (idx == points.lastIndex) accentColor else barColor,
                                topLeft = Offset(0f, size.height - barH),
                                size = Size(size.width, barH),
                                cornerRadius = cr
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == points.lastIndex) FontWeight.Bold else FontWeight.Medium,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
fun TeacherComparisonChart(
    summaries: List<TeacherFinancialSummary>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val maxVal = summaries.maxOfOrNull {
        maxOf(it.totalObligationCompleted, it.totalDirectPaid, it.proratedCurrentCycleAmount)
    }?.coerceAtLeast(1000.0) ?: 1000.0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        summaries.forEach { s ->
            val earnedRatio = (s.totalObligationCompleted / maxVal).toFloat().coerceIn(0f, 1f)
            val paidRatio = (s.totalDirectPaid / maxVal).toFloat().coerceIn(0f, 1f)
            val accruedRatio = (s.proratedCurrentCycleAmount / maxVal).toFloat().coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.teacher.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${SalaryCalculator.formatMoney(s.totalDirectPaid, currencySymbol)} paid",
                        fontFamily = MonoFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(LedgerTheme.colors.sandTrack)
                ) {
                    if (earnedRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(earnedRatio)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(LedgerTheme.colors.coral.copy(alpha = 0.45f))
                        )
                    } else if (accruedRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(accruedRatio)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(LedgerTheme.colors.coral.copy(alpha = 0.72f))
                        )
                    }
                    if (paidRatio > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(paidRatio)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot("Paid", MaterialTheme.colorScheme.onSurface)
            LegendDot("Earned", LedgerTheme.colors.coral.copy(alpha = 0.45f))
            LegendDot("Accruing", LedgerTheme.colors.coral.copy(alpha = 0.85f))
        }
    }
}
