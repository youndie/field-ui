package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.click
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-105: the text field and the search after the designer's answers 25, 29, 43 and 48 (2026-11-22). */
@OptIn(ExperimentalTestApi::class)
class FieldTextFieldDesignerTest {
    private val devices = listOf("Keyboard", "Keyboard Bluetooth", "Kettle", "Headphones")

    /** The sample's search: the devices starting with the query. */
    @Composable
    private fun SampleSearch() {
        var query by remember { mutableStateOf("") }
        val matches = if (query.isEmpty()) emptyList() else devices.filter { it.startsWith(query, ignoreCase = true) }
        FieldSearchBar(
            query,
            { query = it },
            Modifier.width(300.dp).testTag("s"),
            suggestions = matches,
            onSuggestionClick = { query = matches[it] },
        )
    }

    /**
     * The panel's drawn bottom, px: the lowest pixel of the column 280 px in — right of the words — that is not the
     * ground, under the bar's 48.
     */
    private fun SkikoComposeUiTest.bottom(ground: Color): Int {
        val map = captureToImage().toPixelMap()
        var last = 0
        for (y in 50 until map.height) {
            val p = map[280, y]
            val apart =
                maxOf(abs(p.red - ground.red), abs(p.green - ground.green), abs(p.blue - ground.blue)) * 255
            if (apart > 8) last = y
        }
        return last
    }

    /** The panel's drawn bottom every 16 ms for [ms]. */
    private fun SkikoComposeUiTest.bottoms(
        ground: Color,
        ms: Int,
    ): List<Int> =
        List(ms / 16) {
            mainClock.advanceTimeBy(16)
            bottom(ground)
        }

