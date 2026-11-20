package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-30: the dialog acts, is let go by Escape and the scrim, keeps the focus inside, and gives it back to its opener. */
@OptIn(ExperimentalTestApi::class)
class FieldDialogBehaviourTest {
    @Test
    fun `its buttons act, the scrim and Escape dismiss, a tap on the dialog does not`() =
        runComposeUiTest {
            var confirmed = 0
            var dismissed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(390.dp, 400.dp)) {
                        FieldDialog("Forget?", "Forget", {
                            confirmed++
                        }, { dismissed++ }, Modifier.testTag("d"), text = "Gone.", dismissLabel = "Cancel")
                    }
                }
            }
            onNodeWithText("Forget").performClick()
            assertEquals(1, confirmed)
            onNodeWithText("Cancel").performClick()
            assertEquals(1, dismissed)
            onNodeWithText("Gone.").performClick()
            assertEquals(1, dismissed, "a tap on the dialog is the dialog's")
            onNodeWithTag("d").performTouchInput { click(Offset(10f, 10f)) }
            assertEquals(2, dismissed)
            onRoot().performKeyInput { pressKey(Key.Escape) }
            assertEquals(3, dismissed)
            assertEquals(
                1,
                onAllNodes(
                    SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Forget?"),
                ).fetchSemanticsNodes().size,
            )
        }

    @Test
    fun `the focus stays inside and goes back to the opener`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    val opener = remember { FocusRequester() }
                    Box(Modifier.size(390.dp, 400.dp)) {
                        FieldButton("Open", { open = true }, Modifier.focusRequester(opener).testTag("opener"))
                        if (open) {
                            FieldDialog(
                                "Forget?",
                                "Forget",
                                { open = false },
                                { open = false },
                                dismissLabel = "Cancel",
                                returnFocus = opener,
                            )
                        }
                    }
                }
            }
            onNodeWithTag("opener").performClick()
            waitForIdle()
            repeat(7) {
                onRoot().performKeyInput { pressKey(Key.Tab) }
                waitForIdle()
                onNodeWithTag("opener").assertIsNotFocused()
            }
            onRoot().performKeyInput { pressKey(Key.Escape) }
            waitForIdle()
            onNodeWithTag("opener").assertIsFocused()
        }

    @Test
    fun `it is 320 wide, the screen less 32 where narrower, never under 280`() =
        runComposeUiTest {
            var w by mutableStateOf(390)
            setContent {
                FieldTheme {
                    Box(Modifier.size(w.dp, 400.dp)) {
                        FieldDialog("Forget?", "Forget", {}, {})
                    }
                }
            }
            val dialog = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle))[0]
            dialog.assertWidthIsEqualTo(320.dp)
            w = 330
            dialog.assertWidthIsEqualTo(298.dp)
            w = 300
            dialog.assertWidthIsEqualTo(280.dp)
        }
}
