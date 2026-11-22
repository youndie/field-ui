package io.github.youndie.field.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/** components.json `pull-to-refresh`: «дуга Ø 18, линия 2 и 3.5», in the gap between the content and what is above. */
private const val ARC = 18f
private const val TRACK = 2f
private const val STROKE = 3.5f

/**
 * The threshold, chosen here (research D14, B-52; to be tried on a phone in B-57): the content armed at 56 dp of
 * pull, the pull half the finger's travel, at most 96; refreshing it stands 48 dp down (R4-Communication,
 * «Отпущено»), the arc at 0.8 turning once a `medium.pulse` period.
 */
private const val THRESHOLD = 56f
private const val RESISTANCE = 0.5f
private const val MAX_PULL = 96f
private const val HOLD = 48f
private const val SPIN_SWEEP = 0.8f

/** The pull wakes the medium every 14 dp, as a drag does (the swipe prototype's and the slider's `medium.wake`). */
private const val WAKE_EVERY = 14f

/**
 * Pull to refresh (B-24; components.json `pull-to-refresh`): pulled down at its top — by a finger or a mouse's drag —
 * the [content] follows at half the travel and an arc of 18 in the gap above it fills with the accent; let go past
 * 56 dp it calls [onRefresh] and stands 48 dp down, the arc turning with a `medium.pulse` each turn, until [refreshing]
 * is false, when it goes back up over `field.merge`. The pull wakes the medium every 14 dp. F5 and the screen reader's
 * [io.github.youndie.field.theme.FieldStrings.refresh] action refresh as well. Under reduced motion the content moves
 * without easing and the arc does not turn.
 *
 * A wheel's or a trackpad's scroll scrolls the content and never pulls: it has no letting go. Whether a scrolling
 * content stands at its top is read from the scrolls that pass through, a finger's or a wheel's; one scrolled only by
 * keys or by code is taken to stand where a scroll last left it.
 */
