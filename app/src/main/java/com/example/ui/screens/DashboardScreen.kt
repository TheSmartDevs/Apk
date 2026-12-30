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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthlyActivityBarChart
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

    // Gauge reflects average cycle progress across active tutors (0f on fresh empty install -> all sand segments)
    val gaugeProgress = if (dashboard.allActiveSummaries.isEmpty()) {
        0f
    } else {
        dashboard.allActiveSummaries.map { s ->
            if (s.completedCycles > 0 && s.carryForwardDays <= 0.001) 1f else s.currentCycleProgress
        }.average().toFloat().coerceIn(0f, 1f)
    }

    val cardShadow = if (LedgerTheme.colors.isDark) 0.dp else 2.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // === 1. MINIMAL CENTERED HEADER (matches Left Reference Phone) ===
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
                        modifier = Modifier
                            .size(28.dp)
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

        // === 2. SIGNATURE 10-SEGMENT CORAL/SAND ARCH GAUGE ===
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

        // === 3. FULL-WIDTH WARM SAND "+" QUICK ADD BAR (exact reference signature!) ===
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LedgerTheme.colors.sandSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onAddTeacher)
                    .testTag("dashboard_add_teacher")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add new tutor",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // === 4. COMPACT 4-STAT SUMMARY ROW (shows crisp all zeros on fresh install!) ===
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(cardShadow, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.06f), spotColor = Color.Black.copy(0.06f))
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CompactStatCell("Tutors", dashboard.activeTeachersCount.toString())
                CompactStatCell("Days", SalaryCalculator.formatDays(dashboard.totalTeachingDays))
                CompactStatCell("Cycles", dashboard.totalCompletedCycles.toString())
                CompactStatCell("Paid", SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency), highlight = true)
            }
        }

        // Empty state card when fresh install or zero tutors
        if (uiState.teachers.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateView(
                    title = "Fresh & Ready to Start",
                    subtitle = "All totals start at 0. Tap the + button above to add your first tutor and begin cross-month tracking.",
                    actionLabel = "Add First Tutor",
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // === 5. SIGNATURE REFERENCE LEDGER CARDS (exact "Lunch / Breakfast" macro-row layout!) ===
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
                            border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.4f)),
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
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = LedgerTheme.colors.coralContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Payments,
                                        contentDescription = null,
                                        tint = LedgerTheme.colors.coralText,
                                        modifier = Modifier.padding(9.dp)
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
                                        contentColor = Color(0xFF1E1F21)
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
private fun CompactStatCell(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LedgerTheme.colors.mutedText
        )
        Spacer(Modifier.height(2.dp))
        MonoNumber(
            text = value,
            fontSize = 15.sp,
            color = if (highlight) LedgerTheme.colors.coralText else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Exact visual layout of the "Lunch / Breakfast" white rounded cards in the left reference phone:
 * avatar + title/time + bold right value & coral percentage, then 3 mini-stat columns + edit pencil button.
 */
@Composable
private fun ReferenceLedgerTutorCard(
    summary: TeacherFinancialSummary,
    currency: String,
    shadowElevation: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    onMarkDay: () -> Unit
) {
    val teacher = summary.teacher
    val pct = (summary.currentCycleProgress * 100).toInt().coerceIn(0, 100)
    val primaryVal = if (summary.hasPayableDue) summary.remainingPayableBalance else teacher.salaryPerCycle
    val subtitleRight = if (summary.hasPayableDue) {
        "Payable due"
    } else {
        "$pct% of cycle"
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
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

                IconButton(
                    onClick = onMarkDay,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Mark attendance for ${teacher.displayTitle}",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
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
