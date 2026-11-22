package io.github.youndie.field.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-46: the thumb's length and place follow the content, it widens under a mouse, a drag scrolls, the track pages. */
@OptIn(ExperimentalTestApi::class)
class FieldScrollbarBehaviourTest {
    private var line = Color.Unspecified
    private var accent = Color.Unspecified
    private var ground = Color.Unspecified

    private fun Color.near(o: Color) =
        abs(red - o.red) < 0.03f && abs(green - o.green) < 0.03f && abs(blue - o.blue) < 0.03f

    /** The rows of the bar's column [x] in [c]'s colour. */
    private fun androidx.compose.ui.test.ComposeUiTest.rows(
        x: Int,
        c: Color,
    ): List<Int> {
        val map = onNodeWithTag("bar").captureToImage().toPixelMap()
        return (0 until map.height).filter { map[x, it].near(c) }
    }

    private fun content(
        scroll: ScrollState,
        contentHeight: Int = 1000,
    ): @androidx.compose.runtime.Composable () -> Unit = content(scroll) { contentHeight }

    private fun content(
        scroll: ScrollState,
        contentHeight: () -> Int,
    ): @androidx.compose.runtime.Composable () -> Unit =
        {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                FieldTheme {
                    line = FieldTheme.colors.line
                    accent = FieldTheme.colors.accent
                    ground = FieldTheme.colors.ground
                    Row(Modifier.size(300.dp, 200.dp)) {
                        Column(Modifier.width(200.dp).fillMaxHeight().verticalScroll(scroll)) {
                            Box(Modifier.height(contentHeight().dp))
                        }
                        FieldVerticalScrollbar(scroll, Modifier.testTag("bar"))
                    }
                }
            }
        }

    @Test
    fun `the thumb is the share that shows, where it shows, 4 wide at rest and 8 under a mouse`() =
        runComposeUiTest {
            val scroll = ScrollState(0)
            setContent(content(scroll))
            waitForIdle()
            assertEquals(8, onNodeWithTag("bar").fetchSemanticsNode().size.width, "8 dp wide")
            assertEquals((0 until 40).toList(), rows(1, line), "200 of 1000: 40 of 200, at the top")
            assertTrue(rows(6, line).isEmpty(), "4 wide at rest")
            mainClock.autoAdvance = true
            kotlinx.coroutines.runBlocking { scroll.scrollTo(400) }
            waitForIdle()
            assertEquals((80 until 120).toList(), rows(1, line), "400 of 800: half the room of 160")
            onNodeWithTag("bar").performMouseInput { moveTo(Offset(4f, 100f)) }
            waitForIdle()
            assertEquals((80 until 120).toList(), rows(6, line), "8 wide under a mouse")
        }

    @Test
    fun `dragging the thumb scrolls, accent while grabbed, and a press beside it pages`() =
        runComposeUiTest {
            val scroll = ScrollState(0)
            setContent(content(scroll))
            waitForIdle()
            onNodeWithTag("bar").performTouchInput {
                down(Offset(4f, 20f))
                moveBy(Offset(0f, 20f))
                moveBy(Offset(0f, 40f))
            }
            waitForIdle()
            assertTrue(rows(1, accent).isNotEmpty(), "the accent while grabbed")
            // 8 wide while grabbed, though a finger, not a mouse, holds it (the owner, B-58 #26; B-73).
            assertTrue(rows(6, accent).isNotEmpty(), "8 wide while grabbed")
            onNodeWithTag("bar").performTouchInput { up() }
            waitForIdle()
            // Pressed on the thumb, the whole 60 counts (B-89): 60 of the room's 160 is 300 of 800.
            assertEquals(300, scroll.value)
            assertTrue(rows(1, accent).isEmpty(), "let go, the line again")
            val before = scroll.value
            onNodeWithTag("bar").performTouchInput { click(Offset(4f, 195f)) }
            waitForIdle()
            assertEquals(before + 200, scroll.value, "a page towards the press")
            onNodeWithTag("bar").performTouchInput { click(Offset(4f, 2f)) }
            waitForIdle()
            assertEquals(before, scroll.value, "and back")
        }

    @Test
    fun `nothing shows while the content fits`() =
        runComposeUiTest {
            val scroll = ScrollState(0)
            setContent(content(scroll, contentHeight = 150))
            waitForIdle()
            assertTrue(rows(1, line).isEmpty())
        }

    @Test
    fun `a lazy column's thumb follows its items`() =
        runComposeUiTest {
            val list = LazyListState()
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    FieldTheme {
                        line = FieldTheme.colors.line
                        Row(Modifier.size(300.dp, 200.dp)) {
                            LazyColumn(Modifier.width(200.dp).fillMaxHeight(), state = list) {
                                items(50) { Box(Modifier.height(40.dp)) }
                            }
                            FieldVerticalScrollbar(list, Modifier.testTag("bar"))
                        }
                    }
                }
            }
            waitForIdle()
            assertEquals((0 until 24).toList(), rows(1, line), "200 of 2000 is 20: the least, 24")
            kotlinx.coroutines.runBlocking { list.scrollToItem(10, 20) }
            waitForIdle()
            // 420 of 1800 scrolled, of a room of 176.
            assertEquals((41 until 65).toList(), rows(1, line), "an item's own offset counts")
            kotlinx.coroutines.runBlocking { list.scrollToItem(45) }
            waitForIdle()
            assertEquals((176 until 200).toList(), rows(1, line), "at the end")
        }

    @Test
    fun `grabbed, the thumb is a light source`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(100.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        ScrollbarThumb(false, true, Modifier, 100.dp)
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)
            assertEquals(1.0, host.registered.single { it.k == "a" }.e, "an emitting accent")
        }

    /** B-89 F-divider-scrollbar-02: the slop no longer slips the thumb from under a finger, and a press is a grab. */
    @Test
    fun `a press on the thumb grabs it, and the thumb stays under the finger as it drags`() =
        runComposeUiTest {
            val scroll = ScrollState(0)
            setContent(content(scroll))
            waitForIdle()
            onNodeWithTag("bar").performTouchInput { down(Offset(4f, 20f)) }
            waitForIdle()
            assertTrue(rows(6, accent).isNotEmpty(), "held still, grabbed: 8 of the accent")
            onNodeWithTag("bar").performTouchInput {
                repeat(10) { moveBy(Offset(0f, 3f)) }
            }
            waitForIdle()
            // 30 of the room's 160 is 150 of 800: the thumb moved as far as the finger, the slop included.
            assertEquals(150, scroll.value, "the thumb under the finger")
            assertEquals((30 until 70).toList(), rows(1, accent), "40 long, 30 down")
            onNodeWithTag("bar").performTouchInput { up() }
            waitForIdle()
            assertTrue(rows(1, accent).isEmpty(), "let go")
        }

    /** B-89 F-divider-scrollbar-03: the wheel over the bar scrolls what the bar shows. */
    @Test
    fun `the wheel over the bar scrolls the content`() =
        runComposeUiTest {
            val scroll = ScrollState(0)
            setContent(content(scroll))
            waitForIdle()
            onNodeWithTag("bar").performMouseInput {
                moveTo(Offset(4f, 150f))
                scroll(3f)
            }
            waitForIdle()
            assertTrue(scroll.value > 0, "scrolled by the wheel: ${scroll.value}")
            val after = scroll.value
            onNodeWithTag("bar").performMouseInput { scroll(-3f) }
            waitForIdle()
            assertTrue(scroll.value < after, "and back: ${scroll.value}")
        }

    /**
     * B-89 F-divider-scrollbar-04: the thumb is laid out from the content's size of the same frame. Composed from it,
     * it stood a frame behind: the content shrunk at its end, or come to fit, under the old thumb.
     */
    @Test
    fun `a content that changes its size moves the thumb in the same frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val scroll = ScrollState(0)
            var h by androidx.compose.runtime.mutableIntStateOf(1000)
            setContent(content(scroll) { h })
            mainClock.advanceTimeBy(100)
            kotlinx.coroutines.runBlocking { scroll.scrollTo(800) }
            mainClock.advanceTimeBy(100)
            assertEquals((160 until 200).toList(), rows(1, line), "40 at the end")
            h = 600
            mainClock.advanceTimeByFrame()
            assertEquals(400, scroll.maxValue, "the content's new size, this frame")
            // 200 of 600: 67 long, at the end.
            assertEquals((133 until 200).toList(), rows(1, line), "the thumb of the same frame")
            h = 150
            mainClock.advanceTimeByFrame()
            assertEquals(0, scroll.maxValue, "fits, this frame")
            assertTrue(rows(1, line).isEmpty(), "and no thumb in it")
            h = 1000
            mainClock.advanceTimeByFrame()
            assertEquals(800, scroll.maxValue, "grown, this frame")
            assertEquals((0 until 40).toList(), rows(1, line), "the thumb with it")
        }
}
