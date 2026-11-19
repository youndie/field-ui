package io.github.youndie.field.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The seven type roles of tokens.json in the bundled Roboto. [tab] and [section] are set in capitals by the
 * design; a style cannot change case, so the components that use them write their text in capitals.
 */
@Immutable
public class FieldTypography internal constructor(
    public val display: TextStyle,
    public val headline: TextStyle,
    public val title: TextStyle,
    public val body: TextStyle,
    public val label: TextStyle,
    public val tab: TextStyle,
    public val section: TextStyle,
) {
    internal companion object {
        fun of(
            family: FontFamily,
            density: Density,
        ): FieldTypography {
            val t = FieldTokens.Type
            return FieldTypography(
                display = style(t.Display, family, density),
                headline = style(t.Headline, family, density),
                title = style(t.Title, family, density),
                body = style(t.Body, family, density),
                label = style(t.Label, family, density),
                tab = style(t.Tab, family, density),
                section = style(t.Section, family, density),
            )
        }
    }
}

/** Roboto's hhea ascent and descent in units per em (research §1.6): the metrics Chrome and Skia lay a line out with. */
private const val ASCENT = 1900.0 / 2048.0
private const val DESCENT = 500.0 / 2048.0

/**
 * Where a line of [sizePx] in a line box of [linePx] puts its glyphs, as a share of the line's leading above the
 * text: the `topRatio` of `LineHeightStyle.Alignment` that lands Compose's baseline where Blink's is (research
 * §1.11). Blink rounds the face's ascent and descent to whole pixels, adds them, and gives the text the floor of
 * half the leading above it; Compose centres the unrounded metrics, which put `type.tab` 13/20 a pixel lower.
 */
internal fun blinkTopRatio(
    sizePx: Double,
    linePx: Double,
): Float {
    val ascent = ASCENT * sizePx
    val descent = DESCENT * sizePx
    val leading = linePx - (ascent + descent)
    if (leading <= 0) return 0.5f
    val rounded = ascent.roundToInt() + descent.roundToInt()
    val baseline = floor((linePx - rounded) / 2) + ascent.roundToInt()
    return ((baseline - ascent) / leading).toFloat().coerceIn(0f, 1f)
}

internal fun style(
    role: FieldTypeRole,
    family: FontFamily,
    density: Density,
): TextStyle {
    val sizePx = role.size * density.density * density.fontScale
    val linePx = role.lineHeight * density.density * density.fontScale
    return TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(role.weight),
        fontSize = role.size.sp,
        lineHeight = role.lineHeight.sp,
        letterSpacing = role.tracking.em,
        lineHeightStyle =
            LineHeightStyle(
                LineHeightStyle.Alignment(blinkTopRatio(sizePx, linePx)),
                LineHeightStyle.Trim.None,
            ),
    )
}
