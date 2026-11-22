package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** components.json `top-app-bar`: «высота 56; с крупным заголовком 112». */
private const val BAR = 56
private const val LARGE_BAR = 112

/** The row the buttons and the title stand in: the bar above its 2 dp line (R4-Navigation: buttons at +3, 48 tall). */
private const val ROW = BAR - 2

/** components.json `top-app-bar`: «отступ 16». */
private const val PADDING = 16

/** The navigation button stands 4 dp in from the left (R4-Navigation, «Крупный заголовок»: the arrow's 48 at 236 in a bar at 232). */
private const val NAV_INSET = 4

/**
 * The title after a navigation button starts 56 dp in, as the text does in the bar with the search (the owner,
 * B-58 #5; components.json `top-app-bar` since 2026-11-21, B-65): 4 dp past the button's target.
 */
private const val TITLE_AFTER_NAV = 56

/** The large title's line stands 62 dp from the bar's top (R4-Navigation: its 44 dp box at +60, the 40 dp line centred). */
private const val LARGE_TITLE_TOP = 62

/**
 * Below the large title's 40 dp line the bar keeps the design's 10 dp (112 − 62 − 40), so a title grown by the font
 * scale grows the bar instead of running out of it (B-89 F-app-bars-02); at scale 1 the bar is 112 as drawn.
 */
private const val LARGE_TITLE_BOTTOM = 10

/**
 * A top app bar (B-33; components.json `top-app-bar`): a row of 56 on a plate of the surface (the engine's, research
 * X7) with a 2 dp line along its bottom,
 * the [title] in `type.title` 16 dp in, a [navigationIcon] 4 dp in from the left and [actions] at the right edge,
 * each a 48 dp button (`FieldIconButton`) on the bar's surface as on the bottom bar's: a mouse tints it, the keyboard's
 * ring stands on its edge (B-89 F-app-bars-01). [large] makes it 112 tall with the title in `type.headline` on a row of
 * its own under the buttons; taller only when the font scale makes the title's line taller than its 40 dp.
 *
 * [scrolled] — content scrolled under the bar — turns the line from `color.line` to the accent over `field.morph`
 * (designed here; at once under reduced motion). The line follows the medium as every line does.
 */
@Composable
public fun FieldTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrolled: Boolean = false,
    large: Boolean = false,
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val eased by animateFloatAsState(
        if (scrolled) 1f else 0f,
        tween(FieldTokens.Field.MORPH_MS.toInt(), easing = SmoothstepEasing),
        label = "line",
    )
    val accent = if (reduced) (if (scrolled) 1f else 0f) else eased
    // A large bar is at least 112 and as tall as its title needs; a small one is 56.
    val height = if (large) Modifier.heightIn(min = LARGE_BAR.dp) else Modifier.height(BAR.dp)
    // The engine lays the bar on a plate of the surface, which the medium moves and the light reaches (research X7).
    Box(modifier.fillMaxWidth().then(height).fieldShape(FieldShapeKind.Plain, radius = 0.dp)) {
        Row(Modifier.fillMaxWidth().height(ROW.dp), verticalAlignment = Alignment.CenterVertically) {
            if (navigationIcon != null) {
                Box(Modifier.padding(start = NAV_INSET.dp)) {
                    CompositionLocalProvider(LocalFieldBar provides true, navigationIcon)
                }
            }
            Box(Modifier.weight(1f)) {
                if (!large) {
                    BasicText(
                        title,
                        Modifier
                            .padding(
                                start =
                                    if (navigationIcon !=
                                        null
                                    ) {
                                        (TITLE_AFTER_NAV - NAV_INSET - 48).dp
                                    } else {
                                        PADDING.dp
                                    },
                                end = 8.dp,
                            ).semantics { heading() },
                        style = typography.title.copy(color = colors.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CompositionLocalProvider(LocalFieldBar provides true) {
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
        if (large) {
            BasicText(
                title,
                Modifier
                    .padding(top = LARGE_TITLE_TOP.dp, bottom = LARGE_TITLE_BOTTOM.dp)
                    .padding(horizontal = PADDING.dp)
                    .semantics { heading() },
                style = typography.headline.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // The line, and over it the accent fading in: two shapes, as the page draws one or the other.
        val line =
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
        if (accent < 1f) Box(line.fieldShape(FieldShapeKind.Line, radius = 1.dp))
        if (accent > 0f) Box(line.fieldShape(FieldShapeKind.Accent, radius = 1.dp, alpha = accent))
    }
}
