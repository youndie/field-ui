package io.github.youndie.field.shape

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ExperimentalComposeRuntimeApi
import androidx.compose.runtime.RecomposeScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentComposer
import androidx.compose.runtime.tooling.CompositionObserver
import androidx.compose.runtime.tooling.ObservableComposition
import androidx.compose.runtime.tooling.setObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-111: a shape that moves — scrolled with its column — redraws its light pass and nothing else. Its place was a state
 * read in composition, and every shape on a scrolled page recomposed the component around it on every frame of the
 * scroll and re-recorded its body: a quarter of a scrolling frame in a browser.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeRuntimeApi::class)
class ScrollWithoutRecomposeTest {
    /** A lit switch fixed above a column of cards and switches that scrolls under it, the light breathing or not. */
    @Composable
    private fun Page(
        scroll: ScrollState,
        breathe: Boolean,
        onHost: (FieldHostState?) -> Unit = {},
    ) = FieldTheme(breathe = breathe) {
        FieldHost(Modifier.size(320.dp, 420.dp)) {
            onHost(LocalFieldHost.current)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.padding(16.dp)) { FieldSwitch(true, {}) }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                    // A selected card, a light source, with a plain card under it that takes its light, at uneven
                    // steps: a light pass read where a shape had been shows another part of the light.
                    repeat(6) { i ->
                        FieldCard(
                            Modifier.padding(start = (8 + i * 13).dp, top = (12 + i * 7).dp).size(200.dp, 40.dp),
                            selected = true,
                        ) {}
                        FieldCard(Modifier.padding(start = (8 + i * 13).dp, top = 4.dp).size(200.dp, 40.dp)) {}
                    }
                }
            }
        }
    }

    @Test
    fun `a scroll invalidates no composition`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val scroll = ScrollState(0)
            var counting = false
            var invalidated = 0
            val observer =
                object : CompositionObserver {
                    override fun onBeginComposition(composition: ObservableComposition) = Unit

                    override fun onScopeEnter(scope: RecomposeScope) = Unit

                    override fun onReadInScope(
                        scope: RecomposeScope,
                        value: Any,
                    ) = Unit

                    override fun onScopeExit(scope: RecomposeScope) = Unit

                    override fun onEndComposition(composition: ObservableComposition) = Unit

                    override fun onScopeInvalidated(
                        scope: RecomposeScope,
                        value: Any?,
                    ) {
                        if (counting) invalidated++
                    }

                    override fun onScopeDisposed(scope: RecomposeScope) = Unit
                }
            setContent {
                val composition = currentComposer.composition
                SideEffect { composition.setObserver(observer) }
                Page(scroll, breathe = false)
            }
            mainClock.advanceTimeBy(300)
            val records = FieldShapeStats.bodyRecords
            counting = true
            repeat(20) {
                kotlinx.coroutines.runBlocking { scroll.scrollBy(7 * density.density) }
                mainClock.advanceTimeByFrame()
            }
            counting = false
            assertEquals(0, invalidated, "scopes invalidated over 20 frames of a scroll")
            assertEquals(0, FieldShapeStats.bodyRecords - records, "bodies re-recorded over the scroll")
        }

    @Test
    fun `a moved shape's light pass reads the light where the shape stands now`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val scroll = ScrollState(0)
            var host: FieldHostState? = null
            setContent { Page(scroll, breathe = true) { host = it } }
            mainClock.advanceTimeBy(300)
            val passes = ArrayList<io.github.youndie.field.engine.FieldPrim>()
            FieldShapeStats.lightPasses = passes
            try {
                repeat(15) {
                    kotlinx.coroutines.runBlocking { scroll.scrollBy(10 * density.density) }
                    mainClock.advanceTimeByFrame()
                }
                mainClock.advanceTimeBy(300)
                passes.clear()
                // Breaths redraw every light pass over the still page.
                mainClock.advanceTimeBy(200)
            } finally {
                FieldShapeStats.lightPasses = null
            }
            val placed = checkNotNull(host).registered.map { it.x to it.y }.toSet()
            val plain = passes.filter { it.w == 200.0 && (it.s ?: 0.0) < 0.5 }
            check(plain.isNotEmpty()) { "the plain cards' light passes ran" }
            val off = plain.filter { (it.x to it.y) !in placed }.map { it.y }.distinct()
            assertEquals(emptyList(), off, "light passes read where a card had been, y")
        }

    /**
     * The light still: a breathing light is ticked on the scroll's frames and on its own 50 ms elsewhere, and the two
     * pages breathe to slightly different moments (1228 pixels apart before this change too).
     */
    @Test
    fun `a scrolled page draws as the same page laid out there`() {
        for (breathe in listOf(false)) {
            fun shot(
                start: Int,
                by: Int,
            ) = run {
                var pixels: List<Int>? = null
                runComposeUiTest {
                    mainClock.autoAdvance = false
                    val scroll = ScrollState(0)
                    setContent { Page(scroll, breathe) }
                    mainClock.advanceTimeBy(300)
                    kotlinx.coroutines.runBlocking { scroll.scrollTo((start * density.density).toInt()) }
                    mainClock.advanceTimeBy(300)
                    // A finger's scroll, a frame at a time, then still; the page laid out there waits as long, so
                    // both breathe to the same moment.
                    repeat(SCROLL_FRAMES) {
                        if (by !=
                            0
                        ) {
                            kotlinx.coroutines.runBlocking { scroll.scrollBy(by / SCROLL_FRAMES * density.density) }
                        }
                        mainClock.advanceTimeByFrame()
                    }
                    mainClock.advanceTimeBy(300)
                    val img = onRoot().captureToImage()
                    val map = img.toPixelMap()
                    pixels = List(map.width * map.height) { map[it % map.width, it / map.width].hashCode() }
                }
                checkNotNull(pixels)
            }
            val scrolled = shot(start = 0, by = 150)
            val laidOut = shot(start = 150, by = 0)
            val off = scrolled.indices.count { scrolled[it] != laidOut[it] }
            assertEquals(0, off, "breathe=$breathe: pixels that differ from the page laid out at the same scroll")
        }
    }

    private companion object {
        const val SCROLL_FRAMES = 15
    }
}
