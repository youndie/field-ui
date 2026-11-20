package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-18: the split button acts, opens its menu under it, picks and closes, by mouse and keyboard, on 48 dp targets. */
@OptIn(ExperimentalTestApi::class)
class FieldSplitButtonBehaviourTest {
    private val options = listOf("Save as…", "Save a copy")

    @Test
    fun `two blocks 4 apart, each on a 48 dp target, the menu 6 under them at their start`() =
        runComposeUiTest {
            var saved = 0
            val picked = mutableListOf<Int>()
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSplitButton(
                            "Save",
                            { saved++ },
                            options,
                            { picked += it },
                            Modifier.offset(40.dp, 40.dp).testTag("split"),
                        )
                    }
                }
            }
            val d = density.density
            val split = onNodeWithTag("split").fetchSemanticsNode().boundsInWindow
            val action = onNodeWithText("Save").fetchSemanticsNode().boundsInWindow
            val arrow = onNodeWithContentDescription("More actions").fetchSemanticsNode().boundsInWindow
            assertEquals(116 * d, action.width, 0.5f, "the action at least 116 wide")
            assertEquals(48 * d, action.height, 0.5f, "the action's target 48 tall")
            assertEquals(48 * d, arrow.width, 0.5f, "the arrow's target 48 wide")
            // The shapes 4 apart: the arrow's 44 dp shape centred in its 48 dp target.
            assertEquals(action.right + 4 * d, arrow.left + 2 * d, 0.5f, "4 dp between the shapes")
            assertEquals((116 + 4 + 44) * d, split.width, 0.5f, "as wide as the shapes and the gap")
            onNodeWithText("Save").performClick()
            assertEquals(1, saved)
            onNodeWithContentDescription("More actions")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList))
                .performClick()
            waitForIdle()
            val first = onNodeWithText("Save as…").fetchSemanticsNode().boundsInWindow
            // The first row (its text merged into it): 6 under the shapes' bottom, the target's less 2, at the button's start.
            assertEquals(split.left, first.left, 0.5f, "the menu at the button's start")
            assertEquals(split.bottom - 2 * d + 6 * d, first.top, 0.5f, "6 dp under the shapes")
            onNodeWithText("Save a copy").performClick()
            waitForIdle()
            assertEquals(listOf(1), picked)
            assertEquals(1, saved, "an option is not the action")
            onNodeWithText("Save as…").assertDoesNotExist()
        }

    @Test
    fun `the menu is at least 200 wide`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSplitButton("Save", {}, options, {}, Modifier.testTag("split"))
                    }
                }
            }
            onNodeWithContentDescription("More actions").performClick()
            waitForIdle()
            // A row spans its panel.
            val row = onNodeWithText("Save as…").fetchSemanticsNode().boundsInWindow
            assertEquals(200 * density.density, row.width, 0.5f, "$row")
        }

    @Test
    fun `the keyboard reaches both blocks, opens the menu, and Escape closes it`() =
        runComposeUiTest {
            setContent {
                FieldTheme(strings = FieldStrings(moreActions = "Other")) {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSplitButton("Save", {}, options, {})
                    }
                }
            }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithText("Save").assertIsFocused()
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithContentDescription("Other").assertIsFocused()
            onNodeWithContentDescription("Other").performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
            onNodeWithText("Save as…").assertExists()
            onNodeWithContentDescription(
                "Other",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("Save as…").assertDoesNotExist()
            onNodeWithContentDescription("Other").assertIsFocused()
        }

    @Test
    fun `disabled, neither block acts, and disabling it lets an open menu go`() =
        runComposeUiTest {
            var enabled by mutableStateOf(true)
            var saved = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSplitButton("Save", { saved++ }, options, {}, enabled = enabled)
                    }
                }
            }
            onNodeWithContentDescription("More actions").performClick()
            waitForIdle()
            onNodeWithText("Save as…").assertExists()
            enabled = false
            waitForIdle()
            onNodeWithText("Save as…").assertDoesNotExist()
            onNodeWithContentDescription("More actions").performClick()
            onNodeWithText("Save").performClick()
            waitForIdle()
            onNodeWithText("Save as…").assertDoesNotExist()
            assertEquals(0, saved)
        }

    @Test
    fun `the focused arrow's ring lies over the action's edge`() =
        runComposeUiTest {
            var focus = androidx.compose.ui.graphics.Color.Unspecified
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit
                            .Density(1f),
                ) {
                    FieldTheme {
                        focus = FieldTheme.colors.focus
                        Box(Modifier.size(200.dp, 60.dp).testTag("box")) {
                            FieldSplitButton("Save", {}, options, {})
                        }
                    }
                }
            }
            repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
            onNodeWithContentDescription("More actions").assertIsFocused()
            mainClock.advanceTimeBy(300)
            val image = onNodeWithTag("box").captureToImage().toPixelMap()
            // The action's shape ends at 116 and the arrow's starts at 120: the arrow's ring, out past the gap, lies on
            // the action's last column, where the action would cover it if it stood over the arrow.
            val onEdge = (2 until 46).count { y -> image[115, y].closeTo(focus) }
            assertEquals(true, onEdge > 20, "$onEdge rows of the action's last column in the ring's colour")
        }

    private fun androidx.compose.ui.graphics.Color.closeTo(o: androidx.compose.ui.graphics.Color): Boolean =
        kotlin.math.abs(red - o.red) < 0.04f && kotlin.math.abs(green - o.green) < 0.04f &&
            kotlin.math.abs(blue - o.blue) < 0.04f
}
