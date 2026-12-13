package io.github.youndie.field.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * B-89 (tooltip): what a tooltip does to the presses and the focus around it. Its plate takes no press it has no use
 * for (F-tooltip-01, plakat-ui B-72), a finger held to read it does not press its carrier (F-02), the keyboard moving
 * on leaves one tooltip, not two (F-03), a tooltip put away stays away (F-04), and it goes with its carrier scrolled
 * out of view (F-05).
 */
@OptIn(ExperimentalTestApi::class)
class FieldTooltipInputTest {
    /**
     * Where the tagged node stands, while a reader finds it: a tooltip going fades out over `overlay.fade` (B-100), but
     * it is gone for a reader from its first frame — so a tooltip found here is one being shown, not one leaving.
     */
    private fun ComposeUiTest.bounds(tag: String): Rect? =
        runCatching { onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow }.getOrNull()

    @Test
    fun `a plain tooltip's plate lets a press through to the button it covers, and is still drawn`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var above = 0
            var acted = 0
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("window")) {
                        Box(Modifier.fillMaxSize()) {
                            FieldButton("Above", { above++ }, Modifier.offset(300.dp, 236.dp).testTag("above"))
                            FieldTooltipBox(
                                { FieldPlainTooltip("Restore the default settings", Modifier.testTag("tip")) },
                                Modifier.offset(300.dp, 300.dp),
                            ) { FieldButton("Reset", {}, Modifier.testTag("carrier")) }
                            FieldTooltipBox(
                                {
                                    FieldRichTooltip(
                                        "Reset settings",
                                        "Back to the defaults.",
                                        Modifier.testTag("rich"),
                                        action = "Got it",
                                        onAction = { acted++ },
                                    )
                                },
                                Modifier.offset(600.dp, 500.dp),
                            ) { FieldIconButton(FieldIcons.Tune, "Tune", {}, Modifier.testTag("richCarrier")) }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            val ground = onNodeWithTag("window").captureToImage().toPixelMap()
            // Shown by the keyboard's focus: it stands for as long as the focus does.
            onNodeWithTag("carrier").requestFocus()
            mainClock.advanceTimeBy(64)
            val tip = assertNotNull(bounds("tip"), "the focus shows it")
            val covered = tip.intersect(assertNotNull(bounds("above")))
            assertTrue(covered.height >= 16f, "the plate covers the button's lower part: $covered")
            // Drawn where it stands, though it takes no press: its text and edge differ from the ground there.
            val shown = onNodeWithTag("window").captureToImage().toPixelMap()
            var drawn = 0
            for (y in tip.top.toInt() until tip.bottom.toInt()) {
                for (x in tip.left.toInt() until tip.right.toInt()) if (shown[x, y] != ground[x, y]) drawn++
            }
            assertTrue(drawn > 1000, "the plate is drawn: $drawn pixels differ")
            onNodeWithTag("window").performTouchInput { click(covered.center) }
            mainClock.advanceTimeBy(64)
            assertEquals(1, above, "a tap on the plate reaches the button under it")
            // Shown by the mouse, the mouse then moved onto the plate and pressed there.
            onNodeWithTag("window").performMouseInput { moveTo(Offset(20f, 700f)) }
            mainClock.advanceTimeBy(600)
            onNodeWithTag("carrier").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(600)
            assertNotNull(bounds("tip"), "the mouse shows it")
            onNodeWithTag("window").performMouseInput {
                moveTo(covered.center)
                press()
            }
            mainClock.advanceTimeBy(48)
            onNodeWithTag("window").performMouseInput { release() }
            mainClock.advanceTimeBy(64)
            assertEquals(2, above, "a click on the plate reaches the button under it")
            // The rich tooltip's action still takes its click: its plate keeps its bounds.
            onNodeWithTag("window").performMouseInput { moveTo(Offset(20f, 700f)) }
            mainClock.advanceTimeBy(600)
            onNodeWithTag("richCarrier").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(600)
            val action = onNodeWithText("Got it").fetchSemanticsNode().boundsInWindow
            onNodeWithTag("window").performMouseInput {
                moveTo(Offset(action.center.x, bounds("richCarrier")!!.top - 2f))
                moveTo(action.center)
                press()
            }
            mainClock.advanceTimeBy(48)
            onNodeWithTag("window").performMouseInput { release() }
            mainClock.advanceTimeBy(64)
            assertEquals(1, acted, "the rich tooltip's action acts on a click")
        }

    @Test
    fun `a finger held to show the tooltip does not press the carrier, a tap and a slow mouse click do`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var clicks = 0
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.fillMaxSize()) {
                        FieldTooltipBox(
                            { FieldPlainTooltip("Reset", Modifier.testTag("tip")) },
                            Modifier.offset(200.dp, 300.dp),
                        ) { FieldButton("Reset", { clicks++ }, Modifier.testTag("carrier")) }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            onNodeWithTag("carrier").performTouchInput { down(center) }
            mainClock.advanceTimeBy(700)
            assertNotNull(bounds("tip"), "a held finger shows it")
            onNodeWithTag("carrier").performTouchInput { up() }
            mainClock.advanceTimeBy(200)
            assertEquals(0, clicks, "lifting the finger that asked for the tooltip presses nothing")
            onNodeWithTag("carrier").performTouchInput { click() }
            mainClock.advanceTimeBy(200)
            assertEquals(1, clicks, "a tap is the carrier's")
            onNodeWithTag("carrier").performMouseInput {
                moveTo(center)
                press()
            }
            mainClock.advanceTimeBy(700)
            onNodeWithTag("carrier").performMouseInput { release() }
            mainClock.advanceTimeBy(200)
            assertEquals(2, clicks, "a slow click of the mouse is still a click")
        }

    @Test
    fun `Tab from one carrier to the next shows one tooltip in every frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.fillMaxSize()) {
                        FieldTooltipBox(
                            { FieldPlainTooltip("First", Modifier.testTag("tipA")) },
                            Modifier.offset(200.dp, 300.dp),
                        ) { FieldButton("A", {}, Modifier.testTag("a")) }
                        FieldTooltipBox(
                            { FieldPlainTooltip("Second", Modifier.testTag("tipB")) },
                            Modifier.offset(320.dp, 300.dp),
                        ) { FieldButton("B", {}, Modifier.testTag("b")) }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            onNodeWithTag("a").requestFocus()
            mainClock.advanceTimeBy(64)
            assertNotNull(bounds("tipA"))
            onNodeWithTag("a").performKeyInput { pressKey(Key.Tab) }
            repeat(15) {
                mainClock.advanceTimeBy(16)
                assertNull(bounds("tipA"), "the first goes with the focus, frame ${it + 1}")
            }
            assertNotNull(bounds("tipB"), "the second shows")
        }

    @Test
    fun `a tooltip put away stays away as the focus or the mouse leaves`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.fillMaxSize()) {
                        FieldButton("Other", {}, Modifier.offset(200.dp, 500.dp).testTag("other"))
                        FieldTooltipBox(
                            { FieldPlainTooltip("Reset", Modifier.testTag("tip")) },
                            Modifier.offset(200.dp, 300.dp),
                        ) { FieldButton("Reset", {}, Modifier.testTag("carrier")) }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            onNodeWithTag("carrier").requestFocus()
            mainClock.advanceTimeBy(64)
            assertNotNull(bounds("tip"))
            onNodeWithTag("other").performTouchInput { down(center) }
            repeat(4) {
                mainClock.advanceTimeBy(16)
                assertNull(bounds("tip"), "frame ${it + 1} of the press")
            }
            onNodeWithTag("other").performTouchInput { up() }
            repeat(15) {
                mainClock.advanceTimeBy(16)
                assertNull(bounds("tip"), "frame ${it + 1} after the press")
            }
            // By the mouse: a click on the carrier puts its tooltip away, and the mouse leaving does not bring it back.
            onNodeWithTag("carrier").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(600)
            assertNotNull(bounds("tip"), "the mouse shows it")
            onNodeWithTag("carrier").performMouseInput { click() }
            mainClock.advanceTimeBy(64)
            assertNull(bounds("tip"), "a click on the carrier puts it away")
            onNodeWithTag("carrier").performMouseInput { moveTo(Offset(-150f, -150f)) }
            repeat(15) {
                mainClock.advanceTimeBy(16)
                assertNull(bounds("tip"), "frame ${it + 1} after the mouse left")
            }
        }

    @Test
    fun `a tooltip goes with its carrier scrolled out of view and comes back with it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val scroll = ScrollState(0)
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(200.dp, 300.dp).size(400.dp, 200.dp)) {
                            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                                Spacer(Modifier.size(10.dp, 60.dp))
                                FieldTooltipBox({ FieldPlainTooltip("Reset", Modifier.testTag("tip")) }) {
                                    FieldButton("Reset", {}, Modifier.testTag("carrier"))
                                }
                                Spacer(Modifier.size(10.dp, 900.dp))
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            onNodeWithTag("carrier").requestFocus()
            mainClock.advanceTimeBy(64)
            assertNotNull(bounds("tip"))
            runBlocking { scroll.scrollTo(80) }
            mainClock.advanceTimeBy(48)
            assertNotNull(bounds("tip"), "still there while part of the carrier shows")
            runBlocking { scroll.scrollTo(200) }
            mainClock.advanceTimeBy(48)
            assertNull(bounds("tip"), "gone with the carrier")
            runBlocking { scroll.scrollTo(0) }
            mainClock.advanceTimeBy(48)
            assertNotNull(bounds("tip"), "back with the carrier, the focus still on it")
        }

    @Test
    fun `a press on the rich tooltip's action sends its wave over the plate`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("window")) {
                        Box(Modifier.fillMaxSize()) {
                            FieldTooltipBox(
                                {
                                    FieldRichTooltip(
                                        "Reset settings",
                                        "Back to the defaults.",
                                        Modifier.testTag("rich"),
                                        action = "Got it",
                                    )
                                },
                                Modifier.offset(400.dp, 400.dp),
                            ) { FieldIconButton(FieldIcons.Tune, "Tune", {}, Modifier.testTag("carrier")) }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            onNodeWithTag("carrier").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(600)
            val plate = assertNotNull(bounds("rich"))
            val action = onNodeWithText("Got it").fetchSemanticsNode().boundsInWindow
            onNodeWithTag("window").performMouseInput {
                moveTo(Offset(action.center.x, plate.bottom + 2f))
                moveTo(action.center)
            }
            mainClock.advanceTimeBy(200)
            val rest = onNodeWithTag("window").captureToImage().toPixelMap()
            onNodeWithTag("window").performMouseInput { press() }
            mainClock.advanceTimeBy(64)
            val pressed = onNodeWithTag("window").captureToImage().toPixelMap()
            onNodeWithTag("window").performMouseInput { release() }
            var moved = 0
            for (y in plate.top.toInt() until plate.bottom.toInt()) {
                for (x in plate.left.toInt() until plate.right.toInt()) if (pressed[x, y] != rest[x, y]) moved++
            }
            assertTrue(moved > 300, "the press moves the plate: $moved pixels differ")
        }

    @Test
    fun `a rich tooltip's long title and action end in an ellipsis`() =
        runComposeUiTest {
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.fillMaxSize()) {
                        FieldTooltipBox(
                            {
                                FieldRichTooltip(
                                    "A title much longer than the tooltip's two hundred and fifty six",
                                    "Text.",
                                    action = "Understood, thank you very much indeed",
                                )
                            },
                            Modifier.offset(400.dp, 400.dp),
                        ) { FieldButton("Long", {}, Modifier.testTag("carrier")) }
                    }
                }
            }
            onNodeWithTag("carrier").requestFocus()
            waitForIdle()
            for (word in listOf("A title much longer", "Understood, thank")) {
                val layouts = mutableListOf<TextLayoutResult>()
                onNodeWithText(word, substring = true, useUnmergedTree = true)
                    .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { val _ = it(layouts) }
                val layout = layouts.single()
                assertEquals(TextOverflow.Ellipsis, layout.layoutInput.overflow, word)
                assertTrue(layout.hasVisualOverflow, "$word is longer than its line")
            }
        }
}
