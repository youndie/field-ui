package io.github.youndie.field.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** B-16: a toggle button toggles by pointer and keyboard, says its state, and on is a light source. */
@OptIn(ExperimentalTestApi::class)
class FieldToggleButtonBehaviourTest {
    @Test
    fun `both toggle by a click and the space bar, say so, and light when on`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var sound by mutableStateOf(false)
            var bell by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(400.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldToggleButton(sound, { sound = it }, "Sound", Modifier.testTag("l"))
                            FieldIconToggleButton(
                                bell,
                                { bell = it },
                                FieldIcons.Notifications,
                                "Bell",
                                Modifier.testTag("i"),
                            )
                        }
                    }
                }
            }
            val host = assertNotNull(state)

            fun shapes() = host.registered.filter { it.h == 44.0 }.sortedBy { it.x }
            assertEquals(listOf(0.0, 0.0), shapes().map { it.s })
            assertEquals(0.0, shapes()[1].al, "an icon toggle off has no shape at rest")
            onNodeWithTag("l").performClick()
            onNodeWithTag("i").requestFocus()
            onNodeWithTag("i").performKeyInput { pressKey(Key.Spacebar) }
            waitForIdle()
            assertEquals(true, sound)
            assertEquals(true, bell)
            onNodeWithTag(
                "l",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            onNodeWithTag(
                "i",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            assertEquals(listOf(1.0, 1.0), shapes().map { it.s }, "on, both are light sources")
            assertEquals(1.0, shapes()[1].al)
            onNodeWithTag("l").assertHeightIsEqualTo(48.dp)
            onNodeWithTag("i").assertHeightIsEqualTo(48.dp)
        }
}
