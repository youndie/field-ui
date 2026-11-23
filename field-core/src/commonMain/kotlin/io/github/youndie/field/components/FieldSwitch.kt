package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens

/** components.json `switch`: «дорожка 44 × 22, блок 22 × 22», radius 2. */
private const val TRACK_W = 44
private const val TRACK_H = 22
private const val KNOB = 22

/**
 * components.json `switch`: «блок едет 160 мс» (the prototype's `tw('sw' + i, …, 160)`): a selection's change,
 * `motion.select.change` since 2026-11-22 (B-97).
 */
private const val TRAVEL_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/**
 * A switch (B-39; components.json `switch`, the medium prototype's `sw`): a track of 44 × 22 — a block of the
 * surface in the line — and a block of 22 on it that travels to the right over 160 ms when [checked] (at once under
 * reduced motion), its colour turning from the line to the accent and its light rising with it: on, it is a source.
 * A press squashes the block by `field.press`; the keyboard's ring stands round the track. On a 48 dp target.
 */
@Composable
public fun FieldSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val state = rememberFieldControlState(interactionSource)
    Box(
        modifier
            .size(FieldTokens.Shape.TOUCH_MIN.dp)
            .semantics { toggleableState = ToggleableState(checked) }
            .then(
                if (onCheckedChange != null) {
                    Modifier.fieldClickable(state, { onCheckedChange(!checked) }, enabled, Role.Switch)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        SwitchTrack(checked, enabled, state, ring = true)
    }
}

/**
 * The switch's drawing, the track with its block, pressed, lit and waving from [state]: inside [FieldSwitch]'s target,
 * or inside a [FieldSwitchRow] whose row is the press target. [ring] `false` leaves the keyboard's ring to the row.
 */
@Composable
internal fun SwitchTrack(
    checked: Boolean,
    enabled: Boolean,
    state: FieldControlState,
    ring: Boolean,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val focused by state.source.collectIsFocusedAsState()
    val eased by animateFloatAsState(
        if (checked) 1f else 0f,
        tween(TRAVEL_MS, easing = SmoothstepEasing),
        label = "switch",
    )
    // Under reduced motion the engine's tween is instant (`tw` without `keep`).
    val on = if (reduced) (if (checked) 1f else 0f) else eased
    // The track keeps its size whatever the target is given: squeezed, it stands centred, overflowing the target.
    Box(
        Modifier
            .requiredSize(TRACK_W.dp, TRACK_H.dp)
            .fieldFocusRing(ring && focused && enabled && !state.byPointer, FieldTokens.Shape.RADIUS.dp, colors.focus)
            .fieldShape(
                if (enabled) FieldShapeKind.Block else FieldShapeKind.Disabled,
                radius = FieldTokens.Shape.RADIUS.dp,
            ),
    ) {
        // The block: the prototype's `add('a', tx0 + 22 · on, …, { col: mix(edge, accent, on), e: on, p: held })`.
        Box(
            Modifier
                .offset(x = ((TRACK_W - KNOB) * on).dp)
                .size(KNOB.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = FieldShapeKind.Accent,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    emission = on,
                    color =
                        if (enabled) {
                            colors.line
                                .rgb()
                                .mix(colors.accent.rgb(), on.toDouble())
                                .color()
                        } else {
                            colors.disabled
                        },
                    ring = false,
                ),
        )
    }
}
