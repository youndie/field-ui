package io.github.youndie.field.host

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * B-85: a source of light scrolled with its column moves its light on the next frame. The shapes learnt their place from
 * `onPlaced`, which a scroll does not call on a column's descendants: the host kept the light where the source had been
 * until something else laid them out again, a second or more in the sample.
 */
@OptIn(ExperimentalTestApi::class)
class LightFollowsScrollTest {
    @Test
    fun `a scrolled source's prim moves with it on the next frame`() {
        for (breathe in listOf(true, false)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                val scroll = ScrollState(0)
                var host: FieldHostState? = null
                setContent {
                    FieldTheme(breathe = breathe) {
                        FieldHost(Modifier.size(300.dp, 300.dp)) {
                            host = LocalFieldHost.current
                            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                                Box(Modifier.height(100.dp))
                                Box { FieldSwitch(true, {}) }
                                Box(Modifier.height(1000.dp))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(200)
                val h = assertNotNull(host)

                // The switch's lit block: its y in the host, dp.
                fun lit() = h.registered.filter { (it.e ?: maxOf(it.s ?: 0.0, it.p ?: 0.0)) > 0.5 }.minOf { it.y }
                val before = lit()
                kotlinx.coroutines.runBlocking { scroll.scrollTo((60 * density.density).toInt()) }
                mainClock.advanceTimeBy(32)
                assertEquals(before - 60, lit(), 1.0, "breathe=$breathe: the source moved up with the column")
            }
        }
    }

    @Test
    fun `a scrolled source's light moves with it within a frame or two`() {
        for (breathe in listOf(true, false)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                val scroll = ScrollState(0)
                var host: FieldHostState? = null
                setContent {
                    FieldTheme(breathe = breathe) {
                        FieldHost(Modifier.size(300.dp, 400.dp)) {
                            host = LocalFieldHost.current
                            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                                Box(Modifier.height(200.dp))
                                Box { FieldSwitch(true, {}) }
                                Box(Modifier.height(1000.dp))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(300)
                val h = assertNotNull(host)
                val src = h.registered.filter { (it.e ?: maxOf(it.s ?: 0.0, it.p ?: 0.0)) > 0.5 }.minBy { it.y }

                // The light's level at a point of the host, dp.
                fun at(
                    x: Double,
                    y: Double,
                ): Float {
                    val q = io.github.youndie.field.engine.FieldEngineConstants.LIGHT_STEP
                    val l = h.light
                    return l.level[(y / q).toInt() * l.lightWidth + (x / q).toInt()]
                }
                val cx = src.x + src.w / 2
                val oldY = src.y + src.h / 2
                val litBefore = at(cx, oldY)
                kotlinx.coroutines.runBlocking { scroll.scrollTo((120 * density.density).toInt()) }
                mainClock.advanceTimeBy(48)
                val newY = oldY - 120
                println(
                    "light breathe=$breathe: before ${"%.3f".format(
                        litBefore,
                    )} at old ${"%.3f".format(at(cx, oldY))} new ${"%.3f".format(at(cx, newY))}",
                )
                kotlin.test.assertTrue(
                    at(cx, newY) > 0.5f * litBefore,
                    "breathe=$breathe: the light at the source's new place",
                )
                kotlin.test.assertTrue(at(cx, oldY) < 0.1f * litBefore, "breathe=$breathe: and gone from its old place")
            }
        }
    }

    @Test
    fun `a nested source follows a wheel scroll on every frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val scroll = ScrollState(0)
            var host: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(400.dp, 400.dp)) {
                        host = LocalFieldHost.current
                        Box(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag("page")) {
                                Box(Modifier.height(200.dp))
                                Column {
                                    androidx.compose.foundation.layout.Row {
                                        Box(Modifier.size(40.dp))
                                        Box(Modifier.testTag("sw")) { FieldSwitch(true, {}) }
                                    }
                                }
                                Box(Modifier.height(1500.dp))
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(300)
            val h = assertNotNull(host)

            // The switch's lit block in the host, and its target's top, dp: the block stands inside its 48 dp target.
            fun pair(): Pair<Double, Double> {
                val actual = onNodeWithTag("sw").fetchSemanticsNode().positionInRoot.y / density.density
                val lit = h.registered.filter { (it.e ?: maxOf(it.s ?: 0.0, it.p ?: 0.0)) > 0.5 }
                return (lit.minByOrNull { kotlin.math.abs(it.y - actual) }?.y ?: Double.NaN) to actual.toDouble()
            }
            val offset = pair().let { it.first - it.second }
            onNodeWithTag("page").performMouseInput { scroll(6f) }
            val late = mutableListOf<String>()
            repeat(40) { i ->
                mainClock.advanceTimeBy(16)
                val (prim, actual) = pair()
                // The prim lagged its node by a frame or two of the scroll's travel (B-85).
                if (kotlin.math.abs(prim - actual - offset) > 1.0) late += "frame $i: prim $prim, node $actual"
            }
            println("nested scroll late frames: $late")
            kotlin.test.assertTrue(late.isEmpty(), late.joinToString())
        }
}
