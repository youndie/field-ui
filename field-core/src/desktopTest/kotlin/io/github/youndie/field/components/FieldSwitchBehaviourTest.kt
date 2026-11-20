package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-39: the block travels 160 ms and lights as it goes; the switch toggles by pointer and keyboard. */
@OptIn(ExperimentalTestApi::class)
class FieldSwitchBehaviourTest {
    private fun knob(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" }

    private fun travel(reduced: Boolean): List<FieldPrim> {
        val out = ArrayList<FieldPrim>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var on by mutableStateOf(false)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(200.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        FieldSwitch(on, { on = it })
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            out += knob(host)
            on = true
            for (t in listOf(16L, 64L, 200L)) {
                mainClock.advanceTimeBy(t)
                out += knob(host)
            }
        }
        return out
    }

    @Test
    fun `the block travels over 160 ms and lights as it goes, at once under reduced motion`() {
        val (off, _, mid, end) = travel(reduced = false)
        assertEquals(off.x + 22, end.x, 0.01)
        assertTrue(mid.x in off.x + 2..end.x - 2, "mid-way at 80 ms: ${mid.x}")
        assertEquals(0.0, off.e)
        assertEquals(1.0, end.e!!, 1e-6)
        assertTrue(mid.e!! in 0.05..0.95, "its light rises with it: ${mid.e}")
        val r = travel(reduced = true)
        assertEquals(off.x + 22, r[2].x, 0.01, "under reduced motion it is there when the moving one is mid-way")
    }

    @Test
    fun `a click and the space bar toggle it, and it says so`() =
        runComposeUiTest {
            var on by mutableStateOf(false)
            setContent { FieldTheme { FieldSwitch(on, { on = it }, Modifier.testTag("s")) } }
            val s = onNodeWithTag("s")
            s.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            s.performClick()
            assertEquals(true, on)
            s.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            s.requestFocus()
            s.performKeyInput { pressKey(Key.Spacebar) }
            assertEquals(false, on)
            s.assertHeightIsEqualTo(48.dp)
        }

    @Test
    fun `a press squashes the block, and a disabled switch neither acts nor lights`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var enabled by mutableStateOf(true)
            var on by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(200.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        FieldSwitch(on, { on = it }, Modifier.testTag("s"), enabled = enabled)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            onNodeWithTag("s").performTouchInput { down(center) }
            mainClock.advanceTimeBy(150)
            assertEquals(1.0, knob(host).p)
            onNodeWithTag("s").performTouchInput { cancel() }
            enabled = false
            mainClock.advanceTimeBy(150)
            onNodeWithTag("s").assertIsNotEnabled()
            assertEquals(0.0, knob(host).e)
            assertEquals("x", host.registered.single { it.w == 44.0 }.k)
        }
}
