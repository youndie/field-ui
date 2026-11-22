package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel
import kotlinx.coroutines.delay

/** components.json `tooltip`: «простая: высота 32; с заголовком: ширина 256», «отступ 12 или 16», «13 / 18». */
private const val PLAIN_H = 32
private const val RICH_W = 256
private const val PLAIN_PADDING = 12
private const val RICH_PADDING = 16
private val TEXT_ROLE = FieldTypeRole(size = 13.0, lineHeight = 18.0, weight = 400, caps = false, tracking = 0.0)

/**
 * The page's rich tooltip (R4-Containment, «Подсказка»): the title's line of 24 10 dp down, the text centred in at
 * least 40 right under it, the action's line of 40 2 dp under the text, 4 dp to the bottom.
 */
private const val RICH_TOP = 10
private const val TITLE_H = 24
private const val TEXT_H = 40
private const val ACTION_GAP = 2
private const val ACTION_H = 40
private const val RICH_BOTTOM = 4

/** A plain tooltip is at most as wide as a rich one (designed here, research D14). */
private const val PLAIN_MAX = RICH_W

/**
 * Designed here (research D14): a tooltip shows 500 ms after a mouse comes over its carrier, at once when the
 * keyboard's focus reaches it or a finger holds it; it stands 4 dp above the carrier, centred, or below it where
 * there is no room; it goes 150 ms after the mouse leaves both — time to cross to a rich tooltip's action.
 */
private const val SHOW_MS = 500L
private const val HIDE_MS = 150L
private const val GAP = 4

/**
 * The designer's 19 (B-100): a tooltip fades in and out over `overlay.fade`, smoothstep, under reduced motion too —
 * the design's rule for an overlay under reduced motion is that fade.
 */
private const val FADE_MS = FieldTokens.Motion.OVERLAY_FADE_MS

/**
 * A plain tooltip (B-31; components.json `tooltip`): the block, 32 tall, its [text] in 13 / 18 centred 12 dp in from
 * either side, as wide as the text and at most 256 (or as the [modifier] makes it). Put it in a [FieldTooltipBox].
 */
@Composable
public fun FieldPlainTooltip(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    Layout(
        {
            // Centred in its minimum width at the fraction the page centres it at (research D19).
            FieldLabel(
                text,
                style(TEXT_ROLE, FieldTheme.typography.body.fontFamily!!, density).copy(color = colors.text),
            )
        },
        modifier
            .widthIn(max = PLAIN_MAX.dp)
            .height(PLAIN_H.dp)
            .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp)
            .padding(horizontal = PLAIN_PADDING.dp),
    ) { m, c ->
        val p = m.single().measure(Constraints(minWidth = c.minWidth, maxWidth = c.maxWidth))
        layout(p.width, c.maxHeight) { p.place(0, (c.maxHeight - p.height) / 2) }
    }
}

/**
 * A rich tooltip (B-31; components.json `tooltip`, «с заголовком»): the block, 256 wide, 16 dp in: its [title] in
 * 14 / 20 · 500, its [text] in 13 / 18 muted, and, with [action], the action's label in 14 / 20 · 500 in the accent
 * on a line of 40 — a target of 48 — calling [onAction]. Put it in a [FieldTooltipBox].
 */
