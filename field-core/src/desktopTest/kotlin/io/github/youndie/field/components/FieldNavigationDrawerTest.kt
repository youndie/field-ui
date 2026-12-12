package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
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

/** B-36: the navigation drawer in the states the Navigation page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationDrawerTest {
    private val items =
        listOf(
            FieldNavItem("Главная", FieldIcons.Home),
            FieldNavItem("Поиск", FieldIcons.Search),
            FieldNavItem("Уведомления", FieldIcons.Notifications),
            FieldNavItem("Настройки", FieldIcons.Tune),
        )

    @Test
    fun `every state matches the Navigation page in both themes`() {
        val results =
            listOf("Rest", "Hover", "Pressed", "Focus", "Second", "Narrow").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldDrawer_${state}_$mode", {
                        when (state) {
                            "Hover" -> onNodeWithText("Поиск").performMouseInput { moveTo(center) }
                            "Pressed" -> onNodeWithText("Поиск").performTouchInput { down(center) }
                            "Focus" -> repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                if (state == "Narrow") {
                                    // The page's modal: a screen of 320 × 264 under its scrim, the drawer 260 on it.
                                    Box(Modifier.offset(8.dp, 8.dp).size(320.dp, 264.dp)) {
                                        FieldModalNavigationDrawer(true, {}, items, 0, {}, title = "Разделы")
                                    }
                                } else {
                                    FieldNavigationDrawer(
                                        items,
                                        0,
                                        {},
                                        Modifier.offset(8.dp, 8.dp),
                                        title = "Разделы",
                                        enabled = { !(state == "Second" && it == 3) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("drawer $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: every state 11–57 px, the icons' anti-aliasing (B-13 holds `home`,
         * `search`, `notifications`, `tune` alone) and the bar's ends; hovered (115–146 px), the page's cursor besides.
         * The focused state draws the page's ring: it is no more apart than the drawer at rest. The modal drawer
         * (`Narrow`), measured 2026-11-22 (B-99): 491 and 503 px, of which all but 43 and 57 are one line — the
         * designer's answer 47 (2026-11-22) runs its block `sheet.overhang` (4 dp) past the screen's start, where the
         * R4-Navigation page, not redrawn, draws its edge on the phone's left edge. The prototype wins (research D4,
         * X9).
         */
        val KNOWN =
            mapOf(
                "FieldDrawer_Rest_Dark" to 27,
                "FieldDrawer_Rest_Light" to 37,
                "FieldDrawer_Hover_Dark" to 146,
                "FieldDrawer_Hover_Light" to 115,
                "FieldDrawer_Pressed_Dark" to 42,
                "FieldDrawer_Pressed_Light" to 40,
                "FieldDrawer_Focus_Dark" to 27,
                "FieldDrawer_Focus_Light" to 37,
                "FieldDrawer_Second_Dark" to 11,
                "FieldDrawer_Second_Light" to 27,
                "FieldDrawer_Narrow_Dark" to 491,
                "FieldDrawer_Narrow_Light" to 503,
            )
    }
}
