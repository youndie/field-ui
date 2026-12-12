package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/*
 * The progress indicators and the loading indicator (components.json `progress`, `loading-indicator`), as the
 * Communication page draws them and the prototype's `scene` builds its bar: a 2 dp line for the track, a 4 dp
 * accent fill whose last 8 dp are a light source («голова заполнения светит»), a ring of 32 with a 4 dp arc.
 */

/** The fill's glowing head (the prototype's `add('a', …, Math.min(8, pw), 4, 1, { e: 1 })`). */
private const val HEAD = 8

/** The indeterminate segment: 32 % of the track, where the page draws it (designed here, research D14). */
private const val SEGMENT = 0.32f

/**
 * The least share drawn: at or below it the prototype draws no fill, no arc and no source (`if (s.prog > 0.004)`). The
 * bar tested its width in dp instead until B-89, and a progress of 0.003 drew a 1 dp sliver with a whole cloud of light.
 */
private const val SHOWN = 0.004f

private const val RING = 32
private const val RING_TRACK = 2f
private const val RING_ARC = 4f

/** The indeterminate ring's arc: a third of the ring. */
private const val RING_SPIN = 1f / 3

/**
 * The ring's light: a source the ring's size, centred on it, at 0.6 — the prototype's `add('s', R - 20, g.progY - 7,
 * 18, 18, 9, { e: 0.6 })` round its ring of radius 9; the page's light mask lies round the whole ring.
 */
private const val RING_LIGHT = 0.6f

/** One period of the medium's pulse, s: an indeterminate indicator's and the loading indicator's beat. */
private val PERIOD_S = FieldTokens.Medium.PULSE_PERIOD_MS / 1000

/** A new value is reached over `motion.value.change`, smoothstep (the designer's answer 21, 2026-11-22; B-101). */
private const val VALUE_MS = FieldTokens.Motion.VALUE_CHANGE_MS

/** A switch between a value and indeterminate cross-fades over `motion.overlay.fade` (answer 21; B-101). */
private const val FADE_MS = FieldTokens.Motion.OVERLAY_FADE_MS.toInt()

/**
 * The share a determinate indicator draws, running to each new value over [VALUE_MS] (B-101). Every change runs on
 * its own smoothstep from the frame after it was given, and the runs add up: a single jump is the token's tween, a
 * value an app feeds every frame (a download) is followed about half the token behind instead of being restarted
 * from rest on every frame, and since the sum is a weighted mean of the values given, it never passes the newest nor
 * leaves 0..1 — no overshoot anywhere. Rejected: `animateFloatAsState`, whose tween restarts from rest on each new
 * target, so a fed bar crawls up to a second behind its value.
 */
@Stable
internal class ValueRun(
    start: Float,
) {
    private class Run(
        val by: Float,
        var at: Long,
    )

    /** The frame clock's time, the state every reader of [value] subscribes to. */
    var nowMs by mutableLongStateOf(0L)
        private set
    private var base = start
    private var target = start
    private val runs = ArrayList<Run>()

    /**
     * From composition: [to] is the share given now. Under [reduced] motion, or while the fill is [hidden] (a value
     * coming back from indeterminate), it is there at once; otherwise a run from where the fill stands starts with the
     * next frame, so this frame still draws the old share: no state is written here.
     */
    fun follow(
        to: Float,
        reduced: Boolean,
        hidden: Boolean,
    ) {
        if (reduced || hidden) {
            runs.clear()
            base = to
            target = to
            return
        }
        if (to == target) return
        runs += Run(to - target, PENDING)
        target = to
    }

    fun tick(now: Long) {
        nowMs = now
        for (r in runs) if (r.at == PENDING) r.at = now
        val it = runs.iterator()
        while (it.hasNext()) {
            val r = it.next()
            if (now - r.at >= VALUE_MS) {
                base += r.by
                it.remove()
            }
        }
    }

    /** The share drawn now. Reads [nowMs] before anything else, so a reader is always subscribed to the clock. */
    fun value(): Float {
        val now = nowMs
        var v = base
        for (r in runs) {
            val age = if (r.at == PENDING) 0f else ((now - r.at) / VALUE_MS).toFloat().coerceIn(0f, 1f)
            v += r.by * SmoothstepEasing.transform(age)
        }
        return v.coerceIn(0f, 1f)
    }

    fun running(): Boolean = runs.isNotEmpty()
}

private const val PENDING = -1L

/**
 * A determinate indicator's share as drawn and the two looks' opacities, 0..1: the value's fill and the indeterminate
 * motion cross-fade over [FADE_MS] when [progress] turns from a value to `null` or back, and the fill runs to each new
 * value (B-101). All of it at once under reduced motion.
 */
