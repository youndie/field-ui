package io.github.youndie.field.shape

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** The engine's tween curve, `p²(3 − 2p)`. */
internal val SmoothstepEasing: Easing = Easing { it * it * (3 - 2 * it) }

/** The engine's press tween, `held(id)`: 70 ms. */
internal const val PRESS_MS: Int = 70

/**
 * The focus ring (tokens.json `focus.offset`, `focus.width`; the component pages): a stroke of 2 dp whose inner
 * edge stands 3 dp outside the contour, its corner the contour's radius plus 4. Static: it reads neither the
 * medium nor the light. Drawn outside the bounds, never changing layout.
 */
internal fun Modifier.fieldFocusRing(
    focused: Boolean,
    radius: Dp,
    color: Color,
): Modifier =
    drawWithContent {
        drawContent()
        if (!focused) return@drawWithContent
        val w =
            FieldTokens.Field.FOCUS_WIDTH.dp
                .toPx()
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
 * Everything an interactive component of the kit does with the field, in one place (research D6, D14; B-14):
 *
 * - draws its primitive ([fieldShape]) with the press tweened over 70 ms as the engine's `held`, instantly
 *   under reduced motion; a press squashes the drawing, never the layout;
 * - sends `medium.tap` where the finger, the mouse or the key goes down and `medium.release` where it lifts;
 * - disabled, draws the disabled kind, emits no light and sends nothing, and takes no focus or click;
 * - focused from the keyboard, draws the static focus ring in the theme's focus colour; a click focuses a
 *   clickable as well, and leaves no ring;
 * - hovered with a mouse, shows the hand: the component pages draw hover with the shape unchanged and a pointer
 *   over it, so the kit changes nothing else (D14).
 *
 * @param selected the engine's `s`: a selected or switched-on control is a light source
 */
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
        val source = interactionSource ?: remember { MutableInteractionSource() }
        val host = LocalFieldHost.current
        val reduced = FieldTheme.reducedMotion
        val pressedNow by source.collectIsPressedAsState()
        val focused by source.collectIsFocusedAsState()
        // A press focuses a clickable too; the ring is for the keyboard's focus only, so a click leaves none. A
        // pointer inside the control marks its focus as the pointer's; a key on it, or losing focus, clears that.
        var byPointer by remember { mutableStateOf(false) }
        LaunchedEffect(focused) { if (!focused) byPointer = false }
        val keyboard = !byPointer
        val target = if (pressedNow && enabled) 1f else 0f
        val eased by animateFloatAsState(target, tween(PRESS_MS, easing = SmoothstepEasing), label = "press")
        // Under reduced motion the engine's tween is instant (`tw` without `keep`): the press is the target itself.
        val pressed = if (reduced) target else eased
        var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        LaunchedEffect(source, host, enabled) {
            if (host == null || !enabled) return@LaunchedEffect
            var at: Offset? = null
            source.interactions.collect { i ->
                val c = coordinates ?: return@collect
                when (i) {
                    is PressInteraction.Press -> {
                        val p = host.positionOf(c, i.pressPosition) ?: return@collect
                        at = p
                        host.emit(FieldEvent.Tap, p.x.toDouble(), p.y.toDouble())
                    }

                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        val p = at ?: return@collect
                        host.emit(FieldEvent.Release, p.x.toDouble(), p.y.toDouble())
                        at = null
                    }
                }
            }
        }
        val shapeKind = if (!enabled && kind == FieldShapeKind.Block) FieldShapeKind.Disabled else kind
        this
            .onPlaced { coordinates = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.type == PointerEventType.Press) byPointer = true
                    }
                }
            }.onPreviewKeyEvent {
                byPointer = false
                false
            }.fieldFocusRing(focused && enabled && keyboard, radius, FieldTheme.colors.focus)
            .fieldShape(
                kind = shapeKind,
                radius = radius,
                selected = if (enabled) selected else 0f,
                pressed = pressed,
                emission = if (enabled) emission else 0f,
                color = color,
                edgeColor = edgeColor,
            ).then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .clickable(source, indication = null, enabled = enabled, role = role, onClick = onClick)
    }
