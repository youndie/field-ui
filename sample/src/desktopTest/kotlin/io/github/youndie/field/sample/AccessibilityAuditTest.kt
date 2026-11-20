package io.github.youndie.field.sample

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-48: every interactive node of the kit, walked through every section of the sample, has a role or is a text
 * field, a name a screen reader can say, and a touch target of at least 48 dp — but the date picker's day cell, 42 × 38
 * (research D15).
 */
@OptIn(ExperimentalTestApi::class)
class AccessibilityAuditTest {
    private class Finding(
        val section: String,
        val what: String,
    ) {
        override fun toString(): String = "$section: $what"
    }

    private fun SemanticsNode.walk(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.walk() }

    private fun SemanticsNode.name(): String =
        (
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text) +
                listOfNotNull(config.getOrNull(SemanticsProperties.StateDescription))
        ).joinToString(" ").trim()

    @Test
    fun `every interactive node has a role, a name and a target of 48`() {
        val findings = mutableListOf<Finding>()
        runSkikoComposeUiTest(Size(1280f, 900f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            for (section in SampleSection.entries) {
                onNodeWithText(section.title, ignoreCase = true).performClick()
                mainClock.advanceTimeBy(500)
                val nodes =
                    onAllNodes(isRoot())
                        .fetchSemanticsNodes(atLeastOneRootRequired = true)
                        .flatMap { it.walk().toList() }
                for (n in nodes) {
                    val clickable = SemanticsActions.OnClick in n.config
                    val editable = SemanticsProperties.EditableText in n.config
                    if (!clickable && !editable) continue
                    val name = n.name()
                    val role = n.config.getOrNull(SemanticsProperties.Role)
                    // The node's own size: bounds in the root are clipped for a node scrolled out of the window.
                    val w = n.size.width
                    val h = n.size.height
                    val label = "'${name.take(40)}' $w×$h"
                    if (name.isEmpty()) findings += Finding(section.title, "no name: $label role=$role")
                    if (clickable && !editable && role == null) findings += Finding(section.title, "no role: $label")
                    val dayCell = name.toIntOrNull() != null && w == 42 && h == 38
                    if (!dayCell && (w < 48 || h < 48)) findings += Finding(section.title, "target under 48: $label")
                }
            }
        }
        val distinct = findings.map { it.toString() }.distinct()
        distinct.forEach { println("a11y $it") }
        assertTrue(distinct.isEmpty(), "${distinct.size} findings:\n${distinct.joinToString("\n")}")
    }
}
