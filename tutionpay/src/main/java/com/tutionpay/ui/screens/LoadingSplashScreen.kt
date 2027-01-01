package com.tutionpay.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tutionpay.R
import kotlin.math.min

/**
 * Full-bleed responsive loading screen faithfully rendering the approved Tution Pay artwork
 * (status-bar free, zero clipping across phone/foldable/tablet ratios) with a smooth native
 * rotating segmented emerald-white-gold spinner aligned cleanly above "Loading...".
 */
@Composable
fun LoadingSplashScreen(modifier: Modifier = Modifier) {
    val bgTop = Color(0xFF013819)
    val bgMid = Color(0xFFDBF9E7)
    val bgBottom = Color(0xFF013215)

    val infinite = rememberInfiniteTransition(label = "tp_loading_ring")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tp_loading_rotation"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to bgTop,
                    0.18f to bgMid,
                    0.76f to bgMid,
                    1.0f to bgBottom
                )
            )
            .testTag("loading_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val artRatio = 941f / 1672f
        val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else artRatio

        // Fit artwork inside container preserving full proportions so logo, motto & footer are never cropped
        val artWidth = if (containerRatio > artRatio) maxHeight * artRatio else maxWidth
        val artHeight = if (containerRatio > artRatio) maxHeight else maxWidth / artRatio

        // Side soft background keeps wide screens seamless, while phones fill almost edge-to-edge
        Box(
            modifier = Modifier.size(width = artWidth, height = artHeight),
            contentAlignment = Alignment.TopStart
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_tp_loading_screen),
                contentDescription = "Tution Pay Loading",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // Native live rotating segmented emerald/white/gold indicator centered above "Loading..."
            val ringDiameter = artWidth * 0.104f
            val ringCenterX = artWidth * 0.4995f
            val ringCenterY = artHeight * 0.8083f

            Canvas(
                modifier = Modifier
                    .offset(
                        x = ringCenterX - ringDiameter / 2f,
                        y = ringCenterY - ringDiameter / 2f
                    )
                    .size(ringDiameter)
            ) {
                val strokePx = min(size.width, size.height) * 0.18f
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val segments = 8
                val gapDeg = 12f
                val sweepDeg = (360f / segments) - gapDeg

                val palette = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFD5F9DC),
                    Color(0xFF8EF0A2),
                    Color(0xFF45D867),
                    Color(0xFF28B54C),
                    Color(0xFF1D8C3B),
                    Color(0xFF45D867),
                    Color(0xFFF5C518)
                )

                rotate(degrees = rotation, pivot = Offset(size.width / 2f, size.height / 2f)) {
                    for (i in 0 until segments) {
                        val startAngle = -90f + i * (360f / segments)
                        drawArc(
                            color = palette[i % palette.size],
                            startAngle = startAngle,
                            sweepAngle = sweepDeg,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                    }
                }
            }
        }
    }
}
