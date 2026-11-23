package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.containerPaints
import io.github.youndie.field.draw.drawNeck
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.engine.swipeList
import io.github.youndie.field.engine.swipeListHeight
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.LocalFieldOnAccentFill
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * The card and the panel cards grow into (components.json `card`; R4-Containment, «Карточка»): a block of the
 * surface with a 1.5 dp edge, 88 dp tall at least, 16 dp inside; cards side by side vertically are one panel with
 * dividers, and a card dragged or set apart tears from its neighbours with a neck that narrows under the finger and
 * breaks at 75 % of `card.gap` (the swipe prototype's `scene`, B-12).
 */

/** components.json `card`: «высота от 88». */
private const val CARD_MIN_HEIGHT = 88

/** components.json `card`: «отступ 16». */
private const val CARD_PADDING = 16

/**
 * A selection turns over `motion.select.change` (160 ms), smoothstep: the prototype's `tw('chip', …, 160)`, which the
 * kit's chip and toggle button take for the same block turned selected (D14; the page draws the selected card still;
 * the token since 2026-11-22, B-97).
 */
private const val TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/** The words turn to the text colour once the fill under them is half the accent fill (`cmp-ui-component` §4). */
private const val ON_FILL_FROM = 0.5f

/** The page sets the title's line 16 dp from the top and the subtitle's 8 dp under it (R4-Containment, 176–200, 208–228). */
private const val TITLE_GAP = 8

/** components.json `card`: «заголовок 18 / 24 · 500, подпись 14 / 20» — no type role of tokens.json. */
private val CARD_TITLE = FieldTypeRole(size = 18.0, lineHeight = 24.0, weight = 500, caps = false, tracking = 0.0)
private val CARD_SUBTITLE = FieldTypeRole(size = 14.0, lineHeight = 20.0, weight = 400, caps = false, tracking = 0.0)

/**
 * A card (B-25): a block of the surface, at least 88 dp tall, its [content] 16 dp inside. [selected] lights its
 * neighbours (the accent edge and fill, a light source); with [onClick] it is a control: a press squashes it and
 * sends a tap and a release through the field, the keyboard focuses it with the ring, a mouse over it shows the
 * hand and changes nothing else (research D18). Disabled, it is the disabled block and lights nothing.
 *
 * The content picks its own colours: [FieldTheme.colors] `text`, `muted`, and `disabled` when [enabled] is false. On a
 * selected or pressed card, which stands on the accent fill, every word is `text` and none `muted` (tokens.json
 * `color.rules.onAccentFill`, B-64): `muted` there is under 4.5:1. [FieldTheme.onAccentFill] says which.
 */
@Composable
public fun FieldCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberFieldControlState(interactionSource)
    val pressed by state.source.collectIsPressedAsState()
    // The words turn over with the fill they stand on, as the block draws it: the press eased over 70 ms as the
    // shape eases it, so a release leaves no muted word on a fill still pressed (B-89 F-card-01).
    val pressTarget = if (pressed && enabled) 1f else 0f
    val held by animateFloatAsState(pressTarget, tween(PRESS_MS, easing = SmoothstepEasing), label = "held")
    val reduced = FieldTheme.reducedMotion
    val drawnPress = if (reduced) pressTarget else held
    // The selection turns over 160 ms, as the chip's and the toggle button's do, and at once under reduced motion
    // (B-89 F-card-02, D14). A press that selects hands its fill on: the selection starts from where the press
    // stands, or the card would dip towards rest between the press easing out and the selection easing in.
    val selectTarget = if (selected) 1f else 0f
    val turn = remember { Animatable(selectTarget) }
    LaunchedEffect(selectTarget, reduced) {
        if (reduced) {
            turn.snapTo(selectTarget)
            return@LaunchedEffect
        }
        if (turn.value < held) turn.snapTo(held)
        turn.animateTo(selectTarget, tween(TURN_MS, easing = SmoothstepEasing))
    }
    val drawnSelection = if (reduced) selectTarget else turn.value
    val onFill = drawnSelection >= ON_FILL_FROM || drawnPress >= ON_FILL_FROM
    Column(
        modifier
            .defaultMinSize(minHeight = CARD_MIN_HEIGHT.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics { this.selected = selected }
                        .fieldClickable(state, onClick, enabled, Role.Button)
                } else {
                    Modifier
                },
            ).fieldControlShape(state, enabled = enabled, selected = drawnSelection)
            .padding(CARD_PADDING.dp),
    ) {
        CompositionLocalProvider(LocalFieldOnAccentFill provides onFill) { content() }
    }
}

