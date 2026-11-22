package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole

/** components.json `divider`: «линейка секции 2 на 22 ниже верха подписи»; the header is 24 tall. */
private const val RULE_TOP = 22

/** The section's label: `type.section` as it is, 0.08 em (the sheets' 0.06 was their mistake, B-67). */
private val SECTION = FieldTokens.Type.Section

/** The room between the label's line and the rule: the design's 22 less the line of 16, kept under a taller label. */
private val RULE_GAP = RULE_TOP - SECTION.lineHeight

/**
 * A divider (B-32; components.json `divider`): a line of 1 dp in `color.divider`, static, as wide as it is given.
 */
@Composable
public fun FieldDivider(modifier: Modifier = Modifier) {
    val colour = FieldTheme.colors.divider
    Box(
        modifier
            .fillMaxWidth()
            .height(FieldTokens.Shape.DIVIDER_WIDTH.dp)
            .drawBehind { drawRect(colour) },
    )
}

/**
 * A section header (B-32; components.json `divider`): its [text] in small capitals in `color.muted`, and a rule of
 * 2 dp in the line 22 dp below the text's top, as the engine draws a section (`add('l', X, secY + 22, PW, 2, 1)`).
 * A heading for a screen reader. Where the label is taller than its line of 16 (a font scale above 1) the rule keeps
 * its 6 dp under the label and the header grows, rather than running through the words (B-89).
 */
@Composable
public fun FieldSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = FieldTheme.colors
    Layout(
        content = {
            BasicText(
                text.uppercase(),
                Modifier.semantics { heading() },
                style =
                    style(
                        SECTION,
                        FieldTheme.typography.body.fontFamily!!,
                        LocalDensity.current,
                    ).copy(color = colors.muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.fieldShape(FieldShapeKind.Line, radius = 1.dp))
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val label = measurables[0].measure(constraints.copy(minWidth = 0, minHeight = 0))
        // As wide as it is given; with no width at all, as wide as its words (cmp-ui-component §9).
        val width = constraints.constrainWidth(if (constraints.hasBoundedWidth) constraints.maxWidth else label.width)
        val top = maxOf(RULE_TOP.dp.roundToPx(), label.height + RULE_GAP.dp.roundToPx())
        val line = FieldTokens.Shape.LINE.dp
        val rule = measurables[1].measure(Constraints.fixed(width, line.roundToPx()))
        layout(width, constraints.constrainHeight(top + rule.height)) {
            label.place(0, 0)
            rule.place(0, top)
        }
    }
}
