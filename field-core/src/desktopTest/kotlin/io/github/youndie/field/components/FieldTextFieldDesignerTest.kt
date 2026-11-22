package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
