package io.github.youndie.field.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager

/** At most this many controls are walked to reach an overlay's other end: a guard, never reached. */
private const val WALK_LIMIT = 1000

/**
 * The keyboard in a modal overlay — the dialog, the bottom sheet, the modal side sheet and drawer (B-30, B-89, B-99):
 * the focus moves in as it opens, onto a [holder] that draws nothing, so no ring shows until a key moves it on; it
 * stays inside while the overlay is open, and Tab and Shift+Tab go round its controls (the designer's answer 32);
 * once the focus has left the holder, the holder is no stop of the round, which would land on nothing visible. As the
 * overlay starts to go, the opener's `returnFocus` takes the focus back.
 */
internal class ModalFocus {
    val holder = FocusRequester()
    var holding by mutableStateOf(true)
    var held = false
}

/**
 * The [ModalFocus] of an overlay shown while [open]: in after a frame as it opens (the holder must be attached before
 * it can take the focus), back to [returnFocus] as it starts to go, not once it has gone, or on disposal while open.
 */
@Composable
internal fun rememberModalFocus(
    open: Boolean,
    returnFocus: FocusRequester?,
): ModalFocus {
    val focus = remember { ModalFocus() }
    val shown by rememberUpdatedState(open)
    LaunchedEffect(open) {
        if (open) {
            // Reopened before it had gone, the holder takes the focus again.
            focus.holding = true
            focus.held = false
            withFrameMillis { }
            focus.holder.requestFocus()
        } else {
            returnFocus?.requestFocus()
        }
    }
    DisposableEffect(returnFocus) { onDispose { if (shown) returnFocus?.requestFocus() } }
    return focus
}

/**
 * The overlay's focus group, on the node that holds the [ModalFocusHolder] and the controls: while [open] the focus
 * does not leave it, and a Tab past the last control goes to the first, a Shift+Tab before the first to the last
 * (B-99, the designer's 32). Leaving, it may go back to the opener.
 */
@Composable
internal fun Modifier.modalFocusGroup(
    focus: ModalFocus,
    open: Boolean,
): Modifier {
    val isOpen by rememberUpdatedState(open)
    val manager = LocalFocusManager.current
    return this
        .onPreviewKeyEvent { e ->
            if (!isOpen || e.type != KeyEventType.KeyDown || e.key != Key.Tab) return@onPreviewKeyEvent false
            val direction = if (e.isShiftPressed) FocusDirection.Previous else FocusDirection.Next
            // The trap below cancels a move out of the group; the round then goes on from its other end, reached by
            // walking back the other way in the group's own Tab order (its 2-D entry would pick by place instead).
            if (!manager.moveFocus(direction)) {
                val back = if (direction == FocusDirection.Next) FocusDirection.Previous else FocusDirection.Next
                var steps = 0
                while (steps < WALK_LIMIT && manager.moveFocus(back)) steps++
            }
            true
        }.focusProperties { onExit = { if (isOpen) cancelFocusChange() } }
        .focusGroup()
}

/** Where the focus lands as the overlay opens: draws nothing, and leaves the Tab round once the focus moves on. */
@Composable
internal fun ModalFocusHolder(focus: ModalFocus) {
    Box(
        Modifier
            .focusRequester(focus.holder)
            .onFocusChanged {
                if (it.isFocused) {
                    focus.held = true
                } else if (focus.held) {
                    focus.holding = false
                }
            }.focusProperties { canFocus = focus.holding }
            .focusable(),
    )
}
