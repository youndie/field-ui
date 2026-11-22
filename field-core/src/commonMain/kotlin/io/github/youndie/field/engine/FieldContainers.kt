package io.github.youndie.field.engine

import io.github.youndie.field.engine.FieldEngineConstants.EDGE_WIDTH
import io.github.youndie.field.engine.FieldEngineConstants.GAP
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/*
 * The containers' part of the engine (research §1.3; B-12): rows of a list panel that grow together and tear
 * apart with a neck, as the swipe prototype's `scene` lays them out, and a shape that changes size and radius,
 * as the FAB prototype's grows into a sheet. Ported from canvas/R5-Swipe.dc.html and canvas/R5-Fab.dc.html.
 */

/** The engine's smoothstep, `p²(3 − 2p)`. */
internal fun smoothstep(p: Double): Double = p * p * (3 - 2 * p)

/** A neck stops being drawn at this share of `card.gap` (tokens.json `field.neck.breakAt`). */
internal const val NECK_BREAK_AT: Double = 0.75

/** The neck narrows with this power (tokens.json `field.neck.power`). */
internal const val NECK_POWER: Double = 1.6

/** A dragged row's gap reaches `card.gap` after this many dp of travel. */
internal const val SPLIT_TRAVEL: Double = 36.0

/** A dragged row lights fully after this many dp of travel. */
internal const val SELECT_TRAVEL: Double = 24.0

/** The FAB sheet's handle: 32 × 2 dp, 10 dp below the sheet's top (the FAB prototype's `l` primitive). */
internal const val FAB_HANDLE_WIDTH: Double = 32.0

/**
 * Where the FAB sheet's handle starts in a sheet [width] wide: at its centre less half the handle (B-95). The
 * prototype writes `179`, its 390-wide screen's centre less 16; at 390 this is that 179, for other widths derived
 * from it (D3: the constant kept, the width taken).
 */
internal fun fabHandleX(width: Double): Double = width / 2 - FAB_HANDLE_WIDTH / 2

/**
 * The neck's width where a panel of [panelWidth] has opened by [gap]: `width = panelWidth · (1 − gap / card.gap /
 * breakAt)^power` (tokens.json `field.neck.rule`), zero past the break.
 */
internal fun neckWidth(
    panelWidth: Double,
    gap: Double,
): Double = panelWidth * max(0.0, 1 - gap / GAP / NECK_BREAK_AT).pow(NECK_POWER)

/** One row of a list panel: its horizontal drag, whether it is on the list, and where its removal or return stands. */
internal class SwipeRow(
    val dx: Double = 0.0,
    val on: Boolean = true,
    /** A removed row's spacer closing: elapsed / `field.merge`, from 0; `null` once closed. */
    val gone: Double? = null,
    /** A restored row growing back: elapsed / `field.merge`, from 0; `null` once grown. */
    val born: Double? = null,
    /**
     * The row's own share of `card.gap`, 0..1, for a panel whose rows part without a drag (the component page's
     * «Отрыв», «Отделена»); `null` takes it from the drag, as the prototype does. Not the engine's: B-25.
     */
    val apart: Double? = null,
    /** The row lights as a selected one (`s` 1) whatever its drag; its reach still grows only with the drag. Not the engine's: B-25. */
    val selected: Boolean = false,
    /** The row's press, 0..1 (`p`): it squashes and tints as a pressed block does. Not the engine's: B-26. */
    val pressed: Double = 0.0,
)

/**
 * The prims of a list panel of [rows] as the swipe prototype's `scene` builds them: each row a block with its own
 * gap (`card.gap` after 36 dp of drag), joined rows without the edge between them and a divider instead, the
 * action plate under the first dragged row, and a neck under the finger at [fx] between rows that have parted
 * by less than 75 % of the gap. Under reduced motion no neck is drawn and spacers close at once.
 */
