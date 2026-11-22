package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-89: how the checks and the switch look and move, frame by frame, as the host draws them — what the
 * look-and-motion pass found in the contact sheets (`logs/b-89/checks-switch.md`).
 */
@OptIn(ExperimentalTestApi::class)
class FieldChecksMotionTest {
    /** The mean of a pixel's channels, 0..255, at ([x], [y]) px of the node tagged [tag]. */
    private fun ComposeUiTest.lum(
        tag: String,
        x: Int,
        y: Int,
    ): Float {
        val c = onNodeWithTag(tag).captureToImage().toPixelMap()[x, y]
        return (c.red + c.green + c.blue) / 3f * 255f
    }

    /** The largest step from one frame to the next, as a share of the whole change from the first to the last. */
    private fun List<Float>.largestStepShare(): Float {
        val whole = abs(last() - first())
        return zipWithNext { a, b -> abs(b - a) }.max() / whole
    }

    /**
     * F-checks-switch-01: a quick click turns a checkbox's and a radio's selection over 160 ms — the form's fill,
     * edge and light and the mark with it — and the dash gives way to the check; under reduced motion all of it is
     * there on the first frame. Before, the form turned and the mark popped in one frame.
     */
    @Test
    fun `a check and a radio turn over 160 ms with their marks, at once under reduced motion`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var box by mutableStateOf(false)
                var tri by mutableStateOf(ToggleableState.Indeterminate)
                var radio by mutableStateOf(false)
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(2f)) {
                        FieldTheme(FieldMode.Dark, reducedMotion = reduced) {
                            FieldHost(Modifier.size(300.dp, 100.dp)) {
                                state = LocalFieldHost.current
                                Row {
                                    FieldCheckbox(box, { box = it }, Modifier.testTag("c"))
                                    FieldTriStateCheckbox(tri, {}, Modifier.testTag("t"))
                                    FieldRadio(radio, { radio = true }, Modifier.testTag("r"))
                                }
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(500)
                val host = assertNotNull(state)

                fun form(i: Int): FieldPrim = host.registered.filter { it.w == 20.0 }.sortedBy { it.x }[i]

                fun dot(): FieldPrim? = host.registered.singleOrNull { it.w == 9.0 }
                val selection = mutableListOf(form(0).s ?: 0.0)
                val radioSelection = mutableListOf(form(2).s ?: 0.0)
                val dots = mutableListOf(0.0)
                // A point on the check's long stroke, 26.25 × 24.25 dp into the target; the dash at the centre.
                val mark = mutableListOf(lum("c", 52, 48))
                val dash = mutableListOf(lum("t", 48, 48))
                onNodeWithTag("c").performClick()
                onNodeWithTag("r").performClick()
                tri = ToggleableState.On
                repeat(14) {
                    mainClock.advanceTimeBy(16)
                    selection += form(0).s ?: 0.0
                    radioSelection += form(2).s ?: 0.0
                    dots += dot()?.al ?: 0.0
                    mark += lum("c", 52, 48)
                    dash += lum("t", 48, 48)
                }
                assertEquals(1.0, selection.last(), 1e-6, "the box ends checked")
                assertEquals(1.0, radioSelection.last(), 1e-6, "the radio ends selected")
                assertEquals(1.0, dots.last(), 1e-6, "the dot ends whole")
                assertTrue(mark.last() - mark.first() > 60f, "the check shows: $mark")
                assertTrue(dash.first() - dash.last() > 40f, "the dash goes: $dash")
                if (reduced) {
                    assertEquals(1.0, selection[1], 1e-6, "reduced: the box is checked on the first frame")
                    assertEquals(1.0, dots[1], 1e-6, "reduced: the dot is whole on the first frame")
                } else {
                    for ((name, values) in listOf("box" to selection, "radio" to radioSelection, "dot" to dots)) {
                        val steps = values.zipWithNext { a, b -> abs(b - a) }
                        assertTrue(steps.max() <= 0.25, "$name: the turn steps by ${steps.max()} in a frame: $values")
                    }
                    assertTrue(mark.largestStepShare() <= 0.4f, "the check pops in: $mark")
                    assertTrue(dash.largestStepShare() <= 0.4f, "the dash vanishes in a frame: $dash")
                }
            }
        }
    }

    /**
     * F-checks-switch-02: squeezed by its row, a switch keeps its track of 44 × 22 and a check its form of 20, standing
     * on whatever the target is given. Before, the track shrank to the width left — none after a long label, or the
     * knob's 20 alone — and the forms with it.
     */
    @Test
    fun `squeezed, the track and the forms keep their size`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 300.dp)) {
                        state = LocalFieldHost.current
                        Column {
                            Row(Modifier.width(120.dp)) {
                                Box(Modifier.width(100.dp))
                                FieldSwitch(true, {})
                            }
                            Row(Modifier.width(110.dp)) {
                                Box(Modifier.width(100.dp))
                                FieldCheckbox(true, {})
                            }
                            Row(Modifier.width(110.dp)) {
                                Box(Modifier.width(100.dp))
                                FieldRadio(true, {})
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            val host = assertNotNull(state)
            val shapes = host.registered.sortedBy { it.y }.map { "${it.k} ${it.w.toInt()}×${it.h.toInt()}" }
            assertEquals(listOf("n 44×22", "a 22×22"), shapes.take(2).sorted().reversed(), "the switch: $shapes")
            assertEquals(2, shapes.count { it.endsWith("20×20") }, "the box and the circle: $shapes")
            assertEquals(1, shapes.count { it == "a 9×9" }, "the dot: $shapes")
        }

    /**
     * F-checks-switch-03: the radio's dot is its mark, as the check is the checkbox's, and stands still while a wave
     * passes. Before, the medium pulled its 9 dp contour in by up to 2 dp, and after a press the dot stood at half
     * its size for about 100 ms.
     */
    @Test
    fun `the radio's dot keeps its size while the wave of a press passes`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    FieldTheme(FieldMode.Dark) {
                        FieldHost(Modifier.size(200.dp, 100.dp)) {
                            Row { FieldRadio(true, {}, Modifier.testTag("r")) }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)

            // The pixels within 6 px of the centre (the dot is 9 px in radius at density 2) close to the dot's colour.
            fun dotPixels(): Int {
                val map = onNodeWithTag("r").captureToImage().toPixelMap()
                val dot = map[48, 48]
                var n = 0
                for (y in 42..54) {
                    for (x in 42..54) {
                        if ((x - 48) * (x - 48) + (y - 48) * (y - 48) > 36) continue
                        val c = map[x, y]
                        val d = max(max(abs(c.red - dot.red), abs(c.green - dot.green)), abs(c.blue - dot.blue))
                        if (d * 255f <= 40f) n++
                    }
                }
                return n
            }
            val rest = dotPixels()
            onNodeWithTag("r").performTouchInput { down(center) }
            mainClock.advanceTimeBy(96)
            onNodeWithTag("r").performTouchInput { up() }
            val counts = mutableListOf<Int>()
            repeat(30) {
                mainClock.advanceTimeBy(16)
                counts += dotPixels()
            }
            assertTrue(counts.min() >= rest - 3, "the dot shrinks as the wave passes: $rest at rest, then $counts")
        }
}