@Composable
public fun FieldPullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    // Read through state: the nested-scroll connection below is made once and outlives the composition that made
    // it, so reduced motion switched on later still reached a finger's release as easing (B-89).
    val reduced by rememberUpdatedState(FieldTheme.reducedMotion)
    val density by rememberUpdatedState(LocalDensity.current)
    val scope = rememberCoroutineScope()
    val refresh by rememberUpdatedState(onRefresh)
    val isRefreshing by rememberUpdatedState(refreshing)
    var pull by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var wokeAt by remember { mutableFloatStateOf(0f) }

    // The content going back or down, one at a time; a finger or a button put down on it holds it (B-89).
    var going by remember { mutableStateOf<Job?>(null) }

    // Whether the content stands at its top, read from the scrolls that pass through the connection, a finger's or a
    // wheel's: a mouse's drag, which scrolls nothing, pulls only there (B-89).
    var atTop by remember { mutableStateOf(true) }
    var pressed by remember { mutableStateOf(false) }

    fun arcAt(): Offset? =
        coordinates?.let { c -> with(density) { host?.positionOf(c, Offset(c.size.width / 2f, (pull / 2).dp.toPx())) } }

    fun settle(
        to: Float,
        then: suspend () -> Unit = {},
    ) {
        going?.cancel()
        going =
            scope.launch {
                if (reduced) {
                    pull = to
                } else {
                    animate(
                        pull,
                        to,
                        animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        pull =
                            v
                    }
                }
                then()
            }
    }

    fun drag(dy: Float): Float {
        if (isRefreshing) return 0f
        going?.cancel()
        val before = pull
        pull = (pull + dy * RESISTANCE / density.density).coerceIn(0f, MAX_PULL)
        if (abs(pull - wokeAt) > WAKE_EVERY) {
            wokeAt = pull
            arcAt()?.let { host?.emit(FieldEvent.Wake, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
        }
        return (pull - before) * density.density / RESISTANCE
    }

    fun release() {
        dragging = false
        wokeAt = 0f
        if (isRefreshing) return
        if (pull >= THRESHOLD) {
            refresh()
            // Held at 48 for the refresh the app reports; one that never reports it (a refresh done at once, or
            // declined) lets the content go back once it has come down, rather than holding it there for good (B-89).
            settle(HOLD) {
                repeat(2) { withFrameNanos { } }
                if (!isRefreshing && !dragging) settle(0f)
            }
        } else {
            settle(0f)
        }
    }
    LaunchedEffect(refreshing) {
        if (!refreshing &&
            !dragging
        ) {
            settle(0f)
        } else if (refreshing && pull < HOLD) {
            settle(HOLD)
        }
    }
    val connection =
        remember {
            object : NestedScrollConnection {
                // Pulled back up, the pull gives way before the content scrolls.
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset = if (available.y < 0 && pull > 0f) Offset(0f, drag(available.y)) else Offset.Zero

                // What the content does not take at its top becomes the pull, while a pointer is down: what a wheel
                // leaves past the top would stay pulled, with nothing to let it go.
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (consumed.y < 0f) atTop = false
                    if (available.y > 0f) atTop = true
                    if (available.y <= 0f || source != NestedScrollSource.UserInput || !pressed) return Offset.Zero
                    dragging = true
                    return Offset(0f, drag(available.y))
                }

                // The finger's gesture ends here: a drag begun during a refresh, or pushed back to 0, lets go too, or
                // the end of the refresh never brings the content back (B-89).
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (dragging || (pull > 0f && !isRefreshing)) release()
                    return Velocity.Zero
                }
            }
        }
    // The spin: a pulse each turn while refreshing, as the indeterminate progress does; still under reduced motion.
    val phase = pulsePhase(refreshing) { arcAt() }
    val memory = remember { FieldPullArcMemory() }
    val strings = FieldTheme.strings
    Box(
        modifier
            .clipToBounds()
            .onPlaced { coordinates = it }
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(strings.refresh) {
                            refresh()
                            true
                        },
                    )
            }.onPreviewKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && e.key == Key.F5) {
                    refresh()
                    true
                } else {
                    false
                }
            }
            // Put down on the content while it goes back, a finger or a button holds it where it stands, so the pull
            // that follows takes it from there; let go without a pull, it goes on. Whether a pointer is down is also
            // what tells a finger's scroll, which pulls, from a wheel's, which has no letting go (B-89).
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    val held = !isRefreshing && going?.isActive == true
                    if (held) going?.cancel()
                    try {
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                        } while (e.changes.any { it.pressed })
                    } finally {
                        pressed = false
                    }
                    if (held && !dragging && !isRefreshing && pull > 0f) release()
                }
            }.nestedScroll(connection)
            // A mouse drags what a finger scrolls: the drag the content leaves is the pull (plakat-ui B-73), where
            // the content stands at its top or is already pulled.
            .draggable(
                rememberDraggableState { if (atTop || pull > 0f) drag(it) },
                Orientation.Vertical,
                onDragStarted = { dragging = true },
                onDragStopped = { release() },
            ),
    ) {
        // The arc keeps on across the refresh's edges (B-89, D14): let go past the threshold, the whole ring closes to
        // 0.8 as the content comes down to 48; when the refresh ends, the arc stops where the spin left it and
        // shrinks from 0.8 with the content, instead of turning back to the top and growing in one frame.
        val angle = phase?.let { it * 360f } ?: memory.angle
        val arc =
            when {
                refreshing -> SPIN_SWEEP + (1f - SPIN_SWEEP) * ((pull - HOLD) / (THRESHOLD - HOLD)).coerceIn(0f, 1f)
                memory.spun -> minOf(SPIN_SWEEP, pull / THRESHOLD)
                else -> (pull / THRESHOLD).coerceIn(0f, 1f)
            }
        SideEffect {
            val back = pull <= 0.5f
            memory.angle = if (back) 0f else angle
            memory.spun = !back && !dragging && (refreshing || memory.spun)
        }
        PullLayout(pull, arc, angle, content)
    }
}

/** Where the spin left the arc and whether it came back from a refresh, kept until the content is back at its top. */
private class FieldPullArcMemory {
    var angle = 0f
    var spun = false
}

/** The content [pull] dp down and the arc at [arc] from [start] degrees past the top, in the gap's middle. */
@Composable
internal fun PullLayout(
    pull: Float,
    arc: Float,
    start: Float,
    content: @Composable () -> Unit,
) {
    val colors = FieldTheme.colors
    BoxWithConstraints {
        if (pull > 0.5f) {
            Canvas(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (pull / 2 - ARC / 2).dp)
                    .size(ARC.dp),
            ) {
                val r = size.minDimension / 2
                drawCircle(colors.line, r, style = Stroke(TRACK.dp.toPx()))
                if (arc > 0.004f) {
                    drawArc(
                        colors.accent,
                        -90f + start,
                        360f * arc,
                        false,
                        Offset.Zero,
                        Size(2 * r, 2 * r),
                        style = Stroke(STROKE.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
        Box(Modifier.offset(y = pull.dp)) { content() }
    }
}
