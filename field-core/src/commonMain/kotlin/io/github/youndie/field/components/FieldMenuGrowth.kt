package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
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

/** The test tag of a menu's own content in its popup: the menu's block as the popup places it. */
internal const val MENU_CONTENT_TAG = "field-menu-content"

/**
 * Where a popup's menu grows from, in the popup's own pixels, recorded by the popup's position provider when it places
 * the popup: the edge of the source facing the menu, [line] px thick — its bottom when the menu stands below, its top
 * when above — so the growth never covers the control that opened it (B-77; a growth from the whole source hid the
 * combo field under a block for 150 ms). Read by layout only, so it is a plain holder, not state: the growth relays
 * the layout every frame.
 */
internal class GrowSource(
    private val line: Int,
) {
    var rect: Rect? = null

    /** Records the edge of [pick] of the [anchor]'s bounds — all of it by default — facing the popup placed [at]. */
    fun record(
        anchor: IntRect,
        at: IntOffset,
        pick: (IntRect) -> IntRect = { it },
    ) {
        val r = pick(anchor)
        val below = at.y >= r.center.y
        val top = if (below) r.bottom - line else r.top
        rect =
            Rect(
                (r.left - at.x).toFloat(),
                (top - at.y).toFloat(),
                (r.right - at.x).toFloat(),
                (top + line - at.y).toFloat(),
            )
    }
}

/**
 * A menu opening (B-71; components.json `menu`, `split-button` since 2026-11-21): a block grows from [source]'s
 * rectangle to the menu's over `field.morph`, smoothstep, and the menu's [content] — its own block and items — fades
 * in over the last 15 %, inside the growing block, never past it (B-89: drawn at its full size it stood beside the
 * block for the last frames, a second, larger menu); the growing block goes once it has grown. Under reduced motion
 * nothing grows: the content fades in over `overlay.fade`. Until the popup is placed and the source known, nothing is
 * drawn (B-77).
 *
 * When [visible] turns false it closes the same way back (B-82): the content fades over the first 15 %, the block
 * shrinks into the source's edge over `field.morph` — under reduced motion the content fades over `overlay.fade` —
 * and then [onGone] lets the popup go.
 *
 * Its items answer the pointer only while it is open and grown (B-89): a press on them while they grow in, invisible,
 * or while they close — a double click on an option, a click where a faded row had stood — is taken before them.
 *
 * [motion] is the way from the source to the menu, 0..1: the control that opened it reads it to stay open while the
 * menu closes and to fade with it (B-100).
 */
@Composable
internal fun GrowFromSource(
    source: GrowSource,
    visible: Boolean = true,
    onGone: () -> Unit = {},
    motion: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) },
    content: @Composable () -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val m = motion
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(visible) {
        val ms = if (reduced) FieldTokens.Field.OVERLAY_FADE_MS else FieldTokens.Field.MORPH_MS
        m.animateTo(if (visible) 1f else 0f, tween(ms.toInt(), easing = SmoothstepEasing))
        if (!visible) gone()
    }
    val growing by remember(reduced) { derivedStateOf { !reduced && m.value < 1f } }
    val open by rememberUpdatedState(visible)
    val shown by remember { derivedStateOf { open && m.value >= 1f } }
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
            Modifier
                .layoutId("content")
                .testTag(MENU_CONTENT_TAG)
                .pointerInput(Unit) {
                    // Before the items see it: a menu not shown takes no press.
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            if (!shown) e.changes.forEach { it.consume() }
                        }
                    }
                }.drawWithContent {
                    val p = m.value
                    val start = source.rect
                    // Growing, the content is drawn only where the block stands; grown, or reduced, all of it.
                    if (reduced || p >= 1f || start == null) {
                        drawContent()
                    } else {
                        val r = grown(start, Rect(0f, 0f, size.width, size.height), p)
                        clipRect(r.left, r.top, r.right, r.bottom) { this@drawWithContent.drawContent() }
                    }
                }.graphicsLayer {
                    val p = m.value
                    alpha = if (reduced) p else ((p - CONTENT_FROM) / (1 - CONTENT_FROM)).coerceIn(0f, 1f)
                },
        ) { content() }
    }) { measurables, c ->
        val body = measurables.first { it.layoutId == "content" }.measure(c)
        val block = measurables.firstOrNull { it.layoutId == "block" }
        val full = Rect(0f, 0f, body.width.toFloat(), body.height.toFloat())
        val p = m.value
        // Unknown until the popup is placed: then the block waits, rather than flash at the menu's size (B-77).
        val start = source.rect
        val cur = start?.let { grown(it, full, p) }
        val shape =
            if (cur == null) {
                null
            } else {
                block?.measure(
                    Constraints.fixed(
                        cur.width.roundToInt().coerceAtLeast(0),
                        cur.height.roundToInt().coerceAtLeast(0),
                    ),
                )
            }
        layout(body.width, body.height) {
            if (shape != null && cur != null) shape.place(cur.left.roundToInt(), cur.top.roundToInt())
            body.place(0, 0)
        }
    }
}

/** The growing block at [p] of the way from the source's [start] to the menu's [full] rectangle. */
private fun grown(
    start: Rect,
    full: Rect,
    p: Float,
): Rect =
    Rect(
        start.left + (full.left - start.left) * p,
        start.top + (full.top - start.top) * p,
        start.right + (full.right - start.right) * p,
        start.bottom + (full.bottom - start.bottom) * p,
    )