    /**
     * The designer's 29: the open panel's height changes over `field.merge` as its suggestions change. Keyed by place,
     * a letter that dropped a suggestion («Ke» → «Key», three rows to two) threw: the dropped row was drawn from an
     * index past the new list. A suggestion that goes fades and its place closes over `field.merge`; one that comes
     * grows in over it; the height never jumps.
     */
    @Test
    fun `the open panel's height changes over field merge as the suggestions change`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            var ground = Color.Unspecified
            setContent {
                FieldTheme(breathe = false) {
                    ground = FieldTheme.colors.ground
                    Box(Modifier.size(400.dp, 400.dp).background(ground)) { SampleSearch() }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            onNodeWithTag("s").performTextInput("Ke")
            mainClock.advanceTimeBy(600)
            val three = bottom(ground)
            onNodeWithTag("s").performTextInput("y")
            val shrinking = bottoms(ground, 600)
            val two = shrinking.last()
            val row = three - two
            assertTrue(row in 40..50, "a row of 44 less: $three to $two")
            assertTrue(shrinking.zipWithNext().all { (a, b) -> b <= a }, "never taller: $shrinking")
            assertTrue(shrinking.zipWithNext().all { (a, b) -> a - b < row / 4 }, "no jump: $shrinking")
            val between = shrinking.count { it in (two + 1)..(three - 1) }
            // `field.merge`, 200 ms: some 12 frames of 16 between the two heights.
            assertTrue(between in 9..14, "between the heights for $between frames: $shrinking")
            onNodeWithTag("s").performKeyInput { pressKey(Key.Backspace) }
            val growing = bottoms(ground, 600)
            assertEquals(three, growing.last(), "three rows again: $growing")
            assertTrue(growing.zipWithNext().all { (a, b) -> b >= a }, "never shorter: $growing")
            assertTrue(growing.zipWithNext().all { (a, b) -> b - a < row / 4 }, "no jump: $growing")
            val rising = growing.count { it in (two + 1)..(three - 1) }
            assertTrue(rising in 9..14, "between the heights for $rising frames: $growing")
        }

    /** The ink of rows [y0] until [y1] over the first 300 px: how far each pixel stands from [ground], summed. */
    private fun SkikoComposeUiTest.ink(
        ground: Color,
        y0: Int,
        y1: Int,
    ): Double {
        val map = captureToImage().toPixelMap()
        var sum = 0.0
        for (y in y0 until y1) {
            for (x in 0 until 300) {
                val p = map[x, y]
                sum += maxOf(abs(p.red - ground.red), abs(p.green - ground.green), abs(p.blue - ground.blue))
            }
        }
        return sum
    }

    /**
     * The designer's 25: the helper's room is always kept and its text fades in over `overlay.fade`; nothing moves. A
     * helper arriving pushed what stood under the field 20 dp down in one frame, and its leaving pulled it back (B-89,
     * F-text-field-14).
     */
    @Test
    fun `the helper's room is kept and its text fades in and out while nothing moves`() =
        runSkikoComposeUiTest(Size(400f, 200f), Density(1f)) {
            mainClock.autoAdvance = false
            var ground = Color.Unspecified
            var helper by mutableStateOf<String?>(null)
            setContent {
                FieldTheme(breathe = false) {
                    ground = FieldTheme.colors.ground
                    Column(Modifier.size(400.dp, 200.dp).background(ground)) {
                        FieldTextField("Home", {}, Modifier.width(300.dp).testTag("f"), label = "Name", helper = helper)
                        BasicText("Under", Modifier.testTag("under"))
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            // 52 for the field, 4 and a line of 16 for the helper.
            assertEquals(72f, onNodeWithTag("f").fetchSemanticsNode().boundsInRoot.height, 0.5f, "the room kept")
            val under = onNodeWithTag("under").fetchSemanticsNode().boundsInRoot.top
            assertEquals(0.0, ink(ground, 56, 72), "no helper, no ink")

            fun frames(): List<Double> =
                List(20) {
                    mainClock.advanceTimeBy(16)
                    assertEquals(
                        under,
                        onNodeWithTag("under").fetchSemanticsNode().boundsInRoot.top,
                        "nothing moves at +${16 * (it + 1)}",
                    )
                    ink(ground, 56, 72)
                }
            helper = "At least 2 characters"
            val fadingIn = frames()
            val full = fadingIn.last()
            assertTrue(full > 0.0, "the helper drawn")
            assertTrue(fadingIn.zipWithNext().all { (a, b) -> b >= a - 1e-6 }, "fading in: $fadingIn")
            val partIn = fadingIn.count { it > full * 0.1 && it < full * 0.9 }
            // `overlay.fade`, 150 ms: some 9 frames of 16, of which the middle stand between a tenth and nine.
            assertTrue(partIn in 3..9, "between nothing and the whole for $partIn frames: $fadingIn")
            assertEquals(full, fadingIn[12], full * 0.02, "whole by 208 ms: $fadingIn")
            helper = null
            val fadingOut = frames()
            assertTrue(fadingOut.zipWithNext().all { (a, b) -> b <= a + 1e-6 }, "fading out: $fadingOut")
            val partOut = fadingOut.count { it > full * 0.1 && it < full * 0.9 }
            assertTrue(partOut in 3..9, "between the whole and nothing for $partOut frames: $fadingOut")
            assertEquals(0.0, fadingOut.last(), "gone: $fadingOut")
        }

    /** The light of the line of the field or the search tagged [tag], as the host reads it: `null` when it emits none. */
    private fun line(
        host: FieldHostState,
        top: Float,
    ): Double? = host.registered.single { it.k == "l" && it.h == 2.0 && abs(it.y - top) < 80 }.e

    /**
     * The designer's 48, as R4-TextInputs draws it: a focused field's line lights its surroundings — a source of full
     * strength — and a hovered one's faintly, the page's `#8A8A8A`; the search's the same. The kit's line was no
     * source at all (B-89, F-text-field-16).
     */
    @Test
    fun `a focused field's line lights its ground, a hovered one faintly`() =
        runSkikoComposeUiTest(Size(400f, 260f), Density(1f)) {
            mainClock.autoAdvance = false
            var ground = Color.Unspecified
            var state: FieldHostState? = null
            setContent {
                FieldTheme(breathe = false) {
                    ground = FieldTheme.colors.ground
                    FieldHost(Modifier.size(400.dp, 260.dp).background(ground)) {
                        state = LocalFieldHost.current
                        Column(Modifier.padding(start = 40.dp, top = 40.dp)) {
                            FieldTextField("Home", {}, Modifier.width(300.dp).testTag("f"), label = "Name")
                            Box(Modifier.padding(top = 40.dp)) { SampleSearch() }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            val host = assertNotNull(state)
            val faint = 138.0 / 255

            // The ground 10 to 26 px under the field's line, over its length.
            fun glow(): Double {
                val map = captureToImage().toPixelMap()
                var sum = 0.0
                for (y in 102 until 118) {
                    for (x in 60 until 320) {
                        val p = map[x, y]
                        sum += maxOf(abs(p.red - ground.red), abs(p.green - ground.green), abs(p.blue - ground.blue))
                    }
                }
                return sum
            }
            assertEquals(null, line(host, 90f), "at rest the line emits nothing")
            assertEquals(0.0, glow(), "and its ground is bare")
            onNodeWithTag("f").performMouseInput { moveTo(Offset(150f, 30f)) }
            mainClock.advanceTimeBy(200)
            assertEquals(faint, assertNotNull(line(host, 90f), "hovered, a source"), 0.002)
            val hovered = glow()
            assertTrue(hovered > 0.0, "hovered, the ground lit")
            onNodeWithTag("f").performMouseInput { moveTo(Offset(150f, 200f)) }
            mainClock.advanceTimeBy(200)
            assertEquals(null, line(host, 90f), "the mouse gone, no light")
            onRoot().performKeyInput { pressKey(Key.Tab) }
            val turning =
                List(12) {
                    mainClock.advanceTimeBy(16)
                    line(host, 90f) ?: 0.0
                }
            assertTrue(turning.zipWithNext().all { (a, b) -> b >= a }, "lighting with the line's turn: $turning")
            assertTrue(turning.count { it > 0.05 && it < 0.95 } >= 3, "over frames, as the line turns: $turning")
            mainClock.advanceTimeBy(200)
            assertEquals(1.0, assertNotNull(line(host, 90f)), 0.001, "focused, a full source")
            val focused = glow()
            assertTrue(focused > hovered * 1.3, "focused the ground is lit more than hovered: $focused, $hovered")
            // The search: hovered faintly, focused fully.
            onNodeWithTag("s").performMouseInput { moveTo(Offset(150f, 24f)) }
            mainClock.advanceTimeBy(200)
            assertEquals(faint, assertNotNull(line(host, 186f), "the search hovered"), 0.002)
            onNodeWithTag("s").performTouchInput { click(Offset(150f, 24f)) }
            mainClock.advanceTimeBy(300)
            assertEquals(1.0, assertNotNull(line(host, 186f), "the search focused"), 0.001)
            assertEquals(null, line(host, 90f), "the field, blurred and left by the mouse, dark again")
        }

    /**
     * The designer's 43 and 48: the caret 2 dp in the accent where the platform lets its width be set, else the system
     * width in the accent. Compose 1.12's `BasicTextField` takes the caret's colour (`cursorBrush`) and not its width,
     * `DefaultCursorThickness` being internal — 2 dp on Android and iOS, 1 dp on the desktop — so the kit keeps the
     * platform's caret and colours it. On the desktop: the accent, 1 dp wide at any density (B-89, F-text-field-01).
     */
    @Test
    fun `the caret is the platform's width in the accent, in the field and the search`() {
        for (d in listOf(1f, 2f)) {
            for (search in listOf(false, true)) {
                runSkikoComposeUiTest(Size(400f * d, 120f * d), Density(1f)) {
                    mainClock.autoAdvance = false
                    var accent = Color.Unspecified
                    setContent {
                        CompositionLocalProvider(LocalDensity provides Density(d)) {
                            FieldTheme(breathe = false) {
                                accent = FieldTheme.colors.accent
                                Box(Modifier.size(400.dp, 120.dp).background(FieldTheme.colors.ground)) {
                                    var v by remember { mutableStateOf("") }
                                    if (search) {
                                        FieldSearchBar(v, { v = it }, Modifier.width(300.dp).testTag("f"))
                                    } else {
                                        FieldTextField(v, { v = it }, Modifier.width(300.dp).testTag("f"))
                                    }
                                }
                            }
                        }
                    }
                    mainClock.advanceTimeBy(100)
                    onNodeWithTag("f").performTouchInput { click(Offset(150f * d, 30f * d)) }
                    // The focus's turn done, and the caret shown again by the typing.
                    mainClock.advanceTimeBy(400)
                    onNodeWithTag("f").performTextInput("Home")
                    mainClock.advanceTimeBy(50)
                    val map = captureToImage().toPixelMap()
                    // The value row, above the line (the field's 20..48, the search's 12..40), inside it by 4.
                    val rows =
                        if (search) {
                            (16 * d).toInt() until (36 * d).toInt()
                        } else {
                            (24 * d).toInt() until
                                (44 * d).toInt()
                        }
                    // Right of the search's icon, which turns to the accent too.
                    val from = if (search) (30 * d).toInt() else 0
                    val columns =
                        (from until map.width).filter { x ->
                            rows.any { y ->
                                val p = map[x, y]
                                abs(p.red - accent.red) * 255 <= 2 && abs(p.green - accent.green) * 255 <= 2 &&
                                    abs(p.blue - accent.blue) * 255 <= 2
                            }
                        }
                    assertEquals(
                        listOf(d.toInt()),
                        listOf(columns.size),
                        "the caret's columns in the accent at density $d (search $search): $columns",
                    )
                }
            }
        }
    }
}
