package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-24: a pull past 56 dp refreshes by finger, mouse and a scrolling list; the content holds at 48 and goes back. */
@OptIn(ExperimentalTestApi::class)
class FieldPullToRefreshBehaviourTest {
    private class Pull(
        val refreshed: Int,
        val held: Float,
        val back: Float,
        val wakes: Int,
        val pulses: Int,
    )

    private fun pull(
        by: Float,
        mouse: Boolean = false,
        list: Boolean = false,
    ): Pull {
        var out: Pull? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var refreshing by mutableStateOf(false)
            var refreshed = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldPullToRefresh(refreshing, {
                            refreshed++
                            refreshing = true
                        }, Modifier.fillMaxSize().testTag("p")) {
                            if (list) {
                                LazyColumn(
                                    Modifier.fillMaxSize().testTag("content"),
                                ) { items(40) { BasicText("Row $it", Modifier.height(48.dp)) } }
                            } else {
                                Box(Modifier.fillMaxSize().testTag("content"))
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val p = onNodeWithTag("p")

            fun top() = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value
            val seen = HashSet<Pair<Double, Double>>()
            if (mouse) {
                p.performMouseInput {
                    moveTo(Offset(195f, 100f))
                    press()
                }
            } else {
                p.performTouchInput { down(Offset(195f, 100f)) }
            }
            mainClock.advanceTimeBy(16)
            repeat((by / 4).toInt()) {
                if (mouse) {
                    p.performMouseInput {
                        moveBy(
                            Offset(0f, 4f),
                        )
                    }
                } else {
                    p.performTouchInput { moveBy(Offset(0f, 4f)) }
                }
                mainClock.advanceTimeBy(16)
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .forEach { seen += it.x to it.t0 }
            }
            if (mouse) p.performMouseInput { release() } else p.performTouchInput { up() }
            mainClock.advanceTimeBy(400)
            val held = top()
            val pulses = host.medium.live.count { it.lam != 20.0 && it.amp != 0.35 && it.amp != 1.0 }
            refreshing = false
            mainClock.advanceTimeBy(400)
            out = Pull(refreshed, held, top(), seen.size, pulses)
        }
        return assertNotNull(out)
    }

    @Test
    fun `a finger's pull past 56 dp refreshes, holds the content at 48 and lets it back, with a wake every 14 dp`() {
        val p = pull(160f)
        assertEquals(1, p.refreshed)
        assertEquals(48f, p.held, 0.5f)
        assertEquals(0f, p.back, 0.5f)
        assertTrue(p.wakes in 4..6, "a wake every 14 dp of an 80 dp pull, past the slop: ${p.wakes}")
        assertTrue(p.pulses >= 1, "refreshing, it pulses")
    }

    @Test
    fun `a short pull does not refresh and goes back`() {
        val p = pull(80f)
        assertEquals(0, p.refreshed)
        assertEquals(0f, p.held, 0.5f)
    }

    @Test
    fun `a mouse drag and a list scrolled at its top pull too`() {
        assertEquals(1, pull(160f, mouse = true).refreshed)
        assertEquals(1, pull(200f, list = true).refreshed)
    }

    @Test
    fun `a finger's pull during a refresh lets the content back when the refresh ends`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var refreshing by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize().testTag("p")) {
                            LazyColumn(
                                Modifier.fillMaxSize().testTag("content"),
                            ) { items(40) { BasicText("Row $it", Modifier.height(48.dp)) } }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")

            fun top() = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value

            fun fingerPull() {
                p.performTouchInput { down(Offset(195f, 100f)) }
                mainClock.advanceTimeBy(16)
                repeat(40) {
                    p.performTouchInput { moveBy(Offset(0f, 4f)) }
                    mainClock.advanceTimeBy(16)
                }
                p.performTouchInput { up() }
                mainClock.advanceTimeBy(400)
            }
            fingerPull()
            assertTrue(refreshing, "the first pull refreshes")
            assertEquals(48f, top(), 0.5f)
            // A second pull while it refreshes takes nothing; the refresh then ends.
            fingerPull()
            assertEquals(48f, top(), 0.5f)
            refreshing = false
            mainClock.advanceTimeBy(400)
            assertEquals(0f, top(), 0.5f, "the refresh is over: the content is back at its top")
        }

