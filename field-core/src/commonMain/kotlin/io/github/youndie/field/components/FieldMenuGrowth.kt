package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.roundToInt

/** The menu's own content shows over the last 15 % of its growth, as the FAB's sheet's does (B-28). */
private const val CONTENT_FROM = 0.85f

/** The growing block's test tag: present only while a menu grows. */
internal const val MENU_GROWTH_TAG = "field-menu-growth"

/**
 * Where a popup's menu grows from: its source's rectangle in the popup's own pixels, recorded by the popup's position
 * provider when it places the popup. Read by layout only, so it is a plain holder, not state: the growth relays the
 * layout every frame.
 */
internal class GrowSource {
    var rect: Rect? = null

    /** Records [pick] of the [anchor]'s bounds — all of it by default — relative to the popup placed [at]. */
    fun record(
        anchor: IntRect,
        at: IntOffset,
        pick: (IntRect) -> IntRect = { it },
    ) {
        val r = pick(anchor)
        rect =
            Rect(
                (r.left - at.x).toFloat(),
                (r.top - at.y).toFloat(),
                (r.right - at.x).toFloat(),
                (r.bottom - at.y).toFloat(),
            )
    }
}

/**
 * A menu opening (B-71; components.json `menu`, `split-button` since 2026-11-21): a block grows from [source]'s
 * rectangle to the menu's over `field.morph`, smoothstep, and the menu's [content] — its own block and items — fades
 * in over the last 15 %; the growing block goes once it has grown. Under reduced motion nothing grows: the content
 * fades in over `overlay.fade`. Until the popup is placed and the source known, the block stands at the menu's own
 * rectangle.
 */
@Composable
internal fun GrowFromSource(
    source: GrowSource,
    content: @Composable () -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val m = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val ms = if (reduced) FieldTokens.Field.OVERLAY_FADE_MS else FieldTokens.Field.MORPH_MS
        m.animateTo(1f, tween(ms.toInt(), easing = SmoothstepEasing))
    }
    val growing by remember(reduced) { derivedStateOf { !reduced && m.value < 1f } }
    Layout({
        if (growing) {
            Box(
                Modifier
                    .layoutId("block")
                    .testTag(MENU_GROWTH_TAG)
                    .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp),
            )
        }
        Box(
            Modifier.layoutId("content").graphicsLayer {
                val p = m.value
                alpha = if (reduced) p else ((p - CONTENT_FROM) / (1 - CONTENT_FROM)).coerceIn(0f, 1f)
            },
        ) { content() }
    }) { measurables, c ->
        val body = measurables.first { it.layoutId == "content" }.measure(c)
        val block = measurables.firstOrNull { it.layoutId == "block" }
        val full = Rect(0f, 0f, body.width.toFloat(), body.height.toFloat())
        val p = m.value
        val start = source.rect ?: full
        val cur =
            Rect(
                start.left + (full.left - start.left) * p,
                start.top + (full.top - start.top) * p,
                start.right + (full.right - start.right) * p,
                start.bottom + (full.bottom - start.bottom) * p,
            )
        val shape =
            block?.measure(
                Constraints.fixed(cur.width.roundToInt().coerceAtLeast(0), cur.height.roundToInt().coerceAtLeast(0)),
            )
        layout(body.width, body.height) {
            shape?.place(cur.left.roundToInt(), cur.top.roundToInt())
            body.place(0, 0)
        }
    }
}
