package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * B-23: the snackbar comes up over field.merge with one swell; its action acts and presses it by half. B-89: as it
 * looks and moves.
 */
@OptIn(ExperimentalTestApi::class)
class FieldSnackbarBehaviourTest {
    /** The snackbar's block: the widest shape 48 tall (the action's own is invisible, inside it). */
    private fun bar(host: FieldHostState): FieldPrim? =
        host.registered.filter { it.h == 48.0 && it.al != 0.0 }.maxByOrNull { it.w }

    private class Run(
        val mid: Double,
        val up: FieldPrim,
        val swells: Int,
        val gone: FieldPrim?,
    )

    private fun run(
        width: Int,
        reduced: Boolean,
    ): Run {
        var out: Run? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var message by mutableStateOf<String?>(null)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(width.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldSnackbarHost(message)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            message = "Device forgotten"
            mainClock.advanceTimeBy(116)
            val mid = bar(host)?.y ?: Double.NaN
            val swells = host.medium.live.count { it.amp == 0.9 && it.lam == 80.0 }
            mainClock.advanceTimeBy(300)
            val up = assertNotNull(bar(host))
            message = null
            mainClock.advanceTimeBy(400)
            out = Run(mid, up, swells, bar(host))
        }
        return assertNotNull(out)
    }

    @Test
    fun `it comes up over field merge with one swell and goes, 16 from the edge, the width less 32`() {
        val r = run(390, reduced = false)
        assertEquals(600.0 - 16 - 48, r.up.y, 0.5)
        assertEquals(16.0, r.up.x, 0.5)
        assertEquals(358.0, r.up.w, 0.5)
        assertTrue(r.mid in r.up.y + 2..r.up.y + 70, "mid-way at 100 ms: ${r.mid}")
        assertEquals(1, r.swells)
        assertNull(r.gone, "gone")
    }

    @Test
    fun `on a desktop it is at most 480, centred, and under reduced motion it is there at once with no swell`() {
        // The test's window is 1024 wide.
        val d = run(1000, reduced = false)
        assertEquals(480.0, d.up.w, 0.5)
        assertEquals((1000.0 - 480) / 2, d.up.x, 0.5)
        val r = run(390, reduced = true)
        assertEquals(600.0 - 16 - 48, r.mid, 0.5)
        assertEquals(0, r.swells)
    }

    @Test
    fun `the action acts, its press presses the snackbar by half, and the message is a polite live region`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var undone = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldSnackbar("Device forgotten", actionLabel = "Undo", onAction = { undone++ })
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            onNodeWithText(
                "Device forgotten",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            onNodeWithText("Undo").performTouchInput { down(center) }
            mainClock.advanceTimeBy(150)
            assertEquals(0.5, bar(assertNotNull(state))?.p ?: 0.0, 1e-6)
            onNodeWithText("Undo").performTouchInput { up() }
            mainClock.advanceTimeBy(150)
            assertEquals(1, undone)
            onNodeWithText("Undo").performClick()
            mainClock.advanceTimeBy(150)
            assertEquals(2, undone)
        }

    @Test
    fun `a long message ends before the action, and a long action takes at most half the snackbar`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var message by mutableStateOf("A message far too long for one line of a snackbar, which must end somewhere")
            var action by mutableStateOf("Undo")
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        FieldSnackbar(message, Modifier.width(358.dp), actionLabel = action, onAction = {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)

            fun text(t: String) = onNodeWithText(t, useUnmergedTree = true).getBoundsInRoot()
            // Before B-89 the message ran under the action to 16 dp from the end: «…of a snackbarUndo».
            assertTrue(
                text(message).right <= text(action).left - 16.dp + 0.5.dp,
                "the message ${text(message)} ends 16 dp before the action ${text(action)}",
            )
            action = "Restore every device and every setting there is"
            message = "Short"
            mainClock.advanceTimeBy(32)
            val button = onNodeWithText(action).getBoundsInRoot()
            assertTrue(button.right - button.left <= 179.dp + 0.5.dp, "the action at most half of 358: $button")
            assertTrue(
                text(message).right <= text(action).left - 16.dp + 0.5.dp,
                "the message stands: ${text(message)}",
            )
        }

    @Test
    fun `leaving, the action takes no press, no click and no focus`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var message by mutableStateOf<String?>("Device forgotten")
            var undone = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldSnackbarHost(message, actionLabel = "Undo", onAction = { undone++ })
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            onNodeWithText("Undo").assertIsEnabled()
            message = null
            mainClock.advanceTimeBy(48)
            // Mid-way down, still drawn: before B-89 its Undo still undid and pressed the block.
            onNodeWithText("Undo").assertIsDisplayed().assertIsNotEnabled()
            onNodeWithText("Undo").performTouchInput { down(center) }
            mainClock.advanceTimeBy(48)
            assertEquals(0.0, bar(assertNotNull(state))?.p ?: 0.0, 1e-6, "not pressed")
            onNodeWithText("Undo").performTouchInput { up() }
            mainClock.advanceTimeBy(16)
            assertEquals(0, undone)
        }

    @Test
    fun `switching reduced motion off moves nothing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var message by mutableStateOf<String?>(null)
            var reduced by mutableStateOf(true)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldSnackbarHost(message)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            message = "Device forgotten"
            mainClock.advanceTimeBy(300)
            message = null
            mainClock.advanceTimeBy(64)
            message = "Back"
            mainClock.advanceTimeBy(64)
            reduced = false
            // Before B-89 the hidden tween had kept running under reduced motion: the snackbar dropped 13 dp and
            // came back up.
            repeat(12) { frame ->
                mainClock.advanceTimeBy(16)
                assertEquals(600.0 - 16 - 48, bar(assertNotNull(state))?.y ?: Double.NaN, 0.5, "frame ${frame + 1}")
            }
        }

    @Test
    fun `composed with a message, it comes up from the edge with its swell`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldSnackbarHost("There from the start")
                    }
                }
            }
            val ys = mutableListOf<Double>()
            var swells = 0
            repeat(20) {
                mainClock.advanceTimeBy(16)
                val host = assertNotNull(state)
                bar(host)?.let { ys += it.y }
                swells = maxOf(swells, host.medium.live.count { it.amp == 0.9 && it.lam == 80.0 })
            }
            // Before B-89 it stood at its place from the first frame, with no swell.
            assertTrue(ys.first() > 600.0 - 16 - 48 + 20, "it comes from the edge: $ys")
            assertTrue(ys.zipWithNext().all { (a, b) -> b <= a }, "only up: $ys")
            assertEquals(600.0 - 16 - 48, ys.last(), 0.5)
            assertEquals(1, swells)
        }
}
