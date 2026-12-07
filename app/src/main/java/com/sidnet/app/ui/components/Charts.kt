package com.sidnet.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.sid

/**
 * Line chart with a draw-in animation. `null` values are gaps (for example lost packets) and are
 * marked with a small red tick at the bottom. Set [animate] to false for live, constantly changing data.
 */
@Composable
fun LineChart(
    values: List<Float?>,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    color: Color = MaterialTheme.sid.accent,
    secondary: List<Float?>? = null,
    secondaryColor: Color = MaterialTheme.sid.textSecondary,
    animate: Boolean = true,
    yMax: Float? = null,
    yMin: Float = 0f,
    unit: String = "",
    emptyText: String = "No data yet",
) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val doAnimate = animate && !motion.reduced
    val progress = remember { Animatable(if (doAnimate) 0f else 1f) }
    LaunchedEffect(doAnimate) {
        if (doAnimate) progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) else progress.snapTo(1f)
    }

    val real = values.filterNotNull() + (secondary?.filterNotNull() ?: emptyList())
    if (real.isEmpty()) {
        Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.Center, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        return
    }
    val top = (yMax ?: (real.max() * 1.15f)).coerceAtLeast(yMin + 1e-3f)
    val lossColor = p.bad

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "max ${String.format(java.util.Locale.US, "%.0f", top)}$unit",
                style = MaterialTheme.typography.labelSmall, color = p.textSecondary.copy(alpha = 0.7f),
            )
        }
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val w = size.width
            val h = size.height
            // grid
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(p.stroke.copy(alpha = 0.7f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            val n = maxOf(values.size, secondary?.size ?: 0)
            fun px(i: Int): Float = if (n <= 1) w / 2f else w * i / (n - 1).toFloat()
            fun py(v: Float): Float = h - ((v - yMin) / (top - yMin)).coerceIn(0f, 1f) * h * 0.96f - h * 0.02f

            clipRect(0f, -20f, w * progress.value + 2f, h + 20f) {
                if (secondary != null) drawSeries(secondary, secondaryColor, false, ::px, ::py, h)
                drawSeries(values, color, true, ::px, ::py, h)
                // lost samples
                values.forEachIndexed { i, v ->
                    if (v == null) drawLine(lossColor, Offset(px(i), h), Offset(px(i), h - 12.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            // end-point marker
            if (progress.value > 0.97f) {
                val lastIdx = values.indexOfLast { it != null }
                if (lastIdx >= 0) {
                    val c = Offset(px(lastIdx), py(values[lastIdx]!!))
                    drawCircle(color.copy(alpha = 0.25f), 9.dp.toPx(), c)
                    drawCircle(color, 4.dp.toPx(), c)
                }
            }
        }
    }
}

private fun DrawScope.drawSeries(
    data: List<Float?>,
    color: Color,
    fill: Boolean,
    px: (Int) -> Float,
    py: (Float) -> Float,
    h: Float,
) {
    var start = -1
    fun flush(endExclusive: Int) {
        if (start < 0) return
        val count = endExclusive - start
        if (count == 1) {
            drawCircle(color, 3.dp.toPx(), Offset(px(start), py(data[start]!!)))
        } else if (count >= 2) {
            val line = Path()
            line.moveTo(px(start), py(data[start]!!))
            for (i in start + 1 until endExclusive) {
                val x0 = px(i - 1); val y0 = py(data[i - 1]!!)
                val x1 = px(i); val y1 = py(data[i]!!)
                val mx = (x0 + x1) / 2f
                line.cubicTo(mx, y0, mx, y1, x1, y1)
            }
            if (fill) {
                val area = Path()
                area.addPath(line)
                area.lineTo(px(endExclusive - 1), h)
                area.lineTo(px(start), h)
                area.close()
                drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.0f)), startY = 0f, endY = h))
            }
            drawPath(line, color.copy(alpha = 0.22f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        start = -1
    }
    data.forEachIndexed { i, v ->
        if (v == null) flush(i) else if (start < 0) start = i
    }
    flush(data.size)
}

/** Bars that grow in one after another. [values2] (optional) draws a second, thinner series. */
@Composable
fun BarChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    height: Dp = 130.dp,
    color: Color = MaterialTheme.sid.accent,
    values2: List<Float>? = null,
    color2: Color = MaterialTheme.sid.textSecondary,
    labels: List<String> = emptyList(),
    emptyText: String = "No data yet",
) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val progress = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(values.size) {
        if (motion.reduced) progress.snapTo(1f) else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }
    val maxV = maxOf(values.maxOrNull() ?: 0f, values2?.maxOrNull() ?: 0f)
    if (values.isEmpty() || maxV <= 0f) {
        Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.Center, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        return
    }
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size
            val slot = size.width / n
            val gap = slot * 0.28f
            val bw = (slot - gap).coerceAtLeast(2f)
            val bw2 = if (values2 != null) bw * 0.5f else 0f
            for (i in 0 until n) {
                val local = ((progress.value * (n + 3) - i) / 3f).coerceIn(0f, 1f)
                val x = i * slot + gap / 2f
                val hh = (values[i] / maxV) * size.height * 0.94f * local
                if (hh > 0.5f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.45f)), startY = size.height - hh, endY = size.height),
                        topLeft = Offset(x, size.height - hh),
                        size = Size(if (values2 != null) bw - bw2 else bw, hh),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
                if (values2 != null) {
                    val h2 = (values2[i] / maxV) * size.height * 0.94f * local
                    if (h2 > 0.5f) {
                        drawRoundRect(
                            color = color2.copy(alpha = 0.85f),
                            topLeft = Offset(x + bw - bw2, size.height - h2),
                            size = Size(bw2, h2),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                    }
                }
            }
            drawLine(p.stroke, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        }
        if (labels.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                val shown = if (labels.size <= 8) labels else listOf(labels.first(), labels[labels.size / 2], labels.last())
                shown.forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = p.textSecondary) }
            }
        }
    }
}
