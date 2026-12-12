package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

/**
 * B-40: the slider and the range in every state the Selection page draws, reached for real, in both themes; since
 * 2026-11-22 (B-97) the stepped slider with its ticks too.
 */
@OptIn(ExperimentalTestApi::class)
class FieldSliderTest {
    @Test
    fun `every state matches the Selection page in both themes`() {
        val results =
            listOf("Rest", "Hover", "Focus", "Grabbed", "Disabled", "Range", "RangeGrabbed", "Steps").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSlider_${state}_$mode", {
                        when (state) {
                            "Grabbed" -> onNodeWithTag("slider").performTouchInput { down(Offset(180f, 24f)) }
                            "RangeGrabbed" -> onNodeWithTag("slider").performTouchInput { down(Offset(210f, 24f)) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val m = Modifier.offset(24.dp, 4.dp).width(300.dp).testTag("slider")
                                if (state.startsWith("Range")) {
                                    var v by remember { mutableStateOf(0.3f..0.7f) }
                                    FieldRangeSlider(v, { v = it }, m)
                                } else {
                                    var v by remember { mutableFloatStateOf(0.6f) }
                                    // Steps (B-97): four stops between the ends, a tick at each, 60 dp apart.
                                    val steps = if (state == "Steps") 4 else 0
                                    FieldSlider(v, { v = it }, m, enabled = state != "Disabled", steps = steps)
                                }
                            }
                        }
                    }
                }
            }
        // Focused from the keyboard, then grabbed by a finger: the ring goes, and it draws as the page's grabbed knob.
        val regrabbed =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                DesignParity.compareActing("FieldSlider_Grabbed_$mode", {
                    onRoot().performKeyInput { pressKey(Key.Tab) }
                    onNodeWithTag("slider").performTouchInput { down(Offset(180f, 24f)) }
                    mainClock.advanceTimeBy(200)
                    waitForIdle()
                }) {
                    FieldTheme(mode) {
                        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                            var v by remember { mutableFloatStateOf(0.6f) }
                            FieldSlider(v, { v = it }, Modifier.offset(24.dp, 4.dp).width(300.dp).testTag("slider"))
                        }
                    }
                }
            }
        for (r in regrabbed) assertTrue(HostAllowance.near(r.stem, r.pixels, KNOWN.getValue(r.stem), 3), "regrabbed $r")
        results.forEach { println("slider $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; disabled is 0 px. The knob and the halo are traced on the page as
         * polylines on a 0.25 dp lattice and drawn here as true arcs, so their rims anti-alias apart (research §1.13):
         * 6 px a knob at rest (the focus ring included), 12 px for two, 32–43 px grabbed with the knob of 18 and the
         * halo of 40; hovered (106 px), the page's mouse cursor besides.
         */
        val KNOWN =
            mapOf(
                "FieldSlider_Rest_Dark" to 6,
                "FieldSlider_Rest_Light" to 6,
                "FieldSlider_Hover_Dark" to 106,
                "FieldSlider_Hover_Light" to 106,
                "FieldSlider_Focus_Dark" to 6,
                "FieldSlider_Focus_Light" to 6,
                "FieldSlider_Grabbed_Dark" to 32,
                "FieldSlider_Grabbed_Light" to 37,
                "FieldSlider_Range_Dark" to 12,
                "FieldSlider_Range_Light" to 12,
                "FieldSlider_RangeGrabbed_Dark" to 38,
                "FieldSlider_RangeGrabbed_Light" to 43,
                // 2026-11-22 (B-97): the stepped slider, its ticks pixel for pixel; the knob's rim as at rest.
                "FieldSlider_Steps_Dark" to 6,
                "FieldSlider_Steps_Light" to 6,
            )
    }
}
