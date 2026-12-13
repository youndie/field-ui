package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-68: every button's label is `type.label` at 500 — the split button's action, and the toggle button off and on
 * (components.json `split-button`, `toggle-button` since 2026-11-21; the sheets' 400 was their mistake, B-58 #19).
 */
@OptIn(ExperimentalTestApi::class)
class ButtonLabelWeightTest {
    @Test
    fun `the split button's action and the toggle button in both states are at 500`() {
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Column(Modifier.size(400.dp, 300.dp)) {
                        FieldSplitButton("Save", {}, listOf("Save as"), {})
                        FieldToggleButton(false, {}, "Sound")
                        FieldToggleButton(true, {}, "Vibration")
                    }
                }
            }
            for (label in listOf("Save", "Sound", "Vibration")) {
                val out = mutableListOf<TextLayoutResult>()
                val _ =
                    onNodeWithText(label, useUnmergedTree = true)
                        .fetchSemanticsNode()
                        .config[SemanticsActions.GetTextLayoutResult]
                        .action!!(out)
                assertEquals(
                    FontWeight.Medium,
                    out
                        .single()
                        .layoutInput.style.fontWeight,
                    label,
                )
            }
        }
    }
}
