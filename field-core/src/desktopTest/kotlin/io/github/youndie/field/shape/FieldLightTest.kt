package io.github.youndie.field.shape

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.paintField
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.goldens.SCENE_PRIMS
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-11: the light as the kit draws it, against the engine's own paint of the same field. */
@OptIn(ExperimentalTestApi::class)
class FieldLightTest {
    private val kinds =
        mapOf(
            "n" to FieldShapeKind.Block,
            "o" to FieldShapeKind.Ground,
            "x" to FieldShapeKind.Disabled,
            "g" to FieldShapeKind.Plain,
            "l" to FieldShapeKind.Line,
            "a" to FieldShapeKind.Accent,
            "h" to FieldShapeKind.AccentHalf,
            "v" to FieldShapeKind.Divider,
        )

    /** The prototype's scene as components: every primitive of a kind the kit draws, at its place. */
    @androidx.compose.runtime.Composable
    private fun Scene(prims: List<FieldPrim>) {
        val colors = FieldTheme.colors
        for (p in prims) {
            val kind = kinds[p.k] ?: continue
            Box(
                Modifier.offset(p.x.dp, p.y.dp).size(p.w.dp, p.h.dp).fieldShape(
                    kind = kind,
                    radius = p.r.dp,
                    selected = (p.s ?: 0.0).toFloat(),
                    pressed = (p.p ?: 0.0).toFloat(),
                    emission = p.e?.toFloat(),
                    alpha = (p.al ?: 1.0).toFloat(),
                    outset = (p.o ?: 0.0).dp,
                    followsMedium = p.med != 0.0,
                    color =
                        p.col?.let {
                            androidx.compose.ui.graphics
                                .Color(it.r.toInt(), it.g.toInt(), it.b.toInt())
                        },
                    edgeColor =
                        p.ecol?.let {
                            androidx.compose.ui.graphics.Color(
                                it.r.toInt(),
                                it.g.toInt(),
                                it.b.toInt(),
                            )
                        },
                ),
            )
        }
        colors.ground
    }

    @Test
    fun `the prototype's scene drawn by its components is the engine's paint, light included`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme {
                        Row {
                            FieldHost(
                                Modifier.size(390.dp, 844.dp).background(FieldTheme.colors.ground).testTag("kit"),
                            ) {
                                state = LocalFieldHost.current
                                Scene(SCENE_PRIMS)
                            }
                            val paints = FieldPaints.of(FieldTheme.colors, FieldTheme.mode)
                            Canvas(Modifier.size(390.dp, 844.dp).testTag("engine")) {
                                val host = state ?: return@Canvas
                                host.lightFrame.longValue
                                host.waveFrame.longValue
                                val images = host.images ?: return@Canvas
                                paintField(host.registered.toList(), host.medium, host.light, images, paints)
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(1500)
            waitForIdle()
            val host = assertNotNull(state)
            assertTrue(host.light.lit, "the scene's sources light it")
            val kit = onNodeWithTag("kit").captureToImage().toPixelMap()
            val engine = onNodeWithTag("engine").captureToImage().toPixelMap()
            var differ = 0
            // The test window shows the top of the scene; both captures are cut to what it shows.
            for (y in 0 until minOf(kit.height, engine.height)) {
                for (x in 0 until 390) {
                    val a = kit[x, y]
                    val b = engine[x, y]
                    val m =
                        maxOf(
                            kotlin.math.abs(a.red - b.red),
                            kotlin.math.abs(a.green - b.green),
                            kotlin.math.abs(a.blue - b.blue),
                        ) *
                            255
                    if (m > 16) differ++
                }
            }
            println("light: the kit's scene and the engine's paint are $differ px apart")
            assertTrue(
                kotlin.math.abs(differ - KNOWN_APART) <= 3,
                "$differ px apart, measured $KNOWN_APART at the ends of radius-1 lines",
            )
        }

    @Test
    fun `under reduced motion the mask stands still, otherwise it breathes`() {
        fun alphaOverASecond(reduced: Boolean): Pair<ByteArray, ByteArray> {
            var first = ByteArray(0)
            var second = ByteArray(0)
            runComposeUiTest {
                mainClock.autoAdvance = false
                var state: FieldHostState? = null
                setContent {
                    FieldTheme(reducedMotion = reduced) {
                        FieldHost(Modifier.size(390.dp, 300.dp)) {
                            state = LocalFieldHost.current
                            Box(Modifier.offset(100.dp, 100.dp).size(120.dp, 48.dp).fieldShape(selected = 1f))
                        }
                    }
                }
                mainClock.advanceTimeBy(200)
                waitForIdle()
                first = assertNotNull(state).light.alpha.copyOf()
                mainClock.advanceTimeBy(1000)
                waitForIdle()
                second = state!!.light.alpha.copyOf()
            }
            return first to second
        }
        val (a, b) = alphaOverASecond(reduced = true)
        assertTrue(a.any { it != 0.toByte() }, "the source lights under reduced motion too")
        assertTrue(a.contentEquals(b), "the mask stood still")
        val (c, d) = alphaOverASecond(reduced = false)
        assertFalse(c.contentEquals(d), "the mask breathed")
    }

    @Test
    fun `a breath redraws the light and never re-records a shape's body`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 300.dp)) {
                        state = LocalFieldHost.current
                        Box(Modifier.offset(16.dp, 100.dp).size(120.dp, 48.dp).fieldShape(selected = 1f))
                        Box(Modifier.offset(150.dp, 100.dp).size(120.dp, 48.dp).fieldShape())
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            waitForIdle()
            val host = assertNotNull(state)
            val records = FieldShapeStats.bodyRecords
            val frames = host.lightFrame.longValue
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            assertTrue(
                host.lightFrame.longValue - frames >= 10,
                "the light ticked ${host.lightFrame.longValue - frames} times",
            )
            assertEquals(records, FieldShapeStats.bodyRecords, "bodies re-recorded during a second of breathing")
        }

    private companion object {
        /**
         * Measured 2026-11-20, all at the rounded ends of lines and bars of radius 1 (x 16 and 373 on every rule,
         * the select bar's ends, the slider's ends): still, the kit draws a true arc, as the static sheets trace it
         * (B-10), where the engine draws its polyline even at rest, whose corner at radius 1 is a single cut. The
         * light, its shares and the paint order agree everywhere else.
         */
        const val KNOWN_APART = 30
    }
}
