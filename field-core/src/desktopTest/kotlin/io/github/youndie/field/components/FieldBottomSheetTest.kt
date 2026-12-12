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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-28: the bottom sheet grown over its phone, and with an item pressed, against the Containment page. */
@OptIn(ExperimentalTestApi::class)
class FieldBottomSheetTest {
    @Test
    fun `both states match the Containment page in both themes`() {
        val results =
            listOf("Open", "Pressed").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldBottomSheet_${state}_$mode", {
                        if (state == "Pressed") onNodeWithText("Подключить").performTouchInput { down(center) }
                        mainClock.advanceTimeBy(200)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                // The page's phone: a 1 dp border in the divider's colour, muted rows behind the scrim.
                                Box(Modifier.offset(8.dp, 8.dp).size(390.dp, 224.dp).frame(FieldTheme.colors.divider)) {
                                    listOf("Наушники", "Клавиатура", "Часы").forEachIndexed { i, t ->
                                        BasicText(
                                            t,
                                            Modifier.offset(16.dp, (12 + 40 * i).dp).height(40.dp).padding(top = 8.dp),
                                            style = FieldTheme.typography.body.copy(color = FieldTheme.colors.muted),
                                        )
                                    }
                                    FieldBottomSheet(true, {}) {
                                        FieldSheetItem("Подключить", {})
                                        FieldSheetItem("Переименовать", {})
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("sheet $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    /** The phone's border, under the scrim and the sheet, as the page's div stands under them. */
    private fun Modifier.frame(colour: androidx.compose.ui.graphics.Color): Modifier =
        drawBehind {
            drawRect(
                colour,
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                style = Stroke(1f),
            )
        }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-22 (B-99): every cell 778 px, one line. The designer's answer 47 (2026-11-22):
         * the sheet's bottom edge and corners run `sheet.overhang` (4 dp) past the screen's edge, as the prototype
         * draws it (`R5-Fab`, `c.H + 4`); the R4-Containment page, not redrawn, draws them on the phone's bottom edge.
         * The prototype wins (research D4, X9): the page's edge line along the phone's bottom is the kit's surface.
         */
        val KNOWN =
            mapOf(
                "FieldBottomSheet_Open_Dark" to 778,
                "FieldBottomSheet_Open_Light" to 778,
                "FieldBottomSheet_Pressed_Dark" to 778,
                "FieldBottomSheet_Pressed_Light" to 778,
            )
    }
}
