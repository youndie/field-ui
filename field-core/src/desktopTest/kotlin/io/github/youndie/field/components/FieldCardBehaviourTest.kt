package io.github.youndie.field.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-25: the panel tears and grows back as the swipe prototype's does; the card and its rows are controls. */
@OptIn(ExperimentalTestApi::class)
class FieldCardBehaviourTest {
    private val names = listOf("Alpha", "Bravo", "Charlie")

    /** The rows' prims by place; a standing row's own block over its slot's (the one lit, or pressed). */
    private fun rows(host: FieldHostState): List<FieldPrim> =
        host.registered
            .filter { it.k == "n" && it.h == 56.0 }
            .groupBy { it.y }
            .map { (_, at) -> at.maxBy { (it.s ?: 0.0) + (it.p ?: 0.0) + (it.it ?: 0.0) } }
            .sortedBy { it.y }

    private class Drag(
        val torn: List<FieldPrim>,
        val mid: List<FieldPrim>,
        val back: List<FieldPrim>,
        val wakes: Int,
        val taps: Int,
        val releases: Int,
    )

    private fun drag(
        reduced: Boolean,
        mouse: Boolean,
    ): Drag {
        var out: Drag? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCardPanel(
                            3,
                            Modifier.offset(16.dp, 20.dp).width(358.dp),
                            rowHeight = 56.dp,
                        ) { i -> BasicText(names[i]) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val node = onNodeWithText("Bravo")
            // 60 dp to the right in steps of 4, a frame each.
            if (mouse) {
                node.performMouseInput {
                    moveTo(center)
                    press()
                }
            } else {
                node.performTouchInput { down(center) }
            }
            mainClock.advanceTimeBy(16)
            // A wake lives shorter than the drag: collect them as they come.
            val seen = HashSet<Pair<Double, Double>>()
            repeat(15) {
                if (mouse) {
                    node.performMouseInput {
                        moveBy(
                            Offset(4f, 0f),
                        )
                    }
                } else {
                    node.performTouchInput { moveBy(Offset(4f, 0f)) }
                }
                mainClock.advanceTimeBy(16)
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .forEach { seen += it.x to it.t0 }
            }
            val torn = rows(host)
            val wakes = seen.size
            val taps = host.medium.live.count { it.amp == 1.0 && it.sign == 1.0 }
            if (mouse) node.performMouseInput { release() } else node.performTouchInput { up() }
            mainClock.advanceTimeBy(16)
            val releases = host.medium.live.count { it.amp == 1.0 && it.sign == -1.0 }
            mainClock.advanceTimeBy(84)
            val mid = rows(host)
            mainClock.advanceTimeBy(300)
            out = Drag(torn, mid, rows(host), wakes, taps, releases)
        }
        return assertNotNull(out)
    }

    @Test
    fun `a dragged row tears with card gap and full light and grows back over field merge`() {
        for (mouse in listOf(false, true)) {
            val d = drag(reduced = false, mouse = mouse)
            val (a, b, c) = d.torn
            assertEquals(16.0, a.x, 0.01, "the row above stays")
            assertTrue(b.x > 16 + 36, "the dragged row follows the pointer: ${b.x}")
            // Past 36 dp of drag its gap is card.gap on both sides: the row below moves down by 24.
            assertEquals(20.0 + 56 + 12, b.y, 0.01)
            assertEquals(20.0 + 56 + 12 + 56 + 12, c.y, 0.01)
            assertEquals(1.0, b.s, "lit fully past 24 dp")
            assertEquals(1.4, b.lr!!, 1e-6, "its light reaches further while dragged")
            assertTrue(d.mid[1].x in 16.5..b.x - 1, "mid-way back after 100 ms: ${d.mid[1].x}")
            assertEquals(16.0, d.back[1].x, 0.01, "back after field.merge")
            assertEquals(20.0 + 56, d.back[1].y, 0.01, "grown together again")
            assertEquals(1, d.taps, "one tap where the pointer went down (mouse=$mouse)")
            assertTrue(d.wakes in 3..4, "a wake every 14 dp of a 60 dp drag: ${d.wakes} (mouse=$mouse)")
            assertEquals(1, d.releases, "one release where it lifted (mouse=$mouse)")
        }
    }

    @Test
    fun `under reduced motion a let go row is back at once and nothing waves`() {
        val d = drag(reduced = true, mouse = false)
        assertEquals(16.0, d.mid[1].x, 0.01)
        assertEquals(0, d.wakes + d.taps + d.releases)
    }

