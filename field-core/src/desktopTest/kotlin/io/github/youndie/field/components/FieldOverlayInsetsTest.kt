package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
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
 * B-114: on a phone drawn edge to edge, the overlays that fill the screen — the modal side sheet, the modal drawer, the
 * bottom sheet and the dialog — keep what they hold out of the system's bars and cut-outs, read from
 * `WindowInsets.safeDrawing`, while their surface (the scrim, for the dialog) runs on under them to the screen's edges.
 *
 * The desktop's insets are zero, so the platform's are set here as a phone would report them, through the same
 * composition local `WindowInsets.safeDrawing` reads on skiko: a status bar of [TOP], a navigation bar of [BOTTOM], and
 * cut-outs of [LEFT] and [RIGHT] at the sides. Density 1, so a dp is a pixel.
 */
@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class FieldOverlayInsetsTest {
    private val phone =
        object : PlatformWindowInsets {
            override val systemBars: PlatformInsets get() = PlatformInsets(top = TOP, bottom = BOTTOM)
            override val statusBars: PlatformInsets get() = PlatformInsets(top = TOP)
            override val navigationBars: PlatformInsets get() = PlatformInsets(bottom = BOTTOM)
            override val displayCutout: PlatformInsets get() = PlatformInsets(left = LEFT, right = RIGHT)
        }

    /**
     * [overlay] open on a screen of [w] × [h] with the phone's insets, laid inside the app's padding by the same
     * insets when [consumed]; the widest block the host registered.
     */
    private fun ComposeUiTest.open(
        w: Int,
        h: Int,
        consumed: Boolean = false,
        overlay: @Composable () -> Unit,
    ): FieldPrim {
        var state: FieldHostState? = null
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f), LocalPlatformWindowInsets provides phone) {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(w.dp, h.dp).background(FieldTheme.colors.ground).testTag("screen")) {
                        state = LocalFieldHost.current
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (consumed) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier,
                                ),
                        ) { overlay() }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(600)
        waitForIdle()
        return assertNotNull(state).registered.filter { it.k == "n" }.maxBy { it.w * it.h }
    }

    private fun ComposeUiTest.bounds(tag: String): Rect {
        onNodeWithTag(tag).assertIsDisplayed()
        return onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    }

    @Test
    fun `the modal side sheet's header and last row keep out of the bars, its surface reaching the edges`() =
        runComposeUiTest {
            val block =
                open(800, 400) {
                    FieldModalSideSheet(true, {}, "Filters", Modifier.testTag("sheet")) {
                        repeat(12) { FieldButton("Row $it", {}, Modifier.testTag("row$it")) }
                    }
                }
            assertEquals(800.0 - RIGHT - 256, block.x, 0.5, "its 256 before the end's cut-out: $block")
            assertEquals(
                800.0 + 4,
                block.x + block.w,
                0.5,
                "its surface runs past the cut-out to the screen's end: $block",
            )
            assertEquals(0.0, block.y, 0.5, "its surface under the status bar: $block")
            assertEquals(400.0, block.y + block.h, 0.5, "its surface under the navigation bar: $block")
            val title = onNodeWithText("Filters", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(title.top >= TOP, "the title below the status bar: $title")
            val close = onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
            assertEquals(TOP + 4f, close.top, 0.5f, "the header 4 below the status bar: $close")
            assertEquals(800f - RIGHT - 2, close.right, 0.5f, "the close button 2 before the cut-out: $close")
            assertEquals(TOP + 60f, bounds("row0").top, 0.5f, "the rows from 60 below the status bar")
            onNodeWithTag("sheet").performMouseInput {
                moveTo(center)
                scroll(2000f)
            }
            waitForIdle()
            assertEquals(400f - BOTTOM, bounds("row11").bottom, 0.5f, "the last row ends above the navigation bar")
        }

    /**
     * The app pads the screen by the same insets and puts the sheet inside. `windowInsetsPadding(safeDrawing)`, not
     * `safeDrawingPadding()`: on skiko the latter reads the insets through a node of its own from the scene's root,
     * which this test cannot set, so here it would pad by nothing and prove nothing.
     */
    @Test
    fun `the modal side sheet takes no inset the app consumed around it`() =
        runComposeUiTest {
            open(800, 400, consumed = true) {
                FieldModalSideSheet(true, {}, "Filters") { FieldButton("Row", {}, Modifier.testTag("row")) }
            }
            val close = onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
            assertEquals(TOP + 4f, close.top, 0.5f, "the status bar taken once: $close")
            assertEquals(800f - RIGHT - 2, close.right, 0.5f, "the cut-out taken once: $close")
        }

    @Test
    fun `the modal drawer's title and items keep out of the bars, its block reaching the top and the start`() =
        runComposeUiTest {
            val items = List(12) { FieldNavItem("Item $it", FieldIcons.Home) }
            val block =
                open(390, 600) {
                    FieldModalNavigationDrawer(true, {}, items, 0, {}, title = "Sections")
                }
            assertEquals(-4.0, block.x, 0.5, "its block runs past the start's cut-out: $block")
            assertEquals(LEFT + 300.0, block.x + block.w, 0.5, "its 300 after the cut-out: $block")
            assertEquals(0.0, block.y, 0.5, "its block under the status bar: $block")
            assertEquals(600.0 - BOTTOM, block.y + block.h, 0.5, "it reaches down to the navigation bar: $block")
            val title =
                onNodeWithText(
                    "Sections",
                    ignoreCase = true,
                    useUnmergedTree = true,
                ).fetchSemanticsNode().boundsInRoot
            assertTrue(title.top >= TOP + 12, "the title 12 below the status bar: $title")
            val first = onNodeWithText("Item 0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(first.left >= LEFT + 56, "the label 56 after the cut-out: $first")
            onNodeWithText("Item 0").performMouseInput {
                moveTo(center)
                scroll(2000f)
            }
            waitForIdle()
            val last = onNodeWithText("Item 11").fetchSemanticsNode().boundsInRoot
            assertEquals(600f - BOTTOM - 16, last.bottom, 0.5f, "the last item 16 above the navigation bar: $last")
        }

    @Test
    fun `the bottom sheet's rows keep out of the navigation bar and the cut-outs, its block reaching the edges`() =
        runComposeUiTest {
            val block =
                open(390, 600) {
                    FieldBottomSheet(true, {}) {
                        repeat(3) { FieldSheetItem("Row $it", {}, Modifier.testTag("row$it")) }
                    }
                }
            assertEquals(0.0, block.x, 0.5, "its block under the start's cut-out: $block")
            assertEquals(390.0, block.w, 0.5, "and under the end's: $block")
            assertEquals(604.0, block.y + block.h, 0.5, "its block runs under the navigation bar, 4 past it: $block")
            val last = bounds("row2")
            assertEquals(600f - BOTTOM - 22, last.bottom, 0.5f, "the last row 22 above the navigation bar")
            assertEquals(LEFT + 4f, last.left, 0.5f, "the row 4 after the start's cut-out: $last")
            assertEquals(390f - RIGHT - 4, last.right, 0.5f, "and 4 before the end's: $last")
        }

    @Test
    fun `a bottom sheet as tall as the screen leaves its strip of scrim below the status bar`() =
        runComposeUiTest {
            val block =
                open(390, 600) {
                    FieldBottomSheet(true, {}) { repeat(20) { FieldSheetItem("Row $it", {}) } }
                }
            assertEquals(TOP + 56.0, block.y, 0.5, "`sheet.scrimStrip` counted from the status bar: $block")
        }

    @Test
    fun `the dialog stands in what the bars leave, its scrim running under them`() =
        runComposeUiTest {
            val body = (1..20).joinToString(" ") { "Line $it: the keyboard will stop connecting by itself." }
            open(390, 600) {
                FieldDialog(true, "Forget?", "Forget", {}, {}, text = body, dismissLabel = "Cancel")
            }
            val dialog =
                onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Forget?"))
                    .fetchSemanticsNode()
                    .boundsInRoot
            assertEquals(TOP + 16f, dialog.top, 0.5f, "16 below the status bar: $dialog")
            assertEquals(600f - BOTTOM - 16, dialog.bottom, 0.5f, "16 above the navigation bar: $dialog")
            assertEquals((LEFT + 390f - RIGHT) / 2, dialog.center.x, 0.5f, "centred between the cut-outs: $dialog")
            assertEquals(390f - LEFT - RIGHT - 32, dialog.width, 0.5f, "16 from either cut-out: $dialog")
            // Under the status bar, over the dialog's middle, the scrim as beside the dialog inside the safe area.
            val px = onNodeWithTag("screen").captureToImage().toPixelMap()
            assertEquals(px[LEFT + 10, 300], px[195, TOP / 2], "the scrim runs under the status bar")
        }

    private companion object {
        const val TOP = 24
        const val BOTTOM = 48
        const val LEFT = 20
        const val RIGHT = 32
    }
}
