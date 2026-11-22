package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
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
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-91: a modal's surface takes light only from sources inside it; the page's light stops at it as at an opaque
 * sheet. A selected control under the side sheet drew a glowing square on the sheet (B-89 F-side-sheet-05).
 *
 * Each overlay is opened over a page whose one block, under the overlay's surface, is a source or not; the surface's
 * pixels must be the same either way.
 */
@OptIn(ExperimentalTestApi::class)
class OverlayLightTest {
    private class Shot(
        val image: BufferedImage,
        val surface: FieldPrim?,
        val source: FieldPrim,
        val pageLight: ByteArray,
    )

    private val out = File("/private/tmp/b89-host/b91")

    /** The page's block at ([x], [y]) 80 × 40 dp, lit or not, under [overlay] when [open]. */
    private fun shot(
        name: String,
        x: Int,
        y: Int,
        lit: Boolean,
        open: Boolean = true,
        reduced: Boolean = false,
        overlay: @Composable () -> Unit,
    ): Shot {
        var shot: Shot? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        host = LocalFieldHost.current
                        Box(Modifier.fillMaxSize()) {
                            val block = Modifier.offset(x.dp, y.dp).size(80.dp, 40.dp)
                            Box(block.fieldShape(selected = if (lit) 1f else 0f))
                            if (open) overlay()
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            val h = assertNotNull(host)
            val image = onRoot().captureToImage().toAwtImage()
            out.mkdirs()
            val file = "$name-${if (lit) "on" else "off"}${if (open) "" else "-closed"}.png"
            ImageIO.write(image, "png", File(out, file))
            val blocks = h.registered.filter { it.k == "n" }
            val source = blocks.single { it.w == 80.0 && it.h == 40.0 && it.x == x.toDouble() && it.y == y.toDouble() }
            val surface = blocks.filter { it !== source }.maxByOrNull { it.w * it.h }
            shot = Shot(image, surface, source, h.light.alpha.copyOf())
        }
        return shot!!
    }

    /** The pixels inside [surface], 2 px in from its edge, that differ between [a] and [b]. */
    private fun differing(
        a: BufferedImage,
        b: BufferedImage,
        surface: FieldPrim,
    ): Int {
        var n = 0
        // A block running past the screen's edge (B-99, `sheet.overhang`) is read where it is on the screen.
        val x0 = maxOf(0, surface.x.toInt() + 2)
        val y0 = maxOf(0, surface.y.toInt() + 2)
        val x1 = minOf(a.width, (surface.x + surface.w).toInt() - 2)
        val y1 = minOf(a.height, (surface.y + surface.h).toInt() - 2)
        for (y in y0 until y1) for (x in x0 until x1) if (a.getRGB(x, y) != b.getRGB(x, y)) n++
        return n
    }

    private fun check(
        name: String,
        x: Int,
        y: Int,
        overlay: @Composable () -> Unit,
    ) {
        val on = shot(name, x, y, lit = true, overlay = overlay)
        val off = shot(name, x, y, lit = false, overlay = overlay)
        val s = assertNotNull(on.surface)
        val src = on.source
        assertTrue(
            src.x >= s.x && src.y >= s.y && src.x + src.w <= s.x + s.w && src.y + src.h <= s.y + s.h,
            "$name: the page's source stands under the surface ${s.x},${s.y} ${s.w}×${s.h}",
        )
        val n = differing(on.image, off.image, s)
        println("$name: $n px of the surface differ with the page's source on")
        assertEquals(0, n, "$name: px of the surface lit by the page's source beneath it")
    }

    @Test
    fun `a modal side sheet takes no light from the page beneath it`() =
        check("side-sheet", 250, 100) {
            FieldModalSideSheet(true, {}, "Sheet") { FieldSheetItem("Row", {}) }
        }

    @Test
    fun `a dialog takes no light from the page beneath it`() =
        check("dialog", 155, 270) {
            FieldDialog(
                true,
                "Forget the network?",
                "Forget",
                {},
                {},
                text = "It will be forgotten.",
                dismissLabel = "Cancel",
            )
        }

    @Test
    fun `a bottom sheet takes no light from the page beneath it`() =
        check("bottom-sheet", 155, 540) {
            FieldBottomSheet(true, {}, Modifier.fillMaxSize()) {
                FieldSheetItem("Share", {})
                FieldSheetItem("Copy", {})
            }
        }

    @Test
    fun `a modal drawer takes no light from the page beneath it`() =
        check("drawer", 200, 100) {
            val items = listOf(FieldNavItem("Inbox", FieldIcons.Close), FieldNavItem("Sent", FieldIcons.Close))
            FieldModalNavigationDrawer(true, {}, items, 0, {})
        }

    @Test
    fun `the page's own light is the same with a modal open over it`() {
        val sheet: @Composable () -> Unit = { FieldModalSideSheet(true, {}, "Sheet") { FieldSheetItem("Row", {}) } }
        val closed = shot("page", 250, 100, lit = true, open = false, reduced = true, overlay = sheet)
        val open = shot("page", 250, 100, lit = true, open = true, reduced = true, overlay = sheet)
        assertTrue(closed.pageLight.any { it != 0.toByte() }, "the page is lit")
        assertTrue(closed.pageLight.contentEquals(open.pageLight), "the page's light with the sheet open")
    }

    @Test
    fun `a snackbar takes no light from the page beneath it, and the page beside it keeps its own`() {
        // No scrim here: a page block just above the snackbar, in the source's reach, is drawn as the page draws it.
        val snackbar: @Composable () -> Unit = {
            FieldSnackbar("Saved", Modifier.offset(y = 480.dp).padding(horizontal = 16.dp))
        }
        val beside: @Composable () -> Unit = { Box(Modifier.offset(155.dp, 420.dp).size(80.dp, 40.dp).fieldShape()) }
        val both: @Composable () -> Unit = {
            beside()
            snackbar()
        }
        val on = shot("snackbar", 155, 484, lit = true, overlay = both)
        val off = shot("snackbar", 155, 484, lit = false, overlay = both)
        val alone = shot("snackbar-alone", 155, 484, lit = true) { beside() }
        val s = assertNotNull(on.surface)
        assertEquals(0, differing(on.image, off.image, s), "px of the snackbar lit by the page's source beneath it")
        val block = FieldPrim("n", 155.0, 420.0, 80.0, 40.0, 2.0)
        assertTrue(differing(on.image, off.image, block) > 1000, "the page's block beside is lit by the page's source")
        assertEquals(0, differing(on.image, alone.image, block), "and drawn the same with the snackbar shown")
    }
}
