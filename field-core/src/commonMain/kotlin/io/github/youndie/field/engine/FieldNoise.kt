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
