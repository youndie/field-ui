package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel

/** components.json `badge`: «число: высота 20, ширина от 20; точка Ø 10», radius 10, «отступ 6», «12 / 16 · 700». */
private const val HEIGHT = 20
private const val DOT = 10
private const val PADDING = 6
private val NUMBER = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 700, caps = false, tracking = 0.0)

/** The badge on an icon is 16 tall in 11 / 16 · 700 (R4-Communication, «На иконке»). */
private const val COMPACT_HEIGHT = 16
private val COMPACT = FieldTypeRole(size = 11.0, lineHeight = 16.0, weight = 700, caps = false, tracking = 0.0)

/** On an icon the badge's right edge stands 10 dp past the icon's and its top 6 dp above it (R4-Communication). */
private const val OVER_RIGHT = 10
private const val OVER_TOP = 6

/**
 * A badge (B-21; components.json `badge`): static, filled with the accent. With a [text] — a number — a capsule 20
 * tall and at least 20 wide, the text in 12 / 16 · 700 in the ground's colour 6 dp in; without one, a dot of 10. A
 * blank [text] is no number: it is the dot, not an empty capsule.
 * [compact] is the badge an icon carries: 16 tall in 11 / 16, as the page draws it on the bell.
 */
@Composable
public fun FieldBadge(
    text: String? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = FieldTheme.colors
    // A blank text drew a 20 dp disc with nothing in it, twice the dot, saying nothing (B-89 F-badge-02).
    if (text.isNullOrBlank()) {
        Box(modifier.size(DOT.dp).fieldShape(FieldShapeKind.Accent, radius = (DOT / 2).dp))
        return
    }
    val h = if (compact) COMPACT_HEIGHT else HEIGHT
    val role = if (compact) COMPACT else NUMBER
    Box(
        modifier
            .height(h.dp)
            .defaultMinSize(minWidth = HEIGHT.dp)
            .semantics { contentDescription = text }
            .fieldShape(FieldShapeKind.Accent, radius = (h / 2f).dp),
        contentAlignment = Alignment.Center,
    ) {
        FieldLabel(
            text,
            style(role, FieldTheme.typography.body.fontFamily!!, LocalDensity.current).copy(color = colors.ground),
            Modifier.padding(horizontal = PADDING.dp),
        )
    }
}

/**
 * [content] — an icon — with a [badge] over its top end corner: the badge's end 10 dp past the content's and its top
 * 6 dp above it, as the page sets the badge on the bell. A number wider than 20 dp keeps that badge's start and grows
 * away from the content, so the icon shows whatever the count. The badge takes no room in the layout.
 */
@Composable
public fun FieldBadgedBox(
    badge: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        content()
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .layout { m, c ->
                    val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                    // Placed from the corner, taking no room: a badge up to the number's 20 dp has its end 10 past
                    // the content's and its top 6 above it, as the page sets the «3». A longer number keeps that
                    // badge's start, 10 inside the content's end, and grows away from the content: grown from its end,
                    // «999+» stood over the whole bell (B-89 F-badge-01).
                    val start = OVER_RIGHT.dp.roundToPx() - minOf(p.width, HEIGHT.dp.roundToPx())
                    layout(0, 0) { p.placeRelative(start, -OVER_TOP.dp.roundToPx()) }
                },
            content = badge,
        )
    }
}
