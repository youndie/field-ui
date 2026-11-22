package io.github.youndie.field.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** components.json `slider`: «ручка Ø 14, при захвате Ø 18», «ореол Ø 30, при захвате Ø 40». */
private const val KNOB = 14f
private const val KNOB_GRABBED = 18f
private const val HALO = 30f
private const val HALO_GRABBED = 40f

/** The grab tweens over 120 ms (the prototype's `tw('grab', …, 120)`); the light reaches 50 % further held. */
private const val GRAB_MS = 120
private const val GRAB_REACH = 0.5f

/** The prototype wakes the medium every 14 dp the knob travels. */
private const val WAKE_EVERY = 14f

/**
 * components.json `slider` since 2026-11-22: a stop is marked by a tick 1.5 × 6, «как у поля», in the accent
 * where the line is the accent and in the line's colour beyond; none when the stops are under 12 dp apart.
 */
private const val TICK_WIDTH = 1.5f
private const val TICK_HEIGHT = 6f
private const val TICK_RADIUS = 0.5f
private const val TICK_MIN_GAP = 12f

/** A key moves a knob by 1 % of the range, or one step; Page Up and Down by 10 % (designed here, research D14). */
private const val KEY_STEP = 0.01f
private const val PAGE_STEP = 0.1f

/**
 * A slider (B-40; components.json `slider`, the medium prototype's): a 2 dp line on a 48 dp target, the accent from
 * its start to the knob, a knob of 14 in the accent in a halo of 30 at 30 %, always a light source. Grabbed — by a
 * press anywhere on it — the knob grows to 18 and the halo to 40 over 120 ms and its light reaches 50 % further.
 * The value changes on release, where the press lifts, or once a drag passes the horizontal slop, from then on —
 * never on the press itself, so a scroll begun on the slider leaves it where it was (components.json `slider` since
 * 2026-11-21, B-66). Past the slop the knob catches the finger over `press.fade` (70 ms, smoothstep) and stays
 * under it from then on, at once under reduced motion (2026-11-22, B-97); the medium wakes every 14 dp the knob
 * travels. A stepped slider marks its stops with ticks of 1.5 × 6, where they stand 12 dp apart or more. The
 * keyboard moves it by 1 % (or a step), Page Up and Down by 10 %, Home and End to the ends; right to left the start
 * is at the right, for the pointer and the arrow keys as for the drawing. The knob keeps its size on a slider
 * narrower than its target and overflows it, as its halo overflows the line's ends.
 *
 * @param steps the number of stops between the ends; 0 is continuous
 */
@Composable
public fun FieldSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val span = valueRange.endInclusive - valueRange.start
    SliderImpl(
        listOf(((value - valueRange.start) / span).fraction()),
        { _, f -> onValueChange(valueRange.start + f * span) },
        modifier,
        enabled,
        valueRange,
        steps,
        onValueChangeFinished,
        range = false,
    )
}

/**
 * A range slider (B-40): two knobs on one line, the accent between them; a press grabs the nearer knob, and the
 * knobs do not pass each other. Where they met, the press takes the knob on its side, or the one its drag goes toward
 * (B-89). Each knob is focused and moved by the keyboard on its own.
 */
@Composable
public fun FieldRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val span = valueRange.endInclusive - valueRange.start
    val a = ((value.start - valueRange.start) / span).fraction()
    val b = ((value.endInclusive - valueRange.start) / span).fraction().coerceAtLeast(a)
    SliderImpl(
        listOf(a, b),
        { i, f ->
            val lo = if (i == 0) f.coerceAtMost(b) else a
            val hi = if (i == 1) f.coerceAtLeast(a) else b
            onValueChange((valueRange.start + lo * span)..(valueRange.start + hi * span))
        },
        modifier,
        enabled,
        valueRange,
        steps,
        onValueChangeFinished,
        range = true,
    )
}

/** [f] snapped to the nearest of [steps] stops between the ends. */
private fun snap(
    f: Float,
    steps: Int,
): Float {
    val c = f.coerceIn(0f, 1f)
    if (steps <= 0) return c
    val n = steps + 1
    return (c * n).roundToInt().toFloat() / n
}

