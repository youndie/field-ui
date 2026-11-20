package io.github.youndie.field.qa

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-53: every component of the kit under the constraints an app gives it — none, a zero box, a narrow one, a
 * horizontal scroll (an unbounded width), a vertical scroll, both — with long words and empty ones, and at font scale
 * 2. A subject passes a cell when it composes, measures and draws a few frames without throwing and without growing
 * past a bounded box; the findings are B-53's report.
 */
@OptIn(ExperimentalTestApi::class)
class KitSweepTest {
    private class Cell(
        val name: String,
        val box: @Composable (content: @Composable () -> Unit) -> Unit,
        val boundedWidth: Float? = null,
    )

    private val cells =
        listOf(
            Cell("free", { c -> Box { c() } }),
            Cell("zero", { c -> Box(Modifier.size(0.dp)) { c() } }, 0f),
            Cell("narrow 40", { c -> Box(Modifier.size(40.dp, 40.dp)) { c() } }, 40f),
            Cell("phone 320", { c -> Box(Modifier.size(320.dp, 600.dp)) { c() } }, 320f),
            Cell(
                "hscroll",
                { c -> Box(Modifier.size(400.dp, 300.dp).horizontalScroll(rememberScrollState())) { c() } },
            ),
            Cell(
                "vscroll",
                { c -> Box(Modifier.size(400.dp, 300.dp).verticalScroll(rememberScrollState())) { c() } },
                400f,
            ),
            Cell(
                "both scroll",
                { c ->
                    Box(
                        Modifier
                            .size(
                                400.dp,
                                300.dp,
                            ).verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                    ) { c() }
                },
            ),
        )

    private val words =
        listOf(
            "short" to "Save",
            "long" to
                "A label long enough to run past any width a control of the kit would be given on a phone or a window",
            "empty" to "",
        )

    private fun run(
        subject: Subject,
        cell: Cell,
        text: String,
        fontScale: Float,
    ): String? =
        try {
            var problem: String? = null
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                        FieldTheme {
                            FieldHost(Modifier.fillMaxSize()) {
                                Box(Modifier.testTag("cell")) { cell.box { subject.content(text) } }
                            }
                        }
                    }
                }
                repeat(6) { mainClock.advanceTimeBy(100) }
                val b = onNodeWithTag("cell").fetchSemanticsNode().boundsInRoot
                val limit = cell.boundedWidth
                if (limit != null && b.width > limit + 0.5f) problem = "grew to ${b.width.toInt()} in $limit"
            }
            problem
        } catch (e: Throwable) {
            "${e::class.simpleName}: ${e.message?.lineSequence()?.firstOrNull()?.take(120)}"
        }

    @Test
    fun `every component composes in every cell, with long and empty words, at font scale 1 and 2`() {
        val findings = mutableListOf<String>()
        for (subject in kitSubjects) {
            for (cell in cells) {
                for ((kind, text) in words) {
                    for (scale in listOf(1f, 2f)) {
                        // Font scale 2 once per subject and cell, with short words: the scale's own case.
                        if (scale == 2f && kind != "short") continue
                        run(subject, cell, text, scale)?.let {
                            findings +=
                                "${subject.name} | ${cell.name} | $kind | ×$scale | $it"
                        }
                    }
                }
            }
        }
        findings.forEach { println("sweep $it") }
        // Pinned until their items fix them: a finding fixed fails this test until its line goes too.
        val known =
            listOf("Chip", "SuggestionChip", "SplitButton")
                .flatMap { n ->
                    listOf("hscroll", "both scroll").map { c -> "$n | $c" }
                }.toSet() // B-59 (F01–F03): an unbounded width
        val seen = findings.map { it.split(" | ").take(2).joinToString(" | ") }.toSet()
        assertEquals(known, seen, findings.joinToString("\n"))
    }
}
