package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-15: what a consumer does to the button — its sizes, its loading, a label too long for it. */
@OptIn(ExperimentalTestApi::class)
class FieldButtonBehaviourTest {
    @Test
    fun `the touch target is 48 dp around a 44 dp shape, 88 wide at least`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldButton("OK", {}, Modifier.testTag("b"))
                    FieldIconButton(FieldIcons.Add, "Add", {}, Modifier.offset(0.dp, 100.dp).testTag("i"))
                }
            }
            onNodeWithTag("b").assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(88.dp)
            onNodeWithTag("i").assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(48.dp)
        }

    @Test
    fun `a label too long for its width ends in an ellipsis on one line`() =
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Box(Modifier.width(120.dp)) {
                        FieldButton("Подключить все устройства в этой комнате", {}, Modifier.testTag("b"))
                    }
                }
            }
            onNodeWithTag("b").assertHeightIsEqualTo(48.dp)
            val bounds = onNodeWithTag("b").getBoundsInRoot()
            assertTrue((bounds.right - bounds.left).value <= 120f, "the button stays in its parent")
        }

    @Test
    fun `loading breathes out to 2 dp every 1_2 s, pulses, and ends in a swell`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var loading by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldButton("Загрузить", {}, Modifier.offset(16.dp, 60.dp), loading = loading)
                    }
                }
            }
            mainClock.advanceTimeBy(48)
            val host = assertNotNull(state)
            val first = host.medium.live.toList()
            assertEquals(1, first.size, "a pulse leaves at once")
            assertEquals(0.45, first.single().amp)
            mainClock.advanceTimeBy(560)
            val outset = host.registered.single().o!!
            assertTrue(outset in 1.8..2.0, "at 0.6 s the contour is out by $outset dp")
            assertTrue(host.light.lit, "a loading button is a source")
            mainClock.advanceTimeBy(700)
            val t0 = first.single().t0
            assertTrue(
                host.medium.live.any {
                    it.amp == 0.45 && it.t0 - t0 in 1150.0..1250.0
                },
                "the second pulse 1.2 s after the first",
            )
            loading = false
            mainClock.advanceTimeBy(48)
            assertTrue(host.medium.live.any { it.amp == 0.9 && it.lam == 80.0 }, "a swell when loading ends")
            // The contour eases back over `field.morph` (B-89 F-buttons-03).
            mainClock.advanceTimeBy(300)
            assertEquals(0.0, host.registered.single().o)
        }

    @Test
    fun `each style puts its own kind of primitive on the field`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldButton("A", {}, Modifier.offset(0.dp, 0.dp), style = FieldButtonStyle.Filled)
                        FieldButton("B", {}, Modifier.offset(0.dp, 60.dp), style = FieldButtonStyle.Tonal)
                        FieldButton("C", {}, Modifier.offset(0.dp, 120.dp), style = FieldButtonStyle.Outlined)
                        FieldButton("D", {}, Modifier.offset(0.dp, 180.dp), style = FieldButtonStyle.Text)
                    }
                }
            }
            waitForIdle()
            val kinds = assertNotNull(state).registered.sortedBy { it.y }.map { it.k to (it.al ?: 1.0) }
            // Filled is the accent, tonal a block, outlined a block on the ground; text has no shape at rest.
            assertEquals(listOf("a" to 1.0, "n" to 1.0, "o" to 1.0, "g" to 0.0), kinds)
        }

    @Test
    fun `under reduced motion loading does not breathe`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme(reducedMotion = true) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldButton("Загрузить", {}, Modifier.offset(16.dp, 60.dp), loading = true)
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            val host = assertNotNull(state)
            assertEquals(0.0, host.registered.single().o)
            assertTrue(host.medium.live.isEmpty(), "no pulse under reduced motion")
        }
}
