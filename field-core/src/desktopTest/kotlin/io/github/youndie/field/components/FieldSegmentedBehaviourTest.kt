package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-17: the bar's travel and light, the items as tabs a reader and a click can reach. */
@OptIn(ExperimentalTestApi::class)
class FieldSegmentedBehaviourTest {
    private fun bar(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.h == 7.0 }

    private fun travel(reduced: Boolean): List<Double> {
        val xs = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        FieldSegmented(listOf("День", "Неделя", "Месяц"), selected, {
                            selected = it
                        }, Modifier.offset(16.dp, 20.dp).width(320.dp))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            xs += bar(host).x
            selected = 2
            for (t in listOf(16L, 124L, 300L)) {
                mainClock.advanceTimeBy(t)
                xs += bar(host).x
            }
        }
        return xs
    }

    @Test
    fun `the bar travels over 280 ms, and jumps under reduced motion`() {
        val (start, early, mid, end) = travel(reduced = false)
        assertEquals(16.0, start, 0.5)
        assertEquals(16.0 + 2 * 106.0, end, 0.5)
        assertTrue(mid in start + 20..end - 20, "mid-way at $mid")
        assertTrue(early < mid, "it moves")
        val r = travel(reduced = true)
        assertEquals(
            16.0 + 2 * 106.0,
            r[2],
            0.5,
            "under reduced motion the bar is there when the moving one is mid-way",
        )
    }

    @Test
    fun `the bar is the light source and the line is not`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        FieldSegmented(listOf("A", "B"), 0, {}, Modifier.width(320.dp))
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            assertEquals(1.0, bar(host).e)
            assertEquals(null, host.registered.single { it.k == "a" && it.h == 2.0 }.e)
        }

    @Test
    fun `items are tabs, the selected one says so, and a click selects`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    FieldTabs(
                        listOf("Все", "Рядом", "Мои"),
                        selected,
                        { selected = it },
                        Modifier.width(358.dp),
                    )
                }
            }
            onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).fetchSemanticsNodes().let {
                assertEquals(3, it.size)
            }
            onNodeWithText("РЯДОМ").performClick()
            assertEquals(1, selected)
            onNodeWithText("РЯДОМ").assertIsSelected()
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
                    FieldSegmented(listOf("Day", "Week"), 0, {}, Modifier.width(302.dp).testTag("seg"))
                }
            }
            mainClock.advanceTimeBy(100)
            val seg = onNodeWithTag("seg")
            val word = onNodeWithText("WEEK", useUnmergedTree = true)
            // A spot of the second cell under its word, clear of the word, the divider and the line.
            val spot = Offset(150f + 6f, 38f)

            fun fill(): Int {
                val p = seg.captureToImage().toPixelMap()[spot.x.toInt(), spot.y.toInt()]
                return (
                    abs(p.red - colors.accentFill.red) + abs(p.green - colors.accentFill.green) +
                        abs(p.blue - colors.accentFill.blue)
                ).let { (it * 255).toInt() }
            }
            val rest = fill()
            seg.performMouseInput {
                moveTo(Offset(225f, 24f))
                press()
            }
            mainClock.advanceTimeBy(200)
            assertTrue(fill() < 6, "pressed, the cell is the accent fill: ${fill()} from it")
            assertEquals(colors.text, word.colour(), "pressed")
            // The mouse drags off onto the first item: the press ends without a click, and the fill fades.
            seg.performMouseInput { moveTo(Offset(75f, 24f)) }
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
            seg.performMouseInput { release() }
        }

    @Test
    fun `a selection outside the items draws no bar, and the first one stands at once (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(-1)
            var past by mutableIntStateOf(5)
            var empty by mutableStateOf(emptyList<String>())
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        Column {
                            FieldSegmented(listOf("A", "B", "C"), selected, { selected = it }, Modifier.width(302.dp))
                            FieldSegmented(listOf("D", "E", "F"), past, { past = it }, Modifier.width(302.dp))
                            FieldTabs(empty, 0, {}, Modifier.width(302.dp))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)

            fun bars() = host.registered.filter { it.k == "a" && it.e == 1.0 }
            assertEquals(emptyList(), bars().map { it.x to it.y }, "-1, 5 of 3 and an empty list draw no bar")
            // The first item chosen: the bar stands on it from its first frame, with no run from outside.
            selected = 0
            for (frame in 1..20) {
                mainClock.advanceTimeBy(16)
                assertEquals(listOf(0.0), bars().map { it.x }, "frame $frame")
            }
            // A later choice travels as before.
            selected = 2
            mainClock.advanceTimeBy(140)
            val mid = bars().single().x
            assertTrue(mid > 20.0 && mid < 180.0, "mid-way at $mid")
            mainClock.advanceTimeBy(300)
            assertEquals(200.0, bars().single().x, 0.5)
            // One that comes back into range from past the end stands at once too.
            past = 1
            mainClock.advanceTimeBy(16)
            assertEquals(listOf(100.0, 200.0), bars().map { it.x }.sorted(), "5 → 1 stands at once")
            empty = listOf("G")
            mainClock.advanceTimeBy(16)
            assertEquals(3, bars().size, "an empty list given an item marks it")
        }

    @Test
    fun `the arrows move the keyboard's focus along the row, wrapping, and select nothing (B-89)`() =
        runComposeUiTest {
            var seg by mutableIntStateOf(0)
            var rtl by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    Column {
                        FieldSegmented(listOf("Day", "Week", "Month"), seg, { seg = it }, Modifier.width(320.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FieldTabs(listOf("All", "Nearby"), rtl, { rtl = it }, Modifier.width(320.dp))
                        }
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
            assertTrue(differ > 100, "the ring on the item focused by an arrow: $differ px")
            key(Key.DirectionRight)
            tabs[0].assertIsFocused()
            key(Key.DirectionLeft)
            tabs[2].assertIsFocused()
            assertEquals(0, seg, "an arrow selects nothing")
            key(Key.Enter)
            assertEquals(2, seg)
            // Right to left the row is mirrored: Left goes on to the next item, and Up and Down move nothing.
            key(Key.Tab)
            tabs[3].assertIsFocused()
            key(Key.DirectionLeft)
            tabs[4].assertIsFocused()
            key(Key.DirectionDown)
            tabs[4].assertIsFocused()
            key(Key.DirectionRight)
            tabs[3].assertIsFocused()
            assertEquals(0, rtl)
        }

    @Test
    fun `a long label keeps clear of the divider and the next word (B-89)`() =
        runComposeUiTest {
            lateinit var colors: FieldColors
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    Box(Modifier.background(FieldTheme.colors.ground).testTag("seg")) {
                        FieldSegmented(
                            listOf("Notifications and alerts", "Account settings", "Privacy"),
                            0,
                            {},
                            Modifier.width(320.dp),
                        )
                    }
                }
            }
            val image = onNodeWithTag("seg").captureToImage().toPixelMap()
            val ground = colors.ground
            // Either side of the first divider (106.5 dp), the label's line: nothing but the ground within 7 dp.
            var ink = 0
            for (x in (100 until 105) + (109 until 114)) {
                for (y in 9 until 29) {
                    val p = image[x, y]
                    if (abs(p.red - ground.red) + abs(p.green - ground.green) + abs(p.blue - ground.blue) > 0.06f) ink++
                }
            }
            assertEquals(0, ink, "pixels of a word within 7 dp of the divider")
            // The words are still there, in an ellipsis: ink in the middle of both cells.
            var words = 0
            for (x in (20 until 90) + (126 until 196)) {
                for (y in 9 until 29) {
                    val p = image[x, y]
                    if (abs(p.red - ground.red) + abs(p.green - ground.green) + abs(p.blue - ground.blue) >
                        0.06f
                    ) {
                        words++
                    }
                }
            }
            assertTrue(words > 300, "the words are drawn: $words px")
        }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val out = mutableListOf<TextLayoutResult>()
        val _ = fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out.single()
    }

    @Test
    fun `with no width the items take their widest word and the line runs under them (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        Column {
                            Row(Modifier.width(300.dp).horizontalScroll(rememberScrollState())) {
                                FieldTabs(listOf("Xx", "Communication", "Zz"), selected, { selected = it })
                            }
                            Row(Modifier.width(300.dp).horizontalScroll(rememberScrollState())) {
                                FieldSegmented(listOf("I", "J"), -1, {})
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)
            val tabs =
                onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
                    .fetchSemanticsNodes()
                    .map { it.size.width }
            val sw = tabs.first()
            assertEquals(listOf(sw, sw, sw), tabs.take(3), "equal cells")
            assertEquals(listOf(48, 48), tabs.drop(3), "short words: touch.min")
            // The longest word is whole: its box is at least the word's own width, so no ellipsis.
            val word = onNodeWithText("COMMUNICATION", useUnmergedTree = true).layout()
            assertTrue(
                word.multiParagraph.intrinsics.maxIntrinsicWidth <= word.size.width,
                "the word ${word.multiParagraph.intrinsics.maxIntrinsicWidth} in ${word.size.width}",
            )
            assertTrue(sw >= word.size.width + 16, "8 dp either side: $sw for ${word.size.width}")
            val line = host.registered.filter { it.k == "a" && it.h == 2.0 }.minBy { it.y }
            assertEquals(3.0 * sw + 2, line.w, 0.5, "the line runs under every item")
            selected = 2
            mainClock.advanceTimeBy(400)
            val bar = host.registered.single { it.k == "a" && it.e == 1.0 }
            assertEquals(2.0 * sw, bar.x, 0.5, "the bar under the third item")
            assertEquals(sw + 2.0, bar.w, 0.5)
        }

    @Test
    fun `a word that fits its cell keeps the whole cell and is not cut (B-89)`() =
        runComposeUiTest {
            // «COMMUNICATION» is 118 dp in type.tab: it fits a cell of 124, but not 124 less the long word's room.
            setContent { FieldTheme { FieldTabs(listOf("Communication", "Mine"), 0, {}, Modifier.width(250.dp)) } }
            val word = onNodeWithText("COMMUNICATION", useUnmergedTree = true).layout()
            assertTrue(
                !word.hasVisualOverflow,
                "the word is whole: ${word.size.width} for ${word.multiParagraph.width}",
            )
        }
}
