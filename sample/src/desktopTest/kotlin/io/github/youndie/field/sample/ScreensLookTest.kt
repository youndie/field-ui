package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.sample.screens.DesktopFormScreen
import io.github.youndie.field.sample.screens.DesktopListScreen
import io.github.youndie.field.sample.screens.DesktopSettingsScreen
import io.github.youndie.field.sample.screens.FormScreen
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.SettingsScreen
import io.github.youndie.field.sample.screens.SettingsWords
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-89: the screens as a user uses them — what they draw while a device opens, a row is held, a label is tapped. */
@OptIn(ExperimentalTestApi::class)
class ScreensLookTest {
    /** A screen as the sample hosts it: on the ground, under the host's light, the clock held. */
    private fun screen(
        w: Int,
        h: Int,
        window: Size = Size(w.toFloat(), h.toFloat()),
        content: @Composable () -> Unit,
        check: SkikoComposeUiTest.() -> Unit,
    ) = runSkikoComposeUiTest(window, Density(1f)) {
        mainClock.autoAdvance = false
        setContent {
            FieldTheme(FieldMode.Dark, breathe = false) {
                FieldHost(Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("root")) {
                    Box(Modifier.size(w.dp, h.dp)) { content() }
                }
            }
        }
        mainClock.advanceTimeBy(600)
        check()
    }

    private fun SkikoComposeUiTest.bounds(
        text: String,
        index: Int = 0,
    ): Rect = onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes()[index].boundsInRoot

    private fun SkikoComposeUiTest.pixels(): PixelMap = onNodeWithTag("root").captureToImage().toPixelMap()

    /** Pixels inside [r] brighter than the text's grey: the light ink of words on the dark theme. */
    private fun ink(
        px: PixelMap,
        r: Rect,
    ): Int {
        var n = 0
        for (y in r.top.toInt() until r.bottom.toInt()) {
            for (x in r.left.toInt() until r.right.toInt()) {
                val c = px[x, y]
                if (c.red > 0.7f && c.green > 0.7f && c.blue > 0.7f) n++
            }
        }
        return n
    }

    /**
     * F-screens-01: opening a device above the last one leaves every row of the list on the screen in every frame. The
     * panels were composed by position, so the panel under the open device gained a row and grew its last one in.
     */
    @Test
    fun `opening a device leaves the last row drawn in every frame`() {
        for ((case, last, tap) in listOf(Triple("phone", "TV", "Headphones"), Triple("desktop", "Gamepad", "Mouse"))) {
            val (w, h) = if (case == "phone") 390 to 844 else 1280 to 800
            screen(w, h, content = { if (case == "phone") ListScreen() else DesktopListScreen() }) {
                val at = bounds(tap).center
                val before = ink(pixels(), bounds(last))
                assertTrue(before > 20, "$case: $last's word is drawn at rest ($before px)")
                if (case == "phone") {
                    onNodeWithTag("root").performTouchInput { click(at) }
                } else {
                    onNodeWithTag("root").performMouseInput { click(at) }
                }
                val worst =
                    (1..25).minOf {
                        mainClock.advanceTimeBy(16)
                        // The row's word may not be composed at all while it grows in.
                        val nodes = onAllNodesWithText(last, useUnmergedTree = true).fetchSemanticsNodes()
                        if (nodes.isEmpty()) 0 else ink(pixels(), nodes[0].boundsInRoot)
                    }
                assertTrue(worst > before / 2, "$case: $last's word fell to $worst px of its $before while $tap opened")
            }
        }
    }

    /**
     * F-screens-02: a closed device held down stands on the accent fill, where its status is the text colour as its
     * name is (B-64); at rest the status is muted.
     */
    @Test
    fun `a held device's status is the text colour on the accent fill`() {
        screen(390, 844, content = { ListScreen() }) {
            val name = bounds("TV")
            val status =
                onAllNodesWithText("Not connected", useUnmergedTree = true)
                    .fetchSemanticsNodes()
                    .map { it.boundsInRoot }
                    .single { abs(it.center.y - name.center.y) < 4f }
            val rest = ink(pixels(), status)
            assertEquals(0, rest, "at rest the status is muted, with no ink as light as the text's")
            onNodeWithTag("root").performTouchInput { down(name.center) }
            mainClock.advanceTimeBy(200)
            val held = ink(pixels(), status)
            val word = ink(pixels(), name)
            onNodeWithTag("root").performTouchInput { up() }
            assertTrue(word > 20, "the name is the text colour on the fill ($word px)")
            assertTrue(held > 60, "the status on the fill has $held px of the text colour's ink")
        }
    }

    /** The control a label names: the kit's row, one node with the label's text (B-108). */
    private fun SkikoComposeUiTest.state(label: String) =
        onNodeWithText(label).fetchSemanticsNode().config.let {
            it.getOrNull(SemanticsProperties.ToggleableState) ?: ToggleableState(
                it.getOrNull(SemanticsProperties.Selected) == true,
            )
        }