@Composable
public fun FieldRichTooltip(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    val family = FieldTheme.typography.body.fontFamily!!
    Column(
        modifier
            .width(RICH_W.dp)
            .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp)
            .padding(start = RICH_PADDING.dp, end = RICH_PADDING.dp, top = RICH_TOP.dp, bottom = RICH_BOTTOM.dp),
    ) {
        Box(Modifier.height(TITLE_H.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(
                title,
                style = FieldTheme.typography.label.copy(color = colors.text, fontWeight = FontWeight.Medium),
                maxLines = 1,
                // A one-line label of the kit says it goes on (F-tooltip-06).
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.heightIn(min = TEXT_H.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(text, style = style(TEXT_ROLE, family, density).copy(color = colors.muted))
        }
        // Its action takes presses, so its plate does too (F-tooltip-01).
        val plate = LocalTooltipPlate.current
        SideEffect { plate?.takesPresses = action != null }
        if (action != null) {
            val state = rememberFieldControlState()
            // The page's line of 40; the target reaches 4 dp over and under it, to 48.
            Box(Modifier.padding(top = ACTION_GAP.dp).height(ACTION_H.dp), contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier
                        .requiredHeight(FieldTokens.Shape.TOUCH_MIN.dp)
                        .widthIn(min = FieldTokens.Shape.TOUCH_MIN.dp)
                        .semantics(mergeDescendants = true) {}
                        .fieldClickable(state, onAction, true, Role.Button)
                        // A text button at rest: no block, but its press and release go through the field as a
                        // wave over the plate, as the snackbar's action's do (F-tooltip-08).
                        .fieldControlShape(state, radius = FieldTokens.Shape.RADIUS.dp, visible = false),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        action,
                        style = FieldTheme.typography.label.copy(color = colors.accent, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * A carrier and its [tooltip] (B-31): the tooltip shows 500 ms after a mouse comes over the [content], at once when
 * the keyboard's focus reaches it or a finger holds it, in a popup 4 dp above it, centred on it, or below where
 * there is no room above; it goes 150 ms after the mouse leaves the carrier and the tooltip, when the focus leaves,
 * on Escape, or on a tap elsewhere, and it is not shown while none of the carrier is in view (scrolled out of its
 * viewport). It fades in and out over `overlay.fade` (B-100); while it fades out it takes no press, no hover and is
 * gone for a reader. A plain tooltip takes no press: what its plate lies over is pressed through it.
 */
@Composable
public fun FieldTooltipBox(
    tooltip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val carrier = remember { MutableInteractionSource() }
    val tip = remember { MutableInteractionSource() }
    val overCarrier by carrier.collectIsHoveredAsState()
    val overTip by tip.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    val over = overCarrier || overTip
    // Whether the mouse was over it when the effect last ran: only the mouse leaving waits to hide.
    val wasOver = remember { BooleanArray(1) }
    LaunchedEffect(over, focused, held) {
        val mouseLeft = wasOver[0] && !over
        wasOver[0] = over
        if (!over && !focused && dismissed) {
            // Put away for this visit, and the visit is over: it stays away rather than show again for the hide
            // delay (F-tooltip-04).
            dismissed = false
            shown = false
        }
        when {
            held || focused -> {
                shown = true
            }

            over && !shown -> {
                delay(SHOW_MS)
                shown = true
            }

            !over -> {
                // The time to cross to a rich tooltip's action is the mouse's; the focus moving on takes its
                // tooltip at once, or it lies over the next one's for the delay (F-tooltip-03).
                if (mouseLeft) delay(HIDE_MS)
                shown = false
            }
        }
    }
    val gap = with(LocalDensity.current) { GAP.dp.roundToPx() }
    val plate = remember { TooltipPlate() }
    // Composed on while it fades out (B-100).
    val visible = shown && !dismissed
    var mounted by remember { mutableStateOf(false) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) mounted = true
        fade.animateTo(if (visible) 1f else 0f, tween(FADE_MS.toInt(), easing = SmoothstepEasing))
        if (!visible) mounted = false
    }
    // Whether any of the carrier shows: a popup stands by the carrier's unclipped bounds, and would stay drawn over
    // whatever lies there once a scroll has taken the carrier out of its viewport (F-tooltip-05). The bounds are
    // clipped by every ancestor's, so a carrier laid out wholly outside its parent counts as out of view too.
    var inView by remember { mutableStateOf(true) }
    Box(
        modifier
            .onGloballyPositioned { inView = !it.boundsInWindow().isEmpty }
            .hoverable(carrier)
            .onFocusChanged {
                // The keyboard's focus only: a press focuses the carrier too, and a tap is not a request for its tooltip.
                focused = it.hasFocus && !pressed
                if (!it.hasFocus) {
                    held = false
                    pressed = false
                }
            }.onPreviewKeyEvent { e ->
                if (shown && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                    dismissed = true
                    true
                } else {
                    false
                }
            }.pointerInput(Unit) {
                // Seen before the carrier's own handling, which takes the press: so a focus a press brings is known
                // as the pointer's, and a finger held past the long-press timeout shows the tooltip.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    // A mouse has its hover; a slow click of it is still a click.
                    if (down.type == PointerType.Mouse) return@awaitEachGesture
                    val released =
                        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                            } while (event.changes.any { it.pressed })
                        }
                    if (released == null) {
                        held = true
                        // The finger asked for the tooltip, not for the carrier: its lifting is taken before the
                        // carrier sees it, which then lets its press go without a click (F-tooltip-02).
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                }
            },
    ) {
        content()
        // A carrier scrolled out of view takes its tooltip at once: no plate fades where the carrier no longer is.
        if ((visible || mounted) && inView) {
            Popup(
                popupPositionProvider = remember(gap, plate) { AboveCentre(gap, plate) },
                onDismissRequest = {
                    held = false
                    dismissed = true
                },
                properties = PopupProperties(focusable = false),
            ) {
                TooltipPlateLayout(plate, leaving = !visible) {
                    Box(
                        Modifier
                            .graphicsLayer { alpha = fade.value }
                            .then(if (visible) Modifier.hoverable(tip) else Modifier.clearAndSetSemantics {}),
                    ) {
                        CompositionLocalProvider(LocalTooltipPlate provides plate) { tooltip() }
                    }
                }
            }
        }
    }
}

/**
 * What a tooltip's popup knows of its plate: whether anything on it takes a press (a rich tooltip's action), and the
 * size it measured, which a popup of no size still stands by.
 */
private class TooltipPlate {
    var takesPresses by mutableStateOf(false)
    var size = IntSize.Zero
}

private val LocalTooltipPlate = staticCompositionLocalOf<TooltipPlate?> { null }

/**
 * Whether a popup draws what lies past its bounds. A popup's layer takes every press inside its bounds, whether or
 * not anything in it wants one (plakat-ui B-72); one of no size takes none, so where it still draws what lies past
 * them a plate that takes no press is laid out at no size, and a press goes to what it lies over (F-tooltip-01).
 * Android's popup is a window of its own, as big as its content, so it keeps its size there.
 */
internal expect val FieldPopupDrawsPastItsBounds: Boolean

/**
 * The tooltip's plate in its popup: at no size where nothing on it takes a press, or it is [leaving], and the popup
 * still draws it. Where the popup keeps its size, a leaving plate takes the presses on it before its action sees them.
 */
@Composable
private fun TooltipPlateLayout(
    plate: TooltipPlate,
    leaving: Boolean,
    content: @Composable () -> Unit,
) {
    val going by rememberUpdatedState(leaving)
    Layout(
        content,
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    if (going) e.changes.forEach { it.consume() }
                }
            }
        },
    ) { m, c ->
        val p = m.single().measure(c.copy(minWidth = 0, minHeight = 0))
        plate.size = IntSize(p.width, p.height)
        if ((plate.takesPresses && !leaving) || !FieldPopupDrawsPastItsBounds) {
            layout(p.width, p.height) { p.place(0, 0) }
        } else {
            layout(0, 0) { p.place(0, 0) }
        }
    }
}

/**
 * A popup centred on its anchor, [gap] px above it, or below it where it does not fit above; a popup laid out at no
 * size is placed by its [plate]'s measured size.
 */
private class AboveCentre(
    val gap: Int,
    val plate: TooltipPlate,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val size = if (popupContentSize == IntSize.Zero) plate.size else popupContentSize
        val x =
            (anchorBounds.left + (anchorBounds.width - size.width) / 2)
                .coerceIn(0, (windowSize.width - size.width).coerceAtLeast(0))
        val above = anchorBounds.top - gap - size.height
        val y = if (above >= 0) above else anchorBounds.bottom + gap
        return IntOffset(x, y)
    }
}
