package com.tutionpay.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tutionpay.R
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
import com.tutionpay.ui.components.RichTintedCard
import com.tutionpay.ui.components.SectionHeader
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.SquircleTopButton
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.AnimatedMetricText
import com.tutionpay.ui.theme.BengaliFontFamily
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.ManropeFontFamily
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable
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
    onToggleTheme: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val displayFont = if (bn) BengaliFontFamily else JakartaFontFamily
    val bodyFont = if (bn) BengaliFontFamily else ManropeFontFamily
    val isDark = c.isDark
    val cur = state.preferences.currencySymbol
    val teacher = state.preferences.teacherProfile
    val academy = state.preferences.academyProfile
    val d = state.dashboard
    val m = d.currentMonth
    val today = LedgerDate.today()
    val firstName = teacher.fullName.trim().substringBefore(" ").ifBlank { teacher.fullName.trim() }
    val isFirstTime = state.students.isEmpty()
    val pendingCount = m.unpaidCount + m.overdueCount + m.partialCount

    val capPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tp_hero_welcome) else null
    val trophyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tp_trophy_gold) else null
    val cardShadow = if (isDark) 0.dp else 4.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // === 1. BRAND HEADER (Matches App 1's Logo + Split Wordmark + Bell + Theme + Avatar) ===
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = if (isDark) 0.dp else 4.dp,
                                shape = CircleShape,
                                ambientColor = c.heroStart.copy(alpha = 0.25f)
                            )
                    ) {
                        BrandLogoImage(size = 44.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                ) {
                                    append("Tution ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = c.goldText,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                ) {
                                    append("Pay")
                                }
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = s.tagline,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = c.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SquircleTopButton(
                        icon = TutionIcons.Bell,
                        contentDescription = s.notifications,
                        onClick = onOpenNotifications,
                        badgeCount = state.unreadCount.takeIf { it > 0 } ?: pendingCount,
                        testTag = "dashboard_bell_button"
                    )
                    SquircleTopButton(
                        icon = if (isDark) TutionIcons.Sun else TutionIcons.Moon,
                        contentDescription = if (bn) "থিম পরিবর্তন" else "Toggle Theme",
                        onClick = onToggleTheme,
                        tint = c.goldText,
                        testTag = "dashboard_theme_button"
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressScaleClickable(pressedScale = 0.92f, onClick = onOpenProfile)
                            .testTag("dashboard_teacher_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonAvatar(
                            name = teacher.fullName.ifBlank { "T" },
                            photoPath = teacher.photoPath,
                            size = 42.dp,
                            borderColor = c.gold.copy(alpha = 0.85f),
                            borderWidth = 2.dp
                        )
                    }
                }
            }
        }

        // === 2. PERSONALIZED WELCOME GREETING HERO CARD (Emerald + Gold Edition) ===
        item {
            val greetingBrush = Brush.horizontalGradient(
                if (isDark) {
                    listOf(Color(0xFF0A2418), Color(0xFF0F3220), Color(0xFF1F2414))
                } else {
                    listOf(Color(0xFFFFFFFF), Color(0xFFF1F9F4), Color(0xFFFFF4D6))
                }
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = cardShadow,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = c.heroStart.copy(alpha = 0.14f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(greetingBrush)
                    .border(
                        width = 1.2.dp,
                        color = c.gold.copy(alpha = if (isDark) 0.42f else 0.58f),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val badgeLabel = when {
                            academy.isConfigured -> academy.academyName
                            teacher.primarySubject.isNotBlank() -> teacher.primarySubject
                            else -> today.localizedFullLabel(bn)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDark) Color(0xFF133825) else Color.White.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, c.gold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = c.goldText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (firstName.isNotBlank()) s.welcomeBack(firstName) else s.welcomeFallback,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (bn) 24.sp else 27.sp,
                                lineHeight = if (bn) 34.sp else 32.sp,
                                letterSpacing = if (bn) 0.sp else (-0.75).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("dashboard_greeting_text")
                        )
                        Text(
                            text = if (isFirstTime) s.welcomeSubtitleFirstTime else s.welcomeSubtitleReturning,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = c.mutedText,
                            maxLines = 2
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF06301A))
                            .border(1.5.dp, c.gold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_tp_hero_welcome,
                            contentDescription = null,
                            placeholder = capPreview,
                            error = capPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // === 3. DEEP EMERALD-GOLD HERO FINANCIAL OVERVIEW CARD ===
        item {
            HeroCollectionCard(
                collected = m.collectedTotal,
                expected = m.expectedTotal,
                outstanding = d.totalOutstandingAllTime,
                totalStudents = d.totalStudents,
                progressPercent = m.collectionPercent,
                currency = cur,
                monthLabel = LedgerDate.shortMonthYearFromKey(m.yearMonthKey, bn),
                trendPoints = d.monthlyTrend.map { it.collectedTotal },
                bn = bn,
                onClick = onOpenPaymentHistory
            )
        }

        // === 4. COMPACT HIGH-DENSITY RICH TINTED KPI GRID (2x2 phone / 4-col wide) ===
        item {
            val activeAccent = if (isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
            val activeCountStr = if (bn) LedgerDate.toBengaliDigits(d.activeStudents.toString()) else d.activeStudents.toString()
            val batchesCountStr = if (bn) LedgerDate.toBengaliDigits(state.batches.size.toString()) else state.batches.size.toString()
            val paidBadge = if (bn) "${LedgerDate.toBengaliDigits(m.paidCount.toString())} জন পরিশোধিত" else "${m.paidCount} paid"
            val dueBadge = if (bn) "${LedgerDate.toBengaliDigits(pendingCount.toString())} জন বাকি" else "$pendingCount pending"
            val activeBadge = if (bn) "${LedgerDate.toBengaliDigits(d.inactiveStudents.toString())} নিষ্ক্রিয়" else "${d.inactiveStudents} inactive"
            val batchBadge = if (bn) "${LedgerDate.toBengaliDigits(state.attendance.size.toString())} হাজিরা" else "${state.attendance.size} logs"

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().staggeredEnter(1)) {
                val useFourColumn = maxWidth >= 460.dp
                if (useFourColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RichKpiCard(TutionIcons.Students, activeAccent, c.emeraldContainer, activeCountStr, s.totalStudents, activeBadge, cardShadow, Modifier.weight(1f), compact = true, onClick = onOpenStudents)
                        RichKpiCard(TutionIcons.CheckCircle, c.paid, c.paidSoft, formatCurrency(m.collectedTotal, cur, bn), s.collected, paidBadge, cardShadow, Modifier.weight(1f), compact = true, onClick = onOpenPaymentHistory)
                        RichKpiCard(TutionIcons.AlertTriangle, c.due, c.dueSoft, formatCurrency(d.totalOutstandingAllTime, cur, bn), s.outstandingDue, dueBadge, cardShadow, Modifier.weight(1f), compact = true, onClick = onRecordPayment)
                        RichKpiCard(TutionIcons.GraduationCap, c.violet, c.violetSoft, batchesCountStr, s.batchesAndSchedule, batchBadge, cardShadow, Modifier.weight(1f), compact = true, onClick = onOpenBatches)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RichKpiCard(TutionIcons.Students, activeAccent, c.emeraldContainer, activeCountStr, s.active, activeBadge, cardShadow, Modifier.weight(1f), onClick = onOpenStudents)
                            RichKpiCard(TutionIcons.CheckCircle, c.paid, c.paidSoft, formatCurrency(m.collectedTotal, cur, bn), s.collected, paidBadge, cardShadow, Modifier.weight(1f), onClick = onOpenPaymentHistory)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            RichKpiCard(TutionIcons.AlertTriangle, c.due, c.dueSoft, formatCurrency(d.totalOutstandingAllTime, cur, bn), s.outstandingDue, dueBadge, cardShadow, Modifier.weight(1f), onClick = onRecordPayment)
                            RichKpiCard(TutionIcons.GraduationCap, c.violet, c.violetSoft, batchesCountStr, s.batchesAndSchedule, batchBadge, cardShadow, Modifier.weight(1f), onClick = onOpenBatches)
                        }
                    }
                }
            }
        }

        // === 5. SIGNATURE EMERALD-TO-GOLD PRIMARY CTA (+ Add Student >) ===
        item {
            GradientPrimaryButton(
                text = if (isFirstTime) "${s.getStarted} — ${s.addStudent}" else s.addStudent,
                leadingIcon = TutionIcons.Plus,
                trailingIcon = TutionIcons.ChevronRight,
                onClick = onAddStudent,
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEnter(2),
                testTag = "hero_add_student_cta"
            )
        }

        // === 6. MONTHLY COLLECTION PROGRESS CARD ===
        item {
            val pctText = if (bn) LedgerDate.toBengaliDigits("${m.collectionPercent}%") else "${m.collectionPercent}%"
            RichTintedCard(
                accent = if (m.collectionPercent > 0) c.goldText else MaterialTheme.colorScheme.primary,
                tintAlpha = if (isDark) 0.12f else 0.05f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.monthlyProgress,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AnimatedMetricText(
                            text = pctText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (m.collectionPercent > 0) c.goldText else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    AnimatedLinearBar(
                        progress = m.collectionPercent / 100f,
                        height = 11.dp,
                        trackColor = c.sandTrack,
                        brush = c.goldProgressBrush
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(TutionIcons.Target, contentDescription = null, tint = c.goldText, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${formatCurrency(m.collectedTotal, cur, bn)} / ${formatCurrency(m.expectedTotal, cur, bn)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${s.remainingPrefix} ${formatCurrency(m.remainingDue, cur, bn)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = c.mutedText
                        )
                    }
                }
            }
        }

        // === 7. GOLDEN TROPHY STATUS BANNER (Matches App 1's Emotional Anchor) ===
        item {
            val isComplete = !isFirstTime && m.expectedTotal > 0 && m.remainingDue == 0L
            val bannerTitle = when {
                isFirstTime -> s.bannerStartTitle
                isComplete -> s.bannerCompleteTitle
                pendingCount > 0 -> s.bannerDueTitle(pendingCount)
                m.collectionPercent >= 70 -> s.bannerTrackTitle
                else -> s.bannerKeepGoingTitle
            }
            val bannerSub = when {
                isFirstTime -> s.bannerStartSub
                isComplete -> s.bannerCompleteSub
                pendingCount > 0 -> s.bannerDueSub
                m.collectionPercent >= 70 -> s.bannerTrackSub
                else -> s.bannerKeepGoingSub
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (isDark) 0.dp else 4.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = c.gold.copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(Color(0xFF1F1A0D), Color(0xFF0E2B1C), Color(0xFF0A3A22))
                            } else {
                                listOf(Color(0xFFFFF6DC), Color(0xFFFFEBB8), Color(0xFFE9F5EE))
                            }
                        )
                    )
                    .border(
                        1.2.dp,
                        c.gold.copy(alpha = if (isDark) 0.50f else 0.72f),
                        RoundedCornerShape(22.dp)
                    )
                    .pressScaleClickable(
                        pressedScale = 0.975f,
                        onClick = if (isFirstTime) onAddStudent else onRecordPayment
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color(0xFF062B16))
                            .border(1.2.dp, c.gold.copy(alpha = 0.70f), RoundedCornerShape(15.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_tp_trophy_gold,
                            contentDescription = null,
                            placeholder = trophyPreview,
                            error = trophyPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            ),
                            color = if (isDark) c.gold else Color(0xFF0D1B2A)
                        )
                        Text(
                            text = bannerSub,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = if (isDark) Color(0xFFE2F1E8) else Color(0xFF1E3A2A),
                            maxLines = 2
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF184A30) else c.heroStart),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TutionIcons.ChevronRight, contentDescription = null, tint = c.gold, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // === 8. QUICK ACTIONS GRID (4x2 with Rich Tinted Gradient Tiles) ===
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEnter(3),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = s.quickActions)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionTile(TutionIcons.UserPlus, s.addStudent, if (isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, onAddStudent, Modifier.weight(1f).testTag("qa_add_student"))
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

        // === 9. RICH BATCHES & ATTENDANCE JUMP CARDS ===
        item {
            val emAccent = if (isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RichTintedCard(accent = emAccent, modifier = Modifier.weight(1f), onClick = onOpenBatches) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(TutionIcons.GraduationCap, emAccent, c.emeraldContainer, c.emeraldContainer.copy(alpha = 0.6f))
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
                RichTintedCard(accent = c.upcoming, modifier = Modifier.weight(1f), onClick = onOpenAttendance) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(TutionIcons.Checklist, c.upcoming, c.upcomingSoft, c.upcomingSoft.copy(alpha = 0.6f))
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

        // === 10. BATCH-WISE COLLECTION ===
        if (d.batchCollections.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (bn) "ব্যাচভিত্তিক আদায়" else "Batch-wise Collection",
                    actionLabel = if (bn) "সব দেখুন" else "View All",
                    onAction = onOpenBatches
                )
            }
            items(d.batchCollections, key = { "dash_batch_${it.batch.id}" }) { summary ->
                BatchSummaryCard(
                    summary = summary,
                    currencySymbol = cur,
                    bn = bn,
                    onOpen = { onOpenBatch(summary.batch.id) }
                )
            }
        }

        // === 11. ANALYTICS CHARTS ===
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PremiumIconBadge(
                            icon = TutionIcons.Analytics,
                            tint = if (isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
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

        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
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

        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(s.subjectDistribution, style = MaterialTheme.typography.titleMedium)
                    HorizontalDistributionList(d.subjectDistribution, bn, s.noStudentsYet)
                    Spacer(Modifier.height(4.dp))
                    Text(s.classDistribution, style = MaterialTheme.typography.titleMedium)
                    HorizontalDistributionList(d.classDistribution, bn, s.noStudentsYet)
                }
            }
        }

        // === 12. RECENT PAYMENTS ===
        item {
            SectionHeader(
                title = s.recentPayments,
                actionLabel = if (d.recentPayments.isNotEmpty()) (if (bn) "ইতিহাস" else "History") else null,
                onAction = if (d.recentPayments.isNotEmpty()) onOpenPaymentHistory else null
            )
        }
        if (d.recentPayments.isEmpty()) {
            item {
                RichTintedCard(accent = c.mutedText, tintAlpha = if (isDark) 0.08f else 0.04f, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PremiumIconBadge(TutionIcons.Banknote, c.mutedText, c.sandSurface, size = 42.dp)
                        Text(s.noPaymentsYet, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                    }
                }
            }
        } else {
            items(d.recentPayments, key = { it.transaction.id }) { item ->
                RichTintedCard(accent = c.paid, tintAlpha = if (isDark) 0.10f else 0.05f, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PremiumIconBadge(TutionIcons.Banknote, c.paid, c.paidSoft, size = 42.dp, cornerRadius = 13.dp)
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
private fun HeroCollectionCard(
    collected: Long,
    expected: Long,
    outstanding: Long,
    totalStudents: Int,
    progressPercent: Int,
    currency: String,
    monthLabel: String,
    trendPoints: List<Long>,
    bn: Boolean,
    onClick: () -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val displayFont = if (bn) BengaliFontFamily else JakartaFontFamily
    val bodyFont = if (bn) BengaliFontFamily else ManropeFontFamily
    val pctStr = if (bn) LedgerDate.toBengaliDigits("$progressPercent%") else "$progressPercent%"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = c.heroStart.copy(alpha = 0.45f),
                spotColor = c.heroStart.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(c.heroBrush)
            .border(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    listOf(
                        c.emeraldAccent.copy(alpha = 0.70f),
                        Color.White.copy(alpha = 0.24f),
                        c.gold.copy(alpha = 0.78f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.monthlyCollection,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = Color(0xFFD5F0DF)
                    )
                    AnimatedMetricText(
                        text = formatCurrency(collected, currency, bn),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = displayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 38.sp,
                            lineHeight = 44.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = c.gold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = c.gold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, c.gold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "↑ $pctStr",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = c.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = bodyFont),
                            color = Color(0xFFC8E6D4),
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                // Ascending gold trend spark bars with emerald growth line (mirrors App 1's hero chart)
                val hasData = trendPoints.any { it > 0L }
                val bars = if (hasData) {
                    val maxVal = trendPoints.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                    trendPoints.takeLast(5).map { (it.toFloat() / maxVal.toFloat()).coerceIn(0.20f, 1f) }
                } else {
                    listOf(0.22f, 0.36f, 0.52f, 0.70f, 0.90f)
                }
                val alphaScale = if (hasData) 1f else 0.55f

                Canvas(modifier = Modifier.width(92.dp).height(68.dp)) {
                    val count = bars.size.coerceAtLeast(1)
                    val gap = 6.dp.toPx()
                    val barW = (size.width - gap * (count - 1)) / count
                    val maxH = size.height * 0.72f
                    val baseY = size.height

                    val arrowPath = Path().apply {
                        moveTo(barW * 0.5f, baseY - maxH * bars.first() - 9.dp.toPx())
                        for (i in 1 until count) {
                            val x = i * (barW + gap) + barW * 0.5f
                            val y = baseY - maxH * bars[i] - 9.dp.toPx()
                            lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = arrowPath,
                        color = Color(0xFF6EE7B7).copy(alpha = 0.92f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    val tipX = (count - 1) * (barW + gap) + barW * 0.5f
                    val tipY = baseY - maxH * bars.last() - 9.dp.toPx()
                    drawLine(Color(0xFFA7F3D0), Offset(tipX - 6.dp.toPx(), tipY + 1.dp.toPx()), Offset(tipX, tipY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color(0xFFA7F3D0), Offset(tipX - 1.dp.toPx(), tipY + 6.dp.toPx()), Offset(tipX, tipY), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)

                    bars.forEachIndexed { idx, frac ->
                        val bh = (maxH * frac).coerceAtLeast(8.dp.toPx())
                        val left = idx * (barW + gap)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0xFFFDE047).copy(alpha = alphaScale),
                                    Color(0xFFD99A00).copy(alpha = alphaScale * 0.90f)
                                )
                            ),
                            topLeft = Offset(left, baseY - bh),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroSubStat(s.expectedFees, formatCurrency(expected, currency, bn))
                HeroSubStat(s.outstandingDue, formatCurrency(outstanding, currency, bn))
                HeroSubStat(
                    s.totalStudents,
                    if (bn) LedgerDate.toBengaliDigits(totalStudents.toString()) else totalStudents.toString()
                )
            }
        }
    }
}

@Composable
private fun HeroSubStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp), color = Color.White.copy(alpha = 0.78f), maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun RichKpiCard(
    icon: ImageVector,
    accent: Color,
    softBg: Color,
    value: String,
    label: String,
    badge: String,
    shadow: Dp,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit = {}
) {
    val c = TutionTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = shadow,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.16f),
                spotColor = accent.copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (c.isDark) 0.18f else 0.10f),
                        accent.copy(alpha = if (c.isDark) 0.06f else 0.02f)
                    )
                )
            )
            .border(1.dp, accent.copy(alpha = if (c.isDark) 0.36f else 0.28f), shape)
            .pressScaleClickable(pressedScale = 0.96f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 13.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PremiumIconBadge(
                    icon = icon,
                    tint = accent,
                    containerStart = softBg,
                    size = if (compact) 34.dp else 38.dp,
                    cornerRadius = 12.dp,
                    iconSize = if (compact) 17.dp else 19.dp
                )
                if (!compact) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = if (c.isDark) 0.22f else 0.12f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = if (compact) 18.sp else 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = c.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
