package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile gradient squircle icon container with subtle specular rim — elevates KPIs, settings, and reminders.
 */
@Composable
fun PremiumIconBadge(
    icon: ImageVector,
    tint: Color,
    containerStart: Color,
    containerEnd: Color = containerStart,
    size: Dp = 42.dp,
    cornerRadius: Dp = 14.dp,
    iconSize: Dp = 21.dp,
    modifier: Modifier = Modifier
) {
    val rimColor = if (LedgerTheme.colors.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        tint.copy(alpha = 0.30f)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(containerStart, containerEnd)))
            .border(1.dp, rimColor, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Signature 10-segment semi-circular arch gauge with coral-to-tangerine gradient active fill and subtle ambient ring.
 */
@Composable
fun SegmentedArcGauge(
    progress: Float,
    dateLabel: String,
    primaryValue: String,
    goalSubtitle: String,
    modifier: Modifier = Modifier,
    segmentCount: Int = 10
) {
    val coralStart = LedgerTheme.colors.coral
    val coralEnd = LedgerTheme.colors.coralEnd
    val inactiveColor = LedgerTheme.colors.sandTrack
    val rimHighlight = if (LedgerTheme.colors.isDark) Color.White else Color(0xFF334155)
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "arc_gauge_progress"
    )
    val filledSegments = (animatedProgress * segmentCount).roundToInt().coerceIn(0, segmentCount)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .padding(horizontal = 4.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.88f
            val outerR = minOf(w * 0.465f, h * 0.80f)
            val thickness = outerR * 0.255f
            val innerR = outerR - thickness

            // Subtle ambient dot arc inside the gauge for precision watchmaker polish
            val dotR = innerR - 14.dp.toPx()
            for (d in 0..18) {
                val a = (176f + d * (188f / 18f)) * (PI / 180.0)
                drawCircle(
                    color = rimHighlight.copy(alpha = if (d % 3 == 0) 0.22f else 0.10f),
                    radius = if (d % 3 == 0) 2.2.dp.toPx() else 1.3.dp.toPx(),
                    center = Offset(cx + (dotR * cos(a)).toFloat(), cy + (dotR * sin(a)).toFloat())
                )
            }

            val startDeg = 172f
            val totalSweep = 196f
            val gapDeg = 3.2f
            val segSweep = (totalSweep - gapDeg * (segmentCount - 1)) / segmentCount

            val activeBrush = Brush.linearGradient(
                colors = listOf(coralStart, coralEnd),
                start = Offset(cx - outerR, cy),
                end = Offset(cx + outerR, cy - outerR * 0.7f)
            )

            for (i in 0 until segmentCount) {
                val segStart = startDeg + i * (segSweep + gapDeg)
                val segEnd = segStart + segSweep

                val path = buildRoundedArcSegment(
                    cx = cx,
                    cy = cy,
                    innerR = innerR,
                    outerR = outerR,
                    startDeg = segStart,
                    endDeg = segEnd,
                    cornerFrac = 0.24f
                )
                if (i < filledSegments) {
                    drawPath(path = path, brush = activeBrush, style = Fill)
                } else {
                    drawPath(path = path, color = inactiveColor, style = Fill)
                }
            }
        }

        Column(
            modifier = Modifier.padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(LedgerTheme.colors.coralContainer)
                    .border(1.dp, LedgerTheme.colors.coralText.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = LedgerTheme.colors.coralText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = LedgerTheme.colors.mutedText,
                textAlign = TextAlign.Center
            )
            Text(
                text = primaryValue,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 33.sp,
                letterSpacing = (-1.0).sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = goalSubtitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = LedgerTheme.colors.coralText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

private fun buildRoundedArcSegment(
    cx: Float,
    cy: Float,
    innerR: Float,
    outerR: Float,
    startDeg: Float,
    endDeg: Float,
    cornerFrac: Float
): Path {
    val radStart = startDeg * (PI / 180.0)
    val radEnd = endDeg * (PI / 180.0)
    val sweepRad = (endDeg - startDeg) * (PI / 180.0)
    val c = sweepRad * cornerFrac.coerceIn(0.05f, 0.35f)
    val rPad = (outerR - innerR) * cornerFrac.coerceIn(0.08f, 0.35f)

    fun pt(r: Float, rad: Double): Offset =
        Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())

    val steps = 8
    val path = Path()
    val innerA = pt(innerR, radStart + c)
    path.moveTo(innerA.x, innerA.y)

    for (s in 1..steps) {
        val t = s.toFloat() / steps
        val a = (radStart + c) + ((radEnd - c) - (radStart + c)) * t
        val p = pt(innerR, a)
        path.lineTo(p.x, p.y)
    }

    val endCornerInner = pt(innerR, radEnd)
    val endSideStart = pt(innerR + rPad, radEnd)
    path.quadraticTo(endCornerInner.x, endCornerInner.y, endSideStart.x, endSideStart.y)

    val endSideEnd = pt(outerR - rPad, radEnd)
    path.lineTo(endSideEnd.x, endSideEnd.y)

    val endCornerOuter = pt(outerR, radEnd)
    val outerStart = pt(outerR, radEnd - c)
    path.quadraticTo(endCornerOuter.x, endCornerOuter.y, outerStart.x, outerStart.y)

    for (s in 1..steps) {
        val t = s.toFloat() / steps
        val a = (radEnd - c) + ((radStart + c) - (radEnd - c)) * t
        val p = pt(outerR, a)
        path.lineTo(p.x, p.y)
    }

    val startCornerOuter = pt(outerR, radStart)
    val startSideEnd = pt(outerR - rPad, radStart)
    path.quadraticTo(startCornerOuter.x, startCornerOuter.y, startSideEnd.x, startSideEnd.y)

    val startSideStart = pt(innerR + rPad, radStart)
    path.lineTo(startSideStart.x, startSideStart.y)

    val startCornerInner = pt(innerR, radStart)
    path.quadraticTo(startCornerInner.x, startCornerInner.y, innerA.x, innerA.y)
    path.close()
    return path
}

/**
 * Gradient 5-pill vertical bar progress meter.
 */
@Composable
fun PillSegmentMeter(
    progress: Float,
    modifier: Modifier = Modifier,
    totalBars: Int = 5,
    barWidth: Dp = 7.dp,
    barHeight: Dp = 22.dp,
    activeBrush: Brush = LedgerTheme.colors.coralBrush,
    inactiveColor: Color = LedgerTheme.colors.sandTrack
) {
    val filled = (progress.coerceIn(0f, 1f) * totalBars).roundToInt().coerceIn(0, totalBars)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalBars) { idx ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (idx < filled) activeBrush
                        else Brush.linearGradient(listOf(inactiveColor, inactiveColor))
                    )
            )
        }
    }
}

