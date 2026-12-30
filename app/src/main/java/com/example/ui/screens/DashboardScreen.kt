package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.LedgerDate
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.ThemeMode
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthlyActivityBarChart
import com.example.ui.components.PremiumIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedArcGauge
import com.example.ui.components.SquircleTopButton
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.components.TeacherComparisonChart
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.OutfitFontFamily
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

    val gaugeProgress = if (dashboard.allActiveSummaries.isEmpty()) {
        0f
    } else {
        dashboard.allActiveSummaries.map { s ->
            if (s.completedCycles > 0 && s.carryForwardDays <= 0.001) 1f else s.currentCycleProgress
        }.average().toFloat().coerceIn(0f, 1f)
    }

    val cardBorder = BorderStroke(1.dp, LedgerTheme.colors.cardBorder)
    val cardShadow = if (LedgerTheme.colors.isDark) 0.dp else 3.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // === 1. MINIMAL CENTERED HEADER WITH HAIRLINE SQUIRCLE BUTTONS ===
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SquircleTopButton(
                    icon = if (uiState.preferences.themeMode == ThemeMode.DARK) {
                        Icons.Rounded.LightMode
                    } else {
                        Icons.Rounded.DarkMode
                    },
                    contentDescription = "Switch theme",
                    tint = if (LedgerTheme.colors.isDark) LedgerTheme.colors.coral else MaterialTheme.colorScheme.onSurface,
                    onClick = onToggleTheme,
                    testTag = "quick_theme_toggle"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val logoPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_official_logo)
                    } else null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF010105),
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("official_logo_badge")
                    ) {
                        AsyncImage(
                            model = R.drawable.img_official_logo,
                            contentDescription = "Official Tutor Pay logo",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = "Tutor Pay",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                SquircleTopButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = "View tutors and dues",
                    onClick = onSeeAllTeachers,
                    showBadgeDot = dashboard.dueTeachers.isNotEmpty() || dashboard.approachingTeachers.isNotEmpty(),
                    testTag = "dashboard_alerts_button"
                )
            }
        }

        // === 2. GRADIENT 10-SEGMENT ARCH GAUGE WITH PRECISION DOT ARC ===
        item {
            SegmentedArcGauge(
                progress = gaugeProgress,
                dateLabel = "${today.day} ${LedgerDate.monthShortName(today.month)}",
                primaryValue = SalaryCalculator.formatMoney(dashboard.totalPendingPayable, currency),
                goalSubtitle = if (uiState.teachers.isEmpty()) {
                    "Goal: 0 tutors · ${SalaryCalculator.formatMoney(0.0, currency)} paid"
                } else {
                    "${dashboard.totalCompletedCycles} cycle(s) · ${SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency)} paid"
                }
            )
        }

        // === 3. TACTILE QUICK ADD BAR (gradient coral-trimmed accent on dark/light!) ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(LedgerTheme.colors.sandSurface)
                    .border(1.dp, LedgerTheme.colors.cardBorder, RoundedCornerShape(20.dp))
                    .clickable(onClick = onAddTeacher)
                    .testTag("dashboard_add_teacher"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LedgerTheme.colors.coralBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add new tutor",
                            tint = Color(0xFF14100E),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Add Tutor",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // === 4. MODERN 2x2 BENTO KPI GRID WITH GRADIENT DUOTONE ICON BADGES ===
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoMetricTile(
                        title = "Active Tutors",
                        value = dashboard.activeTeachersCount.toString(),
                        subtitle = "Dynamic roster",
                        icon = Icons.Rounded.Group,
                        tint = LedgerTheme.colors.coral,
                        badgeStart = LedgerTheme.colors.coralContainer,
                        badgeEnd = LedgerTheme.colors.coralContainer.copy(alpha = 0.55f),
                        shadowElevation = cardShadow,
                        border = cardBorder,
                        modifier = Modifier.weight(1f),
                        onClick = onSeeAllTeachers
                    )
                    BentoMetricTile(
                        title = "Teaching Days",
                        value = SalaryCalculator.formatDays(dashboard.totalTeachingDays),
                        subtitle = "Cross-month",
                        icon = Icons.Rounded.CalendarMonth,
                        tint = LedgerTheme.colors.info,
                        badgeStart = LedgerTheme.colors.infoContainer,
                        badgeEnd = LedgerTheme.colors.infoContainer.copy(alpha = 0.55f),
                        shadowElevation = cardShadow,
                        border = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoMetricTile(
                        title = "Cycles Done",
                        value = dashboard.totalCompletedCycles.toString(),
                        subtitle = "Unlocked pay",
                        icon = Icons.Rounded.Verified,
                        tint = LedgerTheme.colors.success,
                        badgeStart = LedgerTheme.colors.successContainer,
                        badgeEnd = LedgerTheme.colors.successContainer.copy(alpha = 0.55f),
                        shadowElevation = cardShadow,
                        border = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                    BentoMetricTile(
                        title = "Total Paid",
                        value = SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency),
                        subtitle = "${dashboard.dueTeachers.size} due now",
                        icon = Icons.Rounded.Payments,
                        tint = LedgerTheme.colors.coralText,
                        badgeStart = LedgerTheme.colors.coralContainer,
                        badgeEnd = LedgerTheme.colors.coralContainer.copy(alpha = 0.55f),
                        shadowElevation = cardShadow,
                        border = cardBorder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (uiState.teachers.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateView(
                    title = "Fresh & Ready to Start",
                    subtitle = "All totals start at 0. Tap Add Tutor above to begin continuous cross-month tracking.",
                    actionLabel = "Add First Tutor",
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // === 5. SIGNATURE STACKED LEDGER TUTOR CARDS ===
        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Active Roster",
                    actionLabel = "See All",
                    onActionClick = onSeeAllTeachers
                )
            }
            items(dashboard.allActiveSummaries.take(5), key = { it.teacher.id }) { summary ->
                ReferenceLedgerTutorCard(
                    summary = summary,
                    currency = currency,
                    shadowElevation = cardShadow,
                    border = cardBorder,
                    onClick = { onTeacherClick(summary.teacher.id) },
                    onMarkDay = { onMarkAttendance(summary.teacher, today) }
                )
            }
        }

        // === 6. UPCOMING SCHEDULE QUICK-CHECK ===
        if (dashboard.upcomingSchedules.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Upcoming Classes",
                    subtitle = "Tap checkmark to log today quickly"
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    shadowElevation = cardShadow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        dashboard.upcomingSchedules.take(5).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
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
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                            tint = if (item.isMarkedAlready) LedgerTheme.colors.coral else LedgerTheme.colors.mutedText,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                } else {
                                    StatusPill(
                                        text = "Tomorrow",
                                        containerColor = LedgerTheme.colors.sandSurface,
                                        contentColor = LedgerTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // === 7. DUE PAYMENT REMINDERS ===
        if (dashboard.dueTeachers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Payment Due",
                    subtitle = "Completed cycles ready for payout"
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dashboard.dueTeachers.take(3).forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { onTeacherClick(s.teacher.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PremiumIconBadge(
                                    icon = Icons.Rounded.Payments,
                                    tint = LedgerTheme.colors.coralText,
                                    containerStart = LedgerTheme.colors.coralContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.teacher.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Due ${SalaryCalculator.formatMoney(s.remainingPayableBalance, currency)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LedgerTheme.colors.coralText
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onRecordPayment(s.teacher) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = LedgerTheme.colors.coral,
                                        contentColor = Color(0xFF14100E)
                                    ),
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

        // === 8. MONTHLY ACTIVITY CHART ===
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                shadowElevation = cardShadow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SectionHeader(
                        title = "Teaching Activity",
                        subtitle = "Last 6 months"
                    )
                    Spacer(Modifier.height(14.dp))
                    MonthlyActivityBarChart(points = dashboard.monthlyActivity)
                }
            }
        }

        // === 9. EARNED VS PAID COMPARISON ===
        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    shadowElevation = cardShadow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        SectionHeader(
                            title = "Earned vs Paid",
                            subtitle = "Completed vs accruing cycles"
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
    }
}

@Composable
private fun BentoMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    badgeStart: Color,
    badgeEnd: Color,
    shadowElevation: Dp,
    border: BorderStroke,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .shadow(shadowElevation, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.06f), spotColor = Color.Black.copy(0.06f))
            .clip(RoundedCornerShape(24.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PremiumIconBadge(
                    icon = icon,
                    tint = tint,
                    containerStart = badgeStart,
                    containerEnd = badgeEnd,
                    size = 38.dp,
                    cornerRadius = 13.dp,
                    iconSize = 19.dp
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                MonoNumber(
                    text = value,
                    fontSize = 21.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = LedgerTheme.colors.mutedText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ReferenceLedgerTutorCard(
    summary: TeacherFinancialSummary,
    currency: String,
    shadowElevation: Dp,
    border: BorderStroke,
    onClick: () -> Unit,
    onMarkDay: () -> Unit
) {
    val teacher = summary.teacher
    val pct = (summary.currentCycleProgress * 100).toInt().coerceIn(0, 100)
    val primaryVal = if (summary.hasPayableDue) summary.remainingPayableBalance else teacher.salaryPerCycle
    val subtitleRight = if (summary.hasPayableDue) "Payable due" else "$pct% of cycle"

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        shadowElevation = shadowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_tutor_card_${teacher.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherAvatar(teacher = teacher, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = teacher.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = teacher.preferredTime.ifBlank { teacher.scheduleSummary },
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    MonoNumber(
                        text = SalaryCalculator.formatMoney(primaryVal, currency),
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitleRight,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTheme.colors.coralText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardMiniMetric(
                        label = "Days",
                        value = "${SalaryCalculator.formatDays(summary.carryForwardDays)}/${summary.requiredDaysPerCycle}"
                    )
                    CardMiniMetric(
                        label = "Cycles",
                        value = "${summary.completedCycles}"
                    )
                    CardMiniMetric(
                        label = "Paid",
                        value = SalaryCalculator.formatMoney(summary.totalDirectPaid, currency)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(LedgerTheme.colors.sandSurface)
                        .border(1.dp, LedgerTheme.colors.cardBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onMarkDay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Mark attendance for ${teacher.displayTitle}",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CardMiniMetric(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LedgerTheme.colors.mutedText
        )
        MonoNumber(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
