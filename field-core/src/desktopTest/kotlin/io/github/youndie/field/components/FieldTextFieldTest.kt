package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-44: the text field in every state the Text inputs page draws, reached for real, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldTextFieldTest {
    @Test
    fun `every state matches the Text inputs page in both themes`() {
        val results =
            listOf("Empty", "Focus", "Filled", "Error", "Success", "Disabled", "Hover").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldTextField_${state}_$mode", {
                        if (state == "Focus") {
                            onRoot().performKeyInput { pressKey(Key.Tab) }
                            onNodeWithTag("field").performTextInput("До")
                        }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                var v by remember {
                                    mutableStateOf(
                                        when (state) {
                                            "Empty", "Focus" -> ""
                                            "Error" -> "Д"
                                            else -> "Дом"
                                        },
                                    )
                                }
                                FieldTextField(
                                    v,
                                    { v = it },
                                    Modifier.offset(8.dp, 8.dp).width(300.dp).testTag("field"),
                                    label = "Имя сети",
                                    placeholder = "Например, «Дом»",
                                    helper =
                                        when (state) {
                                            "Error" -> "Не короче 2 символов"
                                            "Success" -> "Имя свободно"
                                            else -> null
                                        },
                                    status =
                                        when (state) {
                                            "Error" -> FieldTextFieldStatus.Error
                                            "Success" -> FieldTextFieldStatus.Success
                                            else -> FieldTextFieldStatus.Neutral
                                        },
                                    enabled = state != "Disabled",
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("field $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20; empty, filled, success and disabled are 0 px (the ticks drawn at their
         * 1.5 dp, `fieldShape`'s exact size):
         *
         * - the error (2 px): the alert icon's anti-aliasing;
         * - focused (68 px): the caret — Compose's is the line's 24 dp tall at the glyph's end, the page's 22 dp, 2 dp
         *   past it, with round ends;
         * - hovered (81 px): the page's mouse cursor.
         */
        val KNOWN =
            mapOf(
                "FieldTextField_Focus_Dark" to 68,
                "FieldTextField_Focus_Light" to 68,
                "FieldTextField_Error_Dark" to 2,
                "FieldTextField_Error_Light" to 2,
                "FieldTextField_Hover_Dark" to 81,
                "FieldTextField_Hover_Light" to 81,
            )
    }
}
