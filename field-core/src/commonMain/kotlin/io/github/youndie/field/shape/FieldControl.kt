package io.github.youndie.field.shape

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.flow.Flow

/** The engine's tween curve, `p²(3 − 2p)`. */
internal val SmoothstepEasing: Easing = Easing { it * it * (3 - 2 * it) }

/** The engine's press tween, `held(id)`: tokens.json `motion.press.fade` since 2026-11-22 (B-97), 70 ms. */
internal const val PRESS_MS: Int = FieldTokens.Motion.PRESS_FADE_MS.toInt()

/**
 * How much of a mouse's hover a control shows, 0..1: it comes and goes over `press.fade` (70 ms, smoothstep), as a
 * shapeless control's press block does (the designer's 27, B-107); the target itself under reduced motion. What the
 * hover shows — the surface, a tint — stays each control's own; this is only how much of it is drawn.
 */
@Composable
internal fun rememberHoverShown(hovered: Boolean): Float {
    val target = if (hovered) 1f else 0f
    val eased by animateFloatAsState(target, tween(PRESS_MS, easing = SmoothstepEasing), label = "hover")
    return if (FieldTheme.reducedMotion) target else eased
}

/**
 * How long a finger inside a scrolling container rests before its press shows (B-93): Android's tap timeout,
 * `ViewConfiguration.getTapTimeout()`, which Compose's own `clickable` waits there on Android only (D14).
 */
internal const val TAP_TIMEOUT_MS: Long = 100

/**
 * The focus ring (tokens.json `focus.offset`, `focus.width`; the component pages): a stroke of 2 dp whose inner
 * edge stands 3 dp outside the contour, its corner the contour's radius plus 4. Static: it reads neither the
 * medium nor the light. Drawn outside the bounds, never changing layout.
 */
internal fun Modifier.fieldFocusRing(
    focused: Boolean,
    radius: Dp,
    color: Color,
    inset: Dp? = null,
): Modifier =
    drawWithContent {
        drawContent()
        if (!focused) return@drawWithContent
        val w =
            FieldTokens.Field.FOCUS_WIDTH.dp
                .toPx()
        if (inset != null) {
            // Inside a panel the ring stands within the row, its stroke centred [inset] in, its corner the radius.
            val i = inset.toPx()
            drawRoundRect(
                color,
                Offset(i, i),
                Size(size.width - 2 * i, size.height - 2 * i),
                CornerRadius(radius.toPx()),
                style = Stroke(w),
            )
            return@drawWithContent
        }
        val out = (FieldTokens.Field.FOCUS_OFFSET.dp + FieldTokens.Field.FOCUS_WIDTH.dp / 2).toPx()
        drawRoundRect(
            color,
            Offset(-out, -out),
            Size(size.width + 2 * out, size.height + 2 * out),
            CornerRadius(radius.toPx() + out),
            style = Stroke(w),
        )
    }

/**
 * What the two halves of a control share: the interaction source, the pressed, hovered and focused states, where
 * the clickable node stands (press positions are in its coordinates), and whether its focus came from a pointer.
 */
internal class FieldControlState(
    val source: MutableInteractionSource,
) {
    var byPointer: Boolean by mutableStateOf(false)
    var coordinates: LayoutCoordinates? by mutableStateOf(null)

    /** A node this control stands past on purpose, which a press does not take for a scroll ([insideScroll]). */
    var overhangHost: () -> LayoutCoordinates? = { null }

    /** What `clickable` writes to; it passes everything on to [source] but a finger's press, which it may hold. */
    val gate: FieldPressGate = FieldPressGate(source)
}

/**
 * The interaction source between `clickable` and the control's own (B-93). Everything passes at once, except a
 * finger's press while [holding]: that waits for [show] — the tap timeout — or for its release, which shows it and
 * lets it go together, as Compose's `clickable` does on Android. [drop] takes a press back without a click: a held
 * one never shows, a shown one is cancelled, and `clickable`'s own release or cancel of it is not passed on.
 */