@Composable
private fun SliderImpl(
    fractions: List<Float>,
    onChange: (index: Int, fraction: Float) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onFinished: (() -> Unit)?,
    range: Boolean,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val current by rememberUpdatedState(fractions)
    val change by rememberUpdatedState(onChange)
    val finished by rememberUpdatedState(onFinished)
    var grabbed by remember { mutableIntStateOf(-1) }
    var byPointer by remember { mutableStateOf(false) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val reducedNow by rememberUpdatedState(reduced)
    // Past the slop the grabbed knob is drawn from where it stood to the finger over `press.fade` (B-97): `caught`
    // runs 0 to 1, set to 0 in the pointer event that crosses the slop so not one frame draws the knob at the finger.
    var catching by remember { mutableIntStateOf(-1) }
    var catchFrom by remember { mutableFloatStateOf(0f) }
    var caught by remember { mutableFloatStateOf(1f) }
    var catches by remember { mutableIntStateOf(0) }
    LaunchedEffect(catches) {
        if (catches == 0) return@LaunchedEffect
        val spec = tween<Float>(FieldTokens.Motion.PRESS_FADE_MS.toInt(), easing = SmoothstepEasing)
        animate(0f, 1f, animationSpec = spec) { v, _ -> caught = v }
    }
    val sources = remember(fractions.size) { List(fractions.size) { MutableInteractionSource() } }
    val target = touchMin()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(target)
            .onPlaced { coordinates = it }
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .pointerInput(enabled, steps, host, rtl) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    byPointer = true
                    val w = size.width.toFloat()
                    val cy = size.height / 2f

                    // Distances from the start, which right to left is at the right as the drawing has it (B-89).
                    fun along(x: Float) = if (rtl) w - x else x

                    // Where the grabbed knob was sent last: the values reach `current` only at the next composition,
                    // after the release (B-89). A range's knob stops at the other, which this gesture does not move.
                    var landed = Float.NaN

                    fun send(
                        k: Int,
                        f: Float,
                    ) {
                        change(k, f)
                        landed =
                            when {
                                current.size < 2 -> f
                                k == 0 -> f.coerceAtMost(current[1])
                                else -> f.coerceAtLeast(current[0])
                            }
                    }

                    fun knobAt(k: Int) = Offset(along((if (landed.isNaN()) current[k] else landed) * w), cy)

                    fun inHost(p: Offset) = coordinates?.let { c -> host?.positionOf(c, p) }
                    // The press grabs the nearer knob and sends the tap where it lands, but moves no value: that
                    // waits for the release or the horizontal slop (B-66; the prototype's `onDown` moved it at once).
                    val pressed = along(down.position.x)
                    var k = current.indices.minBy { abs(current[it] * w - pressed) }
                    // Knobs that met stand as one: the press takes the one on its side, or, pressed right on them,
                    // the one its drag goes toward; the other could not pass and would not move (B-89).
                    val met = current.size == 2 && current[1] - current[0] <= 0f
                    val at = current[0] * w
                    var sided = !met || pressed != at
                    if (met) k = if (pressed > at) 1 else 0
                    grabbed = k
                    var woke = pressed
                    inHost(Offset(down.position.x, cy))?.let {
                        host?.emit(FieldEvent.Tap, it.x.toDouble(), it.y.toDouble(), fieldLayer)
                    }

                    var crossed = false

                    fun follow(c: PointerInputChange) {
                        c.consume()
                        val to = along(c.position.x)
                        if (!sided && to != at) {
                            sided = true
                            k = if (to > at) 1 else 0
                            grabbed = k
                        }
                        if (!crossed) {
                            // The slop is crossed: the knob leaves where it stood and catches the finger (B-97).
                            crossed = true
                            if (!reducedNow) {
                                catchFrom = current[k]
                                catching = k
                                caught = 0f
                                catches++
                            }
                        }
                        val f = snap(to / w, steps)
                        send(k, f)
                        val x = f * w
                        if (abs(x - woke) / density > WAKE_EVERY) {
                            woke = x
                            inHost(Offset(along(x), cy))?.let {
                                host?.emit(FieldEvent.Wake, it.x.toDouble(), it.y.toDouble(), fieldLayer)
                            }
                        }
                    }
                    val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> follow(c) }
                    if (slop != null) {
                        horizontalDrag(slop.id) { follow(it) }
                    } else {
                        // No drag: a press lifted where it was sets the value there; one another gesture took (a
                        // scroll) changes nothing.
                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                        if (up != null && up.changedToUpIgnoreConsumed() && !up.isConsumed) {
                            up.consume()
                            send(k, snap(along(up.position.x) / w, steps))
                        }
                    }
                    inHost(
                        knobAt(k),
                    )?.let { host?.emit(FieldEvent.Release, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
                    grabbed = -1
                    finished?.invoke()
                }
            },
    ) {
        val w = maxWidth
        val cy = target / 2
        val line = FieldTokens.Shape.LINE.dp
        // Where each knob is drawn: at its value, but for the one catching the finger after the slop (B-97).
        val drawn =
            fractions.mapIndexed { i, f ->
                if (i == catching && caught < 1f) catchFrom + (f - catchFrom) * caught else f
            }

        @Composable
        fun segment(
            from: Float,
            to: Float,
            kind: FieldShapeKind,
        ) {
            if (to - from <= 0.0001f) return
            Box(
                Modifier
                    .offset(x = w * from, y = cy - line / 2)
                    .size(w * (to - from), line)
                    .fieldShape(kind, radius = 1.dp, color = if (enabled) null else colors.disabled),
            )
        }
        if (!enabled) {
            segment(0f, 1f, FieldShapeKind.Line)
        } else if (range) {
            segment(0f, drawn[0], FieldShapeKind.Line)
            segment(drawn[1], 1f, FieldShapeKind.Line)
            segment(drawn[0], drawn[1], FieldShapeKind.Accent)
        } else {
            // The prototype's order: the line from the knob on, the accent up to it.
            segment(drawn[0], 1f, FieldShapeKind.Line)
            segment(0f, drawn[0], FieldShapeKind.Accent)
        }
        // The stops' ticks, over the line and under the knobs, as the Selection page draws them (B-97).
        if (steps > 0 && w / (steps + 1) >= TICK_MIN_GAP.dp) {
            val lit = if (range) drawn[0]..drawn[1] else 0f..drawn[0]
            // A tick is 1.5 wide, so its node is 2, at a whole dp, and the primitive stands at its fraction inside
            // (as the text field's ticks).
            val tick = DpSize(TICK_WIDTH.dp, TICK_HEIGHT.dp)
            for (n in 0..steps + 1) {
                val at = n.toFloat() / (steps + 1)
                val exact = (w * at).value - TICK_WIDTH / 2
                val whole = floor(exact)
                Box(
                    Modifier
                        .offset(x = whole.dp, y = cy - (TICK_HEIGHT / 2).dp)
                        .size(ceil(TICK_WIDTH).dp, TICK_HEIGHT.dp)
                        .fieldShape(
                            if (enabled && at in lit) FieldShapeKind.Accent else FieldShapeKind.Line,
                            radius = TICK_RADIUS.dp,
                            color = if (enabled) null else colors.disabled,
                            shift = DpOffset((exact - whole).dp, 0.dp),
                            exactSize = tick,
                        ),
                )
            }
        }
        fractions.forEachIndexed { i, f ->
            val grab by animateFloatAsState(
                if (grabbed == i) 1f else 0f,
                tween(if (reduced) 0 else GRAB_MS, easing = SmoothstepEasing),
                label = "grab",
            )
            val focused by sources[i].collectIsFocusedAsState()
            val span = valueRange.endInclusive - valueRange.start
            val step = if (steps > 0) 1f / (steps + 1) else KEY_STEP
            Box(
                Modifier
                    .offset(x = w * drawn[i] - target / 2)
                    // The target overflows a slider narrower than itself rather than squeezing the knob (B-89).
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .size(target)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(valueRange.start + f * span, valueRange, steps)
                        if (!enabled) disabled()
                        setProgress { v ->
                            change(i, snap((v - valueRange.start) / span, steps))
                            true
                        }
                    }.onKeyEvent { e ->
                        if (!enabled || e.type != KeyEventType.KeyDown) return@onKeyEvent false
                        byPointer = false
                        val to =
                            when (e.key) {
                                Key.DirectionUp -> f + step

                                Key.DirectionDown -> f - step

                                // Right to left the end is at the left (B-89), as Material's slider has it.
                                Key.DirectionRight -> if (rtl) f - step else f + step

                                Key.DirectionLeft -> if (rtl) f + step else f - step

                                Key.PageUp -> f + PAGE_STEP

                                Key.PageDown -> f - PAGE_STEP

                                Key.MoveHome -> 0f

                                Key.MoveEnd -> 1f

                                else -> return@onKeyEvent false
                            }
                        change(i, snap(to, steps))
                        finished?.invoke()
                        true
                    }.focusable(enabled, sources[i]),
                contentAlignment = Alignment.Center,
            ) {
                if (enabled) {
                    val halo = HALO + (HALO_GRABBED - HALO) * grab
                    Box(Modifier.size(halo.dp).fieldShape(FieldShapeKind.AccentHalf, radius = (halo / 2).dp))
                }
                val knob = KNOB + (KNOB_GRABBED - KNOB) * grab
                Box(
                    Modifier
                        .size(knob.dp)
                        .fieldFocusRing(focused && enabled && !byPointer, (knob / 2).dp, colors.focus)
                        .fieldShape(
                            FieldShapeKind.Accent,
                            radius = (knob / 2).dp,
                            emission = if (enabled) 1f else 0f,
                            color = if (enabled) null else colors.disabled,
                            lightRadius = 1f + GRAB_REACH * grab,
                        ),
                )
            }
        }
    }
}

@Composable
private fun touchMin(): Dp = FieldTokens.Shape.TOUCH_MIN.dp
