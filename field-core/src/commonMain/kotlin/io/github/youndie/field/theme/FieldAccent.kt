package io.github.youndie.field.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.youndie.field.tokens.FieldAccentTokens
import io.github.youndie.field.tokens.FieldTokens

/**
 * An accent: the colour of selection, the light, a control that is on, and the focus ring in the light theme, with a
 * value for either theme. The design ships three ([Cyan], [Amber], [Violet]); [of] makes another by the design's own
 * rule (R2-Colors: «the accent is set by hue and chroma, its lightness follows the ground»).
 */
@Immutable
public class FieldAccent private constructor(
    private val name: String,
    internal val dark: FieldAccentTokens,
    internal val light: FieldAccentTokens,
) {
    internal fun tokens(mode: FieldMode): FieldAccentTokens = if (mode == FieldMode.Dark) dark else light

    override fun equals(other: Any?): Boolean =
        other is FieldAccent &&
            dark.accent == other.dark.accent &&
            light.accent == other.light.accent &&
            dark.accentFill == other.dark.accentFill &&
            light.accentFill == other.light.accentFill

    override fun hashCode(): Int = 31 * dark.accent.hashCode() + light.accent.hashCode()

    override fun toString(): String = name

    public companion object {
        /** Cyan, the design's default: oklch(0.76 0.125 225) in the dark theme, oklch(0.52 0.13 238) in the light. */
        public val Cyan: FieldAccent = FieldAccent("Cyan", FieldTokens.CyanDark, FieldTokens.CyanLight)

        /** Amber: oklch(0.8 0.15 78) in the dark theme, oklch(0.54 0.12 68) in the light. */
        public val Amber: FieldAccent = FieldAccent("Amber", FieldTokens.AmberDark, FieldTokens.AmberLight)

        /** Violet: oklch(0.72 0.14 305) in the dark theme, oklch(0.52 0.17 300) in the light. */
        public val Violet: FieldAccent = FieldAccent("Violet", FieldTokens.VioletDark, FieldTokens.VioletLight)

        /** The design's three accents, in the order its pages list them. */
        public val entries: List<FieldAccent> = listOf(Cyan, Amber, Violet)

        /**
         * An accent of [hue] (degrees) and [chroma] (OKLCH, the shipped accents use 0.12–0.17), its lightness fitted to
         * either theme's ground by the design's rule (B-56): 0.76 in the dark theme, 0.53 in the light, and in the
         * light theme lowered until the accent stands 4.5:1 against the ground, as each shipped one does, since text
         * is set in it there. A colour outside sRGB is clipped per channel, as the design's own light cyan is. The fill of a
         * selected block is the accent at 26 % over the ground, as the design's.
         */
        public fun of(
            hue: Double,
            chroma: Double,
        ): FieldAccent {
            require(hue.isFinite() && chroma.isFinite() && chroma >= 0.0) { "hue $hue, chroma $chroma" }
            val dark = fitted(DARK_LIGHTNESS, chroma, hue, FieldTokens.Dark.ground, floor = null)
            val light = fitted(LIGHT_LIGHTNESS, chroma, hue, FieldTokens.Light.ground, floor = LIGHT_CONTRAST)
            return FieldAccent("FieldAccent.of($hue, $chroma)", dark, light)
        }

        private fun fitted(
            lightness: Double,
            chroma: Double,
            hue: Double,
            ground: Color,
            floor: Double?,
        ): FieldAccentTokens {
            var l = lightness
            var accent = oklchToSrgb(l, chroma, hue)
            if (floor != null) {
                while (contrast(accent, ground) < floor && l > LIGHTNESS_STEP) {
                    l -= LIGHTNESS_STEP
                    accent = oklchToSrgb(l, chroma, hue)
                }
            }
            return FieldAccentTokens(accent = accent, accentFill = over(accent, ground, FieldTokens.ACCENT_FILL))
        }

        /** R2-Colors: «in the dark theme about 0.76». */
        private const val DARK_LIGHTNESS = 0.76

        /** R2-Colors: «in the light theme about 0.53». */
        private const val LIGHT_LIGHTNESS = 0.53

        /** The least contrast of a light-theme accent to its ground: the shipped ones stand 4.6–5.2 (R2-Colors). */
        private const val LIGHT_CONTRAST = 4.5

        /** The step the light theme's lightness is lowered by until the accent meets [LIGHT_CONTRAST]. */
        private const val LIGHTNESS_STEP = 0.005
    }
}
