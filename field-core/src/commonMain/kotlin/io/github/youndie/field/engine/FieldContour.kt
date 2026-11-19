package io.github.youndie.field.engine

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The engine's `pts(p, base, swellOnly)` (research §1.3): the contour of a rounded rectangle as a
 * closed polyline, `x, y` pairs, sides in steps of at most 6 dp and corners in steps of at most 3 dp of
 * arc, every vertex moved by `amp · med(x, y)` along its normal. [base] grows the rectangle outward (a
 * press passes `-press · p`); [swellOnly] lets lines and thin accents move outward only. [amp] is 0 when
 * the primitive ignores the medium or nothing waves, as the engine's `p.med === 0 || !s.wave`.
 *
 * The engine's own constants are kept as it writes them: 1.5708 and 3.1416 for π/2 and π.
 */
internal fun contourPoints(
    x: Double,
    y: Double,
    w: Double,
    h: Double,
    r: Double,
    base: Double,
    amp: Double,
    med: (Double, Double) -> Double,
    swellOnly: Boolean = false,
): DoubleArray {
    var x0 = x - base
    var y0 = y - base
    var ww = w + 2 * base
    var hh = h + 2 * base
    if (ww < 0.2) {
        x0 += ww / 2 - 0.1
        ww = 0.2
    }
    if (hh < 0.2) {
        y0 += hh / 2 - 0.1
        hh = 0.2
    }
    val rr = max(0.01, min(min(r + base, ww / 2), hh / 2))
    val x1 = x0 + ww
    val y1 = y0 + hh
    val out = ArrayList<Double>(256)

    fun put(
        px: Double,
        py: Double,
        nx: Double,
        ny: Double,
    ) {
        var o = 0.0
        if (amp != 0.0) {
            o = amp * med(px, py)
            if (swellOnly && o < 0) o = 0.0
        }
        out += px + nx * o
        out += py + ny * o
    }

    fun side(
        ax: Double,
        ay: Double,
        bx: Double,
        by: Double,
        nx: Double,
        ny: Double,
    ) {
        val n = max(1.0, ceil((abs(bx - ax) + abs(by - ay)) / 6)).toInt()
        for (i in 0..n) put(ax + (bx - ax) * i / n, ay + (by - ay) * i / n, nx, ny)
    }

    fun corner(
        cx: Double,
        cy: Double,
        a0: Double,
    ) {
        val n = max(1.0, ceil(rr * 1.5708 / 3)).toInt()
        for (i in 1 until n) {
            val a = a0 + 1.5708 * i / n
            val ca = cos(a)
            val sa = sin(a)
            put(cx + rr * ca, cy + rr * sa, ca, sa)
        }
    }

    side(x0 + rr, y0, x1 - rr, y0, 0.0, -1.0)
    corner(x1 - rr, y0 + rr, -1.5708)
    side(x1, y0 + rr, x1, y1 - rr, 1.0, 0.0)
    corner(x1 - rr, y1 - rr, 0.0)
    side(x1 - rr, y1, x0 + rr, y1, 0.0, 1.0)
    corner(x0 + rr, y1 - rr, 1.5708)
    side(x0, y1 - rr, x0, y0 + rr, -1.0, 0.0)
    corner(x0 + rr, y0 + rr, 3.1416)
    return out.toDoubleArray()
}
