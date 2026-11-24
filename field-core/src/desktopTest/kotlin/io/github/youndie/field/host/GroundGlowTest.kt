package io.github.youndie.field.host

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-115: the light theme lays the light on the ground at 0.2, the dark one at the design's `light.ground` 0.34. Read
 * back from the pixels: at a cell's centre beside a selected block, the ground's colour is the accent over the ground
 * at the cell's alpha times the share.
 */
@OptIn(ExperimentalTestApi::class)
class GroundGlowTest {
    private fun share(mode: FieldMode): Pair<Double, Int> {
        var result: Pair<Double, Int>? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            var ground = 0
            var accent = 0
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme(mode = mode, reducedMotion = true, breathe = false) {
                        ground = FieldTheme.colors.ground.toArgbInt()
                        accent = FieldTheme.colors.accent.toArgbInt()
                        FieldHost(Modifier.size(240.dp, 160.dp).background(FieldTheme.colors.ground)) {
                            host = LocalFieldHost.current
                            Box(Modifier.offset(80.dp, 60.dp).size(80.dp, 40.dp).fieldShape(selected = 1f))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(800)
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val light = assertNotNull(host).light
            val q = FieldEngineConstants.LIGHT_STEP.toInt()
            var sum = 0.0
            var n = 0
            // Cells on the ground above and below the block, inside its reach, where the cell's alpha is high enough
            // for the colour to carry the share past the 8-bit rounding.
            for (j in 0 until light.lightHeight) {
                for (i in 0 until light.lightWidth) {
                    val y = j * q + q / 2
                    val x = i * q + q / 2
                    if (x !in 84..156 || (y in 56..104) || y !in 20..140) continue
                    val a = (light.alpha[j * light.lightWidth + i].toInt() and 255) / 255.0
                    if (a < 0.4) continue
                    val p = image.getRGB(x, y)
                    // The channel where the accent stands furthest from the ground reads the share best.
                    val s =
                        intArrayOf(16, 8, 0).maxBy {
                            kotlin.math.abs((accent shr it and 255) - (ground shr it and 255))
                        }
                    val g = ground shr s and 255
                    val c = accent shr s and 255
                    sum += ((p shr s and 255) - g).toDouble() / (c - g) / a
                    n++
                }
            }
            result = sum / n to n
        }
        return result!!
    }

    @Test
    fun `the light theme lays a weaker light on the ground than the dark one`() {
        val (dark, nd) = share(FieldMode.Dark)
        val (light, nl) = share(FieldMode.Light)
        println("ground share: dark %.3f of %d cells, light %.3f of %d cells".format(dark, nd, light, nl))
        assertTrue(nd > 40 && nl > 40, "cells read: dark $nd, light $nl")
        assertEquals(FieldEngineConstants.LIGHT_GROUND, dark, 0.02, "the dark theme keeps the design's light.ground")
        assertEquals(0.2, light, 0.02, "the light theme lays 0.2 of the light on its ground")
    }
}

private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int =
    ((alpha * 255 + 0.5f).toInt() shl 24) or ((red * 255 + 0.5f).toInt() shl 16) or
        ((green * 255 + 0.5f).toInt() shl 8) or (blue * 255 + 0.5f).toInt()
