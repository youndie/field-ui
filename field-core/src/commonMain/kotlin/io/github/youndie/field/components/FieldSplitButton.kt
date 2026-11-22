package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** components.json `split-button`: «действие 44 × от 116, стрелка 44 × 44, зазор 4», «меню под кнопкой, отступ 6». */
private const val ACTION_MIN = 116
private const val ARROW = 44
private const val GAP = 4
private const val MENU_GAP = 6

/** The menu is at least as wide as a menu (components.json `menu`: «ширина от 200»). */
private const val MENU_MIN = 200

/**
 * A split button (B-18; components.json `split-button`): an action of 44 at least 116 wide — the tonal button, its
 * [text] in `type.label` — and 4 dp after it an arrow of 44 × 44, two blocks that never merge, each on its own
 * 48 dp target. The arrow, named by `FieldStrings.moreActions`, opens the [options] in a list panel 6 dp under the
 * button, at its start, at least 200 wide; the arrow is then the selected block, and stays so while the menu closes,
 * going back with it (B-100). Picking an option calls
 * [onOptionClick] and closes it; Escape and a press outside close it too, and the keyboard's focus moves in. The menu
 * stands at least `overlay.inset` (8 dp) from the window's edge (B-100).
 */
@Composable
public fun FieldSplitButton(
    text: String,
    onClick: () -> Unit,
    options: List<String>,
    onOptionClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    // Disabled while open, it lets its menu go.
    LaunchedEffect(enabled) { if (!enabled) open = false }
    // Composed on while the menu closes (B-82).
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) mounted = true }
    val density = LocalDensity.current
    // The designer's 28 (B-100): the arrow stays open while its menu shows and fades with it as it closes.
    val motion = remember { Animatable(0f) }
    SplitButton(
        text,
        onClick,
        open,
        enabled,
        { open = !open },
        modifier.onSizeChanged { width = it.width },
        openness = openerOpenness(open, mounted, motion.value),
    ) {
        if (open || mounted) {
            val below = with(density) { ((ARROW - FieldTokens.Shape.TOUCH_MIN) / 2 + MENU_GAP).dp.roundToPx() }
            val arrow = with(density) { ARROW.dp.roundToPx() }
            val line =
                with(density) {
                    FieldTokens.Shape.LINE.dp
                        .roundToPx()
                }
            val source = remember(line) { GrowSource(line) }
            val inset = overlayInsetPx()
            Popup(
                popupPositionProvider = remember(below, arrow, inset) { BelowStartOf(below, arrow, inset, source) },
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = open),
            ) {
                PopupKeys(open, { open = false }) {
                    // It grows out of the arrow (components.json `split-button`, B-71).
                    GrowFromSource(source, visible = open, onGone = { mounted = false }, motion = motion) {
                        ComboList(
                            options,
                            -1,
                            { i ->
                                onOptionClick(i)
                                open = false
                            },
                            width = with(density) { maxOf(MENU_MIN.dp, width.toDp()) },
                        )
                    }
                }
            }
        }
    }
}

/** The split button without its menu: for [FieldSplitButton] and its tests. [openness] selects the arrow, 0..1. */
@Composable
internal fun SplitButton(
    text: String,
    onClick: () -> Unit,
    open: Boolean,
    enabled: Boolean,
    onArrowClick: () -> Unit,
    modifier: Modifier = Modifier,
    openness: Float = if (open) 1f else 0f,
    popup: @Composable () -> Unit = {},
) {
    // The focused block stands over its neighbour, so its ring, 5 dp out, lies over the 4 dp gap and the other's edge:
    // the action is lifted unless the arrow, placed after it, has the focus.
    var arrowFocused by remember { mutableStateOf(false) }
    SplitLayout(
        modifier,
        action = {
            ButtonImpl(
                text,
                onClick,
                Modifier.zIndex(if (arrowFocused) 0f else 1f).widthIn(min = ACTION_MIN.dp),
                FieldButtonStyle.Tonal,
                enabled,
            )
        },
        arrow = {
            Box(Modifier.onFocusChanged { arrowFocused = it.hasFocus }) {
                SplitArrow(open, openness, enabled, onArrowClick)
            }
        },
        popup = popup,
    )
}

/** The arrow: the tonal block, or the selected one by [openness] while its menu shows; `expand_more` in the text colour. */
@Composable
private fun SplitArrow(
    open: Boolean,
    openness: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val state = rememberFieldControlState()
    val colors = FieldTheme.colors
    TouchTarget(
        Modifier
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
            .fieldClickable(state, onClick, enabled, Role.DropdownList),
    ) {
        Box(
            Modifier
                .size(ARROW.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (enabled) FieldShapeKind.Block else FieldShapeKind.Disabled,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    selected = openness,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FieldIcon(
                FieldIcons.ExpandMore,
                FieldTheme.strings.moreActions,
                tint = if (enabled) colors.text else colors.disabled,
            )
        }
    }
}

/**
 * The action, and the arrow's target 4 dp after the action's shape: the arrow's 48 dp target reaches 2 dp into the gap,
 * so the layout is as wide as the two shapes and the gap, and the [popup] stands at it.
 */
@Composable
private fun SplitLayout(
    modifier: Modifier,
    action: @Composable () -> Unit,
    arrow: @Composable () -> Unit,
    popup: @Composable () -> Unit,
) {
    Layout({
        action()
        arrow()
        popup()
    }, modifier) { m, c ->
        val gap = GAP.dp.roundToPx()
        val arrowShape = ARROW.dp.roundToPx()
        val a =
            m[0].measure(
                Constraints(
                    // An unbounded width stays unbounded: less the arrow it is no width at all (B-59).
                    maxWidth =
                        if (c.hasBoundedWidth) {
                            (c.maxWidth - gap - arrowShape).coerceAtLeast(
                                0,
                            )
                        } else {
                            Constraints.Infinity
                        },
                    maxHeight = c.maxHeight,
                ),
            )
        val b = m[1].measure(Constraints(maxHeight = c.maxHeight))
        val rest = m.drop(2).map { it.measure(Constraints()) }
        val w = a.width + gap + arrowShape
        val h = maxOf(a.height, b.height)
        layout(w, h) {
            a.place(0, (h - a.height) / 2)
            b.place(a.width + gap - (b.width - arrowShape) / 2, (h - b.height) / 2)
            rest.forEach { it.place(0, 0) }
        }
    }
}

/**
 * A popup at its anchor's start, [below] px under its bottom, or as far over its top where it does not fit below,
 * [inset] px or more from the window's edges (B-100); the arrow, [arrow] px square at the anchor's end, is its [source].
 */
private class BelowStartOf(
    val below: Int,
    val arrow: Int,
    val inset: Int,
    val source: GrowSource,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        // Below the arrow where it fits; above it, with the same 6 dp over the arrow's shape, where it does not (B-75).
        val h = popupContentSize.height
        val x = insetInWindow(anchorBounds.left, popupContentSize.width, windowSize.width, inset)
        val y = belowOrAbove(anchorBounds.bottom + below, anchorBounds.top - below - h, h, windowSize.height, inset)
        return IntOffset(x, y).also { at ->
            // The source is the arrow's shape: the anchor's last 44 dp, centred on its height.
            source.record(anchorBounds, at) { a ->
                val top = a.top + (a.height - arrow) / 2
                IntRect(a.right - arrow, top, a.right, top + arrow)
            }
        }
    }
}
