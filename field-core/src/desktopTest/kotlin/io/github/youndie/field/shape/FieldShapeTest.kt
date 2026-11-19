package io.github.youndie.field.shape

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.goldens.LAYER_GOLDENS
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldAccent
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-10: the field's primitives, still against the Principles page and moving with the medium. */
@OptIn(ExperimentalTestApi::class)
class FieldShapeTest {
    private val names =
        listOf("Block", "Source", "Disabled", "Line", "Rect", "Capsule", "Circle", "SwitchOff", "SwitchOn")

    /** A crop's shapes as the kit draws them: the kind codes are the reference script's. */
    @Composable
    private fun Crop(stem: String) {
        val ref = DesignParity.reference(stem)
        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
            for (s in ref["shapes"]!!.jsonArray) {
                val o = s.jsonObject
                val x = o["x"]!!.jsonPrimitive.double
                val y = o["y"]!!.jsonPrimitive.double
                val w = o["w"]!!.jsonPrimitive.double
                val h = o["h"]!!.jsonPrimitive.double
                val r = o["r"]!!.jsonPrimitive.double
                val at = Modifier.offset(x.dp, y.dp).size(w.dp, h.dp)
                when (o["kind"]!!.jsonPrimitive.content) {
                    "n" -> Box(at.fieldShape(radius = r.dp))
                    "n-selected" -> Box(at.fieldShape(radius = r.dp, selected = 1f))
                    "x" -> Box(at.fieldShape(FieldShapeKind.Disabled, radius = r.dp))
                    "a" -> Box(at.fieldShape(FieldShapeKind.Accent, radius = r.dp))
                    "a-off" -> Box(at.fieldShape(FieldShapeKind.Accent, radius = r.dp, color = FieldTheme.colors.line))
                    "a-on" -> Box(at.fieldShape(FieldShapeKind.Accent, radius = r.dp))
                }
            }
        }
    }

    @Test
    fun `every primitive matches the Principles page still, in both themes`() {
        val results =
            names.flatMap { name ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    val stem = "Prim_${name}_$mode"
                    DesignParity.compare(stem) { FieldTheme(mode) { Crop(stem) } }
                }
            }
        results.forEach { println("primitive $it") }
        for (r in results) {
            // A known difference is held at its measured size, so a change toward the page shows up too.
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        3
                    },
                "$r against its measured $known px",
            )
        }
    }

    @Test
    fun `a block's edge and fill are the colours the engine's layer paints, by kind, selection and press`() {
        assertEquals(144, LAYER_GOLDENS.size)
        for (g in LAYER_GOLDENS) {
            val mode = if (g.dark) FieldMode.Dark else FieldMode.Light
            val paints = FieldPaints.of(FieldColors.of(mode, FieldAccent.Violet), mode)
            val prim = FieldPrim(g.kind, 10.0, 10.0, 100.0, 40.0, 2.0, s = g.s, p = g.p)
            val (fill, edge) = blockColours(prim, paints, g.reducedMotion)
            val tag = "$mode ${g.kind} s ${g.s} p ${g.p}${if (g.reducedMotion) " reduced" else ""}"
            assertEquals(g.edge, edge.rounded().joinToString(",", "rgb(", ")"), "$tag: edge")
            assertEquals(g.fill, fill.rounded().joinToString(",", "rgb(", ")"), "$tag: fill")
        }
    }

    @Test
    fun `under a wave the drawn contour is the engine's polyline`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme {
                        androidx.compose.foundation.layout.Column {
                            FieldHost(
                                Modifier.size(390.dp, 300.dp).background(FieldTheme.colors.ground).testTag("host"),
                            ) {
                                state = LocalFieldHost.current
                                Box(Modifier.offset(16.dp, 100.dp).size(114.dp, 56.dp).fieldShape())
                                Box(Modifier.offset(138.dp, 100.dp).size(114.dp, 56.dp).fieldShape())
                            }
                            // The engine's drawing of the same primitives straight from the host's state, beside it.
                            val paints = FieldPaints.of(FieldTheme.colors, FieldTheme.mode)
                            androidx.compose.foundation.Canvas(
                                Modifier.size(390.dp, 300.dp).background(FieldTheme.colors.ground).testTag("engine"),
                            ) {
                                val host = state ?: return@Canvas
                                host.waveFrame.longValue
                                for (p in host.registered) {
                                    translate(p.x.toFloat(), p.y.toFloat()) { drawFieldShape(p, host, paints, false) }
                                }
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeByFrame()
            waitForIdle()
            val still = onNodeWithTag("host").captureToImage().toPixelMap()
            val host = assertNotNull(state)
            val (a, _) = host.registered.toList()
            host.emit(FieldEvent.Tap, a.x + a.w / 2, a.y + a.h / 2)
            mainClock.advanceTimeBy(120)
            waitForIdle()
            assertTrue(host.medium.waving)
            val moving = onNodeWithTag("host").captureToImage().toPixelMap()
            val expected = onNodeWithTag("engine").captureToImage().toPixelMap()
            var moved = 0
            var differ = 0
            for (y in 90 until 166) {
                for (x in 128 until 262) {
                    if (still[x, y] != moving[x, y]) moved++
                    if (moving[x, y] != expected[x, y]) differ++
                }
            }
            assertTrue(moved > 50, "the neighbour's drawing moved: $moved px")
            assertEquals(0, differ, "the kit draws the engine's polyline")
        }

    @Test
    fun `a press squashes the drawing by field press and leaves the layout alone`() =
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme {
                        Box(Modifier.size(140.dp, 80.dp).background(FieldTheme.colors.ground).testTag("frame")) {
                            Box(
                                Modifier
                                    .offset(
                                        10.dp,
                                        10.dp,
                                    ).size(120.dp, 48.dp)
                                    .fieldShape(pressed = 1f)
                                    .testTag("shape"),
                            )
                        }
                    }
                }
            }
            onNodeWithTag("shape").assertWidthIsEqualTo(120.dp).assertHeightIsEqualTo(48.dp)
            val img = onNodeWithTag("frame").captureToImage().toPixelMap()
            val ground = img[2, 2]
            val row = 34
            val left = (0 until 140).first { img[it, row] != ground }
            val right = (139 downTo 0).first { img[it, row] != ground }
            assertEquals(12, left, "the edge starts field.press inside the bounds")
            assertEquals(127, right)
        }

    private companion object {
        /**
         * Pixels apart against the page, measured 2026-11-20, each with its cause; everything else is 0 px.
         *
         * - Disabled (research §1.4 X6): the engine draws a disabled block's edge as the line mixed 40 % over the
         *   ground and its fill as the surface mixed 50 %; the Principles page, the edge in `color.disabled` and the
         *   fill in the surface. The engine wins (D4).
         * - Circle, capsule, the source's two corners and the switch's knob: the sheets trace an arc as a polyline
         *   on a 0.25 dp lattice, up to 0.12 dp from the true arc (research §1.13); the kit draws the arc. The
         *   pixels apart are single anti-aliased edge pixels.
         */
        val KNOWN =
            mapOf(
                "Prim_Disabled_Dark" to 652,
                "Prim_Disabled_Light" to 330,
                "Prim_Circle_Dark" to 9,
                "Prim_Circle_Light" to 46,
                "Prim_Capsule_Dark" to 18,
                "Prim_Capsule_Light" to 58,
                "Prim_Source_Dark" to 2,
                "Prim_Source_Light" to 2,
                "Prim_SwitchOn_Dark" to 1,
                "Prim_SwitchOn_Light" to 1,
            )
    }
}
