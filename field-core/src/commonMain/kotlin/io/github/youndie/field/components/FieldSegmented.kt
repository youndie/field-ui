package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.type.FieldLabel

/*
 * The segmented control and the tabs: one component (components.json `button-group`, `tabs`), as the prototype's
 * `scene` builds it: a 2 dp accent line along the bottom, a 7 dp bar standing on it under the selected item that
 * travels along the line over `field.morph` and is a light source, 1 × 18 dividers between items, and a pressed
 * item's cell filled flat with the accent fill.
 */

/** The control's height and the line's place (components.json `button-group`: 48, the line at 44). */
private const val HEIGHT = 48
private const val LINE_Y = 44
private const val DIVIDER_Y = 12
private const val DIVIDER_H = 18

/** The keyboard focus ring stands around a box 8 dp in from an item's left, 14 dp narrower, 2 dp from its top, 46 dp tall (the page). */
private const val RING_LEFT = 8
private const val RING_TRIM = 14
private const val RING_TOP = 2
private const val RING_H = 46

/**
 * A segmented control (B-17): [items] side by side, [selected] marked by the bar on the line. The bar travels to a
 * new item over 280 ms (instantly under reduced motion) and lights its neighbours. Labels in `type.tab`, capitals.
 * Left and Right move the keyboard's focus to the neighbouring item (mirrored right to left), wrapping; Enter and
 * Space select. A [selected] that is not one of the [items] draws no bar. Given no width (in a row that scrolls
 * sideways), each item takes the widest label's width and 8 dp either side, at least 48 dp.
 */
@Composable
public fun FieldSegmented(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FieldTheme.colors
    val pos = segmentPosition(selected, items.size)
    val focus = remember(items.size) { List(items.size) { FocusRequester() } }
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    // Under no width (a row that scrolls sideways), the control's max-content: each cell its widest label and the
    // label's room, at least `touch.min` (B-89).
    val style = FieldTheme.typography.tab
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val widest =
        remember(items, style, density) {
            with(density) {
                (items.maxOfOrNull { measurer.measure(it.uppercase(), style).size.width } ?: 0).toDp() + 1.dp
            }
        }
    BoxWithConstraints(modifier.height(HEIGHT.dp)) {
        val n = items.size.coerceAtLeast(1)
        val sw: Dp
        val pw: Dp
        if (constraints.hasBoundedWidth) {
            pw = maxWidth
            // The prototype's item width: the line's width less 2, shared (`sw = (PW − 2) / 3`).
            sw = (pw - 2.dp) / n
        } else {
            sw = maxOf(widest + (2 * LABEL_SIDE).dp, FieldTokens.Shape.TOUCH_MIN.dp)
            pw = sw * n + 2.dp
        }
        // The line, and the bar on it: accent shapes; the bar is the light source. Disabled, both in color.disabled.
        Box(
            Modifier
                .offset(y = LINE_Y.dp)
                .width(pw)
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Accent, radius = 1.dp, color = if (enabled) null else colors.disabled),
        )
        Row(Modifier.width(pw), horizontalArrangement = Arrangement.Start) {
            items.forEachIndexed { i, label ->
                SegmentItem(
                    label,
                    i == selected,
                    enabled,
                    sw,
                    focus = focus[i],
                    // The row's start is its left only left to right, as the items' places are mirrored.
                    next = if (ltr) Key.DirectionRight else Key.DirectionLeft,
                    previous = if (ltr) Key.DirectionLeft else Key.DirectionRight,
                    onStep = { step -> focus[(i + step).mod(items.size)].requestFocus() },
                ) { onSelect(i) }
            }
        }
        // Dividers over the pressed cells, as the prototype's scene orders them. Drawn here rather than placed: they
        // stand at half a pixel (`X + sw + 0.5`), which a placed box would round away, and the medium and the light
        // touch no divider.
        val divider = colors.divider
        Box(
            Modifier.matchParentSize().drawBehind {
                for (i in 1 until n) {
                    drawRect(
                        divider,
                        Offset((sw * i + 0.5.dp).toPx(), DIVIDER_Y.dp.toPx()),
                        Size(
                            FieldTokens.Shape.DIVIDER_WIDTH.dp
                                .toPx(),
                            DIVIDER_H.dp.toPx(),
                        ),
                    )
                }
            },
        )
        if (pos != null) {
            Box(
                Modifier
                    .offset(x = sw * pos, y = (LINE_Y + FieldTokens.Shape.LINE - FieldTokens.Shape.SELECT_BAR).dp)
                    .size(sw + 2.dp, FieldTokens.Shape.SELECT_BAR.dp)
                    .then(
                        if (enabled) {
                            Modifier.fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f)
                        } else {
                            Modifier.fieldShape(
                                FieldShapeKind.Block,
                                radius = 1.dp,
                                edgeColor = colors.disabled,
                                color = colors.surface,
                            )
                        },
                    ),
            )
        }
    }
}

