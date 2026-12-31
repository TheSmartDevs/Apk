package com.tutionpay.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tutionpay.R
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.DistributionSlice
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.MonthlyCollectionSummary
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.ui.theme.TutionMotion
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable
import com.tutionpay.ui.theme.rememberReducedMotion
import java.io.File
import kotlin.math.abs

private val AvatarPalette = listOf(
    Color(0xFF0A4A28) to Color(0xFFFFF4C7),
    Color(0xFF155CC2) to Color.White,
    Color(0xFFB06800) to Color.White,
    Color(0xFF6D4AFF) to Color.White,
    Color(0xFF0D7C72) to Color.White,
    Color(0xFFBE185D) to Color.White,
    Color(0xFF1D4ED8) to Color.White,
    Color(0xFF0F7A3E) to Color.White
)

fun initialsFor(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "TP"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@Composable
fun PersonAvatar(
    name: String,
    photoPath: String,
    size: Dp = 48.dp,
    borderColor: Color = TutionTheme.colors.gold,
    borderWidth: Dp = 2.dp,
    seed: String = name
) {
    val hasPhoto = remember(photoPath) { photoPath.isNotBlank() && File(photoPath).exists() }
    val (bg, fg) = remember(seed) { AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size] }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.85f))))
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initialsFor(name),
                style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
                color = fg,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun BrandLogoImage(size: Dp = 42.dp) {
    Image(
        painter = painterResource(R.drawable.img_tution_pay_logo),
        contentDescription = "Tution Pay logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, TutionTheme.colors.gold.copy(alpha = 0.72f), CircleShape)
    )
}

@Composable
fun StatusBadge(
    status: PaymentStatus,
    bengali: Boolean,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val (bg, fg) = when (status) {
        PaymentStatus.PAID, PaymentStatus.ADVANCE_PAID -> c.paidSoft to c.paid
        PaymentStatus.PARTIAL -> c.partialSoft to c.partial
        PaymentStatus.UNPAID, PaymentStatus.OVERDUE -> c.dueSoft to c.due
        PaymentStatus.UPCOMING -> c.upcomingSoft to c.upcoming
        PaymentStatus.INACTIVE -> c.inactiveSoft to c.inactive
        PaymentStatus.WAIVED -> c.goldContainer to c.goldText
    }

    Surface(
        modifier = modifier,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = if (c.isDark) 0.36f else 0.28f)),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.label(bengali),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = TutionTheme.colors.cardBorder,
    cornerRadius: Dp = 22.dp,
    content: @Composable () -> Unit
) {
    val c = TutionTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .pressScaleClickable(pressedScale = 0.98f, onClick = onClick)
    } else modifier

    Card(
        modifier = baseModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (c.isDark) 0.dp else 2.dp)
    ) {
        content()
    }
}

