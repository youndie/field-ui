package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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

    /** The host's block of the day whose number is [n] in [picker]: the 32 dp block nearest its cell's centre. */
    private fun ComposeUiTest.dayPrim(
        host: FieldHostState,
        n: Int,
        picker: String = "picker",
    ): FieldPrim {
        val d = density.density
        val c = onNode(hasText(n.toString()) and hasAnyAncestor(hasTestTag(picker))).fetchSemanticsNode().boundsInRoot.center
        return host.registered
            .filter { it.w == DAY_DP && it.h == DAY_DP }
            .minBy { abs(it.x + it.w / 2 - c.x / d) + abs(it.y + it.h / 2 - c.y / d) }
    }

    /**
     * F-date-picker-02: a day with no block at rest showed its pressed block whole on the press's first frame, and a
     * press that ended without a click — the finger dragged off — removed it in one frame while the press was 1.0.
     */
    @Test
    fun `a plain day's press block comes and goes over the press, not in one frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(400.dp, 480.dp)) {
                        state = LocalFieldHost.current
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
            mainClock.advanceTimeBy(500)
            val host = assertNotNull(state)
            val twelve = onNode(hasText("12") and hasAnyAncestor(hasTestTag("picker")))
            assertEquals(0.0, dayPrim(host, 12).al, "at rest the 12th has no block")
            twelve.performTouchInput { down(center) }
            val frames = mutableListOf<FieldPrim>()
            repeat(10) {
                mainClock.advanceTimeBy(16)
                frames += dayPrim(host, 12)
            }
            twelve.performTouchInput { moveBy(Offset(0f, 300f)) }
            repeat(10) {
                mainClock.advanceTimeBy(16)
                frames += dayPrim(host, 12)
            }
            twelve.performTouchInput { up() }
            val alphas = frames.map { it.al ?: 1.0 }
            val steps = alphas.zipWithNext { a, b -> abs(b - a) }
            assertTrue(steps.max() <= 0.5, "the block's alpha steps by ${steps.max()} in a frame: $alphas")
            assertEquals(1.0, alphas[9], "held, the block is whole")
            assertEquals(0.0, alphas.last(), "cancelled, it is gone")
            for (f in frames) if ((f.al ?: 1.0) > 0.0) assertEquals("n", f.k, "what shows is the pressed block")
        }

    private companion object {
        /** components.json `date-picker`: «день 32 × 32». */
        const val DAY_DP = 32.0
    }
}