@Composable
private fun progressLook(progress: Float?): ProgressLook {
    val reduced = FieldTheme.reducedMotion
    val valueOn = if (progress != null) 1f else 0f
    val fill by animateFloatAsState(valueOn, tween(FADE_MS, easing = SmoothstepEasing), label = "fill")
    val segment by animateFloatAsState(1f - valueOn, tween(FADE_MS, easing = SmoothstepEasing), label = "segment")
    val valueAlpha = if (reduced) valueOn else fill
    val run = remember { ValueRun(progress?.fraction() ?: 0f) }
    if (progress != null) run.follow(progress.fraction(), reduced, hidden = valueAlpha <= 0f)
    LaunchedEffect(progress, reduced) { while (run.running()) withFrameMillis { run.tick(it) } }
    return ProgressLook(run.value(), valueAlpha, if (reduced) 1f - valueOn else segment)
}

private class ProgressLook(
    /** The share the fill draws now, 0..1. */
    val share: Float,
    /** The value's fill, 1 shown. */
    val value: Float,
    /** The indeterminate motion, 1 shown. */
    val indeterminate: Float,
)

/**
 * The phase 0..1 of an indeterminate indicator on the frame clock, one period of `medium.pulse` long, with a pulse
 * sent through the field from [at] at the start of every period; `null` (no motion) under reduced motion or when
 * [running] is false.
 */
@Composable
internal fun pulsePhase(
    running: Boolean,
    at: () -> Offset?,
): Float? {
    val host = LocalFieldHost.current
    // The layer the indicator stands in (B-98): under a scrim only the overlay's own pulses enter the medium.
    val layer = LocalFieldLayer.current
    val moving = running && !FieldTheme.reducedMotion
    // Phase 0 from the composition that starts the motion: left null until the effect's first frames, the indicator
    // stood two frames in its still pose and then jumped to its first (B-89 F-progress-01).
    var phase by remember(moving, host) { mutableStateOf<Float?>(0f) }
    // The position asked at each pulse, of the latest composition: the loop outlives the lambda it started with.
    val currentAt by rememberUpdatedState(at)
    LaunchedEffect(moving, host) {
        if (!moving) return@LaunchedEffect
        var start = -1L
        var next = 0.0
        while (true) {
            withFrameMillis { now ->
                if (start < 0) start = now
                val el = (now - start) / 1000.0
                phase = ((el / PERIOD_S) % 1.0).toFloat()
                if (el >= next) {
                    next += PERIOD_S
                    currentAt()?.let { host?.emit(FieldEvent.Pulse, it.x.toDouble(), it.y.toDouble(), layer) }
                }
            }
        }
    }
    return if (moving) phase else null
}

/**
 * A linear progress indicator (B-22): a 2 dp line, a 4 dp fill of the accent at [progress], its last 8 dp a light
 * source. `null` [progress] is indeterminate: a segment of 32 % of the track runs along it once every 1.2 s with a
 * `medium.pulse` each time (designed here); under reduced motion it stands where the page draws it. A new value is
 * reached over `motion.value.change` (200 ms, smoothstep), and a switch between a value and `null` cross-fades the
 * fill and the segment over `motion.overlay.fade` (150 ms) — at once under reduced motion (B-101).
 */
@Composable
public fun FieldLinearProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val host = LocalFieldHost.current
    val look = progressLook(progress)
    val indeterminate by rememberUpdatedState(progress == null)
    // The segment runs while it is seen, fading out included, or it would stand at its still place as it fades; it
    // pulses only while the progress is indeterminate.
    val phase =
        pulsePhase(progress == null || look.indeterminate > 0f) {
            coordinates?.takeIf { indeterminate }?.let { c ->
                host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f))
            }
        }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .onPlaced { coordinates = it }
            .semantics {
                // Unknown is still progress to a reader: indeterminate, not nothing (B-89 F-progress-05). A reader
                // hears the value given, not the share the fill has run to.
                progressBarRangeInfo =
                    if (progress !=
                        null
                    ) {
                        ProgressBarRangeInfo(progress.fraction(), 0f..1f)
                    } else {
                        ProgressBarRangeInfo.Indeterminate
                    }
            },
    ) {
        val lw = maxWidth
        Box(
            Modifier
                .offset(y = 1.dp)
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Line, radius = 1.dp),
        )
        if (look.indeterminate > 0f) {
            // From before the track's start to past its end, so the segment enters and leaves whole.
            val seg = lw * SEGMENT
            // Still, it stands where the page draws it: from 32 % of the track.
            val from = if (phase == null) lw * SEGMENT else -seg + (lw + seg) * phase
            val left = max(from.value, 0f).dp
            val right = min((from + seg).value, lw.value).dp
            if (right - left > 0.004.dp) {
                // The running segment is a source as a whole: the page's light mask lies round all of it, where the
                // 60 % bar's lies round its head alone. Before B-89 it carried the fill's 8 dp head. Its light fades
                // with it, as the light does not read a shape's opacity.
                Box(
                    Modifier
                        .offset(x = left)
                        .size(right - left, 4.dp)
                        .fieldShape(
                            FieldShapeKind.Accent,
                            radius = 1.dp,
                            emission = look.indeterminate,
                            alpha = look.indeterminate,
                        ),
                )
            }
        }
        val width = lw * look.share
        if (look.value > 0f && look.share > SHOWN && width > 0.004.dp) {
            Box(
                Modifier
                    .size(width, 4.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, alpha = look.value),
            )
            val head = min(HEAD.toFloat(), width.value).dp
            Box(
                Modifier
                    .offset(x = width - head)
                    .size(head, 4.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = look.value, alpha = look.value),
            )
        }
    }
}

