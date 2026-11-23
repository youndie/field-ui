package io.github.youndie.field.shape

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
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
import io.github.youndie.field.host.FieldLayer
import io.github.youndie.field.host.FieldTrims
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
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

    /** `c`: a flat rectangle in its own colour, which neither the medium nor the light touches (a pressed cell). */
    Flat("c"),

    /** `s`: a light source that draws nothing (the progress ring's head, the prototype's `add('s', …)`). */
    Source("s"),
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
 * @param shift, exactSize the primitive's place and size inside its node where they are not whole pixels (a 1.5 dp tick)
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
    lightRadius: Float? = null,
    shift: DpOffset = DpOffset.Zero,
    exactSize: DpSize? = null,
): Modifier =
    composed {
        val host = LocalFieldHost.current
        val density = LocalDensity.current
        val colors = FieldTheme.colors
        val paints = FieldPaints.of(colors, FieldTheme.mode)
        val reduced = FieldTheme.reducedMotion
        // In an overlay, the shape takes the overlay's own light, not the page's beneath it (B-91).
        val layer = LocalFieldLayer.current
        val handle = remember(host, layer) { host?.register(layer = layer) }
        DisposableEffect(handle) { onDispose { handle?.dispose() } }
        // Where the node is laid out, as a state read by drawing alone (B-111): a move redraws this node's light pass
        // and nothing else. Read in composition, every shape on a scrolled page recomposed the component around it on
        // every frame of the scroll and re-recorded its body, a quarter of the frame in a browser.
        var origin by remember { mutableStateOf<Offset?>(null) }
        val still = remember { StillGeometry() }
        // Where the node is laid out this frame, written by placement and read by drawing in the same frame (B-81), and
        // by composition without observing it: the host already learns a move in placement (B-85).
        val placed = remember { PlacedAt() }

        fun primAt(
            o: Offset,
            laidOut: Size,
        ): FieldPrim {
            val x = o.x.toDouble() + shift.x.value
            val y = o.y.toDouble() + shift.y.value
            val w = exactSize?.width?.value?.toDouble() ?: laidOut.width.toDouble()
            val h = exactSize?.height?.value?.toDouble() ?: laidOut.height.toDouble()
            return FieldPrim(
                k = kind.code,
                x = x,
                y = y,
                w = w,
                h = h,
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
                lr = lightRadius?.toDouble(),
                vis = placed.trims?.of(x, y, w, h),
            )
        }
        val prim = placed.at?.let { primAt(it, placed.size) }
        SideEffect { if (prim != null) handle?.update(prim) }
        this
            .onPlaced { c ->
                val at = host?.positionOf(c) ?: Offset.Zero
                // A source scrolled under a header, or out of its column, emits only from what of it shows (B-110).
                placed.trims = host?.trimsOf(c)
                origin = at
                placed.size = Size(c.size.width / density.density, c.size.height / density.density)
                placed.at = at
                // The host learns the new place now, in this layout, not at the next composition: a source scrolled
                // with its column was lit where it had been for two or three frames, a second in a slow browser
                // (B-85).
                handle?.update(primAt(at, placed.size))
            }
            // A layer of its own (B-86): the light pass below reads the light's frame, and a breath re-records the
            // nearest layer. Without this one that was the page's, every label and control on it re-recorded at
            // 20 Hz on a Pixel 6a.
            .graphicsLayer()
            .drawWithCache {
                // Drawn where and as large as the node is laid out now, not as the last composition saw it: a shape
                // that changes size every frame — a slider's line under a dragged knob — otherwise drew last frame's
                // width from this frame's start, and its far end ran ahead of the drag (B-81).
                // The drawing's size in pixels, in dp: B-84 found a size already in dp divided again here.
                val laidOut = Size(this.size.width / density.density, this.size.height / density.density)
                val at = placed.at
                val p = at?.let { primAt(it, laidOut) } ?: prim
                // The cache reads the wave frame: the contour is rebuilt and re-recorded when the medium moves it,
                // never when only the light breathes (research D17).
                host?.waveFrame?.longValue
                val g = p?.let { still.of(it, host, layer) }
                val body = obtainGraphicsLayer()
                if (p != null && g != null) {
                    FieldShapeStats.bodyRecords++
                    // A picture is culled to its recorded size, and the medium swells a contour past the bounds.
                    val m =
                        (
                            (
                                FieldEngineConstants.AMP +
                                    kotlin.math.max(
                                        p.o ?: 0.0,
                                        0.0,
                                    ) + 2
                            ) * density.density
                        ).toInt()
                    body.record(size = IntSize(this.size.width.toInt() + 2 * m, this.size.height.toInt() + 2 * m)) {
                        translate(m + shift.x.toPx(), m + shift.y.toPx()) { drawShapeBody(p, g, paints, reduced) }
                    }
                    body.topLeft = IntOffset(-m, -m)
                }
                onDrawBehind {
                    if (p == null || g == null) return@onDrawBehind
                    drawLayer(body)
                    // The light reads its own frame: a breath redraws these passes over the recorded body. And the
                    // light under the shape is read where it stands now: a move redraws these passes alone (B-111).
                    host?.lightFrame?.longValue
                    val lit = origin?.takeIf { it != at }?.let { primAt(it, laidOut) } ?: p
                    translate(shift.x.toPx(), shift.y.toPx()) { drawShapeLight(lit, g, host, layer) }
                }
            }
            // And what the shape holds in another (B-86): a card or a panel re-recorded on a breath references its
            // content's recording instead of drawing every node in it again.
            .graphicsLayer()
    }

