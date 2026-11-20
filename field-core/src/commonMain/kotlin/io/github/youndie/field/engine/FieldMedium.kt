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
import kotlin.math.floor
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
        cache.clear()
    }

    /** Each node's sum before it is clamped and stored, in the engine's order over impulses. */
    private val sums = DoubleArray(gridWidth * gridHeight)

    /**
     * What a node keeps of an impulse for the impulse's whole life (B-63): an impulse never moves and never changes its
     * reach, so each node's `r - r0`, its falloff `(1 - r / reach)^1.2` and its `exp(-lr²)` are the same every frame.
     * They are computed here once, by the same expressions the frame used, and the frame reads them: the values are
     * the engine's to the bit, without a `pow`, a `sqrt` and an `exp` per node per frame.
     */
    private class Reached(
        val index: IntArray,
        val fromR0: DoubleArray,
        val falloff: DoubleArray,
        val near: DoubleArray,
    )

    private val cache = HashMap<FieldImpulse, Reached>()

    /** The nodes within [im]'s reach plus a wavelength, which the engine also skips beyond. */
    private fun reached(im: FieldImpulse): Reached {
        val gw = gridWidth
        val limit = im.reach + im.lam
        val i0 = maxOf(0, floor((im.x - limit) / CELL).toInt())
        val i1 = minOf(gw - 1, ceil((im.x + limit) / CELL).toInt())
        val j0 = maxOf(0, floor((im.y - limit) / CELL).toInt())
        val j1 = minOf(gridHeight - 1, ceil((im.y + limit) / CELL).toInt())
        val cap = maxOf(0, (i1 - i0 + 1) * (j1 - j0 + 1))
        val index = IntArray(cap)
        val fromR0 = DoubleArray(cap)
        val falloff = DoubleArray(cap)
        val near = DoubleArray(cap)
        var k = 0
        for (j in j0..j1) {
            val dy = j * CELL - im.y
            var i = j * gw + i0
            for (ii in i0..i1) {
                val dx = ii * CELL - im.x
                val r = sqrt(dx * dx + dy * dy)
                if (r <= limit) {
                    index[k] = i
                    fromR0[k] = r - WAVE_R0
                    val rr = r / im.reach
                    falloff[k] = if (rr < 1) (1 - rr).pow(FALLOFF_POWER) else 0.0
                    if (im.local) {
                        val lr = r / (im.lam * LOCAL_RADIUS)
                        near[k] = exp(-lr * lr)
                    }
                    k++
                }
                i++
            }
        }
        return Reached(index.copyOf(k), fromR0.copyOf(k), falloff.copyOf(k), near.copyOf(k))
    }

    /**
     * The engine's `fillGrid(t)`. Each impulse visits only the nodes within its reach plus a wavelength, which
     * the engine also skips (`if (r > im.reach + im.lam) continue`); a node keeps the impulses' contributions in
     * the engine's order, and the factors of the impulse alone are multiplied in the engine's order too, so every
     * stored value is the engine's to the bit (B-05; held by `EngineGoldenTest`).
     */
    fun fill(tMs: Double) {
        val n = impulses.size
        if (n == 0) {
            if (waving) grid.fill(0f)
            waving = false
            return
        }
        waving = true
        sums.fill(0.0)
        for (q in 0 until n) {
            val im = impulses[q]
            val age = (tMs - im.t0) / 1000
            if (age < 0) continue
            val att = if (age < ATTACK) age / ATTACK else 1.0
            // `im.sign * im.amp * att * v` and `0.7 * exp(-age / damp) * cos(…) * exp(-lr²)`, evaluated left to
            // right as the engine evaluates them: the leading products are the impulse's own.
            val gain = im.sign * im.amp * att
            val localGain = LOCAL_SHARE * exp(-age / WAVE_DAMP) * cos(TWO_PI * age / WAVE_PERIOD)
            val speedAge = im.speed * age
            val nodes = cache.getOrPut(im) { reached(im) }
            val index = nodes.index
            val fromR0 = nodes.fromR0
            val falloff = nodes.falloff
            val near = nodes.near
            for (k in index.indices) {
                val u = (fromR0[k] - speedAge) / im.lam
                val ring = cos(TWO_PI * u) * exp(-u * u * RING_ENVELOPE)
                var v = ring * falloff[k]
                if (im.local) v -= localGain * near[k]
                sums[index[k]] += gain * v
            }
        }
        if (cache.size > n) cache.keys.retainAll(impulses.toSet())
        for (i in grid.indices) {
            val m = sums[i]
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
        }
    }

    /**
     * Whether [med] reads exactly 0 everywhere in the box from ([x0], [y0]) to ([x1], [y1]): every grid node a
     * bilinear read there can touch holds 0 (B-63). A contour drawn there is the still polyline, frame after frame.
     */
    fun quiet(
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
    ): Boolean {
        if (!waving) return true
        val i0 = (x0.coerceIn(0.0, width) / CELL).toInt()
        val i1 = minOf(gridWidth - 1, (x1.coerceIn(0.0, width) / CELL).toInt() + 1)
        val j0 = (y0.coerceIn(0.0, height) / CELL).toInt()
        val j1 = minOf(gridHeight - 1, (y1.coerceIn(0.0, height) / CELL).toInt() + 1)
        for (j in j0..j1) {
            val row = j * gridWidth
            for (i in i0..i1) if (grid[row + i] != 0f) return false
        }
        return true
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
