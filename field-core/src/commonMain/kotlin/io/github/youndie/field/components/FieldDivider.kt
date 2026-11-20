package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole

/** components.json `divider`: «линейка секции 2 на 22 ниже верха подписи»; the header is 24 tall. */
private const val RULE_TOP = 22
private const val HEADER = RULE_TOP + 2

/** The section's label: `type.section` with the pages' tracking of 0.06 em, as the text field's label (B-44, research D14). */
private val SECTION = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 700, caps = true, tracking = 0.06)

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
 * A heading for a screen reader.
 */
@Composable
public fun FieldSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = FieldTheme.colors
    Box(modifier.fillMaxWidth().height(HEADER.dp)) {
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
        Box(
            Modifier
                .offset(y = RULE_TOP.dp)
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Line, radius = 1.dp),
        )
    }
}
