package com.omnidex.app.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.ui.theme.OmniDexTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * App-wide motion language. Every duration is multiplied by the user's
 * "Animation speed" setting so the whole interface can be slowed down for
 * comfort or sped up for snappiness.
 */
val LocalMotionScale = staticCompositionLocalOf { 1f }

/**
 * Haptic-tap preference on its own so every clickable in the app does not have
 * to subscribe to the whole settings object.
 */
val LocalTactileTaps = staticCompositionLocalOf { true }

object Motion {
    const val TAP = 130
    const val FAST = 180
    const val BASE = 260
    const val SLOW = 420
    const val ENTER = 320

    /** Bouncy, short spring used for taps on pills, rows and buttons. */
    fun <T> press(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> settle(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

@Composable
fun motionMs(base: Int): Int = (base * LocalMotionScale.current).roundToInt().coerceIn(1, 2400)

@Composable
fun <T> motionTween(
    base: Int = Motion.BASE,
    delayMs: Int = 0,
    easing: androidx.compose.animation.core.Easing = FastOutSlowInEasing
): androidx.compose.animation.core.TweenSpec<T> = tween(
    durationMillis = motionMs(base),
    delayMillis = (delayMs * LocalMotionScale.current).roundToInt(),
    easing = easing
)

/**
 * Clickable with a spring press compression and no ripple flash. Used by every
 * interactive slab, pill and icon button so touch feedback feels physical.
 */
@Composable
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    haptic: Boolean = LocalTactileTaps.current,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = Motion.press(),
        label = "tactile-scale"
    )
    val haptics = LocalHapticFeedback.current
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled
        ) {
            if (haptic) runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            onClick()
        }
}

/**
 * Fades and lifts content in on first composition. [index] staggers a group of
 * cards without ever making the user wait long.
 */
@Composable
fun StaggeredAppear(
    index: Int = 0,
    key: Any? = null,
    enabled: Boolean = !OmniDexTheme.settings.reduceEffects,
    content: @Composable () -> Unit
) {
    var shown by remember(key) { mutableStateOf(false) }
    val staggerDelayMs = (index.coerceIn(0, 10) * 38L * LocalMotionScale.current).toLong()
    LaunchedEffect(key, staggerDelayMs) {
        if (!enabled) {
            shown = true
            return@LaunchedEffect
        }
        delay(staggerDelayMs)
        shown = true
    }
    val enter = fadeIn(tween(motionMs(Motion.BASE))) +
        slideInVertically(tween(motionMs(Motion.SLOW))) { height -> height / 7 } +
        scaleIn(tween(motionMs(Motion.SLOW)), initialScale = 0.96f)
    AnimatedVisibility(
        visible = shown || !enabled,
        enter = enter
    ) {
        content()
    }
}

/** Integers that roll instead of jumping. */
@Composable
fun AnimatedCount(
    value: Int,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animated by animateIntAsState(
        targetValue = if (started) value else 0,
        animationSpec = tween(motionMs(650), easing = FastOutSlowInEasing),
        label = "count"
    )
    Text(text = animated.toString(), style = style, modifier = modifier)
}

/**
 * Smooth, gently overshooting progress value used by rings, bars and meters.
 */
@Composable
fun animatedProgress(progress: Float, durationMs: Int = 700): Float {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val value by animateFloatAsState(
        targetValue = if (started) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(motionMs(durationMs), easing = FastOutSlowInEasing),
        label = "progress"
    )
    return value
}

