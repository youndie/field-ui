package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-89: text that does not fit — a body taller than the screen scrolls; B-99, the designer's 8 and 41: a title takes up
 * to two lines and then an ellipsis, and a dialog without text has no empty band.
 */
@OptIn(ExperimentalTestApi::class)
class FieldDialogLongTextTest {
    private val body =
        (1..14).joinToString(" ") {
            "Line $it: the keyboard will stop connecting by itself, and its settings go."
        }

    @Test
    fun `a long body scrolls between the title and the buttons, which stay on the screen`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var confirmed = 0
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(390.dp, 400.dp).testTag("host")) {
                        Box {
                            FieldDialog(
                                true,
                                "Forget?",
                                "Forget",
                                { confirmed++ },
                                {},
                                text = body,
                                dismissLabel = "Cancel",
                            )
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            val pane =
                onNode(
                    SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Forget?"),
                ).fetchSemanticsNode().boundsInRoot
            // 16 from the screen's top and bottom, as from its sides.
            assertEquals(16f, pane.top, 0.5f, "the dialog's top in $pane")
            assertEquals(384f, pane.bottom, 0.5f, "the dialog's bottom in $pane")
            for (word in listOf("Forget?", "Cancel", "Forget")) {
                val b = onNodeWithText(word).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                assertTrue(b.top >= pane.top && b.bottom <= pane.bottom, "$word at $b in $pane")
            }
            // A finger on the body scrolls it; the title and the buttons stay where they were. The text's place, not its
            // bounds, which the scroll clips.
            val text = onNodeWithText(body)
            val before = text.fetchSemanticsNode().positionInRoot.y
            val forget = onNodeWithText("Forget").fetchSemanticsNode().boundsInRoot
            onNodeWithTag("host").performTouchInput {
                swipeUp(startY = pane.center.y + 60f, endY = pane.center.y - 60f, durationMillis = 300)
            }
            mainClock.advanceTimeBy(1_000)
            val after = text.fetchSemanticsNode().positionInRoot.y
            assertTrue(after < before - 50f, "the body scrolled: $before → $after")
            assertEquals(forget, onNodeWithText("Forget").fetchSemanticsNode().boundsInRoot)
            onNodeWithText("Forget").performTouchInput { click() }
            assertEquals(1, confirmed)
        }

    private fun ComposeUiTest.pane(title: String) =
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)).fetchSemanticsNode().boundsInRoot

    @Test
    fun `a title takes up to two lines, the header growing by the second, and ends in an ellipsis after it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val long =
                "Forget the keyboard Keychron K3 Pro and every device that was ever paired with it, here and elsewhere?"
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        Box { FieldDialog(true, long, "Forget", {}, {}, text = "Gone.") }
                        Box { FieldDialog(true, "Forget?", "Forget", {}, {}, text = "Gone.") }
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            val layouts = mutableListOf<TextLayoutResult>()
            onNodeWithText(long).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { val _ = it(layouts) }
            val layout = layouts.single()
            // The designer's 8: two lines, then an ellipsis; cut at a space, a question looks finished (cmp-ui-component §9).
            assertEquals(TextOverflow.Ellipsis, layout.layoutInput.overflow)
            assertEquals(2, layout.lineCount)
            assertTrue(layout.hasVisualOverflow, "the title is longer than two lines")
            // The header grows by the second line, the first standing where a one-line title stands.
            assertEquals(
                pane("Forget?").height + 24f,
                pane(long).height,
                0.5f,
                "${pane(long)} against ${pane("Forget?")}",
            )
            val first = onNodeWithText(long).fetchSemanticsNode().boundsInRoot.top - pane(long).top
            val one = onNodeWithText("Forget?").fetchSemanticsNode().boundsInRoot.top - pane("Forget?").top
            assertEquals(one, first, 0.5f)
        }

    @Test
    fun `without text the buttons stand under the accent line, with no empty band`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        Box { FieldDialog(true, "Saved", "OK", {}, {}, dismissLabel = "Undo") }
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            val pane = pane("Saved")
            // The designer's 41: the header of 48, the accent line of 2 and the bar of 48, nothing between.
            assertEquals(48f + 2f + 48f, pane.height, 0.5f, "$pane")
            val ok = onNodeWithText("OK").fetchSemanticsNode().boundsInRoot
            assertTrue(ok.top >= pane.top + 50f - 0.5f && ok.bottom <= pane.bottom + 0.5f, "OK at $ok in $pane")
        }
}
