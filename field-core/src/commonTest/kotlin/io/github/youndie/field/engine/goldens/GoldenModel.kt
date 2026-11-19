package io.github.youndie.field.engine.goldens

import io.github.youndie.field.engine.LightPrim

/** One medium snapshot: an event at (195, 420) at 0 ms, the grid filled at [t] ms. */
internal class MediumGolden(
    val event: String,
    val t: Double,
    val live: Int,
    val sum: Double,
    val sumAbs: Double,
    val weighted: Double,
    val nodes: DoubleArray,
    val med: DoubleArray,
)

/** One contour: `pts` of a primitive at [base], with or without the tap at (195, 232) at 120 ms. */
internal class ContourGolden(
    val name: String,
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
    val r: Double,
    val base: Double,
    val swellOnly: Boolean,
    val waving: Boolean,
    val points: DoubleArray,
)

/**
 * One light frame over the prototype's scene at 1000 ms, breath clock [ct]; when [waving], a tap at
 * (195, 380) at 1000 ms with the grid filled at 1090 ms. [alpha] and [waveAlpha] are base64 bytes.
 */
internal class LightGolden(
    val name: String,
    val ct: Double,
    val waving: Boolean,
    val accent: IntArray,
    val brightSign: Int,
    val lit: Boolean,
    val prims: List<LightPrim>,
    val sum: Double,
    val nodes: DoubleArray,
    val alpha: String,
    val waveAlpha: String,
)
