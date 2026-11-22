package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-41: the menu opens at its anchor, acts, moves with the arrows, goes on Escape; the combo field opens, picks, closes. */
@OptIn(ExperimentalTestApi::class)
class FieldMenuBehaviourTest {
    @Test
    fun `the menu stands at its anchor's end over its bottom, acts, and a disabled item does not`() =
        runComposeUiTest {
            var open by mutableStateOf(true)
            val picked = mutableListOf<String>()
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        Box(Modifier.offset(384.dp, 100.dp).size(48.dp).testTag("anchor")) {
                            FieldMenu(open, { open = false }, Modifier.testTag("menu")) {
                                FieldMenuItem("Connect", { picked += "Connect" })
                                FieldMenuItem("Rename", { picked += "Rename" })
                                FieldMenuItem("Forget", { picked += "Forget" }, enabled = false)
                            }
                        }
                    }
                }
            }
            val anchor = onNodeWithTag("anchor").fetchSemanticsNode().boundsInWindow
            val menu = onNodeWithTag("menu").fetchSemanticsNode().boundsInWindow
            val density = this.density.density
            assertEquals(anchor.right, menu.right, 0.5f, "the menu's end is the anchor's")
            assertEquals(anchor.bottom - 4 * density, menu.top, 0.5f, "4 dp over the anchor's bottom")
            assertEquals(200 * density, menu.width, 0.5f, "200 wide")
            assertEquals(144 * density, menu.height, 0.5f, "three items of 48")
            onNodeWithText("Rename").performClick()
            assertEquals(listOf("Rename"), picked)
            onNodeWithText("Forget").performClick()
            assertEquals(listOf("Rename"), picked, "a disabled item is not clicked")
        }

    @Test
    fun `a menu without room below opens above its anchor`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .align(Alignment.BottomStart)
                                .offset(384.dp, (-20).dp)
                                .size(48.dp)
                                .testTag("anchor"),
                        ) {
                            FieldMenu(true, {}, Modifier.testTag("menu")) {
                                FieldMenuItem("Connect", {})
                                FieldMenuItem("Rename", {})
                            }
                        }
                    }
                }
            }
            val anchor = onNodeWithTag("anchor").fetchSemanticsNode().boundsInWindow
            val menu = onNodeWithTag("menu").fetchSemanticsNode().boundsInWindow
            assertEquals(anchor.top + 4 * density.density, menu.bottom, 0.5f, "4 dp under the anchor's top")
        }

    @Test
    fun `the arrows move along the items, Escape lets it go and the anchor takes the focus back`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    val opener = remember { FocusRequester() }
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldButton("Elsewhere", {}, Modifier.testTag("elsewhere"))
                        Box(Modifier.offset(384.dp, 100.dp)) {
                            FieldButton("More", { open = true }, Modifier.focusRequester(opener).testTag("opener"))
                            FieldMenu(open, { open = false }, returnFocus = opener) {
                                FieldMenuItem("Connect", {}, Modifier.testTag("a"))
                                FieldMenuItem("Rename", {}, Modifier.testTag("b"))
                                FieldMenuItem("Forget", {}, Modifier.testTag("c"))
                            }
                        }
                    }
                }
            }
            // Opened by the app while another control holds the focus: only [returnFocus] brings it to the opener.
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithTag("elsewhere").assertIsFocused()
            open = true
            waitForIdle()
            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("a").assertIsFocused()
            onNodeWithTag("a").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("b").assertIsFocused()
            onNodeWithTag("b").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("c").assertIsFocused()
            onNodeWithTag("c").performKeyInput { pressKey(Key.DirectionUp) }
            onNodeWithTag("b").assertIsFocused()
            onNodeWithTag("b").performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            assertTrue(!open, "Escape lets the menu go")
            onNodeWithTag("opener").assertIsFocused()
        }

    @Test
    fun `the arrows wrap from the last item to the first and back, never onto nothing`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        Box(Modifier.offset(384.dp, 100.dp).size(48.dp)) {
                            FieldMenu(true, {}) {
                                FieldMenuItem("Connect", {}, Modifier.testTag("a"))
                                FieldMenuItem("Rename", {}, Modifier.testTag("b"))
                                FieldMenuItem("Forget", {}, Modifier.testTag("c"), enabled = false)
                            }
                        }
                    }
                }
            }
            waitForIdle()
            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("a").assertIsFocused()
            onNodeWithTag("a").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("b").assertIsFocused()
            // Past the last enabled item: the first, not the popup's invisible holder (B-89 F-menus-03).
            onNodeWithTag("b").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithTag("a").assertIsFocused()
            onNodeWithTag("a").performKeyInput { pressKey(Key.DirectionUp) }
            onNodeWithTag("b").assertIsFocused()
        }

    @Test
    fun `the combo field opens its list under the line, picks, and closes`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldComboField(
                            listOf("Home", "Work", "Guest"),
                            selected,
                            { selected = it },
                            Modifier.offset(20.dp, 40.dp).width(300.dp).testTag("combo"),
                            label = "Network",
                        )
                    }
                }
            }
            onNodeWithTag("combo").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList))
            onNodeWithTag("combo").performClick()
            waitForIdle()
            val field = onNodeWithTag("combo").fetchSemanticsNode().boundsInWindow
            val work = onNodeWithText("Work").fetchSemanticsNode().boundsInWindow
            val d = density.density
            // The list's second row: 58 under the field's top, 48 down, its text 16 in.
            assertTrue(
                work.top >= field.top + (58 + 48) * d - 0.5f && work.bottom <= field.top + (58 + 96) * d + 0.5f,
                "$work under $field",
            )
            onNodeWithText("Work").performClick()
            waitForIdle()
            assertEquals(1, selected)
            assertEquals(
                0,
                onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().count { n ->
                    n.config[SemanticsProperties.Text].any { it.text == "Guest" }
                },
                "the list closes once picked",
            )
        }

    @Test
    fun `the keyboard opens the combo field, Escape closes it and the field keeps the focus`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldComboField(listOf("Home", "Work"), 0, {}, Modifier.width(300.dp).testTag("combo"))
                    }
                }
            }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithTag("combo").assertIsFocused()
            onNodeWithTag("combo").performKeyInput { pressKey(Key.Enter) }
            waitForIdle()
            onNodeWithText("Work").assertExists()
            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithText("Work").assertDoesNotExist()
            onNodeWithTag("combo").assertIsFocused()
        }

    @Test
    fun `a disabled combo field does not open, and disabling an open one lets its list go`() =
        runComposeUiTest {
            var enabled by mutableStateOf(true)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldComboField(
                            listOf("Home", "Work"),
                            0,
                            {},
                            Modifier.width(300.dp).testTag("combo"),
                            enabled = enabled,
                        )
                    }
                }
            }
            onNodeWithTag("combo").performClick()
            waitForIdle()
            onNodeWithText("Work").assertExists()
            enabled = false
            waitForIdle()
            onNodeWithText("Work").assertDoesNotExist()
            enabled = true
            waitForIdle()
            onNodeWithText("Work").assertDoesNotExist()
            enabled = false
            waitForIdle()
            onNodeWithTag("combo").performClick()
            waitForIdle()
            onNodeWithText("Work").assertDoesNotExist()
        }
}
