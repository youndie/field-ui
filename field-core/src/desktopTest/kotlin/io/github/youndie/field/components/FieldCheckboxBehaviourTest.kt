package io.github.youndie.field.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** B-37: a checkbox toggles and a radio selects by pointer and keyboard; selected lights; a press squashes the form. */
@OptIn(ExperimentalTestApi::class)
class FieldCheckboxBehaviourTest {
    @Test
    fun `a checkbox toggles by a click and the space bar, and says its state`() =
        runComposeUiTest {
            var checked by mutableStateOf(false)
            setContent { FieldTheme { FieldCheckbox(checked, { checked = it }, Modifier.testTag("c")) } }
            val c = onNodeWithTag("c")
            c.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            c.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            c.performClick()
            assertEquals(true, checked)
            c.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            c.requestFocus()
            c.performKeyInput { pressKey(Key.Spacebar) }
            assertEquals(false, checked)
            c.assertWidthIsEqualTo(48.dp)
            c.assertHeightIsEqualTo(48.dp)
        }

    @Test
    fun `a radio selects, and a disabled one or one without onClick does not act`() =
        runComposeUiTest {
            var picked by mutableStateOf(0)
            setContent {
                FieldTheme {
                    Row {
                        FieldRadio(picked == 1, { picked = 1 }, Modifier.testTag("a"))
                        FieldRadio(false, { picked = 2 }, Modifier.testTag("b"), enabled = false)
                        FieldRadio(true, null, Modifier.testTag("c"))
                    }
                }
            }
            onNodeWithTag("a").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            onNodeWithTag("a").performClick()
            assertEquals(1, picked)
            onNodeWithTag("a").assertIsSelected()
            onNodeWithTag("b").assertIsNotEnabled()
            onNodeWithTag("b").performClick()
            assertEquals(1, picked)
            onNodeWithTag("c").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            onNodeWithTag("c").assertIsSelected()
        }

    @Test
    fun `selected lights, empty is the ground in the line, disabled is the disabled block, a press squashes`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var enabled by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldCheckbox(true, {}, Modifier.testTag("on"), enabled = enabled)
                            FieldCheckbox(false, {}, Modifier.testTag("off"))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val forms = host.registered.filter { it.w == 20.0 }.sortedBy { it.x }
            assertEquals(listOf("o", "o"), forms.map { it.k })
            assertEquals(listOf(1.0, 0.0), forms.map { it.s })
            onNodeWithTag("on").performTouchInput { down(center) }
            mainClock.advanceTimeBy(150)
            assertEquals(
                1.0,
                host.registered
                    .filter { it.w == 20.0 }
                    .minBy { it.x }
                    .p,
            )
            onNodeWithTag("on").performTouchInput { up() }
            enabled = false
            mainClock.advanceTimeBy(150)
            val off = host.registered.filter { it.w == 20.0 }.minBy { it.x }
            assertEquals("x", off.k)
            assertEquals(0.0, off.s, "a disabled block emits no light")
        }
}
