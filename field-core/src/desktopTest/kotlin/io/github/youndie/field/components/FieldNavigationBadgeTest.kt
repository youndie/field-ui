package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-108: a navigation item carries a badge (the designer's 43): in the bar and the rail the compact badge on the icon,
 * placed as the badge page sets it on the bell; in the drawer the full badge at the row's end.
 */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationBadgeTest {
    private val items =
        listOf(
            FieldNavItem("Home", FieldIcons.Home, badge = ""),
            FieldNavItem("Search", FieldIcons.Search, badge = "3"),
            FieldNavItem("Settings", FieldIcons.Tune, badge = "999+"),
            FieldNavItem("Devices", FieldIcons.Home),
        )

    private fun scene(
        density: Float,
        content: @Composable () -> Unit,
        check: SkikoComposeUiTest.(FieldHostState) -> Unit,
    ) = runSkikoComposeUiTest(Size(800f * density, 600f * density), Density(density)) {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            FieldTheme(breathe = false) {
                FieldHost(Modifier.fillMaxSize()) {
                    state = LocalFieldHost.current
                    content()
                }
            }
        }
        mainClock.advanceTimeBy(100)
        check(assertNotNull(state))
    }

    /** The bounds of the badge saying [text], in dp. */
    private fun SkikoComposeUiTest.badge(
        text: String,
        index: Int = 0,
    ): Rect {
        val r =
            onAllNodesWithContentDescription(text, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .filter { it.config.getOrNull(SemanticsProperties.ContentDescription) == listOf(text) }[index]
                .boundsInRoot
        val d = density.density
        return Rect(r.left / d, r.top / d, r.right / d, r.bottom / d)
    }

    /** The dots: the accent discs of 10 the host registered, in dp. */
    private fun FieldHostState.dots(): List<FieldPrim> =
        registered
            .filter {
                it.w == 10.0 && it.h == 10.0
            }.sortedBy { it.y }

    private fun near(
        expected: Float,
        actual: Float,
        what: String,
    ) = assertEquals(expected, actual, 0.01f, what)

    @Test
    fun `the bar's and the rail's badge stands on the icon's corner, at density 1 and 2`() {
        for (d in listOf(1f, 2f)) {
            scene(d, content = {
                Column {
                    FieldNavigationBar(items, 0, {}, Modifier.width(400.dp))
                    FieldNavigationRail(items, 1, {})
                }
            }) { host ->
                // The bar's items are 100 wide; an icon of 24 is centred in its item, 14 from the bar's top.
                val icon = { i: Int -> Rect(100f * i + 38f, 14f, 100f * i + 62f, 38f) }
                val three = badge("3", 0)
                near(icon(1).right + 10f, three.right, "density $d: the bar's «3» ends 10 past its icon")
                near(icon(1).top - 6f, three.top, "density $d: its top 6 above the icon")
                near(16f, three.height, "density $d: the compact badge, 16 tall")
                near(20f, three.width, "density $d: 20 wide")
                val wide = badge("999+", 0)
                near(icon(2).right - 10f, wide.left, "density $d: a longer number starts 10 inside the icon's end")
                near(icon(2).top - 6f, wide.top, "density $d: its top as the «3»'s")
                val barDot = host.dots().first()
                assertEquals((icon(0).right).toDouble(), barDot.x, 0.01, "density $d: the dot's end 10 past the icon's")
                assertEquals((icon(0).top - 6f).toDouble(), barDot.y, 0.01, "density $d: the dot's top")
                // The rail stands under the bar's 64: items of 72 four apart from 4 down, the icon 14 into its item.
                val railIcon = { i: Int -> Rect(36f, 64f + 4f + 76f * i + 14f, 60f, 64f + 4f + 76f * i + 38f) }
                val railThree = badge("3", 1)
                near(railIcon(1).right + 10f, railThree.right, "density $d: the rail's «3» ends 10 past its icon")
                near(railIcon(1).top - 6f, railThree.top, "density $d: its top 6 above the icon")
                val railDot = host.dots()[1]
                assertEquals((railIcon(0).top - 6f).toDouble(), railDot.y, 0.01, "density $d: the rail's dot")
                assertEquals(2, host.dots().size, "density $d: one dot each in the bar and the rail, none for Devices")
            }
        }
    }

    @Test
    fun `a reader hears the badge after the item's label`() =
        scene(1f, content = { FieldNavigationBar(items, 0, {}, Modifier.width(400.dp)) }) {
            val search = onNodeWithContentDescription("Search", substring = true).fetchSemanticsNode()
            assertEquals(listOf("Search", "3"), search.config.getOrNull(SemanticsProperties.ContentDescription))
            val devices = onNodeWithContentDescription("Devices").fetchSemanticsNode()
            assertEquals(listOf("Devices"), devices.config.getOrNull(SemanticsProperties.ContentDescription))
        }

    @Test
    fun `the drawer's badge stands at the row's end, the label's ellipsis before it`() {
        val long = FieldNavItem("Notifications from every device in the house", FieldIcons.Home, badge = "999+")
        scene(1f, content = {
            Row { FieldNavigationDrawer(listOf(items[1], long), 0, {}, title = "Sections") }
        }) {
            val row = onNodeWithText("Search").fetchSemanticsNode().boundsInRoot
            val three = badge("3")
            near(row.right - 16f, three.right, "the «3» 16 dp in from the row's end")
            near(row.center.y, three.center.y, "centred on the row")
            near(20f, three.height, "the full badge, 20 tall")
            val wide = badge("999+")
            val word =
                onNodeWithText("Notifications from", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .boundsInRoot
            assertTrue(
                word.right <= wide.left - 8f + 0.5f,
                "the label ends at ${word.right}, 8 before the badge at ${wide.left}",
            )
        }
    }
}
