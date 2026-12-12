package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-43: the time picker at rest, its hours mid-scroll, its minutes focused, against the Selection page. */
@OptIn(ExperimentalTestApi::class)
class FieldTimePickerTest {
    /** The page's words, verbatim. */
    private val russian = FieldStrings(selectTime = "Выберите время", cancel = "Отмена", ok = "ОК")

    @Test
    fun `every state matches the Selection page in both themes`() {
        val results =
            listOf("Rest", "Scrolling", "Focus").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldTimePicker_${state}_$mode", {
                        // Tab reaches the hours, then the minutes.
                        if (state == "Focus") repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode, strings = russian) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                TimePickerImpl(
                                    10,
                                    30,
                                    { _, _ -> },
                                    {},
                                    {},
                                    Modifier.offset(8.dp, 8.dp),
                                    hourOffset = if (state == "Scrolling") 14f else 0f,
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("time $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /** Pixels apart, measured 2026-11-20: the glyphs' anti-aliasing, 2 px at rest and focused, 7 mid-scroll. */
        val KNOWN =
            mapOf(
                "FieldTimePicker_Rest_Dark" to 2,
                "FieldTimePicker_Rest_Light" to 2,
                "FieldTimePicker_Scrolling_Dark" to 7,
                "FieldTimePicker_Scrolling_Light" to 7,
                "FieldTimePicker_Focus_Dark" to 2,
                "FieldTimePicker_Focus_Light" to 2,
            )
    }
}