@Composable
fun MonthSelectorBar(
    yearMonthKey: Int,
    bengali: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val reduced = rememberReducedMotion()
    var lastKey by remember { mutableIntStateOf(yearMonthKey) }
    val forward = yearMonthKey >= lastKey

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (c.isDark) 0.dp else 2.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, c.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { lastKey = yearMonthKey; onPrevious() },
                modifier = Modifier.testTag("month_prev_button")
            ) {
                Icon(TutionIcons.ChevronLeft, contentDescription = "Previous month", tint = MaterialTheme.colorScheme.onSurface)
            }
            AnimatedContent(
                targetState = yearMonthKey,
                transitionSpec = { TutionMotion.monthTransition(forward = forward, reducedMotion = reduced) },
                label = "month_label_anim"
            ) { ym ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        TutionIcons.Calendar,
                        contentDescription = null,
                        tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = LedgerDate.monthYearFromKey(ym, bengali),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(
                onClick = { lastKey = yearMonthKey; onNext() },
                modifier = Modifier.testTag("month_next_button")
            ) {
                Icon(TutionIcons.ChevronRight, contentDescription = "Next month", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun CollectionTrendBarChart(
    trend: List<MonthlyCollectionSummary>,
    bengali: Boolean,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val primary = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    val gold = c.gold
    val track = c.sandTrack
    val textColor = c.mutedText
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "trend_chart_anim"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = (trend.maxOfOrNull { maxOf(it.expectedTotal, it.collectedTotal) } ?: 0L).coerceAtLeast(1L)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .padding(horizontal = 4.dp)
        ) {
            val count = trend.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.27f).coerceAtMost(28f)
            val bottomY = size.height - 6f
            val chartH = size.height - 16f

            trend.forEachIndexed { idx, item ->
                val centerX = slotW * idx + slotW / 2f
                val expH = (item.expectedTotal.toFloat() / maxVal) * chartH * animProgress
                val colH = (item.collectedTotal.toFloat() / maxVal) * chartH * animProgress

                drawRoundRect(
                    color = track.copy(alpha = 0.65f),
                    topLeft = Offset(centerX - barW - 4f, bottomY - chartH),
                    size = Size(barW * 2 + 8f, chartH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                if (expH > 2f) {
                    drawRoundRect(
                        color = gold.copy(alpha = 0.88f),
                        topLeft = Offset(centerX - barW - 2f, bottomY - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                if (colH > 2f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(centerX + 2f, bottomY - colH),
                        size = Size(barW, colH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            trend.forEach { item ->
                Text(
                    text = LedgerDate.shortMonthYearFromKey(item.yearMonthKey, bengali).substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = gold, label = if (bengali) "প্রত্যাশিত" else "Expected")
            LegendDot(color = primary, label = if (bengali) "আদায়" else "Collected")
        }
    }
}

@Composable
fun PaymentStatusDonutChart(
    summary: MonthlyCollectionSummary,
    bengali: Boolean,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val segments = listOf(
        Triple(c.paid, summary.paidCount, if (bengali) "পরিশোধিত" else "Paid"),
        Triple(c.partial, summary.partialCount, if (bengali) "আংশিক" else "Partial"),
        Triple(c.due, summary.unpaidCount + summary.overdueCount, if (bengali) "বকেয়া" else "Due / Overdue"),
        Triple(c.upcoming, summary.upcomingCount, if (bengali) "আসন্ন" else "Upcoming"),
        Triple(c.inactive, summary.inactiveCount, if (bengali) "নিষ্ক্রিয়" else "Inactive")
    )
    val total = segments.sumOf { it.second }.coerceAtLeast(1)
    val emptyTrack = c.sandTrack
    val sweepAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "donut_anim"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(modifier = Modifier.size(118.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                val hasData = segments.any { it.second > 0 }
                if (!hasData) {
                    drawArc(emptyTrack, 0f, 360f, false, style = stroke)
                } else {
                    var start = -90f
                    segments.forEach { (color, count, _) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / total) * 360f * sweepAnim
                            drawArc(color, start, sweep, false, style = stroke)
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (bengali) LedgerDate.toBengaliDigits("${summary.collectionPercent}%") else "${summary.collectionPercent}%",
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (bengali) "আদায়" else "Rate",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.mutedText
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.forEach { (color, count, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = color, label = label)
                    Text(
                        text = if (bengali) LedgerDate.toBengaliDigits(count.toString()) else count.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun HorizontalDistributionList(
    slices: List<DistributionSlice>,
    bengali: Boolean,
    emptyText: String
) {
    val c = TutionTheme.colors
    if (slices.isEmpty()) {
        Text(emptyText, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
        return
    }
    val maxCount = slices.maxOf { it.count }.coerceAtLeast(1)
    val palette = listOf(
        if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
        c.upcoming,
        c.partial,
        c.violet,
        c.teal
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        slices.take(6).forEachIndexed { idx, slice ->
            val barColor = palette[idx % palette.size]
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        slice.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (bengali) LedgerDate.toBengaliDigits("${slice.count}") else "${slice.count}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = barColor
                    )
                }
                AnimatedLinearBar(
                    progress = slice.count.toFloat() / maxCount,
                    height = 8.dp,
                    brush = Brush.linearGradient(listOf(barColor, barColor.copy(alpha = 0.72f)))
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.mutedText)
    }
}

/**
 * Delegates to the flagship StyledPdfLanguageDialog (preserves exact existing signature & test tags).
 */
@Composable
fun PdfLanguageDialog(
    initialLanguage: AppLanguage,
    reportTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (AppLanguage) -> Unit
) {
    StyledPdfLanguageDialog(
        initialLanguage = initialLanguage,
        reportTitle = reportTitle,
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = TutionTheme.colors
    SoftCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PremiumIconBadge(
                icon = icon,
                tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                containerStart = c.emeraldContainer,
                containerEnd = c.emeraldContainer.copy(alpha = 0.65f),
                size = 64.dp,
                cornerRadius = 20.dp,
                iconSize = 30.dp
            )
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                GradientPrimaryButton(
                    text = actionLabel,
                    leadingIcon = TutionIcons.Plus,
                    onClick = onAction,
                    height = 48.dp,
                    cornerRadius = 16.dp
                )
            }
        }
    }
}

@Composable
fun RichTintedCard(
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    tintAlpha: Float = if (TutionTheme.colors.isDark) 0.14f else 0.08f,
    content: @Composable () -> Unit
) {
    val c = TutionTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val base = MaterialTheme.colorScheme.surface
    val bgBrush = Brush.verticalGradient(
        listOf(
            if (c.isDark) accent.copy(alpha = tintAlpha) else accent.copy(alpha = tintAlpha * 0.9f),
            base
        )
    )
    val border = accent.copy(alpha = if (c.isDark) 0.34f else 0.28f)
    Box(
        modifier = modifier
            .shadow(
                elevation = if (c.isDark) 0.dp else 3.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.14f),
                spotColor = accent.copy(alpha = 0.14f)
            )
            .clip(shape)
            .background(base)
            .background(bgBrush)
            .border(1.dp, border, shape)
            .then(
                if (onClick != null) Modifier.pressScaleClickable(pressedScale = 0.975f, onClick = onClick)
                else Modifier
            )
    ) {
        content()
    }
}

@Composable
fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val base = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .height(94.dp)
            .shadow(
                elevation = if (c.isDark) 0.dp else 3.dp,
                shape = shape,
                ambientColor = tint.copy(alpha = 0.12f),
                spotColor = tint.copy(alpha = 0.12f)
            )
            .clip(shape)
            .background(base)
            .background(
                Brush.verticalGradient(
                    listOf(
                        tint.copy(alpha = if (c.isDark) 0.16f else 0.10f),
                        tint.copy(alpha = if (c.isDark) 0.05f else 0.02f)
                    )
                )
            )
            .border(1.dp, tint.copy(alpha = if (c.isDark) 0.30f else 0.24f), shape)
            .pressScaleClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PremiumIconBadge(
                icon = icon,
                tint = tint,
                containerStart = tint.copy(alpha = if (c.isDark) 0.28f else 0.18f),
                containerEnd = tint.copy(alpha = if (c.isDark) 0.12f else 0.08f),
                size = 42.dp,
                cornerRadius = 14.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
