package com.example.ui.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LedgerTheme

/**
 * Centralized motion language for Tutor Pay.
 * Ensures every screen, button, number, dialog, and step transition feels calm, responsive, and unified.
 */
object MotionSystem {
    // Durations (ms)
    const val DURATION_QUICK = 150
    const val DURATION_STANDARD = 260
    const val DURATION_EMPHASIZED = 380
    const val DURATION_HERO = 520

    // Material 3 Expressive-inspired curves
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val DecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val AccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    // Springs (damped, no cartoonish bounce)
    val TactileSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )
    val GentleSpring = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )
    val CardSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMedium
    )

    // Directional navigation transitions
    fun tabEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) fadeIn(tween(DURATION_QUICK))
        else fadeIn(tween(DURATION_STANDARD, easing = DecelerateEasing)) +
            scaleIn(initialScale = 0.98f, animationSpec = tween(DURATION_STANDARD, easing = DecelerateEasing))

    fun tabExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) fadeOut(tween(120))
        else fadeOut(tween(DURATION_QUICK, easing = AccelerateEasing))

    fun forwardEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) fadeIn(tween(DURATION_QUICK))
        else slideInHorizontally(
            initialOffsetX = { (it * 0.14f).toInt() },
            animationSpec = tween(DURATION_STANDARD + 40, easing = DecelerateEasing)
        ) + fadeIn(tween(DURATION_STANDARD, easing = DecelerateEasing))

    fun forwardExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) fadeOut(tween(120))
        else slideOutHorizontally(
            targetOffsetX = { (-it * 0.08f).toInt() },
            animationSpec = tween(DURATION_STANDARD, easing = StandardEasing)
        ) + fadeOut(tween(DURATION_QUICK, easing = AccelerateEasing))

    fun popEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) fadeIn(tween(DURATION_QUICK))
        else slideInHorizontally(
            initialOffsetX = { (-it * 0.08f).toInt() },
            animationSpec = tween(DURATION_STANDARD, easing = DecelerateEasing)
        ) + fadeIn(tween(DURATION_STANDARD, easing = DecelerateEasing))

    fun popExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) fadeOut(tween(120))
        else slideOutHorizontally(
            targetOffsetX = { (it * 0.16f).toInt() },
            animationSpec = tween(DURATION_STANDARD, easing = AccelerateEasing)
        ) + fadeOut(tween(DURATION_QUICK, easing = AccelerateEasing))

    fun modalEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) fadeIn(tween(DURATION_QUICK))
        else slideInVertically(
            initialOffsetY = { (it * 0.18f).toInt() },
            animationSpec = tween(DURATION_STANDARD + 40, easing = DecelerateEasing)
        ) + fadeIn(tween(DURATION_STANDARD, easing = DecelerateEasing))

    fun modalExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) fadeOut(tween(120))
        else slideOutVertically(
            targetOffsetY = { (it * 0.16f).toInt() },
            animationSpec = tween(DURATION_QUICK + 60, easing = AccelerateEasing)
        ) + fadeOut(tween(DURATION_QUICK, easing = AccelerateEasing))

    fun stepTransition(forward: Boolean, reducedMotion: Boolean = false): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(DURATION_QUICK)) togetherWith fadeOut(tween(120))
        }
        val enter = slideInHorizontally(
            initialOffsetX = { if (forward) (it * 0.22f).toInt() else (-it * 0.22f).toInt() },
            animationSpec = tween(DURATION_STANDARD + 40, easing = DecelerateEasing)
        ) + fadeIn(tween(DURATION_STANDARD, easing = DecelerateEasing))
        val exit = slideOutHorizontally(
            targetOffsetX = { if (forward) (-it * 0.16f).toInt() else (it * 0.16f).toInt() },
            animationSpec = tween(DURATION_QUICK + 40, easing = AccelerateEasing)
        ) + fadeOut(tween(DURATION_QUICK, easing = AccelerateEasing))
        return enter togetherWith exit
    }

    fun calendarMonthTransition(forward: Boolean, reducedMotion: Boolean = false): ContentTransform {
        if (reducedMotion) {
            return fadeIn(tween(140)) togetherWith fadeOut(tween(100))
        }
        return (slideInHorizontally(
            initialOffsetX = { if (forward) it / 4 else -it / 4 },
            animationSpec = tween(240, easing = DecelerateEasing)
        ) + fadeIn(tween(200))) togetherWith (slideOutHorizontally(
            targetOffsetX = { if (forward) -it / 4 else it / 4 },
            animationSpec = tween(180, easing = AccelerateEasing)
        ) + fadeOut(tween(150)))
    }
}

