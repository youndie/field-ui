package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-29: the side sheet, modal and standard, in its window on the Containment page, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldSideSheetTest {
    @Test
    fun `both kinds match the Containment page in both themes`() {
        val results =
            listOf("Modal", "Standard").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("FieldSideSheet_${state}_$mode", {
                        mainClock.advanceTimeBy(400)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                // The page's window: 480 × 232, a 1 dp border in the divider's colour, muted rows.
                                Box(
                                    Modifier.offset(8.dp, 8.dp).size(480.dp, 232.dp).frame(
                                        FieldTheme.colors.divider,
                                        state == "Standard",
                                    ),
                                ) {
                                    listOf("Наушники", "Клавиатура", "Часы").forEachIndexed { i, t ->
                                        BasicText(
                                            t,
                                            Modifier.offset(16.dp, (12 + 40 * i).dp).height(40.dp).padding(top = 8.dp),
                                            style = FieldTheme.typography.body.copy(color = FieldTheme.colors.muted),
                                        )
                                    }
                                    if (state == "Modal") {
                                        FieldModalSideSheet(true, {}, "Фильтры") { Filters() }
                                    } else {
                                        FieldSideSheet(
                                            "Фильтры",
                                            Modifier.align(Alignment.TopEnd),
                                            onClose = {},
                                        ) { Filters() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("side $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    /** The page's rows: a checkbox on its 48 dp target 2 dp in, its label 52 in, in 14 / 20 at 400. */
    @Composable
    private fun Filters() {
        listOf("Только рядом" to true, "Со звуком" to false, "Подключённые" to true).forEach { (label, on) ->
            Box(Modifier.fillMaxWidth().height(48.dp)) {
                FieldCheckbox(on, {}, Modifier.padding(start = 2.dp))
                BasicText(
                    label,
                    Modifier.align(Alignment.CenterStart).padding(start = 52.dp),
                    style =
                        FieldTheme.typography.label.copy(
                            color = FieldTheme.colors.text,
                            fontWeight = FontWeight.Normal,
                        ),
                )
            }
        }
    }

    /** The window's border: under the scrim and the modal sheet, over the standard one, as the page draws them. */
    private fun Modifier.frame(
        colour: androidx.compose.ui.graphics.Color,
        over: Boolean,
    ): Modifier {
        fun androidx.compose.ui.graphics.drawscope.DrawScope.border() =
            drawRect(
                colour,
                topLeft = Offset(0.5f, 0.5f),
                size = Size(size.width - 1f, size.height - 1f),
                style = Stroke(1f),
            )
        return if (over) {
            drawWithContent {
                drawContent()
                border()
            }
        } else {
            drawBehind { border() }
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: the checked checkboxes' corners, anti-aliased apart (6 px of the light
         * theme's); standard, besides, the sheet's line where the page's window border crosses it at the top and the
         * bottom (4 px), a drawing aid. The modal sheet, measured 2026-11-22 (B-99): 462 and 468 px, one line — the
         * designer's answer 47 (2026-11-22) runs its block `sheet.overhang` (4 dp) past the screen's end, as the
         * prototype's sheets, where the R4-Containment page, not redrawn, draws its edge on the window's right edge.
         * The prototype wins (research D4, X9).
         */
        val KNOWN =
            mapOf(
                "FieldSideSheet_Modal_Dark" to 462,
                "FieldSideSheet_Modal_Light" to 468,
                "FieldSideSheet_Standard_Dark" to 4,
                "FieldSideSheet_Standard_Light" to 10,
            )
    }
}
