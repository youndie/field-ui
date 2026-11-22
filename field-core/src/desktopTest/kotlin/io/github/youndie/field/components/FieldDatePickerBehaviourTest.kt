package io.github.youndie.field.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldDateNames
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-42: the date picker picks, turns months, moves by keys; the range picker builds a range; FieldDate's calendar. */
@OptIn(ExperimentalTestApi::class)
class FieldDatePickerBehaviourTest {
    @Test
    fun `FieldDate knows weekdays, month lengths and day arithmetic`() {
        assertEquals(4, FieldDate(1970, 1, 1).dayOfWeek, "a Thursday")
        assertEquals(7, FieldDate(2026, 11, 1).dayOfWeek, "the page's November starts on a Sunday")
        assertEquals(2, FieldDate(2026, 11, 24).dayOfWeek, "the page's 24th is a Tuesday")
        assertEquals(29, FieldDate.daysIn(2024, 2))
        assertEquals(28, FieldDate.daysIn(2100, 2))
        assertEquals(29, FieldDate.daysIn(2000, 2))
        assertEquals(30, FieldDate.daysIn(2026, 11))
        assertEquals(FieldDate(2027, 1, 3), FieldDate(2026, 12, 27).plusDays(7))
        assertEquals(FieldDate(2024, 2, 29), FieldDate(2024, 3, 1).plusDays(-1))
        assertEquals(true, FieldDate(2026, 11, 24) < FieldDate(2026, 12, 1))
    }

