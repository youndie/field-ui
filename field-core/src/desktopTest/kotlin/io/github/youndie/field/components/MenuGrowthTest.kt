package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * B-71: a menu grows out of its source over `field.morph` — the menu out of its anchor, the combo field's list out of
 * the field, the split button's menu out of its arrow — and under reduced motion only fades, over `overlay.fade`.
 */
@OptIn(ExperimentalTestApi::class)
class MenuGrowthTest {
    private fun ComposeUiTest.growth(): Rect? =
        onAllNodesWithTag(MENU_GROWTH_TAG, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .singleOrNull()
            ?.boundsInWindow

    @Test
    fun `a menu grows from its anchor to its own block over field morph`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        Box(Modifier.offset(384.dp, 100.dp).size(48.dp).testTag("anchor")) {
                            FieldMenu(true, {}, Modifier.testTag("menu")) {
                                FieldMenuItem("Connect", {})
                                FieldMenuItem("Rename", {})
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val anchor = onNodeWithTag("anchor").fetchSemanticsNode().boundsInWindow
            val menu = onNodeWithTag("menu", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
            mainClock.advanceTimeBy(108)
            // Near the middle of 280 ms (the growth starts a frame after the popup): well between the anchor's
            // rectangle and the menu's, its end on the way from the one end to the other.
            val mid = assertNotNullRect(growth(), "growing at 140 ms")

            fun between(
                a: Float,
                b: Float,
                v: Float,
                what: String,
            ) = assertTrue(v in (a + 0.25f * (b - a))..(a + 0.75f * (b - a)), "$what: $v of $a..$b")
            between(anchor.width, menu.width, mid.width, "wide")
            // From the anchor's bottom edge, a line of 2 dp, never over the anchor itself (B-77).
            between(2 * density.density, menu.height, mid.height, "tall")
            assertTrue(mid.top >= anchor.bottom - 2 * density.density - 1f, "below the anchor's edge: $mid, $anchor")
            assertTrue(
                mid.right in minOf(anchor.right, menu.right) - 1f..maxOf(anchor.right, menu.right) + 1f,
                "its end",
            )
            mainClock.advanceTimeBy(200)
            assertNull(growth(), "grown, the growing block goes and the menu's own stays")
        }

    @Test
    fun `a menu closes back into its anchor, and under reduced motion fades out`() {
        for (reduced in listOf(false, true)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var open by mutableStateOf(true)
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        Box(Modifier.size(600.dp, 500.dp)) {
                            Box(Modifier.offset(384.dp, 100.dp).size(48.dp)) {
                                FieldMenu(open, {}) { FieldMenuItem("Connect", {}) }
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(400)
                assertNull(growth(), "open and grown")
                open = false
                mainClock.advanceTimeBy(100)
                // Closing (B-82): still there, the block shrinking back — or, reduced, only fading.
                assertTrue(onAllNodesWithText("Connect").fetchSemanticsNodes().isNotEmpty(), "still closing at 100 ms")
                if (reduced) {
                    assertNull(
                        growth(),
                        "nothing grows back under reduced motion",
                    )
                } else {
                    assertNotNullRect(growth(), "shrinking")
                }
                mainClock.advanceTimeBy(400)
                assertTrue(onAllNodesWithText("Connect").fetchSemanticsNodes().isEmpty(), "gone after the close")
            }
        }
    }

    @Test
    fun `under reduced motion nothing grows`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(reducedMotion = true) {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        Box(Modifier.offset(384.dp, 100.dp).size(48.dp)) {
                            FieldMenu(true, {}) { FieldMenuItem("Connect", {}) }
                        }
                    }
                }
            }
            repeat(12) {
                mainClock.advanceTimeBy(16)
                assertNull(growth(), "no growing block at ${16 * (it + 1)} ms")
            }
        }

    @Test
    fun `the combo field's list grows from the field`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    Box(Modifier.size(700.dp, 600.dp)) {
                        FieldComboField(
                            listOf("Home", "Work", "Guest"),
                            0,
                            {},
                            Modifier.offset(20.dp, 20.dp).width(300.dp).testTag("combo"),
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val combo = onNodeWithTag("combo").fetchSemanticsNode().boundsInWindow
            onNodeWithTag("combo").performClick()
            mainClock.advanceTimeBy(48)
            val early = assertNotNullRect(growth(), "the list growing")
            assertEquals(combo.left, early.left, 3f, "from the field's start")
            assertTrue(early.width > combo.width - 4f, "as wide as the field it grows from: ${early.width}")
            // Out of the field's line: never over the field's label and value (B-77).
            assertTrue(
                early.top >= combo.bottom - 2 * density.density - 1f,
                "from the field's line: $early, field $combo",
            )
            mainClock.advanceTimeBy(400)
            assertNull(growth())
        }

    @Test
    fun `the split button's menu grows from its arrow`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    Box(Modifier.size(700.dp, 600.dp)) {
                        Box(Modifier.offset(380.dp, 20.dp).testTag("split")) {
                            FieldSplitButton("Save", {}, listOf("Save as", "Save a copy"), {})
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val split = onNodeWithTag("split").fetchSemanticsNode().boundsInWindow
            val arrow = onNodeWithContentDescription("More actions").fetchSemanticsNode().boundsInWindow
            onNodeWithContentDescription("More actions").performClick()
            mainClock.advanceTimeBy(48)
            val start = assertNotNullRect(growth(), "the split menu growing")
            // Early on: still about the arrow, not the whole button (B-71).
            assertTrue(start.left > split.left + (arrow.left - split.left) / 2, "from the arrow: $start, arrow $arrow")
            assertTrue(start.width < arrow.width * 3, "still narrow: ${start.width}")
        }

    @Test
    fun `the menu's content is drawn only inside its growing block, opening and closing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    Box(Modifier.size(600.dp, 500.dp)) {
                        Box(Modifier.offset(384.dp, 100.dp).size(48.dp)) {
                            FieldMenu(open, {}, Modifier.testTag("menu")) {
                                FieldMenuItem("Connect", {})
                                FieldMenuItem("Rename", {})
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            var looked = 0
            val spilled = mutableListOf<Long>()

            // Every frame the block grows or shrinks in: no pixel of the popup inside the menu's own rectangle and
            // more than 3 dp outside the block. Drawn at its full size, the content's panel and words stood past the
            // block while they faded (B-89).
            fun frame() {
                val g = growth() ?: return
                val menu = onNodeWithTag("menu", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
                val popup = onAllNodes(isRoot() and hasAnyDescendant(hasTestTag("menu"))).onFirst()
                val at = popup.fetchSemanticsNode().boundsInWindow
                val pixels = popup.captureToImage().toPixelMap()
                val m = 3 * density.density
                looked++
                for (y in menu.top.toInt() until menu.bottom.toInt()) {
                    for (x in menu.left.toInt() until menu.right.toInt()) {
                        val inside = x >= g.left - m && x <= g.right + m && y >= g.top - m && y <= g.bottom + m
                        if (inside) continue
                        val px = x - at.left.toInt()
                        val py = y - at.top.toInt()
                        if (px !in 0 until pixels.width || py !in 0 until pixels.height) continue
                        if (pixels[px, py].alpha > 0.02f) {
                            spilled += mainClock.currentTime
                            return
                        }
                    }
                }
            }
            open = true
            repeat(30) {
                mainClock.advanceTimeBy(16)
                frame()
            }
            open = false
            repeat(30) {
                mainClock.advanceTimeBy(16)
                frame()
            }
            assertTrue(looked > 20, "frames looked at while growing: $looked")
            assertEquals(emptyList(), spilled, "frames with the content past the block")
        }

    private fun assertNotNullRect(
        r: Rect?,
        what: String,
    ): Rect {
        assertTrue(r != null, what)
        return r
    }
}
