package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-89: the progress indicators and the loading indicator as they start, light and read. B-101: how a value runs to a
 * new one and how a value and indeterminate cross-fade, frame by frame.
 */
@OptIn(ExperimentalTestApi::class)
class FieldProgressBehaviourTest {
    private fun host(
        content: @Composable () -> Unit,
        reduced: Boolean = false,
        check: (FieldHostState, (Long) -> Unit) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme(reducedMotion = reduced) {
                FieldHost(Modifier.size(390.dp, 200.dp)) {
                    state = LocalFieldHost.current
                    content()
                }
            }
        }
        mainClock.advanceTimeBy(32)
        check(assertNotNull(state)) { mainClock.advanceTimeBy(it) }
    }

    @Test
    fun `an indeterminate bar enters from the track's start from its first frame, never from its still place`() {
        // From a value that draws nothing, so the frames hold the segment alone: a fill fading out (B-101) is
        // `the value and indeterminate cross-fade over overlay_fade`'s.
        var progress by mutableStateOf<Float?>(0f)
        host({ FieldLinearProgress(progress, Modifier.offset(16.dp, 40.dp).width(300.dp)) }) { host, advance ->
            advance(160)
            progress = null
            // Still, the segment stands at 32 % of the track (16 + 96 = 112); running, it enters at the start, 5 dp a
            // frame. Before B-89 it stood two frames at 112 and then jumped back 96 dp.
            repeat(8) { frame ->
                advance(16)
                val drawn = host.registered.filter { it.k == "a" }
                assertTrue(
                    drawn.all { it.x < 112.0 - 0.5 && it.x + it.w <= 16 + 6.0 * (frame + 1) + 0.5 },
                    "frame ${frame + 1}: ${drawn.map { it.x to it.w }}, the segment entering at 16",
                )
            }
        }
    }

    @Test
    fun `a loading indicator breathes from its first frame, with no jump from its still size`() {
        var shown by mutableStateOf(false)
        host({ if (shown) FieldLoadingIndicator(Modifier.offset(16.dp, 100.dp)) }) { host, advance ->
            advance(160)
            shown = true
            // The halo breathes 24 ↔ 36 over 1.2 s, under 1 dp a frame. Before B-89 it stood two frames at 24 (the
            // still size) and then popped to 36.
            val halos = mutableListOf<Double>()
            repeat(10) {
                advance(16)
                host.registered.singleOrNull { it.k == "h" }?.let { halos += it.w }
            }
            assertTrue(halos.size >= 9, "the halo is drawn: $halos")
            assertTrue(halos.zipWithNext().all { (a, b) -> kotlin.math.abs(a - b) <= 2.0 }, "no jump: $halos")
        }
    }

    @Test
    fun `a progress at or below 0_004 draws and lights nothing, on the bar as on the ring`() {
        var progress by mutableStateOf(0.003f)
        host({
            FieldLinearProgress(progress, Modifier.offset(16.dp, 40.dp).width(300.dp))
            FieldCircularProgress(progress, Modifier.offset(16.dp, 80.dp))
        }) { host, advance ->
            // The engine: `if (s.prog > 0.004)` for the fill, the arc and the source alike.
            for (p in listOf(0.003f, 0.0001f, 0.004f)) {
                progress = p
                advance(32)
                val shown = host.registered.filter { it.k == "a" || it.k == "s" }
                assertTrue(shown.isEmpty(), "at $p nothing drawn or lit: ${shown.map { it.k to it.w }}")
                assertTrue(!host.light.lit, "at $p no light")
            }
            // 0.004 → 0.005 runs over `value.change` (B-101): the fill shows once the run passes 0.004.
            progress = 0.005f
            advance(240)
            assertTrue(host.registered.any { it.k == "a" } && host.light.lit, "at 0.005 the fill and its head")
        }
    }

    @Test
    fun `a running segment is a light source along its whole length`() =
        host({ FieldLinearProgress(null, Modifier.offset(16.dp, 40.dp).width(300.dp)) }) { host, advance ->
            // Mid-period the segment (96 dp) stands whole on the track.
            advance(600)
            val drawn = host.registered.filter { it.k == "a" }
            val lit = drawn.filter { (it.e ?: 0.0) > 0.01 }
            assertTrue(
                drawn.isNotEmpty() && drawn.maxOf { it.w } in 95.0..97.0,
                "the segment is drawn: ${drawn.map { it.w }}",
            )
            // The page's mask round the indeterminate bar lies round the whole segment (656…784 round 672…768).
            val left = drawn.minOf { it.x }
            val right = drawn.maxOf { it.x + it.w }
            assertTrue(
                lit.any { it.x <= left } && lit.any { it.x + it.w >= right } && lit.sumOf { it.w } >= 95.0,
                "the light covers the segment: lit ${lit.map { it.x to it.w }}, drawn ${drawn.map { it.x to it.w }}",
            )
        }

    @Test
    fun `a ring lights as a whole, at 0_6, and its light stands while the indeterminate arc turns`() =
        host({
            FieldCircularProgress(0.6f, Modifier.offset(16.dp, 40.dp))
            FieldCircularProgress(null, Modifier.offset(80.dp, 40.dp))
        }) { host, advance ->
            fun sources() = host.registered.filter { it.k == "s" }.sortedBy { it.x }
            val first = sources().map { listOf(it.x, it.y, it.w, it.h, it.r, Math.round(it.e!! * 100) / 100.0) }
            // The engine's `add('s', …, 18, 18, 9, { e: 0.6 })` round its ring: here the ring's 32, on the ring.
            assertTrue(
                first == listOf(listOf(16.0, 40.0, 32.0, 32.0, 16.0, 0.6), listOf(80.0, 40.0, 32.0, 32.0, 16.0, 0.6)),
                "each ring one source, its own box: $first",
            )
            advance(400)
            assertTrue(
                sources().map {
                    listOf(it.x, it.y, it.w, it.h, it.r, Math.round(it.e!! * 100) / 100.0)
                } == first,
                "the light stands",
            )
        }

    @Test
    fun `an indeterminate bar, an indeterminate ring and the loading indicator read as indeterminate progress`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        FieldLinearProgress(null, Modifier.width(300.dp).testTag("linear"))
                        FieldCircularProgress(null, Modifier.offset(y = 40.dp).testTag("circular"))
                        FieldLoadingIndicator(Modifier.offset(y = 100.dp).testTag("loading"))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            // A reader hears that something is in progress; before B-89 the three had no semantics at all.
            for (tag in listOf("linear", "circular", "loading")) {
                onNodeWithTag(tag).assert(
                    SemanticsMatcher.expectValue(
                        SemanticsProperties.ProgressBarRangeInfo,
                        ProgressBarRangeInfo.Indeterminate,
                    ),
                )
            }
        }

    /** The value's fill as the host holds it: its body (no emission) and its glowing head at [headX]. */
    private class Bar(
        val fill: FieldPrim?,
        val head: FieldPrim?,
        val segment: FieldPrim?,
    )

    private fun FieldHostState.bar(headX: Double? = null): Bar {
        val accents = registered.filter { it.k == "a" }
        val lit = accents.filter { it.e != null }
        val head = lit.firstOrNull { headX != null && kotlin.math.abs(it.x - headX) < 0.5 && it.w <= 8.0 }
        return Bar(accents.singleOrNull { it.e == null }, head, lit.singleOrNull { it !== head })
    }

    /** The pixels of the arc's accent in the ring tagged `ring`: its swept share, read from what is drawn. */
    private fun ComposeUiTest.arcPixels(accent: Color): Int {
        val map = onNodeWithTag("ring").captureToImage().toPixelMap()
        var n = 0
        for (y in 0 until map.height) {
            for (x in 0 until map.width) {
                val c = map[x, y]
                val d =
                    kotlin.math.abs(c.red - accent.red) + kotlin.math.abs(c.green - accent.green) +
                        kotlin.math.abs(c.blue - accent.blue)
                if (d < 0.12f) n++
            }
        }
        return n
    }

    @Test
    fun `a new value is reached over value_change, smoothstep, up and down, on the bar and the ring`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var progress by mutableStateOf(0.2f)
            var state: FieldHostState? = null
            var accent = Color.Unspecified
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    FieldTheme {
                        accent = FieldTheme.colors.accent
                        FieldHost(Modifier.size(390.dp, 200.dp).background(FieldTheme.colors.ground)) {
                            state = LocalFieldHost.current
                            FieldLinearProgress(progress, Modifier.offset(16.dp, 40.dp).width(300.dp))
                            FieldCircularProgress(progress, Modifier.offset(16.dp, 80.dp).testTag("ring"))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(320)
            val host = assertNotNull(state)
            for ((from, to) in listOf(0.2f to 0.8f, 0.8f to 0.3f)) {
                val arcFrom = arcPixels(accent)
                progress = to
                val widths = mutableListOf<Double>()
                val arcs = mutableListOf<Int>()
                repeat(20) {
                    mainClock.advanceTimeBy(16)
                    widths += host.bar().fill?.w ?: 0.0
                    arcs += arcPixels(accent)
                }
                val whole = 300.0 * (to - from)
                // The fill runs: the change's frame still draws the old value, then no frame moves more than a smoothstep
                // over 200 ms does (1.5 × 16 / 200 = 12 % of the way), more than ten frames in between, and it lands.
                // Before B-101 it was there in one frame.
                assertEquals(300.0 * from, widths.first(), 0.5, "$from → $to: no jump on the change's frame: $widths")
                assertEquals(300.0 * to, widths.last(), 0.5, "$from → $to lands: $widths")
                val steps = (listOf(300.0 * from) + widths).zipWithNext { a, b -> (b - a) / whole }
                assertTrue(steps.all { it >= -1e-6 && it <= 0.14 }, "$from → $to frame by frame: $widths")
                val between =
                    widths.count {
                        kotlin.math.abs(it - 300.0 * from) > 0.5 &&
                            kotlin.math.abs(it - 300.0 * to) > 0.5
                    }
                assertTrue(between >= 10, "$from → $to over 200 ms: $between frames between, $widths")
                // The ring's arc, read from its pixels, runs with it.
                val arcWhole = (arcs.last() - arcFrom).toDouble()
                val arcSteps = (listOf(arcFrom) + arcs).zipWithNext { a, b -> (b - a) / arcWhole }
                assertTrue(
                    kotlin.math.abs(arcWhole) > 200 && arcSteps.all { it > -0.02 && it <= 0.2 },
                    "$from → $to the ring's arc frame by frame: $arcFrom, $arcs",
                )
            }
        }

    @Test
    fun `a value and indeterminate cross-fade over overlay_fade, the segment running and the ring's light standing`() {
        var progress by mutableStateOf<Float?>(0.6f)
        host({
            FieldLinearProgress(progress, Modifier.offset(16.dp, 40.dp).width(300.dp))
            FieldCircularProgress(progress, Modifier.offset(16.dp, 80.dp))
        }) { host, advance ->
            fun ring() = host.registered.singleOrNull { it.k == "s" }?.e ?: 0.0
            advance(320)
            // A value to indeterminate: the fill fades out where it stands while the segment fades in from the track's
            // start; the two share one opacity, and each one's light fades with it. Before B-101 the fill went in one
            // frame and the segment came whole.
            progress = null
            val outFill = mutableListOf<Double>()
            val inSegment = mutableListOf<Double>()
            repeat(16) { frame ->
                advance(16)
                val bar = host.bar(headX = 16.0 + 180 - 8)
                val fill = bar.fill?.al ?: 0.0
                val seg = bar.segment?.al ?: 0.0
                outFill += fill
                inSegment += seg
                bar.fill?.let { assertEquals(180.0, it.w, 0.5, "frame ${frame + 1}: the fill stands at its value") }
                bar.head?.let { assertEquals(it.al!!, it.e!!, 1e-6, "frame ${frame + 1}: the head's light fades") }
                bar.segment?.let {
                    assertEquals(
                        it.al!!,
                        it.e!!,
                        1e-6,
                        "frame ${frame + 1}: the segment's light fades",
                    )
                }
                if (bar.fill != null && bar.segment != null) {
                    assertEquals(1.0, fill + seg, 0.02, "frame ${frame + 1}: one opacity shared, $fill + $seg")
                }
                assertEquals(0.6, ring(), 0.01, "frame ${frame + 1}: the ring's light stands through the cross-fade")
            }
            assertTrue(
                outFill.zipWithNext().all { (a, b) ->
                    b <= a + 1e-6
                } && outFill.last() == 0.0,
                "fades out: $outFill",
            )
            assertTrue(
                inSegment.zipWithNext().all { (a, b) ->
                    b >= a - 1e-6
                } && inSegment.last() == 1.0,
                "in: $inSegment",
            )
            assertTrue(outFill.count { it in 0.05..0.95 } >= 6, "over 150 ms, not a cut: $outFill")
            advance(400)
            // Indeterminate to a value: the fill fades in at the new value itself, not running from the old one it
            // left at; the segment fades out still running on, never back at its still place (16 + 96 = 112).
            progress = 0.4f
            var x = host.bar().segment!!.x
            val inFill = mutableListOf<Double>()
            repeat(16) { frame ->
                advance(16)
                val bar = host.bar(headX = 16.0 + 120 - 8)
                bar.fill?.let {
                    assertEquals(120.0, it.w, 0.5, "frame ${frame + 1}: the fill comes at its value")
                    inFill += it.al!!
                }
                bar.segment?.let {
                    assertTrue(it.x >= x && it.x - x <= 8.0, "frame ${frame + 1}: the segment runs on, $x → ${it.x}")
                    x = it.x
                }
                assertEquals(0.6, ring(), 0.01, "frame ${frame + 1}: the ring's light stands")
            }
            assertTrue(
                inFill.zipWithNext().all { (a, b) ->
                    b >= a - 1e-6
                } && inFill.last() == 1.0,
                "fades in: $inFill",
            )
            assertTrue(inFill.count { it in 0.05..0.95 } >= 6, "over 150 ms: $inFill")
            assertTrue(host.bar(headX = 16.0 + 120 - 8).segment == null, "the segment has gone")
        }
    }

    @Test
    fun `the ring's value arc fades out as indeterminate fades in, never in one frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var progress by mutableStateOf<Float?>(0.6f)
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    FieldTheme {
                        FieldHost(Modifier.size(200.dp, 100.dp).background(FieldTheme.colors.ground)) {
                            FieldCircularProgress(progress, Modifier.offset(16.dp, 16.dp).testTag("ring"))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(320)

            // A point on the 60 % arc at 110°, inside the track: lit by the value's arc, and reached by the turning third
            // (-90° … 30° at the start, 300° a second) only after the fade is over.
            fun lum(): Float {
                val c = onNodeWithTag("ring").captureToImage().toPixelMap()[22, 59]
                return (c.red + c.green + c.blue) / 3f * 255f
            }
            val before = lum()
            progress = null
            val frames = mutableListOf<Float>()
            repeat(12) {
                mainClock.advanceTimeBy(16)
                frames += lum()
            }
            val whole = before - frames.last()
            assertTrue(whole > 60f, "the arc has faded from the point: $before → $frames")
            val steps = (listOf(before) + frames).zipWithNext { a, b -> (a - b) / whole }
            assertTrue(steps.all { it in -0.02f..0.3f }, "frame by frame: $before, $frames")
        }

    @Test
    fun `under reduced motion a new value and a switch to and from indeterminate are there at once`() {
        var progress by mutableStateOf<Float?>(0.2f)
        host({
            FieldLinearProgress(progress, Modifier.offset(16.dp, 40.dp).width(300.dp))
        }, reduced = true) { host, advance ->
            progress = 0.8f
            advance(16)
            assertEquals(240.0, host.bar().fill!!.w, 0.5, "the new value on the first frame")
            progress = null
            advance(16)
            val segment = host.bar().segment
            assertTrue(
                host.bar().fill == null && segment != null && segment.al == 1.0,
                "indeterminate on the first frame",
            )
            progress = 0.4f
            advance(16)
            val bar = host.bar(headX = 16.0 + 120 - 8)
            assertTrue(
                bar.segment == null && bar.fill?.w == 120.0 && bar.fill.al == 1.0,
                "the value on the first frame: ${bar.fill?.w}, ${bar.segment}",
            )
        }
    }
}
