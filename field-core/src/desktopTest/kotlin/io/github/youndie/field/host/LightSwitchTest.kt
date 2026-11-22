package io.github.youndie.field.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-90: a source that switches on or off at once, or changes its emission, is lit or put out in the frame it changed.
 * Lit at the next tick instead, a source switched at once came a frame late, its light stood a frame after it, and
 * the last source switched off with no wave alive left its glow for good (B-89 F-buttons-06, F-card-08).
 *
 * The glow is read from what is drawn: the lit pixels of the ground in a ring round the source, outside its block.
 */
@OptIn(ExperimentalTestApi::class)
class LightSwitchTest {
    private enum class Switch { Selection, Composition }

    /** The modes the cases run in: reduced motion, and the full motion with the breathing on and off. */
    private val modes = listOf(true to true, false to true, false to false)

    /**
     * The light on the ground within 30 dp of the block at (20, 40) 100 × 48 dp, outside it by 3 dp: the sum of the
     * red, green and blue of every pixel there over black, 0 where nothing is drawn.
     */
    private fun glow(image: BufferedImage): Int {
        var n = 0
        for (y in 10 until 118) {
            for (x in 0 until 150) {
                val inside = x in 17..122 && y in 37..90
                val c = image.getRGB(x, y)
                // Over the black the capture leaves transparent: the colour weighted by its alpha.
                if (!inside) n += ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) * (c ushr 24) / 255
            }
        }
        return n
    }

    /** The glow before the switch, and on each of the [frames] frames after it. */
    private fun glowAcross(
        switch: Switch,
        startOn: Boolean,
        reduced: Boolean,
        breathe: Boolean,
        frames: Int = 2,
    ): List<Int> {
        val glows = mutableListOf<Int>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var on by mutableStateOf(startOn)
            setContent {
                FieldTheme(reducedMotion = reduced, breathe = breathe) {
                    FieldHost(Modifier.size(300.dp, 140.dp)) {
                        val block = Modifier.offset(20.dp, 40.dp).size(100.dp, 48.dp)
                        when (switch) {
                            Switch.Selection -> Box(block.fieldShape(selected = if (on) 1f else 0f))
                            Switch.Composition -> if (on) Box(block.fieldShape(selected = 1f))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            waitForIdle()
            glows += glow(onRoot().captureToImage().toAwtImage())
            on = !on
            repeat(frames) {
                mainClock.advanceTimeByFrame()
                glows += glow(onRoot().captureToImage().toAwtImage())
            }
        }
        return glows
    }

    @Test
    fun `the last source switched off with no wave is put out in its own frame`() {
        for ((reduced, breathe) in modes) {
            val g = glowAcross(Switch.Selection, startOn = true, reduced = reduced, breathe = breathe)
            println("off reduced=$reduced breathe=$breathe: $g")
            assertTrue(g[0] > 1000, "reduced=$reduced breathe=$breathe: lit before, ${g[0]} px")
            assertEquals(0, g[1], "reduced=$reduced breathe=$breathe: glow in the frame the source went off")
            assertEquals(0, g[2], "reduced=$reduced breathe=$breathe: glow a frame later")
        }
    }

    @Test
    fun `a source switched on at once is lit in its own frame`() {
        for ((reduced, breathe) in modes) {
            val g = glowAcross(Switch.Selection, startOn = false, reduced = reduced, breathe = breathe)
            println("on reduced=$reduced breathe=$breathe: $g")
            assertEquals(0, g[0], "reduced=$reduced breathe=$breathe: dark before")
            assertTrue(g[1] > 1000, "reduced=$reduced breathe=$breathe: ${g[1]} px lit in the frame it switched on")
        }
    }

    @Test
    fun `a vanished source's light is gone in its own frame`() {
        for ((reduced, breathe) in modes) {
            val g = glowAcross(Switch.Composition, startOn = true, reduced = reduced, breathe = breathe)
            println("vanish reduced=$reduced breathe=$breathe: $g")
            assertTrue(g[0] > 1000, "reduced=$reduced breathe=$breathe: lit before, ${g[0]} px")
            assertEquals(0, g[1], "reduced=$reduced breathe=$breathe: glow in the frame the source left")
        }
    }

    @Test
    fun `a card unselected by the app dims its light with its fill, the breathing off`() =
        runComposeUiTest {
            // The selection eases out over 160 ms while nothing else wakes the clock: the light followed none of it
            // and stayed at full for good.
            mainClock.autoAdvance = false
            var selected by mutableStateOf(true)
            setContent {
                FieldTheme(reducedMotion = false, breathe = false) {
                    FieldHost(Modifier.size(300.dp, 140.dp)) {
                        val at = Modifier.offset(20.dp, 40.dp).size(100.dp, 48.dp)
                        FieldCard(at, onClick = {}, selected = selected) {}
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            waitForIdle()
            val glows = mutableListOf(glow(onRoot().captureToImage().toAwtImage()))
            selected = false
            repeat(16) {
                mainClock.advanceTimeByFrame()
                glows += glow(onRoot().captureToImage().toAwtImage())
            }
            println("card unselect: $glows")
            assertTrue(glows[0] > 1000, "lit before, ${glows[0]} px")
            val mid = glows[6]
            assertTrue(mid in 1 until glows[0], "the glow dims with the fill: ${glows[0]} then $mid at +96 ms")
            assertEquals(0, glows.last(), "and is gone once the selection has eased out")
        }

    @Test
    fun `a theme switch recolours the light in its own frame`() {
        // Under reduced motion the breath stands still, so the frame after the switch is the light theme's own.
        val scene: @androidx.compose.runtime.Composable (FieldMode) -> Unit = { mode ->
            FieldTheme(mode = mode, reducedMotion = true) {
                FieldHost(Modifier.size(300.dp, 140.dp)) {
                    Box(Modifier.offset(20.dp, 40.dp).size(100.dp, 48.dp).fieldShape(selected = 1f))
                    Box(Modifier.offset(150.dp, 40.dp).size(120.dp, 48.dp).fieldShape())
                }
            }
        }
        var expected: BufferedImage? = null
        runComposeUiTest {
            setContent { scene(FieldMode.Light) }
            waitForIdle()
            expected = onRoot().captureToImage().toAwtImage()
        }
        runComposeUiTest {
            mainClock.autoAdvance = false
            var mode by mutableStateOf(FieldMode.Dark)
            setContent { scene(mode) }
            mainClock.advanceTimeBy(400)
            waitForIdle()
            mode = FieldMode.Light
            mainClock.advanceTimeByFrame()
            val switched = onRoot().captureToImage().toAwtImage()
            val e = expected!!
            var n = 0
            for (y in 0 until e.height) for (x in 0 until e.width) if (e.getRGB(x, y) != switched.getRGB(x, y)) n++
            assertEquals(0, n, "px that differ from the light theme's own frame in the frame of the switch")
        }
    }
}
