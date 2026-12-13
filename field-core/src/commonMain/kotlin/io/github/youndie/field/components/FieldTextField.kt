package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import kotlin.math.roundToInt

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

/** The value row's text stands 2 dp in from its top and bottom: a line of `type.body`, 24, in the row's 28. */
private val VALUE_PAD = (VALUE_H - FieldTokens.Type.Body.lineHeight) / 2

/** `type.body`'s line, the one a row of 28 is drawn for. */
private val BODY_LINE = FieldTokens.Type.Body.lineHeight

private const val LABEL_ID = "label"
private const val VALUE_ID = "value"
private const val ICON_ID = "icon"
private const val LINE_ID = "line"

/** The helper's text drawn: the app's, or the one fading out after the app dropped it. */
private class ShownHelper(
    initial: String?,
) {
    var text by mutableStateOf(initial)
}

/** Where the line stands in the field, in px, written by its layout and read by the jolt's position. */
private class DrawnLine {
    var lineTop: Int? = null
}

/** The value and the status icon stand 4 dp in (R4-TextInputs: the value at +4, the icon's 24 at the right less 4). */
private const val INSET = 4

/** components.json `text-field`: «подсказка 12 / 16 ниже», 4 dp under the line (R4-TextInputs: at +56). */
private const val HELPER_TOP = 56

/**
 * The label: `type.section` as it is, 12 / 16 · 700 in capitals at 0.08 em (components.json `text-field` since
 * 2026-11-21; the sheets' 0.06 was their mistake, B-67).
 */
private val LABEL = FieldTokens.Type.Section

/** The helper: 12 / 16 · 400 (components.json `text-field`). */
private val HELPER = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 400, caps = false, tracking = 0.0)

/** The line's colour turns over 160 ms (the prototype's `tw('ferr', …, 160)`, `tw('fok', …, 160)`). */
private const val TURN_MS = 160

