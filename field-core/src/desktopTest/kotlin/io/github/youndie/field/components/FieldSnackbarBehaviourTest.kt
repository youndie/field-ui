package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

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

    /** A host of 390 × 600 with a button on the page and the snackbar host over it, as an app composes them. */
    private class Lab {
        var message by mutableStateOf<String?>("Device forgotten")
        var dismissed = 0
        var state: FieldHostState? = null
        val host: FieldHostState get() = assertNotNull(state)

        fun bar(): FieldPrim? =
            host.registered.filter { it.h == 48.0 && it.al != 0.0 && it.w > 200 }.maxByOrNull { it.w }

        /** The swells' starts so far: one for each message that came up. */
        val swells = mutableSetOf<Double>()

        fun look() {
            host.medium.live
                .filter { it.amp == 0.9 && it.lam == 80.0 }
                .forEach { swells += it.t0 }
        }
    }

    private fun ComposeUiTest.lab(
        actionLabel: String? = null,
        dismissible: Boolean = true,
        duration: Duration? = null,
        timed: Boolean = false,
    ): Lab {
        val lab = Lab()
        mainClock.autoAdvance = false
        setContent {
            FieldTheme {
                FieldHost(Modifier.size(390.dp, 600.dp).testTag("host")) {
                    lab.state = LocalFieldHost.current
                    FieldButton("Page", {}, Modifier.testTag("page"))
                    val onDismiss: (() -> Unit)? =
                        if (dismissible) {
                            {
                                lab.dismissed++
                                lab.message = null
                            }
                        } else {
                            null
                        }
                    if (timed) {
                        FieldSnackbarHost(lab.message, actionLabel = actionLabel, onAction = {}, onDismiss = onDismiss)
                    } else {
                        FieldSnackbarHost(
                            lab.message,
                            actionLabel = actionLabel,
                            onAction = {},
                            onDismiss = onDismiss,
                            duration = duration,
                        )
                    }
                }
            }
        }
        return lab
    }

    private fun ComposeUiTest.shown(text: String): Boolean =
        onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** Frames of the snackbar 16 ms apart: which message it draws and where its block stands. */
    private fun ComposeUiTest.frames(
        lab: Lab,
        n: Int,
    ): List<Pair<String, FieldPrim?>> =
        List(n) {
            mainClock.advanceTimeBy(16)
            lab.look()
            val text =
                when {
                    shown("Device forgotten") -> "old"
                    shown("Settings restored") -> "new"
                    else -> "-"
                }
            text to lab.bar()
        }

    /** The old message goes down whole and is gone before the new one comes up from the edge, with a swell of its own. */
    private fun assertDisplaced(
        lab: Lab,
        frames: List<Pair<String, FieldPrim?>>,
    ) {
        val seq = frames.map { it.first }.filter { it != "-" }
        val firstNew = seq.indexOf("new")
        assertTrue(firstNew > 0 && seq.drop(firstNew).all { it == "new" }, "the old, then the new: $seq")
        val oldYs = frames.filter { it.first == "old" }.mapNotNull { it.second?.y }
        val newYs = frames.filter { it.first == "new" }.mapNotNull { it.second?.y }
        assertTrue(oldYs.zipWithNext().all { (a, b) -> b >= a }, "the old only goes down: $oldYs")
        assertTrue(oldYs.last() >= 600.0, "the old goes past the edge before the new shows: $oldYs")
        assertTrue(newYs.first() >= 584.0, "the new comes from the edge: $newYs")
        assertTrue(newYs.zipWithNext().all { (a, b) -> b <= a }, "the new only goes up: $newYs")
        assertEquals(600.0 - 16 - 48, newYs.last(), 0.5)
        assertEquals(2, lab.swells.size, "a swell for each: ${lab.swells}")
    }

    @Test
    fun `a new message displaces the one shown - it goes down, then the new one comes up with its swell`() =
        runComposeUiTest {
            val lab = lab()
            mainClock.advanceTimeBy(700)
            lab.look()
            lab.message = "Settings restored"
            // Before B-102 the text changed in place in one frame, with no exit, no entrance and no swell.
            assertDisplaced(lab, frames(lab, 40))
        }

    @Test
    fun `a message given while one leaves waits for the end of its exit`() =
        runComposeUiTest {
            val lab = lab()
            mainClock.advanceTimeBy(700)
            lab.look()
            lab.message = null
            mainClock.advanceTimeBy(80)
            lab.message = "Settings restored"
            // Before B-102 the leaving snackbar took the new text half-way down and turned back up.
            assertDisplaced(lab, frames(lab, 40))
        }

    @Test
    fun `a finger's swipe past half its width throws it away sideways and dismisses it, a short one goes back`() =
        runComposeUiTest {
            val lab = lab(actionLabel = "Undo")
            mainClock.advanceTimeBy(700)
            val host = onNodeWithTag("host")
            // Short: about 60 dp, held still, let go — it goes back, nothing dismissed.
            host.performTouchInput { down(Offset(80f, 560f)) }
            repeat(4) {
                host.performTouchInput { moveBy(Offset(20f, 0f), 16) }
                mainClock.advanceTimeBy(16)
            }
            mainClock.advanceTimeBy(80)
            host.performTouchInput { up() }
            val back = List(20) { mainClock.advanceTimeBy(16).let { assertNotNull(lab.bar()).x } }
            assertEquals(0, lab.dismissed)
            assertTrue(back.zipWithNext().all { (a, b) -> b <= a }, "back: $back")
            assertEquals(16.0, back.last(), 0.5)
            // Far: it follows the finger step by step, held still past half its width, let go.
            host.performTouchInput { down(Offset(80f, 560f)) }
            val xs =
                List(11) {
                    host.performTouchInput { moveBy(Offset(20f, 0f), 16) }
                    mainClock.advanceTimeBy(16)
                    assertNotNull(lab.bar()).x
                }
            // Before B-102 it did not move; read on the moving block, the drag saw every other step.
            assertTrue(xs.drop(1).zipWithNext().all { (a, b) -> abs(b - a - 20) < 0.5 }, "it follows: $xs")
            mainClock.advanceTimeBy(80)
            assertEquals(0, lab.dismissed)
            host.performTouchInput { up() }
            val away = List(20) { mainClock.advanceTimeBy(16).let { lab.bar() } }
            assertEquals(1, lab.dismissed)
            val drawn = away.filterNotNull()
            assertTrue(drawn.zipWithNext().all { (a, b) -> b.x > a.x && b.al!! <= a.al!! }, "away and fading: $drawn")
            assertTrue(drawn.all { abs(it.y - (600.0 - 16 - 48)) < 0.5 }, "sideways, not down: ${drawn.map { it.y }}")
            assertTrue(drawn.size <= 16 && away.last() == null, "gone within field.split: ${drawn.size} frames")
        }

    @Test
    fun `the mouse drags it away too, and a quick throw dismisses it however short`() =
        runComposeUiTest {
            val lab = lab(actionLabel = "Undo")
            mainClock.advanceTimeBy(700)
            val host = onNodeWithTag("host")
            // The mouse, from its action, to the left past half its width: dismissed, and the action not clicked.
            host.performMouseInput {
                moveTo(Offset(340f, 560f))
                press()
            }
            repeat(11) {
                host.performMouseInput { moveBy(Offset(-20f, 0f)) }
                mainClock.advanceTimeBy(16)
            }
            assertTrue(assertNotNull(lab.bar()).x < 16.0 - 150, "it follows the mouse: ${lab.bar()}")
            mainClock.advanceTimeBy(80)
            host.performMouseInput { release() }
            mainClock.advanceTimeBy(400)
            assertEquals(1, lab.dismissed)
            assertNull(lab.bar())
            host.performMouseInput { moveTo(Offset(200f, 100f)) }
            // A finger thrown 30 dp in 32 ms: well under half its width, faster than 500 dp/s.
            lab.message = "Device forgotten"
            mainClock.advanceTimeBy(700)
            host.performTouchInput {
                down(Offset(80f, 560f))
                moveBy(Offset(24f, 0f), 16)
                moveBy(Offset(24f, 0f), 16)
                up()
            }
            mainClock.advanceTimeBy(400)
            assertEquals(2, lab.dismissed)
            assertNull(lab.bar())
        }

    @Test
    fun `Escape dismisses it, from its action and from anywhere on the page`() =
        runComposeUiTest {
            val lab = lab(actionLabel = "Undo")
            mainClock.advanceTimeBy(700)
            val host = onNodeWithTag("host")
            host.performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(32)
            host.performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(32)
            onNodeWithText("Undo").assertIsFocused()
            // Before B-102 Escape did nothing.
            host.performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(32)
            assertEquals(1, lab.dismissed)
            lab.message = "Device forgotten"
            mainClock.advanceTimeBy(700)
            onNodeWithTag("page").requestFocus()
            mainClock.advanceTimeBy(32)
            onNodeWithTag("page").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(32)
            assertEquals(2, lab.dismissed)
        }

    @Test
    fun `its timer dismisses it after 4 s, 10 s with an action, or the duration given, and never with none`() {
        fun at(
            actionLabel: String?,
            duration: Duration?,
            timed: Boolean,
            stillAt: Long,
            goneBy: Long?,
        ) = runComposeUiTest {
            val lab = lab(actionLabel = actionLabel, duration = duration, timed = timed)
            // From the moment it stands in its place: 200 ms of coming up after its first frames.
            mainClock.advanceTimeBy(stillAt)
            assertEquals(0, lab.dismissed, "still there at $stillAt ms ($actionLabel, $duration)")
            if (goneBy != null) {
                mainClock.advanceTimeBy(goneBy - stillAt)
                assertEquals(1, lab.dismissed, "dismissed by $goneBy ms ($actionLabel, $duration)")
            }
        }
        // Before B-102 nothing dismissed it.
        at(null, null, timed = true, stillAt = 4_100, goneBy = 4_400)
        at("Undo", null, timed = true, stillAt = 10_100, goneBy = 10_400)
        at("Undo", 2.seconds, timed = false, stillAt = 2_100, goneBy = 2_400)
        at("Undo", null, timed = false, stillAt = 30_000, goneBy = null)
    }

    @Test
    fun `its timer waits under the mouse and while the keyboard is on its action, then runs on`() =
        runComposeUiTest {
            val lab = lab(actionLabel = "Undo", duration = 4.seconds)
            val host = onNodeWithTag("host")
            mainClock.advanceTimeBy(1_000)
            host.performMouseInput { moveTo(Offset(120f, 560f)) }
            mainClock.advanceTimeBy(6_000)
            assertEquals(0, lab.dismissed, "under the mouse")
            host.performMouseInput { moveTo(Offset(120f, 200f)) }
            // About 3.2 s were left.
            mainClock.advanceTimeBy(3_000)
            assertEquals(0, lab.dismissed, "the time it had left")
            mainClock.advanceTimeBy(400)
            assertEquals(1, lab.dismissed, "then it goes")

            lab.message = "Device forgotten"
            mainClock.advanceTimeBy(1_000)
            host.performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(32)
            host.performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(32)
            onNodeWithText("Undo").assertIsFocused()
            mainClock.advanceTimeBy(10_000)
            assertEquals(1, lab.dismissed, "while its action has the keyboard's focus")
            onNodeWithTag("page").requestFocus()
            mainClock.advanceTimeBy(2_800)
            assertEquals(1, lab.dismissed, "the time it had left")
            mainClock.advanceTimeBy(600)
            assertEquals(2, lab.dismissed, "then it goes")
        }

    @Test
    fun `without onDismiss no swipe, no Escape and no timer take it away`() =
        runComposeUiTest {
            val lab = lab(actionLabel = "Undo", dismissible = false, timed = true)
            mainClock.advanceTimeBy(700)
            val host = onNodeWithTag("host")
            host.performTouchInput { down(Offset(80f, 560f)) }
            repeat(11) {
                host.performTouchInput { moveBy(Offset(20f, 0f), 16) }
                mainClock.advanceTimeBy(16)
            }
            assertEquals(16.0, assertNotNull(lab.bar()).x, 0.5, "it does not follow")
            host.performTouchInput { up() }
            onNodeWithTag("page").requestFocus()
            mainClock.advanceTimeBy(32)
            onNodeWithTag("page").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(30_000)
            assertNotNull(lab.bar())
            assertEquals("Device forgotten", lab.message)
        }
}
