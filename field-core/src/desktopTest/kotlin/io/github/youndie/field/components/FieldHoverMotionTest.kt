package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-107, the designer's 27: hover on a control with no shape at rest comes and goes over `press.fade` (70 ms), as its
 * press block does, read from what a real mouse (`performMouseInput`) makes the host and the pixels show, frame by
 * frame. Before, the surface or the tint stood whole on the first frame and left on the first frame (B-89
 * F-buttons-07).
 */
@OptIn(ExperimentalTestApi::class)
class FieldHoverMotionTest {
    private fun ComposeUiTest.mouseAway() = onRoot().performMouseInput { moveTo(Offset(1f, 1f)) }

    @Test
    fun `a shapeless button's hover surface comes and goes over press fade, not in one frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(500.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        Row(Modifier.padding(start = 40.dp, top = 40.dp)) {
                            FieldButton("Text", {}, Modifier.testTag("t"), style = FieldButtonStyle.Text)
                            FieldIconButton(FieldIcons.Edit, "Edit", {}, Modifier.testTag("i"))
                            FieldIconToggleButton(false, {}, FieldIcons.Notifications, "Bell", Modifier.testTag("b"))
                        }
                    }
                }
            }
            mouseAway()
            mainClock.advanceTimeBy(500)
            val host = assertNotNull(state)
            for ((index, tag) in listOf("t", "i", "b").withIndex()) {
                fun alpha(): Double {
                    val p: FieldPrim = host.registered.filter { it.h == 44.0 }.sortedBy { it.x }[index]
                    return p.al ?: 1.0
                }
                assertEquals(0.0, alpha(), "$tag: no surface at rest")
                val frames = mutableListOf<Double>()
                onNodeWithTag(tag).performMouseInput { moveTo(center) }
                repeat(10) {
                    mainClock.advanceTimeBy(16)
                    frames += alpha()
                }
                mouseAway()
                repeat(10) {
                    mainClock.advanceTimeBy(16)
                    frames += alpha()
                }
                val steps = frames.zipWithNext { a, b -> abs(b - a) }
                assertTrue(steps.max() <= 0.5, "$tag: the surface's alpha steps by ${steps.max()} in a frame: $frames")
                assertEquals(1.0, frames[9], "$tag: hovered, the surface is whole: $frames")
                assertEquals(0.0, frames.last(), "$tag: left, it is gone: $frames")
            }
        }

    /** Where each control's hover is drawn, as a node and the pixel probed inside it, clear of its words. */
    private class Probe(
        val name: String,
        val node: ComposeUiTest.() -> SemanticsNodeInteraction,
        val at: (left: Float, top: Float, w: Float, h: Float) -> Offset,
    )

    @Test
    fun `a tinted hover comes and goes over press fade on every shapeless control`() {
        val edge = { l: Float, t: Float, _: Float, h: Float -> Offset(l + 8f, t + h / 2) }
        val probes =
            listOf(
                Probe("the bar's icon button", { onNodeWithContentDescription("Search") }, edge),
                Probe("a menu item", { onNodeWithText("Item one") }, edge),
                Probe("a list row", { onNodeWithText("Row B") }, edge),
                Probe("a navigation item", { onNodeWithContentDescription("Two") }, edge),
                Probe("a drawer item", { onNodeWithText("Drafts") }, edge),
                Probe("a sheet row", { onNodeWithTag("sheet") }, edge),
                Probe("a dialog button", { onNodeWithTag("dialog") }, edge),
                Probe("a day", { onNodeWithText("12") }, { l, t, w, h -> Offset(l + w / 2 - 12f, t + h / 2 - 12f) }),
            )
        for (mode in listOf(FieldMode.Dark, FieldMode.Light)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                setContent {
                    FieldTheme(mode, breathe = false) {
                        FieldHost(Modifier.size(1000.dp, 740.dp).background(FieldTheme.colors.ground)) {
                            Row(Modifier.padding(20.dp)) {
                                Column(Modifier.width(320.dp)) {
                                    FieldTopAppBar(
                                        "Bar",
                                        actions = { FieldIconButton(FieldIcons.Search, "Search", {}) },
                                    )
                                    MenuPanel { FieldMenuItem("Item one", {}) }
                                    FieldList(listOf("A", "B"), { it }, onClick = {}) { BasicText("Row $it") }
                                    FieldNavigationBar(
                                        listOf(
                                            FieldNavItem("One", FieldIcons.Home),
                                            FieldNavItem("Two", FieldIcons.Search),
                                        ),
                                        0,
                                        {},
                                    )
                                    FieldSheetItem("Sheet row", {}, Modifier.testTag("sheet"))
                                    Box(Modifier.size(120.dp, 48.dp)) {
                                        DialogButton("Cancel", FontWeight.Medium, {}, Modifier.testTag("dialog"))
                                    }
                                }
                                Spacer(Modifier.width(20.dp))
                                Box(Modifier.size(260.dp, 200.dp)) {
                                    FieldNavigationDrawer(
                                        listOf(
                                            FieldNavItem("Inbox", FieldIcons.Home),
                                            FieldNavItem("Drafts", FieldIcons.Edit),
                                        ),
                                        0,
                                        {},
                                    )
                                }
                                Spacer(Modifier.width(20.dp))
                                Box(Modifier.size(340.dp, 480.dp)) {
                                    FieldDatePicker(FieldDate(2026, 11, 30), {}, FieldDate(2026, 11, 19), {}, {})
                                }
                            }
                        }
                    }
                }
                mouseAway()
                mainClock.advanceTimeBy(500)
                for (p in probes) {
                    val b = p.node(this).fetchSemanticsNode().boundsInRoot
                    val at = p.at(b.left, b.top, b.width, b.height)

                    fun pixel(): Triple<Int, Int, Int> {
                        val c = onRoot().captureToImage().toPixelMap()[at.x.toInt(), at.y.toInt()]
                        return Triple((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())
                    }
                    val rest = pixel()

                    fun apart(q: Triple<Int, Int, Int>): Int =
                        maxOf(abs(q.first - rest.first), abs(q.second - rest.second), abs(q.third - rest.third))
                    val frames = mutableListOf(0)
                    p.node(this).performMouseInput { moveTo(center) }
                    repeat(8) {
                        mainClock.advanceTimeBy(16)
                        frames += apart(pixel())
                    }
                    mouseAway()
                    repeat(8) {
                        mainClock.advanceTimeBy(16)
                        frames += apart(pixel())
                    }
                    val whole = frames[8]
                    val steps = frames.zipWithNext { a, c -> abs(c - a) }
                    assertTrue(whole >= 3, "${p.name} ($mode): the hover shows, $whole levels from rest: $frames")
                    assertTrue(
                        steps.max() <= 0.6 * whole,
                        "${p.name} ($mode): the hover steps by ${steps.max()} of its $whole levels in a frame: $frames",
                    )
                    assertTrue(frames.last() <= 1, "${p.name} ($mode): left, it is gone: $frames")
                }
            }
        }
    }
}
