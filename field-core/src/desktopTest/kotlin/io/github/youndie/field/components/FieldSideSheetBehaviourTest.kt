package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-29: the side sheets' geometry, the close button, and the modal one's scrim, Escape, focus and slide. */
@OptIn(ExperimentalTestApi::class)
class FieldSideSheetBehaviourTest {
    @Test
    fun `the standard sheet is 256 wide and as tall as it is given, its rows from 60 down, 4 apart`() =
        runComposeUiTest {
            var closed = 0
            setContent {
                FieldTheme {
                    Row(Modifier.size(800.dp, 400.dp)) {
                        Box(Modifier.size(300.dp, 400.dp))
                        FieldSideSheet("Filters", Modifier.testTag("sheet"), onClose = { closed++ }) {
                            FieldButton("A", {}, Modifier.testTag("a"))
                            FieldButton("B", {}, Modifier.testTag("b"))
                        }
                    }
                }
            }
            val d = density.density
            val sheet = onNodeWithTag("sheet").fetchSemanticsNode().boundsInWindow
            assertEquals(256 * d, sheet.width, 0.5f)
            assertEquals(400 * d, sheet.height, 0.5f)
            val a = onNodeWithTag("a").fetchSemanticsNode().boundsInWindow
            val b = onNodeWithTag("b").fetchSemanticsNode().boundsInWindow
            assertEquals(sheet.top + 60 * d, a.top, 0.5f, "the rows from 60 down")
            assertEquals(a.bottom + 4 * d, b.top, 0.5f, "4 dp apart")
            val close = onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInWindow
            assertEquals(48 * d, close.width, 0.5f, "a 48 dp target")
            assertEquals(sheet.right - 26 * d, close.center.x, 0.5f, "its shape ending 4 dp before the end")
            assertEquals(sheet.top + 28 * d, close.center.y, 0.5f, "in the header 4 dp down")
            onNodeWithContentDescription("Close").performClick()
            assertEquals(1, closed)
        }

    @Test
    fun `without onClose there is no close button`() =
        runComposeUiTest {
            setContent {
                FieldTheme { FieldSideSheet("Filters", Modifier.fillMaxHeight()) {} }
            }
            onNodeWithText("Filters").assertExists()
            onNodeWithContentDescription("Close").assertDoesNotExist()
        }

