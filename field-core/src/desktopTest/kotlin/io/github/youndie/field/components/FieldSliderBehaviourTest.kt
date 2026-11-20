package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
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

/** B-40: a press moves and grabs the knob, a drag wakes the medium, the keyboard and a reader move it too. */
@OptIn(ExperimentalTestApi::class)
class FieldSliderBehaviourTest {
    private fun knob(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.e != null }

    private class Grab(
        val held: FieldPrim,
        val halo: Double,
        val let: FieldPrim,
        val value: Float,
        val wakes: Int,
        val taps: Int,
        val releases: Int,
    )

    private fun grab(reduced: Boolean): Grab {
        var out: Grab? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.2f)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldSlider(v, { v = it }, Modifier.offset(45.dp, 40.dp).width(300.dp).testTag("s"))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val s = onNodeWithTag("s")
            val seen = HashSet<Pair<Double, Double>>()
            var taps = 0
            s.performTouchInput { down(Offset(60f, 24f)) }
            mainClock.advanceTimeBy(16)
            taps = host.medium.live.count { it.amp == 1.0 && it.sign == 1.0 }
            repeat(45) {
                s.performTouchInput { moveBy(Offset(4f, 0f)) }
                mainClock.advanceTimeBy(16)
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .forEach { seen += it.x to it.t0 }
            }
            mainClock.advanceTimeBy(150)
            val held = knob(host)
            val halo = host.registered.single { it.k == "h" }.w
            s.performTouchInput { up() }
            mainClock.advanceTimeBy(16)
            val releases = host.medium.live.count { it.amp == 1.0 && it.sign == -1.0 }
            mainClock.advanceTimeBy(200)
            out = Grab(held, halo, knob(host), v, seen.size, taps, releases)
        }
        return assertNotNull(out)
    }

    @Test
    fun `a press grabs the knob where it lands, it grows and reaches further, and a drag wakes the medium`() {
        val g = grab(reduced = false)
        assertEquals(0.8f, g.value, 0.005f, "from 60 to 240 of 300")
        assertEquals(18.0, g.held.w, 1e-6)
        assertEquals(40.0, g.halo, 1e-6)
        assertEquals(1.5, g.held.lr!!, 1e-6)
        assertEquals(1.0, g.held.e)
        assertEquals(14.0, g.let.w, 1e-6, "let go, it shrinks back")
        assertEquals(1.0, g.let.lr!!, 1e-6)
        assertEquals(1.0, g.let.e, "a knob at rest is a light source too")
        assertEquals(1, g.taps)
        assertTrue(g.wakes in 10..13, "a wake every 14 dp of 180: ${g.wakes}")
        assertEquals(1, g.releases)
    }

    @Test
    fun `under reduced motion the grab is at once and nothing is sent`() {
        val g = grab(reduced = true)
        assertEquals(18.0, g.held.w, 1e-6)
        assertEquals(0, g.taps + g.wakes + g.releases)
    }

    @Test
    fun `the keyboard and a screen reader move the knob, snapped to the steps`() =
        runComposeUiTest {
            var v by mutableFloatStateOf(0.5f)
            var stepped by mutableFloatStateOf(0f)
            setContent {
                FieldTheme {
                    Column {
                        FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s"))
                        FieldSlider(
                            stepped,
                            { stepped = it },
                            Modifier.width(300.dp).testTag("t"),
                            valueRange = 0f..10f,
                            steps = 9,
                        )
                    }
                }
            }
            val knob = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            knob[0].assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(
                        0.5f,
                        0f..1f,
                        0,
                    ),
                ),
            )
            knob[0].requestFocus()
            knob[0].performKeyInput { pressKey(Key.DirectionRight) }
            assertEquals(0.51f, v, 1e-4f)
            knob[0].performKeyInput { pressKey(Key.PageDown) }
            assertEquals(0.41f, v, 1e-4f)
            knob[0].performKeyInput { pressKey(Key.MoveEnd) }
            assertEquals(1f, v)
            knob[0].performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
            assertEquals(0.25f, v, 1e-4f)
            knob[1].requestFocus()
            knob[1].performKeyInput { pressKey(Key.DirectionRight) }
            assertEquals(1f, stepped, 1e-4f, "one of ten steps")
            knob[1].performSemanticsAction(SemanticsActions.SetProgress) { it(3.4f) }
            assertEquals(3f, stepped, 1e-4f, "snapped")
        }

    @Test
    fun `a range grabs the nearer knob and its knobs do not pass`() =
        runComposeUiTest {
            var v by mutableStateOf(0.3f..0.7f)
            setContent { FieldTheme { FieldRangeSlider(v, { v = it }, Modifier.width(300.dp).testTag("r")) } }
            onNodeWithTag("r").performTouchInput {
                down(Offset(200f, 24f))
                moveBy(Offset(-180f, 0f))
                up()
            }
            assertEquals(0.3f, v.start, 1e-4f)
            assertEquals(0.3f, v.endInclusive, 1e-4f, "the right knob stops at the left one")
            onNodeWithTag("r").performTouchInput { click(Offset(15f, 24f)) }
            assertEquals(0.05f, v.start, 1e-4f, "the nearer one, the left")
            onNodeWithTag("r").performTouchInput {
                down(Offset(15f, 24f))
                moveBy(Offset(250f, 0f))
                up()
            }
            assertEquals(0.3f, v.start, 1e-4f, "the left knob stops at the right one")
            assertEquals(0.3f, v.endInclusive, 1e-4f)
        }

    @Test
    fun `a disabled slider is not moved and lights nothing`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.5f)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s"), enabled = false)
                    }
                }
            }
            onNodeWithTag("s").performTouchInput { click(Offset(30f, 24f)) }
            waitForIdle()
            assertEquals(0.5f, v)
            assertEquals(0.0, knob(assertNotNull(state)).e)
            assertEquals(0, assertNotNull(state).registered.count { it.k == "h" }, "no halo")
        }
}
