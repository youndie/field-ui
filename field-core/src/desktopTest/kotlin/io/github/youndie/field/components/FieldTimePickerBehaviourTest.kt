package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-43: the drums turn by drag, wheel and keys, wrap, and settle; the block is 328 × 288. */
@OptIn(ExperimentalTestApi::class)
class FieldTimePickerBehaviourTest {
    @Test
    fun `a drag turns a drum a value every 60 dp and it settles in a block of 328 x 288`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(10)
            var minute by mutableIntStateOf(30)
            var confirmed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, { confirmed++ }, {}, Modifier.testTag("picker"))
                    }
                }
            }
            val d = density.density
            val picker = onNodeWithTag("picker").fetchSemanticsNode().boundsInWindow
            assertEquals(328 * d, picker.width, 0.5f)
            assertEquals(288 * d, picker.height, 0.5f)
            val drum = onNodeWithContentDescription("Hours").fetchSemanticsNode().boundsInWindow
            assertEquals(picker.left + 70 * d, drum.left, 0.5f)
            assertEquals(80 * d, drum.width, 0.5f)
            assertEquals(160 * d, drum.height, 0.5f)
            // Up by 70 dp: past half a step once, the next value, 10 dp short of resting; held still, then let go, so
            // that no speed carries it on (B-106).
            onNodeWithContentDescription("Hours").performTouchInput {
                down(center)
                moveBy(Offset(0f, -20f * d))
                moveBy(Offset(0f, -50f * d))
                advanceEventTime(200)
                up()
            }
            waitForIdle()
            assertEquals(11, hour)
            // Down by 130 dp less the touch slop's 18: two values back, in one move.
            onNodeWithContentDescription("Hours").performTouchInput {
                down(center)
                moveBy(Offset(0f, 20f * d))
                moveBy(Offset(0f, 110f * d))
                advanceEventTime(200)
                up()
            }
            waitForIdle()
            assertEquals(9, hour)
            mainClock.advanceTimeBy(400)
            onNodeWithText("09").assertExists()
            onNodeWithContentDescription(
                "Minutes",
            ).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "30"))
            onNodeWithText("OK").performClick()
            assertEquals(1, confirmed)
        }

    @Test
    fun `the wheel and the keys turn a drum by one, and the values wrap`() =
        runComposeUiTest {
            var hour by mutableIntStateOf(23)
            var minute by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, {}, {})
                    }
                }
            }
            onNodeWithContentDescription("Hours").performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            assertEquals(0, hour, "23 wraps to 0")
            waitForIdle()
            onNodeWithText("23").assertExists()
            onNodeWithText("-1").assertDoesNotExist()
            onNodeWithContentDescription("Hours").performMouseInput {
                moveTo(center)
                scroll(-1f)
            }
            assertEquals(23, hour)
            onNodeWithContentDescription("Minutes").requestFocus()
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionUp) }
            assertEquals(59, minute, "Up turns to the value above, 0 wrapping to 59")
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithContentDescription("Minutes").performKeyInput { pressKey(Key.DirectionDown) }
            assertEquals(1, minute)
            assertEquals(23, hour, "the minutes do not move the hours")
        }

    @Test
    fun `a drag wakes the medium every 14 dp and the drum settles on its value`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var hour by mutableIntStateOf(10)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldTimePicker(hour, 30, { h, _ -> hour = h }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val drum = onNodeWithContentDescription("Hours")
            val seen = HashSet<Pair<Double, Double>>()
            drum.performTouchInput { down(center) }
            mainClock.advanceTimeBy(16)
            repeat(45) {
                drum.performTouchInput { moveBy(Offset(0f, 4f)) }
                mainClock.advanceTimeBy(16)
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .forEach { seen += it.x to it.t0 }
            }
            drum.performTouchInput { up() }
            assertTrue(seen.size in 10..13, "a wake every 14 dp of 180 less the slop: ${seen.size}")
            assertEquals(7, hour, "162 dp down: three values back")
            mainClock.advanceTimeBy(400)
            val box = drum.fetchSemanticsNode().boundsInWindow
            val value = onNodeWithText("07").fetchSemanticsNode().boundsInWindow
            assertEquals(box.top + 80 * density.density, value.center.y, 0.5f, "settled between the lines")
        }

    /** The font size a label of the drums is laid out at, in sp. */
    private fun ComposeUiTest.sizeOf(text: String): Float {
        val node = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val out = mutableListOf<TextLayoutResult>()
        val _ = node.config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out[0]
            .layoutInput.style.fontSize.value
    }

    @Test
    fun `across the half step the value hands its size to its neighbour without a jump (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var hour by mutableIntStateOf(10)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, 30, { h, _ -> hour = h }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val drum = onNodeWithContentDescription("Hours")
            assertEquals(40f, sizeOf("10"), 0.01f)
            assertEquals(22f, sizeOf("11"), 0.01f)
            val d = density.density
            drum.performTouchInput { down(center) }
            var last = sizeOf("10") to sizeOf("11")
            var largest = 0f
            // Up 2 dp a frame for 80 dp: past the slop and through the half step, where the value turns.
            repeat(40) {
                drum.performTouchInput { moveBy(Offset(0f, -2f * d)) }
                mainClock.advanceTimeBy(16)
                val now = sizeOf("10") to sizeOf("11")
                largest = maxOf(largest, abs(now.first - last.first), abs(now.second - last.second))
                last = now
            }
            drum.performTouchInput { up() }
            assertEquals(11, hour, "the drag passed the half step")
            assertTrue(largest < 3f, "the largest change of a label's size in a frame of 2 dp: $largest sp")
            mainClock.advanceTimeBy(400)
            assertEquals(40f, sizeOf("11"), 0.01f, "at rest the value is 40 again")
            assertEquals(22f, sizeOf("10"), 0.01f, "and its neighbour 22")
        }

    /** The centre of a drum's label, in dp from the root's top: unclipped, as the drum clips its labels. */
    private fun ComposeUiTest.centreOf(text: String): Float {
        val node = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        return (node.positionInRoot.y + node.size.height / 2f) / density.density
    }

    @Test
    fun `a press on a settling drum catches it, and a drag moves it from there (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var hour by mutableIntStateOf(10)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(hour, 30, { h, _ -> hour = h }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val d = density.density
            val drum = onNodeWithContentDescription("Hours")
            val rest = centreOf("10")
            // Down 40 dp less the slop's 18: 22 dp off, short of the half step, held still and let go (B-106).
            drum.performTouchInput {
                down(center)
                moveBy(Offset(0f, 20f * d))
                moveBy(Offset(0f, 20f * d))
                advanceEventTime(200)
                up()
            }
            mainClock.advanceTimeBy(48)
            val settling = centreOf("10") - rest
            assertTrue(settling in 4f..21f, "48 ms into the settle, still off its rest: $settling dp")
            drum.performTouchInput { down(center) }
            mainClock.advanceTimeBy(16)
            val caught = centreOf("10")
            mainClock.advanceTimeBy(300)
            assertEquals(caught, centreOf("10"), 0.5f, "held by the finger, the drum stays where it was caught")
            repeat(5) {
                drum.performTouchInput { moveBy(Offset(0f, -2f * d)) }
                mainClock.advanceTimeBy(16)
            }
            assertEquals(caught - 10f, centreOf("10"), 1f, "and follows the finger from there, 10 dp up")
            drum.performTouchInput { up() }
            mainClock.advanceTimeBy(400)
            assertEquals(rest, centreOf("10"), 0.5f, "let go, it settles on its value")
            assertEquals(10, hour)
        }

    @Test
    fun `a trackpad's small scrolls turn a drum once a notch's worth is summed (B-89)`() =
        runComposeUiTest {
            var minute by mutableIntStateOf(30)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 600.dp)) {
                        FieldTimePicker(10, minute, { _, m -> minute = m }, {}, {})
                    }
                }
            }
            val drum = onNodeWithContentDescription("Minutes")
            repeat(12) {
                drum.performMouseInput {
                    moveTo(center)
                    scroll(0.1f)
                }
            }
            assertEquals(31, minute, "twelve scrolls of 0.1 are one notch and a little")
            drum.performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            assertEquals(32, minute, "a mouse's notch turns one value")
            drum.performMouseInput {
                moveTo(center)
                scroll(3f)
            }
            assertEquals(33, minute, "and a large one no more than one")
            for (delta in listOf(0.6f, -0.6f, -0.6f)) {
                drum.performMouseInput {
                    moveTo(center)
                    scroll(delta)
                }
            }
            assertEquals(32, minute, "a turn back starts the sum over: 0.6 down does not hold back 1.2 up")
        }

    @Test
    fun `the wheel leaves the medium's wake from the drum, the keys none (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var minute by mutableIntStateOf(30)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldTimePicker(10, minute, { _, m -> minute = m }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val drum = onNodeWithContentDescription("Minutes")

            fun wakes() = host.medium.live.filter { it.amp == 0.35 }
            drum.requestFocus()
            drum.performKeyInput { pressKey(Key.DirectionDown) }
            mainClock.advanceTimeBy(32)
            assertEquals(31, minute)
            assertTrue(wakes().isEmpty(), "a key is not a scroll: no wake")
            drum.performMouseInput {
                moveTo(center)
                scroll(1f)
            }
            mainClock.advanceTimeBy(32)
            assertEquals(32, minute)
            val wake = wakes().singleOrNull()
            assertNotNull(wake, "one wake for one notch")
            val box = drum.fetchSemanticsNode().boundsInRoot
            assertEquals(box.center.x / density.density, wake.x.toFloat(), 0.5f, "from the drum's centre")
            assertEquals(box.top / density.density + 80f, wake.y.toFloat(), 0.5f, "between its lines")
        }

    /** Where [text]'s centre stands every frame for [frames] frames after [act], in dp from [from]. */
    private fun ComposeUiTest.path(
        text: String,
        from: Float,
        frames: Int,
        act: () -> Unit,
    ): List<Float> {
        act()
        return List(frames) {
            mainClock.advanceTimeBy(16)
            centreOf(text) - from
        }
    }

    @Test
    fun `a notch of the wheel and a key roll the drum a step, at once under reduced motion (B-89)`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var minute by mutableIntStateOf(30)
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        Box(Modifier.size(600.dp, 600.dp)) {
                            FieldTimePicker(10, minute, { _, m -> minute = m }, {}, {})
                        }
                    }
                }
                mainClock.advanceTimeBy(32)
                val drum = onNodeWithContentDescription("Minutes")
                val centre = centreOf("30")
                assertEquals(60f, centreOf("31") - centre, 0.5f)
                val down =
                    path("31", centre, 20) {
                        drum.performMouseInput {
                            moveTo(center)
                            scroll(1f)
                        }
                    }
                assertEquals(31, minute)
                drum.requestFocus()
                val up = path("30", centre, 20) { drum.performKeyInput { pressKey(Key.DirectionUp) } }
                assertEquals(30, minute)
                for ((name, p) in listOf("the wheel's 31" to down, "the key's 30" to up)) {
                    val from = if (name.startsWith("the wheel")) 60f else -60f
                    assertEquals(0f, p.last(), 0.5f, "$name ends between the lines (reduced $reduced)")
                    if (reduced) {
                        assertEquals(0f, p.first(), 0.5f, "$name: under reduced motion the value is there at once")
                    } else {
                        val steps = (listOf(from) + p).zipWithNext { a, b -> abs(b - a) }
                        assertTrue(abs(p.first()) > 40f, "$name leaves from its place: ${p.first()} dp")
                        assertTrue(steps.max() < 10f, "$name rolls with no step over 10 dp a frame: $p")
                    }
                }
            }
        }
    }

    @Test
    fun `an app that takes a turn a frame late or refuses it does not move the drum a step (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var late by mutableIntStateOf(10)
            var wanted by mutableIntStateOf(10)
            setContent {
                FieldTheme {
                    Column {
                        // A view model's flow: the change comes back 20 ms, a frame, later.
                        FieldTimePicker(late, 30, { h, _ -> wanted = h }, {}, {}, Modifier.testTag("late"))
                        LaunchedEffect(wanted) {
                            delay(20)
                            late = wanted
                        }
                        // A clamp: the change never comes back.
                        FieldTimePicker(5, 40, { _, _ -> }, {}, {}, Modifier.testTag("refusing"))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val d = density.density
            for ((tag, next) in listOf("late" to "11", "refusing" to "06")) {
                val drum = onNode(hasContentDescription("Hours") and hasAnyAncestor(hasTestTag(tag)))
                val start = centreOf(next)
                drum.performTouchInput { down(center) }
                val path =
                    List(40) {
                        drum.performTouchInput { moveBy(Offset(0f, -2f * d)) }
                        mainClock.advanceTimeBy(16)
                        centreOf(next) - start
                    }
                drum.performTouchInput { up() }
                val steps = (listOf(0f) + path).zipWithNext { a, b -> abs(b - a) }
                assertTrue(steps.max() < 4f, "$tag: $next follows the finger with no jump, 2 dp a frame: $path")
                assertEquals(-62f, path.last(), 1f, "$tag: $next went up with the finger, 80 dp less the slop")
            }
            assertEquals(11, late, "the late app took the turn")
            val refusing = onNode(hasContentDescription("Hours") and hasAnyAncestor(hasTestTag("refusing")))
            val home = refusing.fetchSemanticsNode().boundsInRoot.top / d + 80f
            // Let go, the refusing app's drum rolls back to its 05 from where 05 stood, 62 dp up, not by a cut.
            val back =
                List(40) {
                    mainClock.advanceTimeBy(16)
                    centreOf("05") - home
                }
            val backSteps = (listOf(-62f) + back).zipWithNext { a, b -> abs(b - a) }
            assertTrue(backSteps.max() < 10f, "the refusing drum rolls back with no step over 10 dp a frame: $back")
            mainClock.advanceTimeBy(1_000)
            val lateDrum = onNode(hasContentDescription("Hours") and hasAnyAncestor(hasTestTag("late")))
            assertEquals(
                lateDrum.fetchSemanticsNode().boundsInRoot.top / d + 80f,
                centreOf("11"),
                0.5f,
                "the late app's drum rests on 11",
            )
            assertEquals(
                home,
                centreOf("05"),
                0.5f,
                "the refusing app's drum rolls back to its 05",
            )
        }

    @Test
    fun `a fling reaches as far as the decay carries its speed, at most half the drum round (B-106)`() {
        assertEquals(0, timePickerFlingSteps(0f, 0f, 24), "at rest with no speed it stays")
        assertEquals(0, timePickerFlingSteps(29f, 0f, 24), "no speed: the nearest value")
        assertEquals(1, timePickerFlingSteps(31f, 0f, 24))
        // 1000 dp/s carries the drum 1000 / 4.2 = 238 dp: four values.
        assertEquals(-4, timePickerFlingSteps(0f, -1000f, 24))
        assertEquals(4, timePickerFlingSteps(0f, 1000f, 60))
        // 18 dp off and 500 dp/s on: 18 + 119 = 137 dp, two values.
        assertEquals(2, timePickerFlingSteps(18f, 500f, 60))
        assertEquals(-12, timePickerFlingSteps(0f, -100_000f, 24), "the hours: at most 12")
        assertEquals(30, timePickerFlingSteps(0f, 100_000f, 60), "the minutes: at most 30")
    }

    @Test
    fun `a flung drum rolls on, slowing, waking the medium, and rests on a value without passing it (B-106)`() {
        for (way in listOf("touch", "mouse", "reduced")) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var hour by mutableIntStateOf(10)
                setContent {
                    FieldTheme(reducedMotion = way == "reduced") {
                        FieldHost(Modifier.size(600.dp, 600.dp)) {
                            state = LocalFieldHost.current
                            FieldTimePicker(hour, 30, { h, _ -> hour = h }, {}, {})
                        }
                    }
                }
                mainClock.advanceTimeBy(32)
                val host = assertNotNull(state)
                val d = density.density
                val drum = onNodeWithContentDescription("Hours")
                val home = drum.fetchSemanticsNode().boundsInRoot.top / d + 80f

                // How far the drum has rolled up, in dp: the app's value in steps of 60, less its label's place.
                fun roll() = hour * 60f - (centreOf(hour.toString().padStart(2, '0')) - home)
                val wakes = HashSet<Pair<Double, Double>>()

                fun frame(): Float {
                    mainClock.advanceTimeBy(16)
                    host.medium.live
                        .filter { it.amp == 0.35 }
                        .forEach { wakes += it.x to it.t0 }
                    return roll()
                }
                // Up 20 dp a frame for six frames, 1250 dp/s, and let go at that speed.
                if (way == "mouse") {
                    drum.performMouseInput {
                        moveTo(center)
                        press()
                    }
                } else {
                    drum.performTouchInput { down(center) }
                }
                frame()
                val drag =
                    List(6) {
                        if (way == "mouse") {
                            drum.performMouseInput { moveBy(Offset(0f, -20f * d), 0L) }
                        } else {
                            drum.performTouchInput { moveBy(Offset(0f, -20f * d), 0L) }
                        }
                        frame()
                    }
                if (way == "mouse") drum.performMouseInput { release() } else drum.performTouchInput { up() }
                val letGo = drag.last()
                val dragged = wakes.size
                val after = List(50) { frame() }
                val path = listOf(letGo) + after
                val steps = path.zipWithNext { a, b -> b - a }
                val end = after.last()
                assertEquals(0f, end % 60f, 0.5f, "$way: rests on a value: $path")
                assertEquals(end, after[after.size - 10], 0.5f, "$way: and stands there: $path")
                assertTrue(steps.all { it > -0.5f }, "$way: never rolls back past it: $steps")
                when (way) {
                    "mouse" -> {
                        assertTrue(end - letGo < 30f, "a mouse's let-go settles on the nearest value: $path")
                    }

                    "reduced" -> {
                        assertTrue(end - letGo > 120f, "under reduced motion it is flung as far: $path")
                        assertEquals(end, after.first(), 0.5f, "and is there in the first frame: $path")
                    }

                    else -> {
                        val drag1 = drag.last() - drag[drag.size - 2]
                        assertTrue(end - letGo > 120f, "flung, it rolls on two values and more: $path")
                        // It leaves at the finger's speed (from the second frame: the first holds, as the carousel's).
                        val first = steps.take(2).max()
                        assertTrue(first > 0.75f * drag1, "it leaves at the finger's $drag1 dp a frame: $steps")
                        val moving = steps.dropWhile { it < first }.takeWhile { it > 0.5f }
                        assertTrue(
                            moving.zipWithNext().all { (a, b) -> b <= a + 1.5f },
                            "and slows to its stop, within the labels' whole pixels: $moving",
                        )
                        val sent = wakes.size - dragged
                        // As a drag's: a wake once 14 dp have gone by since the last, at most one a frame.
                        var since = 0f
                        val due =
                            steps.count {
                                since += it
                                (since >= 14f).also { woke -> if (woke) since = 0f }
                            }
                        assertTrue(sent in due - 2..due + 2, "the roll wakes the medium as a drag does: $sent for $due")
                        assertTrue(steps.indexOfLast { it > 0.5f } < 40, "at rest within 640 ms: $steps")
                    }
                }
            }
        }
    }

    @Test
    fun `a tap on a neighbour value turns the drum to it, a press on a moving drum only catches it (B-106)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var hour by mutableIntStateOf(10)
            var minute by mutableIntStateOf(30)
            // Every hour the app is handed, to see a turn the drum takes back.
            val received = mutableListOf<Int>()
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldTimePicker(hour, minute, { h, m ->
                            if (h != hour) received += h
                            hour = h
                            minute = m
                        }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val d = density.density
            val drum = onNodeWithContentDescription("Hours")
            val top = drum.fetchSemanticsNode().boundsInRoot.top / d
            val home = top + 80f
            val wakes = HashSet<Pair<Double, Double>>()

            fun frames(n: Int) =
                List(n) {
                    mainClock.advanceTimeBy(16)
                    host.medium.live
                        .filter { it.amp == 0.35 }
                        .forEach { wakes += it.x to it.t0 }
                    centreOf(hour.toString().padStart(2, '0')) - home
                }

            fun tap(
                node: androidx.compose.ui.test.SemanticsNodeInteraction,
                y: Float,
            ) {
                node.performTouchInput { down(Offset(centerX, y * d)) }
                mainClock.advanceTimeBy(32)
                node.performTouchInput { up() }
            }
            // A tap on «11», below the lower line: the drum rolls it up between the lines.
            assertEquals(60f, centreOf("11") - home, 0.5f)
            tap(drum, 140f)
            assertEquals(11, hour, "a tap below the lower line turns to the value below")
            val down = frames(20)
            assertTrue(down.first() > 40f, "it leaves from where 11 stood: $down")
            assertTrue((listOf(60f) + down).zipWithNext { a, b -> abs(b - a) }.max() < 10f, "with no jump: $down")
            assertEquals(0f, down.last(), 0.5f, "and rests between the lines")
            assertEquals(1, wakes.size, "one wake, as a notch")
            // Above the upper line: back to 10.
            tap(drum, 20f)
            assertEquals(10, hour)
            frames(20)
            assertEquals(0f, centreOf("10") - home, 0.5f)
            // A mouse's click on the minutes' value below.
            onNodeWithContentDescription("Minutes").performMouseInput { click(Offset(centerX, 150f * d)) }
            assertEquals(31, minute, "a click is a tap")
            frames(20)
            // Between the lines: nothing turns, nothing wakes.
            val before = wakes.size
            tap(drum, 80f)
            frames(20)
            assertEquals(10, hour, "a tap on the value itself turns nothing")
            assertEquals(before, wakes.size)
            // A press on «11» that moves past the slop is a drag, not a tap: up 40 dp, held, let go.
            received.clear()
            drum.performTouchInput {
                down(Offset(centerX, 140f * d))
                moveBy(Offset(0f, -20f * d))
                moveBy(Offset(0f, -20f * d))
                advanceEventTime(200)
                up()
            }
            frames(30)
            assertEquals(10, hour, "a drag of 22 dp settles back on 10")
            assertEquals(emptyList(), received, "and hands the app no turn on the way")
            // Mid-roll a drum shows the value two places from the one it turns to: a press there catches the drum, and
            // let go it rests on the value nearest where it was caught.
            tap(drum, 140f)
            assertEquals(11, hour)
            frames(1)
            val twoAway = centreOf("09") - top
            assertTrue(twoAway in 0f..40f, "09 shows at the drum's top, two places from 11: $twoAway")
            received.clear()
            tap(drum, 20f)
            frames(30)
            assertEquals(listOf(10), received, "the press hands the app only the value it settles on")
            assertEquals(10, hour, "the press caught the drum by 10, nearest where it stood, and did not turn to 09")
            assertEquals(0f, centreOf("10") - home, 0.5f)
        }

    @Test
    fun `digits typed on a focused drum set its value, two within a second making one (B-106)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var hour by mutableIntStateOf(10)
            var minute by mutableIntStateOf(30)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldTimePicker(hour, minute, { h, m ->
                            hour = h
                            minute = m
                        }, {}, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val minutes = onNodeWithContentDescription("Minutes")
            val hours = onNodeWithContentDescription("Hours")
            val home = minutes.fetchSemanticsNode().boundsInRoot.top / density.density + 80f

            fun type(
                node: androidx.compose.ui.test.SemanticsNodeInteraction,
                key: Key,
                wait: Long = 100,
            ) {
                node.performKeyInput { pressKey(key) }
                mainClock.advanceTimeBy(wait)
            }
            minutes.requestFocus()
            type(minutes, Key.Four, 16)
            assertEquals(4, minute, "a digit sets its value at once")
            assertEquals(0f, centreOf("04") - home, 0.5f, "between the lines in the next frame")
            type(minutes, Key.Five)
            assertEquals(45, minute, "and a second within a second makes a two-digit value with it")
            type(minutes, Key.Nine)
            assertEquals(9, minute, "a third starts over")
            type(minutes, Key.One, 1_100)
            assertEquals(1, minute, "the minutes have no 91")
            type(minutes, Key.Two)
            assertEquals(2, minute, "a second after, a digit stands alone")
            type(minutes, Key.NumPad7)
            assertEquals(27, minute, "the keypad's digits as the row's")
            type(minutes, Key.One, 900)
            type(minutes, Key.Two)
            assertEquals(12, minute, "900 ms apart still make one value")
            minutes.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Three) } }
            mainClock.advanceTimeBy(100)
            assertEquals(12, minute, "a digit with Ctrl is a shortcut, not a value")
            hours.requestFocus()
            type(hours, Key.Two)
            type(hours, Key.Three)
            assertEquals(23, hour, "the hours' last")
            type(hours, Key.Two)
            type(hours, Key.Four)
            assertEquals(4, hour, "and no 24: the 4 stands alone")
            type(hours, Key.Two)
            type(hours, Key.Five)
            assertEquals(5, hour, "the hours have no 25: the 5 stands alone")
            type(hours, Key.One)
            assertEquals(1, hour, "and 51 neither")
            type(hours, Key.Nine)
            assertEquals(19, hour)
            type(hours, Key.Two)
            type(hours, Key.DirectionDown)
            assertEquals(3, hour, "an arrow turns from the typed 2")
            type(hours, Key.Three)
            assertEquals(3, hour, "and closes the digits: 3, not 23")
            mainClock.advanceTimeBy(400)
            assertEquals(12, minute, "the minutes kept theirs")
            assertTrue(host.medium.live.none { it.amp == 0.35 }, "typing is not a scroll: no wake")
        }
}
