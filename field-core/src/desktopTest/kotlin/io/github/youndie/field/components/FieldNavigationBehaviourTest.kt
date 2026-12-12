package io.github.youndie.field.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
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

/** B-35: the selection bar travels and lights; items are tabs the pointer and the keyboard select. */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationBehaviourTest {
    private val items =
        listOf(
            FieldNavItem("Home", FieldIcons.Home),
            FieldNavItem("Search", FieldIcons.Search),
            FieldNavItem("Settings", FieldIcons.Tune),
        )

    /** The selection bar: the accent shape that emits. */
    private fun bar(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.e == 1.0 }

    private fun travel(
        rail: Boolean,
        reduced: Boolean,
    ): List<Double> {
        val out = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        if (rail) {
                            FieldNavigationRail(items, selected, { selected = it }, Modifier.height(400.dp))
                        } else {
                            FieldNavigationBar(items, selected, { selected = it }, Modifier.width(390.dp))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun at() = if (rail) bar(host).y else bar(host).x
            out += at()
            selected = 2
            for (t in listOf(16L, 124L, 300L)) {
                mainClock.advanceTimeBy(t)
                out += at()
            }
        }
        return out
    }

    @Test
    fun `the bar travels over field morph, and jumps under reduced motion`() {
        val (start, early, mid, end) = travel(rail = false, reduced = false)
        assertEquals(8.0, start, 0.5)
        assertEquals(8.0 + 2 * 130.0, end, 0.5)
        assertTrue(mid in start + 20..end - 20 && early < mid, "mid-way at $mid")
        assertEquals(8.0 + 260, travel(rail = false, reduced = true)[2], 0.5)
    }

    @Test
    fun `the rail's bar travels down its items the same way`() {
        val (start, _, mid, end) = travel(rail = true, reduced = false)
        assertEquals(4.0 + 8, start, 0.5)
        assertEquals(4.0 + 2 * 76 + 8, end, 0.5)
        assertTrue(mid in start + 20..end - 20, "mid-way at $mid")
    }

    @Test
    fun `the bar is the light source and the line is not`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldNavigationBar(items, 0, {}, Modifier.width(390.dp))
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            assertEquals(114.0, bar(host).w)
            assertEquals(7.0, bar(host).h)
            assertEquals(null, host.registered.single { it.k == "a" && it.h == 2.0 }.e)
            assertEquals(1, host.registered.count { it.k == "g" && it.h == 64.0 }, "on the engine's plate")
        }

    @Test
    fun `items are tabs the pointer and the keyboard select, 64 and 72 tall`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    androidx.compose.foundation.layout.Column {
                        FieldNavigationBar(items, selected, { selected = it }, Modifier.width(390.dp))
                        FieldNavigationRail(items, 0, {})
                    }
                }
            }
            val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            assertEquals(6, tabs.fetchSemanticsNodes().size)
            onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Search")),
            )[0].performClick()
            assertEquals(1, selected)
            tabs[1].assertIsSelected()
            tabs[2].requestFocus()
            tabs[2].performKeyInput { pressKey(Key.Enter) }
            assertEquals(2, selected)
            tabs[0].assertHeightIsAtLeast(64.dp)
            tabs[3].assertHeightIsAtLeast(72.dp)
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
            lateinit var colors: FieldColors
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    FieldNavigationBar(items.take(2), 0, {}, Modifier.width(300.dp).testTag("bar"))
                }
            }
            mainClock.advanceTimeBy(100)
            val bar = onNodeWithTag("bar")
            val word = onNodeWithText("SEARCH", useUnmergedTree = true)
            // A spot of the second cell under the line, clear of its icon and its word.
            val spot = Offset(150f + 6f, 8f)

            fun fill(): Int {
                val p = bar.captureToImage().toPixelMap()[spot.x.toInt(), spot.y.toInt()]
                return (
                    abs(p.red - colors.accentFill.red) + abs(p.green - colors.accentFill.green) +
                        abs(p.blue - colors.accentFill.blue)
                ).let { (it * 255).toInt() }
            }
            val rest = fill()
            bar.performMouseInput {
                moveTo(Offset(225f, 40f))
                press()
            }
            mainClock.advanceTimeBy(200)
            assertTrue(fill() < 6, "pressed, the cell is the accent fill: ${fill()} from it")
            assertEquals(colors.text, word.colour(), "pressed")
            // The mouse drags off onto the first item: the press ends without a click, and the fill fades.
            bar.performMouseInput { moveTo(Offset(75f, 40f)) }
            var shown = 0
            for (frame in 1..10) {
                mainClock.advanceTimeBy(16)
                val f = fill()
                if (f < rest - 6) {
                    shown++
                    assertEquals(
                        colors.text,
                        word.colour(),
                        "frame $frame, the fill $f from the accent fill (at rest $rest)",
                    )
                }
            }
            assertTrue(shown >= 2, "the fill fades over frames after the press ends: $shown")
            assertEquals(colors.muted, word.colour(), "once the fill is gone")
            bar.performMouseInput { release() }
        }

    @Test
    fun `a selection outside the items draws no mark, and the first one stands at once (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(-1)
            var past by mutableIntStateOf(7)
            var empty by mutableStateOf(emptyList<FieldNavItem>())
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 800.dp)) {
                        state = LocalFieldHost.current
                        androidx.compose.foundation.layout.Column {
                            FieldNavigationBar(items, selected, { selected = it }, Modifier.width(390.dp))
                            FieldNavigationBar(empty, 0, {}, Modifier.width(390.dp))
                            FieldNavigationRail(items, past, { past = it }, Modifier.height(300.dp))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)

            fun marks() = host.registered.filter { it.k == "a" && it.e == 1.0 }
            assertEquals(emptyList(), marks().map { it.x to it.y }, "-1, an empty bar and 7 of 3 draw no mark")
            // The first item chosen: the mark stands on it from its first frame, with no run from outside.
            selected = 0
            for (frame in 1..20) {
                mainClock.advanceTimeBy(16)
                assertEquals(listOf(8.0), marks().map { it.x }, "frame $frame")
            }
            // A mark already standing still travels.
            selected = 2
            mainClock.advanceTimeBy(160)
            assertTrue(marks().single().x in 30.0..250.0, "mid-way at ${marks().single().x}")
            // 7 of 3 brought into the rail's range: its mark stands on the second item from its first frame.
            mainClock.advanceTimeBy(400)
            past = 1
            for (frame in 1..20) {
                mainClock.advanceTimeBy(16)
                val rail = marks().filter { it.w == 7.0 }
                assertEquals(listOf(128.0 + 4 + 76 + 8), rail.map { it.y }, "the rail's mark, frame $frame")
            }
            // Items arriving under a selection of 0 show their mark.
            empty = items
            mainClock.advanceTimeBy(64)
            assertEquals(3, marks().size)
        }

    @Test
    fun `the rail's line runs its whole height in a scrolled column too (B-89)`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        // The sample's «Rail and drawer»: the rail in a row of a scrolled page, no height given.
                        androidx.compose.foundation.layout.Column(
                            Modifier.verticalScroll(rememberScrollState()),
                        ) {
                            androidx.compose.foundation.layout
                                .Row { FieldNavigationRail(items, 1, {}) }
                            FieldNavigationRail(items, 1, {}, Modifier.height(400.dp))
                        }
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            val lines = host.registered.filter { it.k == "a" && it.w == 2.0 }.sortedBy { it.y }
            assertEquals(listOf(0.0 to 4.0 + 3 * 76, 232.0 to 400.0), lines.map { it.y to it.h })
        }

    @Test
    fun `a rail in a slot shorter than its items keeps its plate and line under them (B-89)`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            val five = items + FieldNavItem("Help", FieldIcons.Search) + FieldNavItem("More", FieldIcons.MoreVert)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp).testTag("host")) {
                        state = LocalFieldHost.current
                        androidx.compose.foundation.layout.Column {
                            FieldNavigationRail(
                                five,
                                selected,
                                { selected = it },
                                Modifier.height(200.dp).testTag("rail"),
                            )
                            androidx.compose.foundation.layout
                                .Box(Modifier.size(10.dp).testTag("next"))
                        }
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            val need = 4.0 + 5 * 76
            assertEquals(need, host.registered.single { it.k == "g" && it.w == 96.0 }.h, "the plate")
            assertEquals(need, host.registered.single { it.k == "a" && it.w == 2.0 }.h, "the line")
            // The slot keeps the height it was given: what follows stands at 200.
            assertEquals(200f, onNodeWithTag("next").fetchSemanticsNode().boundsInRoot.top)
            // The last item, past the slot, is reached by a pointer and its mark stands on the line.
            onNodeWithTag("host").performTouchInput { click(Offset(48f, 4f + 4 * 76 + 36)) }
            mainClock.advanceTimeBy(600)
            assertEquals(4, selected)
            assertEquals(4.0 + 4 * 76 + 8, host.registered.single { it.k == "a" && it.e == 1.0 }.y)
        }

    @Test
    fun `the arrows move the keyboard's focus along the bar and the rail, wrapping, and select nothing (B-89)`() =
        runComposeUiTest {
            var bar by mutableIntStateOf(0)
            var rail by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    androidx.compose.foundation.layout.Column {
                        FieldNavigationBar(items, bar, { bar = it }, Modifier.width(390.dp))
                        FieldNavigationRail(items, rail, { rail = it })
                    }
                }
            }
            val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            onRoot().performKeyInput { pressKey(Key.Tab) }
            tabs[0].assertIsFocused()

            fun key(k: Key) = onRoot().performKeyInput { pressKey(k) }
            key(Key.DirectionRight)
            tabs[1].assertIsFocused()
            // The ring is drawn on the item the arrow moved to: it differs from the same item unfocused.
            val ringed = tabs[1].captureToImage().toPixelMap()
            key(Key.DirectionRight)
            tabs[2].assertIsFocused()
            val plain = tabs[1].captureToImage().toPixelMap()
            var differ = 0
            for (x in 0 until plain.width) for (y in 0 until plain.height) if (plain[x, y] != ringed[x, y]) differ++
            assertTrue(differ > 200, "the ring on the item focused by an arrow: $differ px")
            key(Key.DirectionRight)
            tabs[0].assertIsFocused()
            key(Key.DirectionLeft)
            tabs[2].assertIsFocused()
            assertEquals(0, bar, "an arrow selects nothing")
            key(Key.Enter)
            assertEquals(2, bar)
            // Into the rail: Down and Up, wrapping.
            key(Key.Tab)
            tabs[3].assertIsFocused()
            key(Key.DirectionDown)
            tabs[4].assertIsFocused()
            key(Key.DirectionUp)
            key(Key.DirectionUp)
            tabs[5].assertIsFocused()
            key(Key.DirectionRight)
            tabs[5].assertIsFocused()
            assertEquals(0, rail)
        }
}
