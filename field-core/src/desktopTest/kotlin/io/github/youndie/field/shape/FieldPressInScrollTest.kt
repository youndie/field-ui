package io.github.youndie.field.shape

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldModalNavigationDrawer
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-93: a finger that starts a scroll on a control neither presses nor clicks it; a finger resting on it presses
 * after the tap timeout and clicks; a mouse presses at once. Through the real input path, reading the press the host
 * draws (the prims' `p`).
 */
@OptIn(ExperimentalTestApi::class)
class FieldPressInScrollTest {
    private fun cards(test: ComposeUiTest.(host: FieldHostState, clicks: () -> Int) -> Unit) =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var clicks = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(260.dp, 300.dp).testTag("host")) {
                        state = LocalFieldHost.current
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            for (i in 1..6) {
                                FieldCard("Card $i", Modifier.fillMaxWidth().testTag("card$i"), onClick = { clicks++ })
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(300)
            test(assertNotNull(state)) { clicks }
        }

    private fun FieldHostState.press(): Double = registered.maxOf { it.p ?: 0.0 }

    @Test
    fun `a finger dragged up from a card in a scroll shows no press and clicks nothing`() =
        cards { host, clicks ->
            onNodeWithTag("card2").performTouchInput { down(center) }
            val presses = mutableListOf(host.press())
            repeat(12) {
                mainClock.advanceTimeBy(16)
                onNodeWithTag("host").performTouchInput { moveBy(Offset(0f, -6f)) }
                presses += host.press()
            }
            onNodeWithTag("host").performTouchInput { up() }
            repeat(6) {
                mainClock.advanceTimeBy(16)
                presses += host.press()
            }
            assertTrue(presses.all { it == 0.0 }, "no press frame: $presses")
            assertEquals(0, clicks(), "the scroll clicks nothing")
            assertTrue(host.medium.live.isEmpty(), "and sends nothing to the medium")
        }

    @Test
    fun `a finger resting on a card in a scroll presses after the tap timeout and clicks`() =
        cards { host, clicks ->
            onNodeWithTag("card2").performTouchInput { down(center) }
            mainClock.advanceTimeBy(80)
            assertEquals(0.0, host.press(), "within the tap timeout the press waits")
            mainClock.advanceTimeBy(160)
            assertEquals(1.0, host.press(), "past it, the press shows")
            onNodeWithTag("card2").performTouchInput { up() }
            mainClock.advanceTimeBy(32)
            assertEquals(1, clicks())
        }

    @Test
    fun `a quick tap on a card in a scroll sends its held press at the lift and clicks`() =
        cards { host, clicks ->
            onNodeWithTag("card2").performTouchInput { down(center) }
            mainClock.advanceTimeBy(32)
            assertTrue(host.medium.live.isEmpty(), "within the tap timeout the press is held")
            onNodeWithTag("card2").performTouchInput { up() }
            mainClock.advanceTimeBy(32)
            assertEquals(1, clicks())
            assertEquals(
                listOf(1.0, -1.0),
                host.medium.live.map { it.sign },
                "the tap and its release reach the medium",
            )
        }

    @Test
    fun `a mouse press on a card in a scroll shows at once`() =
        cards { host, clicks ->
            onNodeWithTag("card2").performMouseInput {
                moveTo(center)
                press()
            }
            mainClock.advanceTimeBy(48)
            assertTrue(host.press() > 0.0, "pressed within 48 ms: ${host.press()}")
            onNodeWithTag("card2").performMouseInput { release() }
            mainClock.advanceTimeBy(32)
            assertEquals(1, clicks())
        }

    @Test
    fun `a finger drawn across the modal drawer past the slop lets the item go and picks nothing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val picked = mutableListOf<Int>()
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 500.dp).testTag("host")) {
                        state = LocalFieldHost.current
                        Box(Modifier.size(390.dp, 500.dp)) {
                            FieldModalNavigationDrawer(
                                true,
                                {},
                                listOf(
                                    FieldNavItem("Home", FieldIcons.Home),
                                    FieldNavItem("Search", FieldIcons.Search),
                                    FieldNavItem("Settings", FieldIcons.Tune),
                                ),
                                0,
                                { picked += it },
                            )
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            val host = assertNotNull(state)
            onNodeWithText("Settings").performTouchInput { down(Offset(width * 0.7f, centerY)) }
            val presses = mutableListOf<Double>()
            repeat(10) {
                mainClock.advanceTimeBy(16)
                onNodeWithTag("host").performTouchInput { moveBy(Offset(-14f, 0f)) }
                presses += host.press()
            }
            onNodeWithTag("host").performTouchInput { up() }
            mainClock.advanceTimeBy(64)
            assertEquals(emptyList(), picked, "the drag picks nothing")
            assertTrue(presses.any { it > 0.0 }, "outside a scroll the press shows at once: $presses")
            assertEquals(0.0, presses.last(), "and is let go past the slop: $presses")
        }
}
