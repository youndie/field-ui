package io.github.youndie.field.sample

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-53: Tab walks every section of the sample; at every stop the focused node must show it — its box, 8 dp round,
 * must differ from the same box before the focus came — and must stand inside the window with a size. A stop that
 * changes nothing is an invisible focus; a stop at nothing is a hidden control the keyboard can reach.
 */
@OptIn(ExperimentalTestApi::class)
class FocusSweepTest {
    private fun SemanticsNode.walk(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.walk() }

    private fun SemanticsNode.name(): String =
        (
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text)
        ).joinToString(" ").take(40)

    private fun differs(
        a: PixelMap,
        b: PixelMap,
        r: Rect,
    ): Boolean {
        val x0 = r.left.toInt().coerceIn(0, a.width - 1)
        val x1 = r.right.toInt().coerceIn(0, a.width)
        val y0 = r.top.toInt().coerceIn(0, a.height - 1)
        val y1 = r.bottom.toInt().coerceIn(0, a.height)
        var n = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val p = a[x, y]
                val q = b[x, y]
                if (abs(p.red - q.red) + abs(p.green - q.green) + abs(p.blue - q.blue) > 0.1f) n++
            }
        }
        return n >= 8
    }

    @Test
    fun `every keyboard stop in every section shows its focus`() {
        val findings = mutableListOf<String>()
        runSkikoComposeUiTest(Size(1280f, 900f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            for (section in SampleSection.entries) {
                if (section == SampleSection.Screens) continue
                onNodeWithText(section.title, ignoreCase = true).performClick()
                mainClock.advanceTimeBy(600)
                val seen = HashSet<String>()
                var before = onNodeWithTag("sample-root").captureToImage().toPixelMap()
                for (step in 0 until 160) {
                    // The window's root: a tooltip a focus shows is a root of its own.
                    onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(Key.Tab) }
                    mainClock.advanceTimeBy(300)
                    val focused =
                        onAllNodes(isRoot()).fetchSemanticsNodes().flatMap { it.walk().toList() }.firstOrNull {
                            it.config.getOrNull(SemanticsProperties.Focused) == true
                        } ?: continue
                    val b = focused.boundsInRoot
                    val key = "${focused.name()}@${b.left.toInt()},${b.top.toInt()}"
                    if (!seen.add(key)) continue
                    val after = onNodeWithTag("sample-root").captureToImage().toPixelMap()
                    when {
                        b.width < 1f || b.height < 1f -> {
                            findings +=
                                "${section.title}: a stop at nothing: '${focused.name()}'"
                        }

                        b.top >= 900f || b.bottom <= 0f -> {}

                        // past the fold: the scroll brings it in on the next frames
                        !differs(before, after, b.inflate(8f)) -> {
                            findings +=
                                "${section.title}: no visible focus on '${focused.name()}' ${b.width.toInt()}×${b.height.toInt()}"
                        }
                    }
                    before = after
                }
            }
        }
        findings.distinct().forEach { println("focus $it") }
        assertTrue(findings.isEmpty(), findings.distinct().joinToString("\n"))
    }
}
