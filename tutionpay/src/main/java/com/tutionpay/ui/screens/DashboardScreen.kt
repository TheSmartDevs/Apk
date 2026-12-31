package com.tutionpay.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.AnimatedLinearBar
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.CollectionTrendBarChart
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.HorizontalDistributionList
import com.tutionpay.ui.components.PaymentStatusDonutChart
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.QuickActionTile
import com.tutionpay.ui.components.SectionHeader
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.SquircleTopButton
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionProgressRing
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.AnimatedMetricText
import com.tutionpay.ui.theme.LobsterBrandFamily
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.staggeredEnter

@Composable
fun DashboardScreen(
    state: TutionUiState,
    onAddStudent: () -> Unit,
    onOpenStudents: () -> Unit,
    onRecordPayment: () -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onGenerateStudentPdf: () -> Unit,
    onGenerateFinancialPdf: () -> Unit,
    onOpenAcademy: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBatches: () -> Unit,
    onOpenBatch: (Long) -> Unit,
    onOpenAttendance: () -> Unit,
    onToggleTheme: () -> Unit = {}
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val cur = state.preferences.currencySymbol
    val teacher = state.preferences.teacherProfile
    val d = state.dashboard
    val m = d.currentMonth
    val today = LedgerDate.today()
    val pctText = if (bn) LedgerDate.toBengaliDigits("${m.collectionPercent}%") else "${m.collectionPercent}%"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Signature Curved Emerald & Gold Teacher Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(c.heroBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Top brand bar with squircle theme & bell buttons + gold-ringed avatar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            BrandLogoImage(size = 44.dp)
                            Spacer(Modifier.width(11.dp))
                            Column {
                                Text(
                                    text = "Tution Pay™",
                                    fontFamily = LobsterBrandFamily,
                                    fontSize = 24.sp,
                                    color = c.gold,
                                    lineHeight = 26.sp
                                )
                                Text(
                                    text = "Manage • Teach • Earn",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SquircleTopButton(
                                icon = if (c.isDark) TutionIcons.Sun else TutionIcons.Moon,
                                contentDescription = if (bn) "থিম পরিবর্তন" else "Toggle Theme",
                                onClick = onToggleTheme,
                                onDarkSurface = true,
                                tint = c.gold,
                                testTag = "dashboard_theme_button"
                            )
                            SquircleTopButton(
                                icon = TutionIcons.Bell,
                                contentDescription = s.notifications,
                                onClick = onOpenNotifications,
                                onDarkSurface = true,
                                badgeCount = state.unreadCount,
                                testTag = "dashboard_bell_button"
                            )
                            PersonAvatar(
                                name = teacher.fullName.ifBlank { "T" },
                                photoPath = teacher.photoPath,
                                size = 44.dp,
                                borderColor = c.gold
                            )
                        }
                    }

                    // Authoritative greeting + date/academy
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = s.welcomeBack(teacher.fullName),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(today.localizedFullLabel(bn))
                                if (state.preferences.academyProfile.isConfigured) {
                                    append("  •  ${state.preferences.academyProfile.academyName}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Hero Monthly Collection Panel with Animated Progress Ring
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, c.gold.copy(alpha = 0.48f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${s.monthlyCollection} • ${LedgerDate.shortMonthYearFromKey(m.yearMonthKey, bn)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    AnimatedMetricText(
                                        text = formatCurrency(m.collectedTotal, cur, bn),
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                                        color = c.gold
                                    )
                                    Text(
                                        text = if (bn) "মোট প্রত্যাশিত: ${formatCurrency(m.expectedTotal, cur, true)}"
                                        else "of ${formatCurrency(m.expectedTotal, cur, false)} expected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                TutionProgressRing(
                                    progress = m.collectionPercent / 100f,
                                    centerLabel = pctText,
                                    centerCaption = if (bn) "আদায়" else "Collected",
                                    size = 86.dp,
                                    strokeWidth = 8.dp,
                                    activeColor = c.gold
                                )
                            }

                            AnimatedLinearBar(
                                progress = m.collectionPercent / 100f,
                                height = 7.dp,
                                trackColor = Color.White.copy(alpha = 0.20f),
                                brush = c.goldBrush
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                HeroSubStat(s.expectedFees, formatCurrency(m.expectedTotal, cur, bn))
                                HeroSubStat(s.outstandingDue, formatCurrency(d.totalOutstandingAllTime, cur, bn))
                                HeroSubStat(
                                    s.totalStudents,
                                    if (bn) LedgerDate.toBengaliDigits(d.totalStudents.toString()) else d.totalStudents.toString()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Student status overview strip (5 high-contrast KPI cards)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredEnter(1),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatCard(s.active, d.activeStudents, if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, bn, Modifier.weight(1f))
                MiniStatCard(s.paid, m.paidCount, c.paid, bn, Modifier.weight(1f))
                MiniStatCard(s.partial, m.partialCount, c.partial, bn, Modifier.weight(1f))
                MiniStatCard(s.due, m.unpaidCount + m.overdueCount, c.due, bn, Modifier.weight(1f))
                MiniStatCard(s.inactive, d.inactiveStudents, c.inactive, bn, Modifier.weight(1f))
            }
        }

        // Signature Primary Action Button (+ Add Student)
        item {
            GradientPrimaryButton(
                text = s.addStudent,
                leadingIcon = TutionIcons.Plus,
                trailingIcon = TutionIcons.ChevronRight,
                onClick = onAddStudent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredEnter(2),
                testTag = "hero_add_student_cta"
            )
        }

        // 8 Quick Actions Grid (4x2) with unified stroke icons & gradient squircle badges
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredEnter(3),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = s.quickActions)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(TutionIcons.UserPlus, s.addStudent, if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, onAddStudent, Modifier.weight(1f).testTag("qa_add_student"))
                    QuickActionTile(TutionIcons.Students, s.viewStudents, c.upcoming, onOpenStudents, Modifier.weight(1f).testTag("qa_students"))
                    QuickActionTile(TutionIcons.Wallet, s.recordPayment, c.paid, onRecordPayment, Modifier.weight(1f).testTag("qa_record_payment"))
                    QuickActionTile(TutionIcons.History, s.paymentHistory, c.partial, onOpenPaymentHistory, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(TutionIcons.Award, s.studentPdf, c.due, onGenerateStudentPdf, Modifier.weight(1f).testTag("qa_student_pdf"))
                    QuickActionTile(TutionIcons.FilePdf, s.financialReport, c.violet, onGenerateFinancialPdf, Modifier.weight(1f))
                    QuickActionTile(TutionIcons.Building, s.manageAcademy, c.teal, onOpenAcademy, Modifier.weight(1f))
                    QuickActionTile(TutionIcons.Layers, s.manageCategories, c.goldText, onOpenCategories, Modifier.weight(1f))
                }
            }
        }

        // Quick jump cards for Batches & Attendance
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredEnter(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftCard(modifier = Modifier.weight(1f), onClick = onOpenBatches) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(
                            icon = TutionIcons.GraduationCap,
                            tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                            containerStart = c.emeraldContainer,
                            containerEnd = c.emeraldContainer.copy(alpha = 0.6f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.batchesAndSchedule, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (bn) "${LedgerDate.toBengaliDigits(state.batches.size.toString())}টি ব্যাচ" else "${state.batches.size} batches",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.mutedText
                            )
                        }
                    }
                }
                SoftCard(modifier = Modifier.weight(1f), onClick = onOpenAttendance) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(
                            icon = TutionIcons.Checklist,
                            tint = c.upcoming,
                            containerStart = c.upcomingSoft,
                            containerEnd = c.upcomingSoft.copy(alpha = 0.6f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.attendance, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (bn) "${LedgerDate.toBengaliDigits(state.attendance.size.toString())}টি রেকর্ড" else "${state.attendance.size} logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.mutedText
                            )
                        }
                    }
                }
            }
        }

        // Batch-wise Collection overview
        if (d.batchCollections.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (bn) "ব্যাচভিত্তিক আদায়" else "Batch-wise Collection",
                    actionLabel = if (bn) "সব দেখুন" else "View All",
                    onAction = onOpenBatches,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(d.batchCollections, key = { "dash_batch_${it.batch.id}" }) { summary ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    BatchSummaryCard(
                        summary = summary,
                        currencySymbol = cur,
                        bn = bn,
                        onOpen = { onOpenBatch(summary.batch.id) }
                    )
                }
            }
        }

        // Monthly Collection Trend Chart
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumIconBadge(
                            icon = TutionIcons.Analytics,
                            tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                            containerStart = c.emeraldContainer,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            iconSize = 19.dp
                        )
                        Text(s.collectionTrend, style = MaterialTheme.typography.titleMedium)
                    }
                    CollectionTrendBarChart(trend = d.monthlyTrend, bengali = bn)
                }
            }
        }

        // Paid vs Unpaid Donut
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumIconBadge(
                            icon = TutionIcons.Target,
                            tint = c.goldText,
                            containerStart = c.goldContainer,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            iconSize = 19.dp
                        )
                        Text(s.paymentBreakdown, style = MaterialTheme.typography.titleMedium)
                    }
                    PaymentStatusDonutChart(summary = m, bengali = bn)
                }
            }
        }

        // Subject-wise & Class-wise distribution
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(s.subjectDistribution, style = MaterialTheme.typography.titleMedium)
                    HorizontalDistributionList(d.subjectDistribution, bn, s.noStudentsYet)
                    Spacer(Modifier.height(4.dp))
                    Text(s.classDistribution, style = MaterialTheme.typography.titleMedium)
                    HorizontalDistributionList(d.classDistribution, bn, s.noStudentsYet)
                }
            }
        }

        // Recent Payment Activity
        item {
            SectionHeader(
                title = s.recentPayments,
                actionLabel = if (d.recentPayments.isNotEmpty()) (if (bn) "ইতিহাস" else "History") else null,
                onAction = if (d.recentPayments.isNotEmpty()) onOpenPaymentHistory else null,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        if (d.recentPayments.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(
                            icon = TutionIcons.Banknote,
                            tint = c.mutedText,
                            containerStart = c.sandSurface,
                            size = 42.dp
                        )
                        Text(
                            s.noPaymentsYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.mutedText
                        )
                    }
                }
            }
        } else {
            items(d.recentPayments, key = { it.transaction.id }) { item ->
                SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PremiumIconBadge(
                                icon = TutionIcons.Banknote,
                                tint = c.paid,
                                containerStart = c.paidSoft,
                                size = 42.dp,
                                cornerRadius = 13.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(item.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${PaymentMethod.fromKey(item.transaction.method).label(bn)} • ${LedgerDate.parseIso(item.transaction.paymentDateIso)?.localizedFullLabel(bn) ?: item.transaction.paymentDateIso}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.mutedText
                                )
                            }
                        }
                        Text(
                            formatCurrency(item.transaction.amount, cur, bn),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = c.paid,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSubStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = Color.White.copy(alpha = 0.76f),
            maxLines = 1
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniStatCard(label: String, count: Int, accent: Color, bn: Boolean, modifier: Modifier = Modifier) {
    val c = TutionTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 0.dp else 1.5.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), accent)))
            )
            Column(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (bn) LedgerDate.toBengaliDigits(count.toString()) else count.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = c.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
