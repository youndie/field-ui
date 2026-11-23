package io.github.youndie.field.shape

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-92: a shape's light and the medium's brightness on it fade with the shape. The engine's `layer` skips a primitive
 * under `al` 0.004; the kit drew both passes on any shape, so the invisible ones — a text or icon button at rest, an
 * off icon toggle, the segmented control's event boxes — showed a plate of their outline for about 3 s after a press
 * near them (B-89 F-buttons-05).
 */
@OptIn(ExperimentalTestApi::class)
class FadingShapeTest {
    /** The shape under test: [kind] at [alpha] at ([x], 8) 120 × 44 dp, or none; the frames of a press beside it. */
    private fun pressBeside(
        kind: FieldShapeKind,
        alpha: Float?,
        x: Int,
        mode: FieldMode = FieldMode.Dark,
        density: Float = 1f,
    ): List<BufferedImage> {
        val frames = mutableListOf<BufferedImage>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density)) {
                    FieldTheme(mode = mode) {
                        FieldHost(
                            Modifier.size(340.dp, 60.dp).background(FieldTheme.colors.ground),
                        ) {
                            FieldButton("Press", {}, Modifier.offset(8.dp, 8.dp).testTag("press"))
                            val at = Modifier.offset(x.dp, 8.dp).size(120.dp, 44.dp)
                            Box(if (alpha == null) at else at.fieldShape(kind = kind, alpha = alpha))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(800)
            waitForIdle()
            frames += onRoot().captureToImage().toAwtImage()
            onNodeWithTag("press").performTouchInput { down(center) }
            mainClock.advanceTimeBy(96)
            onNodeWithTag("press").performTouchInput { up() }
            repeat(20) {
                mainClock.advanceTimeBy(32)
                waitForIdle()
                frames += onRoot().captureToImage().toAwtImage()
            }
        }
        return frames
    }

    private fun differing(
        a: List<BufferedImage>,
        b: List<BufferedImage>,
    ): Int {
        var n = 0
        for (k in a.indices) {
            for (y in 0 until a[k].height) for (x in 0 until a[k].width) if (a[k].getRGB(x, y) != b[k].getRGB(x, y)) n++
        }
        return n
    }

    /**
     * What the passes on the shape add after the first frame, per frame, pixel and channel: in the shape's interior
     * ([x], 8, 120 × 44 dp, 4 dp in), the shape's frame less the frame without it, less that difference on the first
     * frame. The body's own share, `al · (body − beneath)`, cancels with the first frame's, except where the light
     * beneath it changes, by `al` as the passes should.
     */
    private fun added(
        shape: List<BufferedImage>,
        none: List<BufferedImage>,
        x: Int,
        density: Float,
    ): IntArray {
        val out = ArrayList<Int>()
        for (t in 1 until shape.size) {
            for (py in ((8 + 4) * density).toInt() until ((8 + 44 - 4) * density).toInt()) {
                for (px in ((x + 4) * density).toInt() until ((x + 120 - 4) * density).toInt()) {
                    for (s in intArrayOf(16, 8, 0)) {
                        fun c(i: BufferedImage) = i.getRGB(px, py) shr s and 255
                        out += (c(shape[t]) - c(none[t])) - (c(shape[0]) - c(none[0]))
                    }
                }
            }
        }
        return out.toIntArray()
    }

    /**
     * The share of [whole] that [half] adds, over the samples where [whole] adds at least 6 levels: the medium's
     * brightness is at most 18 levels, and at one or two an 8-bit composite rounds half of it to all of it.
     */
    private fun share(
        half: IntArray,
        whole: IntArray,
    ): Pair<Double, Int> {
        var h = 0.0
        var w = 0.0
        var n = 0
        for (i in whole.indices) {
            if (abs(whole[i]) < 6) continue
            h += half[i]
            w += whole[i]
            n++
        }
        return h / w to n
    }

    @Test
    fun `an invisible shape beside a press draws nothing, in either theme, at density 1 and 2`() {
        for ((mode, density) in listOf(FieldMode.Dark to 1f, FieldMode.Light to 2f)) {
            for (kind in listOf(FieldShapeKind.Plain, FieldShapeKind.Block, FieldShapeKind.Line)) {
                // Beside the button, inside its light's reach and the wave's.
                val none = pressBeside(kind, null, 104, mode, density)
                val invisible = pressBeside(kind, 0f, 104, mode, density)
                assertTrue(
                    differing(none, pressBeside(kind, 1f, 104, mode, density)) > 1000,
                    "$mode d$density $kind: the scene sees the shape when it is shown",
                )
                val n = differing(none, invisible)
                println("$mode d$density $kind at alpha 0: $n px differ from no shape over the press's frames")
                assertEquals(0, n, "$mode d$density $kind at alpha 0: px drawn over the press's frames")
            }
        }
    }

    /** The shape at [alpha] or none at ([x], 8) 120 × 44 dp, and the frames of a tap and a release on it sent to the host. */
    private fun tapOn(
        kind: FieldShapeKind,
        alpha: Float?,
        mode: FieldMode,
        density: Float,
    ): List<BufferedImage> {
        val frames = mutableListOf<BufferedImage>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(density)) {
                    FieldTheme(mode = mode) {
                        FieldHost(Modifier.size(340.dp, 60.dp).background(FieldTheme.colors.ground)) {
                            host = LocalFieldHost.current
                            val at = Modifier.offset(104.dp, 8.dp).size(120.dp, 44.dp)
                            Box(if (alpha == null) at else at.fieldShape(kind = kind, alpha = alpha))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(800)
            waitForIdle()
            frames += onRoot().captureToImage().toAwtImage()
            // The medium alone: a tap with no source, so no light changes on the ground or on the shape.
            val h = assertNotNull(host)
            h.emit(FieldEvent.Tap, 164.0, 30.0)
            mainClock.advanceTimeBy(96)
            h.emit(FieldEvent.Release, 164.0, 30.0)
            repeat(20) {
                mainClock.advanceTimeBy(32)
                waitForIdle()
                frames += onRoot().captureToImage().toAwtImage()
            }
        }
        return frames
    }

    @Test
    fun `a half-faded shape takes half the medium's brightness`() {
        for ((mode, density) in listOf(FieldMode.Dark to 1f, FieldMode.Light to 2f)) {
            for (kind in listOf(FieldShapeKind.Plain, FieldShapeKind.Block)) {
                val none = tapOn(kind, null, mode, density)
                val lit = added(none, none.map { none[0] }, 104, density).count { it != 0 }
                assertEquals(0, lit, "$mode d$density: samples of the ground under the shape changed by the tap")
                val whole = added(tapOn(kind, 1f, mode, density), none, 104, density)
                val half = added(tapOn(kind, 0.5f, mode, density), none, 104, density)
                val (share, n) = share(half, whole)
                val shown = "%.3f".format(share)
                println("$mode d$density $kind: at alpha 0.5 the medium adds $shown of its whole, $n samples")
                assertTrue(n > 1000, "$mode d$density $kind: the wave reaches the shape ($n samples)")
                assertTrue(share in 0.4..0.6, "$mode d$density $kind: at alpha 0.5 the medium adds $share of its whole")
            }
        }
    }

    /** The shape at [alpha] or none beside a block at rest and then selected, under reduced motion: two frames. */
    private fun lightBeside(
        alpha: Float?,
        mode: FieldMode,
        density: Float,
    ): List<BufferedImage> =
        listOf(0f, 1f).map { selected ->
            var image: BufferedImage? = null
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(density)) {
                        FieldTheme(mode = mode, reducedMotion = true) {
                            FieldHost(
                                Modifier.size(340.dp, 60.dp).background(FieldTheme.colors.ground),
                            ) {
                                Box(Modifier.offset(8.dp, 8.dp).size(88.dp, 44.dp).fieldShape(selected = selected))
                                val at = Modifier.offset(104.dp, 8.dp).size(120.dp, 44.dp)
                                val plain = FieldShapeKind.Plain
                                Box(if (alpha == null) at else at.fieldShape(kind = plain, alpha = alpha))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(800)
                waitForIdle()
                image = onRoot().captureToImage().toAwtImage()
            }
            image!!
        }

    /**
     * The light a shape adds over the ground's: in the light theme the ground takes `0.2` of it (B-115) and a plain
     * fill `light.fill` 0.16, so a lit plain shape there differs from the lit ground under it by less than the 6 levels
     * [share] reads. The fade is the same multiplication in either theme; density 2 is held in the dark one.
     */
    @Test
    fun `a half-faded plain shape takes half the light`() {
        for ((mode, density) in listOf(FieldMode.Dark to 1f, FieldMode.Dark to 2f)) {
            val none = lightBeside(null, mode, density)
            val whole = added(lightBeside(1f, mode, density), none, 104, density)
            val half = added(lightBeside(0.5f, mode, density), none, 104, density)
            val (share, n) = share(half, whole)
            println("$mode d$density: at alpha 0.5 the light adds ${"%.3f".format(share)} of its whole, $n samples")
            assertTrue(n > 1000, "$mode d$density: the light reaches the shape ($n samples)")
            assertTrue(share in 0.4..0.6, "$mode d$density: at alpha 0.5 the light adds $share of its whole")
        }
    }
}