internal fun swipeList(
    rows: List<SwipeRow>,
    fx: Double,
    x: Double,
    width: Double,
    rowHeight: Double,
    top: Double,
    paints: Paints,
    reducedMotion: Boolean,
): List<FieldPrim> {
    class Live(
        val dx: Double,
        val gap: Double,
        val y: Double,
        val h: Double,
        val selected: Boolean,
        val pressed: Double,
    )
    val out = ArrayList<FieldPrim>()
    val live = ArrayList<Live>()
    var acc = top
    for (r in rows) {
        if (!r.on) {
            val p = if (reducedMotion) 1.0 else r.gone ?: 1.0
            if (p < 1) acc += (rowHeight + 2 * GAP) * (1 - smoothstep(p))
            continue
        }
        var hf = 1.0
        val born = r.born
        if (born != null) {
            val p = if (reducedMotion) 1.0 else born
            if (p < 1) hf = smoothstep(p)
        }
        val gap = GAP * (r.apart ?: min(1.0, abs(r.dx) / SPLIT_TRAVEL))
        val y = acc + gap
        val h = rowHeight * hf
        acc = y + h + gap
        live += Live(r.dx, gap, y, h, r.selected, r.pressed)
    }
    val under = live.firstOrNull { abs(it.dx) > 1 }
    if (under != null) {
        out +=
            FieldPrim(
                "c",
                x,
                under.y + 6,
                width,
                rowHeight - 12,
                0.0,
                al = min(1.0, abs(under.dx) / SELECT_TRAVEL),
                col = paints.fill,
            )
    }
    val necks = ArrayList<FieldPrim>()
    for (i in live.indices) {
        val r = live[i]
        val up = live.getOrNull(i - 1)
        val dn = live.getOrNull(i + 1)
        val jt = up != null && up.gap + r.gap < 0.05 && abs(up.dx - r.dx) < 0.5
        val jb = dn != null && dn.gap + r.gap < 0.05 && abs(dn.dx - r.dx) < 0.5
        val sel = min(1.0, abs(r.dx) / SELECT_TRAVEL)
        out +=
            FieldPrim(
                "n",
                x + r.dx,
                r.y,
                width,
                r.h,
                2.0,
                s = if (r.selected) 1.0 else sel,
                p = if (r.pressed > 0) r.pressed else null,
                lr = 1 + 0.4 * sel,
                it = if (jt) 0.0 else EDGE_WIDTH,
                ib = if (jb) 0.0 else EDGE_WIDTH,
            )
        if (jb) out += FieldPrim("v", x + 2, r.y + r.h - 0.5, width - 4, 1.0, 0.0)
        if (dn != null && !jb) {
            // The bridge under the finger narrows as the gap opens and breaks at 75 % of it.
            val gp = dn.y - (r.y + r.h)
            val wc = neckWidth(width, gp)
            val lo = max(x + r.dx, x + dn.dx) + 4
            val hi = min(x + r.dx, x + dn.dx) + width - 4
            val xl = max(lo, fx - wc / 2)
            val xr = min(hi, fx + wc / 2)
            if (!reducedMotion && gp > 0.05 && xr - xl > 1) {
                val m = max(sel, min(1.0, abs(dn.dx) / SELECT_TRAVEL)) * 0.5
                necks +=
                    FieldPrim(
                        "neck",
                        0.0,
                        0.0,
                        0.0,
                        0.0,
                        0.0,
                        xl = xl,
                        xr = xr,
                        y0 = r.y + r.h - 0.2,
                        y1 = dn.y + 0.2,
                        f = min(gp / 2, 4.0),
                        ecol = paints.edge.mix(paints.accent, m),
                        col = paints.fill.mix(paints.accentDim, m),
                    )
            }
        }
    }
    out += necks
    return out
}

