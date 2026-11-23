package io.github.youndie.field.host

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-110: a source of light emits only through the part of it its ancestors leave on screen. On the sample's Selection
 * page scrolled by a finger, a lit switch gone up under the header still glowed through the header: the scrolling
 * column clipped the switch, and the host's light, drawn for the whole window, did not know.
 *
 * The scene: a 100 dp header that does not scroll, and under it a column that does, holding one lit switch.
 */
@OptIn(ExperimentalTestApi::class)
class ClippedSourceTest {
    private class Scene(
        val host: FieldHostState,
        val scroll: ScrollState,
    ) {
        /** The light's level before the cloud mask at a point of the host, dp: the sources' falloff alone. */
        fun level(
            x: Double,
            y: Double,
        ): Float {
            val q = FieldEngineConstants.LIGHT_STEP
            val l = host.light
            return l.level[(y / q).toInt() * l.lightWidth + (x / q).toInt()]
        }

        /** The switch's lit block, as the host holds it. */
        fun source(): FieldPrim =
            host.registered.filter { (it.e ?: maxOf(it.s ?: 0.0, it.p ?: 0.0)) > 0.5 }.minBy { it.y }
    }

    private fun scene(
        test: androidx.compose.ui.test.ComposeUiTest,
        breathe: Boolean,
    ): Scene {
        val scroll = ScrollState(0)
        var host: FieldHostState? = null
        test.setContent {
            FieldTheme(breathe = breathe) {
                FieldHost(Modifier.size(300.dp, 400.dp)) {
                    host = LocalFieldHost.current
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().height(HEADER.dp))
                        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                            Box(Modifier.height(ABOVE.dp))
                            Box { FieldSwitch(true, {}) }
                            Box(Modifier.height(1000.dp))
                        }
                    }
                }
            }
        }
        test.mainClock.advanceTimeBy(300)
        return Scene(assertNotNull(host), scroll)
    }

    @Test
    fun `a source scrolled wholly under the header lights nothing`() {
        for (breathe in listOf(true, false)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                val s = scene(this, breathe)
                val src = s.source()
                val lit = s.level(src.x + src.w / 2, src.y + src.h / 2)
                assertTrue(lit > 0.5f, "breathe=$breathe: the switch lights its place before the scroll ($lit)")

                // The switch 120 dp up: its lit block, from about 150 to about 30, all of it above the column's top at 100.
                kotlinx.coroutines.runBlocking { s.scroll.scrollTo((120 * density.density).toInt()) }
                mainClock.advanceTimeBy(64)
                val moved = s.source()
                val under = s.level(moved.x + moved.w / 2, moved.y + moved.h / 2)
                val most =
                    s.host.light.level
                        .max()
                println(
                    "breathe=$breathe: under the header ${"%.3f".format(under)}, brightest cell ${"%.3f".format(most)}",
                )
                assertTrue(most < 0.01f, "breathe=$breathe: a clipped source lights nothing, the brightest cell $most")
            }
        }
    }

    @Test
    fun `a source half under the header lights from its visible half`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val s = scene(this, breathe = false)
            val before = s.source()
            val h = before.h
            // The lit block's top `h / 2` above the column's top: its lower half shows.
            val by = before.y - (HEADER - h / 2)
            kotlinx.coroutines.runBlocking { s.scroll.scrollTo((by * density.density).toInt()) }
            mainClock.advanceTimeBy(64)
            val src = s.source()
            val cx = src.x + src.w / 2
            val shown = s.level(cx, HEADER + h / 4)
            val hidden = s.level(cx, HEADER - h / 4)
            println(
                "half: shown ${"%.3f".format(shown)}, hidden ${"%.3f".format(hidden)} (source ${src.y}..${src.y + h})",
            )
            assertTrue(shown > 0.5f, "the visible half emits ($shown)")
            // Inside an unclipped source the level is flat; clipped, the hidden half only takes the falloff from the edge.
            assertTrue(
                hidden < 0.9f * shown,
                "the hidden half only takes the visible half's falloff ($hidden vs $shown)",
            )
        }

    private companion object {
        const val HEADER = 100.0
        const val ABOVE = 50.0
    }
}
