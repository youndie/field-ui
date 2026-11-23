package io.github.youndie.field.engine

import kotlin.math.floor

/** A colour as the engine holds it: three channels 0–255, mixed as doubles and rounded only when painted. */
internal data class Rgb(
    val r: Double,
    val g: Double,
    val b: Double,
) {
    /** The engine's `mix(a, b, t)`: `this` at `t <= 0`, [to] at `t >= 1`, linear between. */
    fun mix(
        to: Rgb,
        t: Double,
    ): Rgb =
        when {
            t <= 0 -> this
            t >= 1 -> to
            else -> Rgb(r + (to.r - r) * t, g + (to.g - g) * t, b + (to.b - b) * t)
        }

    /** The engine's `css(a)` channel: `Math.round`, half toward +∞. */
    fun rounded(): IntArray = intArrayOf(jsRound(r), jsRound(g), jsRound(b))

    private fun jsRound(v: Double): Int {
        val f = floor(v)
        return (if (v - f >= 0.5) f + 1 else f).toInt()
    }
}

/**
 * One primitive of an engine scene, as `scene(t)` returns it (research §1.3): [k] is the kind — `n` a block,
 * `o` its ground variant, `x` disabled, `g` a plain fill, `l` a line, `a` an accent shape, `h` an accent at
 * 30 %, `v` a divider, `c` a flat colour, `arc` the refresh arc, `neck` a bridge — and the rest the engine's
 * own optional fields under their own names.
 */
internal class FieldPrim(
    val k: String,
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
    val r: Double,
    val s: Double? = null,
    val p: Double? = null,
    val e: Double? = null,
    val al: Double? = null,
    val lr: Double? = null,
    val o: Double? = null,
    val med: Double? = null,
    val z: Int = 0,
    val col: Rgb? = null,
    val ecol: Rgb? = null,
    val it: Double? = null,
    val ib: Double? = null,
    val cx: Double? = null,
    val cy: Double? = null,
    val rad: Double? = null,
    val a: Double? = null,
    /** A neck's left and right, top and bottom, and fillet (`neck` only). */
    val xl: Double? = null,
    val xr: Double? = null,
    val y0: Double? = null,
    val y1: Double? = null,
    val f: Double? = null,
    /**
     * The part of the primitive its ancestors leave on screen, `null` for all of it (B-110). Not the engine's: its
     * scenes never scroll. The light reads only this part.
     */
    val vis: FieldVisible? = null,
) {
    /** What the light reads of it. */
    fun light(): LightPrim = LightPrim(x, y, w, h, r, e, s ?: 0.0, p ?: 0.0, al, lr)
}

/**
 * The visible part of a primitive's rectangle in the host's coordinates, dp: [left] to [right], [top] to [bottom]
 * (B-110). [hidden] when nothing of it is on screen.
 */
internal data class FieldVisible(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
) {
    val hidden: Boolean get() = right <= left || bottom <= top
}
