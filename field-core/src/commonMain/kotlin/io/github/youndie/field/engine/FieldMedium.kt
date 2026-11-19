package io.github.youndie.field.engine

import io.github.youndie.field.engine.FieldEngineConstants.ATTACK
import io.github.youndie.field.engine.FieldEngineConstants.CELL
import io.github.youndie.field.engine.FieldEngineConstants.FALLOFF_POWER
import io.github.youndie.field.engine.FieldEngineConstants.LIFE_PAD
import io.github.youndie.field.engine.FieldEngineConstants.LOCAL_LIFE
import io.github.youndie.field.engine.FieldEngineConstants.LOCAL_RADIUS
import io.github.youndie.field.engine.FieldEngineConstants.LOCAL_SHARE
import io.github.youndie.field.engine.FieldEngineConstants.MAX_IMPULSES
import io.github.youndie.field.engine.FieldEngineConstants.RING_ENVELOPE
import io.github.youndie.field.engine.FieldEngineConstants.TWO_PI
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_DAMP
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_LENGTH
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_PERIOD
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_R0
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_REACH
import io.github.youndie.field.engine.FieldEngineConstants.WAVE_SPEED
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * One impulse of the medium, as the engine's `wave` builds it (research §1.3). [t0] is in ms on the
 * host's clock; [local] adds the ringing term at the source.
 */
internal class FieldImpulse(
    val x: Double,
    val y: Double,
    val t0: Double,
    val sign: Double = 1.0,
    val amp: Double = 1.0,
    val lam: Double = WAVE_LENGTH,
    val speed: Double = WAVE_SPEED,
    val reach: Double = WAVE_REACH,
    val local: Boolean = true,
) {
    /** Seconds: `max((reach - r0 + lam) / speed + 0.1, local ? damp · 4.5 : 0)`. */
    val life: Double = max((reach - WAVE_R0 + lam) / speed + LIFE_PAD, if (local) WAVE_DAMP * LOCAL_LIFE else 0.0)
}

/**
 * The medium of one screen (research §1.3, D5): analytic impulses summed on a grid of [CELL] dp and
 * read bilinearly. A port of the engine's `wave`, `fillGrid` and `med`; the grid is a `FloatArray`
 * because the engine's is a `Float32Array`, and every node is rounded to it as the engine's is.
 */
internal class FieldMedium(
    val width: Double,
    val height: Double,
) {
    val gridWidth: Int = ceil(width / CELL).toInt() + 2
    val gridHeight: Int = ceil(height / CELL).toInt() + 2
    val grid: FloatArray = FloatArray(gridWidth * gridHeight)

    private val impulses = ArrayList<FieldImpulse>()

    /** The engine's `s.wave`: whether the grid holds a wave. */
    var waving: Boolean = false
        private set

    val live: List<FieldImpulse> get() = impulses

    /** The engine's `wave(x, y, o)`: under reduced motion it adds nothing. [delay] is in ms. */
    fun wave(
        x: Double,
        y: Double,
        nowMs: Double,
        sign: Double = 1.0,
        amp: Double = 1.0,
        lam: Double = WAVE_LENGTH,
        speed: Double = WAVE_SPEED,
        reach: Double = WAVE_REACH,
        local: Boolean = true,
        delay: Double = 0.0,
        reducedMotion: Boolean = false,
    ) {
        if (reducedMotion) return
        impulses += FieldImpulse(x, y, nowMs + delay, sign, amp, lam, speed, reach, local)
        if (impulses.size > MAX_IMPULSES) impulses.removeAt(0)
    }

    /** The engine's `frame`: impulses whose life has passed at [tMs] are dropped. */
    fun prune(tMs: Double) {
        impulses.removeAll { (tMs - it.t0) / 1000 >= it.life }
    }

    /** Drops every impulse: the engine under reduced motion keeps none. */
    fun clear() {
        impulses.clear()
    }

    /** The engine's `fillGrid(t)`. */
    fun fill(tMs: Double) {
        val n = impulses.size
        if (n == 0) {
            if (waving) grid.fill(0f)
            waving = false
            return
        }
        waving = true
        var i = 0
        for (j in 0 until gridHeight) {
            val y = j * CELL
            for (ii in 0 until gridWidth) {
                val x = ii * CELL
                var m = 0.0
                for (q in 0 until n) {
                    val im = impulses[q]
                    val age = (tMs - im.t0) / 1000
                    if (age < 0) continue
                    val dx = x - im.x
                    val dy = y - im.y
                    val r = sqrt(dx * dx + dy * dy)
                    if (r > im.reach + im.lam) continue
                    val att = if (age < ATTACK) age / ATTACK else 1.0
                    val u = (r - WAVE_R0 - im.speed * age) / im.lam
                    val ring = cos(TWO_PI * u) * exp(-u * u * RING_ENVELOPE)
                    val rr = r / im.reach
                    val f = if (rr < 1) (1 - rr).pow(FALLOFF_POWER) else 0.0
                    var v = ring * f
                    if (im.local) {
                        val lr = r / (im.lam * LOCAL_RADIUS)
                        v -= LOCAL_SHARE * exp(-age / WAVE_DAMP) * cos(TWO_PI * age / WAVE_PERIOD) * exp(-lr * lr)
                    }
                    m += im.sign * im.amp * att * v
                }
                grid[i] =
                    (
                        if (m > 1) {
                            1.0
                        } else if (m < -1) {
                            -1.0
                        } else {
                            m
                        }
                    ).toFloat()
                i++
            }
        }
    }

    /** The engine's `med(x, y)`: the grid read bilinearly, 0 when nothing waves. */
    fun med(
        px: Double,
        py: Double,
    ): Double {
        if (!waving) return 0.0
        val x =
            if (px < 0) {
                0.0
            } else if (px > width) {
                width
            } else {
                px
            }
        val y =
            if (py < 0) {
                0.0
            } else if (py > height) {
                height
            } else {
                py
            }
        val gx = x / CELL
        val gy = y / CELL
        val gi = gx.toInt()
        val gj = gy.toInt()
        val tx = gx - gi
        val ty = gy - gj
        val b = gj * gridWidth + gi
        val g = grid
        val gw = gridWidth
        return (g[b] * (1 - tx) + g[b + 1] * tx) * (1 - ty) + (g[b + gw] * (1 - tx) + g[b + gw + 1] * tx) * ty
    }
}
