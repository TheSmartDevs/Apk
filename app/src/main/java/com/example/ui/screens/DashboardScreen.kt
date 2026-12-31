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
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.MonthlyActivityPoint
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.ThemeMode
import com.example.ui.components.AppIcons
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MonoNumber
import com.example.ui.components.MonthlyActivityBarChart
import com.example.ui.components.PremiumIconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.motion.pressScaleClickable
import com.example.ui.components.TeacherComparisonChart
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.currencyAnnotated
import com.example.ui.i18n.formatLocalizedDays
import com.example.ui.i18n.formatLocalizedMoney
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedDigits
import com.example.ui.i18n.localizedMonthName
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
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
    onOpenNotifications: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = strings.language
    val isBn = lang == AppLanguage.BANGLA
    val displayFont = if (isBn) NotoSansBengaliFontFamily else JakartaFontFamily
    val bodyFont = if (isBn) NotoSansBengaliFontFamily else ManropeFontFamily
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // === 1. BRAND HEADER (Logo + Tutor Pay + Alerts + Theme + Avatar) ===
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
                        border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.55f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("official_logo_badge")
                    ) {
                        AsyncImage(
                            model = R.drawable.img_official_logo,
                            contentDescription = "Tutor Pay",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                                    append("Tutor ")
                                }
                                withStyle(SpanStyle(color = LedgerTheme.colors.goldText, fontWeight = FontWeight.ExtraBold)) {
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
                            text = strings.appTagline,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            color = LedgerTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Notifications button (48dp touch target)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressScaleClickable(pressedScale = 0.92f, onClick = onOpenNotifications)
                            .testTag("dashboard_alerts_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(if (isDark) 0.dp else 3.dp, CircleShape, ambientColor = Color.Black.copy(0.08f))
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, LedgerTheme.colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Bell,
                                contentDescription = strings.notificationsTitle,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-3).dp, y = 3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(LedgerTheme.colors.coral)
                                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (if (alertCount > 9) "9+" else alertCount.toString()).localizedDigits(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = displayFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.5.sp
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Theme toggle button (48dp touch target)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .pressScaleClickable(pressedScale = 0.92f, onClick = onToggleTheme)
                            .testTag("quick_theme_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(if (isDark) 0.dp else 3.dp, CircleShape, ambientColor = Color.Black.copy(0.08f))
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, LedgerTheme.colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.preferences.themeMode == ThemeMode.DARK || isDark) {
                                    AppIcons.Sun
                                } else {
                                    AppIcons.Moon
                                },
                                contentDescription = strings.appearance,
                                tint = LedgerTheme.colors.goldText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // User Avatar (48dp touch target)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("dashboard_user_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        UserProfileAvatar(
                            profile = profile,
                            size = 42.dp,
                            borderColor = LedgerTheme.colors.goldAccent.copy(alpha = 0.85f),
                            borderWidth = 2.dp
                        )
                    }
                }
            }
        }

        // === 2. PERSONALIZED GREETING HERO (Tighter, bolder authority) ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(Color(0xFF101B33), Color(0xFF152442), Color(0xFF212433))
                            } else {
                                listOf(Color(0xFFFFFFFF), Color(0xFFFFF8EB), Color(0xFFFFEAD0))
                            }
                        )
                    )
                    .border(
                        1.dp,
                        LedgerTheme.colors.goldAccent.copy(alpha = if (isDark) 0.30f else 0.45f),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (profile.academicClass.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color(0xFF1E2D4D) else Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = localizedClassOption(profile.academicClass, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = LedgerTheme.colors.goldText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = if (firstName.isNotBlank()) "${strings.heyPrefix} $firstName! 👋" else "${strings.welcomeFallback} 👋",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isBn) 26.sp else 28.sp,
                                lineHeight = if (isBn) 34.sp else 33.sp,
                                letterSpacing = if (isBn) 0.sp else (-0.8).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("dashboard_greeting_text")
                        )
                        Text(
                            text = strings.readyToday,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = LedgerTheme.colors.mutedText,
                            maxLines = 2
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0B0F19))
                            .border(1.5.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_hero_grad_cap_1798687732674,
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

        // === 3. DEEP MIDNIGHT-NAVY HERO FINANCIAL CARD (40sp ExtraBold with bold ৳) ===
        item {
            HeroFinancialOverviewCard(
                paidThisMonth = dashboard.paidThisMonth,
                monthlyTarget = dashboard.monthlyTarget,
                progressPercent = (dashboard.monthlyProgressFraction * 100).toInt(),
                currency = currency,
                monthLabel = localizedMonthName(today.month, lang),
                monthlyActivity = dashboard.monthlyActivity,
                onClick = onOpenAnalytics
            )
        }

        // === 4. COMPACT HIGH-DENSITY 4-METRIC CARDS (No excessive empty space!) ===
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useFourColumn = maxWidth >= 430.dp
                val activeLabel = strings.activeTutors
                val daysLabel = strings.teachingDays
                val cyclesLabel = strings.cyclesDone
                val paidLabel = strings.totalPaid
                val dueBadge = "${dashboard.dueTeachers.size.toString().localizedDigits(lang)} ${strings.dueShort}"
                val moBadge = "+${formatLocalizedDays(dashboard.teachingDaysThisMonth, lang)} ${strings.moShort}"
                val paidFormatted = formatLocalizedMoney(dashboard.totalPaidAmount, currency, lang)

                if (useFourColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard(
                            icon = AppIcons.Tutors,
                            iconTint = LedgerTheme.colors.info,
                            iconBg = LedgerTheme.colors.infoContainer,
                            value = dashboard.activeTeachersCount.toString().localizedDigits(lang),
                            label = activeLabel,
                            trendText = dueBadge,
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f),
                            onClick = onSeeAllTeachers
                        )
                        StatMiniCard(
                            icon = AppIcons.Calendar,
                            iconTint = LedgerTheme.colors.coralText,
                            iconBg = LedgerTheme.colors.coralContainer,
                            value = formatLocalizedDays(dashboard.totalTeachingDays, lang),
                            label = daysLabel,
                            trendText = moBadge,
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            icon = AppIcons.Repeat,
                            iconTint = LedgerTheme.colors.success,
                            iconBg = LedgerTheme.colors.successContainer,
                            value = dashboard.totalCompletedCycles.toString().localizedDigits(lang),
                            label = cyclesLabel,
                            trendText = strings.unlocked,
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f)
                        )
                        StatMiniCard(
                            icon = AppIcons.Wallet,
                            iconTint = LedgerTheme.colors.indigo,
                            iconBg = LedgerTheme.colors.indigoContainer,
                            value = paidFormatted,
                            label = paidLabel,
                            trendText = strings.allTime,
                            border = cardBorder,
                            shadow = cardShadow,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAnalytics
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTileCompact(
                                icon = AppIcons.Tutors,
                                iconTint = LedgerTheme.colors.info,
                                iconBg = LedgerTheme.colors.infoContainer,
                                value = dashboard.activeTeachersCount.toString().localizedDigits(lang),
                                label = activeLabel,
                                badge = dueBadge,
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f),
                                onClick = onSeeAllTeachers
                            )
                            StatTileCompact(
                                icon = AppIcons.Calendar,
                                iconTint = LedgerTheme.colors.coralText,
                                iconBg = LedgerTheme.colors.coralContainer,
                                value = formatLocalizedDays(dashboard.totalTeachingDays, lang),
                                label = daysLabel,
                                badge = moBadge,
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTileCompact(
                                icon = AppIcons.Repeat,
                                iconTint = LedgerTheme.colors.success,
                                iconBg = LedgerTheme.colors.successContainer,
                                value = dashboard.totalCompletedCycles.toString().localizedDigits(lang),
                                label = cyclesLabel,
                                badge = strings.unlocked,
                                border = cardBorder,
                                shadow = cardShadow,
                                modifier = Modifier.weight(1f)
                            )
                            StatTileCompact(
                                icon = AppIcons.Wallet,
                                iconTint = LedgerTheme.colors.indigo,
                                iconBg = LedgerTheme.colors.indigoContainer,
                                value = paidFormatted,
                                label = paidLabel,
                                badge = strings.allTime,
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

        // === 5. PROMINENT CORAL GRADIENT "+ Add Tutor >" CTA ===
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = LedgerTheme.colors.coral,
                        spotColor = LedgerTheme.colors.coral
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(LedgerTheme.colors.coralBrush)
                    .pressScaleClickable(pressedScale = 0.97f, rippleColor = Color.White.copy(alpha = 0.25f), onClick = onAddTeacher)
                    .padding(horizontal = 20.dp)
                    .testTag("dashboard_add_teacher"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Plus,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.addTutor,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = displayFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.5.sp
                        ),
                        color = Color.White
                    )
                }
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(22.dp)
                )
            }
        }

        // === 6. MONTHLY PROGRESS CARD (Tight & crisp) ===
        item {
            val pct = (dashboard.monthlyProgressFraction * 100).toInt().coerceIn(0, 100)
            val animatedProgress by animateFloatAsState(
                targetValue = dashboard.monthlyProgressFraction,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                label = "monthly_progress_bar"
            )
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                shadowElevation = cardShadow,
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
                            text = strings.monthlyProgress,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MonoNumber(
                            text = "${pct.toString().localizedDigits(lang)}%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pct > 0) LedgerTheme.colors.coralText else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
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
                                imageVector = AppIcons.Target,
                                contentDescription = null,
                                tint = LedgerTheme.colors.coralText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = currencyAnnotated(
                                    "${formatLocalizedMoney(dashboard.paidThisMonth, currency, lang)} / ${formatLocalizedMoney(dashboard.monthlyTarget, currency, lang)}",
                                    FontWeight.Bold
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = displayFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = currencyAnnotated(
                                "${strings.remainingPrefix} ${formatLocalizedMoney(dashboard.monthlyRemaining, currency, lang)}",
                                FontWeight.SemiBold
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }
            }
        }

        // === 7. GOLDEN TROPHY STATUS BANNER ===
        item {
            val bannerTitle = when {
                uiState.teachers.isEmpty() -> strings.bannerStartTitle
                dashboard.dueTeachers.isNotEmpty() -> "${dashboard.dueTeachers.size.toString().localizedDigits(lang)} ${strings.bannerDueTitleSuffix}"
                dashboard.monthlyProgressFraction >= 0.7f -> strings.bannerTrackTitle
                else -> strings.bannerKeepGoingTitle
            }
            val bannerSub = when {
                uiState.teachers.isEmpty() -> strings.bannerStartSub
                dashboard.dueTeachers.isNotEmpty() -> strings.bannerDueSub
                dashboard.monthlyProgressFraction >= 0.7f -> strings.bannerTrackSub
                else -> strings.bannerKeepGoingSub
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isDark) {
                                listOf(Color(0xFF1F1A10), Color(0xFF15223E), Color(0xFF0E2554))
                            } else {
                                listOf(Color(0xFFFFF4D6), Color(0xFFFFEAB5), Color(0xFFFFE096))
                            }
                        )
                    )
                    .border(
                        1.dp,
                        LedgerTheme.colors.goldAccent.copy(alpha = if (isDark) 0.44f else 0.65f),
                        RoundedCornerShape(22.dp)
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
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0B0F19))
                            .border(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_trophy_gold_1798687732924,
                            contentDescription = null,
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
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.5.sp
                            ),
                            color = if (isDark) LedgerTheme.colors.goldAccent else Color(0xFF0F172A)
                        )
                        Text(
                            text = bannerSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                            maxLines = 2
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF243456) else Color(0xFF0F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // === 8. EMPTY STATE ===
        if (uiState.teachers.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateView(
                    title = strings.emptyTutorsTitle,
                    subtitle = strings.emptyTutorsSub,
                    actionLabel = strings.addFirstTutor,
                    onAction = onAddTeacher
                )
            }
            return@LazyColumn
        }

        // === 9. ACTIVE ROSTER ===
        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                SectionHeader(
                    title = strings.activeRoster,
                    actionLabel = strings.seeAll,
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
                    title = strings.upcomingClasses,
                    subtitle = strings.upcomingClassesSub
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    shadowElevation = cardShadow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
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
                                TeacherAvatar(teacher = item.teacher, size = 44.dp)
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
                                            AppIcons.Clock,
                                            contentDescription = null,
                                            tint = LedgerTheme.colors.mutedText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${if (item.isToday) strings.today else strings.tomorrow} · ${item.teacher.preferredTime.ifBlank { item.teacher.scheduleSummary }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LedgerTheme.colors.mutedText
                                        )
                                    }
                                }
                                if (item.isToday) {
                                    IconButton(onClick = { onQuickToggleToday(item.teacher) }) {
                                        Icon(
                                            imageVector = if (item.isMarkedAlready) AppIcons.CheckCircle else AppIcons.CircleOutline,
                                            contentDescription = strings.quickMarkPresent,
                                            tint = if (item.isMarkedAlready) LedgerTheme.colors.success else LedgerTheme.colors.mutedText,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else {
                                    StatusPill(
                                        text = strings.tomorrow,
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
                    title = strings.paymentDue,
                    subtitle = strings.paymentDueSub
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dashboard.dueTeachers.take(3).forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.coral.copy(alpha = 0.50f)),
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
                                    icon = AppIcons.Banknote,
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
                                        text = currencyAnnotated(
                                            "${strings.duePrefix} ${formatLocalizedMoney(s.remainingPayableBalance, currency, lang)}",
                                            FontWeight.Bold
                                        ),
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
                                    Text(strings.payNow, style = MaterialTheme.typography.labelLarge)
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
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = cardBorder,
                shadowElevation = cardShadow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = strings.teachingActivity,
                        subtitle = strings.last6Months
                    )
                    Spacer(Modifier.height(12.dp))
                    MonthlyActivityBarChart(points = dashboard.monthlyActivity)
                }
            }
        }

        if (dashboard.allActiveSummaries.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = cardBorder,
                    shadowElevation = cardShadow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionHeader(
                            title = strings.earnedVsPaid,
                            subtitle = strings.completedVsAccruing
                        )
                        Spacer(Modifier.height(12.dp))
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
    val strings = LocalStrings.current
    val lang = strings.language
    val isBn = lang == AppLanguage.BANGLA
    val displayFont = if (isBn) NotoSansBengaliFontFamily else JakartaFontFamily
    val bodyFont = if (isBn) NotoSansBengaliFontFamily else ManropeFontFamily
    val moneyText = formatLocalizedMoney(paidThisMonth, currency, lang)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0xFF0A2050),
                spotColor = Color(0xFF0A2050)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(LedgerTheme.colors.heroNavyBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF4F82D6).copy(alpha = 0.72f),
                        Color(0xFF1F3C7A).copy(alpha = 0.35f),
                        LedgerTheme.colors.goldAccent.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.totalPaid,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = Color(0xFFDDE7FA)
                )
                Text(
                    text = currencyAnnotated(moneyText, FontWeight.ExtraBold),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 40.sp,
                        lineHeight = 46.sp,
                        letterSpacing = if (isBn) 0.sp else (-1.2).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF20B486).copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.55f))
                    ) {
                        val badgeTxt = if (monthlyTarget > 0) {
                            "↑ ${progressPercent.toString().localizedDigits(lang)}%"
                        } else {
                            "${"0".localizedDigits(lang)}% ${strings.goalSuffix}"
                        }
                        Text(
                            text = badgeTxt,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = Color(0xFFC5D4EE),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            val bars = if (monthlyActivity.any { it.completedDays > 0.0 }) {
                val maxVal = monthlyActivity.maxOf { it.completedDays }.coerceAtLeast(1.0)
                monthlyActivity.takeLast(5).map { (it.completedDays / maxVal).toFloat().coerceIn(0.20f, 1f) }
            } else {
                listOf(0.22f, 0.36f, 0.52f, 0.70f, 0.90f)
            }
            val barAlphaScale = if (monthlyActivity.any { it.completedDays > 0.0 }) 1f else 0.55f

            Canvas(
                modifier = Modifier
                    .width(96.dp)
                    .height(72.dp)
            ) {
                val count = bars.size
                val gap = 6.dp.toPx()
                val barW = (size.width - gap * (count - 1)) / count
                val maxH = size.height * 0.72f
                val baseY = size.height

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
                    color = Color(0xFF60A5FA).copy(alpha = 0.90f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val tipX = (count - 1) * (barW + gap) + barW * 0.5f
                val tipY = baseY - maxH * bars.last() - 10.dp.toPx()
                drawLine(
                    color = Color(0xFF93C5FD),
                    start = Offset(tipX - 6.dp.toPx(), tipY + 1.dp.toPx()),
                    end = Offset(tipX, tipY),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF93C5FD),
                    start = Offset(tipX - 1.dp.toPx(), tipY + 6.dp.toPx()),
                    end = Offset(tipX, tipY),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                bars.forEachIndexed { idx, frac ->
                    val bh = (maxH * frac).coerceAtLeast(8.dp.toPx())
                    val left = idx * (barW + gap)
                    val top = baseY - bh
                    val barColorTop = Color(0xFFF5B942).copy(alpha = barAlphaScale)
                    val barColorBottom = Color(0xFFFF6848).copy(alpha = barAlphaScale * 0.90f)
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

/**
 * Compact, high-density KPI tile — eliminates excessive vertical empty space
 * while showcasing 29sp ExtraBold numbers and 13.5sp high-contrast labels.
 */
@Composable
private fun StatTileCompact(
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
    val lang = LocalStrings.current.language
    val displayFont = if (lang == AppLanguage.BANGLA) NotoSansBengaliFontFamily else JakartaFontFamily
    val bodyFont = if (lang == AppLanguage.BANGLA) NotoSansBengaliFontFamily else ManropeFontFamily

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
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    ),
                    color = LedgerTheme.colors.success,
                    maxLines = 1
                )
            }
            MonoNumber(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = LedgerTheme.colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val lang = LocalStrings.current.language
    val displayFont = if (lang == AppLanguage.BANGLA) NotoSansBengaliFontFamily else JakartaFontFamily
    val bodyFont = if (lang == AppLanguage.BANGLA) NotoSansBengaliFontFamily else ManropeFontFamily

    Surface(
        modifier = modifier
            .shadow(shadow, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.06f))
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            MonoNumber(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = LedgerTheme.colors.mutedText,
                maxLines = 2,
                lineHeight = 15.sp
            )
            Text(
                text = trendText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                ),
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
    val strings = LocalStrings.current
    val lang = strings.language
    val teacher = summary.teacher
    val pct = (summary.currentCycleProgress * 100).toInt().coerceIn(0, 100)
    val primaryVal = if (summary.hasPayableDue) summary.remainingPayableBalance else teacher.salaryPerCycle
    val subtitleRight = if (summary.hasPayableDue) strings.payableDue else "${pct.toString().localizedDigits(lang)}% ${strings.ofCycleSuffix}"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = border,
        shadowElevation = shadowElevation,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_tutor_card_${teacher.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherAvatar(teacher = teacher, size = 46.dp)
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
                        text = formatLocalizedMoney(primaryVal, currency, lang),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitleRight,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardMiniMetric(
                        label = strings.daysLabel,
                        value = "${formatLocalizedDays(summary.carryForwardDays, lang)}/${summary.requiredDaysPerCycle.toString().localizedDigits(lang)}"
                    )
                    CardMiniMetric(
                        label = strings.cyclesLabel,
                        value = summary.completedCycles.toString().localizedDigits(lang)
                    )
                    CardMiniMetric(
                        label = strings.paidLabel,
                        value = formatLocalizedMoney(summary.totalDirectPaid, currency, lang)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onMarkDay),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LedgerTheme.colors.sandSurface)
                            .border(1.dp, LedgerTheme.colors.cardBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Edit,
                            contentDescription = strings.markAttendance,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
