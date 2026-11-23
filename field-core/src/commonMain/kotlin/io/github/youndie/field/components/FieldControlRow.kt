package io.github.youndie.field.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/*
 * A settings row: a label with a switch, a checkbox or a radio, pressable as a whole (the designer's 43, B-108). The
 * pages set every such row as one `<label>` with the pointer over all of it (R2-S1, R2-D1, R2-S3, R2-D3), and the
 * medium prototype's settings panel takes a press anywhere in a row as the press on its switch (R5-Medium `hit`:
 * `'sw' + floor((y − panelY) / rowH)` across the panel's width): the wave starts where the finger lands, the switch's
 * block is held, and the switch turns on the release.
 */

/** R2-S1-Settings: the label and the switch «gap: 16px». */
private const val SWITCH_GAP = 16

/** R2-S1-Settings: the switch's box of 52 at the row's end, its 48 dp target centred in it (R2-D1: `right: 0`, 52 wide). */
private const val SWITCH_BOX = 52

/** R2-S3-Form: the checkbox's and the radio's box of 24 at the row's start; the form's 48 dp target is centred on it. */
private const val FORM_BOX = 24

/** R2-S3-Form: the option's label 14 after the checkbox's box of 24 (`gap: 14px`). */
private const val CHECK_LABEL_START = 38

/** R2-S3-Form: the choice's label 36 in (`padding-left: 36px`). */
private const val RADIO_LABEL_START = 36

/**
 * A row with a [label] and a switch at its end (the designer's 43, B-108; R2-S1-Settings): the whole row is the
 * switch's press target. A press anywhere in it holds the switch's block and sends the medium its tap from where it
 * lands; the release turns the switch, as a press on the switch does. The label is in `type.body` on one line, ending
 * in an ellipsis 16 dp before the switch's box of 52; the row is at least 48 tall (`touch.min`) and as wide as its
 * label and switch, or what it is given — the screens' rows are 56 tall and fill their column.
 *
 * The keyboard's focus stops on the row, its ring round the row; Space and Enter turn it. A reader meets one switch
 * named by the [label]. Disabled, the label and the switch are in their disabled colours and nothing acts.
 */
@Composable
public fun FieldSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ControlRow(
        label = label,
        role = Role.Switch,
        state = { toggleableState = ToggleableState(checked) },
        onClick = onCheckedChange?.let { { it(!checked) } },
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        labelStart = null,
    ) { control -> SwitchTrack(checked, enabled, control, ring = false) }
}

/**
 * A row with a checkbox at its start and its [label] after it (the designer's 43, B-108; R2-S3-Form «Подключаться
 * автоматически»): the checkbox's form stands in the row's first 24 dp, its target of 48 centred there and so 12 dp
 * past the row's start, the label 38 dp in. The whole row is the press target, as [FieldSwitchRow]'s is: the form is
 * held and waves from where the press lands, and turns on the release. A reader meets one checkbox named by the label.
 */
@Composable
public fun FieldCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val state = if (checked) ToggleableState.On else ToggleableState.Off
    ControlRow(
        label = label,
        role = Role.Checkbox,
        state = { toggleableState = state },
        onClick = onCheckedChange?.let { { it(!checked) } },
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        labelStart = CHECK_LABEL_START.dp,
    ) { control -> CheckboxForm(state, enabled, control, ring = false) }
}

/**
 * A row with a radio at its start and its [label] after it (the designer's 43, B-108; R2-S3-Form «Частота»): as
 * [FieldCheckboxRow], the label 36 dp in. A press anywhere in the row selects it on the release.
 */
@Composable
public fun FieldRadioRow(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    ControlRow(
        label = label,
        role = Role.RadioButton,
        state = { this.selected = selected },
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        labelStart = RADIO_LABEL_START.dp,
    ) { control -> RadioForm(selected, enabled, control, ring = false) }
}

/**
 * One press target for a label and a control: the row holds the control's state, so the control's press, light and
 * wave follow a press anywhere in the row, and the row's coordinates place the wave where the press lands. The
 * control draws no ring and has no node of its own; the row is the one node a reader and the keyboard meet. With
 * [labelStart] `null` the control stands at the row's end, else at its start with the label [labelStart] in.
 */
@Composable
private fun ControlRow(
    label: String,
    role: Role,
    state: SemanticsPropertyReceiver.() -> Unit,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    labelStart: Dp?,
    control: @Composable (FieldControlState) -> Unit,
) {
    val colors = FieldTheme.colors
    val shared = rememberFieldControlState(interactionSource)
    val focused by shared.source.collectIsFocusedAsState()
    Layout(
        content = {
            Box(Modifier.size(FieldTokens.Shape.TOUCH_MIN.dp), contentAlignment = Alignment.Center) { control(shared) }
            BasicText(
                label,
                style = FieldTheme.typography.body.copy(color = if (enabled) colors.text else colors.disabled),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier =
            modifier
                .semantics(mergeDescendants = true) { state() }
                .then(if (onClick != null) Modifier.fieldClickable(shared, onClick, enabled, role) else Modifier)
                .fieldFocusRing(
                    focused && enabled && !shared.byPointer,
                    FieldTokens.Shape.RADIUS.dp,
                    colors.focus,
                ),
    ) { measurables, c ->
        val touch =
            FieldTokens.Shape.TOUCH_MIN.dp
                .roundToPx()
        val target = measurables[0].measure(Constraints.fixed(touch, touch))
        val atEnd = labelStart == null
        // What stands beside the label: the switch's box and its gap at the end, or the form's box and gap at the start.
        val beside = if (atEnd) (SWITCH_BOX + SWITCH_GAP).dp.roundToPx() else labelStart.roundToPx()
        val labelMax = if (c.hasBoundedWidth) (c.maxWidth - beside).coerceAtLeast(0) else Constraints.Infinity
        val text = measurables[1].measure(Constraints(maxWidth = labelMax))
        val width = (text.width + beside).coerceIn(c.minWidth, c.maxWidth)
        val height = maxOf(touch, text.height).coerceIn(c.minHeight, c.maxHeight)
        val v = Alignment.CenterVertically
        layout(width, height) {
            if (atEnd) {
                val box = SWITCH_BOX.dp.roundToPx()
                val x = width - box + Alignment.CenterHorizontally.align(touch, box, layoutDirection)
                text.placeRelative(0, v.align(text.height, height))
                target.placeRelative(x, v.align(touch, height))
            } else {
                // The form centred on the row's first 24 dp: its 48 dp target stands 12 dp past the row's start.
                val box = FORM_BOX.dp.roundToPx()
                target.placeRelative(
                    Alignment.CenterHorizontally.align(touch, box, layoutDirection),
                    v.align(touch, height),
                )
                text.placeRelative(labelStart.roundToPx(), v.align(text.height, height))
            }
        }
    }
}
