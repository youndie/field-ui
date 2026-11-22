package io.github.youndie.field.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-89: how the buttons move, frame by frame, as the host draws them — what the look-and-motion pass found in the
 * contact sheets (`logs/b-89/buttons.md`).
 */
@OptIn(ExperimentalTestApi::class)
class FieldButtonMotionTest {
    /**
     * F-buttons-01: a control with no shape at rest — the text button, the icon button, an icon toggle turned off by
     * the press — shows its pressed block over the press's 70 ms and keeps it while the press eases out. Before, the
     * block stood whole on the first frame and left on the first frame after the release, with its light.
     */
    @Test
    fun `a shapeless button's press block comes and goes over the press, not in one frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var bell by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(500.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldButton("Text", {}, Modifier.testTag("t"), style = FieldButtonStyle.Text)
                            FieldIconButton(FieldIcons.Edit, "Edit", {}, Modifier.testTag("i"))
                            val toggle = Modifier.testTag("b")
                            FieldIconToggleButton(bell, { bell = it }, FieldIcons.Notifications, "Bell", toggle)
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val host = assertNotNull(state)
            for ((index, tag) in listOf("t", "i", "b").withIndex()) {
                fun prim(): FieldPrim = host.registered.filter { it.h == 44.0 }.sortedBy { it.x }[index]
                val frames = mutableListOf<FieldPrim>()
                onNodeWithTag(tag).performTouchInput { down(center) }
                repeat(10) {
                    mainClock.advanceTimeBy(16)
                    frames += prim()
                }
                onNodeWithTag(tag).performTouchInput { up() }
                repeat(14) {
                    mainClock.advanceTimeBy(16)
                    frames += prim()
                }
                val alphas = frames.map { it.al ?: 1.0 }
                val steps = alphas.zipWithNext { a, b -> abs(b - a) }
                assertTrue(steps.max() <= 0.5, "$tag: the block's alpha steps by ${steps.max()} in a frame: $alphas")
                assertEquals(1.0, alphas[9], "$tag: held, the block is whole")
                assertEquals(0.0, alphas.last(), "$tag: released, it is gone")
                for (f in frames) {
                    if ((f.al ?: 1.0) > 0.0) assertEquals("n", f.k, "$tag: what shows is the pressed block")
                }
                mainClock.advanceTimeBy(500)
            }
            assertEquals(false, bell, "the icon toggle was turned off by its press")
        }

    /**
     * F-buttons-02: a click shorter than the press's tween turned a toggle button's selection — the accent edge, fill
     * and light — in one frame. It turns over the chip's 160 ms, on and off, and the icon toggle keeps its block while
     * it does.
     */
    @Test
    fun `a toggle button's selection turns over 160 ms on a quick click`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var sound by mutableStateOf(false)
            var bell by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(500.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldToggleButton(sound, { sound = it }, "Sound", Modifier.testTag("l"))
                            val toggle = Modifier.testTag("b")
                            FieldIconToggleButton(bell, { bell = it }, FieldIcons.Notifications, "Bell", toggle)
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val host = assertNotNull(state)
            for ((index, tag) in listOf("l", "b").withIndex()) {
                fun prim(): FieldPrim = host.registered.filter { it.h == 44.0 }.sortedBy { it.x }[index]
                val before = prim()
                onNodeWithTag(tag).performTouchInput { click(center) }
                val frames =
                    List(14) {
                        mainClock.advanceTimeBy(16)
                        prim()
                    }
                val selected = listOf(before.s ?: 0.0) + frames.map { it.s ?: 0.0 }
                val alphas = listOf(before.al ?: 1.0) + frames.map { it.al ?: 1.0 }
                val steps = selected.zipWithNext { a, b -> abs(b - a) }
                val alphaSteps = alphas.zipWithNext { a, b -> abs(b - a) }
                assertTrue(steps.max() <= 0.4, "$tag: the selection steps by ${steps.max()} in a frame: $selected")
                assertTrue(alphaSteps.max() <= 0.4, "$tag: the block's alpha steps by ${alphaSteps.max()}: $alphas")
                assertEquals(1.0 - (before.s ?: 0.0), selected.last(), "$tag: turned over within 224 ms")
                mainClock.advanceTimeBy(500)
            }
            assertEquals(true, sound)
            assertEquals(false, bell)
        }

    /**
     * F-buttons-03: loading that ends at the top of a breath. The engine's ends after three whole breaths, at 0; the
     * kit's contour stood 2 dp out and jumped back in one frame. It eases back over `field.morph`.
     */
    @Test
    fun `a loading button's contour eases back when loading ends`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var loading by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldButton("Load", {}, loading = loading)
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            val host = assertNotNull(state)
            val outsets = mutableListOf(host.registered.single().o ?: 0.0)
            assertTrue(outsets.single() > 1.8, "at the top of the breath: ${outsets.single()} dp")
            loading = false
            repeat(24) {
                mainClock.advanceTimeBy(16)
                outsets += host.registered.single().o ?: 0.0
            }
            val steps = outsets.zipWithNext { a, b -> abs(b - a) }
            assertTrue(steps.max() <= 0.3, "the contour steps by ${steps.max()} dp in a frame: $outsets")
            assertEquals(0.0, outsets.last(), "and comes to rest")
        }

    /**
     * F-buttons-04: a text button has no shape at rest, and an invisible shape emits no light, so a loading text
     * button showed nothing of its loading. It shows its surface, breathing and lit, as the icon button does.
     */
    @Test
    fun `a loading text button shows its surface, breathing and lit`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldButton("Load", {}, style = FieldButtonStyle.Text, loading = true)
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            val host = assertNotNull(state)
            val prim = host.registered.single()
            assertEquals(1.0, prim.al, "the surface shows")
            assertTrue((prim.o ?: 0.0) > 1.8, "at 0.6 s the contour is out by ${prim.o} dp")
            assertTrue(host.light.lit, "a loading text button is a source")
        }
}