/** The height a list panel of [rows] takes: every row and its two gaps, and the spacers still closing, as [swipeList] lays them out. */
internal fun swipeListHeight(
    rows: List<SwipeRow>,
    rowHeight: Double,
    reducedMotion: Boolean,
): Double {
    var acc = 0.0
    for (r in rows) {
        if (!r.on) {
            val p = if (reducedMotion) 1.0 else r.gone ?: 1.0
            if (p < 1) acc += (rowHeight + 2 * GAP) * (1 - smoothstep(p))
            continue
        }
        val born = r.born
        val hf = if (born == null || reducedMotion || born >= 1) 1.0 else smoothstep(born)
        acc += rowHeight * hf + 2 * GAP * (r.apart ?: min(1.0, abs(r.dx) / SPLIT_TRAVEL))
    }
    return acc
}

/** The engine's paints a container's prims are mixed in: the theme's fill and edge, the accent and its fill. */
internal class Paints(
    val fill: Rgb,
    val edge: Rgb,
    val accent: Rgb,
    val accentDim: Rgb,
)

/**
 * The FAB prototype's one primitive growing from a 56 dp circle at ([fx], [fy]) into a sheet at [sheetY] that
 * reaches the bottom of a screen [width] × [height], at morph progress [m] (the smoothstep tween of
 * `field.morph`): its size and radius move linearly in [m], its fill from the accent through the accent fill to
 * the surface over the last 40 %, its edge from the accent to the line, and the sheet's handle fades in with
 * the fill, at the sheet's centre ([fabHandleX]). Under reduced motion the shape does not travel: the button and
 * the sheet cross-fade.
 */
internal fun fabMorph(
    m: Double,
    fx: Double,
    fy: Double,
    sheetY: Double,
    width: Double,
    height: Double,
    pressed: Double,
    paints: Paints,
    reducedMotion: Boolean,
): List<FieldPrim> {
    if (reducedMotion) {
        return listOf(
            FieldPrim("a", fx, fy, 56.0, 56.0, 28.0, z = 1, p = pressed, e = 1 - m, al = 1 - m),
            FieldPrim("n", 0.0, sheetY, width, height + 4 - sheetY, 2.0, z = 1, al = m),
            FieldPrim("l", fabHandleX(width), sheetY + 10, FAB_HANDLE_WIDTH, 2.0, 1.0, z = 1, al = m),
        )
    }
    val tail = if (m <= 0.6) 0.0 else (m - 0.6) / 0.4
    val x = fx * (1 - m)
    val y = fy + (sheetY - fy) * m
    val w = 56 + (width - 56) * m
    val h = 56 + (height + 4 - sheetY - 56) * m
    val r = 28 + (2 - 28) * m
    return listOf(
        FieldPrim(
            "n",
            x,
            y,
            w,
            h,
            r,
            z = 1,
            p = pressed,
            e = 1 - tail,
            lr = 1 + 0.3 * pressed,
            col = paints.accent.mix(paints.accentDim, min(1.0, m / 0.35)).mix(paints.fill, tail),
            ecol = paints.accent.mix(paints.edge, tail),
        ),
        FieldPrim("l", fabHandleX(width), y + 10, FAB_HANDLE_WIDTH, 2.0, 1.0, z = 1, al = tail),
    )
}

/** One command of a path: `M`, `L`, `Q` (control then end point) or `Z`. */
internal class PathCommand(
    val op: Char,
    vararg val values: Double,
)

/** The engine's `neck(ctx, xl, xr, y0, y1, f)`: a bridge between two rows with quadratic fillets of [f] at its four corners. */
internal fun neckCommands(
    xl: Double,
    xr: Double,
    y0: Double,
    y1: Double,
    f: Double,
): List<PathCommand> =
    listOf(
        PathCommand('M', xl - f, y0),
        PathCommand('Q', xl, y0, xl, y0 + f),
        PathCommand('L', xl, y1 - f),
        PathCommand('Q', xl, y1, xl - f, y1),
        PathCommand('L', xr + f, y1),
        PathCommand('Q', xr, y1, xr, y1 - f),
        PathCommand('L', xr, y0 + f),
        PathCommand('Q', xr, y0, xr + f, y0),
        PathCommand('Z'),
    )
