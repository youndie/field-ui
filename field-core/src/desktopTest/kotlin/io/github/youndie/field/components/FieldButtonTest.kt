package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-15: the button in every style and drawn state against the Actions page, in both themes. */
class FieldButtonTest {
    private val styles = listOf("Filled", "Tonal", "Outlined", "Text", "Icon")
    private val states = listOf("Rest", "Focus", "Pressed", "Disabled")

    @Composable
    private fun Cell(
        style: String,
        state: String,
    ) {
        val source = remember { MutableInteractionSource() }
        val focus = remember { FocusRequester() }
        // After a frame: an interaction emitted before its collectors subscribe is lost.
        if (state == "Pressed") {
            LaunchedEffect(Unit) {
                withFrameMillis { }
                source.emit(PressInteraction.Press(Offset(10f, 10f)))
            }
        }
        if (state == "Focus") LaunchedEffect(Unit) { focus.requestFocus() }
        val enabled = state != "Disabled"
        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
            if (style == "Icon") {
                FieldIconButton(
                    FieldIcons.Add,
                    "Add",
                    {},
                    Modifier.offset(6.dp, 6.dp).focusRequester(focus),
                    enabled = enabled,
                    interactionSource = source,
                )
            } else {
                FieldButton(
                    "Кнопка",
                    {},
                    Modifier.offset(8.dp, 6.dp).width(132.dp).focusRequester(focus),
                    style = FieldButtonStyle.valueOf(style),
                    enabled = enabled,
                    interactionSource = source,
                )
            }
        }
    }

    @Test
    fun `every style and state matches the Actions page in both themes`() {
        val results =
            styles.flatMap { style ->
                states.flatMap { state ->
                    listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                        val stem = "FieldButton_$style${state}_$mode"
                        DesignParity.compare(stem) { FieldTheme(mode) { Cell(style, state) } }
                    }
                }
            }
        results.forEach { println("button $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        3
                    },
                "$r against its measured $known px",
            )
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; the icon button is 0 px in every state. Two causes:
         *
         * - the label (55–70 px): Chrome places the centred word at a fractional x, Compose's row at a whole pixel,
         *   so the anti-aliasing of a few glyphs differs; the word's extent is the same to the pixel;
         * - disabled (382–696 px): the engine's disabled block, research §1.4 X6, and the label in `color.disabled`.
         */
        val KNOWN =
            mapOf(
                "FieldButton_FilledDisabled_Dark" to 696,
                "FieldButton_FilledDisabled_Light" to 382,
                "FieldButton_FilledFocus_Dark" to 70,
                "FieldButton_FilledFocus_Light" to 60,
                "FieldButton_FilledPressed_Dark" to 68,
                "FieldButton_FilledPressed_Light" to 58,
                "FieldButton_FilledRest_Dark" to 70,
                "FieldButton_FilledRest_Light" to 60,
                "FieldButton_OutlinedDisabled_Dark" to 696,
                "FieldButton_OutlinedDisabled_Light" to 382,
                "FieldButton_OutlinedFocus_Dark" to 58,
                "FieldButton_OutlinedFocus_Light" to 68,
                "FieldButton_OutlinedPressed_Dark" to 57,
                "FieldButton_OutlinedPressed_Light" to 57,
                "FieldButton_OutlinedRest_Dark" to 58,
                "FieldButton_OutlinedRest_Light" to 68,
                "FieldButton_TextDisabled_Dark" to 31,
                "FieldButton_TextDisabled_Light" to 26,
                "FieldButton_TextFocus_Dark" to 55,
                "FieldButton_TextFocus_Light" to 68,
                "FieldButton_TextPressed_Dark" to 56,
                "FieldButton_TextPressed_Light" to 57,
                "FieldButton_TextRest_Dark" to 55,
                "FieldButton_TextRest_Light" to 68,
                "FieldButton_TonalDisabled_Dark" to 696,
                "FieldButton_TonalDisabled_Light" to 382,
                "FieldButton_TonalFocus_Dark" to 57,
                "FieldButton_TonalFocus_Light" to 68,
                "FieldButton_TonalPressed_Dark" to 56,
                "FieldButton_TonalPressed_Light" to 57,
                "FieldButton_TonalRest_Dark" to 57,
                "FieldButton_TonalRest_Light" to 68,
            )
    }
}
