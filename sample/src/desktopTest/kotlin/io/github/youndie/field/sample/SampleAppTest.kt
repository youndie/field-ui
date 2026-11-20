package io.github.youndie.field.sample

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.youndie.field.theme.FieldMode
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-47: the sample walks every section in both themes with the clock held, and shows no Cyrillic (research D13). */
@OptIn(ExperimentalTestApi::class)
class SampleAppTest {
    private val window = Size(1280f, 900f)

    @Test
    fun `every section composes in both themes with the clock held`() {
        for (mode in FieldMode.entries) {
            runSkikoComposeUiTest(window, Density(1f)) {
                mainClock.autoAdvance = false
                setContent { FieldUiSample(initialMode = mode) }
                mainClock.advanceTimeBy(100)
                onNodeWithTag("sample-root").assertIsDisplayed()
                for (section in SampleSection.entries) {
                    onNodeWithText(section.title, ignoreCase = true).performClick()
                    // Motion runs on the held clock: a few frames, as a viewer would see them.
                    repeat(4) { mainClock.advanceTimeBy(250) }
                    onNodeWithTag("section-${section.name}").assertIsDisplayed()
                }
            }
        }
    }

    @Test
    fun `the header switches the theme`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            // The kit's motion never rests: the clock is held, or waiting for idle never ends.
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            onNodeWithText("Light", ignoreCase = true).performClick()
            mainClock.advanceTimeBy(300)
            onNodeWithText("Violet", ignoreCase = true).performClick()
            mainClock.advanceTimeBy(300)
            onNodeWithText("Breathing").assertIsDisplayed()
            onNodeWithTag("sample-root").assertIsDisplayed()
        }

    @Test
    fun `no section shows Cyrillic`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            val cyrillic = Regex("[\\u0400-\\u04FF]")
            for (section in SampleSection.entries) {
                onNodeWithText(section.title, ignoreCase = true).performClick()
                mainClock.advanceTimeBy(500)
                val words =
                    onAllNodes(
                        androidx.compose.ui.test
                            .isRoot(),
                    ).fetchSemanticsNodes()
                        .flatMap { root ->
                            generateSequence(
                                listOf(root),
                            ) { level -> level.flatMap { it.children }.ifEmpty { null } }.flatten()
                        }.flatMap { n ->
                            n.config
                                .getOrNull(SemanticsProperties.Text)
                                .orEmpty()
                                .map { it.text } +
                                n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                                listOfNotNull(n.config.getOrNull(SemanticsProperties.EditableText)?.text)
                        }
                assertTrue(words.isNotEmpty(), "${section.title} shows words")
                val russian = words.filter { cyrillic.containsMatchIn(it) }
                assertTrue(russian.isEmpty(), "${section.title} shows $russian")
            }
        }
}