    @Test
    fun `the modal sheet stands at the end, slides in, and goes by the scrim, Escape and the close button`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            var dismissed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(800.dp, 400.dp).testTag("screen")) {
                        FieldModalSideSheet(open, { dismissed++ }, "Filters", Modifier.testTag("sheet")) {
                            FieldButton("Apply", {}, Modifier.testTag("apply"))
                        }
                    }
                }
            }
            val d = density.density
            mainClock.autoAdvance = false
            open = true
            // The slide is `field.morph`, 280 ms: half way, the sheet stands part off the screen's end.
            mainClock.advanceTimeBy(140)
            val half = onNodeWithTag("sheet").fetchSemanticsNode().boundsInWindow
            assertEquals(
                true,
                half.left > (800 - 256) * d + 20 * d && half.left < 800 * d - 20 * d,
                "$half half way in",
            )
            mainClock.advanceTimeBy(300)
            mainClock.autoAdvance = true
            waitForIdle()
            val sheet = onNodeWithTag("sheet").fetchSemanticsNode().boundsInWindow
            assertEquals(800 * d, sheet.right, 0.5f, "at the screen's end")
            assertEquals(256 * d, sheet.width, 0.5f)
            assertEquals(400 * d, sheet.height, 0.5f, "as tall as the screen")
            onNodeWithText("Apply").performClick()
            onNodeWithTag("sheet").performTouchInput { click(Offset(100f, 300f)) }
            assertEquals(0, dismissed, "a tap on the sheet is the sheet's")
            onNodeWithTag("screen").performTouchInput { click(Offset(20f, 20f)) }
            assertEquals(1, dismissed, "a tap on the scrim")
            onRoot().performKeyInput { pressKey(Key.Escape) }
            assertEquals(2, dismissed, "Escape")
            onNodeWithContentDescription("Close").performClick()
            assertEquals(3, dismissed, "the close button")
            assertEquals(
                1,
                onAllNodes(
                    SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Filters"),
                ).fetchSemanticsNodes().size,
            )
        }

    @Test
    fun `the focus moves in, stays in, and goes back to the opener`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    val opener = remember { FocusRequester() }
                    Box(Modifier.size(800.dp, 400.dp)) {
                        FieldButton("Open", { open = true }, Modifier.focusRequester(opener).testTag("opener"))
                        FieldModalSideSheet(open, { open = false }, "Filters", returnFocus = opener) {
                            FieldButton("Apply", {}, Modifier.testTag("apply"))
                        }
                    }
                }
            }
            onNodeWithTag("opener").performClick()
            waitForIdle()
            onNodeWithTag("opener").performKeyInput { pressKey(Key.Tab) }
            onNodeWithContentDescription("Close").assertIsFocused()
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithTag("apply").assertIsFocused()
            repeat(3) {
                onRoot().performKeyInput { pressKey(Key.Tab) }
                onNodeWithTag("opener").assertIsNotFocused()
            }
            onRoot().performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(400)
            waitForIdle()
            onNodeWithText("Apply").assertDoesNotExist()
            onNodeWithTag("opener").assertIsFocused()
        }

    @Test
    fun `the focus goes back to the opener as the sheet starts to leave, not once it has gone`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    val opener = remember { FocusRequester() }
                    Box(Modifier.size(800.dp, 400.dp)) {
                        FieldButton("Open", { open = true }, Modifier.focusRequester(opener).testTag("opener"))
                        FieldModalSideSheet(open, { open = false }, "Filters", Modifier.testTag("sheet"), opener) {
                            FieldButton("Apply", {}, Modifier.testTag("apply"))
                        }
                    }
                }
            }
            onNodeWithTag("opener").performClick()
            waitForIdle()
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithTag("apply").assertIsFocused()
            mainClock.autoAdvance = false
            onRoot().performKeyInput { pressKey(Key.Escape) }
            // B-89 F-side-sheet-02: 64 ms into the 280 ms slide the sheet is still on the screen, and the focus is back.
            mainClock.advanceTimeBy(64)
            val d = density.density
            val sheet = onNodeWithTag("sheet").fetchSemanticsNode().boundsInWindow
            assertTrue(sheet.left < 800 * d - 100 * d, "$sheet still on the screen")
            onNodeWithTag("opener").assertIsFocused()
            onNodeWithTag("apply").assertIsNotFocused()
        }

    @Test
    fun `a leaving sheet's rows answer no tap and no key`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            var applied = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(800.dp, 400.dp).testTag("screen")) {
                        FieldModalSideSheet(open, { open = false }, "Filters", Modifier.testTag("sheet")) {
                            FieldButton("Apply", { applied++ }, Modifier.testTag("apply"))
                        }
                    }
                }
            }
            open = true
            waitForIdle()
            onNodeWithTag("apply").performClick()
            assertEquals(1, applied, "open, the row answers")
            mainClock.autoAdvance = false
            // B-89 F-side-sheet-01: tapped where it stands 64 ms into the slide out, the row does nothing.
            open = false
            mainClock.advanceTimeBy(64)
            val row = onNodeWithTag("apply").fetchSemanticsNode().boundsInRoot
            onNodeWithTag("screen").performTouchInput { click(row.center) }
            mainClock.advanceTimeBy(32)
            assertEquals(1, applied, "a tap on a leaving row")
            mainClock.advanceTimeBy(400)
            // Focused (no returnFocus takes it out) and given Enter 48 ms into the slide out, it does nothing.
            open = true
            mainClock.advanceTimeBy(600)
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithTag("apply").assertIsFocused()
            open = false
            mainClock.advanceTimeBy(48)
            onRoot().performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(32)
            assertEquals(1, applied, "Enter on a leaving row")
        }

    @Test
    fun `rows taller than the window scroll under the rule, by the wheel and by the focus`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(800.dp, 400.dp)) {
                        FieldModalSideSheet(true, {}, "Filters", Modifier.testTag("sheet")) {
                            repeat(12) { FieldButton("Row $it", {}, Modifier.testTag("row$it")) }
                        }
                    }
                }
            }
            val d = density.density
            // B-89 F-side-sheet-03: twelve rows of 48 from 60 down do not fit 400; the last is out of reach at first.
            onNodeWithTag("row11").assertIsNotDisplayed()
            onNodeWithTag("sheet").performMouseInput {
                moveTo(center)
                scroll(2000f)
            }
            waitForIdle()
            onNodeWithTag("row11").assertIsDisplayed()
            val last = onNodeWithTag("row11").fetchSemanticsNode().boundsInRoot
            assertEquals(400 * d, last.bottom, 0.5f, "the last row ends at the window's bottom")
            onNodeWithTag("row0").assertIsNotDisplayed()
            // Back up by the wheel, then down by the keyboard: Tab onto the last row brings it into view.
            onNodeWithTag("sheet").performMouseInput {
                moveTo(center)
                scroll(-2000f)
            }
            waitForIdle()
            onNodeWithTag("row0").assertIsDisplayed()
            assertEquals(60 * d, onNodeWithTag("row0").fetchSemanticsNode().boundsInRoot.top, 0.5f, "from 60 down")
            // From the holder: the close button, then the twelve rows.
            repeat(13) { onRoot().performKeyInput { pressKey(Key.Tab) } }
            waitForIdle()
            onNodeWithTag("row11").assertIsFocused()
            onNodeWithTag("row11").assertIsDisplayed()
        }

    @Test
    fun `under reduced motion the sheet fades in and out where it stands over 150 ms`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme(reducedMotion = true, breathe = false) {
                        FieldHost(Modifier.size(800.dp, 400.dp).testTag("screen")) {
                            Box(Modifier.size(800.dp, 400.dp).background(FieldTheme.colors.ground)) {
                                FieldModalSideSheet(open, { open = false }, "Filters", Modifier.testTag("sheet")) {}
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(100)

            // The brightness of the sheet's surface at (700, 300), or of the ground there before it comes.
            fun surface(): Float {
                val c = onNodeWithTag("screen").captureToImage().toPixelMap()[700, 300]
                return c.red + c.green + c.blue
            }
            val ground = surface()
            open = true
            // B-89 F-side-sheet-04: `reducedMotion.morph` is a cross-fade of 150 ms; 64 ms in, the sheet is on its way.
            mainClock.advanceTimeBy(64)
            val sheet = onNodeWithTag("sheet").fetchSemanticsNode().boundsInRoot
            assertEquals(544f, sheet.left, 0.5f, "where it stands, no slide")
            val coming = surface()
            mainClock.advanceTimeBy(400)
            val shown = surface()
            val span = shown - ground
            assertTrue(abs(span) > 0.05f, "the sheet differs from the ground: $ground → $shown")
            assertTrue(abs(coming - shown) > 0.02f, "not yet all there 64 ms in: $ground → $coming → $shown")
            open = false
            mainClock.advanceTimeBy(64)
            assertEquals(544f, onNodeWithTag("sheet").fetchSemanticsNode().boundsInRoot.left, 0.5f, "no slide out")
            val going = surface()
            // Not compared with the ground: a block's brightness under a partial alpha is the shape's (B-89).
            assertTrue(abs(going - shown) > 0.02f, "going, not gone and not whole 64 ms in: $shown → $going")
            mainClock.advanceTimeBy(400)
            onNodeWithTag("sheet").assertDoesNotExist()
        }
}
