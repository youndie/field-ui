package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-38: chips toggle and light, an input chip removes, and a chip is as wide as its label. */
@OptIn(ExperimentalTestApi::class)
class FieldChipBehaviourTest {
    @Test
    fun `a chip toggles by click and Space, says so, and lights over 160 ms`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var on by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        FieldFilterChip(on, { on = !on }, "Nearby", Modifier.testTag("c"))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun block() = host.registered.single { it.h == 34.0 }
            onNodeWithTag("c").performClick()
            mainClock.advanceTimeBy(96)
            assertEquals(true, on)
            assertTrue(block().s!! in 0.1..0.9, "turning: ${block().s}")
            mainClock.advanceTimeBy(200)
            assertEquals(1.0, block().s)
            onNodeWithTag("c").assertIsSelected()
            onNodeWithTag("c").requestFocus()
            onNodeWithTag("c").performKeyInput { pressKey(Key.Spacebar) }
            mainClock.advanceTimeBy(32)
            assertEquals(false, on)
            onNodeWithTag("c").assertHeightIsEqualTo(48.dp)
        }

    @Test
    fun `an input chip's remove acts, and the chip without onClick does not`() =
        runComposeUiTest {
            var removed = 0
            setContent { FieldTheme { FieldInputChip("Keyboard", { removed++ }, Modifier.testTag("c")) } }
            onNodeWithContentDescription("Clear").assertHeightIsEqualTo(48.dp)
            onNodeWithContentDescription("Clear").assertWidthIsEqualTo(48.dp)
            onNodeWithContentDescription("Clear").performClick()
            assertEquals(1, removed)
            onNodeWithTag("c").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        }

    @Test
    fun `a chip is as wide as its label, an assist chip acts`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var assisted = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        Row {
                            FieldSuggestionChip("Hi", {})
                            FieldAssistChip("Remind", FieldIcons.Notifications, { assisted++ }, Modifier.testTag("a"))
                        }
                    }
                }
            }
            onNodeWithTag("a").performClick()
            assertEquals(1, assisted)
            val widths =
                assertNotNull(state)
                    .registered
                    .filter { it.h == 34.0 }
                    .sortedBy { it.x }
                    .map { it.w }
            assertTrue(widths[0] in 30.0..41.0, "«Hi» (about 14) and 12 either side: ${widths[0]}")
            assertTrue(widths[1] > widths[0] + 30, "an icon and a longer label: ${widths[1]}")
        }

    @Test
    fun `a chip narrower than its words keeps its remove clear of the label (B-62)`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 200.dp)) {
                        Row(Modifier.size(72.dp, 48.dp)) {
                            FieldInputChip("Keyboard and mouse", {}, Modifier.testTag("chip"))
                        }
                    }
                }
            }
            val chip = onNodeWithTag("chip").fetchSemanticsNode().boundsInRoot
            val label =
                onNode(
                    SemanticsMatcher.expectValue(
                        androidx.compose.ui.semantics.SemanticsProperties.Text,
                        listOf(
                            androidx.compose.ui.text
                                .AnnotatedString("Keyboard and mouse"),
                        ),
                    ),
                ).fetchSemanticsNode().boundsInRoot
            assertEquals(72f, chip.width, "the chip takes the width it is given")
            assertTrue(
                label.right <= chip.right - 36f + 0.5f,
                "label ends at ${label.right}, the remove starts at ${chip.right - 36f}",
            )
            onNodeWithContentDescription("Clear").assertExists()
        }

    @Test
    fun `a filter chip widens with its check over the selection's turn, not at once (B-80)`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var on by mutableStateOf(false)
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        androidx.compose.foundation.layout.Box(Modifier.size(400.dp, 100.dp)) {
                            FieldFilterChip(on, { on = !on }, "Nearby", Modifier.testTag("chip"))
                        }
                    }
                }
                mainClock.advanceTimeBy(100)

                fun w() = onNodeWithTag("chip").fetchSemanticsNode().boundsInRoot.width / density.density
                val off = w()
                on = true
                mainClock.advanceTimeBy(16)
                mainClock.advanceTimeBy(64)
                val mid = w()
                mainClock.advanceTimeBy(300)
                val full = w()
                // The check's place: 12 dp of padding become 8 + 24 + 6 (and the label turns to 500).
                assertTrue(full - off > 24f, "widened by the check: $off → $full")
                if (reduced) {
                    assertEquals(full, mid, 0.5f, "at once under reduced motion")
                } else {
                    assertTrue(mid > off + 3f && mid < full - 3f, "half-way at 80 ms: $off, $mid, $full")
                }
            }
        }
    }

    private fun SemanticsNodeInteraction.colour(): Color {
        val out = mutableListOf<TextLayoutResult>()
        val _ = fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out
            .single()
            .layoutInput.style.color
    }

    @Test
    fun `a press that ends without a click keeps the word the text colour while its fill shows (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            lateinit var colors: FieldColors
            var clicks = 0
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldChip(false, { clicks++ }, "Vibration", Modifier.testTag("c"))
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val host = assertNotNull(state)

            fun pressed() = host.registered.single { it.h == 34.0 }.p ?: 0.0
            val word = onNodeWithText("Vibration", useUnmergedTree = true)
            assertEquals(colors.muted, word.colour(), "at rest")
            onNodeWithTag("c").performMouseInput {
                moveTo(center)
                press()
            }
            mainClock.advanceTimeBy(200)
            assertEquals(1.0, pressed(), "pressed, the fill is whole")
            assertEquals(colors.text, word.colour(), "pressed")
            // The mouse drags off the chip: the press ends without a click, and the fill fades over frames.
            onNodeWithTag("c").performMouseInput { moveBy(Offset(0f, 120f)) }
            var shown = 0
            for (frame in 1..12) {
                mainClock.advanceTimeBy(16)
                val p = pressed()
                if (p > 0.0) {
                    shown++
                    assertEquals(colors.text, word.colour(), "frame $frame, the press fill $p still drawn")
                }
            }
            assertTrue(shown >= 2, "the fill fades over frames after the press ends: $shown")
            onNodeWithTag("c").performMouseInput { release() }
            mainClock.advanceTimeBy(300)
            assertEquals(0, clicks)
            assertEquals(colors.muted, word.colour(), "the fill gone, the word muted again")
        }

    @Test
    fun `unselected, the word stays the text colour while the selection's fill fades (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            lateinit var colors: FieldColors
            var on by mutableStateOf(true)
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldFilterChip(on, { on = !on }, "Nearby", Modifier.testTag("c"))
                    }
                }
            }
            mainClock.advanceTimeBy(300)
            val host = assertNotNull(state)

            fun turn() = host.registered.single { it.h == 34.0 }.s ?: 0.0
            val word = onNodeWithText("Nearby", useUnmergedTree = true)
            assertEquals(1.0, turn())
            assertEquals(colors.text, word.colour(), "selected")
            on = false
            var shown = 0
            for (frame in 1..16) {
                mainClock.advanceTimeBy(16)
                val s = turn()
                if (s > 0.0) {
                    shown++
                    assertEquals(colors.text, word.colour(), "frame $frame, the selection's fill $s still drawn")
                }
            }
            assertTrue(shown >= 5, "the fill fades over the 160 ms turn: $shown frames")
            assertEquals(0.0, turn())
            assertEquals(colors.muted, word.colour(), "the fill gone, the word muted")
        }

    @Test
    fun `a filter chip's end only moves one way as its check comes and goes, at whole pixels (B-89)`() {
        for (back in listOf(64L, 96L, 320L)) {
            runSkikoComposeUiTest(Size(400f, 200f), Density(1f)) {
                mainClock.autoAdvance = false
                var on by mutableStateOf(false)
                setContent {
                    FieldTheme {
                        androidx.compose.foundation.layout.Box(Modifier.size(400.dp, 100.dp)) {
                            FieldFilterChip(on, { on = !on }, "Nearby", Modifier.testTag("chip"))
                        }
                    }
                }
                mainClock.advanceTimeBy(100)

                fun w() = onNodeWithTag("chip").fetchSemanticsNode().boundsInRoot.width
                val widths = mutableListOf(w())
                on = true
                var t = 0L
                while (t < back) {
                    mainClock.advanceTimeBy(16)
                    t += 16
                    widths += w()
                }
                on = false
                repeat(16) {
                    mainClock.advanceTimeBy(16)
                    widths += w()
                }
                // The turn back starts a frame after the app's change; the widest frame is where it turns.
                val peak = widths.indexOf(widths.max())
                val out = widths.subList(0, peak + 1)
                val home = widths.subList(peak, widths.size)
                assertTrue(out.zipWithNext().all { (a, b) -> b >= a }, "widening, never narrower ($back ms): $widths")
                assertTrue(home.zipWithNext().all { (a, b) -> b <= a }, "narrowing, never wider ($back ms): $widths")
                assertEquals(widths.first(), widths.last(), "back where it started: $widths")
            }
        }
    }

    @Test
    fun `the remove's focus ring stands inside the chip around the remove (B-89)`() =
        runSkikoComposeUiTest(Size(300f, 120f), Density(1f)) {
            mainClock.autoAdvance = false
            lateinit var colors: FieldColors
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(300.dp, 120.dp).background(FieldTheme.colors.ground),
                    ) {
                        FieldInputChip("Keyboard", {}, Modifier.offset(40.dp, 36.dp).testTag("c"))
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithContentDescription("Clear").requestFocus()
            mainClock.advanceTimeBy(100)
            val chip = onNodeWithTag("c").fetchSemanticsNode().boundsInRoot
            val top = (chip.top + 7f).toInt()
            val bottom = (chip.bottom - 7f).toInt()
            val removeLeft = (chip.right - 36f).toInt()
            val image = onRoot().captureToImage().toPixelMap()

            fun ring(
                xs: IntRange,
                ys: IntRange,
            ) = xs.sumOf { x ->
                ys.count { y ->
                    val p = image[x, y]
                    abs(
                        p.red - colors.focus.red,
                    ) + abs(p.green - colors.focus.green) + abs(p.blue - colors.focus.blue) <
                        0.1f
                }
            }
            val remove = removeLeft until chip.right.toInt()
            assertEquals(0, ring(remove, (top - 12) until top), "ring pixels above the chip")
            assertEquals(0, ring(remove, bottom until bottom + 12), "ring pixels below the chip")
            assertEquals(
                0,
                ring((chip.right.toInt())..(chip.right.toInt() + 10), top until bottom),
                "ring pixels past its end",
            )
            // Beside the label, above and below its words (the words themselves are near the ring's colour).
            val beside = ((top + 1)..(top + 5)) + ((bottom - 5)..(bottom - 1))
            val label = (removeLeft - 14) until removeLeft
            assertEquals(0, beside.sumOf { ring(label, it..it) }, "ring pixels beside the label")
            assertTrue(ring(remove, (top + 1)..(top + 5)) > 20, "the ring's top stroke inside the chip")
        }

    @Test
    fun `a chip with no width keeps its end as its word turns 500, a filter chip moves by its check alone (B-89)`() {
        for (d in listOf(1f, 2f)) {
            runSkikoComposeUiTest(Size(400f * d, 200f * d), Density(d)) {
                mainClock.autoAdvance = false
                var on by mutableStateOf(false)
                setContent {
                    FieldTheme {
                        androidx.compose.foundation.layout.Box(Modifier.size(400.dp, 100.dp)) {
                            androidx.compose.foundation.layout.Column {
                                Row {
                                    FieldChip(on, { on = !on }, "Vibration", Modifier.testTag("chip"))
                                    FieldSuggestionChip("Speaker", {}, Modifier.testTag("next"))
                                }
                                FieldFilterChip(on, { on = !on }, "Vibration", Modifier.testTag("filter"))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(100)

                fun at() =
                    onNodeWithTag("chip").fetchSemanticsNode().boundsInRoot.width to
                        onNodeWithTag("next").fetchSemanticsNode().boundsInRoot.left

                fun filter() = onNodeWithTag("filter").fetchSemanticsNode().boundsInRoot.width / d
                val off = at()
                val filterOff = filter()
                val seen = mutableListOf(off)
                on = true
                repeat(16) {
                    mainClock.advanceTimeBy(16)
                    seen += at()
                }
                // A filter chip widens by the check's place alone: 12 dp of padding become 8 + 24 + 6.
                assertEquals(
                    26f,
                    filter() - filterOff,
                    0.5f / d,
                    "density $d: the filter chip $filterOff → ${filter()}",
                )
                on = false
                repeat(16) {
                    mainClock.advanceTimeBy(16)
                    seen += at()
                }
                assertTrue(seen.all { it == off }, "density $d: the chip's width and the next chip's place: $seen")
            }
        }
    }
}
