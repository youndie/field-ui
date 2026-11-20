package io.github.youndie.field.engine

import io.github.youndie.field.engine.FieldEngineConstants.BREATH_DEPTH
import io.github.youndie.field.engine.FieldEngineConstants.BREATH_RATE
import io.github.youndie.field.engine.FieldEngineConstants.BRIGHT
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_FLOOR
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_GAIN
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_SCALE_A
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_SCALE_B
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_THRESHOLD
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_WEIGHT_A
import io.github.youndie.field.engine.FieldEngineConstants.CLOUD_WEIGHT_B
import io.github.youndie.field.engine.FieldEngineConstants.LIGHT_EPSILON
import io.github.youndie.field.engine.FieldEngineConstants.LIGHT_RADIUS
import io.github.youndie.field.engine.FieldEngineConstants.LIGHT_STEP
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_LIGHT_GAIN
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What the light reads of a primitive: its rectangle and radius, and the engine's `e` (emission; when
 * absent, the larger of `s` selected and `p` pressed), `al` (alpha) and `lr` (a reach factor).
 */
internal data class LightPrim(
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
    val r: Double,
    val e: Double? = null,
    val s: Double = 0.0,
    val p: Double = 0.0,
    val al: Double? = null,
    val lr: Double? = null,
)

/**
 * The light of one screen (research §1.3): a port of the engine's `light(prims)`. Each source's level on
 * a grid of [LIGHT_STEP] dp, cut by the breathing cloud mask, raised by a passing wave; written as the
 * engine writes its two low-resolution images, an accent image whose alpha is [alpha] and a
 * white-or-black image whose alpha is [waveAlpha]. Both are bytes as `Uint8ClampedArray` stores them:
 * clamped to 0–255 and rounded half to even.
 */
