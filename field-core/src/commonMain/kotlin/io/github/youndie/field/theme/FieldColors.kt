package io.github.youndie.field.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.youndie.field.tokens.FieldTokens

/** The two themes of the design (tokens.json `color.themes`). */
public enum class FieldMode {
    Dark,
    Light,
}

/** The three accents of the design (tokens.json `color.accents`); each has a value for either theme. */
public enum class FieldAccent {
    Cyan,
    Amber,
    Violet,
}

/**
 * The colours of one theme and accent, from the generated tokens.
 *
 * @property ground the field itself, under everything
 * @property surface a block's fill
 * @property line a block's edge, lines and tracks
 * @property text body text and icons
 * @property muted secondary text
 * @property disabled text and shapes of a disabled control
 * @property divider dividers between rows
 * @property accent the accent: selection, the light, a control that is on
 * @property accentFill a selected block's fill, the accent at `accent.fill` over the ground
 * @property focus the focus ring: the text colour in the dark theme, the accent in the light one (the pages' `--focus`)
 * @property error the error colour
 * @property success the success colour
 * @property warning the warning colour
 */
@Immutable
public class FieldColors internal constructor(
    public val ground: Color,
    public val surface: Color,
    public val line: Color,
    public val text: Color,
    public val muted: Color,
    public val disabled: Color,
    public val divider: Color,
    public val accent: Color,
    public val accentFill: Color,
    public val focus: Color,
    public val error: Color,
    public val success: Color,
    public val warning: Color,
) {
    internal companion object {
        fun of(
            mode: FieldMode,
            accent: FieldAccent,
        ): FieldColors {
            val t = if (mode == FieldMode.Dark) FieldTokens.Dark else FieldTokens.Light
            val a =
                when (accent) {
                    FieldAccent.Cyan -> {
                        if (mode == FieldMode.Dark) FieldTokens.CyanDark else FieldTokens.CyanLight
                    }

                    FieldAccent.Amber -> {
                        if (mode == FieldMode.Dark) FieldTokens.AmberDark else FieldTokens.AmberLight
                    }

                    FieldAccent.Violet -> {
                        if (mode ==
                            FieldMode.Dark
                        ) {
                            FieldTokens.VioletDark
                        } else {
                            FieldTokens.VioletLight
                        }
                    }
                }
            return FieldColors(
                ground = t.ground,
                surface = t.surface,
                line = t.line,
                text = t.text,
                muted = t.muted,
                disabled = t.disabled,
                divider = t.divider,
                accent = a.accent,
                accentFill = a.accentFill,
                focus = if (mode == FieldMode.Dark) t.text else a.accent,
                error = t.error,
                success = t.success,
                warning = t.warning,
            )
        }
    }
}

/**
 * A row hovered by a mouse in a panel: the pages' `--press` (white in the dark theme, black in the light one) at
 * `fill-opacity: 0.06` over the row (R4-Containment, «Наведение, desktop»). Not a token.
 */
internal fun hoverOverlay(mode: FieldMode): Color =
    (
        if (mode ==
            FieldMode.Dark
        ) {
            Color.White
        } else {
            Color.Black
        }
    ).copy(alpha = 0.06f)
