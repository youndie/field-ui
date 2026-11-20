package io.github.youndie.field.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import io.github.youndie.field.shape.FieldShapeKind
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
 * A checkbox (B-37; components.json `checkbox-radio`): a form of 20 on a 48 dp target. Empty, a 1.5 dp edge of the
 * line around the ground; checked, the accent edge and the accent fill, a light source, with the check in the text
 * colour. A press squashes the form by `field.press`, not its mark; disabled, the disabled block, the mark in
 * `color.disabled`.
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
    val colors = FieldTheme.colors
    val mark = if (enabled) colors.text else colors.disabled
    SelectionControl(
        on = state != ToggleableState.Off,
        radius = CHECK_RADIUS,
        role = Role.Checkbox,
        semantics = Modifier.semantics { toggleableState = state },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
    ) {
        when (state) {
            ToggleableState.On -> {
                FieldIcon(FieldIcons.Check, null, tint = mark)
            }

            ToggleableState.Indeterminate -> {
                Box(
                    Modifier.size(FORM.dp).drawBehind {
                        val w = DASH_W.dp.toPx()
                        val h = DASH_H.dp.toPx()
                        drawRect(mark, Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h))
                    },
                )
            }

            ToggleableState.Off -> {}
        }
    }
}

/**
 * A radio button (B-37): a circle of 20 on a 48 dp target, selected with the accent edge and fill and a dot of 9
 * in the accent at its middle; a press squashes the circle, not the dot.
 */
@Composable
public fun FieldRadio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    SelectionControl(
        on = selected,
        radius = FORM / 2,
        role = Role.RadioButton,
        semantics = Modifier.semantics { this.selected = selected },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(DOT.dp)
                    .fieldShape(
                        FieldShapeKind.Accent,
                        radius = (DOT / 2f).dp,
                        color = if (enabled) null else colors.disabled,
                    ),
            )
        }
    }
}

/** The form of a checkbox or a radio on its 48 dp target, with its [mark] centred on it. */
@Composable
private fun SelectionControl(
    on: Boolean,
    radius: Int,
    role: Role,
    semantics: Modifier,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    mark: @Composable () -> Unit,
) {
    val state = rememberFieldControlState(interactionSource)
    Box(
        modifier
            .size(FieldTokens.Shape.TOUCH_MIN.dp)
            .then(semantics)
            .then(if (onClick != null) Modifier.fieldClickable(state, onClick, enabled, role) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Empty, the ground inside the line (`o`); on, the accent fill and edge of a selected block, a source of light.
        Box(
            Modifier
                .size(FORM.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (enabled) FieldShapeKind.Ground else FieldShapeKind.Block,
                    radius = radius.dp,
                    selected = if (on) 1f else 0f,
                ),
        )
        mark()
    }
}
