package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-75: at the window's bottom the split button's menu and the combo field's list open above their control, 6 dp
 * over it, instead of being pushed back over it by the window.
 */
@OptIn(ExperimentalTestApi::class)
class MenuFlipTest {
    @Test
    fun `the split button's menu opens above it at the window's bottom`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.align(Alignment.BottomStart).padding(8.dp).testTag("split")) {
                            FieldSplitButton("Save", {}, listOf("Save as", "Save a copy"), {})
                        }
                    }
                }
            }
            val arrow = onNodeWithContentDescription("More actions").fetchSemanticsNode().boundsInWindow
            onNodeWithContentDescription("More actions").performClick()
            waitForIdle()
            val last = onNodeWithText("Save a copy").fetchSemanticsNode().boundsInWindow
            // The arrow's shape is 44 in its 48 target: its top 2 dp under the target's.
            val shapeTop = arrow.top + 2 * density.density
            assertTrue(last.bottom <= shapeTop - 6 * density.density + 1f, "above the arrow: $last, arrow $arrow")
        }

    @Test
    fun `the combo field's list opens above it at the window's bottom`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize()) {
                        FieldComboField(
                            listOf("Home", "Work", "Guest"),
                            0,
                            {},
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .width(300.dp)
                                .testTag("combo"),
                        )
                    }
                }
            }
            val field = onNodeWithTag("combo").fetchSemanticsNode().boundsInWindow
            onNodeWithTag("combo").performClick()
            waitForIdle()
            val guest = onNodeWithText("Guest").fetchSemanticsNode().boundsInWindow
            assertTrue(guest.bottom <= field.top - 6 * density.density + 1f, "above the field: $guest, field $field")
        }
}
