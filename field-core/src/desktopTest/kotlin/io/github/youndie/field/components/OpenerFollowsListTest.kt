package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * B-100, the designer's 28: the control that opened a list stays open while the list shows and fades with it — the
 * combo field's accent arrow (and line), the split button's selected arrow. Both went to rest on the frame of the
 * close while the list took 280 ms more to go (B-89 F-menus-05).
 */
@OptIn(ExperimentalTestApi::class)
class OpenerFollowsListTest {
    private fun diff(
        a: PixelMap,
        b: PixelMap,
        r: Rect,
    ): Float {
        var sum = 0f
        for (y in r.top.toInt() until r.bottom.toInt()) {
            for (x in r.left.toInt() until r.right.toInt()) {
                val p = a[x, y]
                val q = b[x, y]
                sum += abs(p.red - q.red) + abs(p.green - q.green) + abs(p.blue - q.blue)
            }
        }
        return sum
    }

    private fun ComposeUiTest.listShows() = onAllNodesWithTagUnmerged(MENU_CONTENT_TAG).isNotEmpty()

    private fun ComposeUiTest.onAllNodesWithTagUnmerged(tag: String) =
        onAllNodes(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.TestTag, tag), true)
            .fetchSemanticsNodes()

    /**
     * Opens the list with [open], lets it and the press settle, closes it by a reader's «Dismiss» (no press, no
     * wave), and returns how open the [region] of the opener looks in each frame of the close — 1 as open, 0 as
     * at rest — with whether the list still showed in that frame.
     */
    private fun close(
        reduced: Boolean,
        control: @androidx.compose.runtime.Composable () -> Unit,
        open: ComposeUiTest.() -> Unit,
        region: ComposeUiTest.() -> Rect,
    ): List<Pair<Float, Boolean>> {
        val out = mutableListOf<Pair<Float, Boolean>>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(reducedMotion = reduced, breathe = false) {
                    FieldHost(Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("window")) {
                        control()
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            val r = region()
            val rest = onNodeWithTag("window").captureToImage().toPixelMap()
            open()
            // The press's wave on the page has died away.
            mainClock.advanceTimeBy(5000)
            val opened = onNodeWithTag("window").captureToImage().toPixelMap()
            val whole = diff(opened, rest, r)
            assertTrue(whole > 5f, "the opener looks open: $whole")
            onNode(
                SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss),
                true,
            ).performSemanticsAction(SemanticsActions.Dismiss)
            repeat(30) {
                mainClock.advanceTimeBy(16)
                val f = onNodeWithTag("window").captureToImage().toPixelMap()
                out += diff(f, rest, r) / whole to listShows()
            }
        }
        return out
    }

    private fun check(
        what: String,
        frames: List<Pair<Float, Boolean>>,
    ) {
        val log = "$what: " + frames.joinToString { (v, l) -> "%.2f%s".format(v, if (l) "" else "·") }
        val shown = frames.takeWhile { it.second }.map { it.first }
        val after = frames.dropWhile { it.second }.map { it.first }
        assertTrue(shown.size >= 6, "the list takes a while to close: $log")
        assertTrue(after.isNotEmpty(), "the list goes: $log")
        assertTrue(shown.take(2).all { it >= 0.85f }, "the opener stays open as the list starts to close: $log")
        // Within 0.1: the split menu's block shrinks back into the arrow, and its halo on the ground below it (the
        // designer's 17) brightens the arrow's region by about 0.07 for a frame.
        assertTrue(
            shown.zipWithNext().all { (a, b) ->
                b <= a + 0.1f
            },
            "it goes back with the list, never back up: $log",
        )
        assertTrue(shown.count { it in 0.1f..0.85f } >= 2, "it fades with the list, not in a cut: $log")
        assertTrue(after.all { it <= 0.05f }, "at rest once the list is gone: $log")
    }

    @Test
    fun `the combo field stays open while its list shows and fades with it`() {
        for (reduced in listOf(false, true)) {
            val frames =
                close(
                    reduced,
                    {
                        FieldComboField(
                            listOf("Home", "Work", "Guest"),
                            0,
                            {},
                            Modifier.offset(200.dp, 100.dp).width(300.dp).testTag("combo"),
                        )
                    },
                    { onNodeWithTag("combo").performClick() },
                    {
                        // The arrow, 24 dp, 4 dp in from the field's end in its value row: never under the list.
                        val c = onNodeWithTag("combo").fetchSemanticsNode().boundsInWindow
                        val d = density.density
                        Rect(c.right - 28 * d, c.top + 22 * d, c.right - 4 * d, c.top + 46 * d)
                    },
                )
            check("combo reduced=$reduced", frames)
        }
    }

    @Test
    fun `the split button's arrow stays selected while its menu shows and fades with it`() {
        for (reduced in listOf(false, true)) {
            val frames =
                close(
                    reduced,
                    {
                        Box(Modifier.offset(200.dp, 100.dp)) {
                            FieldSplitButton("Save", {}, listOf("Save as", "Save a copy"), {})
                        }
                    },
                    { onNodeWithContentDescription("More actions").performClick() },
                    {
                        // The arrow's upper half: the closing menu shrinks into its bottom edge.
                        val a = onNodeWithContentDescription("More actions").fetchSemanticsNode().boundsInWindow
                        Rect(a.left, a.top, a.right, a.top + a.height / 2)
                    },
                )
            check("split reduced=$reduced", frames)
        }
    }
}
