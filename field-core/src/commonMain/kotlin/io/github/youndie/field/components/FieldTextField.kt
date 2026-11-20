package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTypeRole

/** What a text field says of its value: nothing yet, an error, or that it is good. */
public enum class FieldTextFieldStatus {
    Neutral,
    Error,
    Success,
}

/** components.json `text-field`: «высота 52: подпись 16, значение 28, линия 2». */
private const val LABEL_H = 16
private const val VALUE_TOP = 20
private const val VALUE_H = 28
private const val LINE_TOP = 50

/** components.json `text-field`: «засечки 1.5 × 6 по краям линии»; they stand from 45 to 51 (R4-TextInputs). */
private const val TICK_W = 1.5f
private const val TICK_H = 6
private const val TICK_TOP = 45

/** The value and the status icon stand 4 dp in (R4-TextInputs: the value at +4, the icon's 24 at the right less 4). */
private const val INSET = 4

/** components.json `text-field`: «подсказка 12 / 16 ниже», 4 dp under the line (R4-TextInputs: at +56). */
private const val HELPER_TOP = 56

/**
 * The label: 12 / 16 · 700 in capitals, as the page sets it — the row's `type.section` with the page's tracking of
 * 0.06 em rather than the role's 0.08 (research D14).
 */
private val LABEL = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 700, caps = true, tracking = 0.06)

/** The helper: 12 / 16 · 400 (components.json `text-field`). */
private val HELPER = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 400, caps = false, tracking = 0.0)

/** The line's colour turns over 160 ms (the prototype's `tw('ferr', …, 160)`, `tw('fok', …, 160)`). */
private const val TURN_MS = 160

/**
 * A text field (B-44; components.json `text-field`): a [label] in small capitals, the value in `type.body` 4 dp in,
 * a 2 dp line under it with ticks 1.5 × 6 at its ends, and a [helper] under the line. The line is `color.line`,
 * the accent while focused, `color.error` with [FieldTextFieldStatus.Error] and `color.success` with
 * [FieldTextFieldStatus.Success], turning over 160 ms; an error or a success shows its icon at the right and sends
 * `medium.jolt` or `medium.swell` from the line's middle when it arrives. The whole field takes the pointer and the
 * focus. Disabled, the line and the value are `color.disabled`.
 */
@Composable
public fun FieldTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    status: FieldTextFieldStatus = FieldTextFieldStatus.Neutral,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    val density = LocalDensity.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    @Composable
    fun turn(on: Boolean): Float {
        val eased by animateFloatAsState(if (on) 1f else 0f, tween(TURN_MS, easing = SmoothstepEasing), label = "line")
        return if (reduced) (if (on) 1f else 0f) else eased
    }
    val fa = turn(focused && enabled)
    val fe = turn(status == FieldTextFieldStatus.Error)
    val fo = turn(status == FieldTextFieldStatus.Success)
    val lineColour =
        if (!enabled) {
            colors.disabled
        } else {
            colors.line
                .rgb()
                .mix(colors.accent.rgb(), fa.toDouble())
                .mix(colors.error.rgb(), fe.toDouble())
                .mix(colors.success.rgb(), fo.toDouble())
                .color()
        }
    // An error arriving jolts the medium, a success swells it, from the line's middle (the prototype's `validate`).
    var last by remember { mutableStateOf(status) }
    LaunchedEffect(status) {
        if (status == last) return@LaunchedEffect
        last = status
        val c = coordinates ?: return@LaunchedEffect
        val event =
            when (status) {
                FieldTextFieldStatus.Error -> FieldEvent.Jolt
                FieldTextFieldStatus.Success -> FieldEvent.Swell
                FieldTextFieldStatus.Neutral -> return@LaunchedEffect
            }
        val at =
            with(density) {
                host?.positionOf(
                    c,
                    androidx.compose.ui.geometry
                        .Offset(c.size.width / 2f, (LINE_TOP + 1).dp.toPx()),
                )
            }
        at?.let { host?.emit(event, it.x.toDouble(), it.y.toDouble()) }
    }
    val family = typography.body.fontFamily!!
    BasicTextField(
        value,
        onValueChange,
        modifier
            .fillMaxWidth()
            .onPlaced { coordinates = it }
            .semantics { if (status == FieldTextFieldStatus.Error && helper != null) error(helper) },
        enabled = enabled,
        textStyle = typography.body.copy(color = if (enabled) colors.text else colors.disabled),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        interactionSource = source,
        cursorBrush = SolidColor(colors.accent),
        decorationBox = { inner ->
            Column {
                Box(Modifier.fillMaxWidth().height((LINE_TOP + 2).dp)) {
                    if (label != null) {
                        BasicText(
                            label.uppercase(),
                            Modifier.height(LABEL_H.dp),
                            style = style(LABEL, family, density).copy(color = colors.muted),
                            maxLines = 1,
                        )
                    }
                    Box(
                        Modifier
                            .offset(y = VALUE_TOP.dp)
                            .fillMaxWidth()
                            .height(VALUE_H.dp)
                            .padding(start = INSET.dp, end = (INSET + 24 + INSET).dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            BasicText(placeholder, style = typography.body.copy(color = colors.muted), maxLines = 1)
                        }
                        inner()
                    }
                    if (enabled && status != FieldTextFieldStatus.Neutral) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-INSET).dp, y = (VALUE_TOP + (VALUE_H - 24) / 2).dp),
                        ) {
                            if (status == FieldTextFieldStatus.Error) {
                                FieldIcon(FieldIcons.Alert, null, tint = colors.error)
                            } else {
                                FieldIcon(FieldIcons.Check, null, tint = colors.success)
                            }
                        }
                    }
                    // The prototype's `add('l', X, fy + 50, PW, 2, 1)` and its two ticks at fy + 45, 1.5 × 6, radius 0.5.
                    Box(
                        Modifier
                            .offset(y = LINE_TOP.dp)
                            .fillMaxWidth()
                            .height(2.dp)
                            .fieldShape(FieldShapeKind.Line, radius = 1.dp, color = lineColour),
                    )
                    // The ticks are 1.5 wide, so their nodes are 2 and the primitive stands at its fraction inside.
                    val tick = DpSize(TICK_W.dp, TICK_H.dp)
                    Box(
                        Modifier
                            .offset(y = TICK_TOP.dp)
                            .size(2.dp, TICK_H.dp)
                            .fieldShape(FieldShapeKind.Line, radius = 0.5.dp, color = lineColour, exactSize = tick),
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(y = TICK_TOP.dp)
                            .size(2.dp, TICK_H.dp)
                            .fieldShape(
                                FieldShapeKind.Line,
                                radius = 0.5.dp,
                                color = lineColour,
                                shift = DpOffset((2 - TICK_W).dp, 0.dp),
                                exactSize = tick,
                            ),
                    )
                }
                if (helper != null) {
                    BasicText(
                        helper,
                        Modifier.padding(top = (HELPER_TOP - LINE_TOP - 2).dp),
                        style =
                            style(HELPER, family, density).copy(
                                color =
                                    if (enabled &&
                                        status == FieldTextFieldStatus.Error
                                    ) {
                                        colors.error
                                    } else {
                                        colors.muted
                                    },
                            ),
                    )
                }
            }
        },
    )
}