/**
 * The bar's place, eased over `field.morph`, or the selection itself under reduced motion (the engine's `tw` without
 * `keep`); `null` while [selected] is not one of the [count] items, which draws no bar (B-89). A bar that arrives from
 * none stands at once where it is chosen, with no run from outside. The navigation bar's rule (`FieldNavigation.kt`).
 */
@Composable
private fun segmentPosition(
    selected: Int,
    count: Int,
): Float? {
    val valid = selected in 0 until count
    val eased = remember { Animatable(selected.coerceAtLeast(0).toFloat()) }
    var placed by remember { mutableStateOf(valid) }
    LaunchedEffect(selected, valid) {
        if (!valid) {
            placed = false
        } else if (!placed) {
            eased.snapTo(selected.toFloat())
            placed = true
        } else {
            eased.animateTo(selected.toFloat(), tween(FieldTokens.Field.MORPH_MS.toInt(), easing = SmoothstepEasing))
        }
    }
    return when {
        !valid -> null
        FieldTheme.reducedMotion || !placed -> selected.toFloat()
        else -> eased.value
    }
}

/** Tabs: the segmented control under another name, as the component page says («тот же компонент»). */
@Composable
public fun FieldTabs(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FieldSegmented(items, selected, onSelect, modifier, enabled)
}

@Composable
private fun SegmentItem(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    width: Dp,
    focus: FocusRequester,
    next: Key,
    previous: Key,
    onStep: (Int) -> Unit,
    onClick: () -> Unit,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val state = rememberFieldControlState()
    val pressedNow by state.source.collectIsPressedAsState()
    val held by animateFloatAsState(
        if (pressedNow && enabled) 1f else 0f,
        tween(if (reduced) 0 else PRESS_MS, easing = SmoothstepEasing),
        label = "held",
    )
    Box(
        Modifier
            .width(width)
            .height(HEIGHT.dp)
            .semantics { this.selected = selected }
            .focusRequester(focus)
            // The arrows along the row move the focus to the neighbouring item, wrapping; they select nothing, which
            // Enter and Space do (B-89, D14; the navigation bar's rule).
            .onKeyEvent { e ->
                val step =
                    when {
                        e.type != KeyEventType.KeyDown -> 0
                        e.key == next -> 1
                        e.key == previous -> -1
                        else -> 0
                    }
                if (step != 0) onStep(step)
                step != 0
            }.fieldClickable(state, onClick, enabled, Role.Tab),
    ) {
        // The pressed cell: the accent fill, flat, 1 dp in from the item's left, the item's width, 44 tall.
        Box(
            Modifier
                .offset(x = 1.dp)
                .size(width, LINE_Y.dp)
                .fieldShape(FieldShapeKind.Flat, radius = 0.dp, color = colors.accentFill, alpha = held),
        )
        // Events, the press and the ring live on an invisible box where the page draws the ring around.
        Box(
            Modifier
                .offset(x = RING_LEFT.dp, y = RING_TOP.dp)
                .size(width - RING_TRIM.dp, RING_H.dp)
                .fieldControlShape(state, enabled = enabled, radius = 0.dp, visible = false),
        )
        // A word that fits its cell stands centred in all of it; one that does not ends in an ellipsis 8 dp in from
        // each side, clear of the divider and the next word (B-89).
        val style = FieldTheme.typography.tab
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val natural = remember(label, style, density) { measurer.measure(label.uppercase(), style).size.width }
        val side = if (natural <= with(density) { width.roundToPx() }) 0.dp else LABEL_SIDE.dp
        FieldLabel(
            label.uppercase(),
            style.copy(
                color =
                    when {
                        !enabled -> colors.disabled

                        // Words on the pressed cell's accent fill are the text colour (`color.rules.onAccentFill`,
                        // B-64), for as long as any of the fill is drawn: a press that ends without a click lets
                        // the fill fade after the press is gone (B-89).
                        selected || pressedNow || held > 0f -> colors.text

                        else -> colors.muted
                    },
            ),
            Modifier
                .fillMaxWidth()
                .padding(start = side, top = LABEL_TOP.dp, end = side),
        )
    }
}

/** The label's line stands 9 dp from the top: the page centres its 20 dp line in the 38 dp above the bar. */
private const val LABEL_TOP = 9

/**
 * A label longer than its cell keeps 8 dp from each side of it, the ring's own inset, and ends in an ellipsis inside
 * them, so a long word never runs into the divider or the next word; a word that fits keeps the whole cell, so none
 * is cut that would fit (B-89, D14: the page draws only short words). Under no width, the room either side of the
 * widest word.
 */
private const val LABEL_SIDE = RING_LEFT

/**
 * A group of buttons (components.json `button-group`): tonal buttons side by side 8 dp apart, which never grow
 * together. [itemWidth] gives each the same width; by default each takes its label's.
 */
@Composable
public fun FieldButtonGroup(
    items: List<String>,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    itemWidth: Dp? = null,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, label ->
            FieldButton(
                label,
                { onClick(i) },
                if (itemWidth != null) Modifier.width(itemWidth) else Modifier,
                style = FieldButtonStyle.Tonal,
                enabled = enabled,
            )
        }
    }
}
