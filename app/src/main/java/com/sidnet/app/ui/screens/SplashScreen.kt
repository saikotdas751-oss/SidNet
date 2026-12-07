package com.sidnet.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sidnet.app.R
import com.sidnet.app.data.feedback.Sfx
import com.sidnet.app.ui.components.NeonProgressBar
import com.sidnet.app.ui.components.WifiWaves
import com.sidnet.app.ui.components.neonGlow
import com.sidnet.app.ui.theme.DarkPalette
import com.sidnet.app.ui.theme.LocalFeedback
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.LocalPalette
import kotlinx.coroutines.delay

/**
 * Animated intro: energy rings expand from the logo, the logo scales in with a glow,
 * WiFi waves pulse above it and a status line types itself out. Always dark.
 */
@Composable
fun SplashScreen(ready: Boolean, onFinished: () -> Unit) {
    val p = DarkPalette
    val motion = LocalMotion.current
    val feedback = LocalFeedback.current

    val logo = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val text = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val load = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        feedback?.play(Sfx.OPEN)
        if (motion.reduced) {
            delay(900)
        } else {
            logo.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            text.animateTo(1f, tween(700))
            load.animateTo(1f, tween(900, easing = LinearEasing))
            delay(150)
        }
        if (!motion.reduced) exit.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        onFinished()
    }

    val inf = rememberInfiniteTransition(label = "splash")
    val rings = if (motion.reduced) null else inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "rings")
    val pulse = if (motion.reduced) null else inf.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")

    CompositionLocalProvider(LocalPalette provides p) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 1f - exit.value
                    scaleX = 1f + exit.value * 0.12f
                    scaleY = 1f + exit.value * 0.12f
                }
                .background(p.background),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height * 0.40f)
                val base = minOf(size.width, size.height)
                drawCircle(
                    Brush.radialGradient(
                        listOf(p.accent.copy(alpha = 0.30f * (pulse?.value ?: 0.8f) * logo.value), Color.Transparent),
                        center = c, radius = base * 0.75f,
                    ),
                    radius = base * 0.75f, center = c,
                )
                val rv = rings?.value
                if (rv != null) {
                    for (i in 0 until 3) {
                        val f = (rv + i / 3f) % 1f
                        drawCircle(
                            p.accent.copy(alpha = (1f - f) * 0.5f * logo.value),
                            radius = base * (0.18f + 0.5f * f), center = c,
                            style = Stroke(2.dp.toPx() * (1f - f) + 0.5f),
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                Box(
                    Modifier
                        .graphicsLayer {
                            val s = 0.55f + 0.45f * logo.value
                            scaleX = s; scaleY = s; alpha = logo.value
                        }
                        .neonGlow(p.accent, 22.dp, 48.dp, 0.55f * (pulse?.value ?: 0.8f))
                        .size(230.dp)
                        .clip(RoundedCornerShape(48.dp)),
                ) {
                    Image(painterResource(R.drawable.sidnet_logo), contentDescription = "SidNet logo", modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(30.dp))
                WifiWaves(Modifier.size(54.dp).graphicsLayer { alpha = text.value }, color = p.accent)
                Spacer(Modifier.height(18.dp))
                val full = "INITIALIZING NETWORK ENGINE"
                val shown = (full.length * text.value).toInt().coerceIn(0, full.length)
                Text(
                    full.substring(0, shown),
                    style = MaterialTheme.typography.labelMedium,
                    color = p.accent.copy(alpha = 0.6f + 0.4f * (pulse?.value ?: 1f)),
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(18.dp),
                )
                Spacer(Modifier.height(14.dp))
                NeonProgressBar(load.value, Modifier.width(180.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textSecondary.copy(alpha = text.value),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
