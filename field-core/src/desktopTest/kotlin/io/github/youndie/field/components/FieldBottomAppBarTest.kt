package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** B-34: the bottom app bar and the floating toolbar in the states the Navigation page draws, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldBottomAppBarTest {
    @Composable
    private fun Actions() {
        FieldIconButton(FieldIcons.Search, "Поиск", {})
        FieldIconButton(FieldIcons.Edit, "Изменить", {})
        FieldIconButton(FieldIcons.Delete, "Удалить", {})
    }

    private fun act(state: String): androidx.compose.ui.test.ComposeUiTest.() -> Unit =
        {
            when (state) {
                "Pressed" -> onNodeWithContentDescription("Изменить").performTouchInput { down(center) }
                "Focus" -> repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                "Hover" -> onNodeWithContentDescription("Изменить").performMouseInput { moveTo(center) }
            }
            mainClock.advanceTimeBy(300)
            waitForIdle()
        }

    @Test
    fun `the bar and the toolbar match the Navigation page in both themes`() {
        val results =
            listOf("Rest", "Pressed", "Focus", "Hover").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).flatMap { mode ->
                    listOf(
                        DesignParity.compareActing("FieldBottomBar_${state}_$mode", act(state)) {
                            FieldTheme(mode) {
                                Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                    FieldBottomAppBar(
                                        { Actions() },
                                        Modifier.offset(8.dp, 4.dp).width(390.dp),
                                        fabIcon = FieldIcons.Add,
                                        fabContentDescription = "Создать",
                                    )
                                }
                            }
                        },
                        DesignParity.compareActing("FieldToolbar_${state}_$mode", act(state)) {
                            FieldTheme(mode) {
                                Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                    FieldToolbar(Modifier.offset(8.dp, 8.dp)) {
                                        Actions()
                                        FieldIconButton(FieldIcons.MoreVert, "Ещё", {})
                                    }
                                }
                            }
                        },
                    )
                }
            } +
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldToolbar_Vertical_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldToolbar(Modifier.offset(8.dp, 8.dp), vertical = true) {
                                    Actions()
                                    FieldIconButton(FieldIcons.MoreVert, "Ещё", {})
                                }
                            }
                        }
                    }
                }
        results.forEach { println("bar $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20 and again 2026-12-13 under Compose 1.13 and Skiko 0.156, whose icon strokes
         * come nearer Chrome's (6 to 16 px fewer in every state, none more):
         * - the bar (49–64 px): the icons' strokes and the top line's ends anti-aliased apart; hovered (149–165 px),
         *   the page's cursor besides — the tint itself, 8 %, is the page's;
         * - the toolbar (59–134 px): the capsule's contour, a polyline of radius 28 on the page, anti-aliased apart
         *   along its top, bottom and ends; hovered (184–224 px), the page's cursor besides.
         * Pressed, the block's fill is 8 levels lighter than the page's, under the parity's 16: the button's pressed
         * block as the Actions page draws it (B-15), where the bar's page draws it darker.
         */
        val KNOWN =
            mapOf(
                "FieldBottomBar_Rest_Dark" to 49,
                "FieldBottomBar_Rest_Light" to 64,
                "FieldBottomBar_Pressed_Dark" to 49,
                "FieldBottomBar_Pressed_Light" to 62,
                "FieldBottomBar_Focus_Dark" to 51,
                "FieldBottomBar_Focus_Light" to 63,
                "FieldBottomBar_Hover_Dark" to 165,
                "FieldBottomBar_Hover_Light" to 149,
                "FieldToolbar_Rest_Dark" to 65,
                "FieldToolbar_Rest_Light" to 134,
                "FieldToolbar_Pressed_Dark" to 65,
                "FieldToolbar_Pressed_Light" to 134,
                "FieldToolbar_Focus_Dark" to 65,
                "FieldToolbar_Focus_Light" to 134,
                "FieldToolbar_Hover_Dark" to 184,
                "FieldToolbar_Hover_Light" to 224,
                "FieldToolbar_Vertical_Dark" to 59,
                "FieldToolbar_Vertical_Light" to 108,
            )
    }
}
