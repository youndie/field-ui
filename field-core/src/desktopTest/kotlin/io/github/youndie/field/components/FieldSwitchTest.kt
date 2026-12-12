package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-39: the switch in every state the Selection page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldSwitchTest {
    @Test
    fun `every state matches the Selection page in both themes`() {
        val results =
            listOf("Off", "On", "Hover", "Focus", "Pressed", "Disabled").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSwitch_${state}_$mode", {
                        when (state) {
                            "Pressed" -> onNodeWithTag("switch").performTouchInput { down(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldSwitch(
                                    state in listOf("On", "Focus", "Pressed"),
                                    {},
                                    Modifier.offset(4.dp, 4.dp).testTag("switch"),
                                    enabled = state != "Disabled",
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("switch $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; off and pressed are 0 px: on (1 px), one anti-aliased corner pixel of the
         * block on the track; hovered (84–85 px), the page's mouse cursor; disabled (63–124 px), the engine's disabled
         * block, research §1.4 X6.
         */
        val KNOWN =
            mapOf(
                "FieldSwitch_On_Dark" to 1,
                "FieldSwitch_On_Light" to 1,
                "FieldSwitch_Hover_Dark" to 84,
                "FieldSwitch_Hover_Light" to 85,
                "FieldSwitch_Focus_Dark" to 1,
                "FieldSwitch_Focus_Light" to 1,
                "FieldSwitch_Disabled_Dark" to 124,
                "FieldSwitch_Disabled_Light" to 63,
            )
    }
}
