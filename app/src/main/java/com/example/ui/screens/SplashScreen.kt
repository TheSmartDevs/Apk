package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LexoraAsyncArt
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LexoraPurple
import com.example.ui.theme.LexoraPurpleBright
import com.example.ui.theme.LocalLexoraMeta
import com.example.ui.theme.banglaTextStyle

@Composable
fun SplashScreen(errorMessage: String? = null) {
    val isDark = LocalLexoraMeta.current.isDark
    val transition = rememberInfiniteTransition(label = "lexora_splash_ring")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_angle",
    )

    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF0A0914), Color(0xFF150E2D), Color(0xFF090812)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF6F4FF), Color(0xFFEDE8FF), Color(0xFFF8F7FF)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient violet glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LexoraPurple.copy(alpha = if (isDark) 0.25f else 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.minDimension * 0.65f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.minDimension * 0.65f,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LexoraAsyncArt(
                resId = R.drawable.img_lexora_purple_icon,
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(116.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = LexoraPurple.copy(alpha = 0.45f),
                        spotColor = LexoraPurple.copy(alpha = 0.55f),
                    )
                    .clip(RoundedCornerShape(30.dp)),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                color = if (isDark) Color.White else Color(0xFF121638),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = if (isDark) Color(0xFFB4B0CC) else Color(0xFF5A5D7A),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "English ↔ বাংলা",
                style = banglaTextStyle(sizeSp = 14f, weight = FontWeight.SemiBold),
                color = if (isDark) LexoraPurpleBright else LexoraPurple,
            )

            Spacer(modifier = Modifier.height(42.dp))

            Canvas(modifier = Modifier.size(44.dp)) {
                rotate(angle) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                LexoraPurpleBright.copy(alpha = 0.3f),
                                if (isDark) Color(0xFFB794F4) else LexoraPurple,
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = 290f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFE53935),
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }

        Text(
            text = stringResource(R.string.developer_credit),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (isDark) Color(0xFF8C88A8) else Color(0xFF6B6F8C),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        )
    }
}
