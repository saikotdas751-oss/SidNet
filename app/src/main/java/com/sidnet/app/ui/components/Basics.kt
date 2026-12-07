package com.sidnet.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import com.sidnet.app.data.feedback.Haptic
import com.sidnet.app.data.feedback.Sfx
import com.sidnet.app.ui.theme.LocalFeedback
import com.sidnet.app.ui.theme.LocalMotion
import com.sidnet.app.ui.theme.Orbitron
import com.sidnet.app.ui.theme.sid
import kotlinx.coroutines.delay

// ───────────────────────── glow & press ─────────────────────────

/** Soft neon glow around a rounded box. Cheap: a few layered translucent rectangles, no blur. */
fun Modifier.neonGlow(color: Color, radius: Dp = 14.dp, corner: Dp = 22.dp, alpha: Float = 0.30f): Modifier =
    drawBehind {
        val r = radius.toPx()
        val c = corner.toPx()
        for (i in 4 downTo 1) {
            val e = r * i / 4f
            drawRoundRect(
                color = color.copy(alpha = alpha * 0.16f),
                topLeft = Offset(-e, -e),
                size = Size(size.width + 2 * e, size.height + 2 * e),
                cornerRadius = CornerRadius(c + e),
            )
        }
    }

/** Press-scale micro-interaction + optional click sound and haptic. */
@Composable
fun Modifier.pressable(
    enabled: Boolean = true,
    sfx: Sfx? = Sfx.CLICK,
    haptic: Haptic = Haptic.TICK,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val motion = LocalMotion.current
    val feedback = LocalFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduced) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "press",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = source, indication = null, enabled = enabled) {
            if (sfx != null) feedback?.tap(sfx, haptic)
            onClick()
        }
}

/** Fade + slide-up entrance, staggered by [index]. Plays once when the item first appears. */
@Composable
fun Modifier.entrance(index: Int = 0): Modifier {
    val motion = LocalMotion.current
    val progress = remember { Animatable(if (motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!motion.reduced) {
            delay((index * 70L).coerceAtMost(560L))
            progress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 32.dp.toPx()
    }
}

// ───────────────────────── cards ─────────────────────────

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    corner: Dp = 22.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = MaterialTheme.sid
    val shape = RoundedCornerShape(corner)
    var m = modifier
    if (glow) m = m.neonGlow(p.accent, 12.dp, corner, 0.32f)
    m = m
        .clip(shape)
        .background(Brush.verticalGradient(listOf(p.glassTop, p.glassBottom)))
        .border(
            1.dp,
            Brush.linearGradient(listOf(p.accent.copy(alpha = if (glow) 0.65f else 0.32f), p.stroke, p.accent.copy(alpha = 0.18f))),
            shape,
        )
    if (onClick != null) m = m.pressable(onClick = onClick)
    Column(modifier = m.padding(padding), content = content)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.sid.accent,
        letterSpacing = 2.sp,
        modifier = modifier.padding(start = 4.dp, top = 6.dp),
    )
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.sid.textSecondary) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = modifier)
}

// ───────────────────────── screen scaffold ─────────────────────────

@Composable
fun ScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButtonNeon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, sfx = Sfx.NAV)
                Spacer(Modifier.width(8.dp))
            } else {
                Spacer(Modifier.width(6.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.sid.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
        val body = if (scroll) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier.weight(1f)
        Column(
            modifier = body.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun IconButtonNeon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.sid.textPrimary,
    sfx: Sfx? = Sfx.CLICK,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.sid.surfaceHigh.copy(alpha = 0.8f))
            .border(1.dp, MaterialTheme.sid.stroke, CircleShape)
            .pressable(sfx = sfx, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

// ───────────────────────── buttons ─────────────────────────

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    filled: Boolean = true,
    pulse: Boolean = false,
    sfx: Sfx? = Sfx.CLICK,
    height: Dp = 54.dp,
    color: Color = MaterialTheme.sid.accent,
) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    val shape = RoundedCornerShape(height / 2)
    val glowAlpha = if (pulse && !motion.reduced) {
        val t = rememberInfiniteTransition(label = "btnGlow")
        t.animateFloat(0.25f, 0.6f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "ga").value
    } else 0.3f
    val bg = if (filled) Brush.horizontalGradient(listOf(color, p.accent2)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    val content = if (filled) Color.White else color
    Row(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.4f)
            .then(if (enabled && filled) Modifier.neonGlow(color, 14.dp, height / 2, glowAlpha * 1.6f) else Modifier)
            .clip(shape)
            .background(bg)
            .border(if (filled) 0.dp else 1.5.dp, color, shape)
            .pressable(enabled = enabled, sfx = sfx, haptic = Haptic.CLICK, onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            NeonChip(label, i == selected, enabled, { onSelect(i) }, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label -> NeonChip(label, i == selected, true, { onSelect(i) }) }
    }
}

@Composable
fun NeonChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = MaterialTheme.sid
    val bg by animateColorAsState(if (selected) p.accent else p.surfaceHigh.copy(alpha = 0.7f), tween(220), label = "chipBg")
    val fg by animateColorAsState(if (selected) Color.White else p.textSecondary, tween(220), label = "chipFg")
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) p.accent2 else p.stroke, RoundedCornerShape(50))
            .pressable(enabled = enabled, sfx = Sfx.TOGGLE, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

// ───────────────────────── toggle ─────────────────────────

@Composable
fun NeonSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val p = MaterialTheme.sid
    val feedback = LocalFeedback.current
    val motion = LocalMotion.current
    val x by animateFloatAsState(
        if (checked) 1f else 0f,
        if (motion.reduced) tween(0) else spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "switchX",
    )
    val track by animateColorAsState(if (checked) p.accent else p.surfaceHigh, tween(220), label = "switchTrack")
    Box(
        modifier = modifier
            .width(54.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .border(1.dp, if (checked) p.accent2 else p.stroke, RoundedCornerShape(50))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                feedback?.tap(Sfx.TOGGLE, Haptic.TICK)
                onChange(!checked)
            }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .graphicsLayer { translationX = x * 24.dp.toPx() }
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else p.textSecondary)
        )
    }
}