internal class FieldPressGate(
    private val target: MutableInteractionSource,
) : MutableInteractionSource {
    override val interactions: Flow<Interaction> get() = target.interactions

    /** A finger is down inside a scrolling container and the tap timeout has not passed. */
    var holding: Boolean = false
    private var held: PressInteraction.Press? = null
    private var shown: PressInteraction.Press? = null
    private var dropped: PressInteraction.Press? = null

    private fun route(i: Interaction): List<Interaction> =
        when (i) {
            is PressInteraction.Press -> {
                if (holding) {
                    held = i
                    emptyList()
                } else {
                    shown = i
                    listOf(i)
                }
            }

            is PressInteraction.Release -> {
                end(i.press, show = true, i)
            }

            is PressInteraction.Cancel -> {
                end(i.press, show = false, i)
            }

            else -> {
                listOf(i)
            }
        }

    private fun end(
        press: PressInteraction.Press,
        show: Boolean,
        i: Interaction,
    ): List<Interaction> =
        when {
            press === dropped -> {
                dropped = null
                emptyList()
            }

            press === held -> {
                held = null
                if (show) listOf(press, i) else emptyList()
            }

            else -> {
                if (press === shown) shown = null
                listOf(i)
            }
        }

    override suspend fun emit(interaction: Interaction) {
        for (i in route(interaction)) target.emit(i)
    }

    override fun tryEmit(interaction: Interaction): Boolean = route(interaction).all { target.tryEmit(it) }

    /** The tap timeout passed with the finger still down: a held press shows, and the next one passes at once. */
    fun show() {
        holding = false
        val p = held ?: return
        held = null
        shown = p
        target.tryEmit(p)
    }

    /** The finger went past the slop or something above took it: the press goes without a click. */
    fun drop() {
        holding = false
        held?.let {
            dropped = it
            held = null
        }
        shown?.let {
            dropped = it
            shown = null
            target.tryEmit(PressInteraction.Cancel(it))
        }
    }
}

/**
 * Whether these coordinates stand inside a container that can scroll: an ancestor showing less than its content
 * along an axis, as `verticalScroll` and `horizontalScroll` do once the content overflows them. Compose asks its own
 * gesture nodes for this (`hasWaitingParent`), which is internal to foundation; a container whose content fits
 * cannot scroll, and its press is not held. [overhangHost] is a node that places its content past its own bounds on
 * purpose (the FAB menu's actions, B-107): its content is not compared with it.
 */
internal fun LayoutCoordinates.insideScroll(overhangHost: LayoutCoordinates? = null): Boolean {
    var child: LayoutCoordinates = this
    var parent = child.parentCoordinates
    while (parent != null) {
        val past = child.size.height > parent.size.height || child.size.width > parent.size.width
        if (past && parent !== overhangHost) return true
        child = parent
        parent = child.parentCoordinates
    }
    return false
}

/**
 * A finger's press on a control (B-93): inside a scrolling container it shows after [TAP_TIMEOUT_MS], or at its
 * release; a finger that goes past the touch slop, or that a scroll or a drag takes, drops the press, and a lift
 * after the slop is consumed before `clickable` sees it, so nothing is clicked. A mouse press passes at once and
 * clicks where it is released, as before.
 */
private suspend fun PointerInputScope.fieldPressGesture(state: FieldControlState) {
    val gate = state.gate
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (down.type == PointerType.Mouse) return@awaitEachGesture
        gate.holding = state.coordinates?.takeIf { it.isAttached }?.insideScroll(state.overhangHost()) == true
        val due = down.uptimeMillis + TAP_TIMEOUT_MS
        var now = down.uptimeMillis
        var dropped = false
        var taken = false
        try {
            while (true) {
                val e =
                    if (gate.holding) {
                        withTimeoutOrNull((due - now).coerceAtLeast(0)) { awaitPointerEvent(PointerEventPass.Initial) }
                    } else {
                        awaitPointerEvent(PointerEventPass.Initial)
                    }
                if (e == null) {
                    gate.show()
                    continue
                }
                val c = e.changes.firstOrNull { it.id == down.id } ?: break
                now = c.uptimeMillis
                if (!c.pressed) {
                    if (dropped && !taken && !c.isConsumed) c.consume()
                    break
                }
                if (gate.holding && now >= due) gate.show()
                awaitPointerEvent(PointerEventPass.Final)
                if (!taken && c.isConsumed) {
                    taken = true
                    gate.drop()
                }
                if (!dropped && (c.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    dropped = true
                    gate.drop()
                }
            }
        } finally {
            gate.holding = false
        }
    }
}

@Composable
internal fun rememberFieldControlState(interactionSource: MutableInteractionSource? = null): FieldControlState {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    return remember(source) { FieldControlState(source) }
}

/**
 * The clickable half of a control: the node the finger, the mouse and the keyboard act on, which may be larger
 * than the shape drawn inside it (the touch target, `touch.min`). Hovered with a mouse, it shows the hand. A finger
 * that starts a scroll or a drag on it neither presses nor clicks it ([fieldPressGesture], B-93).
 */
