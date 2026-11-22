package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-32: a header is a 24 dp heading in capitals; a divider is 1 dp. */
@OptIn(ExperimentalTestApi::class)
class FieldDividerBehaviourTest {
    @Test
    fun `sizes, capitals and the heading`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Column(Modifier.width(300.dp)) {
                        FieldSectionHeader("Network", Modifier.testTag("h"))
                        FieldDivider(Modifier.testTag("d"))
                    }
                }
            }
            onNodeWithTag("h").assertHeightIsEqualTo(24.dp)
            onNodeWithTag("d").assertHeightIsEqualTo(1.dp)
            onNodeWithText("NETWORK").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }

    /**
     * B-89 F-divider-scrollbar-01: at font scale 2 the label is 32 tall, and a rule kept at 22 ran through its words.
     * The rule's rows are read from the pixels past the words, the label's box from its text node.
     */
    @Test
    fun `the rule stands under the label at any font scale, at 22 where the label is its line of 16`() =
        runComposeUiTest {
            var scale by mutableFloatStateOf(1f)
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, scale)) {
                    FieldTheme {
                        Column(Modifier.width(420.dp)) { FieldSectionHeader("Network", Modifier.testTag("h")) }
                    }
                }
            }

            fun ruleRows(): List<Int> {
                val map = onNodeWithTag("h").captureToImage().toPixelMap()
                return (0 until map.height).filter { map[400, it].alpha > 0.5f }
            }

            fun labelBottom(): Float {
                val top = onNodeWithTag("h").getBoundsInRoot().top
                return (onNodeWithText("NETWORK", useUnmergedTree = true).getBoundsInRoot().bottom - top).value
            }
            waitForIdle()
            assertEquals(listOf(22, 23), ruleRows(), "at scale 1, 22 below the label's top")
            onNodeWithTag("h").assertHeightIsEqualTo(24.dp)
            scale = 2f
            waitForIdle()
            val rows = ruleRows()
            assertTrue(rows.isNotEmpty(), "a rule")
            assertTrue(rows.first() >= labelBottom(), "the rule at ${rows.first()} under the label's ${labelBottom()}")
            assertEquals(listOf(38, 39), rows, "6 under the label's 32")
            onNodeWithTag("h").assertHeightIsEqualTo(40.dp)
        }
}
