package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test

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
}