    @Test
    fun `a separated row parts by card gap over field split and grows back over field merge`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var apart by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCardPanel(
                            3,
                            Modifier.offset(16.dp, 20.dp).width(358.dp),
                            rowHeight = 56.dp,
                            separated = { it == 1 && apart },
                        ) { i -> BasicText(names[i]) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            assertEquals(20.0 + 56, rows(host)[1].y, 0.01)
            apart = true
            mainClock.advanceTimeBy(120)
            val mid = rows(host)[1].y
            assertTrue(mid in 20.0 + 56 + 1..20.0 + 56 + 11, "mid-way at $mid")
            mainClock.advanceTimeBy(250)
            assertEquals(20.0 + 56 + 12, rows(host)[1].y, 0.01)
            assertEquals(20.0 + 56 + 12 + 56 + 12, rows(host)[2].y, 0.01)
            assertEquals(16.0, rows(host)[1].x, 0.01, "set apart, not dragged")
            apart = false
            mainClock.advanceTimeBy(250)
            assertEquals(20.0 + 56, rows(host)[1].y, 0.01)
        }

    @Test
    fun `a row separated when the panel is first composed stands apart from its first frame (B-109)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCardPanel(
                            3,
                            Modifier.offset(16.dp, 20.dp).width(358.dp),
                            rowHeight = 56.dp,
                            separated = { it == 1 },
                        ) { i -> BasicText(names[i]) }
                    }
                }
            }
            mainClock.advanceTimeBy(16)
            val host = assertNotNull(state)
            assertEquals(20.0 + 56 + 12, rows(host)[1].y, 0.01, "apart in the first frame, not parting from nothing")
            assertEquals(20.0 + 56 + 12 + 56 + 12, rows(host)[2].y, 0.01)
        }

    @Test
    fun `rows join without the edge between them and a selected row stands apart lit with a resting reach`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCardPanel(
                            3,
                            Modifier.width(358.dp),
                            rowHeight = 56.dp,
                            selected = { it == 2 },
                        ) { i -> BasicText(names[i]) }
                    }
                }
            }
            waitForIdle()
            val (a, b, c) = rows(assertNotNull(state))
            // The selected row stands as a block of its own over its slot, its edges drawn (B-26: the list page's «Выбрана»).
            assertEquals(listOf(1.5, 0.0, 1.5), listOf(a.it, b.it, c.it))
            assertEquals(listOf(0.0, 0.0, 1.5), listOf(a.ib, b.ib, c.ib))
            assertEquals(listOf(0.0, 0.0, 1.0), listOf(a.s, b.s, c.s))
            assertEquals(1.0, c.lr!!, 1e-9)
        }

    @Test
    fun `rows with onClick are buttons the pointer and the keyboard click`() =
        runComposeUiTest {
            var clicked by mutableIntStateOf(-1)
            setContent {
                FieldTheme {
                    FieldCardPanel(
                        3,
                        Modifier.width(358.dp),
                        rowHeight = 56.dp,
                        onClick = { clicked = it },
                    ) { i -> BasicText(names[i]) }
                }
            }
            val buttons = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            assertEquals(3, buttons.fetchSemanticsNodes().size)
            onNodeWithText("Charlie").performClick()
            assertEquals(2, clicked)
            buttons[1].requestFocus()
            buttons[1].performKeyInput { pressKey(Key.Enter) }
            assertEquals(1, clicked)
        }

    @Test
    fun `a card is a button, lights when selected and is the disabled block when disabled`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var clicks = 0
            var enabled by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCard(
                            "Keyboard",
                            Modifier.width(300.dp),
                            "Connected",
                            onClick = { clicks++ },
                            selected = true,
                            enabled = enabled,
                        )
                    }
                }
            }
            onNodeWithText("Keyboard").performClick()
            assertEquals(1, clicks)
            onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))[0].assertIsSelected()
            val card = assertNotNull(state).registered.single { it.w == 300.0 }
            assertEquals("n", card.k)
            assertEquals(1.0, card.s)
            assertEquals(88.0, card.h, "at least 88 dp tall")
            enabled = false
            waitForIdle()
            val off = assertNotNull(state).registered.single { it.w == 300.0 }
            assertEquals("x", off.k)
            assertEquals(0.0, off.s)
            onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))[0].assertIsNotEnabled()
        }

    @Test
    fun `a long title wraps and the card grows, and clickable rows keep the touch target`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldCard(
                            "A keyboard with a name long enough to take three lines in a narrow card",
                            Modifier.width(160.dp),
                            "Connected",
                        )
                        FieldCardPanel(2, Modifier.offset(y = 300.dp).width(200.dp), rowHeight = 32.dp, onClick = {
                        }) { i -> BasicText(names[i]) }
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            val card = host.registered.single { it.w == 160.0 }
            assertTrue(card.h > 88.0, "the card grows with its text: ${card.h}")
            assertEquals(listOf(48.0, 48.0), host.registered.filter { it.w == 200.0 }.map { it.h })
        }

    /** The subtitle's colour as laid out, from the unmerged text node. */
    private fun ComposeUiTest.subtitleColour(text: String): Color {
        val out = mutableListOf<TextLayoutResult>()
        val _ =
            onNodeWithText(
                text,
                useUnmergedTree = true,
            ).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out
            .single()
            .layoutInput.style.color
    }

    @Test
    fun `a card's words turn over with the fill they stand on, frame by frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            lateinit var colors: FieldColors
            var selected by mutableStateOf(false)
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldCard(
                            "Keyboard",
                            Modifier.width(300.dp).testTag("card"),
                            "Connected",
                            onClick = { selected = !selected },
                            selected = selected,
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val seen = ArrayList<String>()

            // Every frame: the subtitle is the text colour exactly while the block stands at least half on the
            // accent fill (pressed or selected past half), and muted otherwise (tokens.json `onAccentFill`, B-64).
            fun frames(n: Int) =
                repeat(n) {
                    mainClock.advanceTimeBy(16)
                    val block = assertNotNull(state).registered.single { it.w == 300.0 }
                    val fill = maxOf(block.p ?: 0.0, block.s ?: 0.0)
                    val colour = subtitleColour("Connected")
                    seen += "p=${block.p} s=${block.s} ${if (colour == colors.text) "text" else "muted"}"
                    assertEquals(if (fill >= 0.5) colors.text else colors.muted, colour, "frame ${seen.size}: $seen")
                }
            // A press that selects on its release, and one that unselects.
            repeat(2) {
                onNodeWithTag("card").performTouchInput { down(center) }
                frames(8)
                onNodeWithTag("card").performTouchInput { up() }
                frames(16)
            }
            assertTrue(seen.any { it.startsWith("p=1.0 s=0.0") }, "the press reached the card: $seen")
        }

