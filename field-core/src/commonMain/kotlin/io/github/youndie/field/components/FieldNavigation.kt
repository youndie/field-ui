package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel

/*
 * The navigation bar and the navigation rail (components.json `navigation-bar`, `navigation-rail`), as the medium
 * prototype's `scene` builds the bar: a plate of the surface (research X7), a 2 dp accent line along its edge, and a
 * 7 dp accent bar standing on it at the selected item that travels over `field.morph` and is a light source.
 */

/**
 * One destination of a navigation bar, rail or drawer: its [label] (set in capitals in the bar and the rail) and its
 * 24 dp [icon], and a [badge] the destination carries (the designer's 43, B-108): `null` draws none; otherwise the
 * item draws `FieldBadge(badge)` — a number, or the dot for a blank text. In the bar and the rail it is the compact
 * badge on the icon, placed as [FieldBadgedBox] places it (its end 10 dp past the icon's, its top 6 above it, a longer
 * number growing away from the icon); in the drawer the full badge at the row's end. A reader hears it after the label.
 */
@Immutable
public class FieldNavItem(
    public val label: String,
    public val icon: ImageVector,
    public val badge: String? = null,
)

/** components.json `navigation-bar`, `navigation-rail`: «11 / 16 · 500 капс» — no type role of tokens.json; the tracking is the pages' 0.06 em. */
private val NAV_LABEL = FieldTypeRole(size = 11.0, lineHeight = 16.0, weight = 500, caps = true, tracking = 0.06)

/** components.json `navigation-bar`: «высота 64». */
private const val BAR_HEIGHT = 64

/** The bar's selection bar stands 8 dp in from its item's sides (the prototype's `8 + 130 · np`, 114 of 130). */
private const val BAR_INSET = 8

/** The bar's icon stands 14 dp from its top, the label 2 dp under the icon (R4-Navigation: a 58 dp column 6 dp down, centred). */
private const val BAR_ICON_TOP = 14
private const val BAR_LABEL_GAP = 2

/** components.json `navigation-rail`: «ширина 96, пункт 72»; its items 4 dp apart from 4 dp down (R4-Navigation). */
private const val RAIL_WIDTH = 96
private const val RAIL_ITEM = 72
private const val RAIL_GAP = 4

/** components.json `navigation-rail`: «полоса 7 × 56», centred on its item. */
private const val RAIL_BAR = 56

/** The rail's icon 14 dp from its item's top, the label 4 dp under it (R4-Navigation: a 72 dp column, centred, gap 4). */
private const val RAIL_ICON_TOP = 14
private const val RAIL_LABEL_GAP = 4

/** The bar's keyboard ring: 5 dp in at the sides and the bottom, 7 from the top, corner 2 (R4-Navigation, «Фокус»). */
private const val BAR_RING_SIDE = 5
private const val BAR_RING_TOP = 7

/** The rail's keyboard ring and hover: inside the item less the line, 6 dp in for the ring, 2 dp top and bottom for the tint. */
private const val RAIL_RING = 6
private const val RAIL_HOVER = 2

@Composable
private fun navLabel() = style(NAV_LABEL, FieldTheme.typography.body.fontFamily!!, LocalDensity.current)

/**
 * The selection's place, eased over `field.morph`, or the selection itself under reduced motion; `null` while
 * [selected] is not one of the [count] items, which draws no mark (B-89). A mark that arrives from none stands at once
 * where it is chosen, with no run from outside.
 */
