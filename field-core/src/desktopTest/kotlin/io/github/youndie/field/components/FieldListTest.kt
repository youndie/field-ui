package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-26: the list's rows in every state the Containment page draws, in both themes. */
@OptIn(ExperimentalTestApi::class)
class FieldListTest {
    private val states = listOf("Rest", "Swipe", "Hover", "Pressed", "Selected", "Focus", "Disabled")
    private val names = listOf("Наушники", "Клавиатура", "Часы")
    private val list = PanelStyle(disabledBlock = false, hoverTint = true, deletes = true)

    @Composable
    private fun Cell(state: String) {
        val colors = FieldTheme.colors
        Box(Modifier.fillMaxSize().background(colors.ground)) {
            val middle =
                when (state) {
                    "Swipe" -> SwipeRow(dx = -64.0)

                    "Pressed" -> SwipeRow(pressed = 1.0)

                    // Parted by the whole gap, as FieldList sets a selected row apart (B-72).
                    "Selected" -> SwipeRow(selected = true, apart = 1.0)

                    else -> SwipeRow()
                }
            PanelLayout(
                listOf(SwipeRow(), middle, SwipeRow()),
                Double.NaN,
                48.dp,
                Modifier.offset(if (state == "Swipe") 72.dp else 8.dp, 8.dp).width(300.dp),
                list,
                rowEnabled = { !(state == "Disabled" && it == 1) },
                hovered = { state == "Hover" && it == 1 },
                ringed = { state == "Focus" && it == 1 },
            ) { i ->
                val off = state == "Disabled" && i == 1
                BasicText(
                    names[i],
                    style = FieldTheme.typography.body.copy(color = if (off) colors.disabled else colors.text),
                )
            }
        }
    }

    @Test
    fun `every state matches the Containment page in both themes`() {
        val results =
            states.flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldList_${state}_$mode") { FieldTheme(mode) { Cell(state) } }
                }
            }
        results.forEach { println("list $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(abs(r.pixels - known) <= if (known == 0) 0 else 3, "$r against its measured $known px")
        }
    }

    @Test
    fun `a mouse over a row and the keyboard's focus draw as the page in the real list`() {
        val acted =
            listOf(FieldMode.Dark, FieldMode.Light).flatMap { mode ->
                listOf("Hover", "Focus").map { state ->
                    DesignParity.compareActing("FieldList_${state}_$mode", {
                        val row = onNodeWithText("Клавиатура")
                        if (state == "Hover") {
                            row.performMouseInput { moveTo(center) }
                        } else {
                            onRoot().performKeyInput { pressKey(Key.Tab) }
                            onRoot().performKeyInput { pressKey(Key.Tab) }
                        }
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                FieldList(
                                    names,
                                    { it },
                                    Modifier.offset(8.dp, 8.dp).width(300.dp),
                                    rowHeight = 48.dp,
                                    onClick = {},
                                ) {
                                    BasicText(
                                        it,
                                        style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        acted.forEach { println("list live $it") }
        for (r in acted) {
            val known = KNOWN.getValue(r.stem)
            assertTrue(abs(r.pixels - known) <= 3, "$r against the fixture's $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20:
         *
         * - every cell (8–16 px): at the panel's sides where rows join, each row keeps its radius-2 corner, a notch the
         *   page's one traced panel does not have (four corners of two pixels);
         * - hovered (97–131 px): the page's mouse cursor besides; the tint itself is the page's;
         * - selected (4 px, 2026-11-21): parted from the panel by `card.gap` above and below, as the page of that day
         *   draws it (B-72); the two rows it leaves keep only their outer corners' notch;
         * - swiped (8247–8264 px): the engine opens a row dragged 64 dp by the whole `card.gap` above and below
         *   (`min(1, |dx| / 36)`), the page by 6 dp, and the engine's trash stands 48 dp in from the right, the page's
         *   14 (research D4: the engine wins).
         */
        val KNOWN =
            mapOf(
                "FieldList_Rest_Dark" to 8,
                "FieldList_Rest_Light" to 16,
                "FieldList_Swipe_Dark" to 8264,
                "FieldList_Swipe_Light" to 8247,
                "FieldList_Hover_Dark" to 131,
                "FieldList_Hover_Light" to 97,
                "FieldList_Pressed_Dark" to 8,
                "FieldList_Pressed_Light" to 16,
                "FieldList_Selected_Dark" to 4,
                "FieldList_Selected_Light" to 4,
                "FieldList_Focus_Dark" to 8,
                "FieldList_Focus_Light" to 16,
                "FieldList_Disabled_Dark" to 8,
                "FieldList_Disabled_Light" to 16,
            )
    }
}
