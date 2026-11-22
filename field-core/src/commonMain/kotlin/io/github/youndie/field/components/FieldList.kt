package io.github.youndie.field.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** components.json `list-item`: «строка 56 на телефоне, 48 в плотных списках». */
private const val LIST_ROW = 56

/** A list row grows with its content up to three lines of text, then an ellipsis (the designer's 42, B-103). */
private const val LIST_LINES = 3

/** List rows: a disabled row keeps the panel's surface, a hovered one is tinted, a row may be deleted. */
internal val LIST_PANEL = PanelStyle(disabledBlock = false, hoverTint = true, deletes = true, lines = LIST_LINES)

/**
 * A list of [items] in one panel (B-26; components.json `list-item`): rows of [rowHeight] grown together with a
 * divider 2 dp in from either side, each [row] laid 16 dp in and centred vertically, in `type.body` by the page.
 * A row grows with its content, keeping the room a one-line row leaves above and below it (16 dp at 56, 12 at 48),
 * up to three lines of `type.body`: content taller is cut there, and a text laid with [TextOverflow.Ellipsis]
 * ends in an ellipsis on its third line (B-103).
 *
 * - With [onClick] a row is a button: a press squashes it by `field.press` in its place, with no gap, so the list
 *   does not move under the finger; a mouse over it tints it, the keyboard's ring stands inside it. A [selected] row
 *   parts from the panel with `card.gap` above and below over `field.split`, an accent block of its own lighting its
 *   neighbours, and grows back over `field.merge` (components.json `list-item` since 2026-11-21, B-72).
 * - With [onDelete] a row drags sideways: it tears away with the neck, the trash fades in under it in
 *   `color.error`, and let go past 110 dp it flies off over `field.split` and its place closes over `field.merge`;
 *   only then is [onDelete] called, and the app removes the item. An item that stays grows back in. Delete or
 *   Backspace on a focused row, or the screen reader's [io.github.youndie.field.theme.FieldStrings.delete] action,
 *   does the same.
 * - An item added later grows in over `field.merge`, its content fading in over the last 30 %. An item the app
 *   removes otherwise fades over `overlay.fade`, the row and its content, and its place closes over `field.merge`;
 *   the row is drawn from the item last seen and takes no click, drag, key or reader's action meanwhile (B-103).
 * - A row not [enabled] keeps the panel's surface and is neither clicked nor dragged; its content dims itself
 *   (`FieldTheme.colors.disabled`), as the page draws it.
 *
 * Rows with [onClick] or [onDelete] are at least `touch.min` tall. Under reduced motion no neck is drawn and a row
 * returns, leaves and arrives at once.
 *
 * @param key a stable key per item: a row's drag, removal and arrival follow it
 */
@Composable
public fun <T> FieldList(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    rowHeight: Dp = LIST_ROW.dp,
    selected: (T) -> Boolean = { false },
    enabled: (T) -> Boolean = { true },
    onClick: ((T) -> Unit)? = null,
    onDelete: ((T) -> Unit)? = null,
    row: @Composable BoxScope.(item: T) -> Unit,
) {
    SwipePanel(
        items = items,
        key = key,
        rowHeight = rowHeight,
        modifier = modifier,
        style = LIST_PANEL,
        selected = selected,
        // Only a selected row stands apart; a pressed one stays in place (B-72).
        separated = selected,
        enabled = enabled,
        draggable = true,
        onClick = onClick,
        onDelete = onDelete,
        row = row,
    )
}