    @Test
    fun `reduced motion switched on after it appeared lets a finger's pull go back at once`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var reduced by mutableStateOf(false)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(false, {}, Modifier.fillMaxSize().testTag("p")) {
                            LazyColumn(
                                Modifier.fillMaxSize().testTag("content"),
                            ) { items(40) { BasicText("Row $it", Modifier.height(48.dp)) } }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            reduced = true
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")
            p.performTouchInput { down(Offset(195f, 100f)) }
            mainClock.advanceTimeBy(16)
            repeat(20) {
                p.performTouchInput { moveBy(Offset(0f, 4f)) }
                mainClock.advanceTimeBy(16)
            }
            val pulled = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value
            assertTrue(pulled > 10f, "pulled: $pulled")
            p.performTouchInput { up() }
            mainClock.advanceTimeBy(32)
            assertEquals(0f, onNodeWithTag("content").getUnclippedBoundsInRoot().top.value, 0.5f, "no easing")
        }

    /** A short pull let go, then put down on again 64 ms later: the tops while held, while pulled, and after a tap. */
    private fun regrab(
        mouse: Boolean,
        list: Boolean,
    ): Triple<Float, List<Float>, Float> {
        var out: Triple<Float, List<Float>, Float>? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(false, {}, Modifier.fillMaxSize().testTag("p")) {
                            if (list) {
                                LazyColumn(
                                    Modifier.fillMaxSize().testTag("content"),
                                ) { items(40) { BasicText("Row $it", Modifier.height(48.dp)) } }
                            } else {
                                Box(Modifier.fillMaxSize().testTag("content"))
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")
            if (mouse) p.performMouseInput { moveTo(Offset(195f, 100f)) }

            fun top() = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value

            // The mouse is put down where it stands: a move to elsewhere first would take a frame of its own.
            fun pressAt() =
                if (mouse) {
                    p.performMouseInput { press() }
                } else {
                    p.performTouchInput { down(Offset(195f, 100f)) }
                }

            fun step() =
                if (mouse) {
                    p.performMouseInput {
                        moveBy(Offset(0f, 4f))
                    }
                } else {
                    p.performTouchInput { moveBy(Offset(0f, 4f)) }
                }

            fun lift() = if (mouse) p.performMouseInput { release() } else p.performTouchInput { up() }
            pressAt()
            mainClock.advanceTimeBy(16)
            repeat(20) {
                step()
                mainClock.advanceTimeBy(16)
            }
            lift()
            mainClock.advanceTimeBy(64)
            val grabbed = top()
            pressAt()
            val tops = mutableListOf<Float>()
            repeat(8) {
                mainClock.advanceTimeBy(16)
                tops += top()
                step()
            }
            lift()
            mainClock.advanceTimeBy(64)
            // Put down and lifted without a pull, it goes on back.
            pressAt()
            mainClock.advanceTimeBy(48)
            lift()
            mainClock.advanceTimeBy(400)
            out = Triple(grabbed, tops, top())
        }
        return assertNotNull(out)
    }

    @Test
    fun `put down on the content going back holds it, and the pull takes it from there`() {
        for (mouse in listOf(false, true)) {
            for (list in listOf(false, true)) {
                if (mouse && list) continue
                val (grabbed, tops, after) = regrab(mouse, list)
                val case =
                    if (mouse) {
                        "mouse"
                    } else if (list) {
                        "finger on a list"
                    } else {
                        "finger"
                    }
                assertTrue(grabbed > 10f, "$case: grabbed on the way back at $grabbed")
                var last = grabbed
                for (t in tops) {
                    assertTrue(
                        t >= last - 0.5f,
                        "$case: the content went up under the held pointer, $last to $t in $tops",
                    )
                    last = t
                }
                assertTrue(tops.last() > grabbed, "$case: the pull took it from $grabbed: $tops")
                assertEquals(0f, after, 0.5f, "$case: a tap while it goes back lets it go on")
            }
        }
    }

    @Test
    fun `a refresh that starts or ends on the way takes the content from where it stands`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var refreshing by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize().testTag("p")) {
                            Box(Modifier.fillMaxSize().testTag("content"))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")

            fun top() = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value

            fun frames(n: Int) =
                List(n) {
                    mainClock.advanceTimeBy(16)
                    top()
                }
            // A short pull let go; on its way back the app starts a refresh (as F5 would): the content turns down to 48.
            p.performTouchInput { down(Offset(195f, 100f)) }
            mainClock.advanceTimeBy(16)
            repeat(20) {
                p.performTouchInput { moveBy(Offset(0f, 4f)) }
                mainClock.advanceTimeBy(16)
            }
            p.performTouchInput { up() }
            mainClock.advanceTimeBy(48)
            refreshing = true
            val down = frames(24)
            down.zipWithNext().forEach { (a, b) ->
                assertTrue(b >= a - 0.5f, "turning down to 48 it went up, $a to $b in $down")
            }
            assertEquals(48f, down.last(), 0.5f)
            // Held by a finger that has not pulled yet, the refresh ends and the content starts back; the pull then
            // takes it where it is.
            p.performTouchInput { down(Offset(195f, 100f)) }
            mainClock.advanceTimeBy(16)
            refreshing = false
            mainClock.advanceTimeBy(32)
            val pulled = mutableListOf<Float>()
            repeat(10) {
                p.performTouchInput { moveBy(Offset(0f, 6f)) }
                mainClock.advanceTimeBy(16)
                pulled += top()
            }
            p.performTouchInput { up() }
            // Past the slop every step pulls down; none goes up.
            assertTrue(pulled.last() > 30f, "the pull took it on the way back: $pulled")
            pulled.drop(4).zipWithNext().forEach { (a, b) ->
                assertTrue(b >= a - 0.5f, "pulled, it went up, $a to $b in $pulled")
            }
        }

