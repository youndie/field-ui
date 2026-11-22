package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.roundToInt

/** components.json `extended-fab`: «высота 56», radius 28, «отступ 16, значок 24, зазор 8». */
private const val EXT_HEIGHT = 56
private const val EXT_PADDING = 16
private const val EXT_GAP = 8
private const val ICON = 24

/** components.json `fab-menu`: «пункты: капсулы 48, шаг 56», radius 24, «отступ 16, значок 24, зазор 12». */
private const val ITEM_HEIGHT = 48
private const val ITEM_STEP = 56
private const val ITEM_PADDING = 16
private const val ITEM_GAP = 12

/** The menu FAB's icons turn by this as they cross: the plus turned by it is the close icon (designed here, D14). */
private const val ICON_TURN = 45f

/** The page's items are 168 wide, the widest label's (R4-Actions, «Открыто»); the kit makes every item at least that. */
private const val ITEM_MIN_WIDTH = 168

/**
 * An extended FAB (B-20; components.json `extended-fab`): a capsule of the accent 56 tall, its icon 16 dp in and
 * its label in `type.label` 8 dp after, both in the ground's colour, a light source as the FAB is. When it is not
 * [expanded] — content scrolled under it — it collapses into the FAB's circle over `field.morph` (at once under
 * reduced motion): its width shrinks to 56 while the icon stays and the label fades out over the first half,
 * gone before the shrinking edge reaches its end (designed here, research D14). A press squashes it.
 */
@Composable
public fun FieldExtendedFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val eased by animateFloatAsState(
        if (expanded) 1f else 0f,
        tween(FieldTokens.Field.MORPH_MS.toInt(), easing = SmoothstepEasing),
        label = "extended",
    )
    val e = if (FieldTheme.reducedMotion) (if (expanded) 1f else 0f) else eased
    ExtendedFab(text, icon, onClick, modifier, e, enabled, interactionSource)
}

/** The extended FAB at [expansion], 0 the circle to 1 the capsule. Internal, for the public one and its tests. */
@Composable
internal fun ExtendedFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
    expansion: Float,
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    val content = if (enabled) colors.ground else colors.disabled
    Layout(
        {
            FieldIcon(icon, null, tint = content)
            BasicText(
                text,
                style = FieldTheme.typography.label.copy(color = content),
                maxLines = 1,
                softWrap = false,
            )
        },
        modifier
            .semantics(mergeDescendants = true) {}
            .fieldClickable(state, onClick, enabled, Role.Button)
            .fieldControlShape(
                state,
                enabled = enabled,
                kind = if (enabled) FieldShapeKind.Accent else FieldShapeKind.Block,
                radius = (EXT_HEIGHT / 2).dp,
                emission = 1f,
            ).clipToBounds(),
    ) { measurables, _ ->
        val h = EXT_HEIGHT.dp.roundToPx()
        val iconP = measurables[0].measure(Constraints())
        val labelP = measurables[1].measure(Constraints())
        val pad = EXT_PADDING.dp.toPx()
        val full = pad + ICON.dp.toPx() + EXT_GAP.dp.toPx() + labelP.width + pad
        val w = (h + (full - h) * expansion).roundToInt()
        // The label fades out over the first half of a collapse, and is gone before the edge reaches its end: the
        // capsule clips it, and a letter cut through by the edge read as broken (B-89 F-fab-02). It fades over the
        // last `pad` of room past its end, the room it has when the capsule is whole.
        val labelX = pad + ICON.dp.toPx() + EXT_GAP.dp.toPx()
        // The width past the label's end: `pad` when whole, less what the collapse has taken.
        val room = pad - (full - h) * (1 - expansion)
        val labelAlpha = minOf((2 * expansion - 1).coerceIn(0f, 1f), (room / pad).coerceIn(0f, 1f))
        layout(w, h) {
            iconP.place(pad.roundToInt(), (h - iconP.height) / 2)
            labelP.placeWithLayer(labelX.roundToInt(), (h - labelP.height) / 2) { alpha = labelAlpha }
        }
    }
}

/** One action of a [FieldFabMenu]: its [label], its 24 dp [icon], and what it does. */
@Immutable
public class FieldFabMenuItem(
    public val label: String,
    public val icon: ImageVector,
    public val onClick: () -> Unit,
)

