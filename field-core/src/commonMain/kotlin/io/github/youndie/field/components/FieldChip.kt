package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.type.FieldLabel

/** components.json `chip`: «высота 34», radius 2, «отступ 12, значок 24», «14 / 20». */
private const val HEIGHT = 34
private const val PADDING = 12

/** A leading icon stands 8 dp in and the label 6 after it; an input chip's remove is 36 wide at its end (R4-Selection, «Виды»). */
private const val ICON_START = 8
private const val ICON_GAP = 6
private const val REMOVE = 36

/** A leading icon's size; a filter chip's check grows in from 60 % of it as it fades in (B-80). */
private const val ICON = 24
private const val ICON_FROM = 0.6f

/** The prototype's chip turns selected over 160 ms (`tw('chip' + i, s.chip[i], 160)`): `motion.select.change`. */
private const val TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/**
 * A chip (B-38; components.json `chip`, the medium prototype's `chip`): a block 34 tall, as wide as its [label]
 * 12 dp in either side — the label at the wider of its two weights, so the selection never moves its end (B-89) — (or
 * as the [modifier] makes it, the label centred), the label in 14 / 20 — muted at 400, and
 * in the text colour at 500 when [selected], the block then the accent edge and fill, a source, turning over 160 ms.
 * A press squashes it; its touch target is 48.
 */
@Composable
public fun FieldChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ChipImpl(selected, onClick, label, modifier, enabled, interactionSource, centred = true, selectable = true)
}

/**
 * A filter chip (B-38): the chip, with the check 8 dp in before its label while [selected]. The check comes and goes
 * with the selection's turn, 160 ms: its place widens from the padding's 12 dp to 38 and it fades and grows in, so the
 * chip widens with it rather than jumping (B-80; at once under reduced motion).
 */
@Composable
public fun FieldFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ChipImpl(
        selected,
        onClick,
        label,
        modifier,
        enabled,
        interactionSource,
        centred = false,
        leading = FieldIcons.Check,
        leadingWithSelection = true,
        selectable = true,
    )
}

/** An assist chip (B-38): an action, its [icon] in `color.muted` 8 dp in and its label in the text colour after it. */
@Composable
public fun FieldAssistChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ChipImpl(
        false,
        onClick,
        label,
        modifier,
        enabled,
        interactionSource,
        centred = false,
        leading = icon,
        labelColour = FieldTheme.colors.text,
    )
}

/** A suggestion chip (B-38): its label muted and centred, as the page draws it. */
@Composable
public fun FieldSuggestionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ChipImpl(false, onClick, label, modifier, enabled, interactionSource, centred = true)
}

/**
 * An input chip (B-38): its label in the text colour 12 dp in and a remove button with the close icon in
 * `color.muted` across its last 36 dp, which calls [onRemove] — its touch target 48, wider than the chip's end.
 */
@Composable
public fun FieldInputChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = FieldTheme.colors
    ChipImpl(
        false,
        onClick ?: {},
        label,
        modifier,
        enabled,
        null,
        centred = false,
        labelColour = colors.text,
        clickable = onClick != null,
        trailing = {
            val remove = rememberFieldControlState()
            val focused by remove.source.collectIsFocusedAsState()
            // The remove's ring stands inside the chip around its 36 × 34, not around its 48 dp target, which would
            // cross the label and stand past the chip (B-89, D14): the stroke centred `focus.offset` in.
            Box(
                Modifier
                    .width(REMOVE.dp)
                    .height(HEIGHT.dp)
                    .fieldFocusRing(
                        focused && enabled && !remove.byPointer,
                        FieldTokens.Shape.RADIUS.dp,
                        colors.focus,
                        inset = FieldTokens.Field.FOCUS_OFFSET.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .requiredSize(FieldTokens.Shape.TOUCH_MIN.dp)
                        .semantics(mergeDescendants = true) {}
                        .fieldClickable(remove, onRemove, enabled, Role.Button)
                        .fieldControlShape(remove, enabled = enabled, radius = 2.dp, visible = false, ring = false),
                    contentAlignment = Alignment.Center,
                ) {
                    FieldIcon(
                        FieldIcons.Close,
                        FieldTheme.strings.clear,
                        tint = if (enabled) colors.muted else colors.disabled,
                    )
                }
            }
        },
    )
}

