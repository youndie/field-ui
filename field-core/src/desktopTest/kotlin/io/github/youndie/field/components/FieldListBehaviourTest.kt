package io.github.youndie.field.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-26: a row swiped away is removed and the list closes up; the keyboard and a screen reader delete as well. */
@OptIn(ExperimentalTestApi::class)
class FieldListBehaviourTest {
    /** The rows' prims by place; a standing row's own block over its slot's. */
    private fun rows(host: FieldHostState): List<FieldPrim> =
        host.registered
            .filter { it.k == "n" && it.w == 358.0 }
            .groupBy { it.y }
            .map { (_, at) -> at.maxBy { (it.s ?: 0.0) + (it.p ?: 0.0) + (it.it ?: 0.0) } }
            .sortedBy { it.y }

    private class Swipe(
        val flying: Double,
        val deletedAt: Long?,
        val after: List<FieldPrim>,
        val deleted: List<String>,
        /** The swiped row's height 96 ms after the app was told. */
        val regrowing: Double?,
    )

    /** A 120 dp swipe of «Bravo» (or [by] dp) to the left, the list removing what [onDelete] is told. */
    private fun swipe(
        by: Float = 120f,
        reduced: Boolean = false,
        remove: Boolean = true,
    ): Swipe {
        var out: Swipe? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie")
            val deleted = ArrayList<String>()
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.offset(16.dp, 20.dp).width(358.dp), onDelete = {
                            deleted += it
                            if (remove) items.remove(it)
                        }) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val node = onNodeWithText("Bravo")
            node.performTouchInput { down(center) }
            mainClock.advanceTimeBy(16)
            repeat((by / 4).toInt()) {
                node.performTouchInput { moveBy(Offset(-4f, 0f)) }
                mainClock.advanceTimeBy(16)
            }
            node.performTouchInput { up() }
            mainClock.advanceTimeBy(120)
            val flying = rows(host).getOrNull(1)?.x ?: Double.NaN
            var at: Long? = null
            var regrowing: Double? = null
            var t = 120L
            while (t < 1200) {
                mainClock.advanceTimeBy(16)
                t += 16
                if (at == null && deleted.isNotEmpty()) at = t
                if (at != null && regrowing == null && t >= at + 96) {
                    regrowing =
                        host.registered
                            .filter { it.k == "n" && it.w == 358.0 }
                            .sortedBy { it.y }
                            .getOrNull(1)
                            ?.h
                }
            }
            out = Swipe(flying, at, rows(host), deleted.toList(), regrowing)
        }
        return assertNotNull(out)
    }

    @Test
    fun `a row let go past 110 dp flies off, its place closes, and only then is it deleted`() {
        val s = swipe()
        assertTrue(s.flying < 16 - 120 - 20, "flying off to the left at 120 ms: ${s.flying}")
        assertEquals(listOf("Bravo"), s.deleted)
        val at = assertNotNull(s.deletedAt)
        assertTrue(at in 440L..520L, "deleted after field.split and field.merge: $at ms")
        assertEquals(listOf(20.0, 20.0 + 56), s.after.map { it.y }, "the rest grown together")
        assertEquals(listOf(16.0, 16.0), s.after.map { it.x })
    }

    @Test
    fun `a row let go short of 110 dp grows back and nothing is deleted`() {
        val s = swipe(by = 100f)
        assertEquals(emptyList(), s.deleted)
        assertEquals(listOf(20.0, 76.0, 132.0), s.after.map { it.y })
        assertEquals(16.0, s.after[1].x, 0.01)
    }

    @Test
    fun `under reduced motion a swiped row is deleted at once`() {
        val s = swipe(reduced = true)
        assertEquals(listOf("Bravo"), s.deleted)
        assertTrue(assertNotNull(s.deletedAt) <= 152, "at once: ${s.deletedAt} ms")
    }

    @Test
    fun `a row the app keeps grows back in`() {
        val s = swipe(remove = false)
        assertEquals(listOf("Bravo"), s.deleted)
        assertEquals(listOf(20.0, 76.0, 132.0), s.after.map { it.y }, "all three again")
        assertEquals(listOf(56.0, 56.0, 56.0), s.after.map { it.h })
        assertEquals(16.0, s.after[1].x, 0.01)
        val mid = assertNotNull(s.regrowing)
        assertTrue(mid in 5.0..51.0, "growing back over field.merge: $mid")
    }

    @Test
    fun `Delete on a focused row and the screen reader's action delete it`() =
        runComposeUiTest {
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie")
            setContent {
                FieldTheme(strings = FieldStrings(delete = "Forget")) {
                    FieldList(items, { it }, Modifier.width(358.dp), onDelete = { items.remove(it) }) { BasicText(it) }
                }
            }
            val rows = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            assertEquals(3, rows.fetchSemanticsNodes().size)
            assertEquals(
                "Forget",
                rows[1]
                    .fetchSemanticsNode()
                    .config[SemanticsActions.CustomActions]
                    .single()
                    .label,
            )
            rows[1].requestFocus()
            rows[1].performKeyInput { pressKey(Key.Delete) }
            mainClock.advanceTimeBy(600)
            assertEquals(listOf("Alpha", "Charlie"), items.toList())
            val left = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            runOnIdle {
                left[1]
                    .fetchSemanticsNode()
                    .config[SemanticsActions.CustomActions]
                    .single()
                    .action()
            }
            mainClock.advanceTimeBy(600)
            assertEquals(listOf("Alpha"), items.toList())
        }

    @Test
    fun `an item added later grows in over field merge`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            val items = mutableStateListOf("Alpha", "Charlie")
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.width(358.dp)) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            assertEquals(2, host.registered.count { it.k == "n" })
            items.add(1, "Bravo")
            mainClock.advanceTimeBy(100)
            val mid =
                host.registered
                    .filter { it.k == "n" }
                    .sortedBy { it.y }[1]
                    .h
            assertTrue(mid in 5.0..51.0, "growing: $mid")
            mainClock.advanceTimeBy(200)
            assertEquals(
                listOf(56.0, 56.0, 56.0),
                host.registered
                    .filter { it.k == "n" }
                    .sortedBy { it.y }
                    .map { it.h },
            )
        }

    @Test
    fun `a pressed row stands as a squashed block over its slot`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(
                            listOf("Alpha", "Bravo", "Charlie"),
                            { it },
                            Modifier.width(358.dp),
                            onClick = {},
                        ) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            onNodeWithText("Bravo").performMouseInput {
                moveTo(center)
                press()
            }
            mainClock.advanceTimeBy(150)
            val (_, b, _) = rows(assertNotNull(state))
            assertEquals(1.0, b.p)
            assertEquals(listOf(1.5, 1.5), listOf(b.it, b.ib), "its own edges")
            val slots = assertNotNull(state).registered.filter { it.k == "n" && it.y == b.y }
            assertEquals(2, slots.size, "its slot stays under it")
            onNodeWithText("Bravo").performMouseInput { release() }
        }

    @Test
    fun `a clickable list the app shortens in place deletes its last rows without failing`() =
        runComposeUiTest {
            // The sample's list (B-76): one state list, removed from in place, rows that click and delete.
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie", "Delta")
            var picked by mutableStateOf<String?>(null)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        FieldList(
                            items,
                            { it },
                            Modifier.width(358.dp),
                            selected = { it == picked },
                            onClick = { picked = it },
                            onDelete = { items.remove(it) },
                        ) { BasicText(it) }
                    }
                }
            }
            onNodeWithText("Charlie").performClick()
            for (name in listOf("Delta", "Charlie", "Bravo")) {
                onNodeWithText(name).performTouchInput {
                    down(center)
                    repeat(40) { moveBy(Offset(-4f, 0f)) }
                    up()
                }
                mainClock.advanceTimeBy(1200)
                waitForIdle()
            }
            assertEquals(listOf("Alpha"), items.toList())
            // The app removing an item outright, its semantics read before (a desktop window's accessibility reads
            // them every frame): the apply notification re-reads the old rows before they recompose.
            items.addAll(listOf("Bravo", "Charlie"))
            waitForIdle()
            onAllNodes(
                androidx.compose.ui.test
                    .isSelectable(),
            ).fetchSemanticsNodes()
            runOnIdle {
                items.removeAt(2)
                androidx.compose.runtime.snapshots.Snapshot
                    .sendApplyNotifications()
            }
            waitForIdle()
            assertEquals(listOf("Alpha", "Bravo"), items.toList())
        }

    @Test
    fun `a selected row parts with card gap, a pressed one keeps its neighbours in place`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var pick by mutableStateOf<String?>(null)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(
                            listOf("Alpha", "Bravo", "Charlie"),
                            { it },
                            Modifier.width(358.dp),
                            selected = { it == pick },
                            onClick = {},
                        ) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val rest = rows(host).map { it.y }
            // Pressed: squashed in its place; Charlie does not move under the finger (B-72).
            onNodeWithText("Bravo").performMouseInput {
                moveTo(center)
                press()
            }
            mainClock.advanceTimeBy(150)
            assertEquals(rest, rows(host).map { it.y }, "a press moves no row")
            onNodeWithText("Bravo").performMouseInput { release() }
            mainClock.advanceTimeBy(150)
            // Selected: parted by card.gap above and below over field.split.
            pick = "Bravo"
            mainClock.advanceTimeBy(400)
            val (a, b, c) = rows(host)
            assertEquals(12.0, b.y - (a.y + a.h), 1e-6, "the gap above")
            assertEquals(12.0, c.y - (b.y + b.h), 1e-6, "the gap below")
            assertEquals(1.0, b.s)
        }

    @Test
    fun `a disabled row is neither clicked nor dragged, and short rows keep the touch target`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var clicked = ""
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(
                            listOf("Alpha", "Bravo"),
                            { it },
                            Modifier.width(358.dp),
                            rowHeight = 40.dp,
                            enabled = { it != "Bravo" },
                            onClick = { clicked = it },
                            onDelete = {},
                        ) { BasicText(it) }
                    }
                }
            }
            val buttons = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            buttons[1].assertIsNotEnabled()
            onNodeWithText("Bravo").performTouchInput {
                down(center)
                moveBy(Offset(-80f, 0f))
                up()
            }
            waitForIdle()
            assertEquals("", clicked)
            val rows = assertNotNull(state).registered.filter { it.k == "n" }.sortedBy { it.y }
            assertEquals(listOf(0.0, 0.0), rows.map { it.x }, "the disabled row did not move")
            assertEquals(listOf(48.0, 48.0), rows.map { it.h })
            assertEquals(listOf("n", "n"), rows.map { it.k }, "a disabled row keeps the panel's surface")
        }

    @Test
    fun `rows that only delete keep the touch target too`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(
                            listOf("Alpha", "Bravo"),
                            { it },
                            Modifier.width(358.dp),
                            rowHeight = 40.dp,
                            onDelete = {},
                        ) { BasicText(it) }
                    }
                }
            }
            waitForIdle()
            assertEquals(listOf(48.0, 48.0), assertNotNull(state).registered.filter { it.k == "n" }.map { it.h })
        }

    @Test
    fun `a row held while a row above it leaves keeps its drag and its focus`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie")
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.offset(16.dp, 20.dp).width(358.dp), onClick = {}, onDelete = {
                            items.remove(it)
                        }) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            // Charlie dragged 60 dp left and held; the app removes Alpha above it meanwhile (B-89 F-list-01).
            val charlie = onNodeWithText("Charlie")
            charlie.performTouchInput { down(center) }
            mainClock.advanceTimeBy(16)
            repeat(15) {
                charlie.performTouchInput { moveBy(Offset(-4f, 0f)) }
                mainClock.advanceTimeBy(16)
            }
            val held = rows(host).last().x
            assertTrue(held < 16 - 30, "dragged: $held")
            items.remove("Alpha")
            mainClock.advanceTimeBy(48)
            // Still the finger's: a further move moves it, the lifting lets it grow back.
            charlie.performTouchInput { moveBy(Offset(-12f, 0f)) }
            mainClock.advanceTimeBy(32)
            assertEquals(held - 12, rows(host).last().x, 0.5, "it follows the finger after the removal")
            charlie.performTouchInput { up() }
            mainClock.advanceTimeBy(600)
            assertEquals(listOf(16.0, 16.0), rows(host).map { it.x }, "back in the panel")
            // A focused row keeps its focus when a row above it leaves.
            onNodeWithText("Charlie").requestFocus()
            mainClock.advanceTimeBy(32)
            onNodeWithText("Charlie").assertIsFocused()
            items.remove("Bravo")
            mainClock.advanceTimeBy(48)
            onNodeWithText("Charlie").assertIsFocused()
        }

    @Test
    fun `reduced motion switched on while the list is shown deletes and returns a released row at once`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var reduced by mutableStateOf(false)
            var state: FieldHostState? = null
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie")
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.offset(16.dp, 20.dp).width(358.dp), onDelete = {
                            items.remove(it)
                        }) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            // The rows' gestures start on their first touch and run on; reduced motion is then switched, as the
            // sample's header does (B-89 F-list-02).
            for (name in listOf("Bravo", "Charlie")) {
                onNodeWithText(name).performTouchInput {
                    down(center)
                    up()
                }
                mainClock.advanceTimeBy(400)
            }
            reduced = true
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun drag(
                name: String,
                by: Float,
            ) {
                val node = onNodeWithText(name)
                node.performTouchInput { down(center) }
                mainClock.advanceTimeBy(16)
                repeat((abs(by) / 4).toInt()) {
                    node.performTouchInput { moveBy(Offset(if (by < 0) -4f else 4f, 0f)) }
                    mainClock.advanceTimeBy(16)
                }
                node.performTouchInput { up() }
                mainClock.advanceTimeBy(32)
            }
            drag("Charlie", -60f)
            assertEquals(listOf(16.0, 16.0, 16.0), rows(host).map { it.x }, "a row let go short is back at once")
            drag("Bravo", -160f)
            assertEquals(listOf("Alpha", "Charlie"), items.toList(), "a row let go past 110 dp is deleted at once")
        }

    @Test
    fun `a row arriving at the top never takes the panel's top edge`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            val items = mutableStateListOf("Alpha", "Bravo")
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.offset(16.dp, 20.dp).width(358.dp)) { BasicText(it) }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            items.add(0, "Zulu")
            // Every frame of the arrival: the topmost row with a height draws the panel's top edge (B-89 F-list-03).
            repeat(20) { f ->
                mainClock.advanceTimeBy(16)
                val top = host.registered.filter { it.k == "n" && it.h > 0.5 }.minBy { it.y }
                assertEquals(1.5, top.it, "frame ${f + 1}: the top edge, not a divider, at y ${top.y} (h ${top.h})")
                assertTrue(host.registered.none { it.k == "v" && it.y < top.y + 1 }, "frame ${f + 1}: a divider on top")
            }
            assertEquals(3, rows(host).size)
        }

    @Test
    fun `a dragged row leaves its place by no more than the pointer moves, by touch and by mouse`() {
        for (mouse in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(390.dp, 400.dp)) {
                            state = LocalFieldHost.current
                            FieldList(
                                listOf("Alpha", "Bravo", "Charlie"),
                                { it },
                                Modifier.offset(16.dp, 20.dp).width(358.dp),
                                onDelete = {},
                            ) {
                                BasicText(it)
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(32)
                val host = assertNotNull(state)
                val node = onNodeWithText("Bravo")
                if (mouse) {
                    node.performMouseInput {
                        moveTo(center)
                        press()
                    }
                } else {
                    node.performTouchInput { down(center) }
                }
                mainClock.advanceTimeBy(16)
                // 4 dp a frame through the slop and past it (B-89 F-list-08).
                val xs = ArrayList<Double>()
                val gaps = ArrayList<Double>()
                repeat(20) {
                    if (mouse) {
                        node.performMouseInput {
                            moveBy(
                                Offset(-4f, 0f),
                            )
                        }
                    } else {
                        node.performTouchInput { moveBy(Offset(-4f, 0f)) }
                    }
                    mainClock.advanceTimeBy(16)
                    val (a, b, _) = rows(host)
                    xs += b.x
                    gaps += b.y - (a.y + a.h)
                }
                if (mouse) node.performMouseInput { release() } else node.performTouchInput { up() }
                // The test's input reaches a frame twice now and then: two moves of 4 in one frame.
                val steps = (listOf(16.0) + xs).zipWithNext { p, q -> p - q }
                assertTrue(
                    steps.all { it <= 8.5 },
                    "${if (mouse) "mouse" else "touch"}: no step past the pointer's: $xs",
                )
                assertTrue(xs.last() < 16 - 30, "${if (mouse) "mouse" else "touch"}: it was dragged: $xs")
                val gapSteps = (listOf(0.0) + gaps).zipWithNext { p, q -> q - p }
                assertTrue(gapSteps.all { it <= 8.5 * 12 / 36 + 0.01 }, "the gap opens with the drag: $gaps")
            }
        }
    }

    @Test
    fun `a row selected and unselected by the app turns over 160 ms, at once under reduced motion`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var pick by mutableStateOf<String?>(null)
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        FieldHost(Modifier.size(390.dp, 400.dp)) {
                            state = LocalFieldHost.current
                            FieldList(
                                listOf("Alpha", "Bravo", "Charlie"),
                                { it },
                                Modifier.width(358.dp),
                                selected = { it == pick },
                                onClick = {},
                            ) { BasicText(it) }
                        }
                    }
                }
                mainClock.advanceTimeBy(32)
                val host = assertNotNull(state)

                fun lit(): List<Double> =
                    (1..14).map {
                        mainClock.advanceTimeBy(16)
                        rows(host)[1].s ?: 0.0
                    }
                pick = "Bravo"
                val on = lit()
                pick = null
                val off = lit()
                if (reduced) {
                    assertEquals(1.0, on.first(), "at once: $on")
                    assertEquals(0.0, off.first(), "at once: $off")
                } else {
                    // B-89 F-list-09: no frame turns more than half the way; done by 176 ms.
                    for ((name, xs, from) in listOf(Triple("on", on, 0.0), Triple("off", off, 1.0))) {
                        val steps = (listOf(from) + xs).zipWithNext { a, b -> abs(b - a) }
                        assertTrue(steps.all { it < 0.5 }, "$name turns over frames: $xs")
                        assertTrue(xs.any { it > 0.05 && it < 0.95 }, "$name passes between: $xs")
                    }
                    assertEquals(1.0, on.last(), 1e-6)
                    assertEquals(0.0, off.last(), 1e-6)
                }
            }
        }
    }
}
