package io.github.youndie.field.engine

import io.github.youndie.field.engine.goldens.CONTOUR_GOLDENS
import io.github.youndie.field.engine.goldens.HASH_GOLDEN
import io.github.youndie.field.engine.goldens.LIGHT_GOLDENS
import io.github.youndie.field.engine.goldens.MEDIUM_GOLDENS
import io.github.youndie.field.engine.goldens.MEDIUM_POINTS
import io.github.youndie.field.engine.goldens.MEDIUM_STRIDE
import io.github.youndie.field.engine.goldens.NOISE_GOLDEN
import io.github.youndie.field.engine.goldens.NOISE_POINTS
import io.github.youndie.field.engine.goldens.TWEEN_GOLDEN
import io.github.youndie.field.engine.goldens.TWEEN_REDUCED_GOLDEN
import io.github.youndie.field.engine.goldens.TWEEN_REDUCED_KEEP_GOLDEN
import kotlin.io.encoding.Base64
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * B-03: the port against what the vendored engine itself emits (`scripts/engine-goldens.mjs`), on every
 * target the module tests on. Tolerances are named with their cause; see research §1.10.
 */
class EngineGoldenTest {
    /** The six events of research §1.3, as the goldens script fires them at (195, 420) at 0 ms. */
    private fun fire(
        medium: FieldMedium,
        event: String,
    ) {
        when (event) {
            "tap" -> {
                medium.wave(195.0, 420.0, 0.0, sign = 1.0)
            }

            "release" -> {
                medium.wave(195.0, 420.0, 0.0, sign = -1.0)
            }

            "wake" -> {
                medium.wave(195.0, 420.0, 0.0, amp = 0.35, local = false, reach = 90.0)
            }

            "pulse" -> {
                medium.wave(195.0, 420.0, 0.0, amp = 0.45, local = false, lam = 40.0)
            }

            "jolt" -> {
                medium.wave(195.0, 420.0, 0.0, lam = 20.0, reach = 150.0)
                medium.wave(195.0, 420.0, 0.0, lam = 20.0, reach = 150.0, delay = 120.0)
            }

            "swell" -> {
                medium.wave(195.0, 420.0, 0.0, amp = 0.9, lam = 80.0, speed = 540.0, reach = 320.0, local = false)
            }

            else -> {
                fail("unknown event $event")
            }
        }
    }

    private fun check(
        what: String,
        expected: Double,
        actual: Double,
        tolerance: Double,
    ): Double {
        val d = abs(expected - actual)
        if (!(d <= tolerance)) fail("$what: expected $expected, was $actual (off by $d, tolerance $tolerance)")
        return d
    }

    @Test
    fun `the medium matches the engine after every event`() {
        assertEquals(30, MEDIUM_GOLDENS.size)
        var worst = 0.0
        for (g in MEDIUM_GOLDENS) {
            val m = FieldMedium(390.0, 844.0)
            fire(m, g.event)
            m.prune(g.t)
            m.fill(g.t)
            val tag = "${g.event} at ${g.t} ms"
            assertEquals(g.live, m.live.size, "$tag: live impulses")
            var sum = 0.0
            var sumAbs = 0.0
            var weighted = 0.0
            for (i in m.grid.indices) {
                val v = m.grid[i].toDouble()
                sum += v
                sumAbs += abs(v)
                weighted += v * ((i % 97) + 1)
            }
            worst = max(worst, check("$tag: sum", g.sum, sum, SUM_TOLERANCE))
            worst = max(worst, check("$tag: sum of magnitudes", g.sumAbs, sumAbs, SUM_TOLERANCE))
            worst = max(worst, check("$tag: weighted sum", g.weighted, weighted, SUM_TOLERANCE * 97))
            g.nodes.forEachIndexed { k, v ->
                worst =
                    max(
                        worst,
                        check(
                            "$tag: node ${k * MEDIUM_STRIDE}",
                            v,
                            m.grid[k * MEDIUM_STRIDE].toDouble(),
                            NODE_TOLERANCE,
                        ),
                    )
            }
            g.med.forEachIndexed { k, v ->
                worst =
                    max(
                        worst,
                        check("$tag: med $k", v, m.med(MEDIUM_POINTS[2 * k], MEDIUM_POINTS[2 * k + 1]), NODE_TOLERANCE),
                    )
            }
        }
        println("medium: worst deviation $worst")
    }

