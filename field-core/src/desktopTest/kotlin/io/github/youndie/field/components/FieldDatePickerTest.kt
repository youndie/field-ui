package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldDateNames
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-42: the date picker — a day, and a range — against the Selection page, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldDatePickerTest {
    /** The page's words, verbatim. */
    private val russian =
        FieldStrings(
            selectDate = "Выберите дату",
            cancel = "Отмена",
            ok = "ОК",
            dates =
                FieldDateNames(
                    months =
                        listOf(
                            "Январь",
                            "Февраль",
                            "Март",
                            "Апрель",
                            "Май",
                            "Июнь",
                            "Июль",
                            "Август",
                            "Сентябрь",
                            "Октябрь",
                            "Ноябрь",
                            "Декабрь",
                        ),
                    weekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
                    headline = { d -> "Вт, ${d.day} нояб." },
                    rangeHeadline = { a, b -> "${a.day} – ${b.day} нояб." },
                ),
        )

    @Test
    fun `a day and a range match the Selection page in both themes`() {
        val unavailable = setOf(5, 6)
        val results =
            listOf("Single", "Range").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldDatePicker_${state}_$mode", {
                        if (state == "Single") {
                            // The grid is one Tab stop, the selected 24th (the designer's 33): the keys take the ring
                            // from it to the 11th, as the page's keyboard user does — up two weeks, right a day.
                            onNodeWithText("24").requestFocus()
                            for (k in listOf(Key.DirectionUp, Key.DirectionUp, Key.DirectionRight)) {
                                onNodeWithTag("picker").performKeyInput { pressKey(k) }
                                mainClock.advanceTimeBy(100)
                            }
                            onNodeWithText("26").performMouseInput { moveTo(center) }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode, strings = russian) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                val enabled = { d: FieldDate -> d.day !in unavailable }
                                if (state == "Single") {
                                    FieldDatePicker(
                                        FieldDate(2026, 11, 24),
                                        {},
                                        FieldDate(2026, 11, 19),
                                        {},
                                        {},
                                        Modifier.offset(8.dp, 8.dp).testTag("picker"),
                                        enabled = enabled,
                                    )
                                } else {
                                    FieldDateRangePicker(
                                        FieldDate(2026, 11, 17),
                                        FieldDate(2026, 11, 24),
                                        { _, _ -> },
                                        FieldDate(2026, 11, 19),
                                        {},
                                        {},
                                        Modifier.offset(8.dp, 8.dp),
                                        enabled = enabled,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("date $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: a day (95–97 px), the page's mouse cursor over the 26th — the hover's tint,
         * the selected block, today's frame and the keyboard's ring on the 11th are the page's; a range (6 px), the
         * glyphs' anti-aliasing.
         */
        val KNOWN =
            mapOf(
                "FieldDatePicker_Single_Dark" to 97,
                "FieldDatePicker_Single_Light" to 95,
                "FieldDatePicker_Range_Dark" to 6,
                "FieldDatePicker_Range_Light" to 6,
            )
    }
}
