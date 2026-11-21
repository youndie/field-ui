package io.github.youndie.field.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** components.json `bottom-app-bar`: «высота 72», «линия 2 по верху, кнопки 48, FAB Ø 48». */
private const val BAR_H = 72
private const val FAB_D = 48

/** The page's bar (R4-Navigation): the actions from 8 dp in, 48 apart; the FAB 16 dp from the end, centred. */
private const val ACTIONS_START = 8
private const val FAB_END = 16

/** components.json `toolbar`: «высота 56, ширина по действиям», radius 28, «отступ 12, кнопки 48». */
private const val TOOLBAR = 56
private const val TOOLBAR_PADDING = 12

/**
 * A bottom app bar (B-34; components.json `bottom-app-bar`): the screen's width, 72 tall, the surface under a 2 dp
 * line along its top; its [actions] — [FieldIconButton]s, each a 48 dp target — from 8 dp in, centred on the bar;
 * with [fabIcon], a FAB of 48 16 dp from the end calling [onFabClick].
 */
@Composable
public fun FieldBottomAppBar(
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    fabIcon: ImageVector? = null,
    fabContentDescription: String? = null,
    onFabClick: () -> Unit = {},
) {
    val colors = FieldTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .height(BAR_H.dp)
            // The plate's fill is the surface by default; a colour given would keep the light off it (B-79).
            .fieldShape(FieldShapeKind.Plain, radius = 0.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Line, radius = 0.dp),
        )
        CompositionLocalProvider(LocalFieldBar provides true) {
            Row(
                Modifier.align(Alignment.CenterStart).padding(start = ACTIONS_START.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        if (fabIcon != null) {
            FabImpl(
                fabIcon,
                fabContentDescription,
                onFabClick,
                Modifier.align(Alignment.CenterEnd).padding(end = FAB_END.dp),
                diameter = FAB_D,
            )
        }
    }
}

/**
 * A floating toolbar (B-34; components.json `toolbar`): a capsule of the block, 56 across, as long as its [content] —
 * [FieldIconButton]s, each a 48 dp target — and 12 dp at either end; a row, or a column when [vertical].
 */
@Composable
public fun FieldToolbar(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = Modifier.fieldShape(FieldShapeKind.Block, radius = (TOOLBAR / 2).dp)
    if (vertical) {
        Column(
            modifier.then(shape).padding(vertical = TOOLBAR_PADDING.dp).width(TOOLBAR.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) { CompositionLocalProvider(LocalFieldBar provides true, content) }
    } else {
        Row(
            modifier.then(shape).padding(horizontal = TOOLBAR_PADDING.dp).height(TOOLBAR.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { CompositionLocalProvider(LocalFieldBar provides true, content) }
    }
}
