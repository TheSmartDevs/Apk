package com.example.ui.screens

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.R
import com.example.domain.LedgerDate
import com.example.domain.MonthlyActivityPoint
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.ThemeMode
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthlyActivityBarChart
import com.example.ui.components.PremiumIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.components.TeacherComparisonChart
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.ManropeFontFamily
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
    onOpenAnalytics: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LedgerTheme.colors.isDark
    val dashboard = uiState.dashboard
    val currency = uiState.preferences.currencySymbol
    val profile = uiState.preferences.userProfile
    val firstName = profile.firstName.ifBlank { profile.fullName.trim() }
    val today = LedgerDate.today()
    val alertCount = dashboard.dueTeachers.size + dashboard.approachingTeachers.size

    val cardBorder = BorderStroke(1.dp, LedgerTheme.colors.cardBorder)
    val cardShadow = if (isDark) 0.dp else 4.dp

    val logoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_official_logo) else null
    val capPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_grad_cap_1798687732674) else null
    val trophyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_trophy_gold_1798687732924) else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // === 1. BRAND HEADER (Logo + Tutor Pay + Notifications + Theme Toggle + Avatar) ===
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF060B18),
                        border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.45f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(40.dp)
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
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                                    append("Tutor ")
                                }
                                withStyle(SpanStyle(color = LedgerTheme.colors.goldText, fontWeight = FontWeight.ExtraBold)) {
                                    append("Pay")
                                }
                            },
                            fontFamily = JakartaFontFamily,
                            fontSize = 20.sp,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1
                        )
                        Text(
                            text = "Learn • Teach • Pay",
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = LedgerTheme.colors.mutedText,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Notification Button with live badge
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = if (isDark) 0.dp else 3.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(0.08f)
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, LedgerTheme.colors.cardBorder, CircleShape)
                            .clickable(onClick = onSeeAllTeachers)
                            .testTag("dashboard_alerts_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications and dues",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp)
                        )
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 6.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(LedgerTheme.colors.coral)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (alertCount > 9) "9" else alertCount.toString(),
                                    fontFamily = JakartaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Theme Toggle Button
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = if (isDark) 0.dp else 3.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(0.08f)
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, LedgerTheme.colors.cardBorder, CircleShape)
                            .clickable(onClick = onToggleTheme)
                            .testTag("quick_theme_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (uiState.preferences.themeMode == ThemeMode.DARK || isDark) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = "Toggle theme",
                            tint = LedgerTheme.colors.goldText,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // User Avatar (tap to edit profile)
                    UserProfileAvatar(
                        profile = profile,
                        size = 44.dp,
                        borderColor = LedgerTheme.colors.goldAccent.copy(alpha = 0.8f),
                        borderWidth = 2.dp,
                        modifier = Modifier
                            .clickable(onClick = onOpenProfile)
                            .testTag("dashboard_user_avatar")
                    )
                }
            }
        }

        // === 2. PERSONALIZED GREETING HERO WITH 3D GRADUATION CAP ILLUSTRATION ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(
                                    Color(0xFF10192D),
                                    Color(0xFF15203A),
                                    Color(0xFF1E2232)
                                )
                            } else {
                                listOf(
                                    Color(0xFFFFFFFF),
                                    Color(0xFFFFF8EC),
                                    Color(0xFFFFEBD0)
                                )
                            }
                        )
                    )
                    .border(
                        1.dp,
                        if (isDark) LedgerTheme.colors.goldAccent.copy(alpha = 0.25f) else LedgerTheme.colors.goldAccent.copy(alpha = 0.35f),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (profile.academicClass.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color(0xFF1E2B46) else Color(0xFFFFFFFF).copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = profile.academicClass,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTheme.colors.goldText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = if (firstName.isNotBlank()) "Hey, $firstName! 👋" else "Welcome! 👋",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 27.sp, lineHeight = 32.sp),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("dashboard_greeting_text")
                        )
                        Text(
                            text = "Ready to make today productive?",
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText,
                            maxLines = 2
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0B0F19))
                            .border(1.5.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_grad_cap_1798687732674,
                            contentDescription = "Academic cap and books",
                            placeholder = capPreview,
                            error = capPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // === 3. DEEP MIDNIGHT-NAVY FINANCIAL OVERVIEW CARD (Hero Card from Demo!) ===
        item {
            HeroFinancialOverviewCard(
                paidThisMonth = dashboard.paidThisMonth,
                monthlyTarget = dashboard.monthlyTarget,
                progressPercent = (dashboard.monthlyProgressFraction * 100).toInt(),
                currency = currency,
                monthLabel = LedgerDate.monthFullName(today.month),
                monthlyActivity = dashboard.monthlyActivity,
                onClick = onOpenAnalytics
            )
        }

        // === 4. RESPONSIVE 4-METRIC STATISTICS CARDS (4-column on wide, crisp 2x2 on compact) ===
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useFourColumn = maxWidth >= 420.dp
                if (useFourColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard(
                            icon = Icons.Rounded.Group,
                            iconTint = LedgerTheme.colors.info,
                            iconBg = LedgerTheme.colors.infoContainer,
                            value = dashboard.activeTeachersCount.toString(),
                            label = "Active Tutors",
                            trendText = "${dashboard.dueTeachers.size} due",
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f),
                            onClick = onSeeAllTeachers
                        )
                        StatMiniCard(
                            icon = Icons.Rounded.CalendarMonth,
                            iconTint = LedgerTheme.colors.coralText,
                            iconBg = LedgerTheme.colors.coralContainer,
                            value = SalaryCalculator.formatDays(dashboard.totalTeachingDays),
                            label = "Teaching Days",
                            trendText = "+${SalaryCalculator.formatDays(dashboard.teachingDaysThisMonth)} mo",
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            icon = Icons.Rounded.Loop,
                            iconTint = LedgerTheme.colors.success,
                            iconBg = LedgerTheme.colors.successContainer,
                            value = dashboard.totalCompletedCycles.toString(),
                            label = "Cycles Done",
                            trendText = "Unlocked",
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            iconTint = LedgerTheme.colors.indigo,
                            iconBg = LedgerTheme.colors.indigoContainer,
                            value = SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency),
                            label = "Total Paid",
                            trendText = "All time",
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAnalytics
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatTileWide(
                                icon = Icons.Rounded.Group,
                                iconTint = LedgerTheme.colors.info,
                                iconBg = LedgerTheme.colors.infoContainer,
                                value = dashboard.activeTeachersCount.toString(),
                                label = "Active Tutors",
                                badge = "${dashboard.dueTeachers.size} due",
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f),
                                onClick = onSeeAllTeachers
                            )
                            StatTileWide(
                                icon = Icons.Rounded.CalendarMonth,
                                iconTint = LedgerTheme.colors.coralText,
                                iconBg = LedgerTheme.colors.coralContainer,
                                value = SalaryCalculator.formatDays(dashboard.totalTeachingDays),
                                label = "Teaching Days",
                                badge = "+${SalaryCalculator.formatDays(dashboard.teachingDaysThisMonth)} mo",
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatTileWide(
                                icon = Icons.Rounded.Loop,
                                iconTint = LedgerTheme.colors.success,
                                iconBg = LedgerTheme.colors.successContainer,
                                value = dashboard.totalCompletedCycles.toString(),
                                label = "Cycles Done",
                                badge = "Unlocked",
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                            StatTileWide(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                iconTint = LedgerTheme.colors.indigo,
                                iconBg = LedgerTheme.colors.indigoContainer,
                                value = SalaryCalculator.formatMoney(dashboard.totalPaidAmount, currency),
                                label = "Total Paid",
                                badge = "All time",
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAnalytics
                            )
                        }
                    }
                }
            }
        }

        // === 5. PROMINENT CORAL-ORANGE GRADIENT "+ Add Tutor >" CTA BUTTON ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = LedgerTheme.colors.coral,
                        spotColor = LedgerTheme.colors.coral
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(LedgerTheme.colors.coralBrush)
                    .clickable(onClick = onAddTeacher)
                    .padding(horizontal = 20.dp)
                    .testTag("dashboard_add_teacher"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                    Text(
                        text = "Add Tutor",
                        fontFamily = JakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(24.dp)
                )
            }
        }

        // === 6. MONTHLY PROGRESS CARD (Orange-Gold Animated Gradient Bar) ===
        item {
            val pct = (dashboard.monthlyProgressFraction * 100).toInt().coerceIn(0, 100)
            val animatedProgress by animateFloatAsState(
                targetValue = dashboard.monthlyProgressFraction,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "monthly_progress_bar"
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                shadowElevation = cardShadow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Monthly Progress",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MonoNumber(
                            text = "$pct%",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pct > 0) LedgerTheme.colors.coralText else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Thick gradient progress track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(LedgerTheme.colors.sandTrack)
                    ) {
                        if (animatedProgress > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(LedgerTheme.colors.goldProgressBrush)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = null,
                                tint = LedgerTheme.colors.coralText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${SalaryCalculator.formatMoney(dashboard.paidThisMonth, currency)} / ${SalaryCalculator.formatMoney(dashboard.monthlyTarget, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Remaining: ${SalaryCalculator.formatMoney(dashboard.monthlyRemaining, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }
            }
        }

        // === 7. GOLDEN TROPHY STATUS BANNER ("You're on track!") ===
        item {
            val bannerTitle = when {
                uiState.teachers.isEmpty() -> "Start your journey!"
                dashboard.dueTeachers.isNotEmpty() -> "${dashboard.dueTeachers.size} payment(s) due"
                dashboard.monthlyProgressFraction >= 0.7f -> "You're on track!"
                else -> "Keep going strong!"
            }
            val bannerSub = when {
                uiState.teachers.isEmpty() -> "Add your first tutor to begin tracking."
                dashboard.dueTeachers.isNotEmpty() -> "Review completed salary cycles ready to pay."
                dashboard.monthlyProgressFraction >= 0.7f -> "Great progress toward your monthly goal."
                else -> "Log teaching days to keep cycles accurate."
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(Color(0xFF1D1A12), Color(0xFF16213B), Color(0xFF0E2554))
                            } else {
                                listOf(Color(0xFFFFF4D6), Color(0xFFFFEAB5), Color(0xFFFFE096))
                            }
                        )
                    )
                    .border(
                        1.dp,
                        LedgerTheme.colors.goldAccent.copy(alpha = if (isDark) 0.40f else 0.60f),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = if (uiState.teachers.isEmpty()) onAddTeacher else onOpenAnalytics)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0B0F19))
                            .border(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_trophy_gold_1798687732924,
                            contentDescription = "Achievement trophy",
                            placeholder = trophyPreview,
                            error = trophyPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = bannerTitle,
                            fontFamily = JakartaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = if (isDark) LedgerTheme.colors.goldAccent else Color(0xFF101827)
                        )
                        Text(
                            text = bannerSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFDDE6F5) else Color(0xFF334155),
                            maxLines = 2
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF233252) else Color(0xFF101827)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "View details",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // === 8. EMPTY STATE (No fake stats or misleading data!) ===
        if (uiState.teachers.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateView(
                    title = "No Tutors Added Yet",
                    subtitle = "All balances start cleanly at 0. Add your first tutor to track classes, cross-month cycles, and payments.",
                    actionLabel = "Add First Tutor",
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // === 9. ACTIVE ROSTER ===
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

        // === 10. UPCOMING CLASSES ===
        if (dashboard.upcomingSchedules.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Upcoming Classes",
                    subtitle = "Tap checkmark to log today quickly"
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (item.isToday) onQuickToggleToday(item.teacher)
                                        else onTeacherClick(item.teacher.id)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TeacherAvatar(teacher = item.teacher, size = 42.dp)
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
                                            modifier = Modifier.size(14.dp)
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
                                            tint = if (item.isMarkedAlready) LedgerTheme.colors.success else LedgerTheme.colors.mutedText,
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

        // === 11. DUE PAYMENT REMINDERS ===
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
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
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
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LedgerTheme.colors.coralText
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onRecordPayment(s.teacher) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = LedgerTheme.colors.coral,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                                ) {
                                    Text("Pay", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // === 12. CHARTS ===
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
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

        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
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
private fun HeroFinancialOverviewCard(
    paidThisMonth: Double,
    monthlyTarget: Double,
    progressPercent: Int,
    currency: String,
    monthLabel: String,
    monthlyActivity: List<MonthlyActivityPoint>,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = Color(0xFF0A2050),
                spotColor = Color(0xFF0A2050)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(LedgerTheme.colors.heroNavyBrush)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF4A78C9).copy(alpha = 0.65f),
                        Color(0xFF1E3A73).copy(alpha = 0.35f),
                        LedgerTheme.colors.goldAccent.copy(alpha = 0.6f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Total Paid",
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color(0xFFD5E1F7)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = SalaryCalculator.formatMoney(paidThisMonth, currency),
                        fontFamily = JakartaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 33.sp,
                        letterSpacing = (-1.0).sp,
                        color = Color.White,
                        maxLines = 1,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF20B486).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color(0xFF20B486).copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (monthlyTarget > 0) "↑ $progressPercent%" else "0% goal",
                            fontFamily = JakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF4ADE80),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = monthLabel,
                        fontFamily = ManropeFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = Color(0xFFB3C5E5),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // Glowing Ascending Gold-Orange Bar Chart with Trend Arrow
            val bars = if (monthlyActivity.any { it.completedDays > 0.0 }) {
                val maxVal = monthlyActivity.maxOf { it.completedDays }.coerceAtLeast(1.0)
                monthlyActivity.takeLast(5).map { (it.completedDays / maxVal).toFloat().coerceIn(0.18f, 1f) }
            } else {
                listOf(0.20f, 0.34f, 0.48f, 0.66f, 0.85f)
            }
            val barAlphaScale = if (monthlyActivity.any { it.completedDays > 0.0 }) 1f else 0.42f

            Canvas(
                modifier = Modifier
                    .width(96.dp)
                    .height(74.dp)
            ) {
                val count = bars.size
                val gap = 6.dp.toPx()
                val barW = (size.width - gap * (count - 1)) / count
                val maxH = size.height * 0.72f
                val baseY = size.height

                // Smooth upward trend arrow line
                val arrowPath = Path().apply {
                    moveTo(barW * 0.5f, baseY - maxH * bars.first() - 10.dp.toPx())
                    for (i in 1 until count) {
                        val x = i * (barW + gap) + barW * 0.5f
                        val y = baseY - maxH * bars[i] - 10.dp.toPx()
                        lineTo(x, y)
                    }
                }
                drawPath(
                    path = arrowPath,
                    color = Color(0xFF4F8DF5).copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val tipX = (count - 1) * (barW + gap) + barW * 0.5f
                val tipY = baseY - maxH * bars.last() - 10.dp.toPx()
                drawLine(
                    color = Color(0xFF60A5FA),
                    start = Offset(tipX - 6.dp.toPx(), tipY + 1.dp.toPx()),
                    end = Offset(tipX, tipY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF60A5FA),
                    start = Offset(tipX - 1.dp.toPx(), tipY + 6.dp.toPx()),
                    end = Offset(tipX, tipY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                bars.forEachIndexed { idx, frac ->
                    val bh = (maxH * frac).coerceAtLeast(8.dp.toPx())
                    val left = idx * (barW + gap)
                    val top = baseY - bh
                    val barColorTop = Color(0xFFF5B942).copy(alpha = barAlphaScale)
                    val barColorBottom = Color(0xFFFF6848).copy(alpha = barAlphaScale * 0.88f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(barColorTop, barColorBottom)),
                        topLeft = Offset(left, top),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTileWide(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    value: String,
    label: String,
    badge: String,
    border: BorderStroke,
    shadow: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .shadow(shadow, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(0.06f))
            .clip(RoundedCornerShape(22.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = badge,
                    fontFamily = JakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = LedgerTheme.colors.success,
                    maxLines = 1
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MonoNumber(
                    text = value,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = LedgerTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    value: String,
    label: String,
    trendText: String,
    border: BorderStroke,
    shadow: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .shadow(shadow, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.06f))
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            }
            MonoNumber(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LedgerTheme.colors.mutedText,
                maxLines = 2,
                lineHeight = 14.sp
            )
            Text(
                text = trendText,
                fontFamily = JakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                color = LedgerTheme.colors.success,
                maxLines = 1
            )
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
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        shadowElevation = shadowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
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
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitleRight,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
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
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
