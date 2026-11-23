package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/**
 * One action of a bar — [FieldTopAppBar], [FieldBottomAppBar], [FieldToolbar] — given as data, so that the bar can
 * move it into its overflow menu when it does not fit (B-107, the designer's 40): an [icon] button named by [label]
 * while it stands on the bar, a [FieldMenuItem] with that [label] once it is in the menu. [alwaysShown] keeps it on the
 * bar whatever the room; the others are moved into the menu from the end, the last first.
 */
@Immutable
public class FieldBarAction(
    public val icon: ImageVector,
    public val label: String,
    public val onClick: () -> Unit,
    public val enabled: Boolean = true,
    public val alwaysShown: Boolean = false,
)

/** Each action's button is one touch target wide (components.json `top-app-bar`, `bottom-app-bar`, `toolbar`: «кнопки 48»). */
private const val SLOT = FieldTokens.Shape.TOUCH_MIN

/**
 * Which actions go into the overflow menu when [slots] buttons fit (B-107, D14): none when all fit; otherwise one slot
 * is the overflow button's, the actions marked [alwaysShown] keep theirs, and the others keep the slots left from the
 * start, so the ones moved are the last. An action always shown stays even where it leaves no slot for the others.
 */
internal fun barOverflow(
    alwaysShown: List<Boolean>,
    slots: Int,
): List<Boolean> {
    if (alwaysShown.size <= slots) return alwaysShown.map { false }
    var left = (slots - 1).coerceAtLeast(0) - alwaysShown.count { it }
    val inMenu =
        alwaysShown.map { always ->
            when {
                always -> false
                left > 0 -> false.also { left-- }
                else -> true
            }
        }
    return inMenu
}

/**
 * A bar's [actions] in the room its layout gives them, less [reserve]: as many buttons as fit, and the rest behind the
 * overflow button (`FieldIcons.MoreVert`, named by `FieldStrings.moreOptions`), whose [FieldMenu] lists them in their
 * order. A row, or a column when [vertical]; with no bound on the room, every action stands.
 */
@Composable
internal fun BarActions(
    actions: List<FieldBarAction>,
    reserve: Dp = 0.dp,
    vertical: Boolean = false,
) {
    BoxWithConstraints {
        val bounded = if (vertical) constraints.hasBoundedHeight else constraints.hasBoundedWidth
        val room = (if (vertical) maxHeight else maxWidth) - reserve
        val slots = if (bounded) (room.value / SLOT).toInt().coerceAtLeast(0) else Int.MAX_VALUE
        val inMenu = barOverflow(actions.map { it.alwaysShown }, slots)
        val content: @Composable () -> Unit = {
            actions.forEachIndexed { i, a ->
                if (!inMenu[i]) FieldIconButton(a.icon, a.label, a.onClick, enabled = a.enabled)
            }
            if (inMenu.any { it }) OverflowButton(actions.filterIndexed { i, _ -> inMenu[i] })
        }
        if (vertical) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) { content() }
        }
    }
}

/** The overflow button and its menu of the [actions] that did not fit; choosing one closes the menu and acts. */
@Composable
private fun OverflowButton(actions: List<FieldBarAction>) {
    var open by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    Box {
        FieldIconButton(
            FieldIcons.MoreVert,
            FieldTheme.strings.moreOptions,
            { open = true },
            Modifier.focusRequester(focus),
        )
        FieldMenu(open, { open = false }, returnFocus = focus) {
            actions.forEach { a ->
                FieldMenuItem(
                    a.label,
                    {
                        open = false
                        a.onClick()
                    },
                    enabled = a.enabled,
                )
            }
        }
    }
}