/**
 * Checks Android's system Animator Duration Scale so users who prefer reduced motion get calmer transitions.
 */
fun isReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        scale == 0f
    }.getOrDefault(false)
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReducedMotionEnabled(context) }
}

/**
 * Subtle tactile press-scale interaction with crisp Material ripple.
 */
fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    rippleColor: Color = Color.Unspecified,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val targetScale = if (pressed && enabled && !reduced) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MotionSystem.TactileSpring,
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(color = rippleColor),
            onClick = onClick
        )
}

/**
 * Smooth vertical slide + crossfade for financial figures, percentages, and counters.
 */
@Composable
fun AnimatedMetricText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    content: (@Composable (String) -> Unit)? = null
) {
    val reduced = rememberReducedMotion()
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(120)) togetherWith fadeOut(tween(100))
            } else {
                (slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(MotionSystem.DURATION_STANDARD, easing = MotionSystem.DecelerateEasing)
                ) + fadeIn(tween(MotionSystem.DURATION_STANDARD))) togetherWith
                    (slideOutVertically(
                        targetOffsetY = { -it / 3 },
                        animationSpec = tween(MotionSystem.DURATION_QUICK, easing = FastOutLinearInEasing)
                    ) + fadeOut(tween(MotionSystem.DURATION_QUICK)))
            }
        },
        modifier = modifier,
        label = "animated_metric"
    ) { value ->
        if (content != null) {
            content(value)
        } else {
            Text(
                text = value,
                style = style,
                color = color,
                maxLines = maxLines
            )
        }
    }
}

/**
 * Tasteful animated checkmark seal shown on onboarding completion or major success feedback.
 */
@Composable
fun SuccessPulseBadge(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    accentStart: Color = LedgerTheme.colors.success,
    accentEnd: Color = Color(0xFF0F7A4D)
) {
    val scale = remember { Animatable(0.5f) }
    val ringScale = remember { Animatable(0.7f) }
    val ringAlpha = remember { Animatable(0.55f) }
    val reduced = rememberReducedMotion()

    LaunchedEffect(Unit) {
        if (reduced) {
            scale.snapTo(1f)
            ringScale.snapTo(1.2f)
            ringAlpha.snapTo(0f)
        } else {
            scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
            ringScale.animateTo(1.55f, tween(650, easing = FastOutSlowInEasing))
            ringAlpha.animateTo(0f, tween(350))
        }
    }

    Box(
        modifier = modifier.size(size * 1.4f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = ringScale.value
                    scaleY = ringScale.value
                    alpha = ringAlpha.value
                }
                .clip(CircleShape)
                .border(3.dp, accentStart, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accentStart, accentEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

/**
 * Branded floating progress card displayed while rendering vector PDFs or exporting documents.
 */
@Composable
fun BrandLoadingOverlay(
    visible: Boolean,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val infiniteTransition = rememberInfiniteTransition(label = "brand_loader")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(LedgerTheme.colors.success.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = LedgerTheme.colors.success,
                        trackColor = LedgerTheme.colors.success.copy(alpha = 0.2f),
                        strokeWidth = 3.5.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }
        }
    }
}
