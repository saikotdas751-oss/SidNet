package com.sidnet.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.sid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ───────────────────────── background ─────────────────────────

private class Particle(val x: Float, val y: Float, val speed: Int, val freq: Int, val phase: Float, val r: Float, val a: Float)

private val particles: List<Particle> = run {
    val rnd = java.util.Random(7)
    List(22) {
        Particle(
            x = rnd.nextFloat(), y = rnd.nextFloat(), speed = 1 + rnd.nextInt(3), freq = 1 + rnd.nextInt(3),
            phase = rnd.nextFloat() * 6.28f, r = 0.8f + rnd.nextFloat() * 1.8f, a = 0.25f + rnd.nextFloat() * 0.45f,
        )
    }
}

/** App-wide background: base color, soft red glow from the top, and (optional) slow drifting particles. */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier.fillMaxSize()) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val showParticles = motion.particles && !motion.reduced && p.isDark
    val t = if (showParticles) {
        rememberInfiniteTransition(label = "ambient").animateFloat(0f, 1f, infiniteRepeatable(tween(36000, easing = LinearEasing)), label = "t")
    } else null

    Canvas(modifier) {
        drawRect(p.background)
        drawRect(
            Brush.radialGradient(
                listOf(p.accent.copy(alpha = if (p.isDark) 0.16f else 0.10f), Color.Transparent),
                center = Offset(size.width * 0.5f, -size.height * 0.04f),
                radius = size.width * 1.05f,
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(p.accent.copy(alpha = if (p.isDark) 0.07f else 0.04f), Color.Transparent),
                center = Offset(size.width * 1.0f, size.height * 0.95f),
                radius = size.width * 0.9f,
            )
        )
        if (t != null) {
            val time = t.value
            for (pt in particles) {
                val yy = (((pt.y - time * pt.speed) % 1f) + 1f) % 1f
                val xx = pt.x + 0.02f * sin(2.0 * PI * time * pt.freq + pt.phase).toFloat()
                val tw = 0.55f + 0.45f * sin(2.0 * PI * time * pt.freq * 2 + pt.phase).toFloat()
                drawCircle(
                    color = p.accent.copy(alpha = pt.a * tw),
                    radius = pt.r.dp.toPx(),
                    center = Offset(xx * size.width, yy * size.height),
                )
            }
        }
    }
}

// ───────────────────────── WiFi waves & signal ─────────────────────────

/** Three WiFi arcs that pulse outward. With [animated] = false they are drawn steady. */
@Composable
fun WifiWaves(
    modifier: Modifier = Modifier.size(56.dp),
    color: Color = MaterialTheme.sid.accent,
    animated: Boolean = true,
    dim: Boolean = false,
) {
    val motion = LocalMotion.current
    val run = animated && !motion.reduced
    val phase = if (run) {
        rememberInfiniteTransition(label = "wifiWave").animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ph")
    } else null
    Canvas(modifier) {
        val w = size.width
        val cx = w / 2f
        val cy = size.height * 0.88f
        val stroke = w * 0.085f
        val ph = phase?.value ?: 0f
        for (i in 0 until 3) {
            val r = w * (0.24f + 0.22f * i)
            val a = if (dim) 0.22f else if (!run) 1f else {
                // wave travels outward: arc i is brightest when phase passes i/3
                val d = ((ph - i / 3f) + 1f) % 1f
                0.25f + 0.75f * (1f - d)
            }
            drawArc(
                color = color.copy(alpha = a), startAngle = -135f, sweepAngle = 90f, useCenter = false,
                topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        drawCircle(color.copy(alpha = if (dim) 0.3f else 1f), radius = stroke * 0.85f, center = Offset(cx, cy))
    }
}

/** Four signal bars that fill smoothly to the given level (0..4). */
@Composable
fun SignalBars(level: Int, modifier: Modifier = Modifier.size(width = 30.dp, height = 22.dp)) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val anim by animateFloatAsState(level.toFloat(), if (motion.reduced) tween(0) else tween(700, easing = FastOutSlowInEasing), label = "bars")
    val color by animateColorAsState(
        when {
            level >= 3 -> p.ok
            level == 2 -> p.warn
            else -> p.bad
        },
        tween(400), label = "barsColor",
    )
    Canvas(modifier) {
        val gap = size.width * 0.07f
        val bw = (size.width - gap * 3) / 4f
        for (i in 0 until 4) {
            val bh = size.height * (0.32f + 0.68f * (i + 1) / 4f)
            val on = (anim - i).coerceIn(0f, 1f)
            drawRoundRect(
                color = p.stroke.copy(alpha = 0.9f),
                topLeft = Offset(i * (bw + gap), size.height - bh), size = Size(bw, bh),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw * 0.3f),
            )
            if (on > 0f) {
                drawRoundRect(
                    color = color.copy(alpha = on),
                    topLeft = Offset(i * (bw + gap), size.height - bh), size = Size(bw, bh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw * 0.3f),
                )
            }
        }
    }
}

