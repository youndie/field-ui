package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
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

/**
 * B-99, the designer's 47: the bottom sheet's block runs `sheet.overhang` (4 dp) past the screen's bottom, the modal
 * side sheet's past its end and the modal drawer's past its start, so their edge and corners there are never seen —
 * and, in a screen smaller than the window, nothing of it is drawn past the screen.
 */
@OptIn(ExperimentalTestApi::class)
class FieldOverlayOverhangTest {
    private val outside = Color(0xFFFF00FF)

    /**
     * [overlay] open on a screen of 390 × 600 at the window's top left, magenta round it; the widest block's bounds,
     * and the pixels 2 px past the screen's bottom, left and right at its middle.
     */
    private fun open(overlay: @Composable () -> Unit): Pair<FieldPrim, List<Color>> {
        var block: FieldPrim? = null
        var past = emptyList<Color>()
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.size(500.dp, 700.dp).background(outside)) {
                        Box(Modifier.size(390.dp, 600.dp).background(FieldTheme.colors.ground)) {
                            FieldHost(Modifier.fillMaxSize()) {
                                state = LocalFieldHost.current
                                overlay()
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            waitForIdle()
            block = assertNotNull(state).registered.filter { it.k == "n" }.maxBy { it.w * it.h }
            val px = onRoot().captureToImage().toPixelMap()
            val d = density.density
            past = listOf(px[(195 * d).toInt(), (602 * d).toInt()], px[(392 * d).toInt(), (300 * d).toInt()])
        }
        return assertNotNull(block) to past
    }

    @Test
    fun `the bottom sheet's block runs 4 past the screen's bottom, drawn only on the screen`() {
        val (block, past) =
            open { FieldBottomSheet(true, {}, Modifier.fillMaxSize()) { FieldSheetItem("Row", {}) } }
        assertEquals(600.0 - 22 - 48 - 22, block.y, 0.5, "its top where its content's is: $block")
        assertEquals(604.0, block.y + block.h, 0.5, "its bottom 4 past the screen's: $block")
        assertEquals(outside, past[0], "nothing drawn past the screen's bottom")
    }

    @Test
    fun `the modal side sheet's block runs 4 past the screen's end, drawn only on the screen`() {
        val (block, past) = open { FieldModalSideSheet(true, {}, "Filters") { FieldButton("One", {}) } }
        assertEquals(390.0 - 256, block.x, 0.5, "its start where it was: $block")
        assertEquals(394.0, block.x + block.w, 0.5, "its end 4 past the screen's: $block")
        assertEquals(outside, past[1], "nothing drawn past the screen's end")
    }

    @Test
    fun `the modal drawer's block runs 4 past the screen's start`() {
        val (block, _) =
            open {
                FieldModalNavigationDrawer(true, {}, listOf(FieldNavItem("Home", FieldIcons.Home)), 0, {})
            }
        assertEquals(-4.0, block.x, 0.5, "its start 4 past the screen's: $block")
        assertEquals(300.0, block.x + block.w, 0.5, "its end where it was: $block")
    }
}
