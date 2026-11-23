package io.github.youndie.field.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * An OKLCH colour as sRGB, each channel clipped to 0…1 and rounded to 8 bits, as Chrome draws and stores it (B-56). A
 * colour outside sRGB is clipped per channel, not reduced in chroma: the design's own light cyan, oklch(0.52 0.13 238),
 * lies outside it, and its hex `#0071AA` is the clipped one (a chroma reduction gives `#0071A3`).
 */
internal fun oklchToSrgb(
    l: Double,
    c: Double,
    h: Double,
): Color {
    val a = c * cos(h * PI / 180)
    val b = c * sin(h * PI / 180)
    val l1 = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3)
    val m1 = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3)
    val s1 = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3)
    return encode(
        doubleArrayOf(
            4.0767416621 * l1 - 3.3077115913 * m1 + 0.2309699292 * s1,
            -1.2684380046 * l1 + 2.6097574011 * m1 - 0.3413193965 * s1,
            -0.0041960863 * l1 - 0.7034186147 * m1 + 1.7076147010 * s1,
        ),
    )
}

private fun encode(rgb: DoubleArray): Color {
    val ch = rgb.map { v -> (gamma(v.coerceIn(0.0, 1.0)) * 255).roundToInt() }
    return Color(ch[0], ch[1], ch[2])
}

private fun gamma(v: Double): Double = if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1 / 2.4) - 0.055

/** [top] at [share] over [ground], per 8-bit sRGB channel, rounded: how the design derives `accentFill`. */
internal fun over(
    top: Color,
    ground: Color,
    share: Double,
): Color {
    fun mix(
        t: Float,
        g: Float,
    ): Int = ((t * 255.0).roundToInt() * share + (g * 255.0).roundToInt() * (1 - share)).roundToInt()
    return Color(mix(top.red, ground.red), mix(top.green, ground.green), mix(top.blue, ground.blue))
}

/** WCAG 2's contrast ratio of two opaque colours. */
internal fun contrast(
    a: Color,
    b: Color,
): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

private fun luminance(c: Color): Double {
    fun lin(v: Float): Double {
        val x = (v * 255.0).roundToInt() / 255.0
        return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
}
