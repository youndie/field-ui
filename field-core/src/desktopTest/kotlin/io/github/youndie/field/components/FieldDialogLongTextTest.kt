package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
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

/** B-89: text that does not fit — a body taller than the screen scrolls, a title longer than its line ends in an ellipsis. */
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

    @Test
    fun `a title longer than its line ends in an ellipsis`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val title = "Forget the keyboard Keychron K3 Pro and every device paired with it?"
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        Box { FieldDialog(true, title, "Forget", {}, {}, text = "Gone.") }
                    }
                }
            }
            mainClock.advanceTimeBy(400)
            val layouts = mutableListOf<TextLayoutResult>()
            onNodeWithText(title).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            // Cut at a space, a question looks finished; an ellipsis says there is more (cmp-ui-component §9).
            assertEquals(TextOverflow.Ellipsis, layout.layoutInput.overflow)
            assertEquals(1, layout.lineCount)
            assertTrue(layout.hasVisualOverflow, "the title is longer than its line")
        }
}
