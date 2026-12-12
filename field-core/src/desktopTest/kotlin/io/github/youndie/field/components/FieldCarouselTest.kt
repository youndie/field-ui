package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-27: the carousel at its keylines in the states the Containment page draws, reached for real. */
@OptIn(ExperimentalTestApi::class)
class FieldCarouselTest {
    private val labels = listOf("Наушники", "Часы", "Колонка", "Мышь")

    @Test
    fun `every state matches the Containment page in both themes`() {
        val results =
            listOf("Rest", "Pressed", "Focus", "Hover").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldCarousel_${state}_$mode", {
                        when (state) {
                            "Pressed" -> onNodeWithContentDescription("Часы").performTouchInput { down(center) }
                            "Hover" -> onNodeWithContentDescription("Часы").performMouseInput { moveTo(center) }
                            "Focus" -> onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        mainClock.advanceTimeBy(300)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldCarousel(
                                    4,
                                    Modifier.offset(8.dp, 8.dp).width(480.dp),
                                    label = { labels[it] },
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        results.forEach { println("carousel $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /** Pixels apart, measured 2026-11-20; at rest, pressed and focused are 0 px. Hovered (78–93 px): the page's cursor. */
        val KNOWN =
            mapOf(
                "FieldCarousel_Hover_Dark" to 78,
                "FieldCarousel_Hover_Light" to 93,
            )
    }
}
