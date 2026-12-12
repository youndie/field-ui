package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-18: the split button in the states the Actions page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldSplitButtonTest {
    @Test
    fun `every state matches the Actions page in both themes`() {
        val results =
            listOf("Rest", "Hover", "Focus", "Pressed", "Disabled", "ArrowPressed", "Open").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSplit_${state}_$mode", {
                        when (state) {
                            "Hover" -> {
                                onNodeWithContentDescription("More actions").performMouseInput { moveTo(center) }
                            }

                            "Focus" -> {
                                onRoot().performKeyInput { pressKey(Key.Tab) }
                            }

                            "Pressed" -> {
                                onNodeWithText("Сохранить").performTouchInput { down(center) }
                            }

                            "ArrowPressed" -> {
                                onNodeWithContentDescription(
                                    "More actions",
                                ).performTouchInput { down(center) }
                            }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                // The button's 48 dp target stands 2 dp over its 44 dp shape.
                                SplitButton(
                                    "Сохранить",
                                    {},
                                    state == "Open",
                                    state != "Disabled",
                                    {},
                                    Modifier.offset(8.dp, 6.dp),
                                )
                                if (state == "Open") {
                                    ComboList(
                                        listOf("Сохранить как…", "Сохранить копию"),
                                        -1,
                                        {},
                                        Modifier.offset(8.dp, 58.dp),
                                        width = 200.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("split $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; every other state matches the page to the pixel:
         * - the arrow hovered (94–100 px): the page's mouse cursor, and the shapes' corners and the arrow's stroke
         *   anti-aliased a few levels apart; the shapes are the page's;
         * - disabled (484–952 px): the engine's disabled block (research X6), as the button's and the toggle's;
         * - open (6–10 px): the list panel's corners anti-aliased within 15 levels.
         */
        val KNOWN =
            mapOf(
                "FieldSplit_Hover_Dark" to 94,
                "FieldSplit_Hover_Light" to 100,
                "FieldSplit_Disabled_Dark" to 952,
                "FieldSplit_Disabled_Light" to 484,
                "FieldSplit_Open_Dark" to 6,
                "FieldSplit_Open_Light" to 10,
            )
    }
}
