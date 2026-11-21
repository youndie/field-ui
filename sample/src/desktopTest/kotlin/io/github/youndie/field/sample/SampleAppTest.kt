package io.github.youndie.field.sample

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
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
    fun `at a phone's width the header fits and every section is reached (B-62)`() =
        runSkikoComposeUiTest(Size(390f, 844f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            // Every control of the header stands inside the window, the switches at their 44.
            for (name in listOf("Reduced motion", "Breathing")) {
                val b = onNode(hasContentDescription(name)).fetchSemanticsNode().boundsInRoot
                assertTrue(b.left >= 0f && b.right <= 390f && b.width >= 40f, "$name at $b")
            }
            for (word in listOf("Dark", "Light", "Cyan", "Amber", "Violet")) {
                val b = onNodeWithText(word, ignoreCase = true).fetchSemanticsNode().boundsInRoot
                assertTrue(b.left >= 0f && b.right <= 390f && b.width > 20f, "$word at $b")
            }
            for (section in SampleSection.entries) {
                // Past the window's edge the row is swiped by finger, as on a phone, until the tab is whole.
                // Its place, not `boundsInRoot`, which clips a tab past the edge to nothing.
                fun tabSpan(): ClosedFloatingPointRange<Float> {
                    val n = onNodeWithText(section.title, ignoreCase = true).fetchSemanticsNode()
                    return n.positionInRoot.x..(n.positionInRoot.x + n.size.width)
                }
                repeat(6) {
                    val over = tabSpan().endInclusive - 390f
                    if (over > 0f) {
                        // Dragged by what lies past the edge and held before lifting, so the row does not fling on.
                        val by = minOf(over + 16f, 300f)
                        onNodeWithTag("section-tabs").performTouchInput {
                            down(Offset(right - 20f, centerY))
                            repeat(10) { moveBy(Offset(-by / 10f, 0f)) }
                            advanceEventTime(300)
                            up()
                        }
                        // Past the fling: a tap on a moving row stops it instead of choosing.
                        repeat(24) { mainClock.advanceTimeBy(125) }
                    }
                }
                val span = tabSpan()
                assertTrue(span.start >= 0f && span.endInclusive <= 390f, "${section.title} reached at $span")
                onNodeWithText(section.title, ignoreCase = true).performClick()
                repeat(4) { mainClock.advanceTimeBy(250) }
                onNodeWithTag("section-${section.name}").assertIsDisplayed()
                // A section's title is shown whole, not cut to an ellipsis.
                val layouts = mutableListOf<TextLayoutResult>()
                onNodeWithText(section.title, ignoreCase = true, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .config
                    .getOrNull(SemanticsActions.GetTextLayoutResult)
                    ?.action
                    ?.invoke(layouts)
                assertTrue(layouts.isNotEmpty() && layouts.none { it.hasVisualOverflow }, "${section.title} cut")
            }
        }

    @Test
    fun `the pull to refresh demo ends its refresh by itself (B-78)`() =
        runSkikoComposeUiTest(Size(1280f, 3000f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Communication) }
            mainClock.advanceTimeBy(600)
            onNodeWithText("Pull down to refresh").performTouchInput {
                down(center)
                repeat(40) {
                    moveBy(Offset(0f, 8f))
                    advanceEventTime(16)
                }
                up()
            }
            repeat(5) { mainClock.advanceTimeBy(100) }
            onNodeWithText("Refreshing… done in 2 s").assertIsDisplayed()
            repeat(25) { mainClock.advanceTimeBy(100) }
            onNodeWithText("Pull down to refresh").assertIsDisplayed()
        }

    @Test
    fun `a bottom sheet's scrim covers the header too (B-62 F04)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(600)

            fun headerLuma(): Double {
                val px = onNodeWithTag("sample-root").captureToImage().toPixelMap()
                var sum = 0.0
                // The header's band, left of the switches: the name and the ground around it.
                for (y in 4 until 60) for (x in 4 until 380) px[x, y].let { sum += it.red + it.green + it.blue }
                return sum / (56 * 376)
            }
            val before = headerLuma()
            onNodeWithText("Bottom sheet").performSemanticsAction(SemanticsActions.OnClick)
            repeat(8) { mainClock.advanceTimeBy(100) }
            val after = headerLuma()
            assertTrue(after < before * 0.8, "header luma $before → $after")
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
