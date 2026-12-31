package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFilterOption
import com.example.domain.TeacherFinancialSummary
import com.example.domain.TeacherSortOption
import com.example.ui.components.AppIcons
import com.example.ui.components.CycleProgressRing
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.PillSegmentMeter
import com.example.ui.components.SquircleTopButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedFilterLabel
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@Composable
fun TeachersScreen(
    uiState: TutorLedgerUiState,
    onTeacherClick: (Long) -> Unit,
    onAddTeacher: () -> Unit,
    onMarkDay: (Teacher, LedgerDate) -> Unit,
    onRecordPayment: (Teacher) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TeacherFilterOption.ALL) }
    var sortOption by remember { mutableStateOf(TeacherSortOption.DUE_DESC) }
    var sortExpanded by remember { mutableStateOf(false) }

    val currency = uiState.preferences.currencySymbol
    val today = LedgerDate.today()
    val cardShadow = if (LedgerTheme.colors.isDark) 0.dp else 3.dp
    val cardBorder = BorderStroke(1.dp, LedgerTheme.colors.cardBorder)

    val filteredSummaries by remember(uiState.teachers, uiState.summariesByTeacherId, searchQuery, activeFilter, sortOption) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val list = uiState.teachers.mapNotNull { t -> uiState.summariesByTeacherId[t.id] }
                .filter { s ->
                    val matchesFilter = when (activeFilter) {
                        TeacherFilterOption.ALL -> s.teacher.isActive
                        TeacherFilterOption.DUE -> s.teacher.isActive && s.hasPayableDue
                        TeacherFilterOption.APPROACHING -> s.teacher.isActive && s.isApproachingCompletion
                        TeacherFilterOption.INCOMPLETE -> s.teacher.isActive && s.hasIncompleteCycle
                        TeacherFilterOption.SETTLED -> s.teacher.isActive && !s.hasPayableDue && s.completedCycles > 0
                        TeacherFilterOption.ARCHIVED -> !s.teacher.isActive
                    }
                    val matchesQuery = q.isEmpty() ||
                        s.teacher.name.lowercase().contains(q) ||
                        s.teacher.designation.lowercase().contains(q) ||
                        s.teacher.subjects.any { it.lowercase().contains(q) }
                    matchesFilter && matchesQuery
                }
            when (sortOption) {
                TeacherSortOption.DUE_DESC -> list.sortedByDescending { it.remainingPayableBalance }
                TeacherSortOption.PROGRESS_DESC -> list.sortedByDescending { it.currentCycleProgress }
                TeacherSortOption.DAYS_DESC -> list.sortedByDescending { it.totalEligibleDays }
                TeacherSortOption.NAME_ASC -> list.sortedBy { it.teacher.name.lowercase() }
            }
        }
    }

    val strings = LocalStrings.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTeacher,
                icon = { Icon(AppIcons.Plus, contentDescription = null) },
                text = { Text(strings.addTutor, style = MaterialTheme.typography.labelLarge) },
                containerColor = LedgerTheme.colors.coral,
                contentColor = LedgerTheme.colors.onCoral,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("add_teacher_fab")
            )
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // === 1. HAIRLINE PILL SEARCH BAR + SQUIRCLE SORT BUTTON ===
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = cardBorder,
                        shadowElevation = cardShadow,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = LedgerTheme.colors.mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search tutors or subjects",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LedgerTheme.colors.mutedText,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(LedgerTheme.colors.coral),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("teacher_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Box {
                        SquircleTopButton(
                            icon = Icons.Rounded.Sort,
                            contentDescription = "Sort tutors",
                            onClick = { sortExpanded = true },
                            testTag = "sort_teachers_button"
                        )
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false }
                        ) {
                            TeacherSortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        sortOption = opt
                                        sortExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // === 2. CUSTOM DUOTONE CATEGORY ICON TILES ===
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(TeacherFilterOption.entries) { filter ->
                        DuotoneCategoryTile(
                            label = shortFilterLabel(filter),
                            iconRes = filterIconRes(filter),
                            selected = activeFilter == filter,
                            accentColor = filterAccentColor(filter),
                            shadowElevation = cardShadow,
                            onClick = { activeFilter = filter }
                        )
                    }
                }
            }

            // === 3. SECTION HEADER WITH GRADIENT CORAL COUNT PILL ===
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (activeFilter == TeacherFilterOption.ALL) "Active Tutors" else activeFilter.label,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(LedgerTheme.colors.coralBrush)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = filteredSummaries.size.toString(),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = LedgerTheme.colors.onCoral
                            )
                        }
                    }
                    TextButton(onClick = onAddTeacher) {
                        Text(
                            text = "Add New",
                            style = MaterialTheme.typography.labelLarge,
                            color = LedgerTheme.colors.coralText
                        )
                    }
                }
            }

            if (filteredSummaries.isEmpty()) {
                item {
                    EmptyStateView(
                        title = if (uiState.teachers.isEmpty()) "No Tutors Yet" else "No Matching Tutors",
                        subtitle = if (uiState.teachers.isEmpty()) {
                            "Add unlimited tutors with custom subjects, schedules, and cross-month salary cycles."
                        } else {
                            "Try changing the search text or category tile above."
                        },
                        actionLabel = if (uiState.teachers.isEmpty()) "Add Tutor" else null,
                        onAction = if (uiState.teachers.isEmpty()) onAddTeacher else null
                    )
                }
            } else {
                items(filteredSummaries, key = { it.teacher.id }) { summary ->
                    ReferenceFeaturedTutorCard(
                        summary = summary,
                        currency = currency,
                        shadowElevation = cardShadow,
                        border = cardBorder,
                        onClick = { onTeacherClick(summary.teacher.id) },
                        onMarkDay = { onMarkDay(summary.teacher, today) },
                        onPay = { onRecordPayment(summary.teacher) }
                    )
                }
            }
        }
    }
}

