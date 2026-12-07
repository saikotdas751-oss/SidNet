package com.sidnet.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.sid
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val GAUGE_STOPS = doubleArrayOf(0.0, 1.0, 5.0, 10.0, 25.0, 50.0, 100.0, 250.0, 500.0, 1000.0)
private val GAUGE_LABELS = listOf(0 to "0", 2 to "5", 3 to "10", 4 to "25", 5 to "50", 6 to "100", 7 to "250", 8 to "500", 9 to "1G")

/** Maps Mbps onto the dial (0..1). The scale is non-linear so both 3 Mbps and 800 Mbps are readable. */
fun gaugeFraction(mbps: Double): Float {
    if (mbps <= 0.0) return 0f
    if (mbps >= GAUGE_STOPS.last()) return 1f
    for (i in 1 until GAUGE_STOPS.size) {
        if (mbps <= GAUGE_STOPS[i]) {
            val f = (mbps - GAUGE_STOPS[i - 1]) / (GAUGE_STOPS[i] - GAUGE_STOPS[i - 1])
            return ((i - 1) + f).toFloat() / (GAUGE_STOPS.size - 1)
        }
    }
    return 1f
}

private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f

/**
 * Animated circular speedometer. The needle springs to the value, the arc glows,
 * and ticks light up as the value rises. [center] is drawn in the middle (numbers / labels).
 */
@Composable
fun SpeedGauge(
    mbps: Double,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    center: @Composable BoxScope.() -> Unit,
) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val target = if (active) gaugeFraction(mbps) else 0f
    val frac by animateFloatAsState(
        targetValue = target,
        animationSpec = if (motion.reduced) tween(0) else spring(dampingRatio = 0.75f, stiffness = 55f),
        label = "gaugeFrac",
    )

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1.08f), contentAlignment = Alignment.Center) {
        val sizeDp = maxWidth
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.08f)) {
            val side = minOf(size.width, size.height)
            val strokeW = side * 0.065f
            val c = Offset(size.width / 2f, size.height / 2f)
            val arcR = side / 2f - strokeW * 1.4f
            val topLeft = Offset(c.x - arcR, c.y - arcR)
            val arcSize = Size(arcR * 2, arcR * 2)
            val shown = frac.coerceIn(0f, 1f)

            // track
            drawArc(
                color = p.stroke.copy(alpha = 0.85f), startAngle = START_ANGLE, sweepAngle = SWEEP_ANGLE, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Round),
            )
            if (shown > 0.002f) {
                // soft glow layers
                drawArc(p.accent.copy(alpha = 0.10f), START_ANGLE, SWEEP_ANGLE * shown, false, topLeft, arcSize, style = Stroke(strokeW * 3.2f, cap = StrokeCap.Round))
                drawArc(p.accent.copy(alpha = 0.16f), START_ANGLE, SWEEP_ANGLE * shown, false, topLeft, arcSize, style = Stroke(strokeW * 1.9f, cap = StrokeCap.Round))
                // gradient progress arc
                rotate(START_ANGLE, pivot = c) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0f to p.accent.copy(alpha = 0.55f),
                                (SWEEP_ANGLE / 360f) * 0.85f to p.accent,
                                (SWEEP_ANGLE / 360f) to p.accent2,
                                1f to p.accent2,
                            ),
                            center = c,
                        ),
                        startAngle = 0f, sweepAngle = SWEEP_ANGLE * shown, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Round),
                    )
                }
            }

            // ticks
            val tickOuter = arcR - strokeW * 1.15f
            val total = 45
            for (i in 0..total) {
                val f = i / total.toFloat()
                val ang = (START_ANGLE + SWEEP_ANGLE * f) * (PI / 180.0)
                val major = i % 5 == 0
                val len = if (major) strokeW * 0.9f else strokeW * 0.45f
                val lit = f <= shown && shown > 0.002f
                val col = if (lit) p.accent else p.textSecondary.copy(alpha = if (major) 0.55f else 0.28f)
                drawLine(
                    color = col,
                    start = Offset(c.x + (tickOuter * cos(ang)).toFloat(), c.y + (tickOuter * sin(ang)).toFloat()),
                    end = Offset(c.x + ((tickOuter - len) * cos(ang)).toFloat(), c.y + ((tickOuter - len) * sin(ang)).toFloat()),
                    strokeWidth = if (major) strokeW * 0.13f else strokeW * 0.09f,
                    cap = StrokeCap.Round,
                )
            }

            // needle
            val needleAng = (START_ANGLE + SWEEP_ANGLE * shown) * (PI / 180.0)
            val needleLen = arcR * 0.80f
            val tip = Offset(c.x + (needleLen * cos(needleAng)).toFloat(), c.y + (needleLen * sin(needleAng)).toFloat())
            drawLine(p.accent.copy(alpha = 0.25f), c, tip, strokeWidth = strokeW * 0.55f, cap = StrokeCap.Round)
            drawLine(p.textPrimary, c, tip, strokeWidth = strokeW * 0.2f, cap = StrokeCap.Round)
            drawCircle(p.accent.copy(alpha = 0.25f), radius = strokeW * 0.95f, center = c)
            drawCircle(p.accent, radius = strokeW * 0.5f, center = c)
            drawCircle(p.background, radius = strokeW * 0.2f, center = c)
        }

        // scale labels (placed with composables so no text-measuring APIs are needed)
        val side = minOf(sizeDp.value, sizeDp.value / 1.08f)
        val arcR = side / 2f - side * 0.065f * 1.4f
        val labelR = arcR - side * 0.065f * 2.55f
        GAUGE_LABELS.forEach { (idx, label) ->
            val f = idx / (GAUGE_STOPS.size - 1).toFloat()
            val ang = (START_ANGLE + SWEEP_ANGLE * f) * (PI / 180.0)
            val dx = (labelR * cos(ang)).toFloat()
            val dy = (labelR * sin(ang)).toFloat()
            Box(Modifier.offset(x = dx.dp, y = dy.dp).width(30.dp), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        Box(Modifier.align(Alignment.Center).offset(y = sizeDp * 0.16f), contentAlignment = Alignment.Center, content = center)
    }
}
