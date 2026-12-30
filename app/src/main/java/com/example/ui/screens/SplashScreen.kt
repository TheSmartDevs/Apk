package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay

private const val SPLASH_NATURAL_WIDTH = 841f
private const val SPLASH_NATURAL_HEIGHT = 1870f
private const val SPLASH_ASPECT_RATIO = SPLASH_NATURAL_WIDTH / SPLASH_NATURAL_HEIGHT

// Exact normalized coordinates measured from the uploaded portrait splash reference
private const val RING_CENTER_X_RATIO = 0.4982f
private const val RING_CENTER_Y_RATIO = 0.7404f
private const val RING_DIAMETER_RATIO = 0.114f

private val SplashNavyBase = Color(0xFF010829)
private val SplashElectricBlue = Color(0xFF289BFF)
private val SplashGoldGlow = Color(0xFFFFC93C)

/**
 * Full-bleed portrait splash / loading screen faithfully presenting the uploaded reference design
 * without stretching or distortion across phones, foldables, and tablets.
 * Displays for approximately 2 seconds before transitioning smoothly into the Dashboard.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var entered by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
        delay(2000L)
        onFinished()
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "splash_alpha"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (entered) 1f else 1.035f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "splash_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_ring_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_reference)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashNavyBase)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Soft atmospheric ambient glow so wide screens / tablets blend seamlessly around the portrait art
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2463).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.5f, size.height * 0.34f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SplashGoldGlow.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.78f),
                    radius = size.maxDimension * 0.42f
                ),
                radius = size.maxDimension * 0.42f,
                center = Offset(size.width * 0.5f, size.height * 0.78f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = contentScale
                    scaleY = contentScale
                },
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
            // Always preserve exact 841:1870 natural aspect ratio without stretching or distorting.
            val frameWidth = if (containerRatio > SPLASH_ASPECT_RATIO) {
                maxHeight * SPLASH_ASPECT_RATIO
            } else {
                maxWidth
            }
            val frameHeight = if (containerRatio > SPLASH_ASPECT_RATIO) {
                maxHeight
            } else {
                maxWidth / SPLASH_ASPECT_RATIO
            }

            Box(
                modifier = Modifier
                    .width(frameWidth)
                    .height(frameHeight)
            ) {
                AsyncImage(
                    model = R.drawable.img_splash_reference,
                    contentDescription = "Tutor Pay loading screen",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle rotating gold & electric-blue luminous highlight synced to the exact ring position
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * RING_CENTER_X_RATIO
                    val cy = size.height * RING_CENTER_Y_RATIO
                    val diameter = size.width * RING_DIAMETER_RATIO
                    val strokePx = (diameter * 0.085f).coerceAtLeast(4f)
                    val arcTopLeft = Offset(cx - diameter / 2f, cy - diameter / 2f)
                    val arcSize = Size(diameter, diameter)

                    rotate(degrees = spinAngle, pivot = Offset(cx, cy)) {
                        drawArc(
                            color = SplashGoldGlow.copy(alpha = 0.72f * glowPulse),
                            startAngle = 210f,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            blendMode = BlendMode.Screen
                        )
                        drawArc(
                            color = SplashElectricBlue.copy(alpha = 0.78f * glowPulse),
                            startAngle = 30f,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }
        }
    }
}