/**
 * A circular progress indicator (B-22): a ring of 32 drawn in a 2 dp line, an arc of the accent 4 dp wide from the
 * top clockwise to [progress], the ring a light source at 0.6. `null` is indeterminate: a third of the ring turns once
 * every 1.2 s with a `medium.pulse` each turn (designed here); still under reduced motion. A new value is reached over
 * `motion.value.change`, and a switch between a value and `null` cross-fades the two arcs over `motion.overlay.fade`
 * — at once under reduced motion (B-101).
 */
@Composable
public fun FieldCircularProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = FieldTheme.colors
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val host = LocalFieldHost.current
    val look = progressLook(progress)
    val indeterminate by rememberUpdatedState(progress == null)
    val phase =
        pulsePhase(progress == null || look.indeterminate > 0f) {
            coordinates?.takeIf { indeterminate }?.let { c ->
                host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f))
            }
        }
    val start = (phase ?: 0f) * 360f
    val valueShown = if (look.share > SHOWN) look.value else 0f
    Box(
        modifier
            .size(RING.dp)
            .onPlaced { coordinates = it }
            .semantics {
                progressBarRangeInfo =
                    if (progress != null) {
                        ProgressBarRangeInfo(progress.fraction(), 0f..1f)
                    } else {
                        ProgressBarRangeInfo.Indeterminate
                    }
            },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2
            drawCircle(colors.line, r, style = Stroke(RING_TRACK.dp.toPx()))
            if (valueShown > 0f) {
                drawArc(
                    colors.accent,
                    -90f,
                    360f * look.share,
                    false,
                    Offset.Zero,
                    Size(2 * r, 2 * r),
                    alpha = valueShown,
                    style = Stroke(RING_ARC.dp.toPx()),
                )
            }
            if (look.indeterminate > 0f) {
                drawArc(
                    colors.accent,
                    -90f + start,
                    360f * RING_SPIN,
                    false,
                    Offset.Zero,
                    Size(2 * r, 2 * r),
                    alpha = look.indeterminate,
                    style = Stroke(RING_ARC.dp.toPx()),
                )
            }
        }
        // The ring lights its neighbours: a source that draws nothing, the ring's size, standing while the arc turns.
        // Before B-89 it was 8 dp at the arc's end at 1, lighting one point of the ring, and orbiting it. Through a
        // cross-fade the two arcs' shares add up to one, so the light stands.
        val light = min(valueShown + look.indeterminate, 1f)
        if (light > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .fieldShape(FieldShapeKind.Source, radius = (RING / 2).dp, emission = RING_LIGHT * light),
            )
        }
    }
}

/**
 * The loading indicator (components.json `loading-indicator`): an accent dot of 12 in a halo of 24 at 30 %, breathing
 * to a dot of 16 in a halo of 36 at 18 % and back once every 1.2 s, a `medium.pulse` from it at each widest, a light
 * source all the while. Still, at its smallest, under reduced motion.
 */
@Composable
public fun FieldLoadingIndicator(modifier: Modifier = Modifier) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val host = LocalFieldHost.current
    val phase =
        pulsePhase(true) {
            coordinates?.let { c -> host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f)) }
        }
    // 0 at the smallest, 1 at the widest: a sine that starts at its widest with the pulse.
    val k = if (phase == null) 0f else (0.5f + 0.5f * cos(2 * PI.toFloat() * phase))
    LoadingDot(
        k,
        modifier
            .onPlaced { coordinates = it }
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    )
}

/** The loading indicator at breath [k], 0 smallest to 1 widest. */
@Composable
internal fun LoadingDot(
    k: Float,
    modifier: Modifier = Modifier,
) {
    val dot = 12f + 4f * k
    val halo = 24f + 12f * k
    // The page's halo is 30 % of the accent small and 18 % wide; the `h` kind draws the accent at 30 %.
    val haloAlpha = (0.3f - 0.12f * k) / 0.3f
    Box(modifier.size(36.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(halo.dp).fieldShape(FieldShapeKind.AccentHalf, radius = (halo / 2).dp, alpha = haloAlpha))
        Box(Modifier.size(dot.dp).fieldShape(FieldShapeKind.Accent, radius = (dot / 2).dp, emission = 0.6f))
    }
}

/**
 * A value an app computed, as a share of 0…1: clamped, and a NaN read as the range's start (B-60), which no
 * animation and no reader's range info would take.
 */
internal fun Float.fraction(): Float = if (isNaN()) 0f else coerceIn(0f, 1f)