@Composable
private fun barPosition(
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

/**
 * A navigation bar (B-35; components.json `navigation-bar`): 64 tall, the [items] sharing its width, a 2 dp accent
 * line along its top and a 7 dp accent bar on it over the [selected] item, travelling to a new one over 280 ms
 * (instantly under reduced motion) and lighting its neighbours. An item is a tab: its icon and its label in 11 / 16
 * capitals, `color.text` when selected or pressed and `color.muted` otherwise; pressed, its cell fills with the accent
 * fill. Left and Right move the keyboard's focus to the neighbouring item (mirrored right to left), wrapping; Enter
 * and Space select. A [selected] that is not one of the [items] draws no mark.
 */
@Composable
public fun FieldNavigationBar(
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pos = barPosition(selected, items.size)
    val focus = remember(items.size) { List(items.size) { FocusRequester() } }
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    BoxWithConstraints(modifier.fillMaxWidth().height(BAR_HEIGHT.dp).fieldShape(FieldShapeKind.Plain, radius = 0.dp)) {
        val n = items.size.coerceAtLeast(1)
        val w = maxWidth / n
        items.forEachIndexed { i, item ->
            NavItem(
                item,
                i == selected,
                { onSelect(i) },
                Modifier.offset(x = w * i).size(w, BAR_HEIGHT.dp),
                cell = { s ->
                    Offset(
                        0f,
                        FieldTokens.Shape.LINE.dp
                            .toPx(),
                    ) to
                        Size(
                            s.width,
                            s.height -
                                FieldTokens.Shape.LINE.dp
                                    .toPx(),
                        )
                },
                ring = { s ->
                    Offset(BAR_RING_SIDE.dp.toPx(), BAR_RING_TOP.dp.toPx()) to
                        Size(s.width - 2 * BAR_RING_SIDE.dp.toPx(), s.height - (BAR_RING_TOP + BAR_RING_SIDE).dp.toPx())
                },
                iconTop = BAR_ICON_TOP.dp,
                labelGap = BAR_LABEL_GAP.dp,
                focus = focus[i],
                next = if (ltr) Key.DirectionRight else Key.DirectionLeft,
                previous = if (ltr) Key.DirectionLeft else Key.DirectionRight,
                onStep = { step -> focus[(i + step).mod(items.size)].requestFocus() },
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Accent, radius = 0.dp),
        )
        if (pos != null) {
            Box(
                Modifier
                    .offset(x = w * pos + BAR_INSET.dp)
                    .size(w - (2 * BAR_INSET).dp, FieldTokens.Shape.SELECT_BAR.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f),
            )
        }
    }
}

/**
 * At least [min] tall, under a smaller bound too: the rail keeps its plate and line under every item and reports the
 * bound's height to its parent, its rest standing past it (B-35, «a rail is at least as tall as its items»; B-89).
 */
private fun Modifier.atLeastTall(min: Dp): Modifier =
    layout { measurable, c ->
        val h = maxOf(c.minHeight, min.roundToPx())
        val p = measurable.measure(c.copy(minHeight = h, maxHeight = maxOf(c.maxHeight, h)))
        layout(p.width, p.height.coerceAtMost(c.maxHeight)) { p.place(0, 0) }
    }

/**
 * A navigation rail for the desktop (B-35; components.json `navigation-rail`): 96 wide, items of 72 four apart from
 * the top, a 2 dp accent line along its right edge and a 7 × 56 accent bar against it at the [selected] item,
 * travelling over 280 ms as the bar's does. A mouse over an item tints it, as the page draws it. It is at least as
 * tall as its items (B-35): in a shorter slot its plate and line run past the slot's end under its last items rather
 * than leave them on the ground (B-89); nothing scrolls them. Up and Down move the keyboard's focus between items,
 * wrapping, as the bar's Left and Right do.
 */
@Composable
public fun FieldNavigationRail(
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pos = barPosition(selected, items.size)
    val focus = remember(items.size) { List(items.size) { FocusRequester() } }
    val pitch = RAIL_ITEM + RAIL_GAP
    Box(
        modifier
            .width(RAIL_WIDTH.dp)
            .atLeastTall((RAIL_GAP + pitch * items.size).dp)
            .fieldShape(FieldShapeKind.Plain, radius = 0.dp),
    ) {
        val line = FieldTokens.Shape.LINE
        items.forEachIndexed { i, item ->
            NavItem(
                item,
                i == selected,
                { onSelect(i) },
                Modifier.offset(y = (RAIL_GAP + pitch * i).dp).size(RAIL_WIDTH.dp, RAIL_ITEM.dp),
                cell = { s ->
                    Offset(0f, RAIL_HOVER.dp.toPx()) to
                        Size(s.width - line.dp.toPx(), s.height - (2 * RAIL_HOVER).dp.toPx())
                },
                ring = { s ->
                    Offset(RAIL_RING.dp.toPx(), RAIL_RING.dp.toPx()) to
                        Size(s.width - line.dp.toPx() - (2 * RAIL_RING).dp.toPx(), s.height - (2 * RAIL_RING).dp.toPx())
                },
                iconTop = RAIL_ICON_TOP.dp,
                labelGap = RAIL_LABEL_GAP.dp,
                focus = focus[i],
                next = Key.DirectionDown,
                previous = Key.DirectionUp,
                onStep = { step -> focus[(i + step).mod(items.size)].requestFocus() },
            )
        }
        // The line runs the rail's whole height whether or not the rail was given one: under no bound (a rail in a
        // scrolled column) `fillMaxHeight` alone has nothing to fill and leaves the line 0 tall (B-89).
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .width(line.dp)
                    .fillMaxHeight()
                    .fieldShape(FieldShapeKind.Accent, radius = 0.dp),
            )
        }
        if (pos != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = (RAIL_GAP + pitch * pos + (RAIL_ITEM - RAIL_BAR) / 2f).dp)
                    .size(FieldTokens.Shape.SELECT_BAR.dp, RAIL_BAR.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f),
            )
        }
    }
}