/**
 * A shape's contour kept while the medium waves but not under it (B-63): where [FieldMedium.quiet] holds over the
 * shape and a medium's swell beyond it, the contour is the still polyline, the same frame after frame, so it is built
 * once and read back until the shape moves or the wave reaches it.
 */
internal class StillGeometry {
    private var key: List<Any?>? = null
    private var geometry: ShapeGeometry? = null

    fun of(
        p: FieldPrim,
        host: FieldHostState?,
        layer: FieldLayer? = null,
    ): ShapeGeometry {
        val medium = host?.medium
        if (medium == null || !medium.waving || p.med == 0.0 || !host.readsMedium(layer)) {
            key = null
            return shapeGeometry(p, host, layer)
        }
        val base = (p.o ?: 0.0) - FieldEngineConstants.PRESS * (p.p ?: 0.0)
        val m = kotlin.math.abs(base) + 1.0
        if (!medium.quiet(p.x - m, p.y - m, p.x + p.w + m, p.y + p.h + m)) {
            key = null
            return shapeGeometry(p, host, layer)
        }
        val k = listOf(p.k, p.x, p.y, p.w, p.h, p.r, p.o, p.p, p.it, p.ib)
        val kept = geometry
        if (k == key && kept != null) {
            FieldShapeStats.stillReuses++
            return kept
        }
        return shapeGeometry(p, host, layer).also {
            key = k
            geometry = it
        }
    }
}

/** Counts kept for tests: how often a shape's body was recorded (research D17: never on a breath). */
internal object FieldShapeStats {
    var bodyRecords: Long = 0
    var stillReuses: Long = 0

