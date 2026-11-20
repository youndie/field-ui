package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.containerPaints
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.fabMorph
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.max

/** components.json `fab`: a circle of 56, a 24 dp icon; its touch target is the circle. */
private const val FAB = 56

/**
 * A floating action button (B-19): a circle of the accent, a light source while it rests, its icon in the ground's
 * colour on it. A press squashes it by `field.press` and sends a tap and a release through the field.
 */
@Composable
public fun FieldFab(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    FabImpl(icon, contentDescription, onClick, modifier, enabled, interactionSource)
}

/** [FieldFab] at another [diameter]: the bottom app bar's is 48 (components.json `bottom-app-bar`). */
@Composable
internal fun FabImpl(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    diameter: Int = FAB,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    Box(
        modifier
            .size(diameter.dp)
            .fieldClickable(state, onClick, enabled, Role.Button)
            .fieldControlShape(
                state,
                enabled = enabled,
                kind = if (enabled) FieldShapeKind.Accent else FieldShapeKind.Block,
                radius = (diameter / 2f).dp,
                emission = 1f,
            ),
        contentAlignment = Alignment.Center,
    ) {
        FieldIcon(icon, contentDescription, tint = if (enabled) colors.ground else colors.disabled)
    }
}

/** One primitive the FAB prototype draws, laid where it stands: its rectangle, radius, colours, light and alpha. */
@Composable
private fun MorphShape(p: FieldPrim) {
    val kind =
        when (p.k) {
            "a" -> FieldShapeKind.Accent
            "l" -> FieldShapeKind.Line
            else -> FieldShapeKind.Block
        }
    Box(
        Modifier
            .offset(p.x.dp, p.y.dp)
            .size(p.w.dp, p.h.dp)
            .fieldShape(
                kind = kind,
                radius = p.r.dp,
                pressed = (p.p ?: 0.0).toFloat(),
                emission = p.e?.toFloat(),
                alpha = (p.al ?: 1.0).toFloat(),
                color = p.col?.let { Color(it.r.toInt(), it.g.toInt(), it.b.toInt()) },
                edgeColor = p.ecol?.let { Color(it.r.toInt(), it.g.toInt(), it.b.toInt()) },
            ),
    )
}

/**
 * The morph of a FAB into a sheet at progress [m], drawn in a box of [width] × [height] (B-12's `fabMorph`): the
 * FAB at ([fx], [fy]), the sheet at [sheetY] reaching 4 dp past the bottom. Internal, for the sheet and its tests.
 */
@Composable
internal fun FabMorph(
    m: Double,
    fx: Double,
    fy: Double,
    sheetY: Double,
    width: Double,
    height: Double,
    pressed: Double = 0.0,
) {
    val prims =
        fabMorph(
            m,
            fx,
            fy,
            sheetY,
            width,
            height,
            pressed,
            FieldTheme.colors.containerPaints(),
            FieldTheme.reducedMotion,
        )
    for (p in prims) MorphShape(p)
}

/**
 * A FAB that grows into a sheet (components.json `fab`, «раскрытие в лист»; the FAB prototype): one primitive all
 * the way — its size and radius change over `field.morph`, its fill turns from the accent to the surface over the
 * last 40 %, a 50 % scrim darkens what it covers, the sheet's handle appears with the surface. A press on the scrim
 * folds it back. Under reduced motion the button and the sheet cross-fade within 150 ms.
 *
 * Fill the screen (or the [io.github.youndie.field.host.FieldHost]) with it: the FAB stands [fabMargin] from the
 * bottom right, the sheet takes [sheetHeight] at the bottom, full width. Choices made here (research D14): the
 * margin of 16 dp and the sheet's content fading in over the last 15 % of the morph and following the sheet's top,
 * as the prototype's labels do.
 */
@Composable
public fun FieldFabSheet(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    sheetHeight: Dp,
    modifier: Modifier = Modifier,
    fabMargin: Dp = 16.dp,
    sheetContent: @Composable () -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val m by animateFloatAsState(
        if (expanded) 1f else 0f,
        // The prototype keeps the morph's time under reduced motion (`tw(…, keep)`): a 150 ms cross-fade.
        tween(
            if (reduced) FieldTokens.ReducedMotion.MORPH_CROSSFADE_MS.toInt() else FieldTokens.Field.MORPH_MS.toInt(),
            easing = SmoothstepEasing,
        ),
        label = "morph",
    )
    val fabState = rememberFieldControlState()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = maxWidth.value.toDouble()
        val h = maxHeight.value.toDouble()
        val fx = w - fabMargin.value - FAB
        val fy = h - fabMargin.value - FAB
        val sheetY = h - sheetHeight.value
        if (m > 0.004f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f * m)))
            // Only the scrim above the sheet folds it back: a press on the sheet is the sheet's.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(sheetY.dp)
                    .clickable(
                        remember { MutableInteractionSource() },
                        null,
                        enabled = expanded,
                    ) { onExpandedChange(false) },
            )
        }
        if (m < 0.004f) {
            Box(Modifier.offset(fx.dp, fy.dp)) {
                FieldFab(icon, contentDescription, { onExpandedChange(true) }, interactionSource = fabState.source)
            }
        } else {
            FabMorph(m.toDouble(), fx, fy, sheetY, w, h)
            // The plus fades out over the first third (`1 − 3m`), the sheet's content in over the last 15 %.
            val plus = max(0f, 1 - 3 * m)
            if (plus > 0f) {
                val x = fx * (1 - m)
                val y = fy + (sheetY - fy) * m
                Box(
                    Modifier.offset((x + 16).dp, (y + 16).dp).alpha(plus),
                ) { FieldIcon(icon, null, tint = FieldTheme.colors.ground) }
            }
            val shown = if (reduced) m else ((m - 0.85f) / 0.15f).coerceIn(0f, 1f)
            if (shown > 0f) {
                val top = if (reduced) sheetY else sheetY + (fy - sheetY) * (1 - m)
                Box(
                    Modifier
                        .offset(y = top.dp)
                        .fillMaxWidth()
                        .height(sheetHeight)
                        .alpha(shown),
                ) { sheetContent() }
            }
        }
    }
}
