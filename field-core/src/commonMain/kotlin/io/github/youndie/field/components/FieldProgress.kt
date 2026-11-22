package io.github.youndie.field.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import io.github.youndie.field.shape.FieldShapeKind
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

/**
 * The ring's light: a source the ring's size, centred on it, at 0.6 — the prototype's `add('s', R - 20, g.progY - 7,
 * 18, 18, 9, { e: 0.6 })` round its ring of radius 9; the page's light mask lies round the whole ring.
 */
private const val RING_LIGHT = 0.6f

/** One period of the medium's pulse, s: an indeterminate indicator's and the loading indicator's beat. */
private val PERIOD_S = FieldTokens.Medium.PULSE_PERIOD_MS / 1000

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
    val moving = running && !FieldTheme.reducedMotion
    // Phase 0 from the composition that starts the motion: left null until the effect's first frames, the indicator
    // stood two frames in its still pose and then jumped to its first (B-89 F-progress-01).
    var phase by remember(moving, host) { mutableStateOf<Float?>(0f) }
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
                    at()?.let { host?.emit(FieldEvent.Pulse, it.x.toDouble(), it.y.toDouble()) }
                }
            }
        }
    }
    return if (moving) phase else null
}

/**
 * A linear progress indicator (B-22): a 2 dp line, a 4 dp fill of the accent at [progress], its last 8 dp a light
 * source. `null` [progress] is indeterminate: a segment of 32 % of the track runs along it once every 1.2 s with a
 * `medium.pulse` each time (designed here); under reduced motion it stands where the page draws it.
 */
@Composable
public fun FieldLinearProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val host = LocalFieldHost.current
    val phase =
        pulsePhase(progress == null) {
            coordinates?.let { c -> host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f)) }
        }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .onPlaced { coordinates = it }
            .semantics {
                // Unknown is still progress to a reader: indeterminate, not nothing (B-89 F-progress-05).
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
        val (from, width) =
            if (progress != null) {
                0.dp to lw * progress.fraction()
            } else {
                // From before the track's start to past its end, so the segment enters and leaves whole.
                val seg = lw * SEGMENT
                // Still, it stands where the page draws it: from 32 % of the track.
                (if (phase == null) lw * SEGMENT else -seg + (lw + seg) * phase) to seg
            }
        val left = max(from.value, 0f).dp
        val right = min((from + width).value, lw.value).dp
        if (right - left > 0.004.dp && progress == null) {
            // The running segment is a source as a whole: the page's light mask lies round all of it, where the 60 %
            // bar's lies round its head alone. Before B-89 it carried the fill's 8 dp head.
            Box(
                Modifier
                    .offset(x = left)
                    .size(right - left, 4.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f),
            )
        } else if (right - left > 0.004.dp && progress != null && progress.fraction() > SHOWN) {
            Box(
                Modifier
                    .offset(x = left)
                    .size(right - left, 4.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp),
            )
            val head = min(HEAD.toFloat(), (right - left).value).dp
            Box(
                Modifier
                    .offset(x = right - head)
                    .size(head, 4.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f),
            )
        }
    }
}

/**
 * A circular progress indicator (B-22): a ring of 32 drawn in a 2 dp line, an arc of the accent 4 dp wide from the
 * top clockwise to [progress], the ring a light source at 0.6. `null` is indeterminate: a third of the ring turns once
 * every 1.2 s with a `medium.pulse` each turn (designed here); still under reduced motion.
 */
@Composable
public fun FieldCircularProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = FieldTheme.colors
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val host = LocalFieldHost.current
    val phase =
        pulsePhase(progress == null) {
            coordinates?.let { c -> host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f)) }
        }
    val sweep = (progress ?: (1f / 3)).fraction()
    val start = if (progress == null) (phase ?: 0f) * 360f else 0f
    Box(
        modifier
            .size(RING.dp)
            .onPlaced { coordinates = it }
            .semantics {
                progressBarRangeInfo =
                    if (progress != null) ProgressBarRangeInfo(sweep, 0f..1f) else ProgressBarRangeInfo.Indeterminate
            },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension / 2
            drawCircle(colors.line, r, style = Stroke(RING_TRACK.dp.toPx()))
            if (sweep > SHOWN) {
                drawArc(
                    colors.accent,
                    -90f + start,
                    360f * sweep,
                    false,
                    Offset.Zero,
                    Size(2 * r, 2 * r),
                    style = Stroke(RING_ARC.dp.toPx()),
                )
            }
        }
        // The ring lights its neighbours: a source that draws nothing, the ring's size, standing while the arc turns.
        // Before B-89 it was 8 dp at the arc's end at 1, lighting one point of the ring, and orbiting it.
        if (sweep > SHOWN) {
            Box(
                Modifier
                    .matchParentSize()
                    .fieldShape(FieldShapeKind.Source, radius = (RING / 2).dp, emission = RING_LIGHT),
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
