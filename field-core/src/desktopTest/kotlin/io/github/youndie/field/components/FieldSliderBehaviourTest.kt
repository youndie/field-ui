package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-40: a press moves and grabs the knob, a drag wakes the medium, the keyboard and a reader move it too. */
@OptIn(ExperimentalTestApi::class)
class FieldSliderBehaviourTest {
    private fun knob(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.e != null }

    private class Grab(
        val held: FieldPrim,
        val halo: Double,
        val let: FieldPrim,
        val value: Float,
        val wakes: Int,
        val taps: Int,
        val releases: Int,
    )

    private fun grab(reduced: Boolean): Grab {
        var out: Grab? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.2f)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldSlider(v, { v = it }, Modifier.offset(45.dp, 40.dp).width(300.dp).testTag("s"))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            val s = onNodeWithTag("s")
            val seen = HashSet<Pair<Double, Double>>()
            var taps = 0
            s.performTouchInput { down(Offset(60f, 24f)) }
            mainClock.advanceTimeBy(16)
            taps = host.medium.live.count { it.amp == 1.0 && it.sign == 1.0 }
            repeat(45) {
                s.performTouchInput { moveBy(Offset(4f, 0f)) }
                mainClock.advanceTimeBy(16)
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .forEach { seen += it.x to it.t0 }
            }
            mainClock.advanceTimeBy(150)
            val held = knob(host)
            val halo = host.registered.single { it.k == "h" }.w
            s.performTouchInput { up() }
            mainClock.advanceTimeBy(16)
            val releases = host.medium.live.count { it.amp == 1.0 && it.sign == -1.0 }
            mainClock.advanceTimeBy(200)
            out = Grab(held, halo, knob(host), v, seen.size, taps, releases)
        }
        return assertNotNull(out)
    }

    @Test
    fun `a press grabs the knob where it lands, it grows and reaches further, and a drag wakes the medium`() {
        val g = grab(reduced = false)
        assertEquals(0.8f, g.value, 0.005f, "from 60 to 240 of 300")
        assertEquals(18.0, g.held.w, 1e-6)
        assertEquals(40.0, g.halo, 1e-6)
        assertEquals(1.5, g.held.lr!!, 1e-6)
        assertEquals(1.0, g.held.e)
        assertEquals(14.0, g.let.w, 1e-6, "let go, it shrinks back")
        assertEquals(1.0, g.let.lr!!, 1e-6)
        assertEquals(1.0, g.let.e, "a knob at rest is a light source too")
        assertEquals(1, g.taps)
        assertTrue(g.wakes in 10..13, "a wake every 14 dp of 180: ${g.wakes}")
        assertEquals(1, g.releases)
    }

    @Test
    fun `under reduced motion the grab is at once and nothing is sent`() {
        val g = grab(reduced = true)
        assertEquals(18.0, g.held.w, 1e-6)
        assertEquals(0, g.taps + g.wakes + g.releases)
    }

    @Test
    fun `the keyboard and a screen reader move the knob, snapped to the steps`() =
        runComposeUiTest {
            var v by mutableFloatStateOf(0.5f)
            var stepped by mutableFloatStateOf(0f)
            setContent {
                FieldTheme {
                    Column {
                        FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s"))
                        FieldSlider(
                            stepped,
                            { stepped = it },
                            Modifier.width(300.dp).testTag("t"),
                            valueRange = 0f..10f,
                            steps = 9,
                        )
                    }
                }
            }
            val knob = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            knob[0].assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(
                        0.5f,
                        0f..1f,
                        0,
                    ),
                ),
            )
            knob[0].requestFocus()
            knob[0].performKeyInput { pressKey(Key.DirectionRight) }
            assertEquals(0.51f, v, 1e-4f)
            knob[0].performKeyInput { pressKey(Key.PageDown) }
            assertEquals(0.41f, v, 1e-4f)
            knob[0].performKeyInput { pressKey(Key.MoveEnd) }
            assertEquals(1f, v)
            knob[0].performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(0.25f) }
            assertEquals(0.25f, v, 1e-4f)
            knob[1].requestFocus()
            knob[1].performKeyInput { pressKey(Key.DirectionRight) }
            assertEquals(1f, stepped, 1e-4f, "one of ten steps")
            knob[1].performSemanticsAction(SemanticsActions.SetProgress) { val _ = it(3.4f) }
            assertEquals(3f, stepped, 1e-4f, "snapped")
        }

    @Test
    fun `a press moves nothing until it lifts or crosses the slop, and a scroll leaves the value`() =
        runComposeUiTest {
            var v by mutableFloatStateOf(0.2f)
            val scroll = androidx.compose.foundation.ScrollState(0)
            setContent {
                FieldTheme {
                    androidx.compose.foundation.layout.Column(
                        Modifier.size(390.dp, 300.dp).verticalScroll(scroll),
                    ) {
                        FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s"))
                        Box(Modifier.size(390.dp, 1000.dp))
                    }
                }
            }
            val s = onNodeWithTag("s")
            // Held where it lands: nothing until it lifts, then the value is there (B-66).
            s.performTouchInput { down(Offset(240f, 24f)) }
            mainClock.advanceTimeBy(500)
            assertEquals(0.2f, v, 1e-4f, "a press alone changes nothing")
            s.performTouchInput { up() }
            assertEquals(0.8f, v, 1e-4f, "its release sets the value")
            // A horizontal drag moves it once past the slop, to the finger.
            s.performTouchInput {
                down(Offset(60f, 24f))
                repeat(10) { moveBy(Offset(6f, 0f)) }
                up()
            }
            assertEquals(0.4f, v, 0.005f, "dragged from 60 to 120 of 300")
            // A scroll begun on the slider: the column scrolls, the knob stays.
            s.performTouchInput {
                down(Offset(240f, 24f))
                repeat(10) { moveBy(Offset(0f, -12f)) }
                up()
            }
            assertTrue(scroll.value > 0, "the column scrolled")
            assertEquals(0.4f, v, 0.005f, "a vertical drag leaves the value")
        }

    @Test
    fun `the line's ends stay where they are on every frame of a drag`() {
        for (d in listOf(1f, 2f)) lineEndsUnderDrag(d)
    }

    /** At [screen] density: 2 is a Retina screen's, where a size taken in the wrong unit shows (B-84). */
    private fun lineEndsUnderDrag(screen: Float) =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var v by mutableFloatStateOf(0.5f)
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit
                            .Density(screen),
                ) {
                    FieldTheme(breathe = false) {
                        FieldHost(Modifier.size(400.dp, 80.dp).background(FieldTheme.colors.ground).testTag("host")) {
                            Box(Modifier.size(400.dp, 80.dp)) {
                                FieldSlider(v, { v = it }, Modifier.offset(40.dp, 16.dp).width(320.dp).testTag("s"))
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(300)
            val d = screen

            // The line's extent along its row, in dp: every pixel off the ground by more than a few levels.
            fun ends(): Pair<Float, Float> {
                val px = onNodeWithTag("host").captureToImage().toPixelMap()
                val y = ((16 + 24) * d).toInt()
                val g = px[2, y]
                val xs =
                    (0 until px.width).filter { x ->
                        val c = px[x, y]
                        abs(c.red - g.red) + abs(c.green - g.green) + abs(c.blue - g.blue) > 0.15f
                    }
                return xs.min() / d to xs.max() / d
            }
            val rest = ends()
            // At rest the line spans the slider, 40 to 360 dp, at either density (B-84: at 2 it drew at half its width).
            assertEquals(40f, rest.first, 1.5f, "density $screen: the line's start")
            assertEquals(359f, rest.second, 1.5f, "density $screen: the line's end")
            val frames = mutableListOf<Pair<Float, Float>>()
            onNodeWithTag("s").performTouchInput { down(Offset(160f * d, 24f * d)) }
            repeat(30) {
                onNodeWithTag("s").performTouchInput { moveBy(Offset(-4f * d, 0f)) }
                mainClock.advanceTimeBy(16)
                frames += ends()
            }
            repeat(40) {
                onNodeWithTag("s").performTouchInput { moveBy(Offset(6f * d, 0f)) }
                mainClock.advanceTimeBy(16)
                frames += ends()
            }
            // The inactive part's far end ran 4–6 dp ahead of the drag, drawn at last frame's width (B-81).
            for ((i, f) in frames.withIndex()) {
                assertEquals(rest.first, f.first, 1f, "frame $i: the start")
                assertEquals(rest.second, f.second, 1f, "frame $i: the end")
            }
        }

    @Test
    fun `a range grabs the nearer knob and its knobs do not pass`() =
        runComposeUiTest {
            var v by mutableStateOf(0.3f..0.7f)
            setContent { FieldTheme { FieldRangeSlider(v, { v = it }, Modifier.width(300.dp).testTag("r")) } }
            onNodeWithTag("r").performTouchInput {
                down(Offset(200f, 24f))
                moveBy(Offset(-180f, 0f))
                up()
            }
            assertEquals(0.3f, v.start, 1e-4f)
            assertEquals(0.3f, v.endInclusive, 1e-4f, "the right knob stops at the left one")
            onNodeWithTag("r").performTouchInput { click(Offset(15f, 24f)) }
            assertEquals(0.05f, v.start, 1e-4f, "the nearer one, the left")
            onNodeWithTag("r").performTouchInput {
                down(Offset(15f, 24f))
                moveBy(Offset(250f, 0f))
                up()
            }
            assertEquals(0.3f, v.start, 1e-4f, "the left knob stops at the right one")
            assertEquals(0.3f, v.endInclusive, 1e-4f)
        }

    @Test
    fun `knobs that met are parted to either side, by a drag and by a tap (B-89)`() =
        runComposeUiTest {
            var v by mutableStateOf(0.3f..0.3f)
            setContent { FieldTheme { FieldRangeSlider(v, { v = it }, Modifier.width(300.dp).testTag("r")) } }
            // Pressed exactly where they met: the drag's side decides.
            onNodeWithTag("r").performTouchInput {
                down(Offset(90f, 24f))
                repeat(10) { moveBy(Offset(9f, 0f)) }
                up()
            }
            assertEquals(0.3f, v.start, 1e-4f, "a drag right moves the upper knob")
            assertEquals(0.6f, v.endInclusive, 0.005f)
            v = 0.3f..0.3f
            waitForIdle()
            onNodeWithTag("r").performTouchInput {
                down(Offset(90f, 24f))
                repeat(10) { moveBy(Offset(-6f, 0f)) }
                up()
            }
            assertEquals(0.1f, v.start, 0.005f, "a drag left moves the lower knob")
            assertEquals(0.3f, v.endInclusive, 1e-4f)
            // A tap beside them: the knob on its side.
            v = 0.3f..0.3f
            waitForIdle()
            onNodeWithTag("r").performTouchInput { click(Offset(105f, 24f)) }
            assertEquals(0.3f, v.start, 1e-4f, "a tap to the right: $v")
            assertEquals(0.35f, v.endInclusive, 1e-4f, "a tap to the right: $v")
            v = 0.3f..0.3f
            waitForIdle()
            onNodeWithTag("r").performTouchInput { click(Offset(75f, 24f)) }
            assertEquals(0.25f, v.start, 1e-4f, "a tap to the left: $v")
            assertEquals(0.3f, v.endInclusive, 1e-4f, "a tap to the left: $v")
            // Met at an end, they still open.
            v = 0f..0f
            waitForIdle()
            onNodeWithTag("r").performTouchInput {
                down(Offset(1f, 24f))
                repeat(10) { moveBy(Offset(9f, 0f)) }
                up()
            }
            assertEquals(0f, v.start, 1e-4f, "from 0..0 the upper knob")
            assertTrue(v.endInclusive > 0.25f, "opened from 0..0: $v")
            v = 1f..1f
            waitForIdle()
            onNodeWithTag("r").performTouchInput {
                down(Offset(299f, 24f))
                repeat(10) { moveBy(Offset(-9f, 0f)) }
                up()
            }
            assertEquals(1f, v.endInclusive, 1e-4f, "from 1..1 the lower knob")
            assertTrue(v.start < 0.75f, "opened from 1..1: $v")
        }

    @Test
    fun `narrower than its target, the knob keeps its size and its place (B-89)`() {
        for (width in listOf(300, 40, 8, 0)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(400.dp, 100.dp)) {
                            state = LocalFieldHost.current
                            Box(Modifier.offset(100.dp, 20.dp)) { FieldSlider(0.25f, {}, Modifier.width(width.dp)) }
                        }
                    }
                }
                mainClock.advanceTimeBy(100)
                val host = assertNotNull(state)
                val k = knob(host)
                val halo = host.registered.single { it.k == "h" }
                val at = 100 + width * 0.25
                assertEquals(14.0, k.w, 1e-6, "width $width: the knob's width")
                assertEquals(14.0, k.h, 1e-6, "width $width: the knob's height")
                assertEquals(at, k.x + k.w / 2, 0.5, "width $width: the knob's centre")
                assertEquals(30.0, halo.w, 1e-6, "width $width: the halo's width")
                assertEquals(at, halo.x + halo.w / 2, 0.5, "width $width: the halo's centre")
            }
        }
    }

    @Test
    fun `right to left, the knob follows the finger and the arrows (B-89)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.5f)
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FieldTheme {
                        FieldHost(Modifier.size(400.dp, 100.dp)) {
                            state = LocalFieldHost.current
                            // Right to left the slider stands at the right: 100 to 400, its start at 400.
                            Column { FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s")) }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val host = assertNotNull(state)

            fun centre() = knob(host).let { it.x + it.w / 2 }
            assertEquals(250.0, centre(), 0.5, "0.5 at the centre")
            val s = onNodeWithTag("s")
            s.performTouchInput {
                down(Offset(150f, 24f))
                repeat(10) { moveBy(Offset(6f, 0f)) }
            }
            // The knob catches the finger over `press.fade` after the slop (B-97), then stands under it.
            mainClock.advanceTimeBy(112)
            assertEquals(0.3f, v, 0.005f, "a drag right moves toward the start")
            assertEquals(310.0, centre(), 1.0, "the knob under the finger")
            assertTrue(
                host.medium.live
                    .filter { it.amp == 0.35 }
                    .all { it.x > 255 },
                "the wake behind the knob: ${host.medium.live.filter { it.amp == 0.35 }.map { it.x }}",
            )
            s.performTouchInput { up() }
            mainClock.advanceTimeBy(300)
            s.performTouchInput {
                down(Offset(30f, 24f))
                up()
            }
            mainClock.advanceTimeBy(16)
            assertEquals(0.9f, v, 0.005f, "a tap near the left end")
            assertEquals(130.0, centre(), 1.0, "the knob where the tap was")
            assertTrue(
                host.medium.live.any { it.sign == -1.0 && abs(it.x - 130) < 1 },
                "the release at the knob: ${host.medium.live.filter { it.sign == -1.0 }.map { it.x }}",
            )
            val k = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))[0]
            k.requestFocus()
            k.performKeyInput { pressKey(Key.DirectionRight) }
            assertEquals(0.89f, v, 1e-4f, "the right arrow moves toward the start, to the right")
            k.performKeyInput { pressKey(Key.DirectionLeft) }
            k.performKeyInput { pressKey(Key.DirectionLeft) }
            assertEquals(0.91f, v, 1e-4f, "the left arrow toward the end")
            k.performKeyInput { pressKey(Key.DirectionUp) }
            assertEquals(0.92f, v, 1e-4f, "up still raises the value")
        }

    @Test
    fun `a tap's release starts where the knob lands, not where it was (B-89)`() {
        for (range in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                var v by mutableFloatStateOf(0.6f)
                var r by mutableStateOf(0.5f..0.6f)
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(400.dp, 100.dp)) {
                            state = LocalFieldHost.current
                            val m = Modifier.offset(40.dp, 20.dp).width(300.dp).testTag("s")
                            if (range) FieldRangeSlider(r, { r = it }, m) else FieldSlider(v, { v = it }, m)
                        }
                    }
                }
                mainClock.advanceTimeBy(100)
                val host = assertNotNull(state)
                // A press held a while and lifted at 60 of 300, all in one frame's input.
                onNodeWithTag("s").performTouchInput {
                    down(Offset(60f, 24f))
                    advanceEventTime(96)
                    up()
                }
                mainClock.advanceTimeBy(16)
                val releases =
                    host.medium.live
                        .filter { it.sign == -1.0 }
                        .map { it.x }
                assertEquals(1, releases.size, "range $range: $releases")
                assertEquals(100.0, releases.single(), 1.0, "range $range: the release at the knob's new place")
                if (range) {
                    // The lower knob dragged past the upper one stops at it, and its release starts there.
                    onNodeWithTag("s").performTouchInput {
                        down(Offset(60f, 24f))
                        repeat(5) { moveBy(Offset(50f, 0f)) }
                        up()
                    }
                    mainClock.advanceTimeBy(16)
                    val last =
                        host.medium.live
                            .filter { it.sign == -1.0 }
                            .maxBy { it.t0 }
                    assertEquals(0.6f..0.6f, r)
                    assertEquals(220.0, last.x, 1.0, "the release at the other knob")
                }
            }
        }
    }

    /** One frame of a drag: the value, the knob's centre and the finger's in the host, the clock in ms. */
    private data class Frame(
        val value: Float,
        val knob: Double,
        val finger: Double,
        val ms: Long,
    )

    /** Every frame of a drag from 60 dp of a slider at 0.2, 4 dp a move. */
    private fun catchUp(reduced: Boolean): List<Frame> {
        val frames = mutableListOf<Frame>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.2f)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(400.dp, 100.dp)) {
                        state = LocalFieldHost.current
                        FieldSlider(v, { v = it }, Modifier.offset(40.dp, 20.dp).width(300.dp).testTag("s"))
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val host = assertNotNull(state)
            val s = onNodeWithTag("s")
            var finger = 60f
            s.performTouchInput { down(Offset(finger, 24f)) }
            mainClock.advanceTimeBy(16)
            repeat(30) {
                finger += 4f
                s.performTouchInput { moveBy(Offset(4f, 0f)) }
                mainClock.advanceTimeBy(16)
                frames += Frame(v, knob(host).let { it.x + it.w / 2 }, 40.0 + finger, mainClock.currentTime)
            }
            s.performTouchInput { up() }
        }
        return frames
    }

    @Test
    fun `past the slop the knob catches the finger over press fade, then stays under it (B-97)`() {
        val frames = catchUp(reduced = false)
        // The value follows the finger from the slop on (B-66); before it, the knob stands at 0.2, 100 in the host.
        val slop = frames.indexOfFirst { it.value != 0.2f }
        assertTrue(slop > 0, "the slop is crossed after a few frames: $frames")
        val after = frames.drop(slop)
        val lag = after.map { it.finger - it.knob }
        println("slider catch-up: ${after.map { "${it.ms - after[0].ms} ms: lag ${it.finger - it.knob}" }}")
        // Half a dp of play while the knob grows from 14 to 18 and its node is centred on whole dp.
        for (f in frames.take(slop)) assertEquals(100.0, f.knob, 0.51, "before the slop: $f")
        // The frame that crosses the slop still draws the knob where it stood: it does not jump the slop's 18 dp.
        assertEquals(100.0, after[0].knob, 0.51, "the slop's frame: ${after[0]}")
        assertTrue(lag[0] > 18.0, "the finger is the slop ahead then: $lag")
        // The next frame it has set off and is still behind, less than half the way.
        assertTrue(after[1].knob > after[0].knob + 0.5, "it sets off: $after")
        assertTrue(lag[1] > lag[0] / 2, "still well behind a frame on: $lag")
        // It closes in only ever forward, never past the finger, ...
        assertTrue(after.zipWithNext().all { (p, q) -> q.knob >= p.knob - 1e-6 }, "only forward: $after")
        assertTrue(lag.all { it >= -1e-6 }, "the knob never passes the finger: $lag")
        // ... reaches it over press.fade, 70 ms from the frame after the slop, and stays under it from then on.
        val caught = lag.indexOfFirst { abs(it) < 0.51 }
        assertTrue(caught > 0, "caught: $lag")
        val took = after[caught].ms - after[0].ms
        val frame = after[1].ms - after[0].ms
        assertTrue(took in 70..70 + 2 * frame, "caught after $took ms, frames of $frame ms: $lag")
        assertTrue(abs(lag[caught - 1]) >= 0.51, "not before: $lag")
        assertTrue(lag.drop(caught).all { abs(it) < 0.51 }, "then under it: $lag")
    }

    @Test
    fun `under reduced motion the knob is under the finger at the slop`() {
        val frames = catchUp(reduced = true)
        val slop = frames.indexOfFirst { it.value != 0.2f }
        assertTrue(slop > 0, "$frames")
        for (f in frames.drop(slop)) assertEquals(f.finger, f.knob, 0.51, "at once: $f")
    }

    @Test
    fun `a stepped slider marks its stops with ticks, none under 12 dp apart (B-97)`() {
        for ((steps, apart) in listOf(4 to 60.0, 24 to 12.0, 25 to 300.0 / 26, 0 to 0.0)) {
            runComposeUiTest {
                var state: FieldHostState? = null
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(400.dp, 100.dp)) {
                            state = LocalFieldHost.current
                            FieldSlider(0.6f, {}, Modifier.offset(40.dp, 20.dp).width(300.dp), steps = steps)
                        }
                    }
                }
                waitForIdle()
                val ticks = assertNotNull(state).registered.filter { it.w == 1.5 && it.h == 6.0 }.sortedBy { it.x }
                if (apart < 12.0) {
                    assertEquals(0, ticks.size, "$steps steps, ${"%.2f".format(apart)} dp apart: no ticks")
                    return@runComposeUiTest
                }
                assertEquals(steps + 2, ticks.size, "$steps steps: a tick at each stop and at both ends")
                for ((n, t) in ticks.withIndex()) {
                    val at = 40.0 + n * apart
                    assertEquals(at, t.x + t.w / 2, 0.01, "$steps steps: tick $n's centre")
                    assertEquals(20.0 + 24.0, t.y + t.h / 2, 0.01, "$steps steps: on the line")
                    assertEquals(0.5, t.r, 1e-9, "$steps steps: its radius")
                    // In the accent up to the knob at 0.6, in the line's colour beyond it.
                    val lit = n.toDouble() / (steps + 1) <= 0.6 + 1e-6
                    assertEquals(if (lit) "a" else "l", t.k, "$steps steps: tick $n's kind")
                    assertEquals(null, t.e, "a tick is no light source")
                }
            }
        }
    }

    @Test
    fun `a disabled slider is not moved and lights nothing`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var v by mutableFloatStateOf(0.5f)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s"), enabled = false)
                    }
                }
            }
            onNodeWithTag("s").performTouchInput { click(Offset(30f, 24f)) }
            waitForIdle()
            assertEquals(0.5f, v)
            assertEquals(0.0, knob(assertNotNull(state)).e)
            assertEquals(0, assertNotNull(state).registered.count { it.k == "h" }, "no halo")
        }
}