private fun shortFilterLabel(filter: TeacherFilterOption): String = when (filter) {
    TeacherFilterOption.ALL -> "All"
    TeacherFilterOption.DUE -> "Due"
    TeacherFilterOption.APPROACHING -> "Soon"
    TeacherFilterOption.INCOMPLETE -> "Partial"
    TeacherFilterOption.SETTLED -> "Paid"
    TeacherFilterOption.ARCHIVED -> "Saved"
}

@DrawableRes
private fun filterIconRes(filter: TeacherFilterOption): Int = when (filter) {
    TeacherFilterOption.ALL -> R.drawable.ic_cat_all
    TeacherFilterOption.DUE -> R.drawable.ic_cat_due
    TeacherFilterOption.APPROACHING -> R.drawable.ic_cat_soon
    TeacherFilterOption.INCOMPLETE -> R.drawable.ic_cat_partial
    TeacherFilterOption.SETTLED -> R.drawable.ic_cat_paid
    TeacherFilterOption.ARCHIVED -> R.drawable.ic_cat_saved
}

@Composable
private fun filterAccentColor(filter: TeacherFilterOption): Color = when (filter) {
    TeacherFilterOption.ALL -> LedgerTheme.colors.coralText
    TeacherFilterOption.DUE -> LedgerTheme.colors.coralText
    TeacherFilterOption.APPROACHING -> LedgerTheme.colors.coralText
    TeacherFilterOption.INCOMPLETE -> LedgerTheme.colors.info
    TeacherFilterOption.SETTLED -> LedgerTheme.colors.success
    TeacherFilterOption.ARCHIVED -> LedgerTheme.colors.mutedText
}

@Composable
private fun DuotoneCategoryTile(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    accentColor: Color,
    shadowElevation: Dp,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .shadow(
                    elevation = if (selected) 8.dp else shadowElevation,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = if (selected) LedgerTheme.colors.coral else Color.Black.copy(0.08f),
                    spotColor = if (selected) LedgerTheme.colors.coral else Color.Black.copy(0.08f)
                )
                .clip(RoundedCornerShape(20.dp))
                .then(
                    if (selected) {
                        Modifier
                            .background(LedgerTheme.colors.coralBrush)
                            .border(
                                width = 1.dp,
                                color = if (LedgerTheme.colors.isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp)
                            )
                    } else {
                        Modifier
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, LedgerTheme.colors.cardBorder, RoundedCornerShape(20.dp))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = if (selected) LedgerTheme.colors.onCoral else accentColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onBackground else LedgerTheme.colors.mutedText
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceFeaturedTutorCard(
    summary: TeacherFinancialSummary,
    currency: String,
    shadowElevation: Dp,
    border: BorderStroke,
    onClick: () -> Unit,
    onMarkDay: () -> Unit,
    onPay: () -> Unit
) {
    val teacher = summary.teacher
    val shortStatus = when {
        !teacher.isActive -> "Saved"
        summary.hasPayableDue -> "Due"
        summary.isApproachingCompletion -> "Soon"
        summary.completedCycles > 0 -> "Paid"
        else -> "Active"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(shadowElevation, RoundedCornerShape(28.dp), ambientColor = Color.Black.copy(0.06f), spotColor = Color.Black.copy(0.06f))
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .testTag("teacher_card_${teacher.id}"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = teacher.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (summary.currentCycleIsCrossMonth) Icons.Rounded.Loop else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = LedgerTheme.colors.coralText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${teacher.preferredTime.ifBlank { teacher.scheduleSummary }} · ${summary.requiredDaysPerCycle} days/cycle",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (summary.hasPayableDue || summary.isApproachingCompletion) Icons.Rounded.Star else Icons.Rounded.Verified,
                    contentDescription = summary.statusLabel,
                    tint = if (summary.hasPayableDue) LedgerTheme.colors.coralText else LedgerTheme.colors.success,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TeacherAvatar(teacher = teacher, size = 60.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (teacher.subjects.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            teacher.subjects.take(3).forEach { subj ->
                                StatusPill(
                                    text = subj,
                                    containerColor = LedgerTheme.colors.sandSurface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Text(
                            text = teacher.salaryMethod.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                    Text(
                        text = "${summary.completedCycles} completed · ${SalaryCalculator.formatMoney(summary.totalDirectPaid, currency)} paid",
                        style = MaterialTheme.typography.labelMedium,
                        color = LedgerTheme.colors.mutedText
                    )
                }
                CycleProgressRing(
                    progress = summary.currentCycleProgress,
                    centerTop = SalaryCalculator.formatDays(summary.carryForwardDays),
                    centerBottom = "/${summary.requiredDaysPerCycle}",
                    size = 62.dp,
                    strokeWidth = 6.dp,
                    activeColor = LedgerTheme.colors.coral,
                    trackColor = LedgerTheme.colors.sandTrack
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = shortStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = LedgerTheme.colors.mutedText
                    )
                    PillSegmentMeter(
                        progress = summary.currentCycleProgress,
                        totalBars = 5,
                        barWidth = 7.dp,
                        barHeight = 22.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(LedgerTheme.colors.cardBorder)
                )
                MonoNumber(
                    text = SalaryCalculator.formatMoney(
                        if (summary.hasPayableDue) summary.remainingPayableBalance else teacher.salaryPerCycle,
                        currency
                    ),
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (teacher.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onMarkDay,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.sandSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mark Day", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onPay,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.coral,
                            contentColor = LedgerTheme.colors.onCoral
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Pay", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
