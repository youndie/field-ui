package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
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
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-43: the drums turn by drag, wheel and keys, wrap, and settle; the block is 328 × 288. */
@OptIn(ExperimentalTestApi::class)
class FieldTimePickerBehaviourTest {
    @Test
    fun `a drag turns a drum a value every 60 dp and it settles in a block of 328 x 288`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(10)
            var minute by mutableIntStateOf(30)
            var confirmed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, { confirmed++ }, {}, Modifier.testTag("picker"))
                    }
                }
            }
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInWindow
            assertEquals(328 * d, picker.width, 0.5f)
            assertEquals(288 * d, picker.height, 0.5f)
            val drum = onNodeWithContentDescription("Hours").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + 70 * d, drum.left, 0.5f)
            assertEquals(80 * d, drum.width, 0.5f)
            assertEquals(160 * d, drum.height, 0.5f)
            // Up by 70 dp: past half a step once, the next value, 10 dp short of resting.
            onNodeWithContentDescription("Hours").performTouchInput {
                down(center)
                moveBy(Offset(0f, -20f * d))
                moveBy(Offset(0f, -50f * d))
                up()
            }
            waitForIdle()
            assertEquals(11, hour)
            // Down by 130 dp less the touch slop's 18: two values back, in one move.
            onNodeWithContentDescription("Hours").performTouchInput {
                down(center)
                moveBy(Offset(0f, 20f * d))
                moveBy(Offset(0f, 110f * d))
                up()
            }
            waitForIdle()
            assertEquals(9, hour)
            mainClock.advanceTimeBy(400)
            onNodeWithText("09").assertExists()
            onNodeWithContentDescription(
                "Minutes",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "30"))
            onNodeWithText("OK").performClick()
            assertEquals(1, confirmed)
        }

    @Test
    fun `the wheel and the keys turn a drum by one, and the values wrap`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(23)
            var minute by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, {}, {})
                    }
                }
            }
            onNodeWithContentDescription("Hours").performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            assertEquals(0, hour, "23 wraps to 0")
            onNodeWithContentDescription("Hours").performMouseInput {
                moveTo(center)
                scroll(-1f)
            }
            assertEquals(23, hour)
            onNodeWithContentDescription("Minutes").requestFocus()
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionUp) }
            assertEquals(59, minute, "Up turns to the value above, 0 wrapping to 59")
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionDown) }
            assertEquals(1, minute)
            assertEquals(23, hour, "the minutes do not move the hours")
        }
}
