package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.type.FieldLabel
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** The four button styles of the component page (components.json `button`). */
public enum class FieldButtonStyle {
    /** Filled with the accent; the label on it in the ground colour. */
    Filled,

    /** A block: the surface inside the line. */
    Tonal,

    /** The ground inside the line. */
    Outlined,

    /** No shape at rest; the label in the accent. */
    Text,
}

/**
 * Inside a bar or a toolbar (B-34), an icon button on the bar's surface: a mouse over it tints its shape with the
 * pages' `--press` at 8 %, and the keyboard's ring stands on the shape's edge (R4-Navigation, «Наведение», «Фокус»).
 */
internal val LocalFieldBar = staticCompositionLocalOf { false }
private const val BAR_HOVER = 0.08f

/** components.json `button`: 44 tall, 88 wide at least, 16 inside, a 24 dp icon; the touch target 48. */
private const val BUTTON_HEIGHT = 44
private const val BUTTON_MIN_WIDTH = 88
private const val BUTTON_PADDING = 16
private const val ICON_GAP = 8

/** The loading breath (the prototype's `breath = 1 + sin(t · 5.236 − π/2)`): 0 to 2 dp and back every 1.2 s. */
private const val BREATH_RATE = 5.236

/** The loading bar (the component page): 2 dp tall, 10 dp from the sides, its bottom 5 dp above the button's. */
private const val BAR_INSET = 10
private const val BAR_BOTTOM = 5

/**
 * A button on the field (B-15): one of four [style]s, a label and an optional leading [icon].
 *
 * A press squashes the shape by `field.press` and sends a tap and a release through the field; a filled, tonal or
 * outlined button keeps its shape under a hovering mouse, a text button shows the surface under it (the component
 * page). [loading] — a text button's surface shown under it — makes the button a light source whose contour breathes out to 2 dp every 1.2 s while a
 * `medium.pulse` leaves it at the same period; when loading ends, one `medium.swell` (the prototype's success), and
 * the contour eases back over `field.morph`.
 * [progress], when given, draws the loading's bar at that share. The visible shape is 44 dp tall; the touch target
 * is 48.
 */
@Composable
public fun FieldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FieldButtonStyle = FieldButtonStyle.Filled,
    enabled: Boolean = true,
    loading: Boolean = false,
    progress: Float? = null,
    icon: ImageVector? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    ButtonImpl(text, onClick, modifier, style, enabled, loading, progress, icon, interactionSource)
}

/** [FieldButton]'s body, for the components built of a button (the split button's action). */
@Composable
internal fun ButtonImpl(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FieldButtonStyle = FieldButtonStyle.Filled,
    enabled: Boolean = true,
    loading: Boolean = false,
    progress: Float? = null,
    icon: ImageVector? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val breath = rememberLoadingBreath(loading && enabled, state)
    // A text button's block comes and goes with the press's tween, its word turning with it (B-89 F-buttons-01).
    val shown = rememberPressShown(pressed && enabled)
    val shapeless = style == FieldButtonStyle.Text
    val content =
        when {
            !enabled -> colors.disabled
            style == FieldButtonStyle.Filled -> colors.ground
            shapeless -> lerp(colors.accent, colors.text, shown)
            else -> colors.text
        }
    val kind =
        when (style) {
            FieldButtonStyle.Filled -> if (enabled) FieldShapeKind.Accent else FieldShapeKind.Disabled
            FieldButtonStyle.Tonal -> FieldShapeKind.Block
            FieldButtonStyle.Outlined -> if (enabled) FieldShapeKind.Ground else FieldShapeKind.Disabled
            FieldButtonStyle.Text -> if (shown > 0f) FieldShapeKind.Block else FieldShapeKind.Plain
        }
    // Loading, a text button shows its surface, breathing and lit, as the icon button does (B-89 F-buttons-04); a
    // mouse's surface comes and goes over `press.fade`, as the press block does (the designer's 27, B-107).
    val hover = rememberHoverShown(hovered && enabled)
    val plate = if (loading && enabled) 1f else hover
    val shapeVisible = !shapeless || (enabled && (shown > 0f || plate > 0f))
    TouchTarget(
        modifier
            .fieldClickable(state, onClick, enabled, Role.Button)
            .semantics { if (loading) stateDescription = "Loading" },
    ) {
        ButtonContent(
            Modifier
                .height(BUTTON_HEIGHT.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = kind,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    emission = if (loading) LOADING_EMISSION else null,
                    color = if (shapeless && shown == 0f) colors.surface else null,
                    outset = breath.dp,
                    alpha = if (shapeless) max(plate, shown) else 1f,
                    visible = shapeVisible,
                ).loadingBar(
                    if (loading &&
                        enabled
                    ) {
                        progress
                    } else {
                        null
                    },
                    if (style ==
                        FieldButtonStyle.Filled
                    ) {
                        colors.ground
                    } else {
                        colors.accent
                    },
                ),
            icon = icon?.let { { FieldIcon(it, null, tint = content) } },
        ) {
            FieldLabel(
                text,
                FieldTheme.typography.label.copy(color = content),
            )
        }
    }
}

