package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import java.awt.image.BufferedImage
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-98 (tokens.json `layers`; the designer's 17, 37 and 44): a wave stays in its layer — the page under a scrim reads
 * no medium, while an overlay without a scrim sends its waves to the page; an overlay's light falls on the ground
 * below it; a source's strength is multiplied by its shape's opacity. A press in a dialog, a sheet or the drawer sent
 * its waves through the page under the scrim (B-89 F-side-sheet-06, F-dialog-06), and a source at half opacity lit as
 * much as at full.
 *
 * Each scene is a page of 28 blocks, one of them selected, under the overlay; a control in the overlay is pressed for
 * 20 frames of 32 ms and released, and every frame is compared with the same scene unpressed. The page's pixels
 * compared are those outside the overlay's surface and beyond the light's reach of every pressed shape, so that only
 * the medium can move them.
 */
@OptIn(ExperimentalTestApi::class)
class MediumLayerTest {
    private class Run(
        val frames: List<BufferedImage>,
        /** The overlay's surface: the largest block not on the page, dp. */
        val surface: Rect,
        /** Every shape pressed at the release, dp. */
        val pressed: List<Rect>,
        /** Whether the press entered the medium at all. */
        val waved: Boolean,
    )

    @Composable
    private fun page() {
        for (i in 0 until 4) {
            for (j in 0 until 7) {
                val lit = i == 1 && j == 3
                Box(
                    Modifier
                        .offset(
                            (12 + i * 94).dp,
                            (16 + j * 84).dp,
                        ).size(84.dp, 60.dp)
                        .fieldShape(selected = if (lit) 1f else 0f),
                )
            }
        }
    }

    private fun run(
        press: String?,
        frames: Int = 60,
        overlay: @Composable (close: Boolean) -> Unit,
        closeAtHold: Boolean = false,
    ): Run {
        val shots = mutableListOf<BufferedImage>()
        var result: Run? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            var close by mutableStateOf(false)
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        host = LocalFieldHost.current
                        Box(Modifier.fillMaxSize()) {
                            page()
                            overlay(close)
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            val h = assertNotNull(host)
            val pageBlocks = h.registered.filter { it.k == "n" && it.w == 84.0 && it.h == 60.0 }.toSet()
            val surface = h.registered.filter { it.k == "n" && it !in pageBlocks }.maxBy { it.w * it.h }
            var pressed = emptyList<Rect>()
            var waved = false
            if (press != null) onNodeWithText(press).performTouchInput { down(center) }
            for (f in 0 until frames) {
                if (f == HOLD && closeAtHold) close = true
                if (f == HOLD && press != null) {
                    pressed =
                        h.registered
                            .filter { (it.p ?: 0.0) > 0.01 }
                            .map {
                                Rect(
                                    it.x.toFloat(),
                                    it.y.toFloat(),
                                    (it.x + it.w).toFloat(),
                                    (it.y + it.h).toFloat(),
                                )
                            }
                    onNodeWithText(press).performTouchInput { up() }
                }
                mainClock.advanceTimeBy(FRAME_MS)
                waitForIdle()
                waved = waved || h.medium.live.isNotEmpty()
                shots += onRoot().captureToImage().toAwtImage()
            }
            val s =
                Rect(
                    surface.x.toFloat(),
                    surface.y.toFloat(),
                    (surface.x + surface.w).toFloat(),
                    (
                        surface.y +
                            surface.h
                    ).toFloat(),
                )
            result = Run(shots, s, pressed, waved)
        }
        return result!!
    }

    /** The page's pixels moved by the press: outside [Run.surface] and beyond the light's reach of the pressed shapes. */
    private fun pageMoved(
        name: String,
        press: String,
        closeAtRelease: Boolean = false,
        overlay: @Composable (close: Boolean) -> Unit,
    ): Pair<Run, Int> {
        val pressed = run(press, overlay = overlay, closeAtHold = closeAtRelease)
        val still = run(null, overlay = overlay, closeAtHold = closeAtRelease)
        assertTrue(pressed.pressed.isNotEmpty(), "$name: a shape is pressed")
        val reach = (FieldEngineConstants.LIGHT_RADIUS + 4).toFloat()
        val lit = pressed.pressed.map { Rect(it.left - reach, it.top - reach, it.right + reach, it.bottom + reach) }
        val s = pressed.surface
        val surface = Rect(s.left - 2, s.top - 2, s.right + 2, s.bottom + 2)
        var moved = 0
        var counted = 0
        // Closed, the dialog has faded out (overlay.fade, 150 ms) by the 8th frame after the release; from then on the
        // whole page is compared.
        val from = if (closeAtRelease) HOLD + 8 else 0
        for (k in from until pressed.frames.size) {
            val a = pressed.frames[k]
            val b = still.frames[k]
            for (y in 0 until a.height) {
                for (x in 0 until a.width) {
                    val at =
                        androidx.compose.ui.geometry
                            .Offset(x + 0.5f, y + 0.5f)
                    if (!closeAtRelease && surface.contains(at)) continue
                    if (lit.any { it.contains(at) }) continue
                    if (k == from) counted++
                    if (a.getRGB(x, y) != b.getRGB(x, y)) moved++
                }
            }
        }
        println(
            "$name: $moved px of the page moved by the press over ${pressed.frames.size} frames ($counted px compared)",
        )
        assertTrue(counted > 10_000, "$name: the page compared is not empty ($counted px)")
        return pressed to moved
    }

    private fun scrimmed(
        name: String,
        press: String,
        overlay: @Composable () -> Unit,
    ) {
        val (run, moved) = pageMoved(name, press) { overlay() }
        assertTrue(run.waved, "$name: the press in the overlay waves in its medium")
        assertEquals(0, moved, "$name: px of the page under the scrim moved by a press in the overlay")
    }

    @Test
    fun `a press in a dialog moves nothing of the page under its scrim`() =
        scrimmed("dialog", "Forget") {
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
    fun `a press in a bottom sheet moves nothing of the page under its scrim`() =
        scrimmed("bottom-sheet", "Share") {
            FieldBottomSheet(true, {}, Modifier.fillMaxSize()) {
                FieldSheetItem("Share", {})
                FieldSheetItem("Copy", {})
            }
        }

    @Test
    fun `a press in a modal side sheet moves nothing of the page under its scrim`() =
        scrimmed("side-sheet", "Row") { FieldModalSideSheet(true, {}, "Sheet") { FieldSheetItem("Row", {}) } }

    @Test
    fun `a press in a modal drawer moves nothing of the page under its scrim`() =
        scrimmed("drawer", "Sent") {
            val items = listOf(FieldNavItem("Inbox", FieldIcons.Close), FieldNavItem("Sent", FieldIcons.Close))
            FieldModalNavigationDrawer(true, {}, items, 0, {})
        }

    @Test
    fun `a dialog's wave leaves with it, not on the page it uncovers`() {
        // Released and closed at once: the dialog fades out over overlay.fade while its wave still rings.
        val (_, moved) =
            pageMoved("dialog-closed", "Forget", closeAtRelease = true) { close ->
                FieldDialog(
                    !close,
                    "Forget the network?",
                    "Forget",
                    {},
                    {},
                    text = "It will be forgotten.",
                    dismissLabel = "Cancel",
                )
            }
        assertEquals(0, moved, "px of the uncovered page moved by the gone dialog's wave")
    }

    @Test
    fun `a press on the snackbar's action still moves the page`() {
        val (run, moved) =
            pageMoved("snackbar", "Undo") {
                FieldSnackbar("Deleted", Modifier.offset(y = 500.dp).padding(horizontal = 16.dp), "Undo", {})
            }
        assertTrue(run.waved, "the snackbar's press waves")
        assertTrue(moved > 10_000, "px of the page moved by the snackbar's press: $moved")
    }

    @Test
    fun `an overlay's source lights the ground below it`() {
        // The snackbar's action held: the whole snackbar is a source, its light falling past its edge onto the ground.
        val o: @Composable (Boolean) -> Unit = {
            FieldSnackbar("Deleted", Modifier.offset(y = 500.dp).padding(horizontal = 16.dp), "Undo", {})
        }
        val held = run("Undo", frames = HOLD, overlay = o)
        val still = run(null, frames = HOLD, overlay = o)
        val s = held.surface
        val a = held.frames.last()
        val b = still.frames.last()
        var lit = 0
        // The ground between the snackbar's bottom edge and the window's, which no page block reaches (y ≥ 548).
        for (y in (s.bottom + 2).toInt() until a.height) {
            for (x in 0 until a.width) if (a.getRGB(x, y) != b.getRGB(x, y)) lit++
        }
        println("the ground below the snackbar: $lit px lit by its held action")
        assertTrue(lit > 1000, "px of the ground below the snackbar lit by its source: $lit")
    }

    /** The light's level 20 dp beside a selected block 80 × 40 at [alpha], and inside it. */
    private fun levels(alpha: Float): Pair<Float, Float> {
        var out: Pair<Float, Float>? = null
        runComposeUiTest {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(300.dp, 200.dp)) {
                        host = LocalFieldHost.current
                        Box(Modifier.offset(100.dp, 80.dp).size(80.dp, 40.dp).fieldShape(selected = 1f, alpha = alpha))
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            waitForIdle()
            val l = assertNotNull(host).light
            val q = FieldEngineConstants.LIGHT_STEP

            fun at(
                x: Double,
                y: Double,
            ) = l.level[(y / q).toInt() * l.lightWidth + (x / q).toInt()]
            out = at(140.0, 100.0) to at(200.0, 100.0)
        }
        return out!!
    }

    @Test
    fun `a source at half opacity lights half`() {
        val (inFull, besideFull) = levels(1f)
        val (inHalf, besideHalf) = levels(0.5f)
        println("the light's level: inside $inFull → $inHalf, 20 dp beside $besideFull → $besideHalf")
        assertTrue(besideFull > 0.1f, "the full source lights 20 dp beside it")
        assertTrue(abs(inHalf / inFull - 0.5f) < 1e-4f, "inside the source at half opacity: ${inHalf / inFull}")
        assertTrue(
            abs(besideHalf / besideFull - 0.5f) < 1e-4f,
            "beside the source at half opacity: ${besideHalf / besideFull}",
        )
    }

    private companion object {
        const val HOLD = 20
        const val FRAME_MS = 32L
    }
}