internal class FieldLight(
    val width: Double,
    val height: Double,
) {
    val lightWidth: Int = ceil(width / LIGHT_STEP).toInt()
    val lightHeight: Int = ceil(height / LIGHT_STEP).toInt()

    /** The engine's `s.L`, a `Float32Array`. */
    val level: FloatArray = FloatArray(lightWidth * lightHeight)

    /** The alpha channel of the engine's `limg`. */
    val alpha: ByteArray = ByteArray(lightWidth * lightHeight)

    /** The alpha channel of the engine's `wimg`; written only while the medium waves. */
    val waveAlpha: ByteArray = ByteArray(lightWidth * lightHeight)

    private val coarse = NoiseLattice()
    private val fine = NoiseLattice()

    /** The engine's `s.lit`: whether any source emitted. */
    var lit: Boolean = false
        private set

    /** [ct] is the breathing clock in seconds; [medium] is read when it waves. */
    fun fill(
        prims: List<LightPrim>,
        ct: Double,
        medium: FieldMedium,
    ) {
        val q = LIGHT_STEP
        val lw = lightWidth
        val lh = lightHeight
        val l = level
        // The sources' levels depend on the sources alone: kept while they stand still, as they do through a breath
        // and a wave that moves nothing (B-63). Recomputed, they would be the same floats.
        if (prims != levelsOf) {
            levelsOf = prims
            levelsLit = levels(prims, q, lw, lh, l)
        }
        lit = levelsLit
        mask(ct, medium, q, lw, lh, l)
    }

    private var levelsOf: List<LightPrim>? = null
    private var levelsLit = false

    /** Each source's level on the grid, the brightest kept per cell; whether any source emitted. */
    private fun levels(
        prims: List<LightPrim>,
        q: Double,
        lw: Int,
        lh: Int,
        l: FloatArray,
    ): Boolean {
        l.fill(0f)
        var any = false
        for (p in prims) {
            var e = p.e ?: max(p.s, p.p)
            if (!(e > 0.01) || (p.al != null && p.al < 0.05)) continue
            if (e > 1) e = 1.0
            any = true
            val reach = LIGHT_RADIUS * (p.lr ?: 1.0)
            val r = min(min(p.r, p.w / 2), p.h / 2)
            val cx = p.x + p.w / 2
            val cy = p.y + p.h / 2
            val hw = p.w / 2 - r
            val hh = p.h / 2 - r
            val i0 = max(0, floor((p.x - reach) / q).toInt())
            val i1 = min(lw - 1, ceil((p.x + p.w + reach) / q).toInt())
            val j0 = max(0, floor((p.y - reach) / q).toInt())
            val j1 = min(lh - 1, ceil((p.y + p.h + reach) / q).toInt())
            for (j in j0..j1) {
                val y = (j + 0.5) * q
                val qy = kotlin.math.abs(y - cy) - hh
                var i = j * lw + i0
                for (ii in i0..i1) {
                    val qx = kotlin.math.abs((ii + 0.5) * q - cx) - hw
                    val d =
                        (
                            if (qx > 0 || qy > 0) {
                                sqrt((if (qx > 0) qx * qx else 0.0) + (if (qy > 0) qy * qy else 0.0))
                            } else if (qx > qy) {
                                qx
                            } else {
                                qy
                            }
                        ) - r
                    val lv =
                        if (d <= 0) {
                            e
                        } else if (d < reach) {
                            e * (1 - d / reach) * (1 - d / reach)
                        } else {
                            0.0
                        }
                    if (lv > l[i]) l[i] = lv.toFloat()
                    i++
                }
            }
        }
        return any
    }

    /** The cloud mask over the levels, raised by the wave, written as the two images' alpha. */
    private fun mask(
        ct: Double,
        medium: FieldMedium,
        q: Double,
        lw: Int,
        lh: Int,
        l: FloatArray,
    ) {
        val lo = CLOUD_FLOOR
        val bq = BREATH_DEPTH * sin(ct * BREATH_RATE)
        val wave = medium.waving
        val wa = BRIGHT * 255
        // The two octaves' arguments are monotonic in the cell's centre, so the first and the last cell bound them.
        val xFirst = 0.5 * q
        val xLast = (lw - 0.5) * q
        val yFirst = 0.5 * q
        val yLast = (lh - 0.5) * q
        coarse.cover(
            xFirst / CLOUD_SCALE_A - ct * 0.16,
            xLast / CLOUD_SCALE_A - ct * 0.16,
            yFirst / CLOUD_SCALE_A + ct * 0.05,
            yLast / CLOUD_SCALE_A + ct * 0.05,
        )
        fine.cover(
            xFirst / CLOUD_SCALE_B + ct * 0.22 + 9.2,
            xLast / CLOUD_SCALE_B + ct * 0.22 + 9.2,
            yFirst / CLOUD_SCALE_B - ct * 0.12 + 4.7,
            yLast / CLOUD_SCALE_B - ct * 0.12 + 4.7,
        )
        var i = 0
        for (j in 0 until lh) {
            val yy = (j + 0.5) * q
            for (ii in 0 until lw) {
                var v = l[i].toDouble()
                var a = 0.0
                val xx = (ii + 0.5) * q
                var am = 0.0
                if (wave) {
                    am = medium.med(xx, yy)
                    if (am < 0) am = -am
                }
                if (v > LIGHT_EPSILON) {
                    var cl =
                        CLOUD_WEIGHT_A * coarse.noise(xx / CLOUD_SCALE_A - ct * 0.16, yy / CLOUD_SCALE_A + ct * 0.05) +
                            CLOUD_WEIGHT_B *
                            fine.noise(xx / CLOUD_SCALE_B + ct * 0.22 + 9.2, yy / CLOUD_SCALE_B - ct * 0.12 + 4.7)
                    cl = (cl - CLOUD_THRESHOLD - bq) * CLOUD_GAIN
                    if (cl < 0) {
                        cl = 0.0
                    } else if (cl > 1) {
                        cl = 1.0
                    }
                    val cm = lo + (1 - lo) * cl
                    v *= 1 + WAVE_LIGHT_GAIN * am
                    if (v > 1) v = 1.0
                    a = v * (cm + (1 - cm) * v * v * v)
                }
                alpha[i] = clampedByte(a * 255)
                if (wave) waveAlpha[i] = clampedByte(am * wa)
                i++
            }
        }
    }
}

/** A value as `Uint8ClampedArray` stores it: clamped to 0–255, rounded half to even. */
internal fun clampedByte(v: Double): Byte {
    if (v.isNaN() || v <= 0) return 0
    if (v >= 255) return 255.toByte()
    return round(v).toInt().toByte()
}
