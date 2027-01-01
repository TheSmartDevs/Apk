package com.tutionpay.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Clickable outlined field styled identically to TutionTextField that opens the
 * 12-hour AM/PM time picker dialog. Clearly displays AM or PM at all times.
 */
@Composable
fun TutionTimePickerField(
    label: String,
    value: String,
    bn: Boolean,
    onTimePicked: (BatchTimeValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "5:00 PM",
    errorText: String? = null,
    testTag: String = "time_picker_field"
) {
    val c = TutionTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    val parsed = remember(value) { BatchTimeValue.parse(value) }
    val displayText = parsed?.format(bn) ?: value.ifBlank { "" }
    val isError = !errorText.isNullOrBlank()
    val borderColor = when {
        isError -> c.due
        showDialog -> MaterialTheme.colorScheme.primary
        else -> c.cardBorder
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (c.isDark) c.sandSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow)
                .border(if (isError || showDialog) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                .pressScaleClickable(pressedScale = 0.98f) { showDialog = true }
                .padding(horizontal = 14.dp)
                .testTag(testTag),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = TutionIcons.Clock,
                    contentDescription = null,
                    tint = if (isError) c.due else if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (isError) c.due else c.mutedText,
                        maxLines = 1
                    )
                    Text(
                        text = displayText.ifBlank { placeholder },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (displayText.isNotBlank()) MaterialTheme.colorScheme.onSurface else c.mutedText.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (parsed != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (parsed.isPm) c.goldContainer else c.upcomingSoft,
                        border = BorderStroke(
                            1.dp,
                            (if (parsed.isPm) c.goldText else c.upcoming).copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = parsed.periodLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (parsed.isPm) c.goldText else c.upcoming,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = c.due,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }

    if (showDialog) {
        Tution12HourTimePickerDialog(
            title = label,
            initial = parsed ?: BatchTimeValue.from12Hour(5, 0, isPm = true),
            bn = bn,
            onDismiss = { showDialog = false },
            onConfirm = { picked ->
                onTimePicked(picked)
                showDialog = false
            }
        )
    }
}

/**
 * Attractive custom 12-hour Time Picker Dialog with unmistakable AM / PM pill toggle,
 * quick hour & minute chips, fine minute +/- steppers, and live formatted preview.
 */
@Composable
fun Tution12HourTimePickerDialog(
    title: String,
    initial: BatchTimeValue,
    bn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (BatchTimeValue) -> Unit
) {
    val c = TutionTheme.colors
    var hour12 by remember(initial) { mutableIntStateOf(initial.hour12) }
    var minute by remember(initial) { mutableIntStateOf(initial.minute) }
    var isPm by remember(initial) { mutableStateOf(initial.isPm) }
    val current = BatchTimeValue.from12Hour(hour12, minute, isPm)

    val presets = remember {
        listOf(
            BatchTimeValue.from12Hour(6, 0, false),
            BatchTimeValue.from12Hour(8, 0, false),
            BatchTimeValue.from12Hour(10, 0, false),
            BatchTimeValue.from12Hour(3, 0, true),
            BatchTimeValue.from12Hour(5, 0, true),
            BatchTimeValue.from12Hour(7, 0, true),
            BatchTimeValue.from12Hour(8, 30, true)
        )
    }

    TutionDialogShell(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isPm) c.goldContainer else c.upcomingSoft
            ) {
                Text(
                    text = current.friendlyPeriodHint(bn),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isPm) c.goldText else c.upcoming,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Digital Readout + High-Contrast AM/PM Segmented Toggle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(c.heroBrush)
                .border(1.dp, c.gold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "%02d:%02d".format(Locale.US, hour12, minute),
                    fontFamily = JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp,
                    letterSpacing = 1.sp,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "AM", true to "PM").forEach { (pmFlag, label) ->
                        val active = isPm == pmFlag
                        val bg by animateColorAsState(
                            if (active) c.gold else Color.Transparent,
                            tween(180),
                            label = "ampm_bg"
                        )
                        val fg by animateColorAsState(
                            if (active) Color(0xFF0A2416) else Color.White,
                            tween(180),
                            label = "ampm_fg"
                        )
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = bg,
                            modifier = Modifier
                                .height(42.dp)
                                .width(54.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .pressScaleClickable(pressedScale = 0.94f) { isPm = pmFlag }
                                .testTag(if (pmFlag) "time_picker_pm" else "time_picker_am")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hour selector (1..12)
        Text(
            text = if (bn) "ঘণ্টা নির্বাচন করুন (১–১২)" else "Select Hour (1–12)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = c.mutedText
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..12).forEach { h ->
                TutionFilterChip(
                    label = if (bn) LedgerDate.toBengaliDigits(h.toString()) else h.toString(),
                    selected = hour12 == h,
                    onClick = { hour12 = h }
                )
            }
        }

        // Minute selector (quick 5-min chips + fine -/+ stepper)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (bn) "মিনিট নির্বাচন করুন" else "Select Minute",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = c.mutedText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.sandSurface,
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pressScaleClickable { minute = (minute + 59) % 60 }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("−1", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = c.sandSurface,
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pressScaleClickable { minute = (minute + 1) % 60 }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+1", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (0..55 step 5).forEach { m ->
                val raw = "%02d".format(Locale.US, m)
                TutionFilterChip(
                    label = if (bn) LedgerDate.toBengaliDigits(raw) else raw,
                    selected = minute == m,
                    onClick = { minute = m }
                )
            }
        }

        // Quick Common Presets
        Text(
            text = if (bn) "দ্রুত সময়" else "Quick Presets",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = c.mutedText
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { p ->
                TutionFilterChip(
                    label = p.format(bn),
                    selected = current.totalMinutes == p.totalMinutes,
                    accent = c.goldText,
                    onClick = {
                        hour12 = p.hour12
                        minute = p.minute
                        isPm = p.isPm
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText)
            }
            Spacer(Modifier.width(8.dp))
            GradientPrimaryButton(
                text = if (bn) "সময় নিশ্চিত" else "Set ${current.formatCanonicalEn()}",
                height = 46.dp,
                cornerRadius = 999.dp,
                onClick = { onConfirm(current) },
                testTag = "time_picker_confirm"
            )
        }
    }
}

/**
 * Clickable outlined Date Picker field opening Material 3 DatePickerDialog and storing yyyy-MM-dd ISO.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutionDatePickerField(
    label: String,
    isoDate: String,
    bn: Boolean,
    onDatePicked: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = if (bn) "তারিখ নির্বাচন করুন" else "Select Date",
    testTag: String = "date_picker_field"
) {
    val c = TutionTheme.colors
    var showDialog by remember { mutableStateOf(false) }
    val parsed = remember(isoDate) { LedgerDate.parseIso(isoDate) }
    val displayText = parsed?.localizedFullLabel(bn).orEmpty()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (c.isDark) c.sandSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, if (showDialog) MaterialTheme.colorScheme.primary else c.cardBorder, RoundedCornerShape(16.dp))
            .pressScaleClickable(pressedScale = 0.98f) { showDialog = true }
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = TutionIcons.Calendar,
                contentDescription = null,
                tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = c.mutedText,
                    maxLines = 1
                )
                Text(
                    text = displayText.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (displayText.isNotBlank()) MaterialTheme.colorScheme.onSurface else c.mutedText.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showDialog) {
        val initialMillis = remember(parsed) {
            val d = parsed ?: LedgerDate.today()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(d.year, d.month - 1, d.day)
            }.timeInMillis
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                        val picked = LedgerDate(
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH) + 1,
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                        onDatePicked(picked.numericLabel())
                    }
                    showDialog = false
                }) {
                    Text(if (bn) "নিশ্চিত" else "Confirm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