/** Circular gauge with an animated sweep and optional centre content. */
@Composable
fun AnimatedProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    stroke: Dp = 9.dp,
    color: Color = OmniDexTheme.colors.accent,
    track: Color = OmniDexTheme.colors.trackOff.copy(alpha = 0.35f),
    content: @Composable BoxScope.() -> Unit = {}
) {
    val animated = animatedProgress(progress, 900)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(
                    this.size.width - strokePx,
                    this.size.height - strokePx
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(color.copy(alpha = 0.55f), color, color.copy(alpha = 0.85f))
                ),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(
                    this.size.width - strokePx,
                    this.size.height - strokePx
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

/** A check mark that draws itself when [visible] flips to true. */
@Composable
fun AnimatedCheck(
    visible: Boolean,
    modifier: Modifier = Modifier,
    color: Color = OmniDexTheme.colors.accent,
    strokeWidth: Dp = 2.dp
) {
    val progress = remember { Animatable(0f) }
    val drawMs = motionMs(360)
    LaunchedEffect(visible) {
        if (visible) progress.animateTo(1f, tween(drawMs, easing = FastOutSlowInEasing))
        else progress.snapTo(0f)
    }
    Canvas(modifier.size(18.dp)) {
        if (progress.value <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.55f)
            lineTo(w * 0.42f, h * 0.78f)
            lineTo(w * 0.84f, h * 0.24f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
            alpha = progress.value
        )
    }
}

/**
 * Reveals a secret by resolving scrambled glyphs left to right. The plaintext
 * only exists in memory while it is displayed.
 */
@Composable
fun rememberScrambledReveal(value: String, revealed: Boolean): String {
    val progress = remember { Animatable(0f) }
    val resolveMs = motionMs(460)
    LaunchedEffect(revealed, value) {
        if (!revealed) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, tween(resolveMs, easing = LinearEasing))
        progress.snapTo(1f)
    }
    if (!revealed || value.isEmpty()) return ""
    if (progress.value >= 1f) return value
    val glyphs = "▓▒░#@%&*+=?"
    val resolved = (value.length * progress.value).roundToInt()
    val builder = StringBuilder(value.length)
    value.forEachIndexed { index, char ->
        val position = index + 1
        when {
            position <= resolved -> builder.append(char)
            char == '\n' || char == ' ' -> builder.append(char)
            else -> builder.append(glyphs[(index * 7 + resolved) % glyphs.length])
        }
    }
    return builder.toString()
}

/** Robolectric/CI hosts cannot advance endless frame clocks; keep them static. */
private fun isTestHost(): Boolean =
    android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        android.os.Build.PRODUCT.contains("robolectric", ignoreCase = true)

@Composable
fun endlessMotionEnabled(enabled: Boolean = true): Boolean =
    enabled && !OmniDexTheme.settings.reduceEffects && !isTestHost()

/**
 * Slowly drifting ambient blobs for [AppBackground]. Two offset sine waves keep
 * large surfaces alive without being distracting.
 */
@Composable
fun rememberBloomMotion(enabled: Boolean): Triple<Float, Float, Float> {
    if (!endlessMotionEnabled(enabled)) return Triple(0f, 0f, 1f)
    val transition = rememberInfiniteTransition(label = "bloom")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16_000, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "bloom-x"
    )
    val y by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(21_000, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "bloom-y"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(9_000, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "bloom-pulse"
    )
    return Triple(x, y, pulse)
}

inline fun bloomOffset(amount: Float, phase: Float): Float =
    (sin((amount * 2 * Math.PI + phase * 2 * Math.PI).toDouble()) * 24f).toFloat()

inline fun bloomScale(amount: Float, phase: Float): Float =
    (1f + 0.06f * sin((amount * 2 * Math.PI + phase).toDouble())).toFloat()

/**
 * Countdown that ticks once a second. Returns remaining milliseconds.
 */
@Composable
fun rememberTicker(until: Long): Long {
    var now by remember(until) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= until) break
            delay(1000)
        }
        now = System.currentTimeMillis()
    }
    return (until - now).coerceAtLeast(0L)
}

/** Thin capsule gauge for countdowns and category share. */
@Composable
fun CapsuleGauge(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    color: Color = OmniDexTheme.colors.accent,
    track: Color = OmniDexTheme.colors.trackOff.copy(alpha = 0.35f)
) {
    val animated = animatedProgress(fraction, 800)
    Canvas(
        modifier
            .clip(CircleShape)
            .background(track)
    ) {
        val w = size.width * animated
        if (w <= 0f) return@Canvas
        drawRoundRect(
            color = color,
            size = androidx.compose.ui.geometry.Size(w, size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
        )
    }
}

/** Soft looping glow used for canary rows and the biometric glyph. */
@Composable
fun pulseAlpha(reduceEffects: Boolean, color: Color): Color {
    if (!endlessMotionEnabled(!reduceEffects)) return color
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pulse-alpha"
    )
    return color.copy(alpha = alpha)
}