/**
 * Crisp hairline-bordered squircle header button (48dp touch target) looking razor-sharp in both themes.
 */
@Composable
fun SquircleTopButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadgeDot: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squircle_btn_scale"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (LedgerTheme.colors.isDark) 0.dp else 3.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, LedgerTheme.colors.cardBorder, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(LedgerTheme.colors.coralBrush)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

data class DockNavItem(
    val route: String,
    val label: String,
    val iconVector: ImageVector? = null,
    @param:DrawableRes val iconRes: Int = 0,
    val isCenterPrimary: Boolean = false
)

/**
 * Flagship curved dark obsidian bottom dock with specular top rim highlight, custom duotone vector icons,
 * and luminous coral-tangerine gradient center squircle action button.
 */
@Composable
fun ReferenceBottomDock(
    items: List<DockNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LedgerTheme.colors.isDark
    val dockBg = LedgerTheme.colors.dockBg
    val coral = LedgerTheme.colors.coral
    val coralText = LedgerTheme.colors.coralText
    val coralBrush = LedgerTheme.colors.coralBrush
    val iconInactive = LedgerTheme.colors.dockIcon
    val selectedPillBg = if (isDark) coral.copy(alpha = 0.16f) else LedgerTheme.colors.coralContainer
    val rippleTint = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = dockBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(1.dp, LedgerTheme.colors.dockRim),
        shadowElevation = if (isDark) 18.dp else 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(78.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.90f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_${item.route}"
                )

                if (item.isCenterPrimary) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .shadow(
                                elevation = if (selected) 14.dp else 8.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = coral,
                                spotColor = coral
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(coralBrush)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                                onClick = { onSelect(item.route) }
                            )
                            .semantics { contentDescription = item.label }
                            .testTag("nav_${item.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.iconVector != null) {
                            Icon(
                                imageVector = item.iconVector,
                                contentDescription = item.label,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = item.label,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                } else {
                    val tint by animateColorAsState(
                        targetValue = if (selected) coralText else iconInactive,
                        animationSpec = tween(220),
                        label = "dock_tint_${item.route}"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) selectedPillBg else Color.Transparent)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = rippleTint),
                                onClick = { onSelect(item.route) }
                            )
                            .padding(vertical = 8.dp)
                            .semantics { contentDescription = item.label }
                            .testTag("nav_${item.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (item.iconVector != null) {
                            Icon(
                                imageVector = item.iconVector,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
