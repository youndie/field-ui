package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-34: the bar's and the toolbar's geometry, their 48 dp targets, and the FAB. */
@OptIn(ExperimentalTestApi::class)
class FieldBottomAppBarBehaviourTest {
    @Test
    fun `the bar is the width and 72 tall, its actions from 8 in, the FAB of 48 16 from the end`() =
        runComposeUiTest {
            var created = 0
            var searched = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(390.dp, 300.dp)) {
                        FieldBottomAppBar(
                            {
                                FieldIconButton(FieldIcons.Search, "Search", { searched++ })
                                FieldIconButton(FieldIcons.Edit, "Edit", {})
                            },
                            Modifier.testTag("bar"),
                            fabIcon = FieldIcons.Add,
                            fabContentDescription = "Create",
                            onFabClick = { created++ },
                        )
                    }
                }
            }
            val d = density.density
            val bar = onNodeWithTag("bar").fetchSemanticsNode().boundsInWindow
            assertEquals(390 * d, bar.width, 0.5f)
            assertEquals(72 * d, bar.height, 0.5f)
            val search = onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInWindow
            val edit = onNodeWithContentDescription("Edit").fetchSemanticsNode().boundsInWindow
            assertEquals(bar.left + 8 * d, search.left, 0.5f, "from 8 dp in")
            assertEquals(48 * d, search.width, 0.5f, "a 48 dp target")
            assertEquals(search.right, edit.left, 0.5f, "48 apart")
            assertEquals(bar.center.y, search.center.y, 0.5f, "centred on the bar")
            val fab = onNodeWithContentDescription("Create").fetchSemanticsNode().boundsInWindow
            assertEquals(48 * d, fab.width, 0.5f, "a FAB of 48")
            assertEquals(bar.right - 16 * d, fab.right, 0.5f, "16 dp from the end")
            assertEquals(bar.center.y, fab.center.y, 0.5f)
            onNodeWithContentDescription("Create").performClick()
            onNodeWithContentDescription("Search").performClick()
            assertEquals(1, created)
            assertEquals(1, searched)
        }

    @Test
    fun `the toolbar is 56 across and as long as its actions and 12 at either end`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(400.dp, 400.dp)) {
                        FieldToolbar(Modifier.testTag("row")) {
                            FieldIconButton(FieldIcons.Search, "Search", {})
                            FieldIconButton(FieldIcons.Edit, "Edit", {})
                            FieldIconButton(FieldIcons.Delete, "Delete", {})
                        }
                    }
                }
            }
            val d = density.density
            val row = onNodeWithTag("row").fetchSemanticsNode().boundsInWindow
            assertEquals(56 * d, row.height, 0.5f)
            assertEquals((12 + 3 * 48 + 12) * d, row.width, 0.5f)
            val first = onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInWindow
            assertEquals(row.left + 12 * d, first.left, 0.5f)
            assertEquals(row.center.y, first.center.y, 0.5f)
        }

    @Test
    fun `the vertical toolbar is 56 wide`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(400.dp, 400.dp)) {
                        FieldToolbar(Modifier.testTag("column"), vertical = true) {
                            FieldIconButton(FieldIcons.Search, "Search", {})
                            FieldIconButton(FieldIcons.Edit, "Edit", {})
                        }
                    }
                }
            }
            val d = density.density
            val column = onNodeWithTag("column").fetchSemanticsNode().boundsInWindow
            assertEquals(56 * d, column.width, 0.5f)
            assertEquals((12 + 2 * 48 + 12) * d, column.height, 0.5f)
            val first = onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInWindow
            assertEquals(column.top + 12 * d, first.top, 0.5f)
            assertEquals(column.center.x, first.center.x, 0.5f)
        }
}
