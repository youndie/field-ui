package io.github.youndie.field.shape

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.Rgb
import io.github.youndie.field.engine.contourPoints
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.max
import kotlin.math.min

/**
 * The kinds of primitive the engine's scene draws (research §1.3), as `scene` names them.
 */
internal enum class FieldShapeKind(
    val code: String,
) {
    /** `n`: a block, a fill inside an edge. */
    Block("n"),

    /** `o`: a block whose fill is the ground. */
    Ground("o"),

    /** `x`: a disabled block, its fill and edge mixed toward the ground. */
    Disabled("x"),

    /** `g`: a plain fill, no edge. */
    Plain("g"),

    /** `l`: a line; the medium only swells it outward. */
    Line("l"),

    /** `a`: an accent shape — a select bar, a knob. */
    Accent("a"),

    /** `h`: an accent shape at 30 %. */
    AccentHalf("h"),

    /** `v`: a divider, a flat rectangle the medium does not move. */
    Divider("v"),
}

/**
 * One primitive of the field behind a component's content (research §1.3, D5; B-10): registered with the
 * [io.github.youndie.field.host.FieldHost] it is in, at its laid-out position, so the medium moves it and the
 * light reads it; drawn as the engine's `layer` draws its kind. While nothing waves it is drawn as rounded
 * rectangles, which is how the static sheets trace it (research §1.13); while the medium moves, as the engine's
 * polyline moved by the medium. Outside a host it is drawn still and is no source of light.
 *
 * It never changes layout: the shape is the component's bounds, and a press squashes the drawing only.
 *
 * @param selected the engine's `s`, 0..1: edge toward the accent, fill toward the accent fill, a light source
 * @param pressed the engine's `p`, 0..1: squashes the contour by `field.press` and tints it as `s` does, faster
 * @param emission the engine's `e`: a light source's strength when it is not `max(s, p)`
 * @param followsMedium `false` for a shape the medium must not move (the engine's `med: 0`)
 */
internal fun Modifier.fieldShape(
    kind: FieldShapeKind = FieldShapeKind.Block,
    radius: Dp = 2.dp,
    selected: Float = 0f,
    pressed: Float = 0f,
    emission: Float? = null,
    alpha: Float = 1f,
    outset: Dp = 0.dp,
    followsMedium: Boolean = true,
    color: Color? = null,
    edgeColor: Color? = null,
    insetTop: Dp? = null,
    insetBottom: Dp? = null,
): Modifier =
    composed {
        val host = LocalFieldHost.current
        val density = LocalDensity.current
        val colors = FieldTheme.colors
        val paints = FieldPaints.of(colors, FieldTheme.mode)
        val reduced = FieldTheme.reducedMotion
        val handle = remember(host) { host?.register() }
        DisposableEffect(handle) { onDispose { handle?.dispose() } }
        var origin by remember { mutableStateOf<Offset?>(null) }
        var size by remember { mutableStateOf(Size.Zero) }
        val prim =
            origin?.let { o ->
                FieldPrim(
                    k = kind.code,
                    x = o.x.toDouble(),
                    y = o.y.toDouble(),
                    w = size.width.toDouble(),
                    h = size.height.toDouble(),
                    r = radius.value.toDouble(),
                    s = selected.toDouble(),
                    p = pressed.toDouble(),
                    e = emission?.toDouble(),
                    al = alpha.toDouble(),
                    o = outset.value.toDouble(),
                    med = if (followsMedium) null else 0.0,
                    col = color?.rgb(),
                    ecol = edgeColor?.rgb(),
                    it = insetTop?.value?.toDouble(),
                    ib = insetBottom?.value?.toDouble(),
                )
            }
        SideEffect { if (prim != null) handle?.update(prim) }
        this
            .onPlaced { c ->
                val at = host?.positionOf(c) ?: Offset.Zero
                origin = at
                size = Size(c.size.width / density.density, c.size.height / density.density)
            }.drawBehind {
                val p = prim ?: return@drawBehind
                // Reading the wave frame subscribes this draw to the medium's ticks, and to nothing else (D17).
                host?.waveFrame?.longValue
                drawFieldShape(p, host, paints, reduced)
            }
    }

/** The fill and edge colours of a block kind, as the engine's `layer` mixes them. */
internal fun blockColours(
    p: FieldPrim,
    paints: FieldPaints,
    reduced: Boolean,
): Pair<Rgb, Rgb> {
    val sel = p.s ?: 0.0
    val pr = p.p ?: 0.0
    val q1 = max(sel, pr * 0.9)
    val q2 = max(sel, min(1.0, pr * 1.8))
    val f0 =
        if (p.k == "o") {
            paints.ground
        } else if (p.k == "x") {
            paints.ground.mix(paints.fill, 0.5)
        } else {
            paints.fill
        }
    val e0 = if (p.k == "x") paints.ground.mix(paints.edge, 0.4) else paints.edge
    val lift = lift(paints)
    val edge = p.ecol ?: e0.mix(paints.accent, q2)
    val fill = (p.col ?: f0.mix(paints.accentDim, q1)).mix(lift, if (reduced) FieldEngineConstants.BRIGHT * pr else 0.0)
    return fill to edge
}

