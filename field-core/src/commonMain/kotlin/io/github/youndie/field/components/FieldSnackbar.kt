package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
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
 */
@Composable
public fun FieldSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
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
    Box(
        modifier
            .fillMaxWidth()
            .height(HEIGHT.dp)
            .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp, pressed = ACTION_PRESS * held),
    ) {
        BasicText(
            message,
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = PADDING.dp, end = PADDING.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = typography.label.copy(color = colors.text, fontWeight = FontWeight.Normal),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fieldClickable(action, onAction, true, Role.Button)
                    // Its taps and releases, and the keyboard's ring round the action; the block shows the press.
                    .fieldControlShape(action, radius = FieldTokens.Shape.RADIUS.dp, visible = false)
                    .padding(horizontal = PADDING.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(actionLabel, style = typography.label.copy(color = colors.accent), maxLines = 1)
            }
        }
    }
}

/**
 * Where a snackbar comes and goes (B-23): fill the screen with it. While [message] is not `null` the snackbar
 * stands 16 dp from the bottom, the screen's width less 32 and at most 480, centred; it comes up from 8 dp under the
 * edge over `field.merge` with one `medium.swell` from the edge's middle, and goes back down the same way (the swipe
 * prototype's snackbar; at once and without the swell under reduced motion). How long it stays is the app's.
 */
@Composable
public fun FieldSnackbarHost(
    message: String?,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val host = LocalFieldHost.current
    val reduced = FieldTheme.reducedMotion
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val eased by animateFloatAsState(
        if (message != null) 1f else 0f,
        tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing),
        label = "snackbar",
    )
    val up = if (reduced) (if (message != null) 1f else 0f) else eased
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    LaunchedEffect(message != null) {
        if (message == null) return@LaunchedEffect
        val c = coordinates ?: return@LaunchedEffect
        host?.positionOf(c, Offset(c.size.width / 2f, c.size.height.toFloat()))?.let {
            host.emit(FieldEvent.Swell, it.x.toDouble(), it.y.toDouble())
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().onPlaced { coordinates = it }) {
        val text = shown
        if (text != null && up > 0.004f) {
            val travel = MARGIN + HEIGHT + BELOW
            FieldSnackbar(
                text,
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (travel * (1 - up)).dp)
                    .padding(start = MARGIN.dp, end = MARGIN.dp, bottom = MARGIN.dp)
                    .widthIn(max = MAX_WIDTH.dp),
                actionLabel,
                onAction,
            )
        }
    }
}
