package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** components.json `snackbar`: «высота 48, ширина экрана минус 32, на desktop до 480», radius 2, «отступ 16». */
private const val HEIGHT = 48
private const val MARGIN = 16
private const val MAX_WIDTH = 480
private const val PADDING = 16

/** The swipe prototype comes from 8 dp under the screen's edge (`c.H + 8`) to 16 above it. */
private const val BELOW = 8

/** A press on the action presses the snackbar by half (the prototype's `p: held('restore') · 0.5`). */
private const val ACTION_PRESS = 0.5f

/**
 * A snackbar (B-23; components.json `snackbar`): a block of 48 with the [message] in `type.label` at weight 400 16 dp
 * in, and an [actionLabel] in the accent at 500 16 dp from the right whose press presses the block by half and sends
 * a tap and a release through the field. Laid where the caller puts it; [FieldSnackbarHost] brings it in from the
 * screen's edge.
 *
 * A message that does not fit ends in an ellipsis before the action; the action takes at most half the snackbar's
 * width and ends in an ellipsis past it (B-89). With [onDismiss], a reader is offered «Dismiss», which calls it
 * (B-99, the designer's 34).
 */
@Composable
public fun FieldSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    SnackbarBlock(message, modifier, actionLabel, onAction, onDismiss, acting = true, rememberFieldControlState())
}

/**
 * The snackbar; [acting] `false` (while it leaves) draws the action but takes no press, focus or key on it, and offers
 * a reader no «Dismiss». [action] is the action's state, which the host reads to hold its timer; [alpha] fades the
 * whole snackbar, its block and its words (a swipe's exit, B-102).
 */
