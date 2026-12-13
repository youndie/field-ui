package io.github.youndie.field.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-89: how the carousel moves between a gesture and the item it rests on, frame by frame. */
@OptIn(ExperimentalTestApi::class)
class FieldCarouselMotionTest {
    /** The items drawn, by place: (x, width) of every block 120 tall. */
    private fun drawn(host: FieldHostState): List<Pair<Double, Double>> =
        host.registered
            .filter { abs(it.h - 120.0) < 0.5 }
            .sortedBy { it.x }
            .map { it.x to it.w }

    /** An item stands at the start, 200 wide: the row rests on an item. */
    private fun onItem(row: List<Pair<Double, Double>>): Boolean =
        row.any {
            abs(it.first) < 0.5 &&
                abs(it.second - 200.0) < 0.5
        }

    private fun ComposeUiTest.carousel(
        reduced: Boolean = false,
        count: Int = 6,
        onClick: ((Int) -> Unit)? = null,
    ): () -> FieldHostState {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme(reducedMotion = reduced) {
                FieldHost(Modifier.size(720.dp, 160.dp)) {
                    state = LocalFieldHost.current
                    FieldCarousel(count, Modifier.width(720.dp).testTag("c"), label = { "Item $it" }, onClick = onClick)
                }
            }
        }
        mainClock.advanceTimeBy(64)
        return { assertNotNull(state) }
    }

    /** A finger's drag, one move a frame, and the frames from its letting go until the row has rested 160 ms. */
    private fun ComposeUiTest.letGo(
        host: () -> FieldHostState,
        dx: Float,
        moves: Int,
    ): List<List<Pair<Double, Double>>> {
        onNodeWithTag("c").performTouchInput { down(Offset(300f, 60f)) }
        mainClock.advanceTimeBy(16)
        repeat(moves) {
            onNodeWithTag("c").performTouchInput { moveBy(Offset(dx, 0f)) }
            mainClock.advanceTimeBy(16)
        }
        val frames = mutableListOf(drawn(host()))
        onNodeWithTag("c").performTouchInput { up() }
        repeat(120) {
            mainClock.advanceTimeBy(16)
            frames += drawn(host())
        }
        return frames
    }

    @Test
    fun `a let-go row glides to its item without standing still on the way`() {
        // A flick, a slow drag past half an item, a short one back, a slow one the other way.
        for ((dx, moves) in listOf(-40f to 8, -5f to 30, -5f to 12, 5f to 12)) {
            runComposeUiTest {
                val host = carousel()
                if (dx > 0) letGo(host, -40f, 8)
                val frames = letGo(host, dx, moves)
                val start = frames.indexOfFirst { it != frames[0] }
                val rest =
                    (start until frames.size - 10).firstOrNull { i ->
                        onItem(frames[i]) &&
                            (i..i + 10).all { frames[it] == frames[i] }
                    }
                assertTrue(
                    start in 0..2,
                    "drag $dx × $moves: the row moves within two frames of letting go, first at $start",
                )
                assertNotNull(rest, "drag $dx × $moves: the row comes to rest on an item: ${frames.last()}")
                val still = (start + 1..rest).filter { frames[it] == frames[it - 1] }
                assertEquals(
                    emptyList(),
                    still,
                    "drag $dx × $moves: frames standing still between letting go (frame $start) and resting on an item (frame $rest)",
                )
                assertTrue(rest * 16 <= 640, "drag $dx × $moves: rests on an item ${rest * 16} ms after letting go")
            }
        }
    }

    @Test
    fun `under reduced motion a let-go row is on its item at once`() {
        for ((dx, moves) in listOf(-40f to 8, -5f to 30)) {
            runComposeUiTest {
                val host = carousel(reduced = true)
                val frames = letGo(host, dx, moves)
                val first = frames.indexOfFirst { it != frames[0] }
                assertTrue(first in 1..2, "drag $dx × $moves: moves in the first frames, at $first")
                assertTrue(
                    onItem(frames[first]),
                    "drag $dx × $moves: on an item in the frame it moves: ${frames[first]}",
                )
                assertTrue(frames.drop(first).all { it == frames[first] }, "drag $dx × $moves: and stays there")
            }
        }
    }

    /** Where «Item 2» starts: it stays in the row through these gestures. */
    private fun ComposeUiTest.item2(): Float =
        onNodeWithContentDescription("Item 2").fetchSemanticsNode().boundsInRoot.left

    @Test
    fun `a finger takes a settling row at once and it follows the finger`() {
        // A row settling after a mouse drag, and one an arrow key is bringing an item to the start; a finger drags right.
        for (cause in listOf("mouse", "tab")) {
            runComposeUiTest {
                val host = carousel(onClick = {})
                if (cause == "mouse") {
                    onNodeWithTag("c").performMouseInput {
                        moveTo(Offset(300f, 60f))
                        press()
                        repeat(24) { moveBy(Offset(-5f, 0f)) }
                        release()
                    }
                    mainClock.advanceTimeBy(48)
                    onNodeWithTag("c").performMouseInput { exit() }
                } else {
                    onNodeWithTag("c").performKeyInput { pressKey(Key.Tab) }
                    mainClock.advanceTimeBy(64)
                    onNodeWithTag("c").performKeyInput { pressKey(Key.DirectionRight) }
                    // The arrow's item takes the focus a frame later, and its settle starts from there.
                    mainClock.advanceTimeBy(96)
                }
                val _ = host()
                var before = item2()
                onNodeWithTag("c").performTouchInput { down(Offset(400f, 60f)) }
                val steps = mutableListOf<Float>()
                repeat(14) {
                    mainClock.advanceTimeBy(16)
                    val now = item2()
                    steps += now - before
                    before = now
                    onNodeWithTag("c").performTouchInput { moveBy(Offset(5f, 0f)) }
                }
                onNodeWithTag("c").performTouchInput { up() }
                assertTrue(
                    steps.all { it > -0.5f },
                    "$cause: the row moves against a finger dragging right: ${steps.map { "%.1f".format(it) }}",
                )
                assertTrue(steps.sum() > 20f, "$cause: and follows it: ${steps.map { "%.1f".format(it) }}")
            }
        }
    }

    /** The item standing at the start, by its label, once the row has come to rest (or every item's place). */
    private fun ComposeUiTest.atStart(): String {
        val places =
            (0 until 6).flatMap { i ->
                onAllNodes(hasContentDescription("Item $i")).fetchSemanticsNodes().map { "Item $i" to it.boundsInRoot }
            }
        return places.singleOrNull { (_, b) -> abs(b.left) < 0.5f && abs(b.width - 200f) < 0.5f }?.first
            ?: places.joinToString { (n, b) -> "$n@${b.left}/${b.width}" }
    }

    /** [ms] of frames, each drawn: a wheel's scroll ends on a drawn frame, as in a window. */
    private fun ComposeUiTest.render(ms: Int) =
        repeat(ms / 16) {
            mainClock.advanceTimeBy(16)
            onNodeWithTag("c").captureToImage()
        }

    @Test
    fun `a wheel's turn ends on the next item the way it turned`() =
        runComposeUiTest {
            carousel()

            fun wheel(units: Float) {
                onNodeWithTag("c").performMouseInput {
                    moveTo(Offset(300f, 60f))
                    scroll(units, ScrollWheel.Horizontal)
                }
                render(64)
                // The desktop's wheel ends its scroll by a timeout in real time, not on the test's clock.
                Thread.sleep(300)
            }
            // One notch each way: a step each.
            wheel(1f)
            // A step takes one settle, `field.merge`, from the wheel's end.
            render(320)
            assertEquals("Item 1", atStart(), "one notch on, in a settle")
            wheel(1f)
            render(800)
            assertEquals("Item 2", atStart(), "another")
            wheel(-1f)
            render(800)
            assertEquals("Item 1", atStart(), "one back")
            // Two turns 150 ms apart, the second while the first one's settle runs: one item on from each turn's end.
            wheel(3f)
            render(150)
            wheel(3f)
            render(800)
            assertEquals("Item 3", atStart(), "two turns")
            // And one back.
            wheel(-3f)
            render(800)
            assertEquals("Item 2", atStart(), "back")
            // A finger's short drag still comes back: it has a letting go, and settles on the nearest.
            onNodeWithTag("c").performTouchInput {
                down(Offset(300f, 60f))
                repeat(12) { moveBy(Offset(-5f, 0f)) }
                up()
            }
            render(800)
            assertEquals("Item 2", atStart(), "a finger's short drag")
            assertEquals(2f, carouselStepTarget(1.02f, 1f, 1f), "a notch on")
            assertEquals(1f, carouselStepTarget(1.98f, 2f, 2f), "a notch back")
            assertEquals(3f, carouselStepTarget(1.6f, 1.5f, 2f), "a notch while a glide heads to 2")
            assertEquals(4f, carouselStepTarget(3.4f, 1f, 1f), "a long spin")
            assertEquals(2f, carouselStepTarget(1.6f, 1.6f, 1.6f), "no move: the nearest")
        }

    /** The label of the focused item. */
    private fun ComposeUiTest.focused(): String =
        onNode(isFocused()).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    /** Presses [k] on the row and lets [ms] pass. */
    private fun ComposeUiTest.press(
        k: Key,
        ms: Long = 400,
        shift: Boolean = false,
    ) {
        onNodeWithTag("c").performKeyInput { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(k) } else pressKey(k) }
        mainClock.advanceTimeBy(ms)
    }

    @Test
    fun `the arrows reach the items past either edge of the row`() =
        runComposeUiTest {
            carousel(onClick = {})
            press(Key.Tab)
            repeat(2) { press(Key.DirectionRight) }
            assertEquals("Item 2", focused())
            assertEquals("Item 2", atStart())
            // Items 0 and 1 have gone past the start; Left goes back to each, and each comes back to the start.
            press(Key.DirectionLeft)
            assertEquals("Item 1", focused(), "Left from the item at the start")
            assertEquals("Item 1", atStart())
            press(Key.DirectionLeft)
            assertEquals("Item 0", focused())
            assertEquals("Item 0", atStart())
        }

    /**
     * The designer's 33 (B-104): the row is one Tab stop, the arrows inside it. Every item was a Tab stop, so Tab took
     * as many presses as the row had items to pass it, and the arrows did nothing.
     */
    @Test
    fun `the row is one Tab stop and the arrows move the focus inside it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(720.dp, 220.dp)) {
                        Column {
                            Box(Modifier.size(40.dp, 20.dp).testTag("before").focusable())
                            FieldCarousel(6, Modifier.width(720.dp).testTag("c"), label = { "Item $it" }, onClick = {})
                            Box(Modifier.size(40.dp, 20.dp).testTag("after").focusable())
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            onNodeWithTag("before").requestFocus()
            mainClock.advanceTimeBy(64)

            fun focusedName(): String =
                onNode(isFocused()).fetchSemanticsNode().config.let {
                    it.getOrNull(SemanticsProperties.ContentDescription)?.single()
                        ?: it[SemanticsProperties.TestTag]
                }
            press(Key.Tab)
            assertEquals("Item 0", focusedName(), "Tab enters the row on the item at the start")
            press(Key.Tab)
            assertEquals("after", focusedName(), "and the next Tab leaves it")
            press(Key.Tab, shift = true)
            assertEquals("Item 0", focusedName(), "Shift+Tab comes back to the same item")
            press(Key.DirectionLeft)
            assertEquals("Item 0", focusedName(), "Left at the first item stays")
            repeat(3) { press(Key.DirectionRight) }
            assertEquals("Item 3", focusedName(), "Right moves the focus an item at a time")
            assertEquals("Item 3", atStart(), "and brings it to the start")
            press(Key.Tab, shift = true)
            assertEquals("before", focusedName(), "Shift+Tab leaves the row in one press")
            press(Key.Tab)
            assertEquals("Item 3", focusedName(), "Tab comes back to the item at the start")
            repeat(4) { press(Key.DirectionRight) }
            assertEquals("Item 5", focusedName(), "Right at the last item stays")
            press(Key.Tab)
            assertEquals("after", focusedName())
            // The reader still reaches every item the row composes, each a button with its label.
            for (n in onAllNodes(hasContentDescription("Item", substring = true)).fetchSemanticsNodes()) {
                assertNotNull(n.config.getOrNull(SemanticsActions.OnClick), "${n.config} is a button for the reader")
            }
        }

    @Test
    fun `an item the arrows bring back from past the edge wears the ring`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var focus = Color.Unspecified
            setContent {
                FieldTheme {
                    focus = FieldTheme.colors.focus
                    FieldHost(Modifier.size(768.dp, 168.dp).testTag("host")) {
                        Box(Modifier.padding(24.dp)) {
                            FieldCarousel(6, Modifier.width(720.dp).testTag("c"), label = { "Item $it" }, onClick = {})
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)

            fun ringAbove(): Int {
                // The ring's top edge stands 3 to 5 dp above the item at the start (x 24…224, y 24).
                val px = onNodeWithTag("host").captureToImage().toPixelMap()
                return (60 until 190).count { x -> (18..22).any { y -> px[x, y] == focus } }
            }
            press(Key.Tab)
            repeat(2) { press(Key.DirectionRight) }
            assertTrue(ringAbove() > 100, "Right: the ring round the item at the start, ${ringAbove()} px")
            press(Key.DirectionLeft)
            assertEquals("Item 1", focused())
            assertTrue(ringAbove() > 100, "Left: the ring round the item come back, ${ringAbove()} px")
        }

    @Test
    fun `an arrow pressed faster than the row moves reaches the item past its end`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 160.dp)) {
                        FieldCarousel(6, Modifier.width(300.dp).testTag("c"), label = { "Item $it" }, onClick = {})
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            // At rest the row of 300 shows items 0 and 1; item 2 stands past its end.
            press(Key.Tab, 16)
            repeat(2) { press(Key.DirectionRight, 16) }
            assertEquals("Item 2", focused())
            mainClock.advanceTimeBy(600)
            assertEquals("Item 2", atStart())
        }

    /** Every composed item's place by its label: index → left in dp. */
    private fun ComposeUiTest.places(): Map<Int, Float> =
        (0 until 6)
            .mapNotNull { i ->
                onAllNodes(hasContentDescription("Item $i")).fetchSemanticsNodes().firstOrNull()?.let {
                    i to it.boundsInRoot.left / density.density
                }
            }.toMap()

    /**
     * The designer's 7 (B-104): the carousel's glide lands without overshoot. Let-gos of every speed, both ways, by a
     * real touch: the item the row comes to rest on reaches the start from one side and never passes it.
     */
    @Test
    fun `a let-go row lands on its item without passing it`() {
        val cases =
            listOf(-6f, -12f, -16f, -20f, -30f, -40f, -60f, 8f, 16f, 30f, 60f).flatMap { dx ->
                listOf(4, 8, 14).map {
                    dx to
                        it
                }
            }
        val seen = mutableListOf<String>()
        for ((dx, moves) in cases) {
            runComposeUiTest {
                carousel()
                if (dx > 0) {
                    // From the far items for the drags back.
                    onNodeWithTag("c").performTouchInput {
                        down(Offset(600f, 60f))
                        repeat(30) { moveBy(Offset(-20f, 0f)) }
                        up()
                    }
                    mainClock.advanceTimeBy(1500)
                }
                onNodeWithTag("c").performTouchInput { down(Offset(if (dx < 0) 600f else 100f, 60f)) }
                mainClock.advanceTimeBy(16)
                repeat(moves) {
                    onNodeWithTag("c").performTouchInput { moveBy(Offset(dx, 0f)) }
                    mainClock.advanceTimeBy(16)
                }
                onNodeWithTag("c").performTouchInput { up() }
                val track =
                    List(60) {
                        mainClock.advanceTimeBy(16)
                        places()
                    }
                val rest =
                    track
                        .last()
                        .entries
                        .single { abs(it.value) < 0.5f }
                        .key
                val xs = track.mapNotNull { it[rest] }
                seen += "drag $dx × $moves → Item $rest: ${xs.take(30).map { "%.1f".format(it) }}"
                assertTrue(
                    xs.none { it < -0.5f } || xs.none { it > 0.5f },
                    "drag $dx × $moves: Item $rest passes the start and comes back: ${xs.map { "%.1f".format(it) }}",
                )
            }
        }
        // Not all of them rest where they were let go.
        assertTrue(seen.map { it.substringAfter("→ ").substringBefore(":") }.toSet().size >= 4, seen.joinToString("\n"))
    }

    @Test
    fun `a glide leaves at the let-go's speed and comes to rest on its item`() {
        for ((from, to, v) in listOf(
            Triple(0.3f, 1f, 4f),
            Triple(0.3f, 0f, 0f),
            Triple(1.6f, 4f, 9f),
            Triple(0.45f, 0f, 1f),
            // Fast and near its item: the start's slope is held, or the glide would pass the item and come back (B-104).
            Triple(0.9f, 1f, 6f),
            Triple(2.2f, 2f, -5f),
        )) {
            val ms = carouselGlideMs(from, to, v)
            assertTrue(ms in 200..600, "$from → $to at $v: $ms ms")
            val path = (0..ms).map { carouselGlide(from, to, v, ms, it / ms.toFloat()) }
            assertEquals(from, path.first(), 1e-6f)
            assertEquals(to, path.last(), 1e-6f)
            val steps = path.zipWithNext { a, b -> b - a }
            assertTrue(steps.all { abs(it) < 0.02f }, "$from → $to at $v: no step of 0.02 item in a millisecond")
            if (sign(v) == sign(to - from) || v == 0f) {
                assertTrue(
                    path.all { it in minOf(from, to) - 1e-5f..maxOf(from, to) + 1e-5f },
                    "$from → $to at $v: no overshoot",
                )
            }
            // It leaves at the speed it was let go at, as long as that does not overshoot.
            val leave = (path[1] - path[0]) * 1000f
            if (v != 0f &&
                sign(v) == sign(to - from) &&
                abs(v) * ms / 1000f <= 3 * abs(to - from)
            ) {
                assertEquals(v, leave, abs(v) * 0.05f, "$from → $to: leaves at $leave")
            }
        }
    }

    private fun sign(x: Float) = kotlin.math.sign(x)
}
