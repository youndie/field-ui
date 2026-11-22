package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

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
    SnackbarBlock(message, modifier, actionLabel, onAction, onDismiss, acting = true)
}

/**
 * The snackbar; [acting] `false` (while it leaves) draws the action but takes no press, focus or key on it, and offers
 * a reader no «Dismiss».
 */
@Composable
private fun SnackbarBlock(
    message: String,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onDismiss: (() -> Unit)?,
    acting: Boolean,
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val action = rememberFieldControlState()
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
                        .padding(start = PADDING.dp, end = if (hasAction) 0.dp else PADDING.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = typography.label.copy(color = colors.text, fontWeight = FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (actionLabel != null && onAction != null) {
                    Box(
                        Modifier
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
 * Where a snackbar comes and goes (B-23): fill the screen with it. While [message] is not `null` the snackbar
 * stands 16 dp from the bottom, the screen's width less 32 and at most 480, centred; it comes up from 8 dp under the
 * edge over `field.merge` with one `medium.swell` from the edge's middle, also when composed with a message already
 * given, and goes back down the same way (the swipe prototype's snackbar; at once and without the swell under reduced
 * motion). Leaving, its action is drawn but takes no press, click or focus. How long it stays is the app's. With
 * [onDismiss], a reader is offered «Dismiss» while a message is shown, which calls it; the app then sets [message] to
 * `null` (B-99, the designer's 34).
 */
@Composable
public fun FieldSnackbarHost(
    message: String?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val host = LocalFieldHost.current
    val reduced = FieldTheme.reducedMotion
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val target = if (message != null) 1f else 0f
    // From 0 even when composed with a message: it always comes up from the edge (B-89). Under reduced motion it
    // follows at once, so switching it off moves nothing.
    val eased = remember { Animatable(0f) }
    LaunchedEffect(target, reduced) {
        if (reduced) {
            eased.snapTo(target)
        } else {
            eased.animateTo(target, tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing))
        }
    }
    val up = if (reduced) target else eased.value
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(message != null) {
        if (message == null) return@LaunchedEffect
        // Composed with a message, the effect runs before the host is placed: it waits for its place (B-89).
        val c = snapshotFlow { coordinates }.filterNotNull().first()
        host?.positionOf(c, Offset(c.size.width / 2f, c.size.height.toFloat()))?.let {
            host.emit(FieldEvent.Swell, it.x.toDouble(), it.y.toDouble())
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().onPlaced { coordinates = it }) {
        val text = shown
        if (text != null && up > 0.004f) {
            val travel = MARGIN + HEIGHT + BELOW
            // Leaving, its action no longer acts (B-89).
            SnackbarBlock(
                text,
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (travel * (1 - up)).dp)
                    .padding(start = MARGIN.dp, end = MARGIN.dp, bottom = MARGIN.dp)
                    .widthIn(max = MAX_WIDTH.dp),
                actionLabel,
                onAction,
                onDismiss,
                acting = message != null,
            )
        }
    }
}