internal fun Modifier.fieldClickable(
    state: FieldControlState,
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role? = Role.Button,
): Modifier =
    this
        .onPlaced { state.coordinates = it }
        .pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (e.type == PointerEventType.Press) state.byPointer = true
                }
            }
        }.pointerInput(state) { fieldPressGesture(state) }
        .onPreviewKeyEvent {
            state.byPointer = false
            false
        }.then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .clickable(state.gate, indication = null, enabled = enabled, role = role, onClick = onClick)

/**
 * The drawn half of a control (research D6, D14, D18; B-14):
 *
 * - draws its primitive ([fieldShape]) with the press tweened over 70 ms as the engine's `held`, instantly
 *   under reduced motion; a press squashes the drawing, never the layout;
 * - sends `medium.tap` where the finger, the mouse or the key goes down and `medium.release` where it lifts;
 * - disabled, draws the disabled kind of a block and emits no light, sending nothing;
 * - focused from the keyboard, draws the static focus ring in the theme's focus colour; a click focuses a
 *   clickable as well, and leaves no ring.
 *
 * @param selected the engine's `s`: a selected or switched-on control is a light source
 * @param visible `false` draws nothing and lights nothing, but keeps the events and the ring (a text button at rest)
 * @param ring `false` leaves the focus ring to the caller, who draws it where its page does
 */
internal fun Modifier.fieldControlShape(
    state: FieldControlState,
    enabled: Boolean = true,
    kind: FieldShapeKind = FieldShapeKind.Block,
    radius: Dp = 2.dp,
    selected: Float = 0f,
    emission: Float? = null,
    color: Color? = null,
    edgeColor: Color? = null,
    outset: Dp = 0.dp,
    alpha: Float = 1f,
    visible: Boolean = true,
    ring: Boolean = true,
): Modifier =
    composed {
        val source = state.source
        val host = LocalFieldHost.current
        // A wave stays in the layer it was sent from (B-98).
        val fieldLayer = LocalFieldLayer.current
        val reduced = FieldTheme.reducedMotion
        val pressedNow by source.collectIsPressedAsState()
        val focused by source.collectIsFocusedAsState()
        // A press focuses a clickable too; the ring is for the keyboard's focus only, so a click leaves none. A
        // pointer inside the control marks its focus as the pointer's; a key on it, or losing focus, clears that.
        LaunchedEffect(focused) { if (!focused) state.byPointer = false }
        val target = if (pressedNow && enabled) 1f else 0f
        val eased by animateFloatAsState(target, tween(PRESS_MS, easing = SmoothstepEasing), label = "press")
        // Under reduced motion the engine's tween is instant (`tw` without `keep`): the press is the target itself.
        val pressed = if (reduced) target else eased
        LaunchedEffect(source, host, enabled) {
            if (host == null || !enabled) return@LaunchedEffect
            var at: Offset? = null
            source.interactions.collect { i ->
                val c = state.coordinates ?: return@collect
                when (i) {
                    is PressInteraction.Press -> {
                        val p = host.positionOf(c, i.pressPosition) ?: return@collect
                        at = p
                        host.emit(FieldEvent.Tap, p.x.toDouble(), p.y.toDouble(), fieldLayer)
                    }

                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        val p = at ?: return@collect
                        host.emit(FieldEvent.Release, p.x.toDouble(), p.y.toDouble(), fieldLayer)
                        at = null
                    }
                }
            }
        }
        val shapeKind = if (!enabled && kind == FieldShapeKind.Block) FieldShapeKind.Disabled else kind
        this
            .fieldFocusRing(ring && focused && enabled && !state.byPointer, radius, FieldTheme.colors.focus)
            .fieldShape(
                kind = shapeKind,
                radius = radius,
                selected = if (enabled) selected else 0f,
                pressed = pressed,
                emission = if (enabled) emission else 0f,
                alpha = if (visible) alpha else 0f,
                outset = outset,
                color = color,
                edgeColor = edgeColor,
            )
    }

/** A control on one node: the shape and the clickable together (both halves of [fieldControlShape] and [fieldClickable]). */
internal fun Modifier.fieldControl(
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    interactionSource: MutableInteractionSource? = null,
    kind: FieldShapeKind = FieldShapeKind.Block,
    radius: Dp = 2.dp,
    selected: Float = 0f,
    emission: Float? = null,
    color: Color? = null,
    edgeColor: Color? = null,
): Modifier =
    composed {
        val state = rememberFieldControlState(interactionSource)
        this
            .fieldClickable(state, onClick, enabled, role)
            .fieldControlShape(state, enabled, kind, radius, selected, emission, color, edgeColor)
    }
