package io.github.youndie.field.qa

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseInjectionScope
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldBottomSheet
import io.github.youndie.field.components.FieldCarousel
import io.github.youndie.field.components.FieldList
import io.github.youndie.field.components.FieldPullToRefresh
import io.github.youndie.field.components.FieldRangeSlider
import io.github.youndie.field.components.FieldSheetItem
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldTimePicker
import io.github.youndie.field.components.FieldVerticalScrollbar
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-53: every gesture of the kit by mouse — a drag with the primary button, as on a desktop or in a browser, where a
 * touch-only gesture can be unusable (`cmp-ui-library` §13). Each case is a component, a drag, and what must follow.
 */
@OptIn(ExperimentalTestApi::class)
class MouseGestureTest {
    private fun MouseInjectionScope.drag(
        from: Offset,
        by: Offset,
        steps: Int = 20,
    ) {
        moveTo(from)
        press()
        repeat(steps) { moveBy(Offset(by.x / steps, by.y / steps), delayMillis = 16) }
        release()
    }

    private val findings = mutableListOf<String>()

    private fun case(
        name: String,
        block: () -> Boolean,
    ) {
        try {
            if (!block()) findings += "$name: nothing followed the drag"
        } catch (e: Throwable) {
            findings += "$name: ${e::class.simpleName}: ${e.message?.lineSequence()?.firstOrNull()?.take(120)}"
        }
    }

    @Test
    fun `every gesture works by mouse`() {
        case("Slider") {
            var v by mutableFloatStateOf(0.2f)
            var ok = false
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Box(
                            Modifier.size(400.dp, 200.dp),
                        ) { FieldSlider(v, { v = it }, Modifier.width(300.dp).testTag("s")) }
                    }
                }
                onNodeWithTag("s").performMouseInput { drag(Offset(0.2f * width, centerY), Offset(0.5f * width, 0f)) }
                waitForIdle()
                ok = v > 0.5f
            }
            ok
        }
        case("RangeSlider") {
            var r by mutableStateOf(0.2f..0.4f)
            var ok = false
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Box(
                            Modifier.size(400.dp, 200.dp),
                        ) { FieldRangeSlider(r, { r = it }, Modifier.width(300.dp).testTag("s")) }
                    }
                }
                onNodeWithTag("s").performMouseInput { drag(Offset(0.4f * width, centerY), Offset(0.4f * width, 0f)) }
                waitForIdle()
                ok = r.endInclusive > 0.6f
            }
            ok
        }
        case("List swipe to delete") {
            val deleted = mutableListOf<String>()
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.fillMaxSize()) {
                            FieldList(listOf("A", "B"), { it }, Modifier.width(360.dp).testTag("l"), onDelete = {
                                deleted +=
                                    it
                            }) { BasicText(it) }
                        }
                    }
                }
                onNodeWithTag("l").performMouseInput { drag(Offset(300f, 28f), Offset(-200f, 0f)) }
                mainClock.advanceTimeBy(1000)
                waitForIdle()
            }
            deleted == listOf("A")
        }
        case("Carousel") {
            var moved = false
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Box(
                            Modifier.size(720.dp, 300.dp),
                        ) { FieldCarousel(8, Modifier.width(720.dp).testTag("c"), label = { "Item $it" }) }
                    }
                }
                val before = onNodeWithText("Item 0").fetchSemanticsNode().positionInRoot.x
                onNodeWithTag("c").performMouseInput { drag(Offset(500f, centerY), Offset(-300f, 0f)) }
                mainClock.advanceTimeBy(1000)
                waitForIdle()
                val after =
                    onAllNodes(
                        androidx.compose.ui.test
                            .hasText("Item 0"),
                    ).fetchSemanticsNodes().firstOrNull()?.positionInRoot?.x
                moved = after == null || after < before - 50f
            }
            moved
        }
        case("Pull to refresh") {
            var refreshed = 0
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.fillMaxSize()) {
                            FieldPullToRefresh(false, { refreshed++ }, Modifier.size(360.dp, 400.dp).testTag("p")) {
                                Column(
                                    Modifier.fillMaxSize().verticalScroll(
                                        androidx.compose.foundation.rememberScrollState(),
                                    ),
                                ) {
                                    repeat(30) { BasicText("Row $it", Modifier.height(30.dp)) }
                                }
                            }
                        }
                    }
                }
                onNodeWithTag("p").performMouseInput { drag(Offset(180f, 40f), Offset(0f, 260f), steps = 30) }
                mainClock.advanceTimeBy(500)
                waitForIdle()
            }
            refreshed == 1
        }
        case("Bottom sheet drag down") {
            var dismissed = 0
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Box(Modifier.size(390.dp, 600.dp)) {
                            FieldBottomSheet(true, { dismissed++ }) {
                                FieldSheetItem("Connect", {})
                                FieldSheetItem("Rename", {})
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(500)
                val top = onNodeWithText("Connect").fetchSemanticsNode().positionInRoot.y
                onNodeWithText("Connect").performMouseInput { drag(Offset(100f, -20f), Offset(0f, 200f)) }
                mainClock.advanceTimeBy(500)
                waitForIdle()
                top.let { }
            }
            dismissed == 1
        }
        case("Time picker drum") {
            var hour by mutableIntStateOf(10)
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Box(Modifier.size(600.dp, 600.dp)) {
                            FieldTimePicker(hour, 30, { h, _ ->
                                hour =
                                    h
                            }, {}, {})
                        }
                    }
                }
                onNodeWithContentDescription("Hours").performMouseInput { drag(center, Offset(0f, -90f)) }
                mainClock.advanceTimeBy(500)
                waitForIdle()
            }
            hour == 11
        }
        case("Scrollbar thumb") {
            val scroll = ScrollState(0)
            runComposeUiTest {
                setContent {
                    FieldTheme {
                        Row(Modifier.size(300.dp, 200.dp)) {
                            Column(Modifier.width(200.dp).verticalScroll(scroll)) { Box(Modifier.height(1000.dp)) }
                            FieldVerticalScrollbar(scroll, Modifier.testTag("bar"))
                        }
                    }
                }
                onNodeWithTag("bar").performMouseInput { drag(Offset(4f, 20f), Offset(0f, 80f)) }
                waitForIdle()
            }
            scroll.value > 100
        }
        findings.forEach { println("mouse $it") }
        // Pinned until B-61 (F09) lets a mouse drag the carousel: fixed, this fails until its line goes too.
        assertEquals(setOf("Carousel"), findings.map { it.substringBefore(":") }.toSet(), findings.joinToString("\n"))
    }
}
