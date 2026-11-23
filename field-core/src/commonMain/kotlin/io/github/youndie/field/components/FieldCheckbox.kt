package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** components.json `checkbox-radio`: «форма 20 × 20», «2 / круг». */
private const val FORM = 20
private const val CHECK_RADIUS = 2

/** components.json `checkbox-radio`: «точка Ø 9». */
private const val DOT = 9

/** The indeterminate mark: a dash 10 × 1.5 in the text colour, centred (R4-Selection, «Частично выбрано»). */
private const val DASH_W = 10f
private const val DASH_H = 1.5f

/**
 * A check or a radio turns over 160 ms, smoothstep — the fill, the edge, the light and the mark together: no
 * prototype has a checkbox, and the kit's selections turn over the chip's `tw('chip' + i, s.chip[i], 160)` (the
 * toggle button, the card, the list row; B-89 F-checks-switch-01, research D14), `motion.select.change` since
 * 2026-11-22 (B-97). At once under reduced motion.
 */
private const val TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/** A selection's turn, 0..1, over [TURN_MS]; the target itself under reduced motion (`tw` without `keep`). */
@Composable
private fun rememberTurn(on: Boolean): Float {
    val target = if (on) 1f else 0f
    val eased by animateFloatAsState(target, tween(TURN_MS, easing = SmoothstepEasing), label = "turn")
    return if (FieldTheme.reducedMotion) target else eased
}

/**
 * A checkbox (B-37; components.json `checkbox-radio`): a form of 20 on a 48 dp target. Empty, a 1.5 dp edge of the
 * line around the ground; checked, the accent edge and the accent fill, a light source, with the check in the text
 * colour, turning over 160 ms with its mark. A press squashes the form by `field.press`, not its mark; disabled, the
 * disabled block, the mark in `color.disabled`.
 */
@Composable
public fun FieldCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    FieldTriStateCheckbox(
        if (checked) ToggleableState.On else ToggleableState.Off,
        onCheckedChange?.let { { it(!checked) } },
        modifier,
        enabled,
        interactionSource,
    )
}

/** A checkbox of three states: [ToggleableState.Indeterminate] draws a dash on the accent, as the page does. */
@Composable
public fun FieldTriStateCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    SelectionTarget(
        role = Role.Checkbox,
        semantics = Modifier.semantics { toggleableState = state },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
    ) { control -> CheckboxForm(state, enabled, control, ring = true) }
}

/**
 * The checkbox's drawing, its form and mark, pressed, lit and waving from [control]: inside [FieldTriStateCheckbox]'s
 * target, or inside a [FieldCheckboxRow] whose row is the press target. [ring] `false` leaves the ring to the row.
 */
@Composable
internal fun CheckboxForm(
    state: ToggleableState,
    enabled: Boolean,
    control: FieldControlState,
    ring: Boolean,
) {
    val colors = FieldTheme.colors
    val mark = if (enabled) colors.text else colors.disabled
    // The check and the dash each fade with their own turn, so one gives way to the other.
    val check = rememberTurn(state == ToggleableState.On)
    val dash = rememberTurn(state == ToggleableState.Indeterminate)
    SelectionForm(rememberTurn(state != ToggleableState.Off), CHECK_RADIUS, enabled, control, ring)
    if (check > 0f) {
        val tint = mark.copy(alpha = mark.alpha * check)
        FieldIcon(FieldIcons.Check, null, Modifier.requiredSize(FieldTokens.Icons.GRID.dp), tint = tint)
    }
    if (dash > 0f) {
        Box(
            Modifier.requiredSize(FORM.dp).drawBehind {
                val w = DASH_W.dp.toPx()
                val h = DASH_H.dp.toPx()
                drawRect(mark, Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h), alpha = dash)
            },
        )
    }
}

/**
 * A radio button (B-37): a circle of 20 on a 48 dp target, selected with the accent edge and fill and a dot of 9
 * in the accent at its middle, turning over 160 ms with the dot; a press or a wave moves the circle, not the dot.
 */
@Composable
public fun FieldRadio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    SelectionTarget(
        role = Role.RadioButton,
        semantics = Modifier.semantics { this.selected = selected },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
    ) { control -> RadioForm(selected, enabled, control, ring = true) }
}

/**
 * The radio's drawing, its circle and dot, pressed, lit and waving from [control]: inside [FieldRadio]'s target, or
 * inside a [FieldRadioRow] whose row is the press target. [ring] `false` leaves the ring to the row.
 */
@Composable
internal fun RadioForm(
    selected: Boolean,
    enabled: Boolean,
    control: FieldControlState,
    ring: Boolean,
) {
    val colors = FieldTheme.colors
    val turn = rememberTurn(selected)
    SelectionForm(turn, FORM / 2, enabled, control, ring)
    // The dot fades with the turn, and leaves the composition once it has turned out. It is the radio's mark, as
    // the check is the checkbox's: a wave moves the circle, not the dot, which at 9 dp it would pull in by half
    // (B-89 F-checks-switch-03; the engine's `med: 0`).
    if (turn > 0f) {
        Box(
            Modifier
                .requiredSize(DOT.dp)
                .fieldShape(
                    FieldShapeKind.Accent,
                    radius = (DOT / 2f).dp,
                    alpha = turn,
                    followsMedium = false,
                    color = if (enabled) null else colors.disabled,
                ),
        )
    }
}

/** A checkbox's or a radio's 48 dp target, the press target, with its [form] centred on it. */
@Composable
private fun SelectionTarget(
    role: Role,
    semantics: Modifier,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    form: @Composable (FieldControlState) -> Unit,
) {
    val state = rememberFieldControlState(interactionSource)
    Box(
        modifier
            .size(FieldTokens.Shape.TOUCH_MIN.dp)
            .then(semantics)
            .then(if (onClick != null) Modifier.fieldClickable(state, onClick, enabled, role) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        form(state)
    }
}

/**
 * The form of a checkbox or a radio. Empty, the ground inside the line (`o`); on, the accent fill and edge of a
 * selected block, a source of light. Its size is the form's whatever the target is given: squeezed, it stands
 * centred, overflowing the target.
 */
@Composable
private fun SelectionForm(
    turn: Float,
    radius: Int,
    enabled: Boolean,
    control: FieldControlState,
    ring: Boolean,
) {
    Box(
        Modifier
            .requiredSize(FORM.dp)
            .fieldControlShape(
                control,
                enabled = enabled,
                kind = if (enabled) FieldShapeKind.Ground else FieldShapeKind.Block,
                radius = radius.dp,
                selected = turn,
                ring = ring,
            ),
    )
}