    @Test
    fun `contours match the engine still and under a wave`() {
        assertEquals(48, CONTOUR_GOLDENS.size)
        val wave = FieldMedium(390.0, 844.0)
        wave.wave(195.0, 232.0, 0.0, sign = 1.0)
        wave.prune(120.0)
        wave.fill(120.0)
        val still = FieldMedium(390.0, 844.0)
        var worst = 0.0
        for (g in CONTOUR_GOLDENS) {
            val m = if (g.waving) wave else still
            val amp = if (m.waving) FieldEngineConstants.AMP else 0.0
            val pts = contourPoints(g.x, g.y, g.w, g.h, g.r, g.base, amp, m::med, g.swellOnly)
            val tag = "${g.name} base ${g.base}${if (g.waving) " waving" else ""}"
            assertEquals(g.points.size, pts.size, "$tag: vertex count")
            g.points.forEachIndexed { i, v ->
                worst =
                    max(worst, check("$tag: coordinate $i", v, pts[i], VERTEX_TOLERANCE))
            }
        }
        println("contours: worst deviation $worst")
    }

    @Test
    fun `light matches the engine over the prototype's scene`() {
        assertEquals(4, LIGHT_GOLDENS.size)
        for (g in LIGHT_GOLDENS) {
            val m = FieldMedium(390.0, 844.0)
            if (g.waving) {
                m.wave(195.0, 380.0, 1000.0, sign = 1.0)
                m.prune(1090.0)
                m.fill(1090.0)
            }
            val light = FieldLight(390.0, 844.0)
            light.fill(g.prims, g.ct, m)
            assertEquals(g.lit, light.lit, "${g.name}: lit")
            var sum = 0.0
            for (v in light.level) sum += v.toDouble()
            check("${g.name}: level sum", g.sum, sum, SUM_TOLERANCE)
            g.nodes.forEachIndexed {
                k,
                v,
                ->
                check("${g.name}: level ${k * 53}", v, light.level[k * 53].toDouble(), NODE_TOLERANCE)
            }
            val alpha = Base64.decode(g.alpha)
            val waveAlpha = Base64.decode(g.waveAlpha)
            assertEquals(alpha.size, light.alpha.size, "${g.name}: alpha size")
            var off = 0
            var worst = 0
            for (i in alpha.indices) {
                val d = abs((alpha[i].toInt() and 0xFF) - (light.alpha[i].toInt() and 0xFF))
                if (d != 0) off++
                worst = max(worst, d)
            }
            if (g.waving) {
                for (i in waveAlpha.indices) {
                    val d = abs((waveAlpha[i].toInt() and 0xFF) - (light.waveAlpha[i].toInt() and 0xFF))
                    if (d != 0) off++
                    worst = max(worst, d)
                }
            }
            println("light ${g.name}: $off bytes off, worst by $worst")
            assertTrue(worst <= ALPHA_TOLERANCE && off <= ALPHA_OFF_MAX, "${g.name}: $off bytes off, worst by $worst")
        }
    }

    @Test
    fun `tweens ease as the engine eases them`() {
        fun sample(
            reduced: Boolean,
            keep: Boolean,
        ): List<Double> {
            val tw = FieldTween(0.0)
            tw.at(0.0, 280.0, 0.0, reduced, keep)
            return (100..420 step 20).map { tw.at(1.0, 280.0, it.toDouble(), reduced, keep) }
        }
        assertEquals(TWEEN_GOLDEN.toList(), sample(reduced = false, keep = false))
        assertEquals(TWEEN_REDUCED_GOLDEN.toList(), sample(reduced = true, keep = false))
        assertEquals(TWEEN_REDUCED_KEEP_GOLDEN.toList(), sample(reduced = true, keep = true))
    }

    @Test
    fun `the hash and the noise match the engine`() {
        var worst = 0.0
        for (k in HASH_GOLDEN.indices) {
            val x = NOISE_POINTS[2 * k]
            val y = NOISE_POINTS[2 * k + 1]
            worst = max(worst, check("h2($x, $y)", HASH_GOLDEN[k], fieldHash(x, y), HASH_TOLERANCE))
            worst = max(worst, check("noise($x, $y)", NOISE_GOLDEN[k], fieldNoise(x, y), HASH_TOLERANCE))
        }
        println("hash and noise: worst deviation $worst")
    }

    private companion object {
        /** The grid and the light level are `Float32` in both, summed in the same order: exact. */
        const val SUM_TOLERANCE = 0.0
        const val NODE_TOLERANCE = 0.0

        /**
         * A corner vertex is `r · cos(a)`; the JVM's `cos` and V8's differ in the last bit (2.8e-14 dp
         * measured), far under anything a screen shows.
         */
        const val VERTEX_TOLERANCE = 1e-9

        /** `sin` in the hash differs in the last bit and the 43758.5453 multiplier carries it: 1.6e-12 measured. */
        const val HASH_TOLERANCE = 1e-9

        /** Every alpha byte of the light and the wave images: exact. */
        const val ALPHA_TOLERANCE = 0
        const val ALPHA_OFF_MAX = 0
    }
}
