package io.github.youndie.field.qa

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldSplitButton
import io.github.youndie.field.components.FieldSuggestionChip
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-59: in a horizontal scroll, an unbounded width, the chips and the split button are as wide as their content. */
@OptIn(ExperimentalTestApi::class)
class UnboundedWidthTest {
    @Test
    fun `the chips and the split button compose in a horizontal scroll, as wide as their content`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Row(Modifier.size(400.dp, 200.dp).horizontalScroll(rememberScrollState())) {
                        FieldChip(true, {}, "Vibration", Modifier.testTag("chip"))
                        FieldSuggestionChip("Speaker", {}, Modifier.testTag("suggestion"))
                        FieldSplitButton("Save", {}, listOf("Save as…"), {}, Modifier.testTag("split"))
                    }
                }
            }
            val d = density.density
            for (tag in listOf("chip", "suggestion", "split")) {
                val w = onNodeWithTag(tag).fetchSemanticsNode().size.width / d
                assertTrue(w in 48f..400f, "$tag $w dp")
            }
            // The split button: an action of at least 116, the gap of 4, the arrow of 44.
            assertTrue(onNodeWithTag("split").fetchSemanticsNode().size.width / d >= 164f - 0.5f)
        }
}