    @Test
    fun `a mouse's drag pulls a list at its top, not a list scrolled down`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var refreshing by mutableStateOf(false)
            var refreshed = 0
            var list: LazyListState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(refreshing, {
                            refreshed++
                            refreshing = true
                        }, Modifier.fillMaxSize().testTag("p")) {
                            val state = rememberLazyListState()
                            list = state
                            LazyColumn(
                                Modifier.fillMaxSize().testTag("content"),
                                state,
                            ) { items(40) { BasicText("Row $it", Modifier.height(48.dp)) } }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")

            fun top() = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value

            fun mouseDrag(): Float {
                var most = 0f
                p.performMouseInput {
                    moveTo(Offset(195f, 100f))
                    press()
                }
                mainClock.advanceTimeBy(16)
                repeat(40) {
                    p.performMouseInput { moveBy(Offset(0f, 4f)) }
                    mainClock.advanceTimeBy(16)
                    most = maxOf(most, top())
                }
                p.performMouseInput { release() }
                mainClock.advanceTimeBy(400)
                return most
            }
            // At its top, the control: the drag pulls and refreshes.
            assertTrue(mouseDrag() > 56f)
            assertEquals(1, refreshed)
            refreshing = false
            mainClock.advanceTimeBy(400)
            // A finger scrolls the list down; the mouse's drag then moves nothing and refreshes nothing.
            p.performMouseInput { exit() }
            p.performTouchInput {
                down(Offset(195f, 500f))
                repeat(30) { moveBy(Offset(0f, -8f)) }
                up()
            }
            mainClock.advanceTimeBy(2000)
            val state = assertNotNull(list)

            fun at() = state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset
            val scrolled = at()
            assertTrue(scrolled != 0 to 0, "the list is scrolled: $scrolled")
            assertEquals(0f, mouseDrag(), 0.5f, "the list is not at its top: no pull")
            assertEquals(1, refreshed)
            assertEquals(scrolled, at(), "the list stays where it was")
            // The wheel takes it back to its top, and past it: the mouse's drag pulls again.
            repeat(30) {
                p.performMouseInput {
                    moveTo(Offset(195f, 300f))
                    scroll(-10f)
                }
                mainClock.advanceTimeBy(100)
            }
            assertEquals(0 to 0, at(), "the wheel took the list to its top")
            assertEquals(0f, top(), 0.5f, "the wheel does not pull")
            assertTrue(mouseDrag() > 56f, "at its top again, the drag pulls")
            assertEquals(2, refreshed)
        }

    /** One frame of the arc read from what is drawn: the pull in dp, the accent's share of the ring, the gap's angle. */
    private class ArcFrame(
        val pull: Float,
        val share: Float,
        val gap: Double?,
    )

