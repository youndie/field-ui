package io.github.youndie.field.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/**
 * One of [FieldIcons] at the 24 dp of the icon grid, in [tint]: the content colour of the component that shows
 * it — muted, text, accent or disabled (the icon page's rule 8). A selected icon takes the accent and the light,
 * never a filled variant (rule 7).
 *
 * @param contentDescription what a screen reader says; `null` for an icon beside a text that says it already
 */
@Composable
public fun FieldIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = FieldTheme.colors.text,
) {
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        modifier = modifier.size(FieldTokens.Icons.GRID.dp),
        colorFilter = ColorFilter.tint(tint),
    )
}