/**
 * A FAB that opens a menu of actions (B-20; components.json `fab-menu`). Closed, the FAB with its [icon]. Open, the
 * FAB the selected block — the accent edge and fill, a light source — with the close icon, and the [items] above it
 * as capsules of 48, 56 apart, right-aligned with it, each the line round the surface with its icon and its label in
 * `type.label`, all as wide as the widest (168 at least). They fade in and out over `field.morph` (designed here,
 * research D14; at once under reduced motion). An action closes the menu; Escape closes it from the keyboard.
 */
@Composable
public fun FieldFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<FieldFabMenuItem>,
    modifier: Modifier = Modifier,
    icon: ImageVector = FieldIcons.Add,
    contentDescription: String? = null,
) {
    val colors = FieldTheme.colors
    val eased by animateFloatAsState(
        if (expanded) 1f else 0f,
        tween(FieldTokens.Field.MORPH_MS.toInt(), easing = SmoothstepEasing),
        label = "menu",
    )
    val shown = if (FieldTheme.reducedMotion) (if (expanded) 1f else 0f) else eased
    val fab = rememberFieldControlState()
    // A key that closes the menu from an action hands focus back to the FAB (B-89 F-fab-03): the actions stop
    // answering as the exit starts, and the focus they held went nowhere. A pointer's close leaves it be.
    val fabFocus = remember { FocusRequester() }
    Column(
        modifier.onKeyEvent { e ->
            if (expanded && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                fabFocus.requestFocus()
                onExpandedChange(false)
                true
            } else {
                false
            }
        },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy((ITEM_STEP - ITEM_HEIGHT).dp),
    ) {
        if (shown > 0.004f) {
            Column(
                // Every item as wide as the widest: the column takes its widest item's width and each fills it.
                Modifier.alpha(shown).width(IntrinsicSize.Max),
                verticalArrangement = Arrangement.spacedBy((ITEM_STEP - ITEM_HEIGHT).dp),
            ) {
                items.forEach { item ->
                    MenuItem(item, enabled = expanded) { byKey ->
                        if (byKey) fabFocus.requestFocus()
                        item.onClick()
                        onExpandedChange(false)
                    }
                }
            }
        }
        // The FAB turns with its actions (B-89 F-fab-01): from the accent circle to the selected block — its fill from
        // the accent to `accent.fill`, its edge the accent throughout — and from its icon to the close icon, over the
        // same eased value, the icons turning by an eighth as they cross (the plus lies on the close icon half-way).
        // Closed and still, it is the accent shape the FAB is.
        val turning = shown > 0f
        Box(
            Modifier
                .size(EXT_HEIGHT.dp)
                .focusRequester(fabFocus)
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .fieldClickable(fab, { onExpandedChange(!expanded) }, true, Role.Button)
                .fieldControlShape(
                    fab,
                    kind = if (turning) FieldShapeKind.Block else FieldShapeKind.Accent,
                    radius = (EXT_HEIGHT / 2).dp,
                    selected = shown,
                    emission = 1f,
                    color =
                        if (turning) {
                            colors.accent
                                .rgb()
                                .mix(
                                    colors.accentFill.rgb(),
                                    shown.toDouble(),
                                ).color()
                        } else {
                            null
                        },
                    edgeColor = if (turning) colors.accent else null,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (shown < 1f) {
                Box(
                    Modifier.graphicsLayer {
                        alpha = 1f - shown
                        rotationZ = ICON_TURN * shown
                    },
                ) {
                    FieldIcon(icon, if (expanded) null else contentDescription, tint = colors.ground)
                }
            }
            if (turning) {
                Box(
                    Modifier.graphicsLayer {
                        alpha = shown
                        rotationZ = ICON_TURN * (shown - 1f)
                    },
                ) {
                    FieldIcon(FieldIcons.Close, if (expanded) FieldTheme.strings.close else null, tint = colors.text)
                }
            }
        }
    }
}

@Composable
private fun MenuItem(
    item: FieldFabMenuItem,
    enabled: Boolean,
    onClick: (byKey: Boolean) -> Unit,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    Row(
        Modifier
            .height(ITEM_HEIGHT.dp)
            .widthIn(min = ITEM_MIN_WIDTH.dp)
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .fieldClickable(state, { onClick(!state.byPointer) }, enabled, Role.Button)
            .fieldControlShape(state, radius = (ITEM_HEIGHT / 2).dp)
            .padding(start = ITEM_PADDING.dp, end = ITEM_PADDING.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FieldIcon(item.icon, null, tint = colors.text)
        Spacer(Modifier.width(ITEM_GAP.dp))
        BasicText(item.label, style = FieldTheme.typography.label.copy(color = colors.text), maxLines = 1)
    }
}
