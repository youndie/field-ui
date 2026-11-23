package io.github.youndie.field.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-116: a light source that moves is lit where it stands in the very frame it moved. A move only woke the clock
 * (B-85), so the light was filled at the next tick from places a frame old, and with the breathing on a phone a frame
 * later still, off the main thread (B-88): the owner saw the segmented control's glow trail its sliding bar.
 */
@OptIn(ExperimentalTestApi::class)
class LightKeepsUpTest {
    private class Frame(
        val x: Double,
        val atNew: Float,
        val atOld: Float,
    )

    /**
     * A bar of 80 × 8 dp that emits, at x 20 in a host of 600 × 120, moved by [STEP] dp a frame for [FRAMES]
     * frames; what the draw of each frame finds in the light at the bar's centre and where it stood a frame before.
     */
    private fun slide(
        breathe: Boolean,
        check: (lit: Float, frames: List<Frame>, host: FieldHostState) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var x by mutableDoubleStateOf(20.0)
        var host: FieldHostState? = null
        val seen = ArrayList<Frame>()
        var recording = false
        val y = 56.0

        fun level(
            h: FieldHostState,
            px: Double,
        ): Float {
            val q = FieldEngineConstants.LIGHT_STEP
            val l = h.light
            return l.level[(y / q).toInt() * l.lightWidth + (px / q).toInt()]
        }
        setContent {
            FieldTheme(breathe = breathe) {
                FieldHost(Modifier.size(600.dp, 120.dp)) {
                    val h = LocalFieldHost.current!!
                    if (host == null) {
                        h.breathWorker = if (breathe) Dispatchers.Unconfined else null
                        host = h
                    }
                    Box(
                        Modifier
                            .offset(x = x.dp, y = (y - 4).dp)
                            .size(80.dp, 8.dp)
                            .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f),
                    )
                    // What a draw of this frame finds in the light, the bar placed: the probe reads the bar's place,
                    // so it draws on every frame the bar moves, after every node of the frame has been placed.
                    Box(
                        Modifier.fillMaxSize().drawBehind {
                            val now = x
                            if (recording) seen += Frame(now, level(h, now + 40), level(h, now + 40 - STEP))
                        },
                    )
                }
            }
        }
        mainClock.advanceTimeBy(400)
        val h = assertNotNull(host)
        val lit = level(h, x + 40)
        recording = true
        repeat(FRAMES) {
            x += STEP
            mainClock.advanceTimeByFrame()
        }
        check(lit, seen, h)
    }

    @Test
    fun `a moving source is lit where it stands in the frame it moved, breathing or not`() {
        for (breathe in listOf(false, true)) {
            slide(breathe) { lit, frames, _ ->
                assertTrue(lit > 0.5f, "breathe=$breathe: the bar is lit before it moves ($lit)")
                assertEquals(FRAMES, frames.size, "breathe=$breathe: a draw a frame: ${frames.map { it.x }}")
                for (f in frames) {
                    assertTrue(
                        f.atNew > 0.7f * lit,
                        "breathe=$breathe: at x ${f.x} the light stands at the bar (${f.atNew} of $lit)",
                    )
                    assertTrue(
                        f.atOld < 0.5f * f.atNew,
                        "breathe=$breathe: at x ${f.x} the light left where the bar stood a frame before " +
                            "(${f.atOld} against ${f.atNew})",
                    )
                }
            }
        }
    }

    @Test
    fun `a moving source draws its light into images it already has, not new ones a frame`() {
        for (breathe in listOf(false, true)) {
            slide(breathe) { _, frames, h ->
                assertEquals(FRAMES, frames.size)
                assertEquals(0, h.fresh, "breathe=$breathe: refills over $FRAMES frames that made new images")
            }
        }
    }

    private companion object {
        const val FRAMES = 3
        const val STEP = 160.0
    }
}
