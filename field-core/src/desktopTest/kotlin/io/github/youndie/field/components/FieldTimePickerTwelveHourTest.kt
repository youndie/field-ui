package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.KitGoldens
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B-109: the time picker's 12-hour format — an hours drum of 12, 1 … 11 and a drum of the half of the day. */
@OptIn(ExperimentalTestApi::class)
class FieldTimePickerTwelveHourTest {
    @Test
    fun `the hours read 12, 1 to 11 and the value stays the 24-hour hour`() {
        assertEquals(listOf(12) + (1..11).toList(), (0..11).map(::timePickerHour12))
        assertEquals(0, timePickerHour24(0, pm = false), "12 AM is midnight")
        assertEquals(12, timePickerHour24(0, pm = true), "12 PM is noon")
        assertEquals(23, timePickerHour24(11, pm = true), "11 PM")
        assertEquals(11, timePickerHour24(11, pm = false), "11 AM")
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 0), (1..12).map { timePickerHour12Index(it) })
        assertNull(timePickerHour12Index(0), "the 12-hour clock has no 0")
        assertNull(timePickerHour12Index(13))
        for ((hour, shown, period) in listOf(
            Triple(0, "12", "AM"),
            Triple(12, "12", "PM"),
            Triple(23, "11", "PM"),
            Triple(9, "9", "AM"),
        )) {
            runComposeUiTest {
                setContent { FieldTheme { FieldTimePicker(hour, 30, { _, _ -> }, {}, {}, twelveHour = true) } }
                assertEquals(shown, state("Hours"), "$hour's hours")
                assertEquals(period, state("AM or PM"), "$hour's half of the day")
                assertEquals("30", state("Minutes"))
            }
        }
    }

    private fun ComposeUiTest.state(drum: String): String? =
        onNodeWithContentDescription(drum).fetchSemanticsNode().config.getOrElseNullable(
            SemanticsProperties.StateDescription,
        ) { null }

    @Test
    fun `three drums stand at the two-drum picker's pitch, 16 dp in from either side`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(21, 30, { _, _ -> }, {}, {}, Modifier.testTag("picker"), twelveHour = true)
                    }
                }
            }
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInWindow
            assertEquals(328 * d, picker.width, 0.5f)
            assertEquals(288 * d, picker.height, 0.5f)
            for ((drum, x) in listOf("Hours" to 16, "Minutes" to 124, "AM or PM" to 232)) {
                val b = onNodeWithContentDescription(drum).fetchSemanticsNode().boundsInWindow
                assertEquals(picker.left + x * d, b.left, 0.5f, "$drum's left")
                assertEquals(80 * d, b.width, 0.5f, "$drum's width")
            }
            val colon = onNodeWithText(":", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + 110 * d, colon.center.x, 0.5f, "the colon centred between hours and minutes")
        }

    @Test
    fun `the hours wrap within the half of the day and keep the minute`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(23)
            var minute by mutableIntStateOf(41)
            setContent {
                FieldTheme {
                    FieldTimePicker(hour, minute, { h, m ->
                        hour = h
                        minute = m
                    }, {}, {}, twelveHour = true)
                }
            }
            val hours = onNodeWithContentDescription("Hours")
            hours.requestFocus()
            hours.performKeyInput { pressKey(Key.DirectionDown) }
            mainClock.advanceTimeBy(400)
            assertEquals(12 to 41, hour to minute, "11 PM turns to 12 PM, not to midnight")
            hours.performKeyInput { pressKey(Key.DirectionUp) }
            mainClock.advanceTimeBy(400)
            assertEquals(23 to 41, hour to minute, "and back")
            hour = 0
            mainClock.advanceTimeBy(100)
            hours.performKeyInput { pressKey(Key.DirectionUp) }
            mainClock.advanceTimeBy(400)
            assertEquals(11 to 41, hour to minute, "12 AM turns up to 11 AM")
            hours.performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            mainClock.advanceTimeBy(400)
            assertEquals(0, hour, "and the wheel back to 12 AM")
        }

    @Test
    fun `the half of the day turns by key, wheel, letter, tap and drag, keeps the minute and stops at its ends`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(9)
            var minute by mutableIntStateOf(41)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, {}, {}, twelveHour = true)
                    }
                }
            }
            val period = onNodeWithContentDescription("AM or PM")
            val d = density.density

            fun settle() = mainClock.advanceTimeBy(700)
            period.requestFocus()
            period.performKeyInput { pressKey(Key.DirectionDown) }
            settle()
            assertEquals(21 to 41, hour to minute, "9 AM to 9 PM, the minute kept")
            period.performKeyInput { pressKey(Key.DirectionDown) }
            settle()
            assertEquals(21, hour, "past PM nothing: the drum does not wrap")
            period.performKeyInput { pressKey(Key.DirectionUp) }
            settle()
            assertEquals(9, hour)
            period.performKeyInput { pressKey(Key.DirectionUp) }
            settle()
            assertEquals(9, hour, "nor before AM")
            period.performKeyInput { pressKey(Key.P) }
            settle()
            assertEquals(21, hour, "P sets PM")
            period.performKeyInput { pressKey(Key.Q) }
            settle()
            assertEquals(21, hour, "a letter neither word begins with does nothing")
            period.performKeyInput { pressKey(Key.A) }
            settle()
            assertEquals(9, hour, "A sets AM")
            period.performKeyInput { pressKey(Key.Two) }
            settle()
            assertEquals(9, hour, "the half of the day takes no digits")
            period.performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            settle()
            assertEquals(21, hour, "the wheel")
            // A tap on the word above the lines: AM, 60 dp over the value.
            period.performTouchInput {
                down(Offset(center.x, center.y - 60 * d))
                advanceEventTime(50)
                up()
            }
            settle()
            assertEquals(9, hour, "a tap on AM over the value")
            // Nothing stands above AM: a tap there turns nothing.
            period.performTouchInput {
                down(Offset(center.x, center.y - 60 * d))
                advanceEventTime(50)
                up()
            }
            settle()
            assertEquals(9, hour, "a tap above AM")
            // Up by 70 dp, held still and let go: past the half step to PM.
            period.performTouchInput {
                down(center)
                moveBy(Offset(0f, -20f * d))
                moveBy(Offset(0f, -50f * d))
                advanceEventTime(200)
                up()
            }
            settle()
            assertEquals(21 to 41, hour to minute, "a drag up to PM")
            // A fast fling on up from PM: no further than PM.
            period.performTouchInput { swipeUp(center.y, center.y - 150 * d, 60) }
            settle()
            assertEquals(21, hour, "a fling past PM rests on PM")
            period.performTouchInput { swipeDown(center.y, center.y + 150 * d, 60) }
            settle()
            assertEquals(9, hour, "and a fling down rests on AM, the drum's first value")
        }

    /** The centre of a drum's label, in dp from the root's top: unclipped, as the drum clips its labels. */
    private fun ComposeUiTest.centreOf(text: String): Float {
        val node = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        return (node.positionInRoot.y + node.size.height / 2f) / density.density
    }

    @Test
    fun `a drag past the end holds the word between the lines, and a turn rolls without a jump`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var hour by mutableIntStateOf(9)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, 30, { h, _ -> hour = h }, {}, {}, twelveHour = true)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val period = onNodeWithContentDescription("AM or PM")
            val home = centreOf("AM")
            assertEquals(60f, centreOf("PM") - home, 0.5f, "PM below AM")
            assertEquals(1, onAllNodesWithText("PM", useUnmergedTree = true).fetchSemanticsNodes().size)
            val d = density.density
            // Down 3 dp a frame for 90 dp: past the slop, towards a value above AM that is not there.
            period.performTouchInput { down(center) }
            var worst = 0f
            repeat(30) {
                period.performTouchInput { moveBy(Offset(0f, 3f * d)) }
                mainClock.advanceTimeBy(16)
                worst = maxOf(worst, abs(centreOf("AM") - home))
            }
            period.performTouchInput {
                advanceEventTime(200)
                up()
            }
            mainClock.advanceTimeBy(700)
            assertEquals(9, hour)
            assertTrue(worst < 0.5f, "AM stayed between the lines under a drag past it: $worst dp off")
            // A key turns it to PM: PM rolls up from its place below, at most 10 dp a frame, to between the lines.
            period.requestFocus()
            period.performKeyInput { pressKey(Key.DirectionDown) }
            val path =
                List(20) {
                    mainClock.advanceTimeBy(16)
                    centreOf("PM") - home
                }
            assertEquals(21, hour)
            assertEquals(0f, path.last(), 0.5f, "PM ends between the lines")
            val steps = (listOf(60f) + path).zipWithNext { a, b -> abs(b - a) }
            assertTrue(steps.max() < 10f, "PM rolls with no step over 10 dp a frame: $path")
            assertTrue(path.first() > 40f, "it leaves from its place below: ${path.first()} dp")
        }

    @Test
    fun `digits typed on the 12-hour hours name the clock's hour`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var hour by mutableIntStateOf(15)
            var minute by mutableIntStateOf(41)
            setContent {
                FieldTheme {
                    FieldTimePicker(hour, minute, { h, m ->
                        hour = h
                        minute = m
                    }, {}, {}, twelveHour = true)
                }
            }
            mainClock.advanceTimeBy(32)
            val hours = onNodeWithContentDescription("Hours")

            fun type(
                key: Key,
                wait: Long = 100,
            ) {
                hours.performKeyInput { pressKey(key) }
                mainClock.advanceTimeBy(wait)
            }
            hours.requestFocus()
            type(Key.One)
            type(Key.Two)
            assertEquals(12, hour, "1, 2 at 3 PM is 12 PM, noon")
            type(Key.Zero)
            assertEquals(12, hour, "a 0 alone names no hour")
            type(Key.Nine)
            assertEquals(21, hour, "0, 9 is 9 PM")
            type(Key.One, 1_100)
            type(Key.Three)
            assertEquals(15, hour, "the 12-hour clock has no 13: the 3 stands alone")
            mainClock.advanceTimeBy(1_100)
            type(Key.One)
            type(Key.One)
            assertEquals(23 to 41, hour to minute, "1, 1 is 11 PM, the minute kept")
            hours.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "11"))
        }

    @Test
    fun `the 12-hour picker in both themes matches its golden`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                KitGoldens.compare("FieldTimePicker_TwelveHour_$mode", 344, 302, { mainClock.advanceTimeBy(300) }) {
                    FieldTheme(mode) {
                        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                            FieldTimePicker(21, 30, { _, _ -> }, {}, {}, Modifier.offset(8.dp, 8.dp), twelveHour = true)
                        }
                    }
                }
            }
        results.forEach { println("time $it") }
        for (r in results) assertTrue(r.pixels <= HostAllowance.pixels(r.stem), "$r")
    }
}
