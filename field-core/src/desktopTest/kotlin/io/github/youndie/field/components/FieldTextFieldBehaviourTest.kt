package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-44: the line takes its colour over 160 ms; an error jolts the medium and a success swells it; the field types. */
@OptIn(ExperimentalTestApi::class)
class FieldTextFieldBehaviourTest {
    private fun line(host: FieldHostState): FieldPrim = host.registered.single { it.k == "l" && it.h == 2.0 }

    @Test
    fun `an error turns the line and jolts the medium, a success swells it, from the line's middle`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var status by mutableStateOf(FieldTextFieldStatus.Neutral)
            var colours: io.github.youndie.field.theme.FieldColors? = null
            setContent {
                FieldTheme {
                    colours = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldTextField("Д", {}, Modifier.width(300.dp), label = "Name", status = status)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val c = assertNotNull(colours)
            assertEquals(c.line.rgb(), line(host).col)
            status = FieldTextFieldStatus.Error
            mainClock.advanceTimeBy(32)
            val jolts = host.medium.live.filter { it.lam == 20.0 }
            assertEquals(2, jolts.size, "medium.jolt: two short waves")
            assertEquals(150.0, jolts[0].x, 0.5)
            assertEquals(51.0, jolts[0].y, 0.5)
            mainClock.advanceTimeBy(48)
            val mid = assertNotNull(line(host).col)
            assertTrue(mid != c.line.rgb() && mid != c.error.rgb(), "turning at 80 ms: $mid")
            mainClock.advanceTimeBy(200)
            assertEquals(c.error.rgb(), line(host).col)
            status = FieldTextFieldStatus.Success
            mainClock.advanceTimeBy(32)
            assertEquals(1, host.medium.live.count { it.amp == 0.9 && it.lam == 80.0 }, "medium.swell")
            mainClock.advanceTimeBy(300)
            assertEquals(c.success.rgb(), line(host).col)
        }

    @Test
    fun `a field that starts with an error sends nothing, and under reduced motion nothing is sent`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var status by mutableStateOf(FieldTextFieldStatus.Error)
            var reduced by mutableStateOf(false)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldTextField("Д", {}, Modifier.width(300.dp), status = status)
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)
            assertEquals(0, host.medium.live.size)
            reduced = true
            mainClock.advanceTimeBy(32)
            status = FieldTextFieldStatus.Success
            mainClock.advanceTimeBy(32)
            assertEquals(0, host.medium.live.size)
        }

    @Test
    fun `a press on the label focuses it, it types, focused the line is the accent, and the error is said`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var v by mutableStateOf("")
            var colours: io.github.youndie.field.theme.FieldColors? = null
            setContent {
                FieldTheme {
                    colours = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldTextField(
                            v,
                            { v = it },
                            Modifier.width(300.dp).testTag("f"),
                            label = "Name",
                            helper = "Too short",
                            status = if (v.length == 1) FieldTextFieldStatus.Error else FieldTextFieldStatus.Neutral,
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("f").performTouchInput { click(Offset(20f, 6f)) }
            mainClock.advanceTimeBy(300)
            onNodeWithTag("f").assertIsFocused()
            assertEquals(assertNotNull(colours).accent.rgb(), line(assertNotNull(state)).col)
            onNodeWithTag("f").performTextInput("D")
            mainClock.advanceTimeBy(32)
            assertEquals("D", v)
            onNodeWithTag("f").assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Too short"))
        }

    @Test
    fun `a disabled field is not enabled and its line is the disabled colour`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var colours: io.github.youndie.field.theme.FieldColors? = null
            setContent {
                FieldTheme {
                    colours = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldTextField("Home", {}, Modifier.width(300.dp).testTag("f"), enabled = false)
                    }
                }
            }
            onNodeWithTag("f").assertIsNotEnabled()
            assertEquals(assertNotNull(colours).disabled.rgb(), line(assertNotNull(state)).col)
            assertEquals(
                2,
                assertNotNull(state).registered.count { it.k == "l" && it.w == 1.5 && it.h == 6.0 },
                "two ticks",
            )
        }
}
