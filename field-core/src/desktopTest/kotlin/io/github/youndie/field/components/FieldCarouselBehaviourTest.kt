package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** B-27: items move through the keylines by finger, wheel and keyboard and settle on the nearest; a click acts. */
@OptIn(ExperimentalTestApi::class)
class FieldCarouselBehaviourTest {
    private val labels = List(6) { "Item $it" }

    @Test
    fun `the keylines are 200, 120, 80 and 56 wide, 8 apart, and a leaving item shrinks to 56`() {
        assertEquals(listOf(200f, 120f, 80f, 56f, 56f), (0..4).map { carouselWidth(it.toFloat()) })
        assertEquals(listOf(0f, 208f, 336f, 424f, 488f), (0..4).map { carouselStart(it.toFloat()) })
        assertEquals(56f, carouselWidth(-1f))
        assertEquals(128f, carouselWidth(-0.5f), "half-way out, half-way to 56")
        assertEquals(-64f, carouselStart(-1f))
        assertEquals(160f, carouselWidth(0.5f))
        assertEquals(104f, carouselStart(0.5f))
    }

    /** The items' shapes by place, the widest first: index → (x, width). */
    private fun items(host: FieldHostState): List<FieldPrim> =
        host.registered.filter { it.h == 120.0 }.sortedBy { it.x }

    @Test
    fun `a finger's drag moves the items through the keylines and the row settles on the nearest`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(480.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldCarousel(6, Modifier.width(480.dp).testTag("c"), label = { labels[it] })
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            assertEquals(listOf(200.0, 120.0, 80.0, 56.0), items(host).take(4).map { it.w })
            onNodeWithTag("c").performTouchInput {
                down(Offset(300f, 60f))
                repeat(30) { moveBy(Offset(-5f, 0f)) }
                up()
            }
            mainClock.advanceTimeBy(1000)
            // Dragged 150 of 208, past half an item: item 1 now at the start, 200 wide; item 0 gone past the edge.
            assertEquals(listOf(200.0, 120.0, 80.0, 56.0), items(host).map { it.w })
            onNodeWithContentDescription("Item 0").assertDoesNotExist()
            onNodeWithContentDescription("Item 4").assertExists()
        }

    @Test
    fun `a mouse drag moves it as a finger does, and a short one settles back (B-61)`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var clicked = -1
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(480.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldCarousel(
                            6,
                            Modifier.width(480.dp).testTag("c"),
                            label = { labels[it] },
                            onClick = { clicked = it },
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun drag(by: Float) =
                onNodeWithTag("c").performMouseInput {
                    moveTo(Offset(300f, 60f))
                    press()
                    repeat(30) { moveBy(Offset(by / 30, 0f)) }
                    release()
                }
            // 60 of 208, under half an item: back where it was, item 0 still at the start.
            drag(-60f)
            mainClock.advanceTimeBy(1000)
            assertEquals(listOf(200.0, 120.0, 80.0, 56.0), items(host).take(4).map { it.w })
            onNodeWithContentDescription("Item 0").assertExists()
            assertEquals(-1, clicked, "a drag is not a click")
            // 150 of 208, past half: item 1 at the start, item 0 gone past the edge.
            drag(-150f)
            mainClock.advanceTimeBy(1000)
            assertEquals(listOf(200.0, 120.0, 80.0, 56.0), items(host).map { it.w })
            onNodeWithContentDescription("Item 0").assertIsNotDisplayed()
            onNodeWithContentDescription("Item 4").assertExists()
        }

    @Test
    fun `a wheel moves it, the arrows bring an item to the start, and a click acts`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var clicked = -1
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(480.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldCarousel(6, Modifier.width(480.dp).testTag("c"), label = { labels[it] }, onClick = {
                            clicked =
                                it
                        })
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            onNodeWithContentDescription("Item 1").performClick()
            mainClock.advanceTimeBy(400)
            assertEquals(1, clicked)
            assertEquals(208.0, items(host).single { it.w == 120.0 }.x, 0.5, "a click leaves the row where it is")
            // Tab enters the row on the item at the start; the arrows move the focus to item 2, which comes to the
            // start (the designer's 33).
            onRoot().performKeyInput { pressKey(Key.Tab) }
            repeat(2) {
                mainClock.advanceTimeBy(100)
                onRoot().performKeyInput { pressKey(Key.DirectionRight) }
            }
            mainClock.advanceTimeBy(400)
            assertEquals(0.0, items(host).single { it.w == 200.0 }.x, 0.5)
            // Item 2 at the start: two items have left; item 1 stays past the edge, unseen, for the reader (B-89).
            onNodeWithContentDescription("Item 1").assertIsNotDisplayed()
            onNodeWithContentDescription("Item 5").assertExists()
            onNodeWithTag("c").performMouseInput { scroll(-400f, ScrollWheel.Horizontal) }
            mainClock.advanceTimeBy(1000)
            assertEquals(0.0, items(host).single { it.w == 200.0 }.x, 0.5, "settled on an item")
            onNodeWithContentDescription("Item 1").assertExists()
        }
}