    private fun SkikoComposeUiTest.tapLabel(
        text: String,
        mouse: Boolean,
        index: Int = 0,
    ) {
        val at = bounds(text, index).center
        if (mouse) {
            onNodeWithTag("root").performMouseInput { click(at) }
        } else {
            onNodeWithTag("root").performTouchInput { click(at) }
        }
        mainClock.advanceTimeBy(300)
    }

    /** F-screens-03: a tap on a label beside a switch, the checkbox or a radio uses the control, on every screen. */
    @Test
    fun `a tap on a control's label uses the control`() {
        for (desktop in listOf(false, true)) {
            val (w, h) = if (desktop) 1280 to 800 else 390 to 844
            screen(w, h, content = { if (desktop) DesktopSettingsScreen() else SettingsScreen() }) {
                assertEquals(ToggleableState.On, state("Bluetooth"))
                tapLabel("Bluetooth", desktop)
                assertEquals(ToggleableState.Off, state("Bluetooth"), "desktop $desktop: Bluetooth's label")
                // Past the word, up to the switch: the row's label takes its width.
                val word = bounds("Airplane mode")
                // The switch's box of 52 ends the row; its target of 48 is centred in it.
                val switchLeft = onNodeWithText("Airplane mode").fetchSemanticsNode().boundsInRoot.right - 50f
                val past = Offset((word.right + switchLeft) / 2 - 30f, word.center.y)
                onNodeWithTag("root").performTouchInput { click(past) }
                mainClock.advanceTimeBy(300)
                assertEquals(ToggleableState.On, state("Airplane mode"), "desktop $desktop: the row past the word")
            }
            screen(w, h, content = { if (desktop) DesktopFormScreen() else FormScreen() }) {
                assertEquals(ToggleableState.On, state("Connect automatically"))
                tapLabel("Connect automatically", desktop)
                assertEquals(ToggleableState.Off, state("Connect automatically"), "desktop $desktop: the option")
                assertEquals(ToggleableState.Off, state("5 GHz"))
                tapLabel("5 GHz", desktop)
                assertEquals(ToggleableState.On, state("5 GHz"), "desktop $desktop: the choice's label")
            }
        }
    }

    /** F-screens-04: a label longer than its row leaves the switch its box; the label ends in an ellipsis. */
    @Test
    fun `a long label leaves the switch in its row`() {
        val long = "Share the connection with every device in the house"
        screen(390, 844, content = { SettingsScreen(words = SettingsWords(bluetooth = long)) }) {
            // The switch has no node of its own (the row is the control, B-108): its track is read from the pixels,
            // the 44 dp track of the switch that is on — its block the accent — in the box of 52 that ends the row.
            val row = onNodeWithText(long).fetchSemanticsNode().boundsInRoot
            val word = bounds(long)
            assertTrue(row.right <= 390f - 16f + 1f, "the row ends at ${row.right}, past the column")
            assertTrue(word.right <= row.right - 52f - 16f + 1f, "the label ends at ${word.right}, over the switch")
            val track = Rect(row.right - 48f, row.center.y - 11f, row.right - 4f, row.center.y + 11f)
            val px = pixels()
            var accent = 0
            for (y in track.top.toInt() until track.bottom.toInt()) {
                for (x in track.left.toInt() until track.right.toInt()) {
                    val c = px[x, y]
                    if (c.blue > 0.6f && c.red < 0.4f) accent++
                }
            }
            assertTrue(accent > 200, "the switch's block, on, in its box: $accent accent pixels")
            assertEquals(ToggleableState.On, state(long))
        }
    }

    /**
     * F-screens-05: the desktop's rail ends with its screen. It stood 116 dp down and filled the screen's height from
     * there, so it ran 116 dp under the screen, across the sample's gap and under the next screen.
     */
    @Test
    fun `the desktop's rail ends at its screen's bottom`() {
        val screens: List<@Composable () -> Unit> =
            listOf({ DesktopSettingsScreen() }, { DesktopListScreen() }, { DesktopFormScreen() })
        for (s in screens) {
            screen(1280, 800, window = Size(1280f, 1000f), content = s) {
                val px = pixels()
                var accent = 0
                var peak = 0f
                for (y in 806 until 1000) {
                    for (x in 0 until 110) {
                        val c = px[x, y]
                        peak = max(peak, c.blue - c.red)
                        if (c.blue > 0.6f && c.red < 0.4f) accent++
                    }
                }
                assertEquals(0, accent, "accent pixels under the screen, beside it the rail (peak blue over red $peak)")
                val plate = px[40, 900]
                val ground = px[640, 990]
                assertTrue(
                    near(plate, ground),
                    "under the screen the rail's plate ($plate) where the ground is ($ground)",
                )
            }
        }
    }

    private fun near(
        a: Color,
        b: Color,
    ) = abs(a.red - b.red) < 0.02f && abs(a.green - b.green) < 0.02f && abs(a.blue - b.blue) < 0.02f
}
