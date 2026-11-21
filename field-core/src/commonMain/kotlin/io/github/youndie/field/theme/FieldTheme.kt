package io.github.youndie.field.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import io.github.youndie.field.type.fieldFontFamily

private class FieldThemeValues(
    val mode: FieldMode,
    val accent: FieldAccent,
    val colors: FieldColors,
    val typography: FieldTypography,
    val reducedMotion: Boolean,
    val breathe: Boolean,
    val strings: FieldStrings,
)

private val LocalFieldTheme = staticCompositionLocalOf<FieldThemeValues?> { null }

/**
 * The field-ui theme: one of two [mode]s and three [accent]s, the type roles in the bundled Roboto, and the
 * switches every component reads instead of the platform (research D6).
 *
 * @param reducedMotion the platform's setting by default (`false` on the desktop JVM); under it the medium sends
 * no waves, the light's mask stands still, a morph is a short cross-fade and containers part without a neck
 * (tokens.json `reducedMotion`)
 * @param breathe whether the light's cloud mask breathes while a source is on screen, the prototypes' own switch;
 * ignored under [reducedMotion]
 * @param strings the accessible names of the kit's own controls
 */
@Composable
public fun FieldTheme(
    mode: FieldMode = FieldMode.Dark,
    accent: FieldAccent = FieldAccent.Cyan,
    reducedMotion: Boolean = platformReducedMotion(),
    breathe: Boolean = true,
    strings: FieldStrings = FieldStrings(),
    content: @Composable () -> Unit,
) {
    val family = fieldFontFamily()
    val density = LocalDensity.current
    val typography = remember(family, density) { FieldTypography.of(family, density) }
    val colors = remember(mode, accent) { FieldColors.of(mode, accent) }
    val values = FieldThemeValues(mode, accent, colors, typography, reducedMotion, breathe, strings)
    CompositionLocalProvider(LocalFieldTheme provides values, content = content)
}

/** The current [FieldTheme]'s values; read inside a [FieldTheme], or it fails naming where. */
public object FieldTheme {
    private val values: FieldThemeValues
        @Composable @ReadOnlyComposable
        get() = LocalFieldTheme.current ?: error("FieldTheme values read outside FieldTheme { }")

    public val mode: FieldMode
        @Composable @ReadOnlyComposable
        get() = values.mode

    public val accent: FieldAccent
        @Composable @ReadOnlyComposable
        get() = values.accent

    public val colors: FieldColors
        @Composable @ReadOnlyComposable
        get() = values.colors

    public val typography: FieldTypography
        @Composable @ReadOnlyComposable
        get() = values.typography

    public val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = values.reducedMotion

    public val breathe: Boolean
        @Composable @ReadOnlyComposable
        get() = values.breathe && !values.reducedMotion

    public val strings: FieldStrings
        @Composable @ReadOnlyComposable
        get() = values.strings

    /**
     * True inside content the kit lays on the accent fill: a selected or pressed card, a card panel's row that is
     * selected, pressed or lit by its drag. There every word is `colors.text` and none `colors.muted`, which is under
     * 4.5:1 on the fill (tokens.json `color.rules.onAccentFill`, B-64).
     */
    public val onAccentFill: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalFieldOnAccentFill.current
}

/** Provided by the kit around content it lays on the accent fill ([FieldTheme.onAccentFill]). */
internal val LocalFieldOnAccentFill = compositionLocalOf { false }