    @Test
    fun `the arc keeps on across the refresh's start and end`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var refreshing by mutableStateOf(false)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        FieldPullToRefresh(refreshing, { refreshing = true }, Modifier.fillMaxSize().testTag("p")) {
                            Box(Modifier.fillMaxSize().testTag("content"))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val p = onNodeWithTag("p")
            val d = density.density

            fun frame(): ArcFrame {
                val pull = onNodeWithTag("content").getUnclippedBoundsInRoot().top.value
                val img = p.captureToImage().toPixelMap()
                val cx = img.width / 2f
                val cy = pull / 2f * d
                val n = 120
                var on = 0
                var sx = 0.0
                var sy = 0.0
                for (k in 0 until n) {
                    val a = Math.toRadians(k * 360.0 / n - 90.0)
                    val x = (cx + 9f * d * cos(a)).toInt()
                    val y = (cy + 9f * d * sin(a)).toInt()
                    val c = if (y in 0 until img.height) img[x, y] else continue
                    if (maxOf(c.red, c.green, c.blue) - minOf(c.red, c.green, c.blue) > 0.27f) {
                        on++
                    } else {
                        sx += cos(a)
                        sy += sin(a)
                    }
                }
                val gap = if (on in 1 until n) (Math.toDegrees(atan2(sy, sx)) + 450.0) % 360.0 else null
                return ArcFrame(pull, on.toFloat() / n, gap)
            }

            fun frames(count: Int) =
                List(count) {
                    mainClock.advanceTimeBy(16)
                    frame()
                }
            p.performTouchInput { down(Offset(195f, 100f)) }
            mainClock.advanceTimeBy(16)
            repeat(40) {
                p.performTouchInput { moveBy(Offset(0f, 4f)) }
                mainClock.advanceTimeBy(16)
            }
            val armed = frame()
            assertEquals(1f, armed.share, "armed, the ring is whole at ${armed.pull}")
            p.performTouchInput { up() }
            val start = listOf(armed) + frames(30)
            assertTrue(refreshing)
            assertTrue(start.last().share < 0.9f, "refreshing, the arc is 0.8 of a turn: ${start.last().share}")
            // Half a pulse period after the release, the spin stands across from the top; the refresh ends there.
            mainClock.advanceTimeBy(FieldTokens.Medium.PULSE_PERIOD_MS.toLong() / 2 - 16L * start.size)
            val before = frame()
            refreshing = false
            val end = listOf(before) + frames(24)
            assertEquals(0f, end.last().pull, 0.5f)
            // Read where the whole ring stands inside the box.
            val pairs = start.zipWithNext() + end.zipWithNext()
            for ((a, b) in pairs.filter { (a, b) -> minOf(a.pull, b.pull) >= 24f }) {
                if (abs(b.pull - a.pull) < 1f) {
                    assertTrue(
                        abs(b.share - a.share) <= 0.04f,
                        "the arc went from ${a.share} to ${b.share} in a frame at ${a.pull} to ${b.pull} dp",
                    )
                }
                if (a.gap != null && b.gap != null) {
                    // Where the arc starts: the gap's far end, which stays put as the arc shrinks from its tail.
                    val from = a.gap + (1 - a.share) * 180.0
                    val to = b.gap + (1 - b.share) * 180.0
                    val turn = abs(((to - from + 540.0) % 360.0) - 180.0)
                    assertTrue(
                        turn <= 20.0,
                        "the arc's start turned ${turn.toInt()}° in a frame at ${a.pull} to ${b.pull} dp",
                    )
                }
            }
        }

    @Test
    fun `an app that never reports the refresh gets its content back`() {
        for (mouse in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var refreshed = 0
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(390.dp, 600.dp)) {
                            // A refresh done at once: `refreshing` never turns true.
                            FieldPullToRefresh(false, { refreshed++ }, Modifier.fillMaxSize().testTag("p")) {
                                Box(Modifier.fillMaxSize().testTag("content"))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(32)
                val p = onNodeWithTag("p")
                if (mouse) {
                    p.performMouseInput {
                        moveTo(Offset(195f, 100f))
                        press()
                    }
                } else {
                    p.performTouchInput { down(Offset(195f, 100f)) }
                }
                mainClock.advanceTimeBy(16)
                repeat(40) {
                    if (mouse) {
                        p.performMouseInput {
                            moveBy(
                                Offset(0f, 4f),
                            )
                        }
                    } else {
                        p.performTouchInput { moveBy(Offset(0f, 4f)) }
                    }
                    mainClock.advanceTimeBy(16)
                }
                if (mouse) p.performMouseInput { release() } else p.performTouchInput { up() }
                mainClock.advanceTimeBy(800)
                assertEquals(1, refreshed)
                assertEquals(
                    0f,
                    onNodeWithTag("content").getUnclippedBoundsInRoot().top.value,
                    0.5f,
                    "mouse $mouse: back",
                )
            }
        }
    }

    @Test
    fun `F5 and the screen reader's action refresh`() =
        runComposeUiTest {
            var refreshed = 0
            setContent {
                FieldTheme {
                    FieldPullToRefresh(false, { refreshed++ }, Modifier.size(300.dp).testTag("p")) {
                        FieldButton("Retry", {}, Modifier.testTag("button"))
                    }
                }
            }
            onNodeWithTag("p").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            onNodeWithTag("p").performSemanticsActionCustom()
            assertEquals(1, refreshed)
            onNodeWithTag("button").requestFocus()
            onNodeWithTag("button").performKeyInput { pressKey(Key.F5) }
            assertEquals(2, refreshed)
        }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performSemanticsActionCustom() {
        val action =
            fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .single()
        assertEquals("Refresh", action.label)
        val _ = action.action()
    }
}