/**
 * A card of a [title] in 18 / 24 · 500 and a [subtitle] under it in 14 / 20, as the page sets them: muted at rest, the
 * text colour on a selected or pressed card's accent fill (B-64).
 */
@Composable
public fun FieldCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    FieldCard(modifier, onClick, selected, enabled, interactionSource) {
        val colors = FieldTheme.colors
        BasicText(title, style = cardStyle(CARD_TITLE).copy(color = if (enabled) colors.text else colors.disabled))
        if (subtitle != null) {
            Spacer(Modifier.height(TITLE_GAP.dp))
            BasicText(
                subtitle,
                style =
                    cardStyle(CARD_SUBTITLE).copy(
                        color =
                            when {
                                !enabled -> colors.disabled
                                FieldTheme.onAccentFill -> colors.text
                                else -> colors.muted
                            },
                    ),
            )
        }
    }
}

@Composable
private fun cardStyle(role: FieldTypeRole) = style(role, FieldTheme.typography.body.fontFamily!!, LocalDensity.current)

/**
 * A panel of [count] cards grown together (B-25): rows of [rowHeight] with no edge between them and a divider
 * instead, as one block. A row dragged sideways tears away — its gap grows to `card.gap` over 36 dp of drag, it
 * lights fully after 24 dp, and a neck under the finger joins it to its neighbours until the gap passes 75 % — and
 * grows back over `field.merge` when let go. A row [separated] is set apart by the whole gap over `field.split`,
 * and grows back over `field.merge`; its neck stands where the panel was last touched, or in the middle. A row
 * separated when the panel is first composed stands apart from its first frame (B-109).
 *
 * Under reduced motion no neck is drawn and a row returns or parts at once. Each [row] is laid in its row, 16 dp in
 * from either side, centred vertically; it picks its own colours, as [FieldCard]'s content does, and a row that is
 * selected, pressed or lit by its drag stands on the accent fill, which [FieldTheme.onAccentFill] reports (B-64).
 *
 * @param rowHeight every row's height; rows with [onClick] are at least `touch.min` (48 dp) tall
 * @param draggable `false` keeps the rows in place (a panel that only shows)
 * @param onClick makes every row a control: focusable from the keyboard with the ring, clickable
 */
@Composable
public fun FieldCardPanel(
    count: Int,
    modifier: Modifier = Modifier,
    rowHeight: Dp = CARD_MIN_HEIGHT.dp,
    selected: (Int) -> Boolean = { false },
    separated: (Int) -> Boolean = { false },
    enabled: Boolean = true,
    draggable: Boolean = true,
    onClick: ((Int) -> Unit)? = null,
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    SwipePanel(
        items = List(count) { it },
        key = { it },
        rowHeight = rowHeight,
        modifier = modifier,
        style = CARD_PANEL,
        selected = selected,
        separated = separated,
        enabled = { enabled },
        draggable = draggable,
        onClick = onClick,
        onDelete = null,
        row = row,
    )
}

/** Cards in a panel: a disabled panel is the disabled block, a hovered card keeps its shape, nothing is deleted. */
private val CARD_PANEL = PanelStyle(disabledBlock = true, hoverTint = false, deletes = false)
