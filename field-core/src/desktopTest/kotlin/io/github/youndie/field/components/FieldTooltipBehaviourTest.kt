package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTypeRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-31: the tooltip shows by mouse after 500 ms, by focus and by a held finger at once, stands above its carrier, and goes. */
@OptIn(ExperimentalTestApi::class)
class FieldTooltipBehaviourTest {
    @Test
    fun `a mouse shows it after 500 ms above the carrier, centred, and it goes 150 ms after the mouse leaves`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 400.dp)) {
                        // The tooltip's text alone, to measure it by.
                        BasicText(
                            "Reset",
                            Modifier.testTag("ruler"),
                            style =
                                style(
                                    FieldTypeRole(13.0, 18.0, 400, false, 0.0),
                                    FieldTheme.typography.body.fontFamily!!,
                                    LocalDensity.current,
                                ),
                        )
                        FieldTooltipBox({
                            FieldPlainTooltip("Reset", Modifier.testTag("tip"))
                        }, Modifier.offset(200.dp, 200.dp).testTag("carrier")) {
                            FieldIconButton(FieldIcons.Tune, "Reset settings", {})
                        }
                    }
                }
            }
            mainClock.autoAdvance = false
            onNodeWithTag("carrier").performMouseInput { moveTo(center) }
            mainClock.advanceTimeBy(400)
            onNodeWithTag("tip").assertDoesNotExist()
            mainClock.advanceTimeBy(150)
            val carrier = onNodeWithTag("carrier").fetchSemanticsNode().boundsInWindow
            val tip = onNodeWithTag("tip").fetchSemanticsNode().boundsInWindow
            val d = density.density
            assertEquals(carrier.top - 4 * d, tip.bottom, 0.5f, "4 dp above")
            assertEquals(carrier.center.x, tip.center.x, 1f, "centred on the carrier")
            assertEquals(32 * d, tip.height, 0.5f, "32 tall")
            val text = onNodeWithTag("ruler").fetchSemanticsNode().boundsInWindow
            assertEquals(text.width + 24 * d, tip.width, 1f, "as wide as its text and 12 dp either side")
            onNodeWithTag("carrier").performMouseInput {
                moveTo(
                    androidx.compose.ui.geometry
                        .Offset(-150f, -150f),
                )
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("tip").assertExists()
            mainClock.advanceTimeBy(100)
            onNodeWithTag("tip").assertDoesNotExist()
        }

    @Test
    fun `without room above it stands below, and a long text stops at 256`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize()) {
                        FieldTooltipBox(
                            {
                                FieldPlainTooltip(
                                    "A very long tooltip text that goes on and on past any sensible width",
                                    Modifier.testTag("tip"),
                                )
                            },
                            Modifier.align(Alignment.TopStart).offset(300.dp, 4.dp).testTag("carrier"),
                        ) { FieldIconButton(FieldIcons.Tune, "Reset settings", {}) }
                    }
                }
            }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            waitForIdle()
            val carrier = onNodeWithTag("carrier").fetchSemanticsNode().boundsInWindow
            val tip = onNodeWithTag("tip").fetchSemanticsNode().boundsInWindow
            assertEquals(carrier.bottom + 4 * density.density, tip.top, 0.5f, "4 dp below")
            assertEquals(256 * density.density, tip.width, 0.5f, "at most 256")
        }

    @Test
    fun `the keyboard's focus shows it at once, Escape and leaving put it away`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 400.dp)) {
                        FieldTooltipBox(
                            { FieldPlainTooltip("Reset", Modifier.testTag("tip")) },
                            Modifier.offset(200.dp, 200.dp),
                        ) {
                            FieldIconButton(FieldIcons.Tune, "Reset settings", {}, Modifier.testTag("carrier"))
                        }
                        FieldButton("Next", {}, Modifier.offset(400.dp, 200.dp).testTag("next"))
                    }
                }
            }
            mainClock.autoAdvance = false
            // Focused by a tap first: no tooltip; the keyboard's focus coming back to it later shows it.
            onNodeWithTag("carrier").performTouchInput { click() }
            mainClock.advanceTimeBy(600)
            onNodeWithTag("tip").assertDoesNotExist()
            onNodeWithTag("carrier").performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(300)
            onNodeWithTag("next").assertIsFocused()
            onNodeWithTag("next").performKeyInput {
                keyDown(Key.ShiftLeft)
                pressKey(Key.Tab)
                keyUp(Key.ShiftLeft)
            }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("tip").assertExists()
            onNodeWithTag("carrier").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("tip").assertDoesNotExist()
            onNodeWithTag("carrier").performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(300)
            onNodeWithTag("next").assertIsFocused()
            onNodeWithTag("tip").assertDoesNotExist()
            // Back on the carrier, it shows again: Escape put it away for that visit only.
            onNodeWithTag("next").performKeyInput {
                keyDown(Key.ShiftLeft)
                pressKey(Key.Tab)
                keyUp(Key.ShiftLeft)
            }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("tip").assertExists()
        }

    @Test
    fun `a held finger shows it, and the rich tooltip's action acts on a 48 dp target`() =
        runComposeUiTest {
            var acted = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 400.dp)) {
                        FieldTooltipBox(
                            {
                                FieldRichTooltip(
                                    "Reset",
                                    "Back to the defaults.",
                                    Modifier.testTag(
                                        "tip",
                                    ),
                                    action = "Got it",
                                    onAction = {
                                        acted++
                                    },
                                )
                            },
                            Modifier.offset(200.dp, 300.dp).testTag("carrier"),
                        ) { FieldIconButton(FieldIcons.Tune, "Reset settings", {}) }
                    }
                }
            }
            // A tap is the carrier's, not a request for its tooltip.
            onNodeWithTag("carrier").performTouchInput { click() }
            waitForIdle()
            mainClock.advanceTimeBy(600)
            onNodeWithTag("tip").assertDoesNotExist()
            onNodeWithTag("carrier").performTouchInput { longClick() }
            waitForIdle()
            val tip = onNodeWithTag("tip").fetchSemanticsNode().boundsInWindow
            assertEquals(256 * density.density, tip.width, 0.5f, "256 wide")
            val action = onNodeWithText("Got it").fetchSemanticsNode().boundsInWindow
            assertEquals(48 * density.density, action.height, 0.5f, "a 48 dp target")
            onNodeWithText("Got it").performClick()
            assertEquals(1, acted)
        }

    /** The mean difference per channel from [ground] over [r]: how much of the plate is drawn. */
    private fun ink(
        f: PixelMap,
        ground: PixelMap,
        r: Rect,
    ): Float {
        var sum = 0f
        var n = 0
        for (y in r.top.toInt() until r.bottom.toInt()) {
            for (x in r.left.toInt() until r.right.toInt()) {
                val a = f[x, y]
                val b = ground[x, y]
                sum +=
                    kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) +
                    kotlin.math.abs(a.blue - b.blue)
                n += 3
            }
        }
        return sum / n
    }

    @Test
    fun `it fades in and out over overlay fade, under reduced motion too, and leaving it is gone for a reader`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    FieldTheme(reducedMotion = reduced, breathe = false) {
                        FieldHost(
                            Modifier.size(600.dp, 400.dp).background(FieldTheme.colors.ground).testTag("window"),
                        ) {
                            FieldTooltipBox(
                                { FieldPlainTooltip("Restore the default settings", Modifier.testTag("tip")) },
                                Modifier.offset(200.dp, 200.dp),
                            ) { FieldButton("Reset", {}, Modifier.testTag("carrier")) }
                        }
                    }
                }
                mainClock.advanceTimeBy(200)
                val ground = onNodeWithTag("window").captureToImage().toPixelMap()
                // Where the plate stands: 4 dp above the carrier, 32 tall, centred, at most 256 wide.
                val c = onNodeWithTag("carrier").fetchSemanticsNode().boundsInWindow
                val d = density.density
                val plate = Rect(c.center.x - 128 * d, c.top - 36 * d, c.center.x + 128 * d, c.top - 4 * d)

                fun frames(n: Int): List<Float> =
                    List(n) {
                        mainClock.advanceTimeBy(16)
                        ink(onNodeWithTag("window").captureToImage().toPixelMap(), ground, plate)
                    }
                // Shown by the keyboard's focus, which shows it at once: the fade alone sets the frames.
                onNodeWithTag("carrier").requestFocus()
                val fadeIn = frames(14)
                val full = fadeIn.last()
                assertTrue(
                    plate.contains(onNodeWithTag("tip").fetchSemanticsNode().boundsInWindow.center),
                    "where it stands",
                )
                onNodeWithTag("carrier").performKeyInput { pressKey(Key.Escape) }
                mainClock.advanceTimeBy(16)
                val gone = runCatching { onNodeWithTag("tip").fetchSemanticsNode() }.isFailure
                val fadeOut =
                    listOf(ink(onNodeWithTag("window").captureToImage().toPixelMap(), ground, plate)) + frames(13)
                val what = "reduced=$reduced in=$fadeIn out=$fadeOut"
                assertTrue(full > 0.05f, "the plate is drawn at rest: $what")

                // 150 ms of 16 ms frames: the plate between 5 % and 95 % of itself for at least five frames each way,
                // never going back, and whole (or gone) within the fade and the three frames the popup takes to start.
                fun partial(v: List<Float>) = v.count { it > 0.05f * full && it < 0.95f * full }
                assertTrue(partial(fadeIn) >= 5, "fading in over several frames: $what")
                assertTrue(fadeIn.zipWithNext().all { (a, b) -> b >= a - 0.02f * full }, "fading in, never back: $what")
                assertTrue(fadeIn.drop(12).all { it >= 0.98f * full }, "whole after 208 ms: $what")
                assertTrue(partial(fadeOut) >= 5, "fading out over several frames: $what")
                assertTrue(
                    fadeOut.zipWithNext().all { (a, b) ->
                        b <= a + 0.02f * full
                    },
                    "fading out, never back: $what",
                )
                assertTrue(fadeOut.drop(12).all { it <= 0.02f * full }, "gone after 208 ms: $what")
                assertTrue(gone, "a leaving tooltip is gone for a reader from its first frame: $what")
            }
        }
    }
}
