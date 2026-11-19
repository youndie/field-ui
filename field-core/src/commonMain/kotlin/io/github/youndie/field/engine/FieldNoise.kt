package io.github.youndie.field.engine

import kotlin.math.floor
import kotlin.math.sin

/**
 * The engine's `h2(x, y)`: `fract(sin(127.1x + 311.7y) · 43758.5453)`. A `sin` that differs in the last
 * bit between platforms moves the hash by about 4·10⁴ ulp, which is why the goldens hold it on every
 * target (research H2).
 */
internal fun fieldHash(
    x: Double,
    y: Double,
): Double {
    val n = sin(x * 127.1 + y * 311.7) * 43758.5453
    return n - floor(n)
}

/** The engine's `noise(x, y)`: value noise on [fieldHash] with a smoothstep blend. */
internal fun fieldNoise(
    x: Double,
    y: Double,
): Double {
    val xi = floor(x)
    val yi = floor(y)
    val xf = x - xi
    val yf = y - yi
    val u = xf * xf * (3 - 2 * xf)
    val v = yf * yf * (3 - 2 * yf)
    val a = fieldHash(xi, yi)
    val b = fieldHash(xi + 1, yi)
    val c = fieldHash(xi, yi + 1)
    val d = fieldHash(xi + 1, yi + 1)
    return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v
}

/**
 * [fieldNoise] over one frame's cells with the hash of every lattice corner computed once: a lattice of
 * [cols] × [rows] corners starting at ([x0], [y0]), each `fieldHash` of the same integer-valued arguments
 * [fieldNoise] would pass, so every value is [fieldNoise]'s to the bit (B-05). The light evaluates the noise
 * twice for each lit cell, four hashes each; the lattice holds a few hundred.
 */
internal class NoiseLattice {
    private var x0 = 0.0
    private var y0 = 0.0
    private var cols = 0
    private var rows = 0
    private var hash = DoubleArray(0)

    /** Covers every `noise(x, y)` with x in [xMin, xMax] and y in [yMin, yMax]. */
    fun cover(
        xMin: Double,
        xMax: Double,
        yMin: Double,
        yMax: Double,
    ) {
        x0 = floor(xMin)
        y0 = floor(yMin)
        cols = (floor(xMax) - x0).toInt() + 2
        rows = (floor(yMax) - y0).toInt() + 2
        if (hash.size < cols * rows) hash = DoubleArray(cols * rows)
        for (j in 0 until rows) {
            for (i in 0 until cols) hash[j * cols + i] = fieldHash(x0 + i, y0 + j)
        }
    }

    fun noise(
        x: Double,
        y: Double,
    ): Double {
        val xi = floor(x)
        val yi = floor(y)
        val xf = x - xi
        val yf = y - yi
        val u = xf * xf * (3 - 2 * xf)
        val v = yf * yf * (3 - 2 * yf)
        val k = (yi - y0).toInt() * cols + (xi - x0).toInt()
        val a = hash[k]
        val b = hash[k + 1]
        val c = hash[k + cols]
        val d = hash[k + cols + 1]
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v
    }
}