/**
 * A button that is one icon (components.json `button`, «icon»): 44 × 44 visible, 48 to touch. At rest no shape;
 * a hovering mouse shows the surface, a press the pressed block.
 */
@Composable
public fun FieldIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    IconButtonImpl(icon, contentDescription, onClick, modifier, enabled, loading, interactionSource)
}

/**
 * [FieldIconButton]'s body, for the components built of icon buttons (a list row's actions, B-117): [iconTint] colours
 * the icon of an enabled button (`color.text` without it); with [acts] false the button is drawn as enabled but takes
 * no click, focus or reader's action — an action not yet offered.
 */
@Composable
internal fun IconButtonImpl(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    iconTint: Color? = null,
    acts: Boolean = true,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val breath = rememberLoadingBreath(loading && enabled, state)
    val inBar = LocalFieldBar.current
    val focused by state.source.collectIsFocusedAsState()
    val tint = hoverOverlay(FieldTheme.mode, BAR_HOVER)
    // The pressed block comes and goes with the press's tween (B-89 F-buttons-01); the surface a mouse or loading
    // shows stays whole under it.
    val shown = rememberPressShown(pressed && enabled)
    // A mouse's surface, or on a bar its tint, comes and goes over `press.fade` (the designer's 27, B-107).
    val hover = rememberHoverShown(hovered && enabled)
    val plate =
        when {
            loading -> 1f
            inBar -> 0f
            else -> hover
        }
    TouchTarget(modifier.fieldClickable(state, onClick, enabled && acts, Role.Button)) {
        Box(
            Modifier
                .size(BUTTON_HEIGHT.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (shown > 0f) FieldShapeKind.Block else FieldShapeKind.Plain,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    emission = if (loading) LOADING_EMISSION else null,
                    color = if (shown == 0f) colors.surface else null,
                    outset = breath.dp,
                    alpha = max(plate, shown),
                    // On a bar's surface the surface would not show: there a mouse tints it instead.
                    visible = enabled && (shown > 0f || plate > 0f),
                    ring = !inBar,
                ).then(
                    if (inBar) {
                        Modifier
                            // The tint gives way to the pressed block as the block comes in.
                            .drawBehind { if (hover > 0f) drawRect(tint, alpha = hover * (1f - shown)) }
                            .fieldFocusRing(
                                focused && enabled && !state.byPointer,
                                FieldTokens.Shape.RADIUS.dp,
                                colors.focus,
                                inset = 0.dp,
                            )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            FieldIcon(icon, contentDescription, tint = if (enabled) iconTint ?: colors.text else colors.disabled)
        }
    }
}

/**
 * A toggle button with a label (B-16; components.json `toggle-button`): a button of 44 whose block is the tonal
 * one while off — the line round the surface — and the selected one while [checked] — the accent edge and fill, a
 * light source; its label in `type.label` at 500 in both states (components.json `toggle-button` since 2026-11-21,
 * B-68). It turns over 160 ms, as the chip does. A press squashes it; the touch target is 48.
 */
@Composable
public fun FieldToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    val content = if (enabled) colors.text else colors.disabled
    val turn = rememberToggleTurn(checked)
    TouchTarget(
        modifier
            .semantics { toggleableState = ToggleableState(checked) }
            .fieldClickable(state, { onCheckedChange(!checked) }, enabled, Role.Checkbox),
    ) {
        ButtonContent(
            Modifier
                .height(BUTTON_HEIGHT.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = FieldShapeKind.Block,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    selected = turn,
                ),
            icon = icon?.let { { FieldIcon(it, null, tint = content) } },
        ) {
            FieldLabel(
                text,
                FieldTheme.typography.label.copy(color = content),
            )
        }
    }
}

/**
 * A toggle button that is one icon (B-16): 44 × 44 on a 48 dp target. Off, no shape at rest — a hovering mouse
 * shows the surface, a press the pressed block — and the icon in `color.muted`; [checked], the selected block, a
 * light source, with the icon in the text colour, turning over 160 ms. Disabled, the disabled block, as the page
 * draws it.
 */
@Composable
public fun FieldIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState(interactionSource)
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    // The pressed block comes and goes with the press's tween (B-89 F-buttons-01), the selected one with the turn
    // (F-buttons-02).
    val shown = rememberPressShown(pressed && enabled)
    val turn = rememberToggleTurn(checked)
    val held = max(turn, shown)
    val shaped = !enabled || held > 0f
    // A mouse's surface comes and goes over `press.fade` (the designer's 27, B-107).
    val hover = rememberHoverShown(hovered && enabled)
    TouchTarget(
        modifier
            .semantics { toggleableState = ToggleableState(checked) }
            .fieldClickable(state, { onCheckedChange(!checked) }, enabled, Role.Checkbox),
    ) {
        Box(
            Modifier
                .size(BUTTON_HEIGHT.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (shaped) FieldShapeKind.Block else FieldShapeKind.Plain,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    selected = turn,
                    color = if (shaped) null else colors.surface,
                    alpha = if (!enabled) 1f else max(hover, held),
                    visible = shaped || hover > 0f,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FieldIcon(
                icon,
                contentDescription,
                tint =
                    when {
                        !enabled -> colors.disabled
                        else -> lerp(colors.muted, colors.text, held)
                    },
            )
        }
    }
}

/** The prototype's loading source: `e = max(press, loading · 0.6)`. */
private const val LOADING_EMISSION = 0.6f

/**
 * A toggle button turns selected over the chip's 160 ms (the prototype's `tw('chip' + i, s.chip[i], 160)`): no
 * prototype has a toggle button, and the chip is the same block turned selected (B-89 F-buttons-02, research D14);
 * `motion.select.change` since 2026-11-22 (B-97).
 * Instant under reduced motion, as the engine's `tw` without `keep`.
 */
private const val TOGGLE_TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/** A toggle button's selection, 0..1, turning over [TOGGLE_TURN_MS]. */
@Composable
private fun rememberToggleTurn(checked: Boolean): Float {
    val target = if (checked) 1f else 0f
    val eased by animateFloatAsState(target, tween(TOGGLE_TURN_MS, easing = SmoothstepEasing), label = "turn")
    return if (FieldTheme.reducedMotion) target else eased
}

/**
 * The press as the shape draws it — the engine's `held`, 70 ms of smoothstep, the target itself under reduced
 * motion — for a control whose block exists only while pressed: the block's alpha and its word's colour follow it,
 * so the block neither pops in whole nor leaves while its press is still easing out (B-89 F-buttons-01).
 */
@Composable
private fun rememberPressShown(pressed: Boolean): Float {
    val target = if (pressed) 1f else 0f
    val eased by animateFloatAsState(target, tween(PRESS_MS, easing = SmoothstepEasing), label = "shown")
    return if (FieldTheme.reducedMotion) target else eased
}

/**
 * While [loading], the breath of the contour in dp (0 under reduced motion) on the frame clock, with a
 * `medium.pulse` from the shape's centre every 1.2 s from the start; when it ends, one `medium.swell`, and the
 * breath eases from where it stands to 0 over `field.morph`, 280 ms of smoothstep.
 */
@Composable
private fun rememberLoadingBreath(
    loading: Boolean,
    state: io.github.youndie.field.shape.FieldControlState,
): Float {
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val reduced = FieldTheme.reducedMotion
    var breath by remember { mutableFloatStateOf(0f) }
    var wasLoading by remember { mutableStateOf(false) }
    LaunchedEffect(loading, reduced, host) {
        fun centre(): Offset? {
            val c = state.coordinates ?: return null
            return host?.positionOf(c, Offset(c.size.width / 2f, c.size.height / 2f))
        }
        if (!loading) {
            if (wasLoading) centre()?.let { host?.emit(FieldEvent.Swell, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
            wasLoading = false
            // The engine's loading always ends after three whole breaths, at 0; the kit's ends where the caller says,
            // so the contour eases back from wherever it stands over `field.morph` (B-89 F-buttons-03).
            val from = breath
            if (from > 0f && !reduced) {
                val start = withFrameMillis { it }
                do {
                    val p = withFrameMillis { now -> ((now - start) / FieldTokens.Field.MORPH_MS).coerceIn(0.0, 1.0) }
                    breath = from * (1 - SmoothstepEasing.transform(p.toFloat()))
                } while (p < 1.0)
            }
            breath = 0f
            return@LaunchedEffect
        }
        wasLoading = true
        val start = withFrameMillis { it }
        var nextPulse = 0.0
        while (true) {
            withFrameMillis { now ->
                val el = (now - start) / 1000.0
                breath = if (reduced) 0f else (1 + sin(el * BREATH_RATE - PI / 2)).toFloat()
                if (el >= nextPulse) {
                    nextPulse += FieldTokens.Medium.PULSE_PERIOD_MS / 1000
                    centre()?.let { host?.emit(FieldEvent.Pulse, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
                }
            }
        }
    }
    return breath
}

/** The loading's bar, drawn over the button's fill at [progress] of its inner width; nothing when `null`. */
private fun Modifier.loadingBar(
    progress: Float?,
    color: Color,
): Modifier =
    drawWithContent {
        drawContent()
        if (progress == null) return@drawWithContent
        val inset = BAR_INSET.dp.toPx()
        val h =
            FieldTokens.Shape.LINE.dp
                .toPx()
        val w = (size.width - 2 * inset) * progress.coerceIn(0f, 1f)
        drawRoundRect(color, Offset(inset, size.height - BAR_BOTTOM.dp.toPx() - h), Size(w, h), CornerRadius(h / 2))
    }

/**
 * The touch target around a control's visible shape (tokens.json `touch.min`): at least 48 dp each way, the
 * shape centred in it. A width or height the caller sets reaches the shape as its minimum, so
 * `Modifier.width(132.dp)` widens the button itself, not only the target around it.
 */
@Composable
internal fun TouchTarget(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, c ->
        val touch =
            FieldTokens.Shape.TOUCH_MIN.dp
                .roundToPx()
        val child = measurables.single().measure(c.copy(minHeight = 0, minWidth = c.minWidth))
        val w = maxOf(child.width, c.minWidth, minOf(touch, c.maxWidth))
        val h = maxOf(child.height, c.minHeight, minOf(touch, c.maxHeight))
        layout(w, h) { child.place((w - child.width) / 2, (h - child.height) / 2) }
    }
}

/**
 * A button's inside: `button.inner` 16 dp from the sides, an optional icon 8 dp before the label, at least 88 dp
 * wide or as wide as the caller asks. The label is given exactly the width left, so it centres itself at the
 * fractional x the page puts it at (`FieldLabel`).
 */
@Composable
private fun ButtonContent(
    modifier: Modifier,
    icon: (@Composable () -> Unit)?,
    label: @Composable () -> Unit,
) {
    Layout(
        {
            icon?.invoke()
            label()
        },
        modifier,
    ) { measurables, c ->
        val pad = BUTTON_PADDING.dp.roundToPx()
        val gap = ICON_GAP.dp.roundToPx()
        val iconPlaceable =
            if (measurables.size ==
                2
            ) {
                measurables[0].measure(c.copy(minWidth = 0, minHeight = 0))
            } else {
                null
            }
        val labelMeasurable = measurables.last()
        val lead = iconPlaceable?.let { it.width + gap } ?: 0
        val textWidth = labelMeasurable.maxIntrinsicWidth(c.maxHeight)
        val w =
            maxOf(c.minWidth, BUTTON_MIN_WIDTH.dp.roundToPx(), minOf(c.maxWidth, 2 * pad + lead + textWidth))
        val labelWidth = (w - 2 * pad - lead).coerceAtLeast(0)
        val h = c.maxHeight.takeIf { c.hasBoundedHeight } ?: BUTTON_HEIGHT.dp.roundToPx()
        val labelPlaceable =
            labelMeasurable.measure(
                c.copy(minWidth = labelWidth, maxWidth = labelWidth, minHeight = 0),
            )
        layout(w, h) {
            iconPlaceable?.place(pad, (h - iconPlaceable.height) / 2)
            labelPlaceable.place(pad + lead, (h - labelPlaceable.height) / 2)
        }
    }
}
