package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
 * Exact signature 10-segment coral & warm-sand semi-circular arch gauge inspired by the reference dashboard.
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
    val activeColor = LedgerTheme.colors.coral
    val inactiveColor = LedgerTheme.colors.sandTrack
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "arc_gauge_progress"
    )
    val filledSegments = (animatedProgress * segmentCount).roundToInt().coerceIn(0, segmentCount)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .padding(horizontal = 6.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            // Anchor center slightly below mid-bottom so the arch feels monumental and spacious
            val cy = h * 0.88f
            val outerR = minOf(w * 0.46f, h * 0.80f)
            val thickness = outerR * 0.255f
            val innerR = outerR - thickness

            // Sweep ~196 degrees from left-bottom (172°) over top (270°) to right-bottom (368° / 8°)
            val startDeg = 172f
            val totalSweep = 196f
            val gapDeg = 3.2f
            val segSweep = (totalSweep - gapDeg * (segmentCount - 1)) / segmentCount

            for (i in 0 until segmentCount) {
                val segStart = startDeg + i * (segSweep + gapDeg)
                val segEnd = segStart + segSweep
                val segColor = if (i < filledSegments) activeColor else inactiveColor

                val path = buildRoundedArcSegment(
                    cx = cx,
                    cy = cy,
                    innerR = innerR,
                    outerR = outerR,
                    startDeg = segStart,
                    endDeg = segEnd,
                    cornerFrac = 0.22f
                )
                drawPath(path = path, color = segColor, style = Fill)
            }
        }

        // Centered metric stack nestled comfortably inside the arch
        Column(
            modifier = Modifier.padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = activeColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = primaryValue,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 31.sp,
                letterSpacing = (-0.8).sp,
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

    // Start along inner edge after corner bevel
    val innerA = pt(innerR, radStart + c)
    path.moveTo(innerA.x, innerA.y)

    // Inner arc toward end
    for (s in 1..steps) {
        val t = s.toFloat() / steps
        val a = (radStart + c) + ((radEnd - c) - (radStart + c)) * t
        val p = pt(innerR, a)
        path.lineTo(p.x, p.y)
    }

    // Bottom-right corner curve up to radial side
    val endCornerInner = pt(innerR, radEnd)
    val endSideStart = pt(innerR + rPad, radEnd)
    path.quadraticTo(endCornerInner.x, endCornerInner.y, endSideStart.x, endSideStart.y)

    // Outer-right radial side
    val endSideEnd = pt(outerR - rPad, radEnd)
    path.lineTo(endSideEnd.x, endSideEnd.y)

    // Top-right corner curve onto outer arc
    val endCornerOuter = pt(outerR, radEnd)
    val outerStart = pt(outerR, radEnd - c)
    path.quadraticTo(endCornerOuter.x, endCornerOuter.y, outerStart.x, outerStart.y)

    // Outer arc back toward start
    for (s in 1..steps) {
        val t = s.toFloat() / steps
        val a = (radEnd - c) + ((radStart + c) - (radEnd - c)) * t
        val p = pt(outerR, a)
        path.lineTo(p.x, p.y)
    }

    // Top-left corner curve down to radial side
    val startCornerOuter = pt(outerR, radStart)
    val startSideEnd = pt(outerR - rPad, radStart)
    path.quadraticTo(startCornerOuter.x, startCornerOuter.y, startSideEnd.x, startSideEnd.y)

    // Radial side back toward inner arc
    val startSideStart = pt(innerR + rPad, radStart)
    path.lineTo(startSideStart.x, startSideStart.y)

    // Bottom-left corner closing cleanly
    val startCornerInner = pt(innerR, radStart)
    path.quadraticTo(startCornerInner.x, startCornerInner.y, innerA.x, innerA.y)
    path.close()
    return path
}

/**
 * Signature 5-pill vertical bar progress meter matching "Easy |||||" from the reference card.
 */
@Composable
fun PillSegmentMeter(
    progress: Float,
    modifier: Modifier = Modifier,
    totalBars: Int = 5,
    barWidth: Dp = 7.dp,
    barHeight: Dp = 22.dp,
    activeColor: Color = LedgerTheme.colors.coral,
    inactiveColor: Color = LedgerTheme.colors.sandTrack
) {
    val filled = (progress.coerceIn(0f, 1f) * totalBars).roundToInt().coerceIn(0, totalBars)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalBars) { idx ->
            val color by animateColorAsState(
                targetValue = if (idx < filled) activeColor else inactiveColor,
                animationSpec = tween(320),
                label = "pill_bar_$idx"
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Crisp white rounded-squircle header button (48dp touch target) matching the left & right reference phones.
 */
@Composable
fun SquircleTopButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadgeDot: Boolean = false,
    testTag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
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
                elevation = if (LedgerTheme.colors.isDark) 0.dp else 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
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
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(21.dp)
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-11).dp, y = 11.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(LedgerTheme.colors.coral)
            )
        }
    }
}

data class DockNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCenterPrimary: Boolean = false
)

/**
 * Exact signature dark charcoal curved bottom navigation dock with elevated coral-peach center squircle action button.
 */
@Composable
fun ReferenceBottomDock(
    items: List<DockNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockBg = LedgerTheme.colors.dockBg
    val coral = LedgerTheme.colors.coral
    val iconInactive = LedgerTheme.colors.dockIcon.copy(alpha = 0.72f)
    val onCoral = Color(0xFF1E1F21)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = dockBg,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(74.dp)
                .padding(horizontal = 14.dp),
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
                            .size(54.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .shadow(
                                elevation = if (selected) 8.dp else 4.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = coral,
                                spotColor = coral
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(coral)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = onCoral.copy(alpha = 0.2f)),
                                onClick = { onSelect(item.route) }
                            )
                            .semantics { contentDescription = item.label }
                            .testTag("nav_${item.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = onCoral,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                } else {
                    val tint by animateColorAsState(
                        targetValue = if (selected) coral else iconInactive,
                        animationSpec = tween(220),
                        label = "dock_tint_${item.route}"
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = Color.White.copy(alpha = 0.16f)),
                                onClick = { onSelect(item.route) }
                            )
                            .semantics { contentDescription = item.label }
                            .testTag("nav_${item.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 4.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(coral)
                            )
                        }
                    }
                }
            }
        }
    }
}
