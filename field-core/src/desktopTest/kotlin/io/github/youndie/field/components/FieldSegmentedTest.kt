package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-17: the segmented control and the group of buttons against the Actions page, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldSegmentedTest {
    /** Moves the keyboard's focus [steps] times from the start, as Tab would. */
    @Composable
    private fun FocusSteps(steps: Int) {
        val focus = LocalFocusManager.current
        LaunchedEffect(Unit) {
            withFrameMillis { }
            repeat(steps) { focus.moveFocus(FocusDirection.Next) }
        }
    }

    private fun press(label: String): ComposeUiTest.() -> Unit =
        {
            onNodeWithText(label).performTouchInput { down(center) }
            mainClock.advanceTimeBy(200)
        }

    @Test
    fun `the segmented control matches the page in every drawn state`() {
        val results =
            listOf("Rest", "Focus", "Pressed", "Disabled").flatMap { st ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing(
                        "FieldSegmented_${st}_$mode",
                        if (st ==
                            "Pressed"
                        ) {
                            press("НЕДЕЛЯ")
                        } else {
                            ({})
                        },
                    ) {
                        FieldTheme(mode) {
                            if (st == "Focus") FocusSteps(2)
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldSegmented(
                                    listOf("День", "Неделя", "Месяц"),
                                    0,
                                    {},
                                    Modifier.offset(8.dp, 8.dp).width(320.dp),
                                    enabled =
                                        st != "Disabled",
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("segmented $it") }
        held(results)
    }

    @Test
    fun `the group of buttons matches the page in every drawn state`() {
        val results =
            listOf("Rest", "Focus", "Pressed", "Disabled").flatMap { st ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing(
                        "FieldButtonGroup_${st}_$mode",
                        if (st ==
                            "Pressed"
                        ) {
                            press("Позже")
                        } else {
                            ({})
                        },
                    ) {
                        FieldTheme(mode) {
                            if (st == "Focus") FocusSteps(2)
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldButtonGroup(
                                    listOf("Назад", "Позже", "Далее"),
                                    {},
                                    Modifier.offset(8.dp, 6.dp),
                                    enabled =
                                        st != "Disabled",
                                    itemWidth = 96.dp,
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("group $it") }
        held(results)
    }

    private fun held(results: List<DesignParity.Result>) {
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        3
                    },
                "$r against its measured $known px",
            )
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; every other cell is 0 px. The segmented control's pressed cell: three
         * anti-aliased pixels at the bar's end. The group: one glyph of «Позже» anti-aliased differently; disabled,
         * the engine's disabled block (research §1.4 X6) and the disabled label.
         */
        val KNOWN: Map<String, Int> =
            mapOf(
                "FieldButtonGroup_Disabled_Dark" to 1629,
                "FieldButtonGroup_Disabled_Light" to 848,
                "FieldButtonGroup_Focus_Dark" to 39,
                "FieldButtonGroup_Focus_Light" to 47,
                "FieldButtonGroup_Pressed_Dark" to 39,
                "FieldButtonGroup_Pressed_Light" to 46,
                "FieldButtonGroup_Rest_Dark" to 39,
                "FieldButtonGroup_Rest_Light" to 47,
                "FieldSegmented_Pressed_Dark" to 3,
                "FieldSegmented_Pressed_Light" to 3,
            )
    }
}
