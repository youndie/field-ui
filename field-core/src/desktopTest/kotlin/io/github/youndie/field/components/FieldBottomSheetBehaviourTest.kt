package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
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
import kotlin.test.assertTrue

/** B-28: the sheet grows from its source or the edge, is as tall as its content, and is let go by scrim, Escape and drag. */
@OptIn(ExperimentalTestApi::class)
class FieldBottomSheetBehaviourTest {
    /** The sheet's block: the shape 390 wide once grown, the widest block. */
    private fun sheet(host: FieldHostState): FieldPrim = host.registered.filter { it.k == "n" }.maxBy { it.w * it.h }

    private fun grow(source: Rect?): List<FieldPrim> {
        val out = ArrayList<FieldPrim>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldBottomSheet(open, { open = false }, Modifier.fillMaxSize(), source = source) {
                            FieldSheetItem("Connect", {})
                            FieldSheetItem("Rename", {})
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            open = true
            // At 48, 160 and 460 ms. Early is 48: since B-85 the host sees the sheet's place in the frame it is laid
            // out, no longer one or two frames late, and at 100 ms it is already 150 dp wide of 390.
            for (t in listOf(48L, 112L, 300L)) {
                mainClock.advanceTimeBy(t)
                out += sheet(host)
            }
        }
        return out
    }

    @Test
    fun `without a source it comes up from the edge, as tall as its content`() {
        val (early, mid, end) = grow(null)
        assertEquals(600.0 - 140, end.y, 0.5)
        assertEquals(390.0, end.w, 0.5)
        assertEquals(
            144.0,
            end.h,
            0.5,
            "22 + two rows of 48 + 22, and 4 past the screen's bottom (B-99, `sheet.overhang`)",
        )
        assertTrue(mid.y in end.y + 5..600.0 - 5, "mid-way at 160 ms: ${mid.y}")
        assertTrue(early.y > mid.y)
    }

    @Test
    fun `from a source it grows out of it`() {
        val (early, mid, end) = grow(Rect(300f, 100f, 356f, 156f))
        assertTrue(early.w < 120 && early.x > 240, "near the source at first: $early")
        assertTrue(mid.w in 100.0..380.0, "growing: ${mid.w}")
        assertEquals(0.0, end.x, 0.5)
        assertEquals(390.0, end.w, 0.5)
    }

