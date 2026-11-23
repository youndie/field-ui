package io.github.youndie.field.sample

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals

/** B-117: the sample's chat list opens a row on «Mute» and «Delete», as a messenger's does, at a phone's width. */
@OptIn(ExperimentalTestApi::class)
class SampleRevealListTest {
    /** «Anna» dragged 64 dp towards the start, 4 dp a frame, let go and settled: open on its actions. */
    private fun ComposeUiTest.openAnna() {
        val anna = onNodeWithText("Anna")
        anna.performTouchInput { down(center) }
        mainClock.advanceTimeBy(16)
        repeat(16) {
            anna.performTouchInput { moveBy(Offset(-4f, 0f)) }
            mainClock.advanceTimeBy(16)
        }
        anna.performTouchInput { up() }
        mainClock.advanceTimeBy(400)
    }

    private fun ComposeUiTest.tapAction(label: String) =
        onNode(hasContentDescription(label)).assertIsDisplayed().performTouchInput {
            down(center)
            up()
        }

    @Test
    fun `a chat swiped open is muted by its action and deleted by Delete`() =
        // Tall enough to show the group unscrolled: a scroll to it with the clock held never ends.
        runSkikoComposeUiTest(Size(412f, 2400f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(500)
            onNodeWithText("Anna").assertIsDisplayed()
            openAnna()
            tapAction("Mute")
            mainClock.advanceTimeBy(400)
            onNodeWithText("Muted").assertIsDisplayed()
            openAnna()
            // Muted, the action unmutes.
            onNode(hasContentDescription("Unmute")).assertIsDisplayed()
            tapAction("Delete")
            mainClock.advanceTimeBy(1_000)
            assertEquals(0, onAllNodesWithText("Anna").fetchSemanticsNodes().size, "the chat deleted")
            onNodeWithText("Restore chats").performTouchInput {
                down(center)
                up()
            }
            mainClock.advanceTimeBy(600)
            onNodeWithText("Anna").assertIsDisplayed()
        }

    private fun ComposeUiTest.onAllNodesWithText(text: String) =
        onAllNodes(
            androidx.compose.ui.test
                .hasText(text),
        )
}
