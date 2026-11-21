package io.github.youndie.field.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** components.json `list-item`: «строка 56 на телефоне, 48 в плотных списках». */
private const val LIST_ROW = 56

/** List rows: a disabled row keeps the panel's surface, a hovered one is tinted, a row may be deleted. */
private val LIST_PANEL = PanelStyle(disabledBlock = false, hoverTint = true, deletes = true)

/**
 * A list of [items] in one panel (B-26; components.json `list-item`): rows of [rowHeight] grown together with a
 * divider 2 dp in from either side, each [row] laid 16 dp in and centred vertically, in `type.body` by the page.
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
 * - An item added later grows in over `field.merge`, its content fading in over the last 30 %.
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
        keys = items.map(key),
        rowHeight = rowHeight,
        modifier = modifier,
        style = LIST_PANEL,
        // An index past the end is a row the app has just removed, not yet recomposed away (B-76).
        selected = { items.getOrNull(it)?.let(selected) ?: false },
        // Only a selected row stands apart; a pressed one stays in place (B-72).
        separated = { items.getOrNull(it)?.let(selected) ?: false },
        enabled = { items.getOrNull(it)?.let(enabled) ?: false },
        draggable = true,
        onClick = onClick?.let { f -> { i: Int -> items.getOrNull(i)?.let(f) } },
        onDelete = onDelete?.let { f -> { i: Int -> items.getOrNull(i)?.let(f) } },
    ) { row(items[it]) }
}
