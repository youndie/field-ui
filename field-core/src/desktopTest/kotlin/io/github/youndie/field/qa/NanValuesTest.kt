package io.github.youndie.field.qa

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldCircularProgress
import io.github.youndie.field.components.FieldLinearProgress
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test

/** B-60: a NaN an app hands a progress or a slider draws as the range's start, and a reader hears 0. */
@OptIn(ExperimentalTestApi::class)
class NanValuesTest {
    @Test
    fun `NaN reads as the start of the range`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Column {
                        FieldLinearProgress(Float.NaN, Modifier.width(200.dp).testTag("linear"))
                        FieldCircularProgress(Float.NaN, Modifier.testTag("circular"))
                        FieldSlider(Float.NaN, {}, Modifier.width(200.dp).testTag("slider"))
                    }
                }
            }
            val atStart =
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(
                        0f,
                        0f..1f,
                    ),
                )
            onNodeWithTag("linear").assert(atStart)
            onNodeWithTag("circular").assert(atStart)
        }
}
