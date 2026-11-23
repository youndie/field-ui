package io.github.youndie.field.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldLight
import io.github.youndie.field.engine.FieldMedium
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.Paints
import io.github.youndie.field.engine.Rgb
import io.github.youndie.field.engine.contourPoints
import io.github.youndie.field.engine.neckCommands
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The engine's paints for one theme and accent: `cfg().themes[t]` and `cfg().accents[t][a]`. */
internal data class FieldPaints(
    val ground: Rgb,
    val fill: Rgb,
    val edge: Rgb,
    val divider: Rgb,
    val accent: Rgb,
    val accentDim: Rgb,
    /** 1 in the dark theme (the medium brightens), -1 in the light one (it darkens). */
    val brightSign: Int,
    /** The light's share on the ground: the design's `light.ground` in the dark theme, less in the light one (B-115). */
    val groundLight: Double = FieldEngineConstants.LIGHT_GROUND,
) {
    companion object {
        /** The theme's colours as the engine's paints: the tokens and `cfg()` agree on every one (B-07). */
        fun of(
            colors: FieldColors,
            mode: FieldMode,
        ): FieldPaints =
            FieldPaints(
                ground = colors.ground.rgb(),
                fill = colors.surface.rgb(),
                edge = colors.line.rgb(),
                divider = colors.divider.rgb(),
                accent = colors.accent.rgb(),
                accentDim = colors.accentFill.rgb(),
                brightSign = if (mode == FieldMode.Dark) 1 else -1,
                groundLight =
                    if (mode ==
                        FieldMode.Dark
                    ) {
                        FieldEngineConstants.LIGHT_GROUND
                    } else {
                        LIGHT_THEME_GROUND_LIGHT
                    },
            )
    }
}

/**
 * The light's share on the light theme's ground, against the design's `light.ground` of 0.34 in both (B-115, the
 * owner's look on a phone): on a pale ground the accent's cloud darkens rather than brightens, and at 0.34 it read
 * as a heavy smudge round every lit control. The light on fills and edges is the design's.
 */
internal const val LIGHT_THEME_GROUND_LIGHT: Double = 0.2

/** A theme colour as the engine holds it: whole channels 0–255. */
internal fun Color.rgb(): Rgb =
    Rgb(
        (red * 255).roundToInt().toDouble(),
        (green * 255).roundToInt().toDouble(),
        (
            blue *
                255
        ).roundToInt().toDouble(),
    )

/**
 * The two low-resolution images the engine draws from its light, built from a [FieldLight] after its `fill`:
 * the accent at the light's alpha, and white (dark theme) or black (light theme) at the wave's.
 */
internal class LightImages(
    val light: ImageBitmap,
    val wave: ImageBitmap?,
) {
    companion object {
        fun of(
            light: FieldLight,
            paints: FieldPaints,
            waving: Boolean,
            reuse: LightImages? = null,
        ): LightImages {
            val n = light.lightWidth * light.lightHeight
            val ac = paints.accent.rounded()
            val lb = ByteArray(n * 4)
            for (i in 0 until n) {
                lb[i * 4] = ac[0].toByte()
                lb[i * 4 + 1] = ac[1].toByte()
                lb[i * 4 + 2] = ac[2].toByte()
                lb[i * 4 + 3] = light.alpha[i]
            }
            val wave =
                if (waving) {
                    val wv = (if (paints.brightSign > 0) 255 else 0).toByte()
                    val wb = ByteArray(n * 4)
                    for (i in 0 until n) {
                        wb[i * 4] = wv
                        wb[i * 4 + 1] = wv
                        wb[i * 4 + 2] = wv
                        wb[i * 4 + 3] = light.waveAlpha[i]
                    }
                    rgbaImage(light.lightWidth, light.lightHeight, wb, reuse?.wave)
                } else {
                    null
                }
            return LightImages(rgbaImage(light.lightWidth, light.lightHeight, lb, reuse?.light), wave)
        }
    }
}

