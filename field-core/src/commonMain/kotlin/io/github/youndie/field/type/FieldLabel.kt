package io.github.youndie.field.type

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.floor

/**
 * One line of text centred in its minimum width (or as wide as the text), at the fractional x Chrome centres it at (B-17): Compose
 * places a child at a whole pixel, so a word centred by a row stands up to half a pixel from where the design's
 * page draws it, and every glyph's anti-aliasing differs. The line is placed at the whole pixel below the exact
 * centre and drawn the remainder further. Ellipsized when it does not fit, and then not centred: it starts at its
 * box and its ellipsis ends inside it (B-94).
 */
@Composable
internal fun FieldLabel(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    var lineWidth by remember { mutableFloatStateOf(-1f) }
    var shift by remember { mutableFloatStateOf(0f) }
    Layout(
        {
            BasicText(
                text,
                // A layer of its own (B-86): a lit shape around it re-records on every breath, and references this
                // line's recording instead of painting the text again.
                Modifier.graphicsLayer().drawWithContent {
                    FieldLabelStats.draws++
                    translate(left = shift) { this@drawWithContent.drawContent() }
                },
                style = style,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // An ellipsized line is not centred (B-94): its line width leaves out the ellipsis, so centring by
                // it stood the ellipsis up to 5 px past the box. It starts at its box and ends inside it. Skiko
                // answers `isLineEllipsized` false for that line, so a line is cut when it ends before the text.
                onTextLayout = {
                    val cut = it.isLineEllipsized(0) || it.getLineEnd(0) < text.length
                    lineWidth = if (cut) -1f else it.getLineRight(0) - it.getLineLeft(0)
                },
            )
        },
        modifier,
    ) { measurables, c ->
        val p = measurables.single().measure(c.copy(minWidth = 0))
        // As wide as its text, or as its minimum: a caller that wants it centred in a width gives that width.
        val w = maxOf(c.minWidth, minOf(p.width, c.maxWidth))
        // Without a line width (not laid out yet, or ellipsized), by the text's own box: 0 once it fills the width.
        val exact = if (lineWidth >= 0) (w - lineWidth) / 2f else (w - p.width) / 2f
        val whole = floor(exact)
        shift = exact - whole
        layout(w, p.height) { p.place(whole.toInt(), 0) }
    }
}

/** Counted for tests: how often a label's text was drawn (B-86: never on a breath). */
internal object FieldLabelStats {
    var draws: Long = 0
}