/**
 * A text field (B-44; components.json `text-field`): a [label] in small capitals, the value in `type.body` 4 dp in,
 * a 2 dp line under it with ticks 1.5 × 6 at its ends, and a [helper] under the line — in a room of one line kept
 * for it whether there is one or not, its text fading in and out over `overlay.fade`. The line is `color.line`,
 * the accent while focused, `color.error` with [FieldTextFieldStatus.Error] and `color.success` with
 * [FieldTextFieldStatus.Success], turning over 160 ms; an error or a success shows its icon at the right and sends
 * `medium.jolt` or `medium.swell` from the line's middle when it arrives. Focused, the line lights its surroundings
 * as a light source; under a mouse, faintly. The caret is the platform's in the accent: Compose lets a caller set its
 * colour, not its width — 2 dp on Android and iOS, 1 dp on the desktop (the designer's 43, B-105). The whole field
 * takes the pointer and the focus. Disabled, the line and the value are `color.disabled`, and it lights nothing.
 *
 * [outputTransformation] changes how the value is drawn, not the value: a password's dots, a grouping of digits. It
 * took the place of the `VisualTransformation` Compose 1.13 deprecated with the value-based field.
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
    outputTransformation: OutputTransformation? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val density = LocalDensity.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val drawn = remember { DrawnLine() }

    @Composable
    fun turn(on: Boolean): Float {
        val eased by animateFloatAsState(if (on) 1f else 0f, tween(TURN_MS, easing = SmoothstepEasing), label = "line")
        return if (reduced) (if (on) 1f else 0f) else eased
    }
    val fa = turn(focused && enabled)
    val hover = remember { MutableInteractionSource() }
    val light = lineLight(fa, hover, enabled)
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
                        .Offset(c.size.width / 2f, (drawn.lineTop ?: LINE_TOP.dp.roundToPx()) + 1.dp.toPx()),
                )
            }
        at?.let { host?.emit(event, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
    }
    // The helper drawn: the app's, or the one leaving while it fades out. A new text fades in from nothing; the
    // helper's colour follows the status at once, as the prototype's `sty` switches it.
    val shownHelper = remember { ShownHelper(helper) }
    val helperAlpha = remember { Animatable(if (helper != null) 1f else 0f) }
    LaunchedEffect(helper) {
        val fade = tween<Float>(FieldTokens.Motion.OVERLAY_FADE_MS.toInt(), easing = SmoothstepEasing)
        if (helper != null) {
            if (helper != shownHelper.text) {
                shownHelper.text = helper
                helperAlpha.snapTo(0f)
            }
            helperAlpha.animateTo(1f, fade)
        } else {
            helperAlpha.animateTo(0f, fade)
            shownHelper.text = null
        }
    }
    val family = typography.body.fontFamily!!
    // The value row for one line: the page's 28, its line of 24 scaled by the font (B-89, F-text-field-03).
    val row = VALUE_H - BODY_LINE + BODY_LINE * density.fontScale
    // The field edits its own state; the caller's value stays in charge of it (Compose 1.13).
    val text = rememberControlledText(value, onValueChange)
    val onKeyboardAction = keyboardActions.handler(keyboardOptions.imeAction, singleLine)
    FieldSelectionColors {
        BasicTextField(
            text.state,
            modifier
                .fillMaxWidth()
                .onPlaced { coordinates = it }
                .hoverable(hover, enabled)
                .semantics { if (status == FieldTextFieldStatus.Error && helper != null) error(helper) },
            enabled = enabled,
            inputTransformation = text.input,
            textStyle = typography.body.copy(color = if (enabled) colors.text else colors.disabled),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(),
            interactionSource = source,
            // The designer's 43: 2 dp in the accent where the width can be set, else the system's in the accent.
            // `BasicTextField` takes the caret's colour only (its `DefaultCursorThickness` is internal), and a caret
            // drawn by the kit falls outside the field's scroll and off its letter under a transformation (B-59).
            cursorBrush = SolidColor(colors.accent),
            outputTransformation = outputTransformation,
            decorator =
                TextFieldDecorator { inner ->
                    Column {
                        // The page's heights — the label's 16, the value row's 28, the line 2 under it — hold at font
                        // scale 1 and one line; a larger font, or more lines, grows them and moves the line, its ticks
                        // and the helper down, rather than cut the text in a fixed box (B-89, F-text-field-03, -04).
                        Layout({
                            // The label's line is `type.section`'s 16, times the font scale, as its style sets it.
                            Box(Modifier.layoutId(LABEL_ID).height((LABEL_H * density.fontScale).dp)) {
                                if (label != null) {
                                    BasicText(
                                        label.uppercase(),
                                        style = style(LABEL, family, density).copy(color = colors.muted),
                                        maxLines = 1,
                                        // A long label ends in an ellipsis, not cut at a space into a finished phrase
                                        // (B-89, F-text-field-05); so does the placeholder.
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .layoutId(VALUE_ID)
                                    .fillMaxWidth()
                                    .then(
                                        // One line: the row's 28 with `type.body`'s line scaled by the font. More lines:
                                        // as tall as they are, 2 dp above and below, as the one line stands in its 28.
                                        if (singleLine || value.isEmpty()) {
                                            Modifier.height(row.dp)
                                        } else {
                                            Modifier.heightIn(min = row.dp).padding(vertical = VALUE_PAD.dp)
                                        },
                                    ).padding(start = INSET.dp, end = (INSET + 24 + INSET).dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (value.isEmpty() && placeholder != null) {
                                    // Disabled, the placeholder is `color.disabled` with the line, as the search's (B-89,
                                    // F-text-field-06: it stayed the enabled muted under a disabled line).
                                    BasicText(
                                        placeholder,
                                        style =
                                            typography.body.copy(
                                                color = if (enabled) colors.muted else colors.disabled,
                                            ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                            if (enabled && status != FieldTextFieldStatus.Neutral) {
                                Box(Modifier.layoutId(ICON_ID)) {
                                    if (status == FieldTextFieldStatus.Error) {
                                        FieldIcon(FieldIcons.Alert, null, tint = colors.error)
                                    } else {
                                        FieldIcon(FieldIcons.Check, null, tint = colors.success)
                                    }
                                }
                            }
                            Box(Modifier.layoutId(LINE_ID)) { FieldUnderline(lineColour, light) }
                        }) { measurables, c ->
                            val loose = Constraints(maxWidth = c.maxWidth)
                            val labelP = measurables.first { it.layoutId == LABEL_ID }.measure(loose)
                            val valueP = measurables.first { it.layoutId == VALUE_ID }.measure(loose)
                            val iconP = measurables.firstOrNull { it.layoutId == ICON_ID }?.measure(loose)
                            val width = if (c.hasBoundedWidth) c.maxWidth else maxOf(valueP.width, labelP.width)
                            val valueTop = labelP.height + (VALUE_TOP - LABEL_H).dp.roundToPx()
                            val lineTop = valueTop + valueP.height + (LINE_TOP - VALUE_TOP - VALUE_H).dp.roundToPx()
                            val lineP =
                                measurables
                                    .first { it.layoutId == LINE_ID }
                                    .measure(Constraints.fixed(width, (LINE_TOP + 2).dp.roundToPx()))
                            drawn.lineTop = lineTop
                            // The icon stands centred on the first line of the value, 4 dp from the end.
                            val firstLine = row.dp.toPx()
                            layout(width, lineTop + 2.dp.roundToPx()) {
                                labelP.place(0, 0)
                                valueP.place(0, valueTop)
                                iconP?.place(
                                    width - INSET.dp.roundToPx() - iconP.width,
                                    valueTop + ((firstLine - iconP.height) / 2).roundToInt(),
                                )
                                lineP.place(0, lineTop - LINE_TOP.dp.roundToPx())
                            }
                        }
                        // The helper's room is always there, one line of 16 under the line: a helper arriving, changing
                        // or leaving moves nothing under the field, its text fading in or out over `overlay.fade` (the
                        // designer's 25; B-89 F-text-field-14: it pushed the page down 20 dp in one frame). A helper
                        // longer than a line wraps and grows the room.
                        Box(
                            Modifier
                                .padding(top = (HELPER_TOP - LINE_TOP - 2).dp)
                                .heightIn(min = (HELPER.lineHeight * density.fontScale).dp),
                        ) {
                            val text = shownHelper.text
                            if (text != null) {
                                BasicText(
                                    text,
                                    Modifier
                                        .graphicsLayer { alpha = helperAlpha.value }
                                        // A helper leaving is drawn, not said: the field's error is its semantics.
                                        .then(if (helper == null) Modifier.clearAndSetSemantics { } else Modifier),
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
                    }
                },
        )
    }
}

/**
 * Selected text in the kit's colours (B-89, F-text-field-02; D14 — the page draws no selection): the accent's fill
 * behind it, `--acc-dim`, under `color.text` at 9.9:1 dark and 10.1:1 light, and the handles in the accent. Without
 * it a selection was the toolkit's blue in every accent and theme.
 */
