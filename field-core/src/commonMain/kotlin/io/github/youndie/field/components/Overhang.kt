package io.github.youndie.field.components

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.tokens.FieldTokens

/** The edge of the screen a sheet or a drawer stands on. */
internal enum class ScreenEdge { Bottom, Start, End }

/** Far enough past a screen's other edges that a clip there cuts nothing, a medium's swell included. */
private const val FAR = 1_000_000f

/**
 * A block that stands on the screen's [edge] runs `sheet.overhang` (4 dp) past it, so its edge line and its corners on
 * that side are never seen (the designer's answer 47, the prototype's sheet `c.H + 4`, B-99): laid out that much larger
 * towards [edge], the size it reports unchanged. The nodes after it — what it holds — take [overhangInset] back.
 */
internal fun Modifier.overhangPast(edge: ScreenEdge): Modifier =
    this.then(
        Modifier.layout { m, c ->
            val o =
                FieldTokens.Layers.SHEET_OVERHANG.dp
                    .roundToPx()
            if (edge == ScreenEdge.Bottom) {
                if (!c.hasBoundedHeight) {
                    return@layout m.measure(c).let { p ->
                        layout(p.width, p.height) { p.place(0, 0) }
                    }
                }
                val p = m.measure(c.copy(minHeight = c.minHeight + o, maxHeight = c.maxHeight + o))
                layout(p.width, p.height - o) { p.placeRelative(0, 0) }
            } else {
                if (!c.hasBoundedWidth) {
                    return@layout m.measure(c).let { p ->
                        layout(p.width, p.height) { p.place(0, 0) }
                    }
                }
                val p = m.measure(c.copy(minWidth = c.minWidth + o, maxWidth = c.maxWidth + o))
                layout(p.width - o, p.height) { p.placeRelative(if (edge == ScreenEdge.Start) -o else 0, 0) }
            }
        },
    )

/** The inset that gives what a block holds its place back inside an [overhangPast] towards [edge]. */
internal fun Modifier.overhangInset(edge: ScreenEdge): Modifier =
    this.then(
        when (edge) {
            ScreenEdge.Bottom -> Modifier.padding(bottom = FieldTokens.Layers.SHEET_OVERHANG.dp)
            ScreenEdge.Start -> Modifier.padding(start = FieldTokens.Layers.SHEET_OVERHANG.dp)
            ScreenEdge.End -> Modifier.padding(end = FieldTokens.Layers.SHEET_OVERHANG.dp)
        },
    )

/**
 * An overlay's screen draws nothing past its [edge], where a block's overhang runs (B-99): past the window's edge it
 * would not be seen anyway, and in a screen smaller than the window — a pane, a phone drawn on a page — it is not
 * seen either. Its other edges are not cut.
 */
internal fun Modifier.clipPast(edge: ScreenEdge): Modifier =
    this.drawWithContent {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val left = (edge == ScreenEdge.Start && !rtl) || (edge == ScreenEdge.End && rtl)
        val right = (edge == ScreenEdge.End && !rtl) || (edge == ScreenEdge.Start && rtl)
        clipRect(
            left = if (left) 0f else -FAR,
            top = -FAR,
            right = if (right) size.width else FAR,
            bottom = if (edge == ScreenEdge.Bottom) size.height else FAR,
        ) { this@drawWithContent.drawContent() }
    }