    @Test
    fun `it is 328 x 436, the six weeks laid from the first's weekday, a click picks, the bar acts`() =
        runComposeUiTest {
            var picked: FieldDate? = FieldDate(2026, 11, 24)
            var confirmed = 0
            var dismissed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldDatePicker(
                            picked,
                            { picked = it },
                            FieldDate(2026, 11, 19),
                            { confirmed++ },
                            { dismissed++ },
                            Modifier.testTag("picker"),
                            enabled = { it.day != 5 },
                        )
                    }
                }
            }
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInWindow
            assertEquals(328 * d, picker.width, 0.5f)
            assertEquals(436 * d, picker.height, 0.5f)
            onNodeWithText("Tue, Nov 24").assertExists()
            onNodeWithText("November 2026").assertExists()
            val first = onNodeWithText("1").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + (17 + 6 * 42) * d, first.left, 0.5f, "the 1st under Sunday")
            assertEquals(picker.top + 162 * d, first.top, 0.5f)
            assertEquals(42 * d, first.width, 0.5f, "a cell of 42 × 38, research D15")
            assertEquals(38 * d, first.height, 0.5f)
            val second = onNodeWithText("2").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + 17 * d, second.left, 0.5f, "the 2nd starts the next week")
            assertEquals(first.top + 38 * d, second.top, 0.5f)
            onNodeWithText("24").assertIsSelected()
            onNodeWithText("26").performClick()
            assertEquals(FieldDate(2026, 11, 26), picked)
            onNodeWithText("5").performClick()
            assertEquals(FieldDate(2026, 11, 26), picked, "an unavailable day is not picked")
            onNodeWithText("OK").performClick()
            onNodeWithText("Cancel").performClick()
            assertEquals(1, confirmed)
            assertEquals(1, dismissed)
        }

    @Test
    fun `the app's first day of the week starts the weekday row and the grid`() =
        runComposeUiTest {
            setContent {
                FieldTheme(strings = FieldStrings(dates = FieldDateNames(firstDayOfWeek = 7))) {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldDatePicker(
                            FieldDate(2026, 11, 24),
                            {},
                            FieldDate(2026, 11, 19),
                            {},
                            {},
                            Modifier.testTag("picker"),
                        )
                    }
                }
            }
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInWindow
            val sun = onNodeWithText("Sun").fetchSemanticsNode().boundsInWindow
            val sat = onNodeWithText("Sat").fetchSemanticsNode().boundsInWindow
            // The names are centred in their cells of 42.
            assertEquals(picker.left + (17 + 21) * d, sun.center.x, 0.5f, "Sunday first (B-74)")
            assertEquals(picker.left + (17 + 6 * 42 + 21) * d, sat.center.x, 0.5f, "Saturday last")
            // 1 November 2026 is a Sunday: the first cell; the 30th, a Monday, the fifth week's second.
            val first = onNodeWithText("1").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + 17 * d, first.left, 0.5f)
            assertEquals(picker.top + 162 * d, first.top, 0.5f)
            val last = onNodeWithText("30").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + (17 + 42) * d, last.left, 0.5f)
            assertEquals(picker.top + (162 + 4 * 38) * d, last.top, 0.5f)
        }

    @Test
    fun `the arrows turn the month, across the year`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldDatePicker(null, {}, FieldDate(2026, 11, 19), {}, {})
                    }
                }
            }
            onNodeWithText("–").assertExists()
            onNodeWithContentDescription("Next month").performClick()
            onNodeWithText("December 2026").assertExists()
            onNodeWithContentDescription("Next month").performClick()
            onNodeWithText("January 2027").assertExists()
            repeat(3) { onNodeWithContentDescription("Previous month").performClick() }
            onNodeWithText("October 2026").assertExists()
        }

    @Test
    fun `the keys move the focus by a day and a week, into the next month`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldDatePicker(null, {}, FieldDate(2026, 11, 19), {}, {})
                    }
                }
            }
            onNodeWithText("19").requestFocus()
            onNodeWithText("19").performKeyInput { pressKey(Key.DirectionRight) }
            waitForIdle()
            onNodeWithText("20").assertIsFocused()
            onNodeWithText("20").performKeyInput { pressKey(Key.DirectionDown) }
            waitForIdle()
            onNodeWithText("27").assertIsFocused()
            onNodeWithText("27").performKeyInput { pressKey(Key.DirectionUp) }
            waitForIdle()
            onNodeWithText("20").assertIsFocused()
            onNodeWithText("20").performKeyInput { pressKey(Key.DirectionLeft) }
            waitForIdle()
            onNodeWithText("19").assertIsFocused()
            onNodeWithText("19").performKeyInput { pressKey(Key.DirectionDown) }
            waitForIdle()
            onNodeWithText("26").performKeyInput { pressKey(Key.DirectionDown) }
            waitForIdle()
            onNodeWithText("December 2026").assertExists()
            onNodeWithText("3").assertIsFocused()
        }

    /** What the focused node reads: a day's number, a button's words or an icon's description. */
    private fun ComposeUiTest.focusedName(): String =
        onAllNodes(isFocused()).fetchSemanticsNodes().singleOrNull()?.config?.let { c ->
            c.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
                ?: c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                ?: c.getOrNull(SemanticsProperties.TestTag)
        } ?: "-"

    private fun ComposeUiTest.tab(back: Boolean = false): String {
        onRoot().performKeyInput { if (back) withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } else pressKey(Key.Tab) }
        mainClock.advanceTimeBy(100)
        return focusedName()
    }

    /** A focusable place before [FieldDatePicker], where Tab starts. */
    private fun ComposeUiTest.pickerAfterAPlace(
        selected: FieldDate?,
        month: FieldDate,
        enabled: (FieldDate) -> Boolean = { true },
    ) {
        mainClock.autoAdvance = false
        setContent {
            FieldTheme(breathe = false) {
                Column(Modifier.size(600.dp, 600.dp)) {
                    Box(Modifier.size(40.dp, 20.dp).testTag("before").focusable())
                    FieldDatePicker(
                        selected,
                        {},
                        FieldDate(2026, 11, 19),
                        {},
                        {},
                        Modifier.testTag("picker"),
                        enabled = enabled,
                        initialMonth = month,
                    )
                }
            }
        }
        mainClock.advanceTimeBy(300)
        onNodeWithTag("before").requestFocus()
        mainClock.advanceTimeBy(100)
    }

    /**
     * The designer's 33 (B-104): the grid is one Tab stop, the arrows inside it. Tab walked every day, 28 to 31 presses
     * to pass the grid and reach OK. The stop is the selected day in the month, else today, else the first available.
     */
    @Test
    fun `the grid is one Tab stop, so Tab reaches OK in five presses whatever the month`() {
        val cases =
            listOf(
                Triple(FieldDate(2026, 11, 24), FieldDate(2026, 11, 1), { _: FieldDate -> true }) to "24",
                Triple(null, FieldDate(2026, 11, 1), { _: FieldDate -> true }) to "19",
                Triple(FieldDate(2026, 11, 24), FieldDate(2026, 12, 1), { _: FieldDate -> true }) to "1",
                Triple(null, FieldDate(2027, 2, 1), { d: FieldDate -> d.day > 3 }) to "4",
                Triple(FieldDate(2026, 11, 5), FieldDate(2026, 11, 1), { d: FieldDate -> d.day != 5 }) to "19",
                Triple(null, FieldDate(2026, 8, 1), { d: FieldDate -> d.day != 1 }) to "2",
            )
        for ((case, stop) in cases) {
            runComposeUiTest {
                val (selected, month, enabled) = case
                pickerAfterAPlace(selected, month, enabled)
                val forth = List(5) { tab() }
                assertEquals(listOf("Previous month", "Next month", stop, "Cancel", "OK"), forth, "$case")
                val back = List(3) { tab(back = true) }
                assertEquals(listOf("Cancel", stop, "Next month"), back, "$case")
                // The reader still reaches every day of the month, each a button.
                for (day in 1..FieldDate.daysIn(month.year, month.month)) {
                    onNode(hasText("$day") and hasAnyAncestor(hasTestTag("picker"))).assertHasClickAction()
                }
            }
        }
    }

    /** The designer's 33 (B-104): the stop roves with the arrows, and the month the arrows of the header turn to has its own. */
    @Test
    fun `the grid's Tab stop is the day the keys left it on`() =
        runComposeUiTest {
            pickerAfterAPlace(FieldDate(2026, 11, 24), FieldDate(2026, 11, 1))
            repeat(3) { tab() }
            assertEquals("24", focusedName())
            repeat(2) {
                onNodeWithTag("picker").performKeyInput { pressKey(Key.DirectionRight) }
                mainClock.advanceTimeBy(100)
            }
            assertEquals("26", focusedName())
            assertEquals("Cancel", tab())
            assertEquals("26", tab(back = true), "Shift+Tab comes back to the day the keys left")
            onNodeWithTag("picker").performKeyInput { pressKey(Key.DirectionDown) }
            mainClock.advanceTimeBy(400)
            onNodeWithText("December 2026").assertExists()
            assertEquals("3", focusedName())
            assertEquals("Cancel", tab())
            assertEquals("3", tab(back = true), "and across a month")
            // The month turned by the header's arrow, as a keyboard user does: back to it, Enter.
            assertEquals("Next month", tab(back = true))
            onRoot().performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(400)
            onNodeWithText("January 2027").assertExists()
            assertEquals("1", tab(), "a month with none of them: its first day")
            assertEquals("Cancel", tab())
        }

    @Test
    fun `the range picker starts, ends, orders and restarts a range`() =
        runComposeUiTest {
            var start by mutableStateOf<FieldDate?>(null)
            var end by mutableStateOf<FieldDate?>(null)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldDateRangePicker(start, end, { a, b ->
                            start = a
                            end = b
                        }, FieldDate(2026, 11, 19), {}, {})
                    }
                }
            }
            onNodeWithText("24").performClick()
            assertEquals(FieldDate(2026, 11, 24) to null, start to end)
            onNodeWithText("Tue, Nov 24").assertExists()
            onNodeWithText("17").performClick()
            assertEquals(FieldDate(2026, 11, 17) to FieldDate(2026, 11, 24), start to end, "the earlier its start")
            onNodeWithText("Nov 17 – 24").assertExists()
            onNodeWithText("17").assertIsSelected()
            onNodeWithText("24").assertIsSelected()
            onNodeWithText("3").performClick()
            assertEquals(FieldDate(2026, 11, 3) to null, start to end, "a third click starts another")
        }
}
