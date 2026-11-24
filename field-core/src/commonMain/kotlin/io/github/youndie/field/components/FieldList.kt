package io.github.youndie.field.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** components.json `list-item`: «строка 56 на телефоне, 48 в плотных списках». */
private const val LIST_ROW = 56

/** A list row grows with its content up to three lines of text, then an ellipsis (the designer's 42, B-103). */
private const val LIST_LINES = 3

/** List rows: a disabled row keeps the panel's surface, a hovered one is tinted, a row may be deleted. */
internal val LIST_PANEL = PanelStyle(disabledBlock = false, hoverTint = true, deletes = true, lines = LIST_LINES)

/** List rows that open on their actions (B-117): no plate of the engine's and no tearing off; the panel draws its own. */
internal val LIST_REVEAL_PANEL =
    PanelStyle(disabledBlock = false, hoverTint = true, deletes = false, lines = LIST_LINES)

/**
 * One action a [FieldList] row opens on (B-117): an icon button of the kit, named by [label] for a screen reader and
 * listed by it among the row's custom actions. A tap runs [onClick] and closes the row; the list's Delete is not one of
 * these but the list's `onDelete`, which the row shows last, in `color.error`.
 */
@Immutable
public class FieldListAction(
    public val icon: ImageVector,
    public val label: String,
    public val onClick: () -> Unit,
)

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
 * - With [actions] a row opens on them instead of tearing off (B-117), as a messenger's list of chats does: dragged
 *   towards the start past half the actions' width, or flung that way faster than 500 dp a second, it stays open,
 *   torn away and lit as a row held there, with [actions]' icon buttons standing on the plate in the space it left
 *   and, with [onDelete], the list's Delete last, in `color.error`. Short of half, or flung back, it closes over
 *   `field.merge`. A tap on an action runs it and closes the row; Delete flies the row off from where it stands, as
 *   a swipe past 110 dp does, and then calls [onDelete]. One row stands open at a time: opening another, a tap
 *   anywhere on the list (which does nothing else) or the list moving under it — a scroll — closes it. On a focused
 *   row the arrow towards the start opens it and puts the focus on its first action, the other arrow or Escape closes
 *   it (from an action too, the focus back on the row); Delete and Backspace still delete. A screen reader finds
 *   every action, Delete included, among the row's custom actions, open or not. A row whose [actions] are empty and
 *   with no [onDelete] does not move. With [actions], [onDelete] is only the Delete action: no row tears off.
 *
 * Rows with [onClick], [onDelete] or [actions] are at least `touch.min` tall. Under reduced motion no neck is drawn and
 * a row returns, opens, closes, leaves and arrives at once.
 *
 * @param key a stable key per item: a row's drag, removal and arrival follow it
 * @param actions the actions a row opens on, per item; `null` keeps the swipe of [onDelete] that tears a row off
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
    actions: ((T) -> List<FieldListAction>)? = null,
    row: @Composable BoxScope.(item: T) -> Unit,
) {
    SwipePanel(
        items = items,
        key = key,
        rowHeight = rowHeight,
        modifier = modifier,
        style = if (actions != null) LIST_REVEAL_PANEL else LIST_PANEL,
        actions = actions,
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