@Composable
internal fun FieldSelectionColors(content: @Composable () -> Unit) {
    val colors = FieldTheme.colors
    val selection =
        remember(colors) { TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accentFill) }
    CompositionLocalProvider(LocalTextSelectionColors provides selection, content = content)
}

/**
 * A hovered field's line lights at R4-TextInputs' half source: its light mask draws the hovered field and search at
 * `#8A8A8A`, 138 / 255 of the focused ones' `#FFFFFF` (the designer's 48, B-105).
 */
private const val HOVER_LIGHT = 138f / 255f

/**
 * How strongly a field's line lights (the designer's 48, as R4-TextInputs draws it; B-105): fully while focused —
 * with the line's own turn to the accent, [focus], so the light never lags its line — and at [HOVER_LIGHT] under a
 * mouse, turning over `press.fade` as a hover does (the designer's 27). A disabled field lights nothing.
 */
@Composable
internal fun lineLight(
    focus: Float,
    hover: MutableInteractionSource,
    enabled: Boolean,
): Float {
    val hovered by hover.collectIsHoveredAsState()
    val on = hovered && enabled
    val eased by animateFloatAsState(
        if (on) 1f else 0f,
        tween(FieldTokens.Motion.PRESS_FADE_MS.toInt(), easing = SmoothstepEasing),
        label = "hover light",
    )
    val h = if (FieldTheme.reducedMotion) (if (on) 1f else 0f) else eased
    return if (enabled) maxOf(focus, h * HOVER_LIGHT) else 0f
}

/**
 * The line of a field and its ticks, in a box whose top is the field's: the prototype's `add('l', X, fy + 50, PW, 2,
 * 1)` and its two ticks at fy + 45, 1.5 × 6, radius 0.5 — for the text field and the combo field (B-41). The line is
 * a light source of strength [light], 0..1 (B-105).
 */
@Composable
internal fun BoxScope.FieldUnderline(
    colour: Color,
    light: Float = 0f,
) {
    Box(
        Modifier
            .offset(y = LINE_TOP.dp)
            .fillMaxWidth()
            .height(2.dp)
            .fieldShape(
                FieldShapeKind.Line,
                radius = 1.dp,
                emission = if (light > 0f) light else null,
                color = colour,
            ),
    )
    // The ticks are 1.5 wide, so their nodes are 2 and the primitive stands at its fraction inside.
    val tick = DpSize(TICK_W.dp, TICK_H.dp)
    Box(
        Modifier
            .offset(y = TICK_TOP.dp)
            .size(2.dp, TICK_H.dp)
            .fieldShape(FieldShapeKind.Line, radius = 0.5.dp, color = colour, exactSize = tick),
    )
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(y = TICK_TOP.dp)
            .size(2.dp, TICK_H.dp)
            .fieldShape(
                FieldShapeKind.Line,
                radius = 0.5.dp,
                color = colour,
                shift = DpOffset((2 - TICK_W).dp, 0.dp),
                exactSize = tick,
            ),
    )
}
