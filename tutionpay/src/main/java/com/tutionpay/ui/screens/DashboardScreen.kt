package com.tutionpay.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.CollectionTrendBarChart
import com.tutionpay.ui.components.HorizontalDistributionList
import com.tutionpay.ui.components.PaymentStatusDonutChart
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.QuickActionTile
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.LobsterBrandFamily
import com.tutionpay.ui.theme.TutionTheme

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
    onOpenAttendance: () -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val cur = state.preferences.currencySymbol
    val teacher = state.preferences.teacherProfile
    val d = state.dashboard
    val m = d.currentMonth
    val today = LedgerDate.today()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Curved emerald brand header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.linearGradient(listOf(c.heroStart, c.heroEnd)))
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandLogoImage(size = 42.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Tution Pay™",
                                    fontFamily = LobsterBrandFamily,
                                    fontSize = 23.sp,
                                    color = c.gold,
                                    lineHeight = 25.sp
                                )
                                Text(
                                    text = "Manage • Teach • Earn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("dashboard_bell_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (state.unreadCount > 0) {
                                            Badge(containerColor = c.gold, contentColor = Color(0xFF1A1400)) {
                                                Text(state.unreadCount.coerceAtMost(99).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = s.notifications,
                                        tint = Color.White
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            PersonAvatar(
                                name = teacher.fullName.ifBlank { "T" },
                                photoPath = teacher.photoPath,
                                size = 40.dp,
                                borderColor = c.gold
                            )
                        }
                    }

                    // Greeting + date
                    Column {
                        Text(
                            text = s.welcomeBack(teacher.fullName),
                            style = MaterialTheme.typography.headlineSmall,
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
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }

                    // Hero Monthly Collection Panel
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, c.gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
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
                                Column {
                                    Text(
                                        text = "${s.monthlyCollection} • ${LedgerDate.monthYearFromKey(m.yearMonthKey, bn)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.86f)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = formatCurrency(m.collectedTotal, cur, bn),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = c.gold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = c.gold
                                ) {
                                    Text(
                                        text = if (bn) LedgerDate.toBengaliDigits("${m.collectionPercent}%") else "${m.collectionPercent}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF1A1400),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { m.collectionPercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = c.gold,
                                trackColor = Color.White.copy(alpha = 0.22f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                HeroSubStat(s.expectedFees, formatCurrency(m.expectedTotal, cur, bn))
                                HeroSubStat(s.outstandingDue, formatCurrency(d.totalOutstandingAllTime, cur, bn))
                                HeroSubStat(s.totalStudents, if (bn) LedgerDate.toBengaliDigits(d.totalStudents.toString()) else d.totalStudents.toString())
                            }
                        }
                    }
                }
            }
        }

        // Student status overview strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatCard(s.active, d.activeStudents, MaterialTheme.colorScheme.primary, bn, Modifier.weight(1f))
                MiniStatCard(s.paid, m.paidCount, c.paid, bn, Modifier.weight(1f))
                MiniStatCard(s.partial, m.partialCount, c.partial, bn, Modifier.weight(1f))
                MiniStatCard(s.due, m.unpaidCount + m.overdueCount, c.due, bn, Modifier.weight(1f))
                MiniStatCard(s.inactive, d.inactiveStudents, c.inactive, bn, Modifier.weight(1f))
            }
        }

        // 8 Quick Actions Grid (4x2)
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(s.quickActions, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(Icons.Rounded.PersonAdd, s.addStudent, MaterialTheme.colorScheme.primary, onAddStudent, Modifier.weight(1f).testTag("qa_add_student"))
                    QuickActionTile(Icons.Rounded.Group, s.viewStudents, c.upcoming, onOpenStudents, Modifier.weight(1f).testTag("qa_students"))
                    QuickActionTile(Icons.Rounded.Payments, s.recordPayment, c.paid, onRecordPayment, Modifier.weight(1f).testTag("qa_record_payment"))
                    QuickActionTile(Icons.Rounded.History, s.paymentHistory, c.partial, onOpenPaymentHistory, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(Icons.Rounded.Badge, s.studentPdf, c.due, onGenerateStudentPdf, Modifier.weight(1f).testTag("qa_student_pdf"))
                    QuickActionTile(Icons.Rounded.PictureAsPdf, s.financialReport, Color(0xFF7C3AED), onGenerateFinancialPdf, Modifier.weight(1f))
                    QuickActionTile(Icons.Rounded.AccountBalance, s.manageAcademy, Color(0xFF0F766E), onOpenAcademy, Modifier.weight(1f))
                    QuickActionTile(Icons.Rounded.Category, s.manageCategories, Color(0xFF9C7800), onOpenCategories, Modifier.weight(1f))
                }
            }
        }

        // Quick jump to Batches & Attendance
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBatches
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(s.batchesAndSchedule, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (bn) "${LedgerDate.toBengaliDigits(state.batches.size.toString())}টি ব্যাচ" else "${state.batches.size} batches",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.subtleText
                            )
                        }
                    }
                }
                SoftCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAttendance
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = c.upcoming)
                        Column {
                            Text(s.attendance, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (bn) "${LedgerDate.toBengaliDigits(state.attendance.size.toString())}টি রেকর্ড" else "${state.attendance.size} logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.subtleText
                            )
                        }
                    }
                }
            }
        }

        // Batch-wise Collection overview (tap any batch to open roster & record payments)
        if (d.batchCollections.isNotEmpty()) {
            item {
                Text(
                    if (bn) "ব্যাচভিত্তিক আদায়" else "Batch-wise Collection",
                    style = MaterialTheme.typography.titleMedium,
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(s.collectionTrend, style = MaterialTheme.typography.titleMedium)
                    }
                    CollectionTrendBarChart(trend = d.monthlyTrend, bengali = bn)
                }
            }
        }

        // Paid vs Unpaid Donut
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.paymentBreakdown, style = MaterialTheme.typography.titleMedium)
                    PaymentStatusDonutChart(summary = m, bengali = bn)
                }
            }
        }

        // Subject-wise & Class-wise distribution
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            Text(
                s.recentPayments,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        if (d.recentPayments.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text(
                        s.noPaymentsYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.subtleText,
                        modifier = Modifier.padding(16.dp)
                    )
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
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(c.paidSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = c.paid, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(item.studentName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${PaymentMethod.fromKey(item.transaction.method).label(bn)} • ${LedgerDate.parseIso(item.transaction.paymentDateIso)?.localizedFullLabel(bn) ?: item.transaction.paymentDateIso}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.subtleText
                                )
                            }
                        }
                        Text(
                            formatCurrency(item.transaction.amount, cur, bn),
                            style = MaterialTheme.typography.titleSmall,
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
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
        Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun MiniStatCard(label: String, count: Int, accent: Color, bn: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TutionTheme.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (bn) LedgerDate.toBengaliDigits(count.toString()) else count.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TutionTheme.colors.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
