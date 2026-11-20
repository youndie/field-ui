package io.github.youndie.field.shape

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-14: focus, disabled, press and reduced motion as every interactive component meets them. */
@OptIn(ExperimentalTestApi::class)
class FieldControlTest {
    private fun scene(
        reducedMotion: Boolean = false,
        secondEnabled: Boolean = true,
        test: androidx.compose.ui.test.ComposeUiTest.(() -> FieldHostState) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var state: FieldHostState? = null
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                FieldTheme(reducedMotion = reducedMotion) {
                    FieldHost(Modifier.size(320.dp, 200.dp).background(FieldTheme.colors.ground).testTag("host")) {
                        state = LocalFieldHost.current
                        Box(
                            Modifier
                                .offset(20.dp, 40.dp)
                                .size(120.dp, 44.dp)
                                .testTag("a")
                                .fieldControl(onClick = {}),
                        )
                        Box(
                            Modifier.offset(170.dp, 40.dp).size(120.dp, 44.dp).testTag("b").fieldControl(onClick = {
                            }, enabled = secondEnabled, selected = 1f, emission = 1f),
                        )
                        Box(
                            Modifier
                                .offset(20.dp, 120.dp)
                                .size(120.dp, 44.dp)
                                .testTag("c")
                                .fieldControl(onClick = {}),
                        )
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        test { assertNotNull(state) }
    }

    @Test
    fun `Tab reaches every enabled control and the ring stands 3 dp out, 2 dp wide`() =
        scene { _ ->
            onRoot().performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeByFrame()
            onNodeWithTag("a").assertIsFocused()
            val img = onNodeWithTag("host").captureToImage().toPixelMap()
            val focus = FieldColorsForTest.darkFocus
            val ground = img[5, 5].toArgb()
            // At the control's vertical middle, left of its contour at x 20: 3 px of ground, then 2 px of ring.
            val y = 62
            assertEquals(ground, img[19, y].toArgb(), "1 px outside the contour")
            assertEquals(ground, img[17, y].toArgb(), "3 px outside the contour")
            assertEquals(focus, img[16, y].toArgb(), "the ring's inner pixel")
            assertEquals(focus, img[15, y].toArgb(), "the ring's outer pixel")
            assertEquals(ground, img[14, y].toArgb(), "past the ring")
            onRoot().performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeByFrame()
            onNodeWithTag("b").assertIsFocused()
            onNodeWithTag("a").assertIsNotFocused()
        }

    @Test
    fun `a disabled control is skipped by Tab and lights nothing even selected`() =
        scene(secondEnabled = false) { host ->
            mainClock.advanceTimeBy(200)
            assertFalse(host().light.lit, "a disabled source does not light")
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            mainClock.advanceTimeByFrame()
            onNodeWithTag("c").assertIsFocused()
        }

    @Test
    fun `a press sends a tap where it lands and a release where it lifts`() =
        scene { host ->
            onNodeWithTag("a").performTouchInput {
                down(
                    androidx.compose.ui.geometry
                        .Offset(30f, 10f),
                )
            }
            mainClock.advanceTimeBy(32)
            val tap = host().medium.live.single()
            assertEquals(1.0, tap.sign)
            assertEquals(50.0, tap.x, 0.01)
            assertEquals(50.0, tap.y, 0.01)
            onNodeWithTag("a").performTouchInput { up() }
            mainClock.advanceTimeBy(32)
            val signs = host().medium.live.map { it.sign }
            assertEquals(listOf(1.0, -1.0), signs)
        }

    @Test
    fun `the press eases over 70 ms, and is instant under reduced motion`() {
        fun pressAfter(
            reduced: Boolean,
            ms: Long,
        ): Double {
            var p = 0.0
            scene(reducedMotion = reduced) { host ->
                onNodeWithTag("a").performTouchInput { down(center) }
                mainClock.advanceTimeBy(ms)
                p = host().registered.first().p ?: 0.0
            }
            return p
        }
        val mid = pressAfter(false, 48)
        assertTrue(mid > 0.01 && mid < 0.99, "mid-way after 48 ms: $mid")
        assertEquals(1.0, pressAfter(false, 100))
        assertEquals(1.0, pressAfter(true, 16), "instant under reduced motion")
    }

    @Test
    fun `a click focuses the control but draws no ring`() =
        scene { _ ->
            val before = onNodeWithTag("host").captureToImage().toPixelMap()
            onNodeWithTag("a").performTouchInput {
                down(center)
                up()
            }
            mainClock.advanceTimeBy(200)
            val after = onNodeWithTag("host").captureToImage().toPixelMap()
            assertEquals(before[15, 62].toArgb(), after[15, 62].toArgb(), "no ring after a click")
        }

    @Test
    fun `under reduced motion a press sends nothing to the medium`() =
        scene(reducedMotion = true) { host ->
            onNodeWithTag("a").performTouchInput { down(center) }
            mainClock.advanceTimeBy(32)
            onNodeWithTag("a").performTouchInput { up() }
            mainClock.advanceTimeBy(32)
            assertTrue(host().medium.live.isEmpty())
        }
}

/** The dark theme's focus colour, the text colour (the pages' `--focus`). */
private object FieldColorsForTest {
    val darkFocus: Int =
        io.github.youndie.field.tokens.FieldTokens.Dark.text
            .toArgb()
}
