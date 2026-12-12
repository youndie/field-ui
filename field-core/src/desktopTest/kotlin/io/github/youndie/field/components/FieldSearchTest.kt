package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-45: the search bar in the states the TextInputs page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldSearchTest {
    @Test
    fun `every state matches the TextInputs page in both themes`() {
        val results =
            listOf("Empty", "Hover", "Focus", "Query", "Disabled", "Open").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSearch_${state}_$mode", {
                        when (state) {
                            "Hover" -> onRoot().performMouseInput { moveTo(center) }
                            "Focus", "Open" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val query = if (state == "Query" || state == "Open") "Клав" else ""
                                SearchBar(
                                    query,
                                    {},
                                    Modifier.offset(8.dp, 4.dp).width(300.dp),
                                    "Поиск устройств",
                                    state != "Disabled",
                                    remember { MutableInteractionSource() },
                                )
                                if (state == "Open") {
                                    ComboList(
                                        listOf("Клавиатура", "Клавиатура Bluetooth"),
                                        -1,
                                        {},
                                        Modifier.offset(8.dp, 58.dp),
                                        width = 300.dp,
                                        highlighted = 0,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("search $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
        // The highlighted suggestion's tint, 6 %, is 14 levels: under the parity's 16, so held by the fine count —
        // 186–485 px with it (the caret, the icon, the divider under it), some 13 000 more without.
        results.filter { it.stem.startsWith("FieldSearch_Open") }.forEach {
            assertTrue(it.fine < 1000 + HostAllowance.pixels(it.stem), "$it")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; disabled is 0 px:
         * - empty and with a query (6–7 px): the `search` icon's stroke anti-aliased a few levels apart;
         * - hovered (93–94 px): the page's mouse cursor;
         * - focused (85–89 px) and open (88–96 px): the caret — Compose's is the line's 24 dp tall at the glyph's
         *   end, the page's 22 dp, 2 dp past it, as the text field's — and, open, the divider under the highlighted
         *   suggestion 3 levels apart; the highlight itself is the page's.
         */
        val KNOWN =
            mapOf(
                "FieldSearch_Empty_Dark" to 6,
                "FieldSearch_Empty_Light" to 7,
                "FieldSearch_Query_Dark" to 6,
                "FieldSearch_Query_Light" to 7,
                "FieldSearch_Hover_Dark" to 93,
                "FieldSearch_Hover_Light" to 94,
                "FieldSearch_Focus_Dark" to 85,
                "FieldSearch_Focus_Light" to 89,
                "FieldSearch_Open_Dark" to 88,
                "FieldSearch_Open_Light" to 96,
            )
    }
}
