package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** B-45: the search bar types, clears, shows its suggestions under its line while focused, and picks by key or mouse. */
@OptIn(ExperimentalTestApi::class)
class FieldSearchBehaviourTest {
    private val all = listOf("Keyboard", "Keyboard Bluetooth", "Kettle")

    @Test
    fun `typing filters, the suggestions stand 6 under the line as wide as the bar, a click picks`() =
        runComposeUiTest {
            var query by mutableStateOf("")
            val picked = mutableListOf<Int>()
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSearchBar(
                            query,
                            { query = it },
                            Modifier.offset(20.dp, 30.dp).width(300.dp).testTag("search"),
                            placeholder = "Search devices",
                            suggestions =
                                if (query.isEmpty()) {
                                    emptyList()
                                } else {
                                    all.filter {
                                        it.startsWith(
                                            query,
                                            ignoreCase = true,
                                        )
                                    }
                                },
                            onSuggestionClick = { picked += it },
                        )
                    }
                }
            }
            onNodeWithTag("search").assertExists()
            onNodeWithText("Search devices").assertExists()
            mainClock.autoAdvance = false
            onNodeWithTag("search").performTextInput("Key")
            // The panel grows out of the line as the combo field's list, over `field.morph`, 280 ms (B-89, F-text-field-10):
            // a quarter in, a block is growing.
            mainClock.advanceTimeBy(66)
            onNode(hasTestTag(MENU_GROWTH_TAG), useUnmergedTree = true).assertExists()
            mainClock.advanceTimeBy(250)
            onNodeWithText("Keyboard Bluetooth").assertIsDisplayed()
            mainClock.autoAdvance = true
            waitForIdle()
            assertEquals("Key", query)
            val bar = onNodeWithTag("search").fetchSemanticsNode().boundsInWindow
            val first = onNodeWithText("Keyboard").fetchSemanticsNode().boundsInWindow
            val d = density.density
            assertEquals(bar.top + 54 * d, first.top, 0.5f, "6 dp under the line, the bar's bottom")
            assertEquals(bar.left, first.left, 0.5f)
            assertEquals(bar.width, first.width, 0.5f, "as wide as the bar")
            onNodeWithText("Kettle").assertDoesNotExist()
            onNodeWithText("Keyboard Bluetooth").performClick()
            waitForIdle()
            assertEquals(listOf(1), picked)
            mainClock.advanceTimeBy(400)
            onNodeWithText("Keyboard Bluetooth").assertDoesNotExist()
            onNodeWithTag("search").assertIsFocused()
        }

    @Test
    fun `the arrows move the highlight, Enter picks it, Escape puts them away until the query changes`() =
        runComposeUiTest {
            var query by mutableStateOf("")
            val picked = mutableListOf<Int>()
            val searched = mutableListOf<String>()
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSearchBar(
                            query,
                            { query = it },
                            Modifier.width(300.dp).testTag("search"),
                            suggestions = if (query.isEmpty()) emptyList() else all,
                            onSuggestionClick = { picked += it },
                            onSearch = { searched += it },
                        )
                    }
                }
            }
            onNodeWithTag("search").requestFocus()
            onNodeWithTag("search").performKeyInput { pressKey(Key.Enter) }
            assertEquals(listOf(""), searched, "with no suggestions, Enter searches")
            onNodeWithTag("search").performTextInput("K")
            mainClock.advanceTimeBy(400)
            listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionUp, Key.Enter).forEach { k ->
                onNodeWithTag("search").performKeyInput { pressKey(k) }
            }
            assertEquals(listOf(1), picked, "0 → 1 → 2 → 1")
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertDoesNotExist()
            // A new query brings them back with the first highlighted; past the last, the highlight wraps to it.
            onNodeWithTag("search").performTextInput("e")
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertExists()
            onNodeWithTag("search").performKeyInput { pressKey(Key.Enter) }
            assertEquals(listOf(1, 0), picked, "the first, highlighted anew")
            onNodeWithTag("search").performTextInput("t")
            mainClock.advanceTimeBy(400)
            listOf(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.Enter).forEach { k ->
                onNodeWithTag("search").performKeyInput { pressKey(k) }
            }
            assertEquals(listOf(1, 0, 0), picked, "0 → 1 → 2 → 0")
            onNodeWithTag("search").performTextInput("t")
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertExists()
            onNodeWithTag("search").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertDoesNotExist()
            onNodeWithTag("search").assertIsFocused()
            onNodeWithTag("search").performKeyInput { pressKey(Key.Enter) }
            assertEquals(listOf("", "Kett"), searched, "put away, Enter searches")
        }

    @Test
    fun `the clear button empties the query and is there only with one`() =
        runComposeUiTest {
            var query by mutableStateOf("Kettle")
            var enabled by mutableStateOf(true)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSearchBar(
                            query,
                            { query = it },
                            Modifier.offset(20.dp, 30.dp).width(300.dp).testTag("search"),
                            enabled = enabled,
                        )
                    }
                }
            }
            val bar = onNodeWithTag("search").fetchSemanticsNode().boundsInWindow
            val clear = onNodeWithContentDescription("Clear").fetchSemanticsNode().boundsInWindow
            val d = density.density
            assertEquals(48 * d, clear.width, 0.5f, "a 48 dp target")
            assertEquals(bar.right - 14 * d, clear.center.x, 0.5f, "centred 14 dp from the line's end")
            assertEquals(bar.top + 26 * d, clear.center.y, 0.5f, "on the value row")
            onNodeWithContentDescription("Clear").performClick()
            assertEquals("", query)
            waitForIdle()
            onNodeWithContentDescription("Clear").assertDoesNotExist()
            query = "K"
            enabled = false
            waitForIdle()
            onNodeWithContentDescription("Clear").assertDoesNotExist()
        }

    @Test
    fun `unfocused or disabled, no suggestions show`() =
        runComposeUiTest {
            var enabled by mutableStateOf(true)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSearchBar(
                            "K",
                            {},
                            Modifier.width(300.dp).testTag("search"),
                            suggestions = all,
                            enabled = enabled,
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertDoesNotExist()
            onNodeWithTag("search").requestFocus()
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertExists()
            enabled = false
            mainClock.advanceTimeBy(400)
            onNodeWithText("Kettle").assertDoesNotExist()
        }

    @Test
    fun `the highlighted suggestion is tinted and the arrows move the tint`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        FieldSearchBar("K", {}, Modifier.width(300.dp).testTag("search"), suggestions = all)
                    }
                }
            }
            onNodeWithTag("search").requestFocus()
            mainClock.advanceTimeBy(400)

            // A point of each row clear of its text: 20 dp before its end, half way down.
            fun tint(text: String): androidx.compose.ui.graphics.Color {
                val image = onNodeWithText(text).captureToImage()
                return image.toPixelMap()[image.width - 20, image.height / 2]
            }
            assertNotEquals(tint("Keyboard Bluetooth"), tint("Keyboard"), "the first highlighted")
            assertEquals(tint("Keyboard Bluetooth"), tint("Kettle"))
            onNodeWithTag("search").performKeyInput { pressKey(Key.DirectionDown) }
            mainClock.advanceTimeBy(100)
            assertNotEquals(tint("Keyboard"), tint("Keyboard Bluetooth"), "the second highlighted")
            assertEquals(tint("Keyboard"), tint("Kettle"))
        }
}
