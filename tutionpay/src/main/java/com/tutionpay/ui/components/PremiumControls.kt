package com.tutionpay.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tutionpay.domain.AppLanguage
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.BengaliFontFamily
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable

/**
 * Tactile gradient squircle icon badge with specular rim highlight — elevates KPIs, actions, settings & reports.
 */
@Composable
fun PremiumIconBadge(
    icon: ImageVector,
    tint: Color,
    containerStart: Color,
    containerEnd: Color = containerStart,
    size: Dp = 42.dp,
    cornerRadius: Dp = 14.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val rimColor = if (TutionTheme.colors.isDark) Color.White.copy(alpha = 0.16f) else tint.copy(alpha = 0.28f)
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
 * Crisp 48dp hairline-bordered squircle header button with spring press scale and optional badge dot.
 */
@Composable
fun SquircleTopButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadgeDot: Boolean = false,
    badgeCount: Int = 0,
    onDarkSurface: Boolean = false,
    tint: Color = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface,
    testTag: String? = null
) {
    val c = TutionTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "squircle_btn_scale"
    )
    val bgColor = if (onDarkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    val borderColor = if (onDarkSurface) Color.White.copy(alpha = 0.26f) else c.cardBorder

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = if (onDarkSurface || c.isDark) 0.dp else 3.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(21.dp))
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .clip(CircleShape)
                    .background(c.gold)
                    .border(1.5.dp, if (onDarkSurface) c.heroStart else MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1400)
                )
            }
        } else if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(c.gold)
                    .border(1.5.dp, if (onDarkSurface) c.heroStart else MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

/**
 * Luxury gradient CTA button with specular border, ambient shadow glow, and spring press scale.
 */
@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    useGold: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    cornerRadius: Dp = 18.dp,
    testTag: String? = null
) {
    val c = TutionTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "cta_scale"
    )
    val brush = when {
        !enabled -> Brush.linearGradient(listOf(c.sandTrack, c.sandTrack))
        useGold -> c.goldBrush
        else -> c.emeraldCtaBrush
    }
    val fg = when {
        !enabled -> c.mutedText
        useGold -> Color(0xFF1A1400)
        else -> Color.White
    }
    val glow = if (useGold) c.gold else c.heroStart

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = if (enabled) (if (c.isDark) 6.dp else 8.dp) else 0.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = glow.copy(alpha = 0.35f),
                spotColor = glow.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = if (useGold) 0.45f else 0.22f) else c.cardBorder,
                shape = RoundedCornerShape(cornerRadius)
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(trailingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Refined secondary outline button matching Tutor Pay's rounded border & 48–52dp touch ergonomics.
 */
@Composable
fun TutionOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    height: Dp = 50.dp,
    borderColor: Color = TutionTheme.colors.cardBorder,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null
) {
    val c = TutionTheme.colors
    Surface(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .pressScaleClickable(pressedScale = 0.965f, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = if (c.isDark) c.sandSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Signature rounded 16dp OutlinedTextField with crisp border hierarchy & subtle filled surface.
 */
@Composable
fun TutionTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null
) {
    val c = TutionTheme.colors
    val hasError = isError || !errorText.isNullOrBlank()
    val hasText = value.isNotBlank()
    val activeAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    val containerUnfocused = when {
        !enabled -> if (c.isDark) c.sandSurface.copy(alpha = 0.28f) else c.sandSurface.copy(alpha = 0.55f)
        hasText -> MaterialTheme.colorScheme.surface
        else -> if (c.isDark) c.sandSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = label?.let {
            {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        placeholder = placeholder?.let {
            {
                Text(
                    it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = c.mutedText.copy(alpha = 0.68f)
                )
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    it,
                    contentDescription = null,
                    tint = when {
                        hasError -> c.due
                        !enabled -> c.mutedText.copy(alpha = 0.45f)
                        hasText -> activeAccent
                        else -> c.mutedText
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingIcon = trailingContent,
        supportingText = when {
            !errorText.isNullOrBlank() -> {
                { Text(errorText, color = c.due, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)) }
            }
            !supportingText.isNullOrBlank() -> {
                { Text(supportingText, color = c.mutedText, style = MaterialTheme.typography.labelSmall) }
            }
            else -> null
        },
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        isError = hasError,
        shape = RoundedCornerShape(16.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = if (enabled) MaterialTheme.colorScheme.onSurface else c.mutedText,
            fontWeight = FontWeight.SemiBold
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = activeAccent,
            unfocusedBorderColor = if (hasText) activeAccent.copy(alpha = 0.42f) else c.cardBorder,
            errorBorderColor = c.due,
            disabledBorderColor = c.cardBorder.copy(alpha = 0.45f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = containerUnfocused,
            errorContainerColor = if (c.isDark) c.due.copy(alpha = 0.08f) else c.dueSoft.copy(alpha = 0.45f),
            disabledContainerColor = containerUnfocused,
            focusedLabelColor = activeAccent,
            unfocusedLabelColor = c.mutedText,
            errorLabelColor = c.due,
            cursorColor = activeAccent
        ),
        modifier = modifier
    )
}

/**
 * Tactile pill filter chip with 48dp touch height, crisp border contrast in both light & dark modes.
 */
@Composable
fun TutionFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null
) {
    val c = TutionTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) accent else MaterialTheme.colorScheme.surface,
        animationSpec = tween(180),
        label = "chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) accent else c.cardBorder,
        animationSpec = tween(180),
        label = "chip_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) {
            if (c.isDark && (accent == c.paid || accent == c.partial || accent == c.gold || accent == MaterialTheme.colorScheme.primary)) {
                Color(0xFF071A10)
            } else Color.White
        } else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "chip_fg"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .pressScaleClickable(pressedScale = 0.94f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bg,
            border = BorderStroke(1.dp, border),
            modifier = Modifier.height(38.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Watchmaker-smooth animated linear progress bar with gradient fill & rounded caps.
 */
@Composable
fun AnimatedLinearBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = TutionTheme.colors.sandTrack,
    brush: Brush = TutionTheme.colors.goldProgressBrush
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "linear_bar_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
    ) {
        if (animated > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(RoundedCornerShape(999.dp))
                    .background(brush)
            )
        }
    }
}

/**
 * Smooth animated circular collection progress ring for hero headers & KPI panels.
 */
@Composable
fun TutionProgressRing(
    progress: Float,
    centerLabel: String,
    centerCaption: String,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 8.5.dp,
    activeColor: Color = TutionTheme.colors.gold,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    valueColor: Color = Color.White,
    captionColor: Color = Color.White.copy(alpha = 0.78f)
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "progress_ring"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animated * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = centerCaption,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = captionColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Consistent section header matching Tutor Pay editorial authority.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    TutionIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Flagship curved bottom dock matching Tutor Pay's ReferenceBottomDock craft:
 * specular dockRim, navigationBarsPadding, spring press scale, animated tint pill,
 * custom 2dp stroke icons, and luminous emerald+gold center primary squircle button.
 */
data class TutionDockItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val isCenterPrimary: Boolean = false
)

@Composable
fun TutionFloatingDock(
    items: List<TutionDockItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    val activeTint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    val selectedPillBg = if (c.isDark) c.emeraldAccent.copy(alpha = 0.16f) else c.emeraldContainer
    val rippleTint = if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = c.dockSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(1.dp, c.dockRim),
        shadowElevation = if (c.isDark) 18.dp else 12.dp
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
                val selected = item.key == selectedKey
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.90f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "dock_${item.key}"
                )

                if (item.isCenterPrimary) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .shadow(
                                elevation = if (selected) 14.dp else 8.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = if (c.isDark) c.emeraldAccent else c.heroStart,
                                spotColor = if (c.isDark) c.emeraldAccent else c.heroStart
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) c.goldBrush else c.emeraldCtaBrush)
                            .border(
                                width = 1.2.dp,
                                color = if (selected) Color.White.copy(alpha = 0.5f) else c.gold.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = Color.White.copy(alpha = 0.25f)),
                                onClick = { onSelect(item.key) }
                            )
                            .semantics { contentDescription = item.label }
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) Color(0xFF1A1400) else c.gold,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                } else {
                    val tint by animateColorAsState(
                        targetValue = if (selected) activeTint else c.dockIcon,
                        animationSpec = tween(220),
                        label = "dock_tint_${item.key}"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) selectedPillBg else Color.Transparent)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = rippleTint),
                                onClick = { onSelect(item.key) }
                            )
                            .padding(vertical = 8.dp)
                            .semantics { contentDescription = item.label }
                            .testTag(item.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Luxury rounded dialog shell matching Tutor Pay's modal craft.
 */
@Composable
fun TutionDialogShell(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = TutionTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, c.cardBorder),
            shadowElevation = 24.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Independent EN / বাংলা PDF Language Selection Dialog — exact parity with Tutor Pay's PdfLanguageDialog.
 */
@Composable
fun StyledPdfLanguageDialog(
    initialLanguage: AppLanguage,
    reportTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (AppLanguage) -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    var selected by remember(initialLanguage) { mutableStateOf(initialLanguage) }

    TutionDialogShell(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("pdf_language_dialog")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(c.heroStart, c.heroEnd)))
                    .border(1.dp, c.gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(TutionIcons.FilePdf, contentDescription = null, tint = c.gold, modifier = Modifier.size(24.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = s.selectPdfLanguageTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = reportTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = s.selectPdfLanguageSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = c.mutedText
        )

        PdfLangOptionCard(
            badge = "EN",
            title = "English",
            subtitle = if (s.isBengali) "A4 ইংরেজি ফরম্যাট PDF রিপোর্ট" else "Crisp A4 English PDF report",
            selected = selected == AppLanguage.ENGLISH,
            isBangla = false,
            onClick = { selected = AppLanguage.ENGLISH },
            testTag = "pdf_lang_en"
        )

        PdfLangOptionCard(
            badge = "বাং",
            title = "বাংলা",
            subtitle = if (s.isBengali) "সম্পূর্ণ বাংলা ফন্ট ও সংখ্যাসহ A4 PDF" else "Full Bengali typography & numerals",
            selected = selected == AppLanguage.BENGALI,
            isBangla = true,
            onClick = { selected = AppLanguage.BENGALI },
            testTag = "pdf_lang_bn"
        )

        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, style = MaterialTheme.typography.labelLarge, color = c.mutedText)
            }
            Spacer(Modifier.width(8.dp))
            GradientPrimaryButton(
                text = s.generatePdf,
                leadingIcon = TutionIcons.FilePdf,
                onClick = { onConfirm(selected) },
                height = 48.dp,
                cornerRadius = 999.dp,
                testTag = "pdf_lang_confirm"
            )
        }
    }
}

@Composable
private fun PdfLangOptionCard(
    badge: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    isBangla: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val c = TutionTheme.colors
    val activeAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(
        targetValue = if (selected) activeAccent.copy(alpha = if (c.isDark) 0.18f else 0.09f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(180),
        label = "pdf_opt_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) activeAccent else c.cardBorder,
        animationSpec = tween(180),
        label = "pdf_opt_border"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .pressScaleClickable(pressedScale = 0.97f, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) c.heroStart else c.sandTrack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    fontFamily = if (isBangla) BengaliFontFamily else JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (selected) c.gold else MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = if (isBangla) BengaliFontFamily else JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontFamily = if (isBangla) BengaliFontFamily else JakartaFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedText
                )
            }
            if (selected) {
                Icon(
                    imageVector = TutionIcons.CheckCircle,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