@Composable
fun SettingToggleRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.sid.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.sid.textPrimary)
            if (subtitle != null) Hint(subtitle)
        }
        Spacer(Modifier.width(10.dp))
        if (enabled) NeonSwitch(checked, onChange) else NeonSwitch(checked, {})
    }
}

// ───────────────────────── info rows & panels ─────────────────────────

@Composable
fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.sid.textPrimary, copy: Boolean = true) {
    val p = MaterialTheme.sid
    val clipboard = LocalClipboardManager.current
    val feedback = LocalFeedback.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(900)
            copied = false
        }
    }
    val shown = value ?: "Not available"
    val canCopy = copy && value != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (canCopy) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    clipboard.setText(AnnotatedString(shown))
                    feedback?.tap(Sfx.CLICK, Haptic.TICK)
                    copied = true
                } else Modifier
            )
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, modifier = Modifier.weight(0.42f))
        Spacer(Modifier.width(8.dp))
        Row(Modifier.weight(0.58f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (copied) "Copied" else shown,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = when {
                    copied -> p.accent
                    value == null -> p.textSecondary.copy(alpha = 0.6f)
                    else -> valueColor
                },
                textAlign = TextAlign.End,
            )
            if (canCopy && !copied) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.ContentCopy, null, tint = p.textSecondary.copy(alpha = 0.45f), modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.sid.stroke.copy(alpha = 0.6f)))
}

@Composable
fun ExpandableCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = MaterialTheme.sid
    val motion = LocalMotion.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, if (motion.reduced) tween(0) else tween(300), label = "chev")
    GlassCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .pressable(sfx = Sfx.TOGGLE) { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = p.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                if (subtitle != null) Hint(subtitle)
            }
            Icon(Icons.Rounded.ExpandMore, null, tint = p.textSecondary, modifier = Modifier.rotate(rotation))
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (motion.reduced) fadeIn(tween(0)) else expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = if (motion.reduced) fadeOut(tween(0)) else shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                Divider()
                Spacer(Modifier.height(4.dp))
                content()
            }
        }
    }
}

// ───────────────────────── text ─────────────────────────

/** Number that counts smoothly toward its target value (used for speeds and ping). */
@Composable
fun CountUpText(
    value: Double?,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineMedium,
    color: Color = MaterialTheme.sid.textPrimary,
    format: (Double) -> String = { com.sidnet.app.ui.util.fmtMbps(it) },
    placeholder: String = "--",
) {
    val motion = LocalMotion.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) {
        if (value != null) {
            if (motion.reduced) anim.snapTo(value.toFloat()) else anim.animateTo(value.toFloat(), tween(450, easing = FastOutSlowInEasing))
        } else {
            anim.snapTo(0f)
        }
    }
    Text(
        text = if (value == null) placeholder else format(anim.value.toDouble()),
        style = style,
        color = color,
        modifier = modifier,
        maxLines = 1,
    )
}

@Composable
fun MetricTile(
    icon: ImageVector,
    label: String,
    value: Double?,
    unit: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.sid.accent,
    format: (Double) -> String = { com.sidnet.app.ui.util.fmtMbps(it) },
) {
    GlassCard(modifier = modifier, padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.sid.textSecondary, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            CountUpText(value, style = MaterialTheme.typography.headlineMedium, format = format)
            Spacer(Modifier.width(5.dp))
            Text(unit, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.sid.textSecondary, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

// ───────────────────────── loading ─────────────────────────

@Composable
fun LoadingDots(modifier: Modifier = Modifier, color: Color = MaterialTheme.sid.accent) {
    val t = rememberInfiniteTransition(label = "dots")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 3) {
            val s by t.animateFloat(
                0.5f, 1f,
                infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse, StartOffset(i * 160)),
                label = "dot$i",
            )
            Box(Modifier.size(8.dp).graphicsLayer { scaleX = s; scaleY = s; alpha = s }.clip(CircleShape).background(color))
        }
    }
}
