package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-64: on a selected or pressed block, which stands on the accent fill, every word is `color.text`; `color.muted`
 * there is under 4.5:1 (tokens.json `color.rules.onAccentFill`, the owner's answer to B-58 #28).
 */
@OptIn(ExperimentalTestApi::class)
class OnAccentFillTest {
    private fun SemanticsNodeInteraction.colour(): Color {
        val out = mutableListOf<TextLayoutResult>()
        val _ = fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(out)
        return out
            .single()
            .layoutInput.style.color
    }

    @Test
    fun `a selected card's subtitle is the text colour, a resting one's muted`() {
        for (mode in FieldMode.entries) {
            runComposeUiTest {
                lateinit var colors: FieldColors
                setContent {
                    FieldTheme(mode) {
                        colors = FieldTheme.colors
                        Column(Modifier.size(700.dp, 300.dp)) {
                            FieldCard("Keyboard", Modifier.width(300.dp), subtitle = "Connected", selected = true)
                            FieldCard("Watch", Modifier.width(300.dp), subtitle = "Not connected")
                        }
                    }
                }
                assertEquals(colors.text, onNodeWithText("Connected").colour(), "$mode selected")
                assertEquals(colors.muted, onNodeWithText("Not connected").colour(), "$mode at rest")
            }
        }
    }

    @Test
    fun `a pressed card's subtitle is the text colour while the press lasts`() {
        runComposeUiTest {
            lateinit var colors: FieldColors
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    FieldCard("Watch", Modifier.width(300.dp).testTag("card"), subtitle = "Not connected", onClick = {})
                }
            }
            onNodeWithTag("card").performTouchInput { down(center) }
            waitForIdle()
            assertEquals(colors.text, onNodeWithText("Not connected", useUnmergedTree = true).colour(), "pressed")
            onNodeWithTag("card").performTouchInput { up() }
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            assertEquals(colors.muted, onNodeWithText("Not connected", useUnmergedTree = true).colour(), "released")
        }
    }

    @Test
    fun `a pressed segment's and a pressed navigation item's words are the text colour`() {
        runComposeUiTest {
            lateinit var colors: FieldColors
            setContent {
                FieldTheme {
                    colors = FieldTheme.colors
                    Column(Modifier.size(400.dp, 300.dp)) {
                        FieldSegmented(listOf("Day", "Week"), 0, {}, Modifier.width(300.dp))
                        FieldNavigationBar(
                            listOf(FieldNavItem("Home", FieldIcons.Home), FieldNavItem("Search", FieldIcons.Search)),
                            0,
                            {},
                            Modifier.width(300.dp),
                        )
                    }
                }
            }
            val week = onNodeWithText("WEEK", useUnmergedTree = true)
            assertEquals(colors.muted, week.colour(), "segment at rest")
            week.performTouchInput { down(center) }
            waitForIdle()
            assertEquals(colors.text, week.colour(), "segment pressed")
            week.performTouchInput { up() }
            val search = onNodeWithText("SEARCH", useUnmergedTree = true)
            assertEquals(colors.muted, search.colour(), "item at rest")
            search.performTouchInput { down(center) }
            waitForIdle()
            assertEquals(colors.text, search.colour(), "item pressed")
        }
    }

    @Test
    fun `a card panel's row reports the fill once its drag lights it past half, and when selected`() {
        runComposeUiTest {
            val seen = mutableMapOf<Int, Boolean>()
            setContent {
                FieldTheme {
                    PanelLayout(
                        listOf(SwipeRow(), SwipeRow(dx = 11.0), SwipeRow(dx = 13.0), SwipeRow(selected = true)),
                        Double.NaN,
                        56.dp,
                        Modifier.width(300.dp),
                    ) { i -> seen[i] = FieldTheme.onAccentFill }
                }
            }
            waitForIdle()
            assertEquals(mapOf(0 to false, 1 to false, 2 to true, 3 to true), seen.toSortedMap().toMap())
        }
    }
}