private fun lift(paints: FieldPaints): Rgb = if (paints.brightSign > 0) Rgb(255.0, 255.0, 255.0) else Rgb(0.0, 0.0, 0.0)

private fun DoubleArray.toPath(): Path {
    val path = Path()
    path.moveTo(this[0].toFloat(), this[1].toFloat())
    var i = 2
    while (i < size) {
        path.lineTo(this[i].toFloat(), this[i + 1].toFloat())
        i += 2
    }
    path.close()
    return path
}

/**
 * Draws [p] in this draw scope, whose origin is the primitive's own top left: in dp scaled to pixels, with
 * the host's medium when it waves and the shape follows it.
 */
internal fun DrawScope.drawFieldShape(
    p: FieldPrim,
    host: FieldHostState?,
    paints: FieldPaints,
    reduced: Boolean,
) {
    val c = FieldEngineConstants
    val medium = host?.medium
    val amp = if (p.med == 0.0 || medium == null || !medium.waving) 0.0 else c.AMP
    val base = (p.o ?: 0.0) - c.PRESS * (p.p ?: 0.0)
    val alpha = (p.al ?: 1.0).toFloat()
    val ew = c.EDGE_WIDTH
    scale(density, Offset.Zero) {
        if (p.k == "v") {
            drawRect(paints.divider.color(), Offset.Zero, Size(p.w.toFloat(), p.h.toFloat()), alpha)
            return@scale
        }

        fun shape(
            x: Double,
            y: Double,
            w: Double,
            h: Double,
            r: Double,
            swellOnly: Boolean,
            colour: Color,
            a: Float,
        ): Path? {
            if (amp == 0.0) {
                // Still: the rounded rectangle the sheets trace, with the engine's outset and radius rule.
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
                val rr = max(0.01, min(min(r + base, ww / 2), hh / 2)).toFloat()
                drawRoundRect(
                    colour,
                    Offset((x0 - p.x).toFloat(), (y0 - p.y).toFloat()),
                    Size(ww.toFloat(), hh.toFloat()),
                    CornerRadius(rr),
                    alpha = a,
                )
                return null
            }
            val pts = contourPoints(x, y, w, h, r, base, amp, medium!!::med, swellOnly)
            val path = pts.toPath()
            translate(-p.x.toFloat(), -p.y.toFloat()) { drawPath(path, colour, a) }
            return path
        }
        when (p.k) {
            "n", "o", "x" -> {
                val (fill, edge) = blockColours(p, paints, reduced)
                val it = p.it ?: ew
                val ib = p.ib ?: ew
                val o = shape(p.x, p.y, p.w, p.h, p.r, false, edge.color(), alpha)
                shape(p.x + ew, p.y + it, p.w - 2 * ew, p.h - it - ib, max(p.r - ew, 0.01), false, fill.color(), alpha)
                if (p.k != "x" && o != null) waveBrightness(o, p, host)
            }

            "g" -> {
                val o = shape(p.x, p.y, p.w, p.h, p.r, false, (p.col ?: paints.fill).color(), alpha)
                if (o != null) waveBrightness(o, p, host)
            }

            "l" -> {
                shape(p.x, p.y, p.w, p.h, p.r, true, (p.col ?: paints.edge).color(), alpha)
            }

            "a", "h" -> {
                val a = alpha * (if (p.k == "h") 0.3f else 1f)
                val colour = (p.col ?: paints.accent).mix(lift(paints), if (reduced) c.BRIGHT * (p.p ?: 0.0) else 0.0)
                shape(p.x, p.y, p.w, p.h, p.r, p.h <= 8 || p.w <= 8, colour.color(), a)
            }
        }
    }
}

/** The medium's brightness, the engine's `wimg` clipped to the contour: white on dark, black on light. */
private fun DrawScope.waveBrightness(
    contour: Path,
    p: FieldPrim,
    host: FieldHostState?,
) {
    val image = host?.images?.wave ?: return
    val q = FieldEngineConstants.LIGHT_STEP
    translate(-p.x.toFloat(), -p.y.toFloat()) {
        clipPath(contour) {
            drawImage(
                image,
                IntOffset.Zero,
                IntSize(image.width, image.height),
                IntOffset.Zero,
                IntSize((host.light.lightWidth * q).toInt(), (host.light.lightHeight * q).toInt()),
                filterQuality = FilterQuality.Low,
            )
        }
    }
}
