package com.tutionpay.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Centralized motion system for Tution Pay — matching Tutor Pay's exact animation curves,
 * damped springs, reduced-motion accessibility, press-scale bounce, and transition choreography.
 */
object TutionMotion {
    const val DURATION_QUICK = 150
    const val DURATION_STANDARD = 260
    const val DURATION_EMPHASIZED = 380
    const val DURATION_HERO = 520

    const val FAST = DURATION_QUICK
    const val MEDIUM = DURATION_STANDARD
    const val SLOW = 420

    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val DecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val AccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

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
    val subtleTween = tween<Float>(durationMillis = DURATION_STANDARD, easing = StandardEasing)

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

    fun monthTransition(forward: Boolean, reducedMotion: Boolean = false): ContentTransform {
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

fun isReducedMotionEnabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f) == 0f
}.getOrDefault(false)

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReducedMotionEnabled(context) }
}

@Composable
fun Modifier.pressBounce(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.96f else 1f,
        animationSpec = TutionMotion.TactileSpring,
        label = "press_bounce"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Tactile press-scale interaction with crisp Material ripple.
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
        animationSpec = TutionMotion.TactileSpring,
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
 * Subtle staggered vertical fade+rise entrance for dashboard & list sections.
 */
fun Modifier.staggeredEnter(index: Int = 0): Modifier = composed {
    val reduced = rememberReducedMotion()
    val alpha = remember { Animatable(if (reduced) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduced) 0f else 18f) }

    LaunchedEffect(Unit) {
        if (!reduced) {
            delay((index.coerceAtMost(8) * 38L))
            alpha.animateTo(1f, tween(TutionMotion.DURATION_STANDARD, easing = TutionMotion.DecelerateEasing))
        }
    }
    LaunchedEffect(Unit) {
        if (!reduced) {
            delay((index.coerceAtMost(8) * 38L))
            offsetY.animateTo(0f, tween(TutionMotion.DURATION_STANDARD + 40, easing = TutionMotion.DecelerateEasing))
        }
    }

    this.graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
    }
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
    maxLines: Int = 1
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
                    animationSpec = tween(TutionMotion.DURATION_STANDARD, easing = TutionMotion.DecelerateEasing)
                ) + fadeIn(tween(TutionMotion.DURATION_STANDARD))) togetherWith
                    (slideOutVertically(
                        targetOffsetY = { -it / 3 },
                        animationSpec = tween(TutionMotion.DURATION_QUICK, easing = FastOutLinearInEasing)
                    ) + fadeOut(tween(TutionMotion.DURATION_QUICK)))
            }
        },
        modifier = modifier,
        label = "animated_metric"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = maxLines
        )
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
    val c = TutionTheme.colors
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
            .background(Color.Black.copy(alpha = 0.46f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, c.cardBorder),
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
                        .background(Brush.linearGradient(listOf(c.heroStart, c.heroEnd)))
                        .border(1.dp, c.gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = c.gold,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeWidth = 3.5.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.size(26.dp)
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
                        color = c.mutedText
                    )
                }
            }
        }
    }
}
