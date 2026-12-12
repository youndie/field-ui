package io.github.youndie.field.components

import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction

/**
 * A [TextFieldState] that a caller's `value` and `onValueChange` stay in charge of.
 *
 * Compose 1.13 deprecated the value-based `BasicTextField`, and the kit's fields keep that controlled API. The field
 * edits [state]; [input] hands every edit to the caller in the same call that makes it, so the caller's state has it
 * before anything recomposes; and whatever the caller then holds is written back into the field. An edit the caller
 * refuses or rewrites (a filter, a length limit) is undone or rewritten on the next frame, as with the old overload,
 * and a value the caller changes on its own (the search's clear button, a picked suggestion) shows up in the field
 * with the caret at its end.
 */
internal class ControlledText(
    val state: TextFieldState,
    val input: InputTransformation,
)

/**
 * The controlled text for [value]; the caret first stands at [initialSelection] — the text field's at the start, as the
 * value-based field put it, the search's at the end (B-89, F-text-field-08).
 */
@Composable
internal fun rememberControlledText(
    value: String,
    onValueChange: (String) -> Unit,
    initialSelection: TextRange = TextRange.Zero,
): ControlledText {
    val state = remember { TextFieldState(value, initialSelection) }
    val current = rememberUpdatedState(onValueChange)
    val controlled = remember(state) { ControlledText(state, ReportEdits(current)) }
    // Read in composition on purpose: an edit the caller did not take changes the text and not the caller's value, and
    // this read is what brings the field back here to be corrected.
    val shown = state.text.toString()
    SideEffect {
        if (shown != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    return controlled
}

private class ReportEdits(
    private val onValueChange: State<(String) -> Unit>,
) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val next = asCharSequence().toString()
        if (next != originalText.toString()) onValueChange.value(next)
    }
}

/**
 * The caller's [KeyboardActions] for the state-based field: the action of the IME button [keyboardIme] shows — `Done`
 * for a single line left at `Default`, as the value-based field resolved it — and `defaultKeyboardAction` inside it runs
 * the field's own default. No action for that button, no handler: the field does its default, as before.
 */
@Composable
internal fun KeyboardActions.handler(
    keyboardIme: ImeAction,
    singleLine: Boolean,
): KeyboardActionHandler? {
    val ime = if (keyboardIme == ImeAction.Default && singleLine) ImeAction.Done else keyboardIme
    val action =
        when (ime) {
            ImeAction.Done -> onDone
            ImeAction.Go -> onGo
            ImeAction.Next -> onNext
            ImeAction.Previous -> onPrevious
            ImeAction.Search -> onSearch
            ImeAction.Send -> onSend
            else -> null
        }
    val current = rememberUpdatedState(action)
    val handler =
        remember {
            KeyboardActionHandler { performDefault ->
                val run = current.value
                if (run == null) {
                    performDefault()
                } else {
                    val scope =
                        object : KeyboardActionScope {
                            override fun defaultKeyboardAction(imeAction: ImeAction) = performDefault()
                        }
                    run(scope)
                }
            }
        }
    return if (action == null) null else handler
}