    /** Tests: every shape a light pass drew, as the pass saw it, while not `null` (B-111). */
    var lightPasses: MutableList<FieldPrim>? = null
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

/** A shape's contour in its own coordinates (dp from its top left), built once per wave frame. */
internal class ShapeGeometry(
    /** The outer contour: the edge's outside, a line, an accent shape. */
    val outer: Path,
    /** The fill's contour, inset by `edge.width`; blocks only. */
    val inner: Path?,
)

private fun DoubleArray.toPath(
    dx: Double,
    dy: Double,
): Path {
    val path = Path()
    path.moveTo((this[0] - dx).toFloat(), (this[1] - dy).toFloat())
    var i = 2
    while (i < size) {
        path.lineTo((this[i] - dx).toFloat(), (this[i + 1] - dy).toFloat())
        i += 2
    }
    path.close()
    return path
}

/**
 * The contour of [p] as the engine's `pts` builds it, relative to the primitive's top left: a rounded rectangle
 * while nothing moves it (how the static sheets trace it, research §1.13), the engine's polyline moved by the
 * host's medium while it waves. A shape in a [layer] that does not read the medium — the page under a scrim — is
 * drawn still (B-98).
 */
internal fun shapeGeometry(
    p: FieldPrim,
    host: FieldHostState?,
    layer: FieldLayer? = null,
): ShapeGeometry {
    val c = FieldEngineConstants
    val medium = host?.medium?.takeIf { host.readsMedium(layer) }
    val amp = if (p.med == 0.0 || medium == null || !medium.waving) 0.0 else c.AMP
    val base = (p.o ?: 0.0) - c.PRESS * (p.p ?: 0.0)
    val ew = c.EDGE_WIDTH

    fun contour(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        r: Double,
        swellOnly: Boolean,
    ): Path {
        if (amp != 0.0) return contourPoints(x, y, w, h, r, base, amp, medium!!::med, swellOnly).toPath(p.x, p.y)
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
        val left = (x0 - p.x).toFloat()
        val top = (y0 - p.y).toFloat()
        return Path().apply {
            addRoundRect(RoundRect(Rect(left, top, left + ww.toFloat(), top + hh.toFloat()), CornerRadius(rr)))
        }
    }
    return when (p.k) {
        "n", "o", "x" -> {
            val it = p.it ?: ew
            val ib = p.ib ?: ew
            ShapeGeometry(
                contour(p.x, p.y, p.w, p.h, p.r, false),
                contour(p.x + ew, p.y + it, p.w - 2 * ew, p.h - it - ib, max(p.r - ew, 0.01), false),
            )
        }

        "l" -> {
            ShapeGeometry(contour(p.x, p.y, p.w, p.h, p.r, true), null)
        }

        "a", "h" -> {
            ShapeGeometry(contour(p.x, p.y, p.w, p.h, p.r, p.h <= 8 || p.w <= 8), null)
        }

        "v", "c" -> {
            ShapeGeometry(Path().apply { addRect(Rect(0f, 0f, p.w.toFloat(), p.h.toFloat())) }, null)
        }

        else -> {
            ShapeGeometry(contour(p.x, p.y, p.w, p.h, p.r, false), null)
        }
    }
}

/** The body of [p] as the engine's `layer` fills it, in dp from the primitive's top left, scaled to pixels. */
internal fun DrawScope.drawShapeBody(
    p: FieldPrim,
    g: ShapeGeometry,
    paints: FieldPaints,
    reduced: Boolean,
) {
    val c = FieldEngineConstants
    if ((p.al ?: 1.0) < c.ALPHA_SHOWN) return
    val alpha = (p.al ?: 1.0).toFloat()
    scale(density, Offset.Zero) {
        when (p.k) {
            "v" -> {
                drawPath(g.outer, paints.divider.color(), alpha)
            }

            "c" -> {
                p.col?.let { drawPath(g.outer, it.color(), alpha) }
            }

            "n", "o", "x" -> {
                val (fill, edge) = blockColours(p, paints, reduced)
                drawPath(g.outer, edge.color(), alpha)
                g.inner?.let { drawPath(it, fill.color(), alpha) }
            }

            "g" -> {
                drawPath(g.outer, (p.col ?: paints.fill).color(), alpha)
            }

            "l" -> {
                drawPath(g.outer, (p.col ?: paints.edge).color(), alpha)
            }

            "a", "h" -> {
                val a = alpha * (if (p.k == "h") 0.3f else 1f)
                val colour = (p.col ?: paints.accent).mix(lift(paints), if (reduced) c.BRIGHT * (p.p ?: 0.0) else 0.0)
                drawPath(g.outer, colour.color(), a)
            }
        }
    }
}

/**
 * The light and the medium on [p], as the engine's `layer` passes them after the bodies (research §1.3): the
 * light clipped to a block's fill at `light.fill` and to its edge ring at `light.edge`, to a plain fill at
 * `light.fill`, to a line at `light.edge`; then the medium's brightness clipped to the outer contour. A source
 * itself (a selected or pressed block, `q1 ≥ 0.5`), a coloured shape, a disabled block and an accent shape take
 * no light, as in the engine. A shape in an overlay ([layer]) takes that overlay's own light, not the page's (B-91),
 * and the medium's brightness only where its layer reads the medium (B-98).
 *
 * A shape under `al` 0.004 takes neither, as the engine skips it; above that it takes both at its `al` (B-92). The
 * engine draws these passes once per layer over the union of its contours, so a shape fading over a lit neighbour
 * adds nothing there; drawn here per shape over its own body, at full strength they would add a second pass, and at
 * `al` they sum to the engine's one: `(1 − al) · L + al · L`. Over the ground, where the engine draws the whole pass
 * from `al` 0.004 on, a fading shape here takes `al · L` and never steps: a departure while it fades, none at rest.
 */
internal fun DrawScope.drawShapeLight(
    p: FieldPrim,
    g: ShapeGeometry,
    host: FieldHostState?,
    layer: FieldLayer? = null,
) {
    host ?: return
    FieldShapeStats.lightPasses?.add(p)
    // The medium's brightness only where the layer reads the medium: not on the page under a scrim (B-98).
    val wave = host.waveImage(layer)
    val light = host.lightImage(layer)
    if (wave == null && light == null) return
    val c = FieldEngineConstants
    val al = p.al ?: 1.0
    if (al < c.ALPHA_SHOWN) return
    val q = c.LIGHT_STEP
    val dst = IntSize((host.light.lightWidth * q).toInt(), (host.light.lightHeight * q).toInt())

    fun DrawScope.image(
        image: androidx.compose.ui.graphics.ImageBitmap,
        alpha: Double,
    ) {
        translate(-p.x.toFloat(), -p.y.toFloat()) {
            drawImage(
                image,
                IntOffset.Zero,
                IntSize(image.width, image.height),
                IntOffset.Zero,
                dst,
                (alpha * al).toFloat(),
                filterQuality = FilterQuality.Low,
            )
        }
    }
    scale(density, Offset.Zero) {
        when (p.k) {
            "n", "o" -> {
                val q1 = max(p.s ?: 0.0, (p.p ?: 0.0) * 0.9)
                val inner = g.inner
                if (light != null && p.col == null && q1 < 0.5 && al > 0.5 && inner != null) {
                    clipPath(inner) { image(light, c.LIGHT_FILL) }
                    val ring =
                        Path().apply {
                            fillType = PathFillType.EvenOdd
                            addPath(g.outer)
                            addPath(inner)
                        }
                    clipPath(ring) { image(light, c.LIGHT_EDGE) }
                }
            }

            "g" -> {
                if (light != null && p.col == null) clipPath(g.outer) { image(light, c.LIGHT_FILL) }
            }

            "l" -> {
                if (light != null && p.col == null) clipPath(g.outer) { image(light, c.LIGHT_EDGE) }
            }
        }
        if (wave != null && (p.k == "n" || p.k == "o" || p.k == "g")) {
            clipPath(g.outer) { image(wave, 1.0) }
        }
    }
}

/** The whole primitive in the engine's order: its body, then the light and the medium on it. */
internal fun DrawScope.drawFieldShape(
    p: FieldPrim,
    host: FieldHostState?,
    paints: FieldPaints,
    reduced: Boolean,
) {
    val g = shapeGeometry(p, host)
    drawShapeBody(p, g, paints, reduced)
    drawShapeLight(p, g, host)
}

/** The node's position in its host as placement last wrote it (B-81). */
private class PlacedAt {
    var at: Offset? = null

    /** The node's laid-out size, dp. */
    var size: Size = Size.Zero

    /** What the node's ancestors cut off it, as the last placement found (B-110); `null` for nothing. */
    var trims: FieldTrims? = null
}