internal fun Rgb.color(alpha: Float = 1f): Color {
    val c = rounded()
    return Color(c[0], c[1], c[2], (alpha * 255 + 0.5f).toInt().coerceIn(0, 255))
}

private fun DoubleArray.path(into: Path = Path()): Path {
    into.moveTo(this[0].toFloat(), this[1].toFloat())
    var i = 2
    while (i < size) {
        into.lineTo(this[i].toFloat(), this[i + 1].toFloat())
        i += 2
    }
    into.close()
    return into
}

/**
 * Contours that do not move: while the medium is still, a primitive's polyline depends on its rectangle,
 * radius and squash alone, so its [Path] is built once and reused until the scene changes (B-05: the
 * breathing frame redraws the same contours twenty times a second). Keyed by the primitive's identity.
 */
internal class StillPaths {
    private var scene: List<FieldPrim>? = null
    private val paths = HashMap<Any, Path>()

    fun get(
        prims: List<FieldPrim>,
        key: Any,
        still: Boolean,
        build: () -> DoubleArray,
    ): Path {
        if (!still) return build().path()
        if (prims !== scene) {
            paths.clear()
            scene = prims
        }
        return paths.getOrPut(key) { build().path() }
    }
}

private data class Inner(
    val prim: FieldPrim,
)

private data class Outer(
    val prim: FieldPrim,
)

/**
 * With [lightOnly] — only the light: on the ground and clipped to the fills, edges and lines, for a layer of
 * its own over a still scene (B-05).
 *
 * A port of the engine's `paint(prims)` and `layer(prims, z)` (research §1.3): the ground, the light over it,
 * then per layer the blocks, fills, lines, dividers and flat colours, the light clipped to the fills, the edge
 * rings and the lines, the medium's brightness clipped to every contour, and the accent shapes last. A 50 %
 * black scrim sits under layer 1 at [scrim].
 *
 * The first draw, built to measure the frame's cost (B-05). The contour and the light items (B-10, B-11) make
 * it the kit's.
 */
internal fun DrawScope.paintField(
    prims: List<FieldPrim>,
    medium: FieldMedium,
    light: FieldLight,
    images: LightImages,
    paints: FieldPaints,
    reducedMotion: Boolean = false,
    scrim: Double = 0.0,
    still: StillPaths = StillPaths(),
    lightOnly: Boolean = false,
) {
    val c = FieldEngineConstants
    if (!lightOnly) drawRect(paints.ground.color())
    val lightSize = IntSize((light.lightWidth * c.LIGHT_STEP).toInt(), (light.lightHeight * c.LIGHT_STEP).toInt())
    if (light.lit) drawLightImage(images.light, lightSize, paints.groundLight)
    val zmax = prims.maxOfOrNull { it.z } ?: 0
    for (z in 0..zmax) {
        if (!lightOnly && z == 1 && scrim > 0.004) drawRect(Color.Black.copy(alpha = (0.5 * scrim).toFloat()))
        layer(prims, z, medium, light, images, lightSize, paints, reducedMotion, still, lightOnly)
    }
}

private fun DrawScope.drawLightImage(
    image: ImageBitmap,
    size: IntSize,
    alpha: Double,
) {
    drawImage(
        image,
        IntOffset.Zero,
        IntSize(image.width, image.height),
        IntOffset.Zero,
        size,
        alpha.toFloat(),
        filterQuality = FilterQuality.Low,
    )
}

