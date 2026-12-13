package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldDateNames
import io.github.youndie.field.theme.FieldStrings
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
                        // The 30th selected: the grid's one Tab stop (the designer's 33).
                        FieldDatePicker(
                            FieldDate(2026, 11, 30),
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
                        // The 4th selected: the grid's one Tab stop (the designer's 33).
                        FieldDatePicker(
                            FieldDate(2026, 11, 4),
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
            assertEquals(
                "7",
                key(Key.DirectionRight, 6) { focusedDay() }.last(),
                "Right from the 4th, past the 5th and 6th",
            )
            assertEquals(
                "4",
                key(Key.DirectionLeft, 6) { focusedDay() }.last(),
                "Left from the 7th, past the 6th and 5th",
            )
            // To the 29th by the keys: three weeks down, four days on.
            for (k in List(3) { Key.DirectionDown } + List(4) { Key.DirectionRight }) key(k, 6) { }
            assertEquals("29", focusedDay())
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
        val c =
            onNode(
                hasText(n.toString()) and hasAnyAncestor(hasTestTag(picker)),
            ).fetchSemanticsNode().boundsInRoot.center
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

    /**
     * F-date-picker-01: a click moved the selection in one frame — the old day's accent, fill and light gone and the new
     * day's whole. Both turn over the kit's 160 ms, the old day's block fading with its turn.
     */
    @Test
    fun `a day's selection turns over 160 ms, leaving one day and arriving on the other`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var picked by mutableStateOf<FieldDate?>(FieldDate(2026, 11, 24))
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(400.dp, 480.dp)) {
                        state = LocalFieldHost.current
                        FieldDatePicker(
                            picked,
                            { picked = it },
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
            assertEquals(1.0, dayPrim(host, 24).s)
            onNode(hasText("26") and hasAnyAncestor(hasTestTag("picker"))).performTouchInput { click(center) }
            val frames =
                List(16) {
                    mainClock.advanceTimeBy(16)
                    dayPrim(host, 24) to dayPrim(host, 26)
                }
            assertEquals(FieldDate(2026, 11, 26), picked)
            val leaving = listOf(1.0) + frames.map { it.first.s ?: 0.0 }
            val arriving = listOf(0.0) + frames.map { it.second.s ?: 0.0 }
            for ((name, turn) in listOf("the 24th leaving" to leaving, "the 26th arriving" to arriving)) {
                val steps = turn.zipWithNext { a, b -> abs(b - a) }
                assertTrue(steps.max() <= 0.4, "$name: the selection steps by ${steps.max()} in a frame: $turn")
            }
            assertEquals(0.0, leaving.last(), "the 24th is left")
            assertEquals(1.0, arriving.last(), "the 26th is selected")
            for ((old, _) in frames) {
                if ((old.s ?: 0.0) > 0.0) assertEquals(old.s, old.al, "the 24th's block fades with its turn")
            }
        }

    /**
     * F-date-picker-01: a range's band left with its ends in one frame. It fades over the same 160 ms: the colour
     * between the 20th's number and its cell's edge — the band, or the ground — never steps across in a frame.
     */
    @Test
    fun `a range's band fades over the turn`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var start by mutableStateOf<FieldDate?>(FieldDate(2026, 11, 17))
            var end by mutableStateOf<FieldDate?>(FieldDate(2026, 11, 24))
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.size(400.dp, 480.dp)) {
                        FieldDateRangePicker(start, end, { a, b ->
                            start = a
                            end = b
                        }, FieldDate(2026, 11, 19), {}, {}, Modifier.testTag("picker"))
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val d = density.density
            val picker = onNodeWithTag("picker")
            val origin = picker.fetchSemanticsNode().boundsInRoot
            val cell = onNode(hasText("20") and hasAnyAncestor(hasTestTag("picker"))).fetchSemanticsNode().boundsInRoot
            // 2 dp in from the cell's start, at its middle: the band's, clear of the number and the block.
            val x = (cell.left - origin.left + 2 * d).toInt()
            val y = (cell.center.y - origin.top).toInt()

            fun colour(): Int = picker.captureToImage().toPixelMap()[x, y].toArgb()

            fun distance(
                a: Int,
                b: Int,
            ): Int = listOf(0, 8, 16).maxOf { abs((a shr it and 255) - (b shr it and 255)) }
            val band = colour()
            onNode(hasText("10") and hasAnyAncestor(hasTestTag("picker"))).performTouchInput { click(center) }
            val frames =
                List(16) {
                    mainClock.advanceTimeBy(16)
                    colour()
                }
            assertEquals(FieldDate(2026, 11, 10) to null, start to end)
            val ground = frames.last()
            val across = distance(band, ground)
            assertTrue(across > 20, "the band and the ground differ: $across")
            val steps = (listOf(band) + frames).zipWithNext { a, b -> distance(a, b) }
            assertTrue(steps.max() <= across * 0.6, "the band steps by ${steps.max()} of $across in a frame: $steps")
        }

    /**
     * F-date-picker-05: an app's long headline ran past the block's edge, a longer one was cut at a space and read as
     * another range, and a long month title ran under the previous month's arrow. Each ends in an ellipsis in its room:
     * the title and the headline 16 dp in from both sides, the month's title before the arrow's target.
     */
    @Test
    fun `long names end in an ellipsis inside the padding and before the arrows`() =
        runComposeUiTest {
            val names =
                FieldDateNames(
                    headline = { "Donnerstag, 24. September 2026" },
                    rangeHeadline = { _, _ -> "17. November – 24. Dezember 2026" },
                    monthTitle = { y, _ -> "Septembre et Novembre de l'année $y" },
                )
            setContent {
                FieldTheme(
                    breathe = false,
                    strings = FieldStrings(selectDate = "Veuillez sélectionner une date de départ", dates = names),
                ) {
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
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInRoot
            val arrow = onNode(hasContentDescription("Previous month")).fetchSemanticsNode().boundsInRoot
            for (text in listOf(
                "VEUILLEZ SÉLECTIONNER UNE DATE DE DÉPART",
                "Donnerstag, 24. September 2026",
                "Septembre et Novembre de l'année 2026",
            )) {
                val node = onNode(hasText(text), useUnmergedTree = true)
                val b = node.fetchSemanticsNode().boundsInRoot
                val room = if (text.startsWith("Sept")) arrow.left else picker.right - 16 * d
                assertTrue(b.right <= room + 0.5f, "«$text» ends at ${b.right / d} dp, its room at ${room / d}")
                val layout = mutableListOf<TextLayoutResult>()
                node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { val _ = it(layout) }
                assertEquals(TextOverflow.Ellipsis, layout.single().layoutInput.overflow, "«$text» ends in an ellipsis")
                assertTrue(layout.single().hasVisualOverflow, "«$text» is longer than its room here")
            }
        }

    /**
     * The designer's 24 (B-104): the month turned in one frame, grid and all. The day grid cross-fades over
     * `overlay.fade` — a point inside November's selected 24th, the ground under December's 29th, passes through its
     * colours over the frames — while the header and the weekdays stand, pixel for pixel; under reduced motion it turns
     * at once.
     */
    @Test
    fun `on a month change the day grid cross-fades, the header and the weekdays stand`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    FieldTheme(breathe = false, reducedMotion = reduced) {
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
                mainClock.advanceTimeBy(500)
                val d = density.density
                val picker = onNodeWithTag("picker")
                val origin = picker.fetchSemanticsNode().boundsInRoot
                val cell =
                    onNode(
                        hasText("24") and hasAnyAncestor(hasTestTag("picker")),
                    ).fetchSemanticsNode().boundsInRoot
                // 4 dp inside the block's top left corner (the block 32 in its cell of 42 × 38), clear of the number.
                val x = (cell.left - origin.left + 9 * d).toInt()
                val y = (cell.top - origin.top + 7 * d).toInt()
                val before = picker.captureToImage().toPixelMap()
                onNode(hasContentDescription("Next month")).performSemanticsAction(SemanticsActions.OnClick)
                val frames =
                    List(20) {
                        mainClock.advanceTimeBy(16)
                        picker.captureToImage().toPixelMap()
                    }
                onNodeWithText("December 2026").assertExists()

                fun distance(
                    a: Int,
                    b: Int,
                ): Int = listOf(0, 8, 16).maxOf { abs((a shr it and 255) - (b shr it and 255)) }
                val colours = (listOf(before) + frames).map { it[x, y].toArgb() }
                val across = distance(colours.first(), colours.last())
                assertTrue(across > 20, "the 24th's block and the ground differ: $across")
                val steps = colours.zipWithNext { a, b -> distance(a, b) }
                val arrived = colours.indexOfFirst { it == colours.last() }
                if (reduced) {
                    assertTrue(arrived <= 2, "reduced motion: the month turns at once, at frame $arrived: $steps")
                } else {
                    assertTrue(
                        steps.max() <= across * 0.4,
                        "the grid steps by ${steps.max()} of $across in a frame: $steps",
                    )
                    // `overlay.fade`, 150 ms, from the frame after the click's.
                    assertTrue(arrived * 16 in 150..250, "the grid has turned at +${arrived * 16} ms: $steps")
                }
                // The header (its title, headline and accent line, 0…82 dp) and the weekdays (134…158 dp) stand.
                val rows = (0 until (82 * d).toInt()) + ((134 * d).toInt() until (158 * d).toInt())
                for ((i, f) in frames.withIndex()) {
                    val moved = rows.sumOf { r -> (0 until f.width).count { c -> f[c, r] != before[c, r] } }
                    assertEquals(
                        0,
                        moved,
                        "reduced $reduced, +${(i + 1) * 16}: pixels of the header or the weekdays moved",
                    )
                }
            }
        }
    }

    private companion object {
        /** components.json `date-picker`: «день 32 × 32». */
        const val DAY_DP = 32.0
    }
}
