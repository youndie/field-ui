package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-38: the chip in every state and every kind the Selection page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldChipTest {
    @Test
    fun `every state and kind matches the Selection page in both themes`() {
        val states =
            listOf(
                "Rest",
                "Selected",
                "Hover",
                "Focus",
                "Pressed",
                "Disabled",
                "Assist",
                "Filter",
                "Input",
                "Suggestion",
            )
        val results =
            states.flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldChip_${state}_$mode", {
                        when (state) {
                            "Pressed" -> onNodeWithTag("c").performTouchInput { down(center) }
                            "Hover" -> onNodeWithTag("c").performMouseInput { moveTo(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                // The chip's 48 dp target does not fit the crop; a box of 34 holds it at the page's place.
                                Box(Modifier.offset(0.dp, 8.dp).height(34.dp)) { Chip(state) }
                            }
                        }
                    }
                }
            }
        results.forEach { println("chip $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    @androidx.compose.runtime.Composable
    private fun Chip(state: String) {
        val wide = state in listOf("Assist", "Filter", "Input", "Suggestion")
        val m = Modifier.offset(8.dp, 0.dp).width((if (wide) 140 else 104).dp).testTag("c")
        when (state) {
            "Assist" -> {
                FieldAssistChip("Напомнить", FieldIcons.Notifications, {}, m)
            }

            "Filter" -> {
                FieldFilterChip(true, {}, "Рядом", m)
            }

            "Input" -> {
                FieldInputChip("Клавиатура", {}, m)
            }

            "Suggestion" -> {
                FieldSuggestionChip("Часы", {}, m)
            }

            else -> {
                FieldChip(
                    state == "Selected",
                    {},
                    "Баннеры",
                    m,
                    enabled =
                        state != "Disabled",
                )
            }
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; every other cell is 0 px: selected, the assist's bell and the filter's check
         * (2 px), their anti-aliasing; hovered (86–92 px), the page's cursor; disabled (270–532 px), the engine's
         * disabled block, research §1.4 X6.
         */
        val KNOWN =
            mapOf(
                "FieldChip_Selected_Dark" to 2,
                "FieldChip_Selected_Light" to 2,
                "FieldChip_Hover_Dark" to 86,
                "FieldChip_Hover_Light" to 92,
                "FieldChip_Disabled_Dark" to 532,
                "FieldChip_Disabled_Light" to 270,
                "FieldChip_Assist_Dark" to 2,
                "FieldChip_Assist_Light" to 2,
                "FieldChip_Filter_Dark" to 2,
                "FieldChip_Filter_Light" to 2,
            )
    }
}
