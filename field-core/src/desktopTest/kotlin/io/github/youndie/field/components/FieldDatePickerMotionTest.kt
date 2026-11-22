package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-89: how the date picker moves, frame by frame — what the look-and-motion pass found in the contact sheets
 * (`logs/b-89/date-picker.md`).
 */
@OptIn(ExperimentalTestApi::class)
class FieldDatePickerMotionTest {
    private fun ComposeUiTest.focusedDay(): String? =
        onAllNodes(isFocused())
            .fetchSemanticsNodes()
            .firstNotNullOfOrNull { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } }

    /** Presses [k] and returns what [frame] reads in each of [n] frames from the key's, the key let go after the first. */
    private fun <T> ComposeUiTest.key(
        k: Key,
        n: Int,
        frame: () -> T,
    ): List<T> {
        onNodeWithTag("picker").performKeyInput { keyDown(k) }
        return List(n) {
            mainClock.advanceTimeBy(16)
            if (it == 0) onNodeWithTag("picker").performKeyInput { keyUp(k) }
            frame()
        }
    }

    /**
     * F-date-picker-03: the days were composed by their place, so the cell that held the focus was the same number of
     * the next month, and the ring stood on December 30th for two frames after Right from November 30th.
     */
    @Test
    fun `an arrow across a month never rings the old day's number in the new month`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.size(400.dp, 480.dp)) {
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
            mainClock.advanceTimeBy(300)
            onNodeWithText("30").requestFocus()
            mainClock.advanceTimeBy(100)
            assertEquals("30", focusedDay())
            val seen =
                key(Key.DirectionRight, 8) {
                    val december = onAllNodes(hasText("December 2026")).fetchSemanticsNodes().isNotEmpty()
                    "${if (december) "Dec" else "Nov"}:${focusedDay()}"
                }
            assertTrue("Dec:30" !in seen, "a frame rings December 30th: $seen")
            assertEquals("Dec:1", seen.last(), "the keys' day takes the focus: $seen")
        }

    /**
     * F-date-picker-04: an arrow onto an unavailable day asked it for the focus, which it refused, so the focus stayed:
     * Right from the 4th never passed the 5th and 6th, and Down from November 29th onto December 6th left the ring on
     * December 29th. The keys pass the unavailable days in their direction.
     */
    @Test
    fun `the arrow keys pass the unavailable days in their direction`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.size(400.dp, 480.dp)) {
                        FieldDatePicker(
                            FieldDate(2026, 11, 24),
                            {},
                            FieldDate(2026, 11, 19),
                            {},
                            {},
                            Modifier.testTag("picker"),
                            enabled = { it.day != 5 && it.day != 6 },
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(300)
            onNodeWithText("4").requestFocus()
            mainClock.advanceTimeBy(100)
            assertEquals("7", key(Key.DirectionRight, 6) { focusedDay() }.last(), "Right from the 4th, past the 5th and 6th")
            assertEquals("4", key(Key.DirectionLeft, 6) { focusedDay() }.last(), "Left from the 7th, past the 6th and 5th")
            onNodeWithText("29").requestFocus()
            mainClock.advanceTimeBy(100)
            val down =
                key(Key.DirectionDown, 6) {
                    val december = onAllNodes(hasText("December 2026")).fetchSemanticsNodes().isNotEmpty()
                    "${if (december) "Dec" else "Nov"}:${focusedDay()}"
                }
            assertEquals("Dec:13", down.last(), "Down from November 29th, past December 6th: $down")
        }
}
