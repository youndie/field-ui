package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-89 F-menus-02: a menu answers the pointer only while it is open and grown. Kept composed while it grows in and
 * while it closes (B-71, B-82), its invisible rows took presses: a double click ran an option twice, a click where a
 * faded row had stood picked it, a click before the rows showed ran one.
 */
@OptIn(ExperimentalTestApi::class)
class MenuHiddenInputTest {
    @Test
    fun `a double click on the split button's option runs it once`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var runs = 0
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize().testTag("window")) {
                        Box(Modifier.offset(100.dp, 100.dp)) {
                            FieldSplitButton("Save", {}, listOf("Save as", "Save a copy"), { runs++ })
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithContentDescription("More actions").performClick()
            mainClock.advanceTimeBy(600)
            val at = onNodeWithText("Save a copy").fetchSemanticsNode().boundsInWindow.center
            onNodeWithTag("window").performTouchInput { click(at) }
            mainClock.advanceTimeBy(64)
            assertEquals(1, runs, "the first click, on the open menu, runs it")
            // The second click lands on the same row while it closes.
            onNodeWithTag("window").performTouchInput { click(at) }
            mainClock.advanceTimeBy(600)
            assertEquals(1, runs, "the second click, on the closing menu, does not")
        }

    @Test
    fun `a click where a closing list's row had stood picks nothing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var choice by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize().testTag("window")) {
                        FieldComboField(
                            listOf("Home", "Work", "Guest"),
                            choice,
                            { choice = it },
                            Modifier.offset(100.dp, 100.dp).width(300.dp).testTag("combo"),
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("combo").performClick()
            mainClock.advanceTimeBy(600)
            val guest = onNodeWithText("Guest").fetchSemanticsNode().boundsInWindow.center
            onNodeWithText("Work").performClick()
            mainClock.advanceTimeBy(150)
            assertEquals(1, choice)
            // 150 ms into the close the rows have faded; the list's bounds still stand.
            onNodeWithTag("window").performTouchInput { click(guest) }
            mainClock.advanceTimeBy(600)
            assertEquals(1, choice, "the faded Guest took the click")
        }

    @Test
    fun `a click before a growing menu's rows show runs nothing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var open by mutableStateOf(false)
            var renamed = 0
            setContent {
                FieldTheme {
                    Box(Modifier.fillMaxSize().testTag("window")) {
                        Box(Modifier.offset(300.dp, 100.dp).size(48.dp)) {
                            FieldMenu(open, { open = false }) {
                                FieldMenuItem("Connect", {})
                                FieldMenuItem("Rename", { renamed++ })
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            open = true
            mainClock.advanceTimeBy(600)
            val rename = onNodeWithText("Rename").fetchSemanticsNode().boundsInWindow.center
            onNodeWithTag("window").performTouchInput { click(rename) }
            mainClock.advanceTimeBy(100)
            assertEquals(1, renamed, "grown, the row takes the click")
            open = false
            mainClock.advanceTimeBy(600)
            open = true
            // 80 ms into the growth: the block is small, the rows invisible.
            mainClock.advanceTimeBy(80)
            onNodeWithTag("window").performTouchInput { click(rename) }
            mainClock.advanceTimeBy(600)
            assertEquals(1, renamed, "the invisible row took the click")
        }
}
