package io.github.youndie.field.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-89: the progress indicators and the loading indicator as they start, light and read. */
@OptIn(ExperimentalTestApi::class)
class FieldProgressBehaviourTest {
    private fun host(
        content: @Composable () -> Unit,
        check: (FieldHostState, (Long) -> Unit) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme {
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
        var progress by mutableStateOf<Float?>(0.6f)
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
            progress = 0.005f
            advance(32)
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
}