@Composable
private fun ChipImpl(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    centred: Boolean,
    leading: ImageVector? = null,
    labelColour: Color? = null,
    clickable: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    leadingWithSelection: Boolean = false,
    selectable: Boolean = false,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val state = rememberFieldControlState(interactionSource)
    val pressed by state.source.collectIsPressedAsState()
    val eased by animateFloatAsState(
        if (selected) 1f else 0f,
        tween(TURN_MS, easing = SmoothstepEasing),
        label = "chip",
    )
    val s = if (reduced) (if (selected) 1f else 0f) else eased
    // The press fill as the shape draws it (`held`, 70 ms): a press that ends without a click fades it out after the
    // press is over, and the selection's fill fades over the turn once unselected; the words and the icon on either
    // stay the text colour while any of it is drawn (B-64, B-89). The weight still turns at once, as the page's `sty`.
    val heldEased by animateFloatAsState(
        if (pressed && enabled) 1f else 0f,
        tween(PRESS_MS, easing = SmoothstepEasing),
        label = "held",
    )
    val held = if (reduced) (if (pressed && enabled) 1f else 0f) else heldEased
    val onFill = selected || pressed || held > 0f || s > 0f
    val text =
        when {
            !enabled -> colors.disabled
            onFill -> colors.text
            else -> labelColour ?: colors.muted
        }
    val style =
        FieldTheme.typography.label.copy(
            color = text,
            fontWeight =
                if (selected &&
                    enabled
                ) {
                    FontWeight.Medium
                } else {
                    FontWeight.Normal
                },
        )
    // A chip that turns selected sets its word at 500 in the frame of the click (the page's `sty`); its width is the
    // word's at the wider of its two weights, so a selection never moves its end, nor the chips after it (B-89, D14).
    val base = FieldTheme.typography.label
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val reserve =
        if (!selectable) {
            0
        } else {
            remember(label, base, density, measurer) {
                listOf(FontWeight.Normal, FontWeight.Medium).maxOf {
                    measurer.measure(label, base.copy(fontWeight = it), maxLines = 1, density = density).size.width
                }
            }
        }
    TouchTarget(
        modifier
            .semantics { this.selected = selected }
            .then(if (clickable) Modifier.fieldClickable(state, onClick, enabled, Role.Checkbox) else Modifier),
    ) {
        Box(
            Modifier
                .height(HEIGHT.dp)
                .fieldControlShape(state, enabled = enabled, radius = FieldTokens.Shape.RADIUS.dp, selected = s),
            contentAlignment = Alignment.Center,
            // A centred label takes the chip's whole width, so it centres at a fraction as the page's does.
            propagateMinConstraints = centred && leading == null && trailing == null,
        ) {
            if (centred && leading == null && trailing == null) {
                // As wide as the chip less its padding, so the label centres at Chrome's fractional x (research D19).
                Layout({ FieldLabel(label, style) }) { m, c ->
                    val pad = (2 * PADDING).dp.roundToPx()
                    val room = if (c.hasBoundedWidth) (c.maxWidth - pad).coerceAtLeast(0) else Constraints.Infinity
                    val p =
                        m.single().measure(
                            Constraints(
                                minWidth = maxOf((c.minWidth - pad).coerceAtLeast(0), reserve).coerceAtMost(room),
                                // An unbounded width stays unbounded: less the padding it is no width at all (B-59).
                                maxWidth =
                                    if (c.hasBoundedWidth) {
                                        (c.maxWidth - pad).coerceAtLeast(
                                            0,
                                        )
                                    } else {
                                        Constraints.Infinity
                                    },
                            ),
                        )
                    layout(p.width + pad, p.height) { p.place(pad / 2, 0) }
                }
            } else {
                Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                    if (leading != null) {
                        // Shown in full, or by the selection's turn for a filter chip's check (B-80): its place
                        // goes from the padding to the icon's start, the icon and its gap.
                        val f = if (leadingWithSelection) s else 1f
                        LeadingPlace(f) {
                            Box(Modifier.clipToBounds(), contentAlignment = Alignment.Center) {
                                FieldIcon(
                                    leading,
                                    null,
                                    Modifier
                                        .requiredSize(ICON.dp)
                                        .graphicsLayer {
                                            alpha = f
                                            scaleX = ICON_FROM + (1 - ICON_FROM) * f
                                            scaleY = scaleX
                                        },
                                    tint =
                                        if (!enabled) {
                                            colors.disabled
                                        } else if (onFill) {
                                            colors.text
                                        } else {
                                            colors.muted
                                        },
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(PADDING.dp))
                    }
                    ChipLabel(label, style, (if (trailing != null) REMOVE else PADDING).dp, reserve)
                }
                // The remove stands at the chip's end, whatever its width.
                if (trailing != null) Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
            }
        }
    }
}

/**
 * The label of a chip laid out from its start, with [end] kept after it: the end is set aside before the label is
 * measured, so a chip narrower than its words ends the label in an ellipsis instead of drawing it under the remove
 * (B-62). Unbounded, the label takes its own width and the end follows, as a spacer after it did; its box is at least
 * [width] wide, a selectable chip's word at its wider weight (B-89).
 */
@Composable
private fun ChipLabel(
    label: String,
    style: TextStyle,
    end: Dp,
    width: Int,
) {
    Layout({ BasicText(label, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis) }) { m, c ->
        val room = end.roundToPx()
        val max = if (c.hasBoundedWidth) (c.maxWidth - room).coerceAtLeast(0) else Constraints.Infinity
        val p = m.single().measure(Constraints(maxWidth = max, maxHeight = c.maxHeight))
        // The label's box is at least [width] (its word at the wider weight), within the room it has.
        val w = maxOf(p.width, width).coerceAtMost(max)
        layout(w + room, p.height) { p.place(0, 0) }
    }
}

/**
 * A leading icon's place, as one length (B-80, B-89): from the padding's 12 dp to the icon's start, the icon and the
 * gap after it, `12 + 26 · f` dp at the turn [f], rounded once, so the label after it and the chip's end only ever
 * move one way as the turn runs; three pieces each rounded on their own summed to a length that stepped back by a
 * pixel. The icon's box, `24 · f` wide and clipping the icon, stands at the icon's start.
 */
@Composable
private fun LeadingPlace(
    f: Float,
    icon: @Composable () -> Unit,
) {
    Layout(icon) { m, _ ->
        val start = (PADDING + (ICON_START - PADDING) * f).dp
        val total = (start + ((ICON + ICON_GAP) * f).dp).roundToPx()
        val p = m.single().measure(Constraints.fixed((ICON * f).dp.roundToPx(), ICON.dp.roundToPx()))
        layout(total, p.height) { p.place(start.roundToPx(), 0) }
    }
}
