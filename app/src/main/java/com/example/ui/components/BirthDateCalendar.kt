package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.LedgerDate
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDateLong
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedMonthName
import com.example.ui.i18n.localizedWeekdayShort
import com.example.ui.motion.MotionSystem
import com.example.ui.motion.pressScaleClickable
import com.example.ui.motion.rememberReducedMotion
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme

/**
 * Custom branded Jetpack Compose Date of Birth calendar with animated month switching,
 * dedicated Year Picker grid, leap-year safety via [LedgerDate], future-date rejection,
 * today indicator, and locale-aware preview. Never uses the default OS DatePickerDialog.
 */
@Composable
fun BirthDateCalendarCard(
    selectedDate: LedgerDate?,
    onDateSelected: (LedgerDate) -> Unit,
    modifier: Modifier = Modifier,
    minYear: Int = 1920
) {
    val strings = LocalStrings.current
    val lang = strings.language
    val reducedMotion = rememberReducedMotion()
    val today = remember { LedgerDate.today() }
    val maxYear = today.year

    val initialDisplay = remember(selectedDate) {
        selectedDate ?: LedgerDate(
            year = (today.year - 16).coerceIn(minYear, maxYear),
            month = 1,
            day = 1
        )
    }

    var displayYear by remember { mutableIntStateOf(initialDisplay.year) }
    var displayMonth by remember { mutableIntStateOf(initialDisplay.month) }
    var showYearPicker by remember { mutableStateOf(false) }
    var lastMonthDirectionForward by remember { mutableStateOf(true) }

    val canGoNextMonth = displayYear < today.year || (displayYear == today.year && displayMonth < today.month)
    val canGoPrevMonth = displayYear > minYear || (displayYear == minYear && displayMonth > 1)

    val displayKey = displayYear * 100 + displayMonth

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
        shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Selected birthday preview strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selectedDate != null) LedgerTheme.colors.coralContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (selectedDate != null) LedgerTheme.colors.coral.copy(alpha = 0.45f)
                    else LedgerTheme.colors.cardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selectedDate != null) LedgerTheme.colors.coralBrush
                                else androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(LedgerTheme.colors.sandTrack, LedgerTheme.colors.sandTrack)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cake,
                            contentDescription = null,
                            tint = if (selectedDate != null) Color.White else LedgerTheme.colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.yourBirthday,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedDate != null) LedgerTheme.colors.coralText else LedgerTheme.colors.mutedText
                        )
                        AnimatedContent(
                            targetState = selectedDate?.let { localizedDateLong(it, lang) } ?: strings.dobHint,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "dob_preview"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selectedDate != null) MaterialTheme.colorScheme.onSurface else LedgerTheme.colors.mutedText,
                                modifier = Modifier.testTag("custom_dob_preview")
                            )
                        }
                    }
                }
            }

            // Month & Year header with prev/next arrows + toggleable Year Picker pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (showYearPicker) LedgerTheme.colors.coral else LedgerTheme.colors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .pressScaleClickable(pressedScale = 0.96f) { showYearPicker = !showYearPicker }
                        .testTag("dob_year_picker_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${localizedMonthName(displayMonth, lang)} ${displayYear.toString().localizedDigits(lang)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (showYearPicker) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.selectYear,
                            tint = LedgerTheme.colors.coralText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (!showYearPicker) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = {
                                if (canGoPrevMonth) {
                                    lastMonthDirectionForward = false
                                    if (displayMonth == 1) {
                                        displayMonth = 12
                                        displayYear -= 1
                                    } else {
                                        displayMonth -= 1
                                    }
                                }
                            },
                            enabled = canGoPrevMonth,
                            modifier = Modifier.testTag("dob_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = if (canGoPrevMonth) MaterialTheme.colorScheme.onSurface
                                else LedgerTheme.colors.mutedText.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (canGoNextMonth) {
                                    lastMonthDirectionForward = true
                                    if (displayMonth == 12) {
                                        displayMonth = 1
                                        displayYear += 1
                                    } else {
                                        displayMonth += 1
                                    }
                                }
                            },
                            enabled = canGoNextMonth,
                            modifier = Modifier.testTag("dob_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = if (canGoNextMonth) MaterialTheme.colorScheme.onSurface
                                else LedgerTheme.colors.mutedText.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }

            // Body: either Year Picker Grid or Animated Month Calendar Grid
            AnimatedContent(
                targetState = showYearPicker,
                transitionSpec = {
                    fadeIn(tween(MotionSystem.DURATION_QUICK + 40)) togetherWith
                        fadeOut(tween(MotionSystem.DURATION_QUICK))
                },
                label = "calendar_vs_year_picker"
            ) { pickingYear ->
                if (pickingYear) {
                    val years = remember(minYear, maxYear) { (maxYear downTo minYear).toList() }
                    val initialIndex = remember(displayYear, years) {
                        years.indexOf(displayYear).coerceAtLeast(0)
                    }
                    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = initialIndex)

                    LaunchedEffect(displayYear) {
                        val idx = years.indexOf(displayYear)
                        if (idx >= 0) {
                            gridState.scrollToItem((idx - 4).coerceAtLeast(0))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.selectYear,
                            style = MaterialTheme.typography.labelMedium,
                            color = LedgerTheme.colors.mutedText,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            state = gridState,
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(256.dp)
                                .testTag("dob_year_grid")
                        ) {
                            items(years, key = { it }) { yr ->
                                val isSelected = yr == displayYear
                                val bg by animateColorAsState(
                                    targetValue = if (isSelected) LedgerTheme.colors.coral
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    animationSpec = tween(160),
                                    label = "yr_bg"
                                )
                                Box(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bg)
                                        .border(
                                            1.dp,
                                            if (isSelected) LedgerTheme.colors.coral else LedgerTheme.colors.cardBorder,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .pressScaleClickable(pressedScale = 0.94f) {
                                            displayYear = yr
                                            if (displayYear == today.year && displayMonth > today.month) {
                                                displayMonth = today.month
                                            }
                                            // Keep existing selected day clamped safely (handles Feb 29 leap years!)
                                            selectedDate?.let { sel ->
                                                val maxDay = LedgerDate.daysInMonth(displayYear, displayMonth)
                                                val candidate = LedgerDate(displayYear, displayMonth, sel.day.coerceAtMost(maxDay))
                                                if (candidate.epochDay <= today.epochDay) {
                                                    onDateSelected(candidate)
                                                }
                                            }
                                            showYearPicker = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = yr.toString().localizedDigits(lang),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Weekday labels (ISO Mon..Sun)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (isoDow in 1..7) {
                                Text(
                                    text = localizedWeekdayShort(isoDow, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = LedgerTheme.colors.mutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Animated Month Grid
                        AnimatedContent(
                            targetState = displayKey,
                            transitionSpec = {
                                MotionSystem.calendarMonthTransition(
                                    forward = lastMonthDirectionForward,
                                    reducedMotion = reducedMotion
                                )
                            },
                            label = "month_grid_anim"
                        ) { ymKey ->
                            val yr = ymKey / 100
                            val mo = ymKey % 100
                            val firstOfMonth = LedgerDate(yr, mo, 1)
                            val daysInMonth = LedgerDate.daysInMonth(yr, mo)
                            val leadingBlanks = firstOfMonth.isoDayOfWeek - 1 // 0 for Mon .. 6 for Sun
                            val totalCells = leadingBlanks + daysInMonth
                            val rows = (totalCells + 6) / 7

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (row in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        for (col in 0 until 7) {
                                            val cellIndex = row * 7 + col
                                            val dayNum = cellIndex - leadingBlanks + 1
                                            if (dayNum < 1 || dayNum > daysInMonth) {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            } else {
                                                val date = LedgerDate(yr, mo, dayNum)
                                                val isFuture = date.epochDay > today.epochDay
                                                val isToday = date.epochDay == today.epochDay
                                                val isSelected = selectedDate?.epochDay == date.epochDay

                                                val bg by animateColorAsState(
                                                    targetValue = if (isSelected) LedgerTheme.colors.coral else Color.Transparent,
                                                    animationSpec = tween(180),
                                                    label = "day_bg"
                                                )
                                                val scale by animateFloatAsState(
                                                    targetValue = if (isSelected) 1.0f else 0.96f,
                                                    animationSpec = MotionSystem.TactileSpring,
                                                    label = "day_scale"
                                                )

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .padding(1.dp)
                                                        .graphicsLayer {
                                                            scaleX = scale
                                                            scaleY = scale
                                                        }
                                                        .clip(CircleShape)
                                                        .background(bg)
                                                        .then(
                                                            if (isToday && !isSelected) {
                                                                Modifier.border(
                                                                    width = 1.5.dp,
                                                                    color = LedgerTheme.colors.coral,
                                                                    shape = CircleShape
                                                                )
                                                            } else Modifier
                                                        )
                                                        .clickable(enabled = !isFuture) {
                                                            onDateSelected(date)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString().localizedDigits(lang),
                                                        fontFamily = JakartaFontFamily,
                                                        fontWeight = when {
                                                            isSelected -> FontWeight.ExtraBold
                                                            isToday -> FontWeight.Bold
                                                            else -> FontWeight.SemiBold
                                                        },
                                                        fontSize = 13.5.sp,
                                                        color = when {
                                                            isSelected -> Color.White
                                                            isFuture -> LedgerTheme.colors.mutedText.copy(alpha = 0.28f)
                                                            isToday -> LedgerTheme.colors.coralText
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable modal wrapper around [BirthDateCalendarCard] for Profile Edit screen.
 */
@Composable
fun BirthDateCalendarDialog(
    initialDate: LedgerDate?,
    onConfirm: (LedgerDate) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val today = remember { LedgerDate.today() }
    var workingDate by remember(initialDate) { mutableStateOf(initialDate) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.stepDobTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.stepDobSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }

                BirthDateCalendarCard(
                    selectedDate = workingDate,
                    onDateSelected = { picked ->
                        if (picked.epochDay <= today.epochDay) {
                            workingDate = picked
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val chosen = workingDate
                            if (chosen != null && chosen.epochDay <= today.epochDay) {
                                onConfirm(chosen)
                            }
                        },
                        enabled = workingDate != null && (workingDate?.epochDay ?: Long.MAX_VALUE) <= today.epochDay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.coral,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(strings.confirm, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