// ───────────────────────── status animations ─────────────────────────

/** Ring that draws itself, then a check mark, with a small radiating burst. Plays once. */
@Composable
fun SuccessBurst(modifier: Modifier = Modifier, size: Dp = 84.dp) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val ring = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val check = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val burst = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!motion.reduced) {
            ring.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            check.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            burst.animateTo(1f, tween(600))
        }
    }
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.width * 0.34f
        val sw = this.size.width * 0.075f
        drawCircle(p.ok.copy(alpha = 0.12f * ring.value), radius = r * 1.25f, center = c)
        drawArc(p.ok, -90f, 360f * ring.value, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
        val a = Offset(c.x - r * 0.42f, c.y + r * 0.02f)
        val b = Offset(c.x - r * 0.08f, c.y + r * 0.36f)
        val d = Offset(c.x + r * 0.48f, c.y - r * 0.32f)
        val t = check.value
        val first = (t / 0.4f).coerceIn(0f, 1f)
        val second = ((t - 0.4f) / 0.6f).coerceIn(0f, 1f)
        if (t > 0f) {
            drawLine(p.ok, a, Offset(a.x + (b.x - a.x) * first, a.y + (b.y - a.y) * first), strokeWidth = sw, cap = StrokeCap.Round)
            if (second > 0f) drawLine(p.ok, b, Offset(b.x + (d.x - b.x) * second, b.y + (d.y - b.y) * second), strokeWidth = sw, cap = StrokeCap.Round)
        }
        if (burst.value in 0.01f..0.99f) {
            for (i in 0 until 10) {
                val ang = i * 2.0 * PI / 10
                val r0 = r * (1.35f + 0.5f * burst.value)
                val r1 = r0 + this.size.width * 0.07f * (1f - burst.value)
                drawLine(
                    p.ok.copy(alpha = 1f - burst.value),
                    Offset(c.x + (r0 * cos(ang)).toFloat(), c.y + (r0 * sin(ang)).toFloat()),
                    Offset(c.x + (r1 * cos(ang)).toFloat(), c.y + (r1 * sin(ang)).toFloat()),
                    strokeWidth = sw * 0.6f, cap = StrokeCap.Round,
                )
            }
        }
    }
}

/** Red circle and cross that shake once. */
@Composable
fun ErrorMark(modifier: Modifier = Modifier, size: Dp = 84.dp) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val draw = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!motion.reduced) {
            draw.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            shake.animateTo(0f, keyframes {
                durationMillis = 460
                -12f at 60
                12f at 130
                -8f at 210
                8f at 290
                -3f at 370
                0f at 460
            })
        }
    }
    Canvas(modifier.size(size).graphicsLayer { translationX = shake.value.dp.toPx() }) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.width * 0.34f
        val sw = this.size.width * 0.075f
        drawCircle(p.bad.copy(alpha = 0.12f * draw.value), radius = r * 1.25f, center = c)
        drawArc(p.bad, -90f, 360f * draw.value, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
        val k = r * 0.38f * draw.value
        drawLine(p.bad, Offset(c.x - k, c.y - k), Offset(c.x + k, c.y + k), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(p.bad, Offset(c.x + k, c.y - k), Offset(c.x - k, c.y + k), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Circular score (0..100) that fills and counts up. */
@Composable
fun ScoreRing(score: Int, label: String, modifier: Modifier = Modifier, size: Dp = 130.dp) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(score) {
        if (motion.reduced) anim.snapTo(score.toFloat()) else anim.animateTo(score.toFloat(), tween(900, easing = FastOutSlowInEasing))
    }
    val color = when {
        score >= 80 -> p.ok
        score >= 50 -> p.warn
        else -> p.bad
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = this.size.width * 0.09f
            val r = this.size.width / 2f - sw
            val tl = Offset(this.size.width / 2f - r, this.size.height / 2f - r)
            drawArc(p.stroke, 135f, 270f, false, tl, Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(color.copy(alpha = 0.2f), 135f, 270f * anim.value / 100f, false, tl, Size(r * 2, r * 2), style = Stroke(sw * 2.2f, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * anim.value / 100f, false, tl, Size(r * 2, r * 2), style = Stroke(sw, cap = StrokeCap.Round))
        }
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(anim.value.toInt().toString(), style = MaterialTheme.typography.headlineLarge, color = p.textPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

/** Thin animated progress bar (used for test progress and scans). */
@Composable
fun NeonProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val v by animateFloatAsState(progress.coerceIn(0f, 1f), if (motion.reduced) tween(0) else tween(300), label = "progress")
    Canvas(modifier.fillMaxWidth().height(height)) {
        drawRoundRect(p.stroke, size = size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
        if (v > 0f) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(p.accent, p.accent2)),
                size = Size(size.width * v, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
            )
        }
    }
}
