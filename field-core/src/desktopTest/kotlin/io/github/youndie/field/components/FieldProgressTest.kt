package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-22: the progress indicators and the loading indicator, against the Communication page and in motion. */
@OptIn(ExperimentalTestApi::class)
class FieldProgressTest {
    @Test
    fun `every indicator matches the Communication page`() {
        val cases =
            listOf<Pair<String, @androidx.compose.runtime.Composable () -> Unit>>(
                "Linear60" to { FieldLinearProgress(0.6f, Modifier.offset(8.dp, 8.dp).width(300.dp)) },
                "LinearIndeterminate" to { FieldLinearProgress(null, Modifier.offset(8.dp, 8.dp).width(300.dp)) },
                "Circular60" to { FieldCircularProgress(0.6f, Modifier.offset(8.dp, 8.dp)) },
                "LoadingSmall" to { LoadingDot(0f, Modifier.offset(8.dp, 8.dp)) },
                "LoadingWide" to { LoadingDot(1f, Modifier.offset(8.dp, 8.dp)) },
            )
        val results =
            cases.flatMap { (name, content) ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldProgress_${name}_$mode") {
                        // Reduced motion holds the indeterminate segment where the page draws it.
                        FieldTheme(mode, reducedMotion = true) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) { content() }
                        }
                    }
                }
            }
        results.forEach { println("progress $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        3
                    },
                "$r against its measured $known px",
            )
        }
    }

    private fun host(
        reduced: Boolean = false,
        content: @androidx.compose.runtime.Composable () -> Unit,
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
    fun `the fill's last 8 dp are the light source, and the fill follows progress`() =
        host(content = { FieldLinearProgress(0.6f, Modifier.offset(16.dp, 40.dp).width(300.dp)) }) { host, _ ->
            val accents = host.registered.filter { it.k == "a" }.sortedBy { it.w }
            assertEquals(2, accents.size)
            assertEquals(8.0, accents[0].w, 0.5)
            assertEquals(1.0, accents[0].e)
            assertEquals(180.0, accents[1].w, 0.5)
            assertEquals(16.0 + 180 - 8, accents[0].x, 0.5)
            assertTrue(host.light.lit)
        }

    @Test
    fun `an indeterminate bar runs once every 1_2 s and pulses each time`() =
        host(content = { FieldLinearProgress(null, Modifier.offset(16.dp, 40.dp).width(300.dp)) }) { host, advance ->
            // The first pulse lands at 48 ms since B-85 (32 before): the start's moves wake the clock a frame apart.
            advance(16)
            val first = host.medium.live.single()
            assertEquals(0.45, first.amp)
            // At the period's start the segment stands before the track and is not drawn; the host sees that at once
            // since B-85 (it saw the still segment a frame or two late before). At mid-period it is on the track.
            advance(600)
            val mid = host.registered.filter { it.k == "a" }
            assertTrue(mid.isNotEmpty(), "the segment is on the track at mid-period")
            val x0 = mid.maxOf { it.w }
            advance(620)
            assertTrue(
                host.medium.live.any { it.amp == 0.45 && it.t0 - first.t0 in 1150.0..1250.0 },
                "a pulse each period",
            )
            assertTrue(x0 > 0)
        }

    @Test
    fun `under reduced motion indicators stand still and send nothing`() =
        host(reduced = true, content = {
            FieldLinearProgress(null, Modifier.offset(16.dp, 40.dp).width(300.dp))
            FieldLoadingIndicator(Modifier.offset(16.dp, 100.dp))
        }) { host, advance ->
            val before = host.registered.map { it.x to it.w }
            advance(700)
            assertEquals(before, host.registered.map { it.x to it.w })
            assertTrue(host.medium.live.isEmpty())
        }

    @Test
    fun `the loading indicator breathes from 12 to 16 and back over 1_2 s`() =
        host(content = { FieldLoadingIndicator(Modifier.offset(16.dp, 100.dp)) }) { host, advance ->
            fun dot() = host.registered.single { it.k == "a" }.w
            advance(70)
            val wide = dot()
            advance(600)
            val small = dot()
            assertTrue(wide > 15.5 && small < 12.5, "wide $wide at the pulse, small $small half a period later")
            assertEquals(0.6, host.registered.single { it.k == "a" }.e!!, 1e-6)
        }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: anti-aliased pixels at the fill's rounded end (2), along the ring's
         * arcs (23–25; the page draws 62 of 101 for its 60 %, 61.7 %) and the dot's and halo's circles (8–9). The
         * running segment is one box since B-89 (2026-11-22), no longer a fill with a head on its end: 0.
         */
        val KNOWN =
            mapOf(
                "FieldProgress_Circular60_Dark" to 23,
                "FieldProgress_Circular60_Light" to 25,
                "FieldProgress_Linear60_Dark" to 2,
                "FieldProgress_Linear60_Light" to 2,
                "FieldProgress_LinearIndeterminate_Dark" to 0,
                "FieldProgress_LinearIndeterminate_Light" to 0,
                "FieldProgress_LoadingSmall_Dark" to 8,
                "FieldProgress_LoadingSmall_Light" to 9,
                "FieldProgress_LoadingWide_Dark" to 8,
                "FieldProgress_LoadingWide_Light" to 9,
            )
    }
}
