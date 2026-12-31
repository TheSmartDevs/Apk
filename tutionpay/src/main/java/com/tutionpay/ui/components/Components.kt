package com.tutionpay.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme
import java.io.File
import kotlin.math.abs

private val AvatarPalette = listOf(
    Color(0xFF0A4A28) to Color(0xFFFFF4C7),
    Color(0xFF1668C4) to Color.White,
    Color(0xFFB96F00) to Color.White,
    Color(0xFF6D28D9) to Color.White,
    Color(0xFF0F766E) to Color.White,
    Color(0xFFBE185D) to Color.White,
    Color(0xFF1D4ED8) to Color.White,
    Color(0xFF15803D) to Color.White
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
            .background(bg)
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
        PaymentStatus.PAID, PaymentStatus.ADVANCE_PAID -> c.paid to Color.White
        PaymentStatus.PARTIAL -> c.partial to Color.White
        PaymentStatus.UNPAID, PaymentStatus.OVERDUE -> c.due to Color.White
        PaymentStatus.UPCOMING -> c.upcoming to Color.White
        PaymentStatus.INACTIVE -> c.inactive to Color.White
        PaymentStatus.WAIVED -> MaterialTheme.colorScheme.secondary to Color.White
    }
    val textColor = if (c.isDark && (status == PaymentStatus.PAID || status == PaymentStatus.ADVANCE_PAID || status == PaymentStatus.PARTIAL)) {
        Color(0xFF0A140F)
    } else fg

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.label(bengali),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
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
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Card(
        modifier = modifier.let { m -> if (onClick != null) m.clickable(onClick = onClick) else m },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (TutionTheme.colors.isDark) 0.dp else 1.5.dp)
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TutionTheme.colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("month_prev_button")
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = LedgerDate.monthYearFromKey(yearMonthKey, bengali),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("month_next_button")
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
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
    val primary = MaterialTheme.colorScheme.primary
    val gold = TutionTheme.colors.gold
    val track = MaterialTheme.colorScheme.surfaceVariant
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = (trend.maxOfOrNull { maxOf(it.expectedTotal, it.collectedTotal) } ?: 0L).coerceAtLeast(1L)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 4.dp)
        ) {
            val count = trend.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceAtMost(24f)
            val bottomY = size.height - 6f
            val chartH = size.height - 16f

            trend.forEachIndexed { idx, item ->
                val centerX = slotW * idx + slotW / 2f
                val expH = (item.expectedTotal.toFloat() / maxVal) * chartH
                val colH = (item.collectedTotal.toFloat() / maxVal) * chartH

                // Background rail
                drawRoundRect(
                    color = track,
                    topLeft = Offset(centerX - barW - 3f, bottomY - chartH),
                    size = Size(barW * 2 + 6f, chartH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Expected bar
                if (expH > 2f) {
                    drawRoundRect(
                        color = gold.copy(alpha = 0.85f),
                        topLeft = Offset(centerX - barW - 1.5f, bottomY - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
                // Collected bar
                if (colH > 2f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(centerX + 1.5f, bottomY - colH),
                        size = Size(barW, colH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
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
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Triple(c.due, summary.unpaidCount + summary.overdueCount, if (bengali) "বকেয়া" else "Due/Overdue"),
        Triple(c.upcoming, summary.upcomingCount, if (bengali) "আসন্ন" else "Upcoming"),
        Triple(c.inactive, summary.inactiveCount, if (bengali) "নিষ্ক্রিয়" else "Inactive")
    )
    val total = segments.sumOf { it.second }.coerceAtLeast(1)
    val emptyTrack = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 20f, cap = StrokeCap.Butt)
                val hasData = segments.any { it.second > 0 }
                if (!hasData) {
                    drawArc(emptyTrack, 0f, 360f, false, style = stroke)
                } else {
                    var start = -90f
                    segments.forEach { (color, count, _) ->
                        if (count > 0) {
                            val sweep = (count.toFloat() / total) * 360f
                            drawArc(color, start, sweep, false, style = stroke)
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (bengali) LedgerDate.toBengaliDigits("${summary.collectionPercent}%") else "${summary.collectionPercent}%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (bengali) "আদায়" else "Rate",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.subtleText
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEach { (color, count, label) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = color, label = label)
                    Text(
                        text = if (bengali) LedgerDate.toBengaliDigits(count.toString()) else count.toString(),
                        style = MaterialTheme.typography.labelLarge,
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
    if (slices.isEmpty()) {
        Text(emptyText, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText)
        return
    }
    val maxCount = slices.maxOf { it.count }.coerceAtLeast(1)
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        TutionTheme.colors.upcoming,
        TutionTheme.colors.partial,
        TutionTheme.colors.paid,
        MaterialTheme.colorScheme.secondary
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slices.take(6).forEachIndexed { idx, slice ->
            val barColor = colors[idx % colors.size]
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(slice.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (bengali) LedgerDate.toBengaliDigits("${slice.count}") else "${slice.count}",
                        style = MaterialTheme.typography.labelLarge,
                        color = barColor
                    )
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(slice.count.toFloat() / maxCount)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText)
    }
}

@Composable
fun PdfLanguageDialog(
    initialLanguage: AppLanguage,
    reportTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (AppLanguage) -> Unit
) {
    val s = LocalTutionStrings.current
    var selected by remember(initialLanguage) { mutableStateOf(initialLanguage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(s.selectPdfLanguageTitle, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = reportTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = s.selectPdfLanguageSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TutionTheme.colors.subtleText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LanguageChoiceChip(
                        label = s.english,
                        selected = selected == AppLanguage.ENGLISH,
                        onClick = { selected = AppLanguage.ENGLISH },
                        modifier = Modifier.weight(1f).testTag("pdf_lang_en")
                    )
                    LanguageChoiceChip(
                        label = s.bengali,
                        selected = selected == AppLanguage.BENGALI,
                        onClick = { selected = AppLanguage.BENGALI },
                        modifier = Modifier.weight(1f).testTag("pdf_lang_bn")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                modifier = Modifier.testTag("pdf_lang_confirm"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(s.generatePdf)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

@Composable
private fun LanguageChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else TutionTheme.colors.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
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
    Surface(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TutionTheme.colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
