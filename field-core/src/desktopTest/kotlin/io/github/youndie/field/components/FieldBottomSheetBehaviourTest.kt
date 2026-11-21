package io.github.youndie.field.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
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
        assertEquals(140.0, end.h, 0.5, "22 + two rows of 48 + 22")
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
}