    @Test
    fun `a card's selection turns over 160 ms, at once under reduced motion`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var selected by mutableStateOf(false)
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        FieldHost(Modifier.size(390.dp, 400.dp)) {
                            state = LocalFieldHost.current
                            FieldCard(
                                "Keyboard",
                                Modifier.width(300.dp),
                                "Connected",
                                onClick = {},
                                selected = selected,
                            )
                        }
                    }
                }
                mainClock.advanceTimeBy(100)

                fun s() = assertNotNull(state).registered.single { it.w == 300.0 }.s ?: 0.0
                for (to in listOf(1.0, 0.0)) {
                    selected = to == 1.0
                    val seen = ArrayList<Double>()
                    repeat(16) {
                        mainClock.advanceTimeBy(16)
                        seen += s()
                    }
                    assertEquals(to, seen.last(), 1e-6, "reduced=$reduced: settled at $to: $seen")
                    val steps = (listOf(1.0 - to) + seen).zipWithNext { a, b -> abs(b - a) }
                    if (reduced) {
                        assertEquals(to, seen.first(), 1e-6, "under reduced motion at once: $seen")
                    } else {
                        assertTrue(steps.max() < 0.25, "the selection steps by ${steps.max()} in a frame: $seen")
                        assertTrue(seen.count { it > 0.05 && it < 0.95 } >= 5, "it turns over several frames: $seen")
                    }
                }
            }
        }
    }

    @Test
    fun `a press that selects hands its fill to the selection, with no dip between them`() {
        for (mouse in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var selected by mutableStateOf(false)
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(390.dp, 400.dp)) {
                            state = LocalFieldHost.current
                            FieldCard(
                                "Keyboard",
                                Modifier.width(300.dp).testTag("card"),
                                "Connected",
                                onClick = { selected = !selected },
                                selected = selected,
                            )
                        }
                    }
                }
                mainClock.advanceTimeBy(100)

                fun fill(): Double {
                    val block = assertNotNull(state).registered.single { it.w == 300.0 }
                    return maxOf(block.p ?: 0.0, block.s ?: 0.0)
                }
                val card = onNodeWithTag("card")
                if (mouse) {
                    card.performMouseInput {
                        moveTo(center)
                        press()
                    }
                } else {
                    card.performTouchInput { down(center) }
                }
                mainClock.advanceTimeBy(200)
                assertEquals(1.0, fill(), 1e-6, "pressed")
                if (mouse) card.performMouseInput { release() } else card.performTouchInput { up() }
                val seen = ArrayList<Double>()
                repeat(20) {
                    mainClock.advanceTimeBy(16)
                    seen += fill()
                }
                assertTrue(selected, "the click selected it")
                assertTrue(
                    seen.all { it > 0.99 },
                    "the card stays on its fill from the press into the selection: $seen",
                )
            }
        }
    }
}