@Composable
private fun SnackbarBlock(
    message: String,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onDismiss: (() -> Unit)?,
    acting: Boolean,
    action: FieldControlState,
    alpha: Float = 1f,
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val pressedNow by action.source.collectIsPressedAsState()
    val held by animateFloatAsState(
        if (pressedNow) 1f else 0f,
        tween(if (reduced) 0 else PRESS_MS, easing = SmoothstepEasing),
        label = "held",
    )
    val hasAction = actionLabel != null && onAction != null
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). With no scrim, its waves go to the page under it (B-98).
    FieldOverlay(scrim = false) {
        Layout(
            content = {
                BasicText(
                    message,
                    Modifier
                        .alpha(alpha)
                        .padding(start = PADDING.dp, end = if (hasAction) 0.dp else PADDING.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = typography.label.copy(color = colors.text, fontWeight = FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (actionLabel != null && onAction != null) {
                    Box(
                        Modifier
                            .alpha(alpha)
                            .fieldClickable(action, onAction, acting, Role.Button)
                            // Its taps and releases, and the keyboard's ring round the action; the block shows the press.
                            .fieldControlShape(action, acting, radius = FieldTokens.Shape.RADIUS.dp, visible = false)
                            .padding(horizontal = PADDING.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            actionLabel,
                            style = typography.label.copy(color = colors.accent),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            modifier =
                modifier
                    .semantics {
                        if (acting && onDismiss != null) {
                            dismiss {
                                onDismiss()
                                true
                            }
                        }
                    }.fillMaxWidth()
                    .height(HEIGHT.dp)
                    .fieldShape(
                        FieldShapeKind.Block,
                        radius = FieldTokens.Shape.RADIUS.dp,
                        pressed = ACTION_PRESS * held,
                        alpha = alpha,
                    ),
        ) { measurables, constraints ->
            val height = constraints.maxHeight
            val bounded = constraints.hasBoundedWidth
            // The action first, at most half the row, its full height; the message gets the rest.
            val act =
                measurables.getOrNull(1)?.measure(
                    Constraints(0, if (bounded) constraints.maxWidth / 2 else Constraints.Infinity, height, height),
                )
            val actWidth = act?.width ?: 0
            val text =
                measurables[0].measure(
                    Constraints(
                        0,
                        if (bounded) (constraints.maxWidth - actWidth).coerceAtLeast(0) else Constraints.Infinity,
                        0,
                        height,
                    ),
                )
            val width = constraints.constrainWidth(text.width + actWidth)
            layout(width, height) {
                text.place(0, (height - text.height) / 2)
                act?.place(width - actWidth, 0)
            }
        }
    }
}

/**
 * How long a [FieldSnackbarHost] shows a message before its timer dismisses it (B-102). The designer asked for a timer
 * and left its length to the kit (the designer's 43, D14); these are the kit's, as common practice has them (Material's
 * `SnackbarDuration.Short` and `Long`, the web's 4–10 s):
 *
 * - [Message], 4 s: a message alone only has to be read — one line of at most some 40 characters, read in 1–2 s, with
 *   time to notice it first;
 * - [WithAction], 10 s: a message with an action has to be read and then reached, by a hand or by a keyboard's Tabs,
 *   and an undo missed is work lost.
 *
 * The platform may lengthen either for a reader who asked it to (`AccessibilityManager.calculateRecommendedTimeoutMillis`,
 * Android's «Time to take action»).
 */
public object FieldSnackbarDefaults {
    /** A message without an action: 4 s. */
    public val Message: Duration = 4.seconds

    /** A message with an action: 10 s. */
    public val WithAction: Duration = 10.seconds
}

/** The timer's default: 10 s for a message with an action, else 4 s ([FieldSnackbarDefaults]). */
private fun timerOf(
    actionLabel: String?,
    onAction: (() -> Unit)?,
): Duration {
    val hasAction = actionLabel != null && onAction != null
    return if (hasAction) FieldSnackbarDefaults.WithAction else FieldSnackbarDefaults.Message
}

/** Dragged sideways past half its width, a snackbar is let go (designed here, D14, B-102). */
private const val DISMISS_SHARE = 0.5f

/**
 * Let go moving sideways faster than this, in dp a second, a dragged snackbar is let go however far it went: the
 * bottom sheet's flick (D14, B-89), for one feel of a throw across the kit.
 */
private const val FLICK = 500

/** Milliseconds a second: a drag's velocity is in px a second, the exit's curve in px a millisecond. */
private const val MS_PER_S = 1000f

/** A snackbar's sideways drag, the swipe that dismisses it (B-102). */
private class SnackbarSwipe {
    /** How far it is dragged or thrown, px; its opacity as it is thrown. */
    var dx by mutableFloatStateOf(0f)
    var alpha by mutableFloatStateOf(1f)

    /** Thrown away by a swipe: it leaves its own way, sideways, not down. */
    var flung by mutableStateOf(false)

    /** The throw still moving. */
    var flinging by mutableStateOf(false)

    /** A finger or the mouse is down on it: its timer waits. */
    var held by mutableStateOf(false)

    var width = 0f
    var job: Job? = null

    fun reset() {
        job?.cancel()
        dx = 0f
        alpha = 1f
        flung = false
        flinging = false
    }
}

/**
 * Where a snackbar comes and goes (B-23): fill the screen with it. While [message] is not `null` the snackbar
 * stands 16 dp from the bottom, the screen's width less 32 and at most 480, centred; it comes up from 8 dp under the
 * edge over `field.merge` with one `medium.swell` from the edge's middle, also when composed with a message already
 * given, and goes back down the same way (the swipe prototype's snackbar; at once and without the swell under reduced
 * motion). Leaving, its action is drawn but takes no press, click or focus.
 *
 * One message at a time (B-102, the designer's 22): a new [message] displaces the one shown — that one leaves its own
 * way, then the new one comes up with its swell — and a message given while one leaves waits for it to have gone, the
 * same message given back included. Messages given faster than that are not queued: the last one is shown.
 *
 * With [onDismiss] the snackbar can be dismissed, and each way calls it; the app then sets [message] to `null`, and a
 * message the app keeps comes back (B-99, B-102, the designer's 34 and 43):
 *
 * - a swipe: dragged sideways by a finger or the mouse and let go past half its width, or thrown faster than
 *   500 dp/s, it goes on from the finger's speed by its width, fading, within `field.split` (240 ms), without
 *   overshoot, as a thrown bottom sheet does; let go short of that, it goes back over `field.merge`. Under reduced
 *   motion it is gone at once;
 * - Escape, while the keyboard's focus is anywhere in the [FieldHost] and nothing there took the key;
 * - a reader's «Dismiss»;
 * - its timer: [duration] from the moment it stands in its place — by default [FieldSnackbarDefaults.Message] (4 s),
 *   or [FieldSnackbarDefaults.WithAction] (10 s) with an action, lengthened where the platform recommends it for a
 *   reader. Pass another [Duration] to change it, or `null` for none: the message then stays until it is dismissed or
 *   the app takes it away. The timer waits while the mouse is over the snackbar, while a finger or the mouse is down on
 *   it, and while the keyboard's focus is on its action, and then runs on for what it had left.
 *
 * Without [onDismiss] only the app takes the message away: no swipe, no Escape, no timer.
 */
@Composable
public fun FieldSnackbarHost(
    message: String?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    duration: Duration? = timerOf(actionLabel, onAction),
) {
    val host = LocalFieldHost.current
    val reduced = FieldTheme.reducedMotion
    val scope = rememberCoroutineScope()
    val wanted by rememberUpdatedState(message)
    val reducedNow by rememberUpdatedState(reduced)
    val dismiss by rememberUpdatedState(onDismiss)
    val merge = FieldTokens.Field.MERGE_MS.toInt()
    // The message drawn, which may be leaving; whether it has come up to its place; how far up it stands (0 under the
    // edge, 1 in its place) and where that is going.
    var drawn by remember { mutableStateOf<String?>(null) }
    var settled by remember { mutableStateOf(false) }
    val eased = remember { Animatable(0f) }
    var target by remember { mutableFloatStateOf(0f) }
    val swipe = remember { SnackbarSwipe() }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // One message at a time, each in turn (the designer's 22): the one drawn leaves before the next comes up, and an
    // exit, once begun, is waited for. An entrance is not: a message taken away as it comes up turns back down.
    LaunchedEffect(Unit) {
        var entering: Job? = null
        while (true) {
            snapshotFlow { wanted }.first { it != drawn }
            if (drawn != null) {
                entering?.cancel()
                settled = false
                target = 0f
                if (swipe.flung) {
                    snapshotFlow { swipe.flinging }.first { !it }
                } else if (reducedNow) {
                    eased.snapTo(0f)
                } else {
                    eased.animateTo(0f, tween(merge, easing = SmoothstepEasing))
                }
                eased.snapTo(0f)
                swipe.reset()
                drawn = null
            } else {
                drawn = wanted ?: continue
                target = 1f
                // From 0 even when composed with a message: it always comes up from the edge (B-89). Under reduced
                // motion it follows at once, so switching it off moves nothing.
                entering =
                    launch {
                        val enter = tween<Float>(merge, easing = SmoothstepEasing)
                        if (reducedNow) eased.snapTo(1f) else eased.animateTo(1f, enter)
                        settled = true
                    }
                // Composed with a message, this runs before the host is placed: it waits for its place (B-89).
                val c = snapshotFlow { coordinates }.filterNotNull().first()
                host?.positionOf(c, Offset(c.size.width / 2f, c.size.height.toFloat()))?.let {
                    host.emit(FieldEvent.Swell, it.x.toDouble(), it.y.toDouble())
                }
            }
        }
    }
    val text = drawn
    val acting = text != null && text == message && !swipe.flung
    val dismissible = acting && onDismiss != null
    // The action's label goes with its message: a message displaced leaves with its own.
    var label by remember { mutableStateOf(actionLabel) }
    if (acting) label = actionLabel
    val action = rememberFieldControlState()
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val focused by action.source.collectIsFocusedAsState()
    val waiting = hovered || swipe.held || (focused && !action.byPointer)

    // Escape from anywhere in the host, while it can be dismissed (the designer's 43).
    if (host != null && dismissible) {
        DisposableEffect(host) {
            val escape: () -> Unit = { dismiss?.invoke() }
            host.escapes += escape
            onDispose { host.escapes -= escape }
        }
    }

    // The timer, from the moment it stands in its place; it waits while it is held, hovered or focused, then runs on
    // for what it had left.
    val accessibility = LocalAccessibilityManager.current
    val hasAction = actionLabel != null && onAction != null
    val timeout =
        duration?.inWholeMilliseconds?.let {
            accessibility?.calculateRecommendedTimeoutMillis(it, containsText = true, containsControls = hasAction)
                ?: it
        }
    val held by rememberUpdatedState(waiting)
    LaunchedEffect(text, settled && dismissible, timeout) {
        if (!settled || !dismissible || timeout == null || timeout == Long.MAX_VALUE) return@LaunchedEffect
        var left: Long = timeout
        while (true) {
            snapshotFlow { held }.first { !it }
            val from = withFrameMillis { it }
            // `delay`, not `withTimeout`: a timeout is not kept by the composition's clock on every platform.
            val ran =
                coroutineScope {
                    val wait = left
                    val clock = launch { delay(wait) }
                    val hold =
                        launch {
                            snapshotFlow { held }.first { it }
                            clock.cancel()
                        }
                    clock.join()
                    hold.cancel()
                    !clock.isCancelled
                }
            if (ran) break
            left -= withFrameMillis { it } - from
        }
        dismiss?.invoke()
    }

    val flick = with(LocalDensity.current) { FLICK.dp.toPx() }

    // Let go: past half its width, or thrown faster than a flick the way it was dragged, it is dismissed; else it goes
    // back.
    fun settle(velocity: Float) {
        swipe.job?.cancel()
        val dx = swipe.dx
        val width = swipe.width
        val thrown = dx != 0f && abs(velocity) > flick && sign(velocity) == sign(dx)
        if (dismissible && width > 0f && (abs(dx) > width * DISMISS_SHARE || thrown)) {
            swipe.flung = true
            swipe.flinging = true
            swipe.job =
                scope.launch {
                    if (reducedNow) {
                        swipe.alpha = 0f
                    } else {
                        // The bottom sheet's throw (the designer's 30): on from the finger's speed by its width, within
                        // `field.split`, fading as it goes.
                        val speed = if (sign(velocity) == sign(dx)) abs(velocity) / MS_PER_S else 0f
                        val exit = flingExit(speed, width)
                        val dir = sign(dx)
                        launch { animate(1f, 0f, animationSpec = exit) { a, _ -> swipe.alpha = a } }
                        animate(0f, 1f, animationSpec = exit) { s, _ -> swipe.dx = dx + dir * width * s }
                    }
                    swipe.flinging = false
                    // Two frames: the app's answer to the dismissal has been composed.
                    withFrameMillis { }
                    withFrameMillis { }
                    // Kept by the app, it comes back, as a short swipe goes back.
                    if (swipe.flung && wanted != null && wanted == drawn) {
                        swipe.flung = false
                        if (reducedNow) {
                            swipe.dx = 0f
                            swipe.alpha = 1f
                        } else {
                            val from = swipe.dx
                            animate(0f, 1f, animationSpec = tween(merge, easing = SmoothstepEasing)) { s, _ ->
                                swipe.dx = from * (1 - s)
                                swipe.alpha = s
                            }
                        }
                    }
                }
            dismiss?.invoke()
        } else {
            swipe.job =
                scope.launch {
                    if (reducedNow) {
                        swipe.dx = 0f
                    } else {
                        val back = tween<Float>(merge, easing = SmoothstepEasing)
                        animate(dx, 0f, animationSpec = back) { v, _ -> swipe.dx = v }
                    }
                }
        }
    }
    val drag = rememberDraggableState { delta -> swipe.dx += delta }
    val up = if (reduced) target else eased.value
    BoxWithConstraints(modifier.fillMaxSize().onPlaced { coordinates = it }) {
        if (text != null && up > 0.004f && swipe.alpha > 0.004f) {
            val travel = MARGIN + HEIGHT + BELOW
            // Leaving, its action no longer acts (B-89).
            SnackbarBlock(
                text,
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (travel * (1 - up)).dp)
                    .padding(start = MARGIN.dp, end = MARGIN.dp, bottom = MARGIN.dp)
                    .widthIn(max = MAX_WIDTH.dp)
                    // The drag is read where the snackbar stands at rest: read on the block it moves, it would move
                    // under the finger and see half the finger's travel.
                    .draggable(
                        drag,
                        Orientation.Horizontal,
                        enabled = dismissible,
                        onDragStarted = { swipe.job?.cancel() },
                        onDragStopped = { settle(it) },
                    ).offset { IntOffset(swipe.dx.roundToInt(), 0) }
                    .onSizeChanged { swipe.width = it.width.toFloat() }
                    .hoverable(hover)
                    .pointerInput(Unit) {
                        // Any finger or button down on it holds its timer, a swipe's included.
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            swipe.held = true
                            try {
                                do {
                                    val e = awaitPointerEvent(PointerEventPass.Initial)
                                } while (e.changes.any { it.pressed })
                            } finally {
                                swipe.held = false
                            }
                        }
                    },
                label,
                onAction,
                onDismiss,
                acting = acting,
                action = action,
                alpha = swipe.alpha,
            )
        }
    }
}