    private fun dismissed(act: androidx.compose.ui.test.ComposeUiTest.() -> Unit): Int {
        var dismissed = 0
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldBottomSheet(true, { dismissed++ }, Modifier.size(390.dp, 600.dp).testTag("s")) {
                        FieldSheetItem("Connect", {}, Modifier.testTag("connect"))
                    }
                }
            }
            act()
            waitForIdle()
        }
        return dismissed
    }

    @Test
    fun `a tap on the scrim, Escape and a drag past a third let it go, a short drag does not`() {
        assertEquals(1, dismissed { onNodeWithTag("s").performTouchInput { click(Offset(195f, 100f)) } })
        assertEquals(
            1,
            dismissed {
                onNodeWithTag("connect").requestFocus()
                onNodeWithTag("connect").performKeyInput { pressKey(Key.Escape) }
            },
        )
        assertEquals(1, dismissed { onNodeWithText("Connect").performTouchInput { swipeDown(centerY, centerY + 60f) } })
        assertEquals(0, dismissed { onNodeWithText("Connect").performTouchInput { swipeDown(centerY, centerY + 20f) } })
    }

    @Test
    fun `an item acts, and its press is a block 4 dp in from the sheet's sides`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var acted = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldBottomSheet(true, {}, Modifier.fillMaxSize()) { FieldSheetItem("Connect", { acted++ }) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            onNodeWithText("Connect").performTouchInput { down(center) }
            mainClock.advanceTimeBy(150)
            val row = assertNotNull(state).registered.single { it.h == 48.0 }
            assertEquals(4.0, row.x, 0.5)
            assertEquals(382.0, row.w, 0.5)
            assertEquals(1.0, row.p)
            onNodeWithText("Connect").performTouchInput { up() }
            mainClock.advanceTimeBy(150)
            assertEquals(1, acted)
        }

    /** A page with an opener and a control behind the sheet, as the sample composes it (B-89). */
    private class Page {
        var open by mutableStateOf(false)
        var dismissed = 0
        var acted = 0
        val opener = FocusRequester()
    }

    private fun ComposeUiTest.page(
        rows: Int = 3,
        returnFocus: Boolean = true,
    ): Page {
        val p = Page()
        setContent {
            FieldTheme {
                FieldHost(Modifier.size(390.dp, 600.dp).testTag("host")) {
                    Column {
                        FieldButton("Open", { p.open = true }, Modifier.focusRequester(p.opener))
                        FieldButton("Behind", {})
                    }
                    FieldBottomSheet(
                        p.open,
                        {
                            p.dismissed++
                            p.open = false
                        },
                        Modifier.fillMaxSize(),
                        returnFocus = if (returnFocus) p.opener else null,
                    ) {
                        repeat(rows) { i -> FieldSheetItem("Row ${i + 1}", { p.acted++ }) }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(32)
        return p
    }

    private fun ComposeUiTest.focusedText(): List<String> =
        onAllNodes(isFocused()).fetchSemanticsNodes().map { n ->
            n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: "?"
        }

    @Test
    fun `the focus moves in as it opens, stays in, and goes back to the opener as it closes`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            runOnUiThread { p.opener.requestFocus() }
            mainClock.advanceTimeBy(32)
            assertEquals(listOf("Open"), focusedText())
            p.open = true
            mainClock.advanceTimeBy(400)
            assertTrue("Open" !in focusedText(), "the focus left the opener: ${focusedText()}")
            // Every Tab lands on a row of the sheet, never on the page behind the scrim.
            repeat(5) {
                onNodeWithTag("host").performKeyInput { pressKey(Key.Tab) }
                mainClock.advanceTimeBy(32)
                val f = focusedText()
                assertTrue(f.size == 1 && f[0].startsWith("Row"), "Tab ${it + 1} on $f")
            }
            onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(48)
            assertEquals(1, p.dismissed)
            assertEquals(listOf("Open"), focusedText(), "the opener has the focus back as the sheet goes")
            mainClock.advanceTimeBy(400)
            assertEquals(listOf("Open"), focusedText())
        }

    @Test
    fun `leaving, its rows take no tap and no key`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page(returnFocus = false)
            p.open = true
            mainClock.advanceTimeBy(400)
            onNodeWithTag("host").performTouchInput { click(Offset(195f, 100f)) }
            mainClock.advanceTimeBy(48)
            assertEquals(1, p.dismissed)
            onNodeWithText("Row 2").performTouchInput { click() }
            mainClock.advanceTimeBy(400)
            assertEquals(0, p.acted, "a row tapped while the sheet goes")
            // By the keyboard: a row focused, Escape, then Enter on the row still focused on the way down.
            p.open = true
            mainClock.advanceTimeBy(400)
            onNodeWithTag("host").performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(48)
            assertEquals(2, p.dismissed)
            onNodeWithTag("host").performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(400)
            assertEquals(0, p.acted, "a key on a row while the sheet goes")
        }

    private fun ComposeUiTest.top(text: String = "Row 1"): Float =
        onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun `grabbed while it springs back, it follows the finger`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            p.open = true
            mainClock.advanceTimeBy(400)
            val rest = top()
            onNodeWithText("Row 1").performTouchInput {
                down(center)
                // Slowly, or it would be a flick.
                repeat(5) { moveBy(Offset(0f, 10f), 40) }
                up()
            }
            mainClock.advanceTimeBy(48)
            assertTrue(top() > rest + 5, "springing back: ${top()} against $rest")
            // Put down again on the way up and held 40 below: the sheet stays with the finger.
            onNodeWithText("Row 1").performTouchInput {
                down(center)
                repeat(4) { moveBy(Offset(0f, 10f), 16) }
            }
            mainClock.advanceTimeBy(300)
            val held = top()
            onNodeWithText("Row 1").performTouchInput { up() }
            mainClock.advanceTimeBy(400)
            assertEquals(0, p.dismissed)
            assertTrue(held > rest + 15, "held by the finger at $held, the sheet's place $rest")
        }

    @Test
    fun `reopened while a dragged-away sheet leaves, it moves without a jump`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            p.open = true
            mainClock.advanceTimeBy(400)
            val rest = top()
            onNodeWithText("Row 1").performTouchInput {
                down(center)
                repeat(20) { moveBy(Offset(0f, 10f), 16) }
                up()
            }
            mainClock.advanceTimeBy(16)
            assertEquals(1, p.dismissed)
            mainClock.advanceTimeBy(48)
            // From the last frame of the exit on.
            val ys = arrayListOf(top())
            p.open = true
            repeat(30) {
                mainClock.advanceTimeBy(16)
                ys += top()
            }
            val step = ys.zipWithNext { a, b -> kotlin.math.abs(b - a) }.max()
            assertTrue(step <= 20f, "the largest step $step in $ys")
            assertEquals(rest, ys.last(), 0.5f)
        }

    @Test
    fun `a flick down lets it go, a slow short drag does not`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            p.open = true
            mainClock.advanceTimeBy(400)
            // 40 dp in 48 ms: short of a third of 188 once the slop is taken, but fast.
            onNodeWithText("Row 1").performTouchInput {
                down(center)
                repeat(3) { moveBy(Offset(0f, 14f), 16) }
                up()
            }
            mainClock.advanceTimeBy(16)
            assertEquals(1, p.dismissed, "a flick")
            mainClock.advanceTimeBy(400)
            p.open = true
            mainClock.advanceTimeBy(400)
            // The same 40 dp over 400 ms springs back.
            onNodeWithText("Row 1").performTouchInput {
                down(center)
                repeat(20) { moveBy(Offset(0f, 2f), 20) }
                up()
            }
            mainClock.advanceTimeBy(400)
            assertEquals(1, p.dismissed, "a slow drag")
        }

    /**
     * Row 1's top every 16 ms from the moment a drag of [steps] moves of [by] px each [ms] apart is let go, until the
     * sheet has left the composition.
     */
    private fun ComposeUiTest.exit(
        steps: Int,
        by: Float,
        ms: Long,
    ): List<Float> {
        onNodeWithText("Row 1").performTouchInput {
            down(center)
            repeat(steps) { moveBy(Offset(0f, by), ms) }
            up()
        }
        val ys = ArrayList<Float>()
        repeat(24) {
            onAllNodes(hasText("Row 1")).fetchSemanticsNodes().firstOrNull()?.let { ys += it.boundsInRoot.top }
            mainClock.advanceTimeBy(16)
        }
        return ys
    }

    @Test
    fun `let go past the threshold, it leaves at once at the finger's speed, within field split`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            p.open = true
            mainClock.advanceTimeBy(400)
            // A flick: 72 px in 96 ms, the finger at 0.75 px a millisecond, 12 a frame, when it lets go.
            val ys = exit(6, 12f, 16)
            assertEquals(1, p.dismissed)
            val steps = ys.zipWithNext { a, b -> b - a }
            // The designer's 30: from the frame after the release on it moves at the finger's speed (the release
            // itself is a frame's latency), never turns back up (no overshoot), and is under the edge within
            // `field.split`.
            assertTrue(steps[1] >= 10f && steps[2] >= 10f, "it leaves at once with the finger's speed: $ys")
            assertTrue(steps.all { it >= 0f }, "it never turns back: $ys")
            val under = ys.indexOfFirst { it >= 600f }
            assertTrue(under in 1..(1 + 240 / 16), "under the edge at frame $under of $ys")
            // A fast flick, 3.75 px a millisecond: sooner than `field.split`, and still never back up. The sheet follows
            // every one of its 60 px moves since Compose 1.13 (1.12 dropped two of the six), so the row may already be
            // under the edge when the finger lets go.
            mainClock.advanceTimeBy(400)
            p.open = true
            mainClock.advanceTimeBy(400)
            val fast = exit(6, 60f, 16)
            assertEquals(2, p.dismissed)
            assertTrue(fast.zipWithNext { a, b -> b - a }.all { it >= 0f }, "it never turns back: $fast")
            assertTrue(fast.indexOfFirst { it >= 600f } in 0..(1 + 240 / 16), "under the edge in $fast")
            // Dragged slowly past a third and let go at rest, it still leaves within `field.split`, from rest.
            mainClock.advanceTimeBy(400)
            p.open = true
            mainClock.advanceTimeBy(400)
            val slow = exit(20, 8f, 40)
            assertEquals(3, p.dismissed, "slow: $slow")
            assertTrue(slow.zipWithNext { a, b -> b - a }.all { it >= 0f }, "it never turns back: $slow")
            val slowUnder = slow.indexOfFirst { it >= 600f }
            assertTrue(slowUnder in 1..(1 + 240 / 16), "under the edge at frame $slowUnder of $slow")
        }

    @Test
    fun `rows that do not fit scroll inside it, and the last one is reached`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page(rows = 16)
            p.open = true
            mainClock.advanceTimeBy(400)
            onNodeWithText("Row 16").assertIsNotDisplayed()
            repeat(2) {
                onNodeWithText("Row 8").performTouchInput { swipeUp(centerY, centerY - 300f, 300) }
                mainClock.advanceTimeBy(800)
            }
            onNodeWithText("Row 16").assertIsDisplayed()
            val last = onNodeWithText("Row 16").fetchSemanticsNode().boundsInRoot
            assertTrue(last.bottom <= 600f - 22f + 0.5f, "the last row above the sheet's bottom 22: $last")
            onNodeWithText("Row 16").performTouchInput { click() }
            mainClock.advanceTimeBy(300)
            assertEquals(1, p.acted)
            assertEquals(0, p.dismissed)
        }

    @Test
    fun `a full sheet leaves a strip of scrim of 56 above it, and a tap there lets it go`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page(rows = 16)
            p.open = true
            mainClock.advanceTimeBy(400)
            // The designer's 41, `sheet.scrimStrip`: the rows start 22 under the sheet's top, which stands at 56.
            assertEquals(56f + 22f, top(), 0.5f)
            onNodeWithTag("host").performTouchInput { click(Offset(195f, 28f)) }
            mainClock.advanceTimeBy(48)
            assertEquals(1, p.dismissed, "a tap on the strip")
        }

    @Test
    fun `a finger drags it down through scrolling rows at their top, a wheel does not`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page(rows = 16)
            p.open = true
            mainClock.advanceTimeBy(400)
            val rest = top()
            onNodeWithText("Row 3").performMouseInput {
                moveTo(center)
                scroll(-5f)
            }
            mainClock.advanceTimeBy(300)
            assertEquals(rest, top(), "a wheel past the top")
            onNodeWithText("Row 3").performTouchInput {
                down(center)
                repeat(6) { moveBy(Offset(0f, 10f), 40) }
            }
            mainClock.advanceTimeBy(100)
            assertTrue(top() > rest + 20, "held by the finger at ${top()}, its place $rest")
            // On past a third of the sheet, slowly: let go there, it is dismissed.
            onNodeWithText("Row 3").performTouchInput {
                repeat(40) { moveBy(Offset(0f, 15f), 40) }
            }
            mainClock.advanceTimeBy(16)
            assertTrue(top() > rest + 600f / 3, "dragged to ${top()}")
            onNodeWithText("Row 3").performTouchInput { up() }
            mainClock.advanceTimeBy(16)
            assertEquals(1, p.dismissed)
        }
}