private fun DrawScope.layer(
    prims: List<FieldPrim>,
    z: Int,
    medium: FieldMedium,
    light: FieldLight,
    images: LightImages,
    lightSize: IntSize,
    paints: FieldPaints,
    red: Boolean,
    still: StillPaths,
    lightOnly: Boolean,
) {
    val c = FieldEngineConstants
    val ew = c.EDGE_WIDTH
    val fills = Path()
    val rings = Path().apply { fillType = PathFillType.EvenOdd }
    val lines = Path()
    val all = Path()
    var anyFill = false
    var anyRing = false
    var anyLine = false
    var anyAll = false
    val acc = ArrayList<FieldPrim>()
    val lift = if (paints.brightSign > 0) Rgb(255.0, 255.0, 255.0) else Rgb(0.0, 0.0, 0.0)
    val med = medium::med
    for (p in prims) {
        if (p.z != z) continue
        val al = p.al ?: 1.0
        if (al < c.ALPHA_SHOWN) continue
        if (p.k == "a" || p.k == "h") {
            acc += p
            continue
        }
        val alpha = al.toFloat()
        val base = (p.o ?: 0.0) - c.PRESS * (p.p ?: 0.0)
        val amp = if (p.med == 0.0 || !medium.waving) 0.0 else c.AMP
        when (p.k) {
            "n", "o", "x" -> {
                val sel = p.s ?: 0.0
                val pr = p.p ?: 0.0
                val q1 = max(sel, pr * 0.9)
                val q2 = max(sel, min(1.0, pr * 1.8))
                val f0 =
                    if (p.k ==
                        "o"
                    ) {
                        paints.ground
                    } else if (p.k == "x") {
                        paints.ground.mix(paints.fill, 0.5)
                    } else {
                        paints.fill
                    }
                val e0 = if (p.k == "x") paints.ground.mix(paints.edge, 0.4) else paints.edge
                val it = p.it ?: ew
                val ib = p.ib ?: ew
                val o =
                    still.get(
                        prims,
                        Outer(p),
                        amp == 0.0,
                    ) { contourPoints(p.x, p.y, p.w, p.h, p.r, base, amp, med) }
                val n =
                    still.get(prims, Inner(p), amp == 0.0) {
                        contourPoints(
                            p.x + ew,
                            p.y + it,
                            p.w - 2 * ew,
                            p.h - it - ib,
                            max(p.r - ew, 0.01),
                            base,
                            amp,
                            med,
                        )
                    }
                if (!lightOnly) drawPath(o, (p.ecol ?: e0.mix(paints.accent, q2)).color(), alpha)
                val fillColour = (p.col ?: f0.mix(paints.accentDim, q1)).mix(lift, if (red) c.BRIGHT * pr else 0.0)
                if (!lightOnly) drawPath(n, fillColour.color(), alpha)
                if (p.k != "x" && p.col == null && q1 < 0.5 && al > 0.5) {
                    fills.addPath(n)
                    rings.addPath(o)
                    rings.addPath(n)
                    anyFill = true
                    anyRing = true
                }
                if (p.k != "x") {
                    all.addPath(o)
                    anyAll = true
                }
            }

            "g" -> {
                val o =
                    still.get(
                        prims,
                        Outer(p),
                        amp == 0.0,
                    ) { contourPoints(p.x, p.y, p.w, p.h, p.r, base, amp, med) }
                if (!lightOnly) drawPath(o, (p.col ?: paints.fill).color(), alpha)
                if (p.col == null) {
                    fills.addPath(o)
                    anyFill = true
                }
                all.addPath(o)
                anyAll = true
            }

            "l" -> {
                val o =
                    still.get(prims, Outer(p), amp == 0.0) {
                        contourPoints(p.x, p.y, p.w, p.h, p.r, base, amp, med, swellOnly = true)
                    }
                if (!lightOnly) drawPath(o, (p.col ?: paints.edge).color(), alpha)
                if (p.col == null) {
                    lines.addPath(o)
                    anyLine = true
                }
            }

            "v" -> {
                if (!lightOnly) {
                    drawRect(
                        paints.divider.color(),
                        Offset(p.x.toFloat(), p.y.toFloat()),
                        Size(p.w.toFloat(), p.h.toFloat()),
                        alpha,
                    )
                }
            }

            "c" -> {
                if (!lightOnly) {
                    p.col?.let {
                        drawRect(
                            it.color(),
                            Offset(p.x.toFloat(), p.y.toFloat()),
                            Size(p.w.toFloat(), p.h.toFloat()),
                            alpha,
                        )
                    }
                }
            }

            "neck" -> {
                if (!lightOnly) drawNeck(p, paints, alpha)
            }

            "arc" -> {
                if (!lightOnly) {
                    val cx = (p.cx ?: 0.0).toFloat()
                    val cy = (p.cy ?: 0.0).toFloat()
                    val rad = (p.rad ?: 0.0).toFloat()
                    drawCircle(paints.edge.color(), rad, Offset(cx, cy), alpha, Stroke(2f))
                    val a = p.a ?: 0.0
                    if (a > 0.004) {
                        drawArc(
                            paints.accent.color(),
                            -90f,
                            (360 * min(1.0, a)).toFloat(),
                            false,
                            Offset(cx - rad, cy - rad),
                            Size(2 * rad, 2 * rad),
                            alpha,
                            Stroke(3.5f, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }
    }
    if (light.lit && anyFill) clipPath(fills) { drawLightImage(images.light, lightSize, c.LIGHT_FILL) }
    if (light.lit && anyRing) clipPath(rings) { drawLightImage(images.light, lightSize, c.LIGHT_EDGE) }
    if (light.lit && anyLine) clipPath(lines) { drawLightImage(images.light, lightSize, c.LIGHT_EDGE) }
    val wave = images.wave
    if (medium.waving && anyAll &&
        wave != null
    ) {
        clipPath(all, ClipOp.Intersect) { drawLightImage(wave, lightSize, 1.0) }
    }
    if (lightOnly) return
    for (p in acc) {
        val alpha = ((p.al ?: 1.0) * (if (p.k == "h") 0.3 else 1.0)).toFloat()
        val amp = if (p.med == 0.0 || !medium.waving) 0.0 else c.AMP
        val o =
            still.get(prims, Outer(p), amp == 0.0) {
                contourPoints(
                    p.x,
                    p.y,
                    p.w,
                    p.h,
                    p.r,
                    (p.o ?: 0.0) - c.PRESS * (p.p ?: 0.0),
                    amp,
                    med,
                    swellOnly =
                        p.h <= 8 || p.w <= 8,
                )
            }
        val colour = (p.col ?: paints.accent).mix(lift, if (red) c.BRIGHT * (p.p ?: 0.0) else 0.0)
        drawPath(o, colour.color(), alpha)
    }
}

/** The theme's colours as the paints a container's prims are mixed in ([io.github.youndie.field.engine.swipeList], [io.github.youndie.field.engine.fabMorph]). */
internal fun FieldColors.containerPaints(): Paints =
    Paints(fill = surface.rgb(), edge = line.rgb(), accent = accent.rgb(), accentDim = accentFill.rgb())

/** A `neck` prim as the engine draws it: the bridge in the edge colour, then its fill inset by `edge.width` where it is wide enough. */
internal fun DrawScope.drawNeck(
    p: FieldPrim,
    paints: FieldPaints,
    alpha: Float = 1f,
) {
    val ew = FieldEngineConstants.EDGE_WIDTH
    drawPath(neckPath(p.xl!!, p.xr!!, p.y0!!, p.y1!!, p.f!!), (p.ecol ?: paints.edge).color(), alpha)
    if (p.xr - p.xl > 2 * ew + 0.5) {
        drawPath(
            neckPath(p.xl + ew, p.xr - ew, p.y0 - ew - 0.3, p.y1 + ew + 0.3, p.f),
            (p.col ?: paints.fill).color(),
            alpha,
        )
    }
}

/** The engine's `neck` as a path: [neckCommands] drawn. */
internal fun neckPath(
    xl: Double,
    xr: Double,
    y0: Double,
    y1: Double,
    f: Double,
): Path {
    val path = Path()
    for (c in neckCommands(xl, xr, y0, y1, f)) {
        val v = c.values.map { it.toFloat() }
        when (c.op) {
            'M' -> path.moveTo(v[0], v[1])
            'L' -> path.lineTo(v[0], v[1])
            'Q' -> path.quadraticTo(v[0], v[1], v[2], v[3])
            'Z' -> path.close()
        }
    }
    return path
}
