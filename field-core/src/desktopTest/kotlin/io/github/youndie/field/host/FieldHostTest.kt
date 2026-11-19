package io.github.youndie.field.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldMedium
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.contourPoints
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-09: one medium, one light and one clock per screen, as a component inside a host meets them. */
@OptIn(ExperimentalTestApi::class)
class FieldHostTest {
    /** A block registered on the host at its laid-out position, as a component's modifier will register one. */
    @Composable
    private fun Block(
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        selected: Double = 0.0,
    ) {
        val host = LocalFieldHost.current!!
        val handle = remember { host.register() }
        DisposableEffect(handle) { onDispose { handle.dispose() } }
        Box(
            Modifier.offset(x.dp, y.dp).size(w.dp, h.dp).onPlaced { c ->
                host.positionOf(c)?.let { o ->
                    handle.update(
                        FieldPrim("n", o.x.toDouble(), o.y.toDouble(), w.toDouble(), h.toDouble(), 2.0, s = selected),
                    )
                }
            },
        )
    }

    private fun host(
        reducedMotion: Boolean = false,
        content: @Composable () -> Unit,
        check: (FieldHostState, advance: (Long) -> Unit) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme(reducedMotion = reducedMotion) {
                FieldHost(Modifier.size(390.dp, 400.dp)) {
                    state = LocalFieldHost.current
                    content()
                }
            }
        }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        check(assertNotNull(state)) { ms -> mainClock.advanceTimeBy(ms) }
    }

    @Test
    fun `a tap on one block moves its neighbour's contour as the engine moves it`() {
        host(content = {
            Block(16, 176, 114, 56)
            Block(138, 176, 114, 56)
        }) { state, advance ->
            val (a, b) = state.registered.toList()
            state.emit(FieldEvent.Tap, a.x + a.w / 2, a.y + a.h / 2)
            advance(120)
            assertEquals(1, state.medium.live.size)
            val t0 =
                state.medium.live
                    .single()
                    .t0
            val now = state.nowMs
            assertTrue(now - t0 >= 100, "the wave has run ${now - t0} ms")
            // The same impulse in a medium of its own, as the engine fills it.
            val alone = FieldMedium(state.width, state.height)
            alone.wave(a.x + a.w / 2, a.y + a.h / 2, t0, sign = 1.0)
            alone.prune(now)
            alone.fill(now)
            assertTrue(state.medium.grid.contentEquals(alone.grid), "the host's medium is the engine's")
            val amp = FieldEngineConstants.AMP
            val moved = contourPoints(b.x, b.y, b.w, b.h, b.r, 0.0, amp, state.medium::med)
            val expected = contourPoints(b.x, b.y, b.w, b.h, b.r, 0.0, amp, alone::med)
            val still = contourPoints(b.x, b.y, b.w, b.h, b.r, 0.0, 0.0, state.medium::med)
            assertTrue(moved.contentEquals(expected), "the neighbour's contour is the engine's")
            assertTrue(moved.indices.any { kotlin.math.abs(moved[it] - still[it]) > 0.05 }, "the neighbour has moved")
        }
    }

    @Test
    fun `under reduced motion no impulse is created`() {
        host(reducedMotion = true, content = { Block(16, 176, 114, 56) }) { state, advance ->
            state.emit(FieldEvent.Tap, 50.0, 200.0)
            advance(100)
            assertTrue(state.medium.live.isEmpty())
            assertFalse(state.medium.waving)
        }
    }

    @Test
    fun `an idle host with no source schedules no frame`() {
        host(content = { Block(16, 176, 114, 56) }) { state, advance ->
            val before = state.ticks
            advance(1000)
            assertEquals(before, state.ticks, "ticks in a second of nothing")
        }
    }

    @Test
    fun `a host with one source frames at the breathing cadence`() {
        host(content = { Block(16, 176, 114, 56, selected = 1.0) }) { state, advance ->
            val before = state.ticks
            val ct = state.ct
            advance(1000)
            val ticks = state.ticks - before
            assertTrue(ticks in 15..21, "$ticks ticks in a second of breathing; the engine's timer is every 50 ms")
            assertTrue(state.light.lit, "the source lights")
            assertTrue(state.ct - ct > 0.7, "the breathing clock ran ${state.ct - ct} s")
        }
    }

    @Test
    fun `a wave ticks every frame and the host falls asleep when it dies`() {
        host(content = { Block(16, 176, 114, 56) }) { state, advance ->
            state.emit(FieldEvent.Swell, 195.0, 200.0)
            val before = state.ticks
            advance(160)
            val ticks = state.ticks - before
            assertTrue(ticks >= 9, "$ticks ticks in 160 ms of a wave")
            advance(2000)
            val after = state.ticks
            advance(1000)
            assertEquals(after, state.ticks, "asleep once the wave has died")
            assertFalse(state.medium.waving)
        }
    }
}
