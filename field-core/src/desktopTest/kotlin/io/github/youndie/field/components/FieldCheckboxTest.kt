package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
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

/** B-37: the checkbox and the radio in every state the Selection page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldCheckboxTest {
    private val states = listOf("Empty", "Selected", "Hover", "Focus", "Pressed", "Disabled")

    @Test
    fun `every state matches the Selection page in both themes`() {
        val cells = listOf("Check", "Radio").flatMap { k -> states.map { k to it } } + ("Check" to "Indeterminate")
        val results =
            cells.flatMap { (kind, state) ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSelection_$kind${state}_$mode", {
                        when (state) {
                            "Pressed" -> onNodeWithTag("control").performTouchInput { down(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val on = state !in listOf("Empty", "Hover")
                                val enabled = state != "Disabled"
                                val m = Modifier.offset(4.dp, 4.dp).testTag("control")
                                when {
                                    kind == "Radio" -> {
                                        FieldRadio(on, {}, m, enabled)
                                    }

                                    state == "Indeterminate" -> {
                                        FieldTriStateCheckbox(
                                            ToggleableState.Indeterminate,
                                            {},
                                            m,
                                        )
                                    }

                                    else -> {
                                        FieldCheckbox(on, {}, m, enabled)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("selection $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20 (the empty and pressed checkbox are 0 px):
         *
         * - the check and the dash (2–7 px): their strokes' anti-aliasing;
         * - hovered (85–124 px): the page's mouse cursor besides;
         * - disabled (74–140 px): the engine's disabled block, research §1.4 X6;
         * - every radio (17–109 px): its circle of 20 and its dot of 9 are traced on the page as polylines on a
         *   0.25 dp lattice and drawn here as true arcs — the anti-aliased rim apart, as B-10 measured a circle
         *   (research §1.13).
         */
        val KNOWN =
            mapOf(
                "FieldSelection_CheckSelected_Dark" to 2,
                "FieldSelection_CheckSelected_Light" to 3,
                "FieldSelection_CheckHover_Dark" to 85,
                "FieldSelection_CheckHover_Light" to 85,
                "FieldSelection_CheckFocus_Dark" to 2,
                "FieldSelection_CheckFocus_Light" to 2,
                "FieldSelection_CheckDisabled_Dark" to 140,
                "FieldSelection_CheckDisabled_Light" to 74,
                "FieldSelection_CheckIndeterminate_Dark" to 6,
                "FieldSelection_CheckIndeterminate_Light" to 7,
                "FieldSelection_RadioEmpty_Dark" to 17,
                "FieldSelection_RadioEmpty_Light" to 46,
                "FieldSelection_RadioSelected_Dark" to 103,
                "FieldSelection_RadioSelected_Light" to 108,
                "FieldSelection_RadioHover_Dark" to 99,
                "FieldSelection_RadioHover_Light" to 124,
                "FieldSelection_RadioFocus_Dark" to 104,
                "FieldSelection_RadioFocus_Light" to 109,
                "FieldSelection_RadioPressed_Dark" to 58,
                "FieldSelection_RadioPressed_Light" to 70,
                "FieldSelection_RadioDisabled_Dark" to 104,
                "FieldSelection_RadioDisabled_Light" to 92,
            )
    }
}
