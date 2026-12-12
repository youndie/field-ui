package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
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
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-41: the menu and the combo field in the states the Selection page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldMenuTest {
    private val networks = listOf("Домашняя", "Рабочая", "Гостевая")

    @Test
    fun `the menu matches the Selection page in both themes`() {
        val results =
            listOf("Hover", "Pressed", "Focus").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldMenu_${state}_$mode", {
                        when (state) {
                            "Hover" -> onNodeWithText("Переименовать").performMouseInput { moveTo(center) }
                            "Pressed" -> onNodeWithText("Переименовать").performTouchInput { down(center) }
                            "Focus" -> repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                MenuPanel(Modifier.offset(8.dp, 8.dp)) {
                                    FieldMenuItem("Подключить", {})
                                    FieldMenuItem("Переименовать", {})
                                    FieldMenuItem("Забыть", {}, enabled = state == "Hover")
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("menu $it") }
        assertKnown(results)
    }

    @Test
    fun `the combo field matches the Selection page in both themes`() {
        val results =
            listOf("Rest", "Hover", "Focus", "Open", "Disabled").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldCombo_${state}_$mode", {
                        when (state) {
                            "Hover" -> onNodeWithText("Домашняя").performMouseInput { moveTo(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                ComboField(
                                    networks[0],
                                    "Тип сети",
                                    state == "Open",
                                    state != "Disabled",
                                    {},
                                    Modifier.offset(8.dp, 8.dp).width(300.dp),
                                )
                                if (state == "Open") {
                                    ComboList(networks, 0, {}, Modifier.offset(8.dp, 66.dp), width = 300.dp)
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("combo $it") }
        assertKnown(results)
    }

    private fun assertKnown(results: List<DesignParity.Result>) {
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; every other state matches the page to the pixel:
         * - the menu hovered (78–131 px): the page's mouse cursor; the tint itself is the page's;
         * - the combo field hovered (81 px): the page's mouse cursor;
         * - open (8–16 px): the round caps of the accent line's ticks and the list panel's top corners, anti-aliased
         *   at most 15 levels apart from Chrome's, and the arrow's and the check's strokes.
         */
        val KNOWN =
            mapOf(
                "FieldMenu_Hover_Dark" to 131,
                "FieldMenu_Hover_Light" to 78,
                "FieldCombo_Hover_Dark" to 81,
                "FieldCombo_Hover_Light" to 81,
                "FieldCombo_Open_Dark" to 8,
                "FieldCombo_Open_Light" to 16,
            )
    }
}
