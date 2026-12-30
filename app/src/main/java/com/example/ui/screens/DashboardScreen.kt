package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.ThemeMode
import com.example.ui.components.CycleProgressRing
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthlyActivityBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.components.TeacherComparisonChart
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily
import com.example.ui.viewmodel.TutorLedgerUiState

@Composable
fun DashboardScreen(
    uiState: TutorLedgerUiState,
    onTeacherClick: (Long) -> Unit,
    onMarkAttendance: (Teacher, LedgerDate) -> Unit,
    onQuickToggleToday: (Teacher) -> Unit,
    onRecordPayment: (Teacher) -> Unit,
    onAddTeacher: () -> Unit,
    onSeeAllTeachers: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dashboard = uiState.dashboard
    val currency = uiState.preferences.currencySymbol
    val today = LedgerDate.today()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val logoPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_official_logo)
                    } else null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF010105),
                        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("official_logo_badge")
                    ) {
                        AsyncImage(
                            model = R.drawable.img_official_logo,
                            contentDescription = "Official app logo",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = "${LedgerDate.dayOfWeekShort(today.isoDayOfWeek)}, ${today.fullLabel()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LedgerTheme.colors.mutedText
                        )
                        Text(
                            text = "Tutor Pay",
                            fontFamily = DisplaySerifFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 31.sp,
                            letterSpacing = (-0.7).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
                    ) {
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("quick_theme_toggle")
                        ) {
                            val icon = if (uiState.preferences.themeMode == ThemeMode.DARK) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            }
                            Icon(icon, contentDescription = "Switch theme", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        IconButton(
                            onClick = onAddTeacher,
                            modifier = Modifier.testTag("dashboard_add_teacher")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add teacher", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }

        // Hero Financial Ledger Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = Color.Transparent,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(LedgerTheme.colors.heroStart, LedgerTheme.colors.heroEnd),
                                start = Offset.Zero,
                                end = Offset(900f, 500f)
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "REMAINING PAYABLE BALANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                letterSpacing = 1.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Loop,
                                        contentDescription = null,
                                        tint = LedgerTheme.colors.goldAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Cross-Month",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = SalaryCalculator.formatMoney(dashboard.totalPendingPayable, currency),
                            fontFamily = MonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            color = Color.White,
                            maxLines = 1
                        )

                        if (dashboard.totalAccruedIncompleteEstimate > 0.01) {
                            Text(
                                text = "+ ${SalaryCalculator.formatMoney(dashboard.totalAccruedIncompleteEstimate, currency)} accruing in incomplete cycles (not yet payable)",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.goldAccent
                            )
                        } else {
                            Text(
                                text = "Calculated strictly from completed salary cycles & adjustments",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                        }

                        // Sub-metrics strip inside hero
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroSubStat(
                                label = "Total Paid",
                                value = SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency)
                            )
                            HeroSubStat(
                                label = "Cycles Done",
                                value = "${dashboard.totalCompletedCycles}"
                            )
                            HeroSubStat(
                                label = "Due Tutors",
                                value = "${dashboard.dueTeachers.size}"
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Key Metrics Bento Grid (always visible so fresh installs clearly show all zeros)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricBentoCard(
                        title = "Active Tutors",
                        value = dashboard.activeTeachersCount.toString(),
                        subtitle = "Dynamic roster",
                        icon = Icons.Rounded.Group,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = LedgerTheme.colors.successContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onSeeAllTeachers
                    )
                    MetricBentoCard(
                        title = "Teaching Days",
                        value = SalaryCalculator.formatDays(dashboard.totalTeachingDays),
                        subtitle = "Accumulated total",
                        icon = Icons.Rounded.CalendarMonth,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerColor = LedgerTheme.colors.infoContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricBentoCard(
                        title = "Completed Cycles",
                        value = dashboard.totalCompletedCycles.toString(),
                        subtitle = "Unlocked salaries",
                        icon = Icons.Rounded.School,
                        accentColor = LedgerTheme.colors.success,
                        containerColor = LedgerTheme.colors.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBentoCard(
                        title = "Pending Salary",
                        value = SalaryCalculator.formatMoney(dashboard.totalPendingPayable, currency),
                        subtitle = "${dashboard.dueTeachers.size} awaiting payout",
                        icon = Icons.Rounded.Payments,
                        accentColor = if (dashboard.totalPendingPayable > 0) LedgerTheme.colors.warning else LedgerTheme.colors.success,
                        containerColor = if (dashboard.totalPendingPayable > 0) LedgerTheme.colors.warningContainer else LedgerTheme.colors.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Empty state if fresh install or user cleared all tutors
        if (uiState.teachers.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateView(
                    title = "Fresh & Ready to Start",
                    subtitle = "All totals start at 0. Add your first tutor to track continuous cross-month teaching days, flexible cycles, and payments.",
                    actionLabel = "Add First Tutor",
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // Approaching Salary Completion Spotlight
        if (dashboard.approachingTeachers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Approaching Cycle Completion",
                    subtitle = "Tutors close to unlocking their next salary cycle"
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(dashboard.approachingTeachers, key = { it.teacher.id }) { s ->
                        ApproachingTeacherCard(
                            summary = s,
                            currency = currency,
                            onClick = { onTeacherClick(s.teacher.id) },
                            onMarkDay = { onMarkAttendance(s.teacher, today) }
                        )
                    }
                }
            }
        }

        // Today & Tomorrow Upcoming Schedule Quick-Check
        if (dashboard.upcomingSchedules.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Upcoming Teaching Schedule",
                    subtitle = "Tap checkbox to toggle today's attendance quickly"
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dashboard.upcomingSchedules.take(5).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        if (item.isToday) onQuickToggleToday(item.teacher)
                                        else onTeacherClick(item.teacher.id)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TeacherAvatar(teacher = item.teacher, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.teacher.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = LedgerTheme.colors.mutedText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${if (item.isToday) "Today" else "Tomorrow"} · ${item.teacher.preferredTime.ifBlank { item.teacher.scheduleSummary }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LedgerTheme.colors.mutedText
                                        )
                                    }
                                }
                                if (item.isToday) {
                                    IconButton(onClick = { onQuickToggleToday(item.teacher) }) {
                                        Icon(
                                            imageVector = if (item.isMarkedAlready) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (item.isMarkedAlready) "Marked present" else "Mark present today",
                                            tint = if (item.isMarkedAlready) MaterialTheme.colorScheme.primary else LedgerTheme.colors.mutedText,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                } else {
                                    StatusPill(
                                        text = "Tomorrow",
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = LedgerTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cross-Month Due Reminders Banner
        if (dashboard.dueTeachers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Salary Payment Reminders",
                    subtitle = "Completed cycles or opening balances awaiting payout"
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dashboard.dueTeachers.take(3).forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.warning.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { onTeacherClick(s.teacher.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LedgerTheme.colors.warningContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = LedgerTheme.colors.warning,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.teacher.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Due: ${SalaryCalculator.formatMoney(s.remainingPayableBalance, currency)}",
                                        fontFamily = MonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = LedgerTheme.colors.warning
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onRecordPayment(s.teacher) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text("Pay", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Monthly Teaching Activity Chart
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionHeader(
                        title = "Teaching Activity",
                        subtitle = "Completed teaching days over the last 6 months"
                    )
                    Spacer(Modifier.height(14.dp))
                    MonthlyActivityBarChart(points = dashboard.monthlyActivity)
                }
            }
        }

        // Paid vs Earned Financial Comparison Chart
        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionHeader(
                            title = "Earned vs Paid Overview",
                            subtitle = "Separates unlocked salary from accruing incomplete cycles"
                        )
                        Spacer(Modifier.height(14.dp))
                        TeacherComparisonChart(
                            summaries = dashboard.allActiveSummaries,
                            currencySymbol = currency
                        )
                    }
                }
            }
        }

        // Recent Activity Feed
        if (dashboard.recentActivities.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Teaching & Payments",
                    subtitle = "Tap any entry to view tutor details"
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        dashboard.recentActivities.take(6).forEachIndexed { idx, act ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onTeacherClick(act.teacher.id) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (act.isPayment) LedgerTheme.colors.infoContainer else LedgerTheme.colors.successContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (act.isPayment) Icons.Rounded.Payments else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (act.isPayment) LedgerTheme.colors.info else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(9.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${act.date.shortLabel()} · ${act.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LedgerTheme.colors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusPill(
                                    text = if (act.isPayment) "$currency${act.badgeText}" else act.badgeText,
                                    containerColor = if (act.isPayment) LedgerTheme.colors.infoContainer else LedgerTheme.colors.successContainer,
                                    contentColor = if (act.isPayment) LedgerTheme.colors.onInfoContainer else LedgerTheme.colors.onSuccessContainer
                                )
                            }
                            if (idx < dashboard.recentActivities.take(6).lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 60.dp)
                                        .height(1.dp)
                                        .background(LedgerTheme.colors.hairline)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            fontFamily = MonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun MetricBentoCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LedgerTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = containerColor,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            MonoNumber(
                text = value,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ApproachingTeacherCard(
    summary: TeacherFinancialSummary,
    currency: String,
    onClick: () -> Unit,
    onMarkDay: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(244.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.warning.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CycleProgressRing(
                    progress = summary.currentCycleProgress,
                    centerTop = SalaryCalculator.formatDays(summary.carryForwardDays),
                    centerBottom = "/${summary.requiredDaysPerCycle}",
                    size = 62.dp,
                    strokeWidth = 6.dp,
                    activeColor = LedgerTheme.colors.warning
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.teacher.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${SalaryCalculator.formatDays(summary.remainingDaysForNextCycle)} day(s) left",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = LedgerTheme.colors.warning
                    )
                    if (summary.currentCycleIsCrossMonth) {
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            text = "Cross-month",
                            containerColor = LedgerTheme.colors.infoContainer,
                            contentColor = LedgerTheme.colors.onInfoContainer
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cycle Value",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTheme.colors.mutedText
                    )
                    MonoNumber(
                        text = SalaryCalculator.formatMoney(summary.teacher.salaryPerCycle, currency),
                        fontSize = 13.sp
                    )
                }
                Button(
                    onClick = onMarkDay,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.warning,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Mark Day", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
