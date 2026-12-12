package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-30: the dialog at rest and with the keyboard on its confirm button, over the page's phone. */
@OptIn(ExperimentalTestApi::class)
class FieldDialogTest {
    /** The page's phone's border, under the scrim, as the page's div stands under it. */
    private fun Modifier.frame(colour: Color): Modifier =
        drawBehind {
            drawRect(
                colour,
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                style = Stroke(1f),
            )
        }

    @Test
    fun `both states match the Containment page in both themes`() {
        val results =
            listOf("Rest", "Focus").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldDialog_${state}_$mode", {
                        mainClock.advanceTimeBy(100)
                        if (state == "Focus") repeat(2) { onRoot().performKeyInput { pressKey(Key.Tab) } }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                Box(Modifier.offset(8.dp, 8.dp).size(390.dp, 224.dp).frame(FieldTheme.colors.divider)) {
                                    listOf("Наушники", "Клавиатура", "Часы").forEachIndexed { i, t ->
                                        BasicText(
                                            t,
                                            Modifier.offset(16.dp, (12 + 40 * i).dp).height(40.dp).padding(top = 8.dp),
                                            style = FieldTheme.typography.body.copy(color = FieldTheme.colors.muted),
                                        )
                                    }
                                    FieldDialog(
                                        "Забыть устройство?",
                                        "Забыть",
                                        {},
                                        {},
                                        text = "Клавиатура перестанет подключаться сама.",
                                        dismissLabel = "Отмена",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("dialog $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /** Pixels apart, measured 2026-11-20; every other cell is 0 px. */
        val KNOWN = mapOf<String, Int>()
    }
}