/**
 * One item of a bar or a rail: a tab the pointer and the keyboard select, its [cell] filled with the accent fill
 * while pressed and tinted under a mouse, its keyboard ring at [ring], its icon [iconTop] from its top and its label
 * [labelGap] under the icon, centred.
 */
@Composable
private fun NavItem(
    item: FieldNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    cell: androidx.compose.ui.graphics.drawscope.DrawScope.(Size) -> Pair<Offset, Size>,
    ring: androidx.compose.ui.graphics.drawscope.DrawScope.(Size) -> Pair<Offset, Size>,
    iconTop: Dp,
    labelGap: Dp,
    focus: FocusRequester,
    next: Key,
    previous: Key,
    onStep: (Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val state = rememberFieldControlState()
    val pressedNow by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val focused by state.source.collectIsFocusedAsState()
    val held by animateFloatAsState(
        if (pressedNow) 1f else 0f,
        tween(if (reduced) 0 else PRESS_MS, easing = SmoothstepEasing),
        label = "held",
    )
    val tint = hoverOverlay(FieldTheme.mode)
    // A mouse's tint comes and goes over `press.fade` and gives way to the press's fill (the designer's 27, B-107).
    val hover = rememberHoverShown(hovered)
    // Words on the accent fill are the text colour (tokens.json `color.rules.onAccentFill`, B-64), for as long as any
    // of the fill is drawn: a press that ends without a click lets the fill fade after the press is gone (B-89).
    val content = if (selected || pressedNow || held > 0f) colors.text else colors.muted
    Box(
        modifier
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = item.label
            }.focusRequester(focus)
            // The arrows along the bar or the rail move the focus to the neighbouring item, wrapping; they select
            // nothing, which Enter and Space do (B-89, D14).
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
            }.fieldClickable(state, onClick, role = Role.Tab)
            // The taps and releases of a control, drawn by nothing: the cell and the ring are this item's own.
            .fieldControlShape(state, radius = 0.dp, visible = false, ring = false)
            .drawBehind {
                val (o, s) = cell(size)
                if (held > 0f) drawRect(colors.accentFill, o, s, alpha = held)
                if (hover > 0f) drawRect(tint, o, s, alpha = hover * (1f - held))
            }.drawWithContent {
                drawContent()
                if (focused && !state.byPointer) {
                    val (o, s) = ring(size)
                    drawRoundRect(
                        colors.focus,
                        o,
                        s,
                        CornerRadius(
                            FieldTokens.Shape.RADIUS.dp
                                .toPx(),
                        ),
                        style =
                            Stroke(
                                FieldTokens.Field.FOCUS_WIDTH.dp
                                    .toPx(),
                            ),
                    )
                }
            },
    ) {
        Box(Modifier.fillMaxWidth().offset(y = iconTop), contentAlignment = Alignment.TopCenter) {
            val badge = item.badge
            if (badge == null) {
                FieldIcon(item.icon, null, tint = content)
            } else {
                // On the icon, as the badge page sets it on the bell (B-108): it takes no room, so nothing moves.
                FieldBadgedBox({ FieldBadge(badge, compact = true) }) { FieldIcon(item.icon, null, tint = content) }
            }
        }
        FieldLabel(
            item.label.uppercase(),
            navLabel().copy(color = content),
            Modifier
                .fillMaxWidth()
                .offset(y = iconTop + FieldTokens.Icons.GRID.dp + labelGap),
        )
    }
}