/** Shakes content when [trigger] changes (bad password, failed scan). */
@Composable
fun Modifier.shake(trigger: Any?, enabled: Boolean = true): Modifier {
    val offset = remember { Animatable(0f) }
    val shakeMs = motionMs(420)
    LaunchedEffect(trigger) {
        if (!enabled || trigger == null) return@LaunchedEffect
        offset.snapTo(0f)
        offset.animateTo(0f, keyframes {
            durationMillis = shakeMs
            0f at 0
            14f at 60
            -12f at 120
            9f at 180
            -6f at 240
            3f at 300
            0f at 380
        })
    }
    return this.graphicsLayer { translationX = offset.value }
}

/** Small helper for staggered delays inside non-lazy columns. */
@Composable
fun staggerDelay(index: Int): Int = (index.coerceIn(0, 8) * 40 * LocalMotionScale.current).roundToInt()

/** Animated gradient wash used while a scan is running. */
@Composable
fun shimmerBrush(color: Color): Brush {
    if (!endlessMotionEnabled()) {
        return Brush.linearGradient(listOf(color.copy(alpha = 0.16f), color.copy(alpha = 0.16f)))
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmer-x"
    )
    return Brush.linearGradient(
        colors = listOf(
            color.copy(alpha = 0.08f),
            color.copy(alpha = 0.32f),
            color.copy(alpha = 0.08f)
        ),
        start = Offset(x * 600f, 0f),
        end = Offset(x * 600f + 260f, 260f)
    )
}

/** Gentle breathing scale for hero glyphs. */
@Composable
fun Modifier.breathing(enabled: Boolean = true, amplitude: Float = 0.035f): Modifier {
    if (!endlessMotionEnabled(enabled)) return this
    val transition = rememberInfiniteTransition(label = "breathe")
    val scale by transition.animateFloat(
        initialValue = 1f - amplitude,
        targetValue = 1f + amplitude,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "breathe-scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Rotating halo for the unlock glyph and the scan button. */
@Composable
fun rotatingAngle(enabled: Boolean, durationMs: Int = 6000): Float {
    if (!endlessMotionEnabled(enabled)) return 0f
    val transition = rememberInfiniteTransition(label = "rotate")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMs, easing = LinearEasing)),
        label = "rotate-angle"
    )
    return angle
}

/** Animated "Copied" chip that briefly replaces a copy affordance. */
@Composable
fun CopyFeedbackChip(
    visible: Boolean,
    modifier: Modifier = Modifier,
    color: Color = OmniDexTheme.colors.accent
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(motionMs(Motion.TAP))) + scaleIn(tween(motionMs(Motion.BASE)), initialScale = 0.6f),
        exit = androidx.compose.animation.fadeOut(tween(motionMs(140))) +
            androidx.compose.animation.scaleOut(tween(motionMs(160)), targetScale = 0.7f)
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedCheck(visible = visible, color = color, strokeWidth = 1.6.dp)
                androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                Text("Copied", color = color, fontSize = 10.sp)
            }
        }
    }
}

/** Convenience alias so screens can read the current reduce-effects preference. */
@Composable
fun motionEnabled(): Boolean = !OmniDexTheme.settings.reduceEffects

private fun sinWithPhase(amount: Float, phase: Float): Float =
    sin((amount * 2 * Math.PI + phase * 2 * Math.PI).toDouble()).toFloat()

/** Unused helper kept out of the public surface. */
@Suppress("unused")
private fun cosWithPhase(amount: Float, phase: Float): Float =
    cos((amount * 2 * Math.PI + phase * 2 * Math.PI).toDouble()).toFloat()
