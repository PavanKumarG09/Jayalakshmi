package com.example.jayalakshmi.presentation.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jayalakshmi.ui.theme.AntiqueGold
import com.example.jayalakshmi.ui.theme.Burgundy
import com.example.jayalakshmi.ui.theme.BurgundyDark
import com.example.jayalakshmi.ui.theme.Ivory
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val sparkles = listOf(
    0.12f to 0.18f, 0.85f to 0.16f, 0.25f to 0.30f, 0.75f to 0.34f,
    0.08f to 0.55f, 0.92f to 0.60f, 0.20f to 0.78f, 0.80f to 0.80f,
    0.50f to 0.13f, 0.35f to 0.90f, 0.65f to 0.88f
)

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val ringProgress = remember { Animatable(0f) }
    val monogramAlpha = remember { Animatable(0f) }
    val monogramScale = remember { Animatable(0.7f) }
    val subAlpha = remember { Animatable(0f) }
    val subScale = remember { Animatable(0.4f) }
    val titleAlpha = remember { Animatable(0f) }
    val lineWidth = remember { Animatable(0f) }
    val tagAlpha = remember { Animatable(0f) }
    val threadProgress = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "ambient")
    val twinkle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )
    val ripple by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { threadProgress.animateTo(1f, tween(1800, easing = FastOutSlowInEasing)) }
            launch { glowAlpha.animateTo(1f, tween(1500)) }
            launch { ringProgress.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
            launch {
                delay(500)
                launch { monogramAlpha.animateTo(1f, tween(700)) }
                monogramScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
                launch { subAlpha.animateTo(1f, tween(600)) }
                subScale.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
            }
        }
        titleAlpha.animateTo(1f, tween(700))
        lineWidth.animateTo(140f, tween(600, easing = FastOutSlowInEasing))
        tagAlpha.animateTo(1f, tween(600))
        delay(900)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Burgundy, BurgundyDark),
                    radius = 1400f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Background layer: warp threads + shimmer + sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Warp threads drawing down from the top
            val step = 14.dp.toPx()
            val count = (w / step).toInt() + 1
            for (i in 0..count) {
                val x = i * step
                val startDelay = (i.toFloat() / count) * 0.5f
                val p = ((threadProgress.value - startDelay) / 0.5f).coerceIn(0f, 1f)
                if (p > 0f) {
                    val a = if (i % 4 == 0) 0.16f else 0.07f
                    drawLine(
                        color = AntiqueGold.copy(alpha = a),
                        start = Offset(x, 0f),
                        end = Offset(x, h * p),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Shimmer light gliding across the threads
            val bw = 110.dp.toPx()
            val cx = w * (sweep * 1.4f - 0.2f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        AntiqueGold.copy(alpha = 0.12f * threadProgress.value),
                        Color.Transparent
                    ),
                    startX = cx - bw,
                    endX = cx + bw
                ),
                topLeft = Offset(cx - bw, 0f),
                size = Size(bw * 2, h)
            )

            // Sparkles
            sparkles.forEachIndexed { index, (fx, fy) ->
                val phase = if (index % 2 == 0) twinkle else 1f - twinkle
                val a = (0.15f + 0.45f * phase) * threadProgress.value
                drawCircle(
                    color = AntiqueGold.copy(alpha = a),
                    radius = (1.5f + 1.5f * phase).dp.toPx(),
                    center = Offset(w * fx, h * fy)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                Canvas(modifier = Modifier.size(150.dp)) {
                    // Soft glow
                    val glowR = 170.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AntiqueGold.copy(
                                    alpha = 0.20f * glowAlpha.value * (0.6f + 0.4f * twinkle)
                                ),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = center
                    )

                    // Ripples spreading outward
                    val base = size.minDimension / 2
                    listOf(ripple, (ripple + 0.5f) % 1f).forEach { t ->
                        drawCircle(
                            color = AntiqueGold.copy(
                                alpha = (1f - t) * 0.28f * monogramAlpha.value
                            ),
                            radius = base + t * 70.dp.toPx(),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    // Main ring
                    val stroke = 3.dp.toPx()
                    drawArc(
                        color = AntiqueGold,
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = AntiqueGold.copy(alpha = 0.25f * ringProgress.value),
                        radius = size.minDimension / 2 - 18.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                Text(
                    text = "J",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 68.sp,
                    color = AntiqueGold,
                    modifier = Modifier
                        .alpha(monogramAlpha.value)
                        .scale(monogramScale.value)
                )
                Text(
                    text = "A",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = AntiqueGold,
                    modifier = Modifier
                        .offset(x = 26.dp, y = 24.dp)
                        .alpha(subAlpha.value)
                        .scale(subScale.value)
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Jayalakshmi",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                letterSpacing = 2.sp,
                color = Ivory,
                modifier = Modifier.alpha(titleAlpha.value)
            )

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .width(lineWidth.value.dp)
                    .height(1.5.dp)
                    .background(AntiqueGold)
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "POWER LOOM  •  SILK & SAREES",
                fontSize = 11.sp,
                letterSpacing = 2.5.sp,
                color = AntiqueGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(tagAlpha.value)
            )
        }
    }
}